package cc.thonly.reverie_dreams.data.danmaku;

import cc.thonly.reverie_dreams.paper.danmaku.DanmakuModule;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.bukkit.craftbukkit.entity.CraftLivingEntity;
import org.jetbrains.annotations.Nullable;

/** Share one lock selection and one precise hitbox with ordinary Paper trajectories. */
public final class DanmakuCombat {
    private DanmakuCombat() {}

    public static boolean hasSelection(ServerPlayer player) {
        return DanmakuModule.service().combat().hasSelection(player.getBukkitEntity());
    }

    public static @Nullable LivingEntity target(@Nullable Entity owner) {
        if (!(owner instanceof ServerPlayer player)) return null;
        var target = DanmakuModule.service().combat().target(player.getBukkitEntity());
        return target == null ? null : ((CraftLivingEntity) target).getHandle();
    }

    public static AABB hitbox(LivingEntity target) {
        return target instanceof ServerPlayer player
                ? DanmakuModule.service().combat().hitbox(player.getBukkitEntity()) : target.getBoundingBox();
    }

    public record Aim(float pitch, float yaw) {
        public static Aim from(Entity owner, Vec3 source) {
            var victim = target(owner);
            return victim == null ? new Aim(owner.getXRot(), owner.getYRot())
                    : towards(victim.getBoundingBox().getCenter().subtract(source));
        }

        static Aim towards(Vec3 d) {
            return new Aim((float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())),
                    (float) Math.toDegrees(Math.atan2(-d.x, d.z)));
        }
    }
}
