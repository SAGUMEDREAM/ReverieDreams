package cc.thonly.reverie_dreams.data.danmaku;

import cc.thonly.reverie_dreams.entity.npc.AbstractNPCEntity;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ArenaOpponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import static cc.thonly.reverie_dreams.data.danmaku.DanmakuCombat.RANGE;

/** A preview never grants combat benefits. Every actual shot is resolved again on the server. */
public final class DanmakuAim {
    private DanmakuAim() {}

    enum Search {
        LOCK(25), SWITCH(0), ASSIST(5);

        final double cosine;
        final double margin;

        Search(double angle) {
            cosine = Math.cos(Math.toRadians(angle));
            margin = 1 + RANGE * Math.sin(Math.toRadians(angle));
        }
    }

    static boolean eligible(Player player, LivingEntity candidate) {
        if (candidate == player || candidate.level() != player.level() || !candidate.isAlive()
                || candidate.isRemoved() || candidate.isSpectator() || candidate.isInvisibleTo(player)
                || !(player.distanceToSqr(candidate) <= RANGE * RANGE) || player.isAlliedTo(candidate)) return false;
        if (player instanceof ServerPlayer server) {
            var decision = DanmakuCombat.targetPolicy(server, candidate);
            if (decision != DanmakuCombatRules.Target.DEFAULT) return decision == DanmakuCombatRules.Target.ALLOW;
        }
        if (candidate instanceof TamableAnimal animal && animal.isTame()) return false;
        if (candidate instanceof AbstractNPCEntity npc && npc.getOwner() != null) return false;
        return !candidate.isInvulnerable() && candidate.isPickable() && candidate.isAttackable()
                && player.canAttack(candidate) && (!(candidate instanceof Player other)
                || (!other.isCreative() && player.canHarmPlayer(other)));
    }

    private static boolean hostile(Player player, LivingEntity candidate) {
        if (candidate instanceof ArenaOpponent opponent) return !opponent.decoy();
        return !(candidate instanceof Player) && (candidate instanceof Enemy
                || candidate instanceof Mob mob && mob.getTarget() == player);
    }

    /** Direct intersections outrank the cone. Only an explicit click may select a player or a neutral. */
    static @Nullable LivingEntity pick(Player player, Search search) {
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle(), end = eye.add(look.scale(RANGE));
        var bounds = new AABB(eye, end).inflate(search.margin);
        LivingEntity best = null;
        double score = Double.POSITIVE_INFINITY;
        for (LivingEntity candidate : player.level().getEntitiesOfClass(LivingEntity.class, bounds,
                e -> e != player && e.isAlive() && !e.isSpectator() && !e.isInvisibleTo(player))) {
            var box = candidate.getBoundingBox();
            Vec3 hit = box.contains(eye) ? eye : box.clip(eye, end).orElse(null);
            double rank = rank(look, box.getCenter().subtract(eye), hit == null ? -1 : eye.distanceToSqr(hit), search);
            if (rank >= score) continue;
            boolean allowed = eligible(player, candidate);
            if (hit == null && (!allowed || !hostile(player, candidate))) continue;
            if (!allowed && !candidate.isPickable()) continue;
            if (!player.hasLineOfSight(candidate)) continue;
            // Do not bend a manual shot past the entity directly under the crosshair.
            best = allowed && (search != Search.ASSIST || hostile(player, candidate)) ? candidate : null;
            score = rank;
        }
        return best;
    }

    static double rank(Vec3 look, Vec3 delta, double hitDistanceSquared, Search search) {
        if (hitDistanceSquared >= 0) return hitDistanceSquared;
        if (search == Search.SWITCH) return Double.POSITIVE_INFINITY;
        double dot = delta.normalize().dot(look);
        return dot < search.cosine ? Double.POSITIVE_INFINITY : 2 * RANGE * RANGE + (1 - dot) * 10000 + delta.length();
    }

    public static @Nullable LivingEntity preview(Player player) {
        return pick(player, Search.ASSIST);
    }

