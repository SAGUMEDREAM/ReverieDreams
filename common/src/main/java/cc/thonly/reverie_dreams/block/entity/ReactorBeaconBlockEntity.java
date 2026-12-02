package cc.thonly.reverie_dreams.block.entity;

import cc.thonly.reverie_dreams.registry.content.block.entity.RDBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BeaconBeamBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;

import java.util.ArrayList;
import java.util.List;

public final class ReactorBeaconBlockEntity extends BlockEntity {
    private static final int LIMIT = Math.clamp(Integer.getInteger("reverie.reactorBeamLength", 512), 1, 4096);
    private static final int BLOCKS_PER_TICK = 32;
    public record Segment(int color, int height) {}
    private List<Segment> segments = List.of();
    private final ArrayList<Segment> scanning = new ArrayList<>();
    private int scanned, color;
    private boolean tinted;
    private long nextScan;

    public ReactorBeaconBlockEntity(BlockPos pos, BlockState state) {
        super(RDBlockEntityTypes.REACTOR_BEACON.value(), pos, state);
    }

    public List<Segment> segments() { return segments; }

    public static void tick(Level level, BlockPos pos, BlockState state, ReactorBeaconBlockEntity beacon) {
        if (!state.getValue(BlockStateProperties.ENABLED)) {
            beacon.finish(level, List.of());
            beacon.nextScan = 0;
            return;
        }
        if (level.getGameTime() < beacon.nextScan) return;
        beacon.scan(level, pos);
    }

    private void scan(Level level, BlockPos pos) {
        if (scanned == 0) {
            color = 0xffffffff;
            tinted = false;
        }
        int limit = Math.min(LIMIT, level.getMaxY() - pos.getY());
        var cursor = pos.mutable();
        int budget = Math.min(limit, scanned + BLOCKS_PER_TICK);
        while (scanned < budget) {
            cursor.setY(pos.getY() + scanned + 1);
            // All reads are in the ticking block entity's own loaded chunk.
            var state = level.getBlockState(cursor);
            if (state.is(Blocks.BEDROCK) || state.is(Blocks.TINTED_GLASS) || state.getLightDampening() >= 15) break;
            if (state.getBlock() instanceof BeaconBeamBlock glass) {
                int dye = glass.getColor().getTextureDiffuseColor();
                color = tinted ? ARGB.average(color, dye) : dye;
                tinted = true;
            }
            int last = scanning.size() - 1;
            if (last >= 0 && scanning.get(last).color == color) {
                scanning.set(last, new Segment(color, scanning.get(last).height + 1));
            } else {
                scanning.add(new Segment(color, 1));
            }
            scanned++;
        }
        if (scanned < budget || scanned == limit) {
            finish(level, List.copyOf(scanning));
            nextScan = level.getGameTime() + 20;
        }
    }

    private void finish(Level level, List<Segment> result) {
        scanning.clear();
        scanned = 0;
        if (segments.equals(result)) return;
        segments = result;
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        var tag = new CompoundTag();
        int[] data = new int[segments.size() * 2];
        for (int i = 0; i < segments.size(); i++) {
            data[i * 2] = segments.get(i).color;
            data[i * 2 + 1] = segments.get(i).height;
        }
        tag.putIntArray("Beam", data);
        return tag;
    }

    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        var received = new ArrayList<Segment>();
        input.getIntArray("Beam").ifPresent(data -> {
            for (int i = 0; i + 1 < data.length; i += 2) received.add(new Segment(data[i], data[i + 1]));
        });
        segments = List.copyOf(received);
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
