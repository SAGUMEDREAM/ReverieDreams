package cc.thonly.reverie_dreams.world.moon.lunarcity;

import cc.thonly.reverie_dreams.entity.LunarRabbit;
import cc.thonly.reverie_dreams.entity.Lunarian;
import cc.thonly.reverie_dreams.entity.RabbitUnit;
import cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementLife;
import cc.thonly.reverie_dreams.world.moon.MoonChunkGenerator;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Only an accepted hit gives the nearby watch a temporary, personal target. */
public final class LunarWatch {
    static final int ALARM_TICKS = 600;
    private final Map<UUID, Long> attackers = new HashMap<>();

    public static boolean inside(Entity entity) {
        if (!(entity.level() instanceof ServerLevel level)
                || !(level.getChunkSource().getGenerator() instanceof MoonChunkGenerator moon)) return false;
        var site = moon.lunarCoast();
        return site != null && contains(site, entity.getBlockX(), entity.getBlockZ());
    }

    static boolean contains(LunarCoast site, int x, int z) {
        int u = site.localX(x, z), v = site.localZ(x, z);
        if (site.layoutVersion() < 5) return u >= -256 && u <= 255 && v >= -256 && v <= 319;
        return u >= -346 && u <= 250 && v >= -196 && v <= 250;
    }

    void remember(UUID attacker, long tick) {
        attackers.values().removeIf(end -> end <= tick);
        attackers.put(attacker, tick + ALARM_TICKS);
    }

    boolean provoked(UUID player, long tick) {
        return attackers.getOrDefault(player, Long.MIN_VALUE) > tick;
    }

    public boolean permits(RabbitUnit unit, Player player) {
        if (player.isCreative() || player.isSpectator()) return false;
        if (!(unit instanceof LunarRabbit) && !inside(unit) && !inside(player)) return true;
        return provoked(player.getUUID(), unit.level().getGameTime());
    }

    public static void report(LivingEntity victim, DamageSource damage) {
        if (!(victim.level() instanceof ServerLevel level)
                || !(damage.getEntity() instanceof LivingEntity culprit)
                || culprit instanceof RabbitUnit || culprit instanceof Lunarian
                || culprit == victim || !culprit.isAlive()
                || culprit instanceof Player p && (p.isCreative() || p.isSpectator())) return;
        boolean local = victim instanceof LunarResident || inside(victim) || inside(culprit);
        if (victim instanceof LunarResident && victim instanceof Mob mob)
            SettlementLife.hurt(mob, damage);
        if (victim instanceof RabbitUnit unit && culprit instanceof Player)
            unit.watch().remember(culprit.getUUID(), level.getGameTime());
        if (!local) return;
        long now = level.getGameTime();
        for (var nearby : level.getEntitiesOfClass(LivingEntity.class, victim.getBoundingBox().inflate(24),
                mob -> (mob instanceof RabbitUnit || mob instanceof LunarResident)
                        && mob.isAlive() && mob.distanceToSqr(victim) <= 24 * 24)) {
            if (nearby instanceof LunarResident citizen) citizen.life().alarm(culprit, now);
            if (!(nearby instanceof RabbitUnit guard)
                    || guard instanceof LunarRabbit rabbit && !rabbit.duty().armed()) continue;
            if (culprit instanceof Player) guard.watch().remember(culprit.getUUID(), now);
            if (guard.getTarget() == null && guard.canAttack(culprit)) guard.setTarget(culprit);
        }
    }
}
