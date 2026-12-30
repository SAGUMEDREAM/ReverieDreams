package cc.thonly.reverie_dreams.world.netherworld;

import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.gensokyo.BoundaryActionContext;
import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import cc.thonly.reverie_dreams.world.gensokyo.update.StructureBlueprint;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.BitSet;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

/** Only the original, occupied cells belong to the gate. Players can build through the air around it. */
public final class NetherworldGateProtection {
    // The lower landing ends at the first step of the long stair. Do not claim the entire approach.
    private static final BoundingBox PLATFORM = new BoundingBox(-11, 79, 248, 11, 87, 274);
    private static final Map<ServerLevel, Optional<Site>> SITES = new WeakHashMap<>();

    private NetherworldGateProtection() {}

    private static final class Site {
        final BoundingBox bounds;
        final BlockPos landing;
        final BlockPos threshold;
        final Direction outward;
        private BitSet occupied;

        Site(BoundingBox bounds, BlockPos landing, BlockPos threshold, Direction outward) {
            this.bounds = bounds;
            this.landing = landing;
            this.threshold = threshold;
            this.outward = outward;
        }

        int index(BlockPos pos) {
            return ((pos.getY() - bounds.minY()) * bounds.getZSpan() + pos.getZ() - bounds.minZ())
                    * bounds.getXSpan() + pos.getX() - bounds.minX();
        }

        // Build once on first contact, from the same rotated/mirrored blueprint as generation.
        // Never use current world blocks as the baseline, even on a server restart.
        boolean fixture(ServerLevel level, BlockPos pos) {
            if (!bounds.isInside(pos)) return false;
            if (occupied == null) {
                BitSet mask = new BitSet();
                if (level.dimension().equals(RDBuiltinLevels.NETHERWORLD)) {
                    NetherworldGardens.forEachApproachBlock(level, p -> {
                        if (bounds.isInside(p)) mask.set(index(p));
                    });
                } else {
                    var generator = (GensokyoChunkGenerator) level.getChunkSource().getGenerator();
                    var blueprint = generator.authoredStructures(level).blueprint(NetherworldGate.LANDMARK).join();
                    blueprint.chunks().forEach((chunk, slice) -> {
                        for (int i = 0; i < slice.positions().length; i++) {
                            var state = slice.states()[i];
                            if (state.isAir() || state.is(Blocks.STRUCTURE_VOID)) continue;
                            var p = StructureBlueprint.position(chunk, slice.positions()[i]);
                            if (bounds.isInside(p)) mask.set(index(p));
                        }
                    });
                }
                occupied = mask;
            }
            return occupied.get(index(pos));
        }

        boolean passage(BlockPos pos) {
            if (!bounds.isInside(pos)) return false;
            int y = pos.getY() - landing.getY();
            if (y >= 0 && y < 3 && Math.abs(pos.getX() - landing.getX()) <= 1
                    && Math.abs(pos.getZ() - landing.getZ()) <= 1) return true;
            // Leave the bottom of each portal clickable from either face, including the raised cloud deck.
            int height = pos.getY() - threshold.getY();
            if (height < 0 || pos.getY() > landing.getY() + 2) return false;
            int dx = Math.abs(pos.getX() - threshold.getX());
            int dz = Math.abs(pos.getZ() - threshold.getZ());
            return outward.getAxis() == Direction.Axis.X ? dx <= 1 && dz <= 1 : dx <= 3 && dz <= 1;
        }
    }

    private static Site site(ServerLevel level) {
        if (!level.dimension().equals(RDBuiltinLevels.NETHERWORLD) && !GensokyoWorlds.isGensokyo(level)) return null;
        // Player actions and vanilla block physics run on the server thread. Values never retain their level.
        return SITES.computeIfAbsent(level, l -> {
            if (l.dimension().equals(RDBuiltinLevels.NETHERWORLD))
                return Optional.of(new Site(PLATFORM, NetherworldGate.ARRIVAL, NetherworldGate.GATE, Direction.NORTH));
            return NetherworldGate.entrance(l).map(e -> new Site(e.bounds(), e.landing(), e.threshold(), e.outward()));
        }).orElse(null);
    }

    public static boolean protectedBlock(ServerLevel level, BlockPos pos) {
        var site = site(level);
        return site != null && site.fixture(level, pos);
    }

    public static boolean blockedPlacement(ServerLevel level, BlockPos pos) {
        var site = site(level);
        return site != null && (site.passage(pos) || site.fixture(level, pos));
    }

    public static boolean blockedWrite(ServerLevel level, BlockPos pos, BlockState next) {
        if (BoundaryActionContext.active()) {
            return next.isAir() ? protectedBlock(level, pos) : blockedPlacement(level, pos);
        }
        // Redstone can open a trapdoor even without a player click, dislodging the hanging lantern.
        return next.getBlock() instanceof TrapDoorBlock && protectedBlock(level, pos)
                && level.getBlockState(pos).is(next.getBlock());
    }

    public static boolean blockedUse(ServerLevel level, ServerPlayer player, BlockPos clicked, Direction side,
                                     ItemStack stack, InteractionHand hand) {
        var site = site(level);
        if (site == null) return false;
        boolean placing = stack.getItem() instanceof BlockItem;
        if (!site.fixture(level, clicked)) {
            return placing && site.passage(clicked.relative(side));
        }
        BlockState state = level.getBlockState(clicked);
        if (hand == InteractionHand.MAIN_HAND && state.is(RDBlocks.NETHERWORLD_BARRIER.asBlock())) {
            return false; // NetherworldGate handles range, cooldown, destination and the transit itself.
        }
        // Allow a bridge to attach to the glass cloud or masonry. Never forward a use to a fitting.
        if (placing && !state.hasBlockEntity() && !(state.getBlock() instanceof TrapDoorBlock)
                && state.isCollisionShapeFullBlock(level, clicked) && !blockedPlacement(level, clicked.relative(side))) {
            return false;
        }
        correctPrediction(player, level, clicked);
        return true;
    }

    public static void correctPrediction(ServerPlayer player, ServerLevel level, BlockPos pos) {
        var state = level.getBlockState(pos);
        player.connection.send(new ClientboundBlockUpdatePacket(pos, state));
        if (state.getBlock() instanceof TrapDoorBlock) {
            BlockPos below = pos.below();
            player.connection.send(new ClientboundBlockUpdatePacket(below, level.getBlockState(below)));
        }
    }
}
