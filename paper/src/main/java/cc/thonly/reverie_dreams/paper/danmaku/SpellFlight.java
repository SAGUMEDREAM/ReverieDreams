package cc.thonly.reverie_dreams.paper.danmaku;

import cc.thonly.reverie_dreams.api.entity.type.FriendlyFaction;
import cc.thonly.reverie_dreams.entity.misc.BaseDanmakuEntity;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuService.Bullet;
import cc.thonly.reverie_dreams.registry.content.danmaku.DanmakuTypes;
import net.minecraft.world.phys.Vec3;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.craftbukkit.entity.CraftEntity;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.UUID;

/** Common owns displacement. Paper applies water, swept impacts, defences and graze exactly once. */
final class SpellFlight extends ShotFlight {
    private final BaseDanmakuEntity shot;
    private final int lifetime;
    private UUID passing;

    SpellFlight(BaseDanmakuEntity shot, int lifetime) {
        this.shot = shot;
        this.lifetime = lifetime > 0 ? lifetime : 200;
    }

    @Override int lifetime() { return lifetime; }

    @Override boolean advance(DanmakuService service, Bullet bullet, Entity owner, Location start) {
        var runtime = shot.getSpellRuntime();
        if (runtime != null && runtime.isCasterDefeated()) return false;
        var step = shot.advanceMotion();
        if (shot.isRemoved()) return false;
        bullet.base = new Vector(step.x, step.y, step.z);
        if (bullet.properties != shot.properties()) {
            bullet.type = shot.bulletType().id().toString();
            bullet.properties = shot.properties();
        }
        return true;
    }

    @Override boolean canHit(DanmakuService service, Entity owner, LivingEntity entity) {
        if (entity.getUniqueId().equals(passing)) return false;
        return !service.allied(owner, entity) || FriendlyFaction.isDirectTarget(shot.getOwner(),
                ((CraftEntity) entity).getHandle());
    }

    @Override boolean mayPierce(DanmakuService service, Entity owner, LivingEntity entity) {
        return shot.bulletType() == DanmakuTypes.LUNATIC_MOON;
    }

    @Override void pierce(Bullet bullet, LivingEntity entity, Location hit, Vector delta) {
        passing = entity.getUniqueId();
        bullet.display.teleport(hit);
    }

    @Override boolean hitBlock(Bullet bullet, RayTraceResult hit, Vector delta) {
        if (!bullet.type.equals("reverie_dreams:note") || hit.getHitBlockFace() == null) return false;
        var at = hit.getHitPosition().toLocation(bullet.display.getWorld());
        at.getWorld().playSound(at, Sound.BLOCK_NOTE_BLOCK_BASS, SoundCategory.BLOCKS, 1, 1);
        if (++bullet.bounces > 5) return false;
        // Reset the reflected note's flight while retaining its cast ownership and shared projectile limit.
        var normal = hit.getHitBlockFace().getDirection();
        var v = delta.clone().subtract(normal.clone().multiply(2 * delta.dot(normal))).multiply(.8);
        shot.redirect(new Vec3(v.getX(), v.getY(), v.getZ()));
        bullet.base = v;
        bullet.age = -1;
        bullet.roll = 0;
        bullet.grazers = null;
        bullet.interceptable = false;
        return bullet.display.teleport(at.add(normal.multiply(.35)));
    }

    @Override void trail(Bullet bullet, Location end, Vector delta) {
        passing = null;
        var origin = shot.getDanmakuMotion().origin();
        if (origin.lengthSqr() > 1e-6 && shot.position().distanceToSqr(origin) > 96 * 96) shot.discard();
    }

    @Override double rollChange(Vector delta) {
        float spin = shot.getDanmakuMotion().spin();
        return spin != 0 ? Math.toRadians(spin) : super.rollChange(delta);
    }
}
