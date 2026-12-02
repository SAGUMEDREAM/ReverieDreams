package cc.thonly.reverie_dreams.world.dream;

import cc.thonly.reverie_dreams.entity.monster.NightmareGuardian;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.AABB;

public final class DreamNightmareEvents {
    private DreamNightmareEvents() {
    }

    public static void wake(ServerLevel level, BlockPos origin) {
        if (!level.dimension().equals(RDBuiltinLevels.DREAM_WORLD) || level.getDifficulty() == Difficulty.PEACEFUL)
            return;
        for (var player : level.players())
            if (player.distanceToSqr(origin.getCenter()) <= 24 * 24)
                player.sendSystemMessage(Component.translatable("message.reverie_dreams.nightmare.wake"), true);
        if (!level.getEntitiesOfClass(NightmareGuardian.class, new AABB(origin).inflate(18), g -> g.isAlive()).isEmpty())
            return;
        var guardian = RDEntityTypes.NIGHTMARE_GUARDIAN.get().create(level, EntitySpawnReason.TRIGGERED);
        if (guardian == null)
            return;
        for (int distance = 2; distance <= 4; distance++)
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockPos feet = origin.relative(direction, distance);
                guardian.setPos(feet.getX() + .5, feet.getY(), feet.getZ() + .5);
                if (level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP)
                        && level.getFluidState(feet).isEmpty() && level.getFluidState(feet.above()).isEmpty()
                        && level.noCollision(guardian)) {
                    guardian.setHome(feet);
                    level.addFreshEntity(guardian);
                    return;
                }
            }
        guardian.discard();
    }
}
