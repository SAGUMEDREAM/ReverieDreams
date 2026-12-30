package cc.thonly.reverie_dreams.paper.danmaku;

import cc.thonly.reverie_dreams.paper.danmaku.DanmakuMath.V;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuService.Bullet;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.craftbukkit.entity.CraftLivingEntity;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;

import java.util.Objects;

final class PapilioFlight extends ShotFlight {
    private static final int RANGE = 32;
    private final PapilioArc arc;
    private final Vector acceleration;
    private final Particle.DustOptions tint;
    private double advanceDistance;

    private PapilioFlight(PapilioArc arc, Particle.DustOptions tint) {
        this.arc = arc;
        this.acceleration = PlayerFlight.vector(arc.acceleration());
        this.tint = tint;
    }

    static int cast(DanmakuService service, Player caster) {
        var eye = caster.getEyeLocation();
        Vector delta = aim(service, caster, eye).subtract(eye.toVector());
        var arcs = PapilioArc.fan(new V(delta.getX(), delta.getY(), delta.getZ()), eye.getYaw());
        int launched = 0;
        for (var arc : arcs) {
            var item = service.rules().create("butterfly", arc.colour());
            var properties = service.rules().properties(item).withDamage(4);
            var dye = Objects.requireNonNull(item.getData(DataComponentTypes.DYED_COLOR));
            var flight = new PapilioFlight(arc, new Particle.DustOptions(dye.color(), .65f));
            if (service.spawnPlayerShot(caster, item, eye, properties, arc.initial(), flight) != null) launched++;
        }
        return launched;
    }

    private static Vector aim(DanmakuService service, Player caster, Location eye) {
        var origin = eye.toVector();
        var locked = service.combat().target(caster);
        if (locked != null) {
            var center = locked.getBoundingBox().getCenter();
            if (center.distanceSquared(origin) <= RANGE * RANGE && TrajectoryAim.clear(eye, center)) return center;
        }
        Vector look = eye.getDirection();
        int range = RANGE;
        while (range > 0 && !TrajectoryAim.loaded(eye, origin.clone().add(look.clone().multiply(range)))) range--;
        if (range == 0) return origin;
        var wall = eye.getWorld().rayTraceBlocks(eye, look, range, FluidCollisionMode.NEVER, true);
        Vector end = wall == null ? origin.clone().add(look.clone().multiply(range)) : wall.getHitPosition();
        double limit = end.distance(origin);
        if (limit < .1) return end;
        double nearest = Double.POSITIVE_INFINITY;
        for (var candidate : eye.getWorld().getNearbyEntities(BoundingBox.of(origin, end).expand(.1))) {
            if (!(DanmakuService.canonical(candidate) instanceof LivingEntity target)
                    || !canStrike(service, caster, target)) continue;
            var box = target.getBoundingBox();
            if (box.contains(origin)) {
                nearest = 0;
                break;
            }
            var hit = box.rayTrace(origin, look, limit);
            if (hit != null) nearest = Math.min(nearest, origin.distance(hit.getHitPosition()));
        }
        if (Double.isFinite(nearest)) return origin.add(look.multiply(Math.min(limit, nearest + .18)));
        if (service.combat().hasSelection(caster)) return end;
        var assisted = TrajectoryAim.pick(service, caster, TrajectoryAim.Search.ASSIST);
        if (assisted == null) return end;
        Vector center = assisted.getBoundingBox().getCenter();
        return center.distanceSquared(origin) <= limit * limit && TrajectoryAim.clear(eye, center) ? center : end;
    }

    private static boolean canStrike(DanmakuService service, Player caster, LivingEntity target) {
        return target != caster && target.isValid() && !target.isDead() && caster.canSee(target)
                && ((CraftLivingEntity) target).getHandle().isPickable()
                && !(target instanceof Player other && (other.getGameMode() == GameMode.CREATIVE
                || other.getGameMode() == GameMode.SPECTATOR))
                && !service.allied(caster, target) && !DanmakuTargets.friendly(caster, target);
    }

    @Override int lifetime() { return arc.ticks(); }

    @Override boolean canHit(DanmakuService service, Entity owner, LivingEntity entity) {
        return owner instanceof Player player && canStrike(service, player, entity);
    }

    @Override boolean advance(DanmakuService service, Bullet bullet, Entity owner, Location start) {
        if (!(owner instanceof Player player) || !player.isOnline() || player.getWorld() != start.getWorld()) return false;
        bullet.base.add(acceleration);
        return true;
    }

    @Override void trail(Bullet bullet, Location end, Vector delta) {
        // The vanilla client can show dyed particles. Keep the first three blocks clear like the renderer.
        advanceDistance += arc.step() * delta.length() / Math.max(1e-8, bullet.base.length() * .99f);
        if (advanceDistance - .16 * arc.step() > 3) end.getWorld().spawnParticle(Particle.DUST, end.clone().subtract(delta.clone().multiply(.16)),
                1, 0, 0, 0, 0, tint);
    }
}