    public static boolean clear(Player player, Vec3 origin, Vec3 end) {
        return player.level().clip(new ClipContext(origin, end, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
    }

    /** Short corrections only, even with a large hitbox or a very close muzzle. */
    static Vec3 correct(Vec3 look, Vec3 desired, double strength, double maxDegrees) {
        double angle = Math.acos(Math.clamp(look.dot(desired), -1, 1));
        if (angle < 1e-6) return look;
        double turn = Math.min(Math.toRadians(maxDegrees), angle * strength);
        Vec3 tangent = desired.subtract(look.scale(look.dot(desired))).normalize();
        return look.scale(Math.cos(turn)).add(tangent.scale(Math.sin(turn))).normalize();
    }

    /** Extrapolate transverse motion only. Limit both time and distance for slow bullets and teleports. */
    static Vec3 lead(Vec3 delta, Vec3 movement, float speed) {
        if (!(speed > 0) || !Float.isFinite(speed) || movement.lengthSqr() > 4) return delta;
        Vec3 axis = delta.normalize();
        Vec3 transverse = movement.subtract(axis.scale(axis.dot(movement)));
        Vec3 correction = transverse.scale(Math.min(6, delta.length() / speed) * .75);
        return delta.add(correction.lengthSqr() > 2.25 ? correction.normalize().scale(1.5) : correction);
    }

    public static DanmakuCombat.Aim projectile(Entity owner, Vec3 muzzle, float speed) {
        return projectile(owner, muzzle, speed, 1f);
    }

    public static DanmakuCombat.Aim projectile(Entity owner, Vec3 muzzle, float speed, float spreadFactor) {
        return shot(owner, muzzle, speed, false, false, spreadFactor);
    }

    public static DanmakuCombat.Aim firearm(Entity owner, Vec3 muzzle, boolean manual) {
        return shot(owner, muzzle, 0, true, manual, 1f);
    }

    private static DanmakuCombat.Aim shot(Entity owner, Vec3 muzzle, float speed, boolean firearm, boolean manual, float spreadFactor) {
        var original = new DanmakuCombat.Aim(owner.getXRot(), owner.getYRot());
        if (manual || !(owner instanceof ServerPlayer player) || !DanmakuCombat.armed(player)) return original;
        LivingEntity target = DanmakuCombat.target(player);
        boolean locked = target != null;
        if (!locked && !DanmakuCombat.hasSelection(player)) target = preview(player);
        if (target == null) return original;
        Vec3 center = target.getBoundingBox().getCenter();
        if (!clear(player, muzzle, center)) {
            if (!locked || !clear(player, muzzle, target.getEyePosition())) return original;
            center = target.getEyePosition();
        }
        Vec3 delta = center.subtract(muzzle);
        if (speed > 0 && !(target instanceof Player)) {
            // BossFlight translates the body directly and travel() clears vanilla velocity.
            Vec3 movement = target instanceof ArenaOpponent
                    ? target.position().subtract(target.xo, target.yo, target.zo) : target.getDeltaMovement();
            if (target.onGround() && !(target instanceof ArenaOpponent)) movement = movement.multiply(1, 0, 1);
            var ahead = locked ? lockedLead(delta, movement, speed) : lead(delta, movement, speed);
            if (ahead != delta && clear(player, muzzle, muzzle.add(ahead))) delta = ahead;
        }
        if (locked) return DanmakuCombat.Aim.towards(delta);
        Vec3 look = player.getLookAngle();
        // Tighten the residual aiming error without widening target acquisition or bypassing cover.
        Vec3 adjusted = correct(look, delta.normalize(), firearm ? .35 : 1 - .2 * spreadFactor, firearm ? 1.5 : 5);
        return DanmakuCombat.Aim.towards(adjusted);
    }

    static Vec3 lockedLead(Vec3 delta, Vec3 movement, float speed) {
        if (!(speed > 0) || !Float.isFinite(speed) || movement.lengthSqr() > 4) return delta;
        Vec3 axis = delta.normalize();
        double radial = axis.dot(movement);
        Vec3 lateral = movement.subtract(axis.scale(radial));
        double closing = Math.sqrt(Math.max(0, speed * speed - lateral.lengthSqr())) - radial;
        double time = Math.min(10, delta.length() / Math.max(.01, closing));
        Vec3 correction = lateral.scale(time);
        return delta.add(correction.lengthSqr() > 6.25 ? correction.normalize().scale(2.5) : correction);
    }
}
