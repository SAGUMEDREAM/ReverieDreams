package cc.thonly.reverie_dreams.paper.ofuda;

import cc.thonly.reverie_dreams.paper.util.Ids;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Snowball;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/** Vanilla throwable physics and appearance, with the snowball's own damage disabled. */
final class PaperProjectiles implements Listener {
    private static final NamespacedKey CHARM = Ids.namespacedKey("thrown_ofuda");
    private final Set<Snowball> active = new HashSet<>();

    boolean launch(Player player, ItemStack item, Ofuda kind) {
        var at = player.getEyeLocation().subtract(0, .1, 0);
        var inherited = player.getVelocity();
        if (player.isOnGround()) inherited.setY(0);
        double scatter = .0172275 * (kind == Ofuda.SEALING ? .5 : .8);
        var motion = at.getDirection().normalize().add(new Vector(noise(scatter), noise(scatter), noise(scatter)))
                .multiply(1.5).add(inherited);
        var shot = player.getWorld().spawn(at, Snowball.class, projectile -> {
            projectile.setPersistent(false);
            projectile.setShooter(player);
            projectile.setItem(item.asOne());
            projectile.getPersistentDataContainer().set(CHARM, PersistentDataType.STRING, kind.name());
            projectile.setVelocity(motion);
        });
        return shot.isValid() && active.add(shot);
    }

    private static double noise(double scatter) {
        var random = ThreadLocalRandom.current();
        return (random.nextDouble() - random.nextDouble()) * scatter;
    }

    void tick() {
        active.removeIf(projectile -> {
            if (!projectile.isValid()) return true;
            if (projectile.getTicksLived() <= 100) return false;
            projectile.remove();
            return true;
        });
    }

    void clear() {
        active.forEach(Snowball::remove);
        active.clear();
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void suppressDamage(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Snowball shot && shot.getPersistentDataContainer().has(CHARM)) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void impact(ProjectileHitEvent event) {
        if (!(event.getEntity() instanceof Snowball shot) || !active.remove(shot)) return;
        var kind = shot.getPersistentDataContainer().get(CHARM, PersistentDataType.STRING);
        var target = event.getHitEntity() instanceof LivingEntity living ? living : null;
        var owner = shot.getShooter() instanceof LivingEntity living ? living : null;
        var at = shot.getLocation();
        event.setCancelled(true);
        shot.remove();
        if (owner != null && target == owner) return;
        if (Ofuda.SEALING.name().equals(kind)) {
            if (target != null) OfudaEffects.seal(target, owner);
        } else if (Ofuda.EXORCISM.name().equals(kind)) {
            if (target != null) OfudaEffects.exorcise(target, owner, true);
            purifyArea(target != null ? target.getLocation() : at, owner, target);
        }
    }

    private static void purifyArea(Location at, LivingEntity owner, LivingEntity exclude) {
        var world = at.getWorld();
        for (var entity : world.getNearbyLivingEntities(at, 2.5)) {
            if (!entity.equals(exclude)) OfudaEffects.exorcise(entity, owner, false);
        }
        world.spawnParticle(Particle.ENCHANT, at, 30, .7, .7, .7, .08);
        world.playSound(at, Sound.BLOCK_ENCHANTMENT_TABLE_USE, SoundCategory.PLAYERS, .7f, 1.65f);
    }
}
