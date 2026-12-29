package cc.thonly.reverie_dreams.entity;

import cc.thonly.reverie_dreams.api.entity.type.DanmakuShooter;
import cc.thonly.reverie_dreams.registry.content.ItemColor;
import cc.thonly.reverie_dreams.registry.content.danmaku.DanmakuTypes;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.UUID;

/** One alarm names one aggressor. Bystanders never inherit a player's retaliation status. */
final class KappaDefence {
    private final Kappa self;
    private @Nullable UUID attacker;
    private long expires;
    private int nextAttack;
    private boolean volley;

    KappaDefence(Kappa self) { this.self = self; }

    void save(ValueOutput out) {
        out.storeNullable("KappaAttacker", UUIDUtil.CODEC, attacker);
        out.putLong("KappaAlertUntil", expires);
    }

    void load(ValueInput in) {
        attacker = in.read("KappaAttacker", UUIDUtil.CODEC).orElse(null);
        expires = in.getLongOr("KappaAlertUntil", 0);
    }

    boolean alarmed() { return attacker != null && expires > self.level().getGameTime(); }

    private boolean eligible(LivingEntity target) {
        return !(target instanceof Kappa) && target.isAlive() && !target.isSpectator()
                && !(target instanceof Player player && player.isCreative())
                && target.level() == self.level() && !self.isAlliedTo(target) && self.canAttack(target);
    }

    void alert(ServerLevel level, DamageSource source) {
        var cause = source.getEntity();
        if (cause instanceof TamableAnimal pet && pet.getOwner() != null) cause = pet.getOwner();
        if (!(cause instanceof LivingEntity enemy) || !eligible(enemy)) return;
        for (var ally : level.getEntitiesOfClass(Kappa.class, self.getBoundingBox().inflate(16))) {
            if (ally.isAlive() && ally.defence().eligible(enemy)) ally.defence().warn(enemy, 400);
        }
        if (self.isAlive()) warn(enemy, 400);
    }

    private void warn(LivingEntity enemy, int ticks) {
        attacker = enemy.getUUID();
        expires = self.level().getGameTime() + ticks;
        self.setTarget(enemy);
        self.rest(false);
    }

    boolean tick(ServerLevel level) {
        if (!alarmed() && self.job() == KappaProfession.GUARD && (self.tickCount + self.getId()) % 30 == 0) {
            level.getEntitiesOfClass(Mob.class, self.getBoundingBox().inflate(12),
                    mob -> mob instanceof Enemy && eligible(mob) && self.hasLineOfSight(mob))
                    .stream().min(Comparator.comparingDouble(mob -> self.distanceToSqr(mob)))
                    .ifPresent(mob -> warn(mob, 140));
        }
        if (!alarmed() || !(level.getEntity(attacker) instanceof LivingEntity target)
                || !eligible(target) || self.distanceToSqr(target) > 28 * 28
                || self.post() != null && !self.post().closerToCenterThan(target.position(), 30)) {
            if (attacker != null || self.getTarget() != null) {
                self.setTarget(null);
                self.getNavigation().stop();
                attacker = null;
            }
            return false;
        }
        if (self.getTarget() != target) self.setTarget(target);
        self.getLookControl().setLookAt(target, 35, 35);
        double d = self.distanceToSqr(target);
        boolean civilian = self.job() == KappaProfession.MERCHANT || self.job() == KappaProfession.SALVAGER;
        boolean retreat = civilian || self.getHealth() < self.getMaxHealth() * .28F;
        boolean visible = self.hasLineOfSight(target);
        if (self.tickCount % 12 == 0) {
            if (retreat || d < 3) self.routine().escape(level, target);
            else if (!visible || d > 100) self.getNavigation().moveTo(target, 1.13);
            else self.getNavigation().stop();
        }
        if (self.tickCount < nextAttack || !visible || d > 18 * 18) return true;
        if (self.job() == KappaProfession.MERCHANT) {
            level.sendParticles(ParticleTypes.CLOUD, self.getX(), self.getY()+1, self.getZ(), 16, .6,.5,.6,.03);
            nextAttack = self.tickCount + 90;
        } else if (self.job() == KappaProfession.ENGINEER && d <= 6 * 6) {
            extend(level, target);
            nextAttack = self.tickCount + 34;
        } else {
            shoot(level, target);
            nextAttack = self.tickCount + (self.job() == KappaProfession.GUARD ? 32 : civilian ? 75 : 50);
        }
        return true;
    }

    private void extend(ServerLevel level, LivingEntity target) {
        var start = self.getEyePosition().add(0, -.45, 0);
        var delta = target.getBoundingBox().getCenter().subtract(start);
        for (int step = 0; step <= 12; step++) {
            var p = start.add(delta.scale(step / 12.0));
            level.sendParticles(step % 2 == 0 ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.CRIT,
                    p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
        self.swing(InteractionHand.MAIN_HAND);
        if (target.hurtServer(level, self.damageSources().mobAttack(self), 5))
            target.knockback(.65, -delta.x, -delta.z);
    }

    private void shoot(ServerLevel level, LivingEntity target) {
        boolean patrol = self.job() == KappaProfession.GUARD;
        boolean optical = self.job() == KappaProfession.OPTICAL;
        boolean cannon = patrol && volley;
        volley = !volley;
        var type = cannon ? DanmakuTypes.BUBBLE : DanmakuTypes.WATER_DROP;
        var stack = DanmakuTypes.withColor(type, optical ? ItemColor.CYAN : ItemColor.LIGHT_BLUE).create();
        float speed = cannon ? 1.5F : 1.05F;
        float[] aim = DanmakuShooter.getPitchYaw(self, target, speed);
        int width = cannon ? 0 : optical ? 2 : patrol ? 1 : 0;
        for (int n = -width; n <= width; n++) {
            var shot = DanmakuShooter.spawn(level, self, stack, aim[0], aim[1] + n * 9, speed, 0, .35F);
            if (shot != null) shot.setImpactFilter(hit -> hit == target && eligible(target));
        }
        level.sendParticles(ParticleTypes.SPLASH, self.getX(), self.getEyeY(), self.getZ(), 7, .2, .2, .2, .1);
    }
}
