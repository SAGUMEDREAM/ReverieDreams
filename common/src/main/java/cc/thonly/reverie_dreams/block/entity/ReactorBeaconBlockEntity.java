package cc.thonly.reverie_dreams.block.entity;

import cc.thonly.reverie_dreams.registry.content.block.entity.RDBlockEntityTypes;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BeaconBeamBlock;
import net.minecraft.world.level.block.Block;
import cc.thonly.reverie_dreams.registry.tag.RDBlockTags;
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
    private int scanned, color, runLength;
    private boolean tinted;
    private long nextScan;
    private static final boolean DEBUG = Boolean.getBoolean("reverie.debugReactorBeam");
    private long scanNanos;

    public ReactorBeaconBlockEntity(BlockPos pos, BlockState state) {
        super(RDBlockEntityTypes.REACTOR_BEACON.value(), pos, state);
    }

    public List<Segment> segments() { return segments; }

    public static void tick(Level level, BlockPos pos, BlockState state, ReactorBeaconBlockEntity beacon) {
        if (!state.getValue(BlockStateProperties.ENABLED)) {
            if (beacon.scanned != 0 || !beacon.segments.isEmpty()) beacon.finish(level, List.of());
            beacon.nextScan = 0;
            return;
        }
        if (level.getGameTime() < beacon.nextScan) return;
        beacon.scan(level, pos);
    }

    private void scan(Level level, BlockPos pos) {
        long started = DEBUG ? System.nanoTime() : 0;
        if (scanned == 0) {
            scanNanos = 0;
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
            if (state.is(RDBlockTags.REACTOR_BEAM_BLOCKERS)
                    || state.getLightDampening() >= 15 && !state.is(RDBlockTags.REACTOR_BEAM_TRANSPARENT)) break;
            int previous = color;
            if (state.getBlock() instanceof BeaconBeamBlock glass) {
                int dye = glass.getColor().getTextureDiffuseColor();
                color = tinted ? ARGB.average(color, dye) : dye;
                tinted = true;
            }
            if (previous != color && runLength > 0) {
                scanning.add(new Segment(previous, runLength));
                runLength = 0;
            }
            runLength++;
            scanned++;
        }
        if (DEBUG) scanNanos += System.nanoTime() - started;
        if (scanned < budget || scanned == limit) {
            if (runLength > 0) scanning.add(new Segment(color, runLength));
            if (DEBUG && !segments.equals(scanning)) {
                var blocker = scanned < limit ? level.getBlockState(cursor).getBlock() : null;
                LogUtils.getLogger().info("Reactor {} enabled, endY={}, blocker={}, sections={}, scan={} us",
                        pos, pos.getY()+1+scanned, blocker, scanning, scanNanos/1000);
            }
            finish(level, List.copyOf(scanning));
            nextScan = level.getGameTime() + 20;
        }
    }

    private void finish(Level level, List<Segment> result) {
        runLength = 0;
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
