package cc.thonly.reverie_dreams.world.settlement;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/** A door is a passage only when both sides have floor-level standing room. */
public final class HumanDoorPassage {
    private HumanDoorPassage() {}

    public static BlockPos lower(BlockPos pos, BlockState state) {
        return state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
    }

    public static boolean isPassage(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof DoorBlock door) || !door.type().canOpenByHand()) return false;
        BlockPos lower = lower(pos, state);
        BlockState bottom = level.getBlockState(lower), top = level.getBlockState(lower.above());
        if (!bottom.is(door) || !top.is(door)
                || bottom.getValue(DoorBlock.HALF) != DoubleBlockHalf.LOWER
                || top.getValue(DoorBlock.HALF) != DoubleBlockHalf.UPPER
                || bottom.getValue(DoorBlock.FACING) != top.getValue(DoorBlock.FACING)) return false;
        Direction facing = bottom.getValue(DoorBlock.FACING);
        BlockPos front = lower.relative(facing), back = lower.relative(facing.getOpposite());
        boolean frontLevel = standable(level, front), backLevel = standable(level, back);
        // Stair landings may be one block lower; a raised shutter with both sides below is still excluded.
        return (frontLevel && (backLevel || standable(level, back.below())))
                || (backLevel && standable(level, front.below()));
    }

    public static boolean standable(BlockGetter level, BlockPos feet) {
        return standingNode(level, feet) != null;
    }

    /** Vanilla path nodes sit above low slabs/carpets; their movement height stays on the real surface. */
    public static @Nullable BlockPos standingNode(BlockGetter level, BlockPos feet) {
        var shape = level.getBlockState(feet).getCollisionShape(level, feet);
        double surface;
        BlockPos node;
        if (shape.isEmpty()) {
            var support = level.getBlockState(feet.below());
            if (support.getBlock() instanceof TrapDoorBlock
                    && support.getValue(TrapDoorBlock.OPEN)) return null;
            var floor = support.getCollisionShape(level, feet.below());
            if (floor.isEmpty() || floor.max(Direction.Axis.Y) > 1) return null;
            surface = supportSurface(level, feet.below());
            if (!Double.isFinite(surface)) return null;
            node = feet;
        } else {
            if (level.getBlockState(feet).getBlock() instanceof DoorBlock || shape.max(Direction.Axis.Y) > .625) return null;
            surface = supportSurface(level, feet);
            if (!Double.isFinite(surface)) return null;
            node = feet.above();
        }
        AABB body = new AABB(feet.getX() + .2, surface + .001, feet.getZ() + .2,
                feet.getX() + .8, surface + 1.8, feet.getZ() + .8);
        for (int y = (int) Math.floor(surface); y <= (int) Math.floor(surface + 1.8); y++) {
            BlockPos pos = new BlockPos(feet.getX(), y, feet.getZ());
            if (!level.getFluidState(pos).isEmpty()) return null;
            for (AABB box : level.getBlockState(pos).getCollisionShape(level, pos).toAabbs())
                if (box.move(pos).intersects(body)) return null;
        }
        return node.immutable();
    }

    /** A wall-mounted shape's highest point is not necessarily underneath the walking node. */
    static double supportSurface(BlockGetter level, BlockPos support) {
        double height = Double.NaN;
        for (AABB box : level.getBlockState(support).getCollisionShape(level, support).toAabbs()) {
            if (box.minX <= .5 && box.maxX >= .5 && box.minZ <= .5 && box.maxZ >= .5)
                height = Double.isNaN(height) ? box.maxY : Math.max(height, box.maxY);
        }
        return support.getY() + height;
    }

    /** Search, steering and arrival must agree when a node itself contains a thin floor. */
    static double floorLevel(BlockGetter level, BlockPos node) {
        var shape = level.getBlockState(node).getCollisionShape(level, node);
        if (!shape.isEmpty() && shape.max(Direction.Axis.Y) <= .625) {
            double surface = supportSurface(level, node);
            if (Double.isFinite(surface)) return surface;
        }
        return WalkNodeEvaluator.getFloorLevel(level, node);
    }
}
