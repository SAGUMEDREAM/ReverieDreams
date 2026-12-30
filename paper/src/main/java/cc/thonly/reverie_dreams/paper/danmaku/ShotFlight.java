package cc.thonly.reverie_dreams.paper.danmaku;

import cc.thonly.reverie_dreams.paper.danmaku.DanmakuService.Bullet;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.Collection;
import java.util.UUID;

/** Non-persistent player projectiles share the swept collision, graze and removal path. */
abstract sealed class ShotFlight permits PlayerFlight, PapilioFlight, SpellFlight {
    abstract boolean advance(DanmakuService service, Bullet bullet, Entity owner, Location start);
    abstract boolean canHit(DanmakuService service, Entity owner, LivingEntity entity);
    abstract int lifetime();

    boolean mayPierce(DanmakuService service, Entity owner, LivingEntity entity) { return false; }

    void pierce(Bullet bullet, LivingEntity entity, Location hit, Vector delta) {
        throw new IllegalStateException("This shot cannot pierce");
    }

    boolean hitBlock(Bullet bullet, RayTraceResult result, Vector delta) { return false; }

    UUID intercept(DanmakuService service, Collection<Bullet> candidates, Entity owner, Location start,
                   Vector direction, double distance) { return null; }

    double rollChange(Vector delta) { return -Math.toRadians(15) * delta.lengthSquared(); }

    void trail(Bullet bullet, Location end, Vector delta) {
        if (bullet.age % 3 == 0) snow(end, delta);
    }

    static void snow(Location end, Vector delta) {
        end.getWorld().spawnParticle(Particle.SNOWFLAKE, end.clone().subtract(delta.clone().multiply(2)), 1, 0, 0, 0, 0);
    }
}
