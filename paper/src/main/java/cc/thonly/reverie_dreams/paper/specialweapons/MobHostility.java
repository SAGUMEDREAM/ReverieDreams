package cc.thonly.reverie_dreams.paper.specialweapons;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;

import java.lang.reflect.Method;

/** Paper exposes the current target but not the distinct AI retaliation memory or canAttack. */
final class MobHostility {
    private static final Method HANDLE;
    private static final Method LAST;
    private static final Method REMEMBER;
    private static final Method CAN_ATTACK;

    static {
        try {
            var craft = Class.forName("org.bukkit.craftbukkit.entity.CraftLivingEntity");
            HANDLE = craft.getMethod("getHandle");
            var living = HANDLE.getReturnType();
            LAST = living.getMethod("getLastHurtByMob");
            REMEMBER = living.getMethod("setLastHurtByMob", living);
            CAN_ATTACK = living.getMethod("canAttack", living);
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Expected the public Paper 26.1 LivingEntity hostility accessors", failure);
        }
    }

    private MobHostility() {}

    static boolean hostileTo(Mob mob, LivingEntity target) {
        if (target.equals(mob.getTarget())) return true;
        try {
            return LAST.invoke(HANDLE.invoke(mob)) == HANDLE.invoke(target);
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Cannot read mob retaliation target", failure);
        }
    }

    static void taunt(Mob mob, LivingEntity decoy) {
        try {
            Object handle = HANDLE.invoke(mob);
            Object replacement = HANDLE.invoke(decoy);
            if (!(boolean) CAN_ATTACK.invoke(handle, replacement)) return;
            mob.setTarget(decoy);
            // Respect a target-change event cancelled or redirected by another plugin.
            if (decoy.equals(mob.getTarget())) REMEMBER.invoke(handle, replacement);
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Cannot update mob retaliation target", failure);
        }
    }
}
