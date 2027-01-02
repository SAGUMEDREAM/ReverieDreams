package cc.thonly.reverie_dreams.paper.danmaku;

import cc.thonly.reverie_dreams.paper.danmaku.DanmakuMath.V;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuService.Bullet;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockSupport;
import org.bukkit.block.data.Waterlogged;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.Collection;
import java.util.UUID;

import static cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType.GROUND_SKIMMER;
import static cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType.INTERCEPT_SHOT;
import static cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType.NEEDLE_PIERCE;
import static cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType.PROXIMITY_SEED;
import static cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType.SHORT_GUIDANCE;
import static cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType.STAR_FORK;
import static cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType.WALL_RICOCHET;

/** Short-lived state, deliberately excluded from saves just like BaseDanmakuEntity.shouldBeSaved(). */
final class PlayerFlight extends ShotFlight {
    private final PlayerTrajectoryType type;
    private final PlayerTrajectory.Frame aim;
    private final boolean child;
    private UUID target, pierced;
    private boolean changed;

    PlayerFlight(PlayerTrajectoryType type, PlayerTrajectory.Frame aim, boolean child) {
        this.type = type;
        this.aim = aim;
        this.child = child;
    }

    @Override int lifetime() { return PlayerTrajectory.LIFETIME; }

    static Vector vector(V v) { return new Vector(v.x(), v.y(), v.z()); }
    private static V value(Vector v) { return new V(v.getX(), v.getY(), v.getZ()); }

    void acquire(DanmakuService service, Entity owner, Location source) {
        var enemy = TrajectoryAim.nearest(service, owner, source, vector(aim.forward()), 12, 12, true);
        if (enemy != null) target = enemy.getUniqueId();
    }

    @Override boolean canHit(DanmakuService service, Entity owner, LivingEntity entity) {
        if (entity.getUniqueId().equals(pierced) || service.allied(owner, entity)) return false;
        return type != PROXIMITY_SEED || child && TrajectoryAim.enemy(service, owner, entity, false);
    }

    @Override boolean mayPierce(DanmakuService service, Entity owner, LivingEntity entity) {
        return type == NEEDLE_PIERCE && pierced == null && TrajectoryAim.enemy(service, owner, entity, true);
    }

    @Override void pierce(Bullet bullet, LivingEntity entity, Location hit, Vector delta) {
        pierced = entity.getUniqueId();
        bullet.base = delta.clone().multiply(.82);
        bullet.display.teleport(hit);
    }

    @Override boolean hitBlock(Bullet bullet, RayTraceResult hit, Vector velocity) {
        var face = hit.getHitBlockFace();
        if (child || changed || face == null || hit.getHitBlock() == null) return false;
        var at = hit.getHitPosition().toLocation(bullet.display.getWorld());
        var normal = face.getDirection();
        if (type == WALL_RICOCHET && face.getModY() == 0 && velocity.dot(normal) < -.01
                && hit.getHitBlock().getBlockData().isFaceSturdy(face, BlockSupport.FULL)) {
            changed = true;
            bullet.base = velocity.clone().subtract(normal.clone().multiply(2 * velocity.dot(normal))).multiply(.72);
            bullet.properties = bullet.properties.withDamage(bullet.properties.damage() * .72f);
            bullet.bounces++;
            bullet.display.teleport(at.add(normal.multiply(.04)));
            return true;
        }
        if (face != BlockFace.UP || (type != GROUND_SKIMMER && type != PROXIMITY_SEED)) return false;
        changed = true;
        bullet.display.teleport(at.add(0, .19, 0));
        if (type == PROXIMITY_SEED) bullet.base.zero();
        return true;
    }

    /** False means the parent expired or was replaced by children before movement. */
    @Override boolean advance(DanmakuService service, Bullet bullet, Entity owner, Location start) {
        if (child) return true;
        switch (type) {
            case STAR_FORK -> {
                if (bullet.age >= PlayerTrajectory.FORK_TICK) {
                    float angle = 18 * service.rules().upgrades(bullet.item).spreadFactor();
                    spawnChild(service, bullet, owner, start, aim.direction(-angle));
                    spawnChild(service, bullet, owner, start, aim.direction(angle));
                    return false;
                }
            }
            case GROUND_SKIMMER -> {
                if (changed) return ground(bullet, start);
            }
            case PROXIMITY_SEED -> {
                if (changed && bullet.age % 3 == 0) return seed(service, bullet, owner, start);
            }
            case SHORT_GUIDANCE -> guide(bullet, start);
            default -> {}
        }
        bullet.base = vector(PlayerTrajectory.step(type, aim, bullet.properties.actualSpeed(), bullet.age, value(bullet.base)));
        return true;
    }

