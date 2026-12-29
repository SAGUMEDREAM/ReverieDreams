package cc.thonly.reverie_dreams.world.gensokyo.gate;

import cc.thonly.reverie_dreams.registry.content.GensokyoLandmarkKeys;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.Vec3;

/** Center is the air block at foot height. The shrine normal points into its courtyard. */
record Torii(BlockPos center, Direction normal, boolean shrine) {
    static Torii hakurei(ServerLevel level) {
        if (!(level.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator generator)) return null;
        for (var anchor : generator.mapData().anchors()) {
            if (!anchor.id().equals(GensokyoLandmarkKeys.HAKUREI_SHRINE.identifier())) continue;
            var mirror = Mirror.valueOf(anchor.mirror());
            var rotation = Rotation.valueOf(anchor.rotation());
            var center = StructureTemplate.transform(new BlockPos(2, 1, 26), mirror, rotation, BlockPos.ZERO);
            return new Torii(anchor.pos().offset(center), rotation.rotate(mirror.mirror(Direction.EAST)), true);
        }
        return null;
    }

    // Match the existing abandoned_torii template, including its rotated variants.
    static Torii near(ServerLevel level, BlockPos statue) {
        Torii best = null;
        for (var normal : new Direction[]{Direction.NORTH, Direction.EAST}) {
            for (int side = -4; side <= 4; side++) {
                for (int depth = -2; depth <= 2; depth++) {
                    BlockPos center = statue.relative(normal, depth).relative(normal.getClockWise(), side);
                    if (best != null && best.center.distSqr(statue) <= center.distSqr(statue)) continue;
                    Torii gate = new Torii(center, normal, false);
                    if (gate.loaded(level) && gate.intact(level)) best = gate;
                }
            }
        }
        return best;
    }

    BlockPos across(int offset) {
        return center.relative(normal.getClockWise(), offset);
    }

    BlockPos shrineStatue() {
        return across(-4).relative(normal);
    }

    boolean loaded(ServerLevel level) {
        return level.hasChunkAt(across(-3)) && level.hasChunkAt(across(3));
    }

    boolean intact(ServerLevel level) {
        int width = shrine ? 3 : 2;
        for (int i = -width; i <= width; i++) {
            BlockPos base = across(i);
            if (Math.abs(i) == width) {
                if (shrine && !level.getBlockState(base).is(Blocks.POLISHED_ANDESITE)) return false;
                for (int y = shrine ? 1 : 0; y <= 5; y++) {
                    if (!level.getBlockState(base.above(y)).is(Blocks.STRIPPED_MANGROVE_LOG)) return false;
                }
            } else {
                var beam = level.getBlockState(base.above(5));
                if (shrine ? !beam.is(Blocks.MANGROVE_SLAB) && !beam.is(Blocks.MANGROVE_STAIRS)
                        : !beam.is(Blocks.STRIPPED_MANGROVE_LOG)) return false;
                for (int y = 0; y < 3; y++) {
                    var pos = base.above(y);
                    var state = level.getBlockState(pos);
                    if (!state.getCollisionShape(level, pos).isEmpty() || !state.getFluidState().isEmpty()) return false;
                }
            }
        }
        return true;
    }

    double distance(Vec3 point) {
        Vec3 delta = point.subtract(Vec3.atCenterOf(center));
        return delta.x * normal.getStepX() + delta.z * normal.getStepZ();
    }

    boolean crossed(Vec3 from, Vec3 to) {
        if (from == null || from.distanceToSqr(to) > 16) return false;
        double start = distance(from);
        double end = distance(to);
        if ((start < 0) == (end < 0)) return false;
        Vec3 hit = from.lerp(to, start / (start - end)).subtract(Vec3.atBottomCenterOf(center));
        double lateral = normal.getAxis() == Direction.Axis.X ? hit.z : hit.x;
        return Math.abs(lateral) < (shrine ? 2.5 : 1.5) && hit.y >= -0.125 && hit.y < 3;
    }
}
