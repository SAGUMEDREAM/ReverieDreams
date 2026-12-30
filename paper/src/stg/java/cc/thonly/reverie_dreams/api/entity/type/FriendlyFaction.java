package cc.thonly.reverie_dreams.api.entity.type;

import cc.thonly.reverie_dreams.paper.danmaku.DanmakuModule;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.jetbrains.annotations.Nullable;

public final class FriendlyFaction {
    private FriendlyFaction() {}

    public static boolean isFriendLy(Entity target, @Nullable Entity owner) {
        return owner != null && DanmakuModule.service().allied(owner.getBukkitEntity(), target.getBukkitEntity());
    }

    public static boolean isDirectTarget(@Nullable Entity owner, Entity target) {
        if (owner == null || owner == target) return false;
        if (owner instanceof Mob mob && mob.getTarget() == target) return true;
        return owner instanceof LivingEntity living
                && (living.getLastHurtMob() == target || living.getLastHurtByMob() == target);
    }
}