    private void spawnChild(DanmakuService service, Bullet bullet, Entity owner, Location start, V direction) {
        service.spawnPlayerShot(owner, bullet.item, start, bullet.properties, direction.scale(bullet.properties.actualSpeed()),
                new PlayerFlight(type, aim, true));
    }

    private boolean ground(Bullet bullet, Location start) {
        double speed = Math.min(.85, bullet.properties.actualSpeed() * .7);
        Location above = start.clone().add(vector(aim.horizontal()).multiply(speed)).add(0, .35, 0);
        if (!TrajectoryAim.loaded(start, above.toVector())) return false;
        var floor = start.getWorld().rayTraceBlocks(above, new Vector(0, -1, 0), .90, FluidCollisionMode.ALWAYS, false);
        if (floor == null || floor.getHitBlockFace() != BlockFace.UP || floor.getHitBlock() == null
                || floor.getHitBlock().isLiquid() || floor.getHitBlock().getBlockData() instanceof Waterlogged wet && wet.isWaterlogged())
            return false;
        Vector next = floor.getHitPosition().add(new Vector(0, .19, 0));
        if (!TrajectoryAim.clear(start, next)) return false;
        bullet.base = next.subtract(start.toVector());
        return true;
    }

    private boolean seed(DanmakuService service, Bullet bullet, Entity owner, Location start) {
        if (owner == null || owner.isDead() || owner.getWorld() != start.getWorld()
                || owner.getLocation().distanceSquared(start) > 24 * 24) return false;
        start.getWorld().spawnParticle(Particle.END_ROD, start.clone().add(0, .16, 0), 2, .25, .1, .25, .01);
        var enemy = TrajectoryAim.nearest(service, owner, start, vector(aim.forward()), 2.75, 180, false);
        if (enemy == null) return true;
        V direction = value(enemy.getBoundingBox().getCenter().subtract(start.toVector())).normal();
        var ranks = service.rules().upgrades(bullet.item);
        for (int i = 0; i <= ranks.split(); i++)
            spawnChild(service, bullet, owner, start, PlayerTrajectory.yaw(direction, ranks.yawOffset(i)));
        return false;
    }

    private void guide(Bullet bullet, Location start) {
        if (target == null) return;
        if (bullet.age >= 8 || !(Bukkit.getEntity(target) instanceof LivingEntity living)
                || living.isDead() || living.getWorld() != start.getWorld()) { target = null; return; }
        var center = living.getBoundingBox().getCenter();
        var toward = value(center.clone().subtract(start.toVector())).normal();
        if (vector(aim.forward()).dot(vector(toward)) < Math.cos(Math.toRadians(24)) || !TrajectoryAim.clear(start, center)) {
            target = null;
            return;
        }
        Vector previous = bullet.base.lengthSquared() < 1e-8 ? vector(aim.forward()) : bullet.base.clone().normalize();
        Vector turn = vector(toward).subtract(previous).multiply(.24);
        if (turn.lengthSquared() > .0025) turn.normalize().multiply(.05);
        bullet.base = previous.add(turn).normalize().multiply(bullet.properties.actualSpeed());
    }

    /** Only marked, hostile, non-player shots strictly before the first obstruction are eligible. */
    @Override UUID intercept(DanmakuService service, Collection<Bullet> candidates, Entity owner, Location start,
                   Vector direction, double distance) {
        if (type != INTERCEPT_SHOT || owner == null) return null;
        Vector from = start.toVector();
        UUID closest = null;
        for (var other : candidates) {
            if (!other.interceptable || other.owner == null || other.owner.equals(owner.getUniqueId())
                    || other.display.getWorld() != start.getWorld() || !other.display.isValid()) continue;
            var shooter = Bukkit.getEntity(other.owner);
            if (shooter == null || shooter instanceof Player || service.allied(owner, shooter)) continue;
            var at = other.display.getLocation();
            double half = .25 * other.properties.collisionScale();
            var box = new BoundingBox(at.getX() - half, at.getY(), at.getZ() - half,
                    at.getX() + half, at.getY() + 2 * half, at.getZ() + half).expand(.10);
            var hit = box.rayTrace(from, direction, distance);
            double d = box.contains(from) ? 0 : hit == null ? distance : hit.getHitPosition().distance(from);
            if (d < distance) {
                closest = other.display.getUniqueId();
                distance = d;
            }
        }
        return closest;
    }
}
