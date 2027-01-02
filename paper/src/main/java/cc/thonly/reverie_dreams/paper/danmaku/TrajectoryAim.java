package cc.thonly.reverie_dreams.paper.danmaku;

import net.minecraft.world.entity.TamableAnimal;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.craftbukkit.entity.CraftLivingEntity;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.Location;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import static cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType.GROUND_SKIMMER;
import static cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType.INTERCEPT_SHOT;
import static cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType.LOB_SHOT;
import static cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType.PLUNGE_SHOT;
import static cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType.PROXIMITY_SEED;
import static cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType.SHORT_GUIDANCE;

/** Server-side automatic aim and target filters shared with the two seeking templates. */
final class TrajectoryAim {
    private static final int RANGE = 32;

    enum Search {
        LOCK(25), SWITCH(0), ASSIST(5);
        final double cosine;
        Search(double angle) { cosine = Math.cos(Math.toRadians(angle)); }
    }

    private TrajectoryAim() {}

    static Location body(Entity owner) { return owner.getLocation().add(0, owner.getHeight() * .55, 0); }

    static boolean loaded(Location at) {
        return at.getWorld().isChunkLoaded(at.getBlockX() >> 4, at.getBlockZ() >> 4);
    }

    /** Guard every chunk in a short ray's bounding rectangle. Never load terrain to trace a shot. */
    static boolean loaded(Location start, Vector end) {
        int x0 = start.getBlockX() >> 4, z0 = start.getBlockZ() >> 4;
        int x1 = end.getBlockX() >> 4, z1 = end.getBlockZ() >> 4;
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++)
            for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++)
                if (!start.getWorld().isChunkLoaded(x, z)) return false;
        return true;
    }

    static boolean clear(Location source, Vector end) {
        if (!loaded(source, end)) return false;
        Vector ray = end.clone().subtract(source.toVector());
        double distance = ray.length();
        return distance < 1e-8 || source.getWorld().rayTraceBlocks(source, ray.normalize(), distance,
                FluidCollisionMode.NEVER, true) == null;
    }

    static boolean enemy(DanmakuService service, Entity owner, LivingEntity target, boolean minor) {
        return target != owner && target.isValid() && !target.isDead() && target instanceof Enemy
                && (!minor || target.getMaxHealth() <= 50 && target.getWidth() <= 1.8)
                && !service.allied(owner, target);
    }

    static LivingEntity nearest(DanmakuService service, Entity owner, Location source, Vector axis,
                                double range, double degrees, boolean minor) {
        double lower = Math.cos(Math.toRadians(degrees)), distance = range * range;
        LivingEntity best = null;
        for (var target : source.getWorld().getNearbyLivingEntities(source, range)) {
            if (!enemy(service, owner, target, minor)) continue;
            Vector center = target.getBoundingBox().getCenter();
            Vector offset = center.clone().subtract(source.toVector());
            double length = offset.lengthSquared();
            if (length > 1e-8 && length < distance && axis.dot(offset.normalize()) >= lower && clear(source, center)) {
                best = target;
                distance = length;
            }
        }
        return best;
    }

    static boolean eligible(DanmakuService service, Player player, LivingEntity target) {
        if (target == null || target == player || target.getWorld() != player.getWorld() || !target.isValid()
                || target.isDead() || !player.canSee(target) || target.isInvulnerable()
                || target.getLocation().distanceSquared(player.getLocation()) > RANGE * RANGE) return false;
        if (target instanceof Player other && (other.getGameMode() == GameMode.CREATIVE
                || other.getGameMode() == GameMode.SPECTATOR)) return false;
        var viewer = ((CraftPlayer) player).getHandle();
        var entity = ((CraftLivingEntity) target).getHandle();
        return !entity.isInvisibleTo(viewer) && entity.isPickable() && entity.isAttackable()
                && !(entity instanceof TamableAnimal pet && pet.isTame())
                && viewer.canAttack(entity) && !service.allied(player, target) && !DanmakuTargets.friendly(player, target);
    }

    static double rank(double dot, double distance, double hitDistanceSquared, Search search) {
        if (hitDistanceSquared >= 0) return hitDistanceSquared;
        return search == Search.SWITCH || dot < search.cosine ? Double.POSITIVE_INFINITY
                : 2 * RANGE * RANGE + (1 - dot) * 10000 + distance;
    }

    /** Only an explicit, direct selection can target a neutral or another player. */
    static LivingEntity pick(DanmakuService service, Player player, Search search) {
        Location eye = player.getEyeLocation();
        Vector look = eye.getDirection(), origin = eye.toVector();
        double score = Double.POSITIVE_INFINITY;
        LivingEntity best = null;
        var viewer = ((CraftPlayer) player).getHandle();
        for (var candidate : eye.getWorld().getNearbyLivingEntities(eye, RANGE + 1)) {
            if (!(DanmakuService.canonical(candidate) instanceof LivingEntity target)
                    || target == player || !target.isValid() || target.isDead() || !player.canSee(target)
                    || target instanceof Player other && other.getGameMode() == GameMode.SPECTATOR) continue;
            var nativeTarget = ((CraftLivingEntity) target).getHandle();
            if (nativeTarget.isInvisibleTo(viewer)) continue;
            var box = target.getBoundingBox();
            Vector center = box.getCenter(), delta = center.clone().subtract(origin);
            var hit = box.rayTrace(origin, look, RANGE);
            boolean direct = hit != null || box.contains(origin);
            double distance = delta.length();
            double rank = rank(distance < 1e-8 ? 1 : delta.dot(look) / distance, distance,
                    box.contains(origin) ? 0 : hit == null ? -1 : hit.getHitPosition().distanceSquared(origin), search);
            if (rank >= score) continue;
            boolean hostile = target instanceof Enemy || target instanceof Mob mob && mob.getTarget() == player;
            boolean allowed = eligible(service, player, target);
            if (!direct && (!allowed || !hostile) || !allowed && !nativeTarget.isPickable()) continue;
            if (!loaded(eye, center) || !player.hasLineOfSight(target)) continue;
            // A non-hostile under the crosshair blocks soft targeting behind it.
            score = rank;
            best = allowed && (search != Search.ASSIST || hostile) ? target : null;
        }
        return best;
    }

    static Vector resolve(DanmakuService service, Player player, Location source, PlayerTrajectoryType type,
                          float speed, float spreadFactor) {
        return resolve(service, player, source, type, speed, spreadFactor, false);
    }

    static Vector firearm(DanmakuService service, Player player, Location eye) {
        return resolve(service, player, eye, null, 0, 1, true);
    }

    private static Vector resolve(DanmakuService service, Player player, Location source, PlayerTrajectoryType type,
                                  float speed, float spreadFactor, boolean firearm) {
        Vector look = player.getEyeLocation().getDirection();
        var combat = service.combat();
        if (!combat.armed(player)) return look;
        var target = combat.target(player);
        boolean locked = target != null;
        if (!locked && !combat.hasSelection(player)) target = pick(service, player, Search.ASSIST);
        if (target == null) return look;
        var center = target.getBoundingBox().getCenter();
        if (!clear(source, center)) return look;
        Vector delta = center.subtract(source.toVector());
        if (delta.lengthSquared() < 1e-8) return look;
        boolean lead = type != SHORT_GUIDANCE && type != PROXIMITY_SEED && type != INTERCEPT_SHOT
                && type != LOB_SHOT && type != PLUNGE_SHOT && type != GROUND_SKIMMER;
        Vector movement = target.getVelocity();
        if (target.isOnGround()) movement.setY(0);
        if (lead && !(target instanceof Player) && speed > 0 && movement.lengthSquared() <= 4) {
            var axis = delta.clone().normalize();
            var correction = movement.subtract(axis.clone().multiply(axis.dot(movement)))
                    .multiply(Math.min(6, delta.length() / speed) * .75);
            if (correction.lengthSquared() > 2.25) correction.normalize().multiply(1.5);
            if (clear(source, source.toVector().add(delta).add(correction))) delta.add(correction);
        }
        if (locked) return delta.normalize();
        return correct(look, delta.normalize(), firearm ? .35 : 1 - .2 * spreadFactor, firearm ? 1.5 : 5);
    }

    static Vector correct(Vector look, Vector desired, double strength, double maxDegrees) {
        double dot = Math.clamp(look.dot(desired), -1, 1);
        double angle = Math.acos(dot);
        if (angle < 1e-6) return look;
        double turn = Math.min(Math.toRadians(maxDegrees), angle * strength);
        var tangent = desired.subtract(look.clone().multiply(dot));
        if (tangent.lengthSquared() < 1e-12) return look;
        return look.multiply(Math.cos(turn)).add(tangent.normalize().multiply(Math.sin(turn))).normalize();
    }
}
