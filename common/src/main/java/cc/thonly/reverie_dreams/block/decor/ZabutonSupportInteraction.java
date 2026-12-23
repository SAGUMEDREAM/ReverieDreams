package cc.thonly.reverie_dreams.block.decor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.AbstractBannerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Keeps lowered cushion hits in their physical cell, so vanilla reach and hit bounds still apply. */
public final class ZabutonSupportInteraction {
    private ZabutonSupportInteraction() {}

    public record Target(BlockPos pos, BlockState state) {
        public BlockHitResult hostHit(BlockHitResult physicalHit) {
            return new BlockHitResult(physicalHit.getLocation(), physicalHit.getDirection(), pos, physicalHit.isInside());
        }
    }

    private static Target above(BlockGetter level, BlockPos physicalPos) {
        BlockPos host = physicalPos.above();
        BlockState state = level.getBlockState(host);
        return state.getBlock() instanceof ZabutonBlock && state.getValue(ZabutonBlock.SUPPORT) != ZabutonBlock.Support.FLOOR
                ? new Target(host, state) : null;
    }

    public static VoxelShape outline(BlockState physicalState, BlockGetter level, BlockPos physicalPos,
                                     VoxelShape original, CollisionContext context) {
        if (level == null || physicalState.getBlock() instanceof ZabutonBlock) return original;
        Target target = above(level, physicalPos);
        if (target == null) return original;
        return Shapes.or(original, target.state.getShape(level, target.pos, context).move(0, 1, 0));
    }

    public static Target targetForHit(BlockState physicalState, BlockGetter level, BlockHitResult hit) {
        if (physicalState.getBlock() instanceof ZabutonBlock) return null;
        Target target = above(level, hit.getBlockPos());
        if (target == null) return null;
        Vec3 point = hit.getLocation().subtract(target.pos.getX(), target.pos.getY(), target.pos.getZ());
        boolean inside = target.state.getShape(level, target.pos).toAabbs().stream()
                .anyMatch(box -> box.inflate(1.0e-6).contains(point));
        return inside ? target : null;
    }

    public static void supportChanged(BlockState physicalState, LevelReader level, ScheduledTickAccess ticks,
                                      BlockPos physicalPos, Direction side) {
        if (!(physicalState.getBlock() instanceof AbstractBannerBlock) || side != Direction.DOWN) return;
        Target target = above(level, physicalPos);
        if (target != null && target.state.getValue(ZabutonBlock.SUPPORT) == ZabutonBlock.Support.BELOW)
            ticks.scheduleTick(target.pos, target.state.getBlock(), 1);
    }
}
