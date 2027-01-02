package cc.thonly.reverie_dreams.paper.specialweapons;

import cc.thonly.reverie_dreams.paper.danmaku.BoundDanmaku;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuModule;
import cc.thonly.reverie_dreams.paper.util.Ids;
import com.destroystokyo.paper.event.server.ServerTickEndEvent;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.WindCharge;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.random.RandomGenerator;

import static cc.thonly.reverie_dreams.paper.specialweapons.GunsService.Status;
import static cc.thonly.reverie_dreams.paper.specialweapons.GunsService.UseResult;

/** The shield uses native BlocksAttacks. Sword effects share the same active-use and attack events. */
final class GuardWeapons implements Listener {
    private static final String MOD = Ids.MOD_ID + ":";
    static final String PARASOL = MOD + "yuka_flower_umbrella";
    private static final String GOURD = MOD + "ibukiho";
    private static final String HISOU = MOD + "sword_of_hisou";
    private static final int GUARD_TICKS = 40;
    private static final int DEFLECT_LIMIT = 8;
    private final Map<LivingEntity, Long> nextWind = new WeakHashMap<>();

    static boolean handles(String id) {
        return switch (id) {
            case PARASOL, GOURD, HISOU, WindBlessing.CANE, MOD + "tengu_shield" -> true;
            default -> false;
        };
    }

    UseResult open(Player player, EquipmentSlot hand) {
        var stack = player.getInventory().getItem(hand);
        if (player.hasCooldown(stack)) return new UseResult(Status.COOLDOWN, 0, true);
        if (player.isDead() || player.hasActiveItem() || player.getGameMode() == GameMode.SPECTATOR)
            return new UseResult(Status.REFUSED, 0, true);
        player.startUsingItem(hand);
        if (!player.hasActiveItem() || player.getActiveItemHand() != hand)
            return new UseResult(Status.REFUSED, 0, true);
        player.setCooldown(stack, 100);
        player.getWorld().playSound(player.getLocation(), Sound.ITEM_SHIELD_BLOCK, SoundCategory.PLAYERS, .7f, 1.2f);
        return new UseResult(Status.CAST, 0, false);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void prayer(PlayerInteractEvent event) {
        var hand = event.getHand();
        if (hand == null || !event.getAction().isRightClick() ||
                !WindBlessing.CANE.equals(SpecialWeaponsModule.id(event.getItem()))) return;
        var player = event.getPlayer();
        if (player.isSneaking() && BoundDanmaku.has(event.getItem())) return;
        if (!WindBlessing.canStart(player, hand)) event.setUseItemInHand(Event.Result.DENY);
    }

    @EventHandler
    public void guard(ServerTickEndEvent event) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!player.hasActiveItem()) continue;
            String id = SpecialWeaponsModule.id(player.getActiveItem());
            if (WindBlessing.CANE.equals(id)) WindBlessing.tick(player);
            if (!PARASOL.equals(id)) continue;
            var stack = player.getInventory().getItem(player.getActiveItemHand());
            if (player.isDead() || player.getGameMode() == GameMode.SPECTATOR || WeaponMaintenance.disabled(stack)
                    || !PARASOL.equals(SpecialWeaponsModule.id(stack)) || player.getActiveItemUsedTime() >= GUARD_TICKS) {
                player.clearActiveItem();
                continue;
            }
            protect(player);
            if (player.getVehicle() instanceof LivingEntity mount && !mount.isDead()) protect(mount);
            deflect(player);
        }
    }

    private static void protect(LivingEntity entity) {
        entity.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 1, 2, false, false, true));
        entity.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 1, 1));
    }

    static boolean approaching(Vector look, Vector relative, Vector velocity) {
        return relative.lengthSquared() >= 1.e-4 && velocity.lengthSquared() >= 1.e-4
                && velocity.dot(relative) < 0 && look.dot(relative) >= .15 * relative.length();
    }

    private void deflect(Player player) {
        var eye = player.getEyeLocation();
        var look = eye.getDirection();
        var world = player.getWorld();
        int count = 0;
        for (Entity entity : world.getNearbyEntities(player.getBoundingBox().expand(3),
                e -> e instanceof Projectile || e instanceof ItemDisplay)) {
            if (!entity.isValid() || entity.isDead()) continue;
            var position = entity.getLocation();
            var relative = position.toVector().subtract(eye.toVector());
            if (entity instanceof Projectile projectile) {
                if (player.getUniqueId().equals(projectile.getOwnerUniqueId())
                        || !approaching(look, relative, projectile.getVelocity()) || !player.hasLineOfSight(entity)) continue;
                projectile.setVelocity(projectile.getVelocity().multiply(-.5));
                projectile.setRotation(projectile.getYaw() + 170 + ThreadLocalRandom.current().nextFloat() * 20,
                        projectile.getPitch());
                projectile.setShooter(player);
            } else if (!DanmakuModule.service().dispel(entity.getUniqueId(), player.getUniqueId(),
                    motion -> approaching(look, relative, motion) && player.hasLineOfSight(entity))) continue;
            world.spawnParticle(Particle.HAPPY_VILLAGER, position, 4, .2, .2, .2, .01);
            world.playSound(position, Sound.ITEM_SHIELD_BLOCK, SoundCategory.PLAYERS, .5f, 1.3f);
            if (++count == DEFLECT_LIMIT) break;
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void finishUse(PlayerItemConsumeEvent event) {
        String id = SpecialWeaponsModule.id(event.getItem());
        if (WindBlessing.CANE.equals(id)) {
            WindBlessing.finish(event);
            return;
        }
        if (!GOURD.equals(id)) return;
        Player player = event.getPlayer();
        EquipmentSlot hand = event.getHand();
        var stack = player.getInventory().getItem(hand);
        if (!GOURD.equals(SpecialWeaponsModule.id(stack)) || WeaponMaintenance.disabled(stack)
                || player.getGameMode() == GameMode.SPECTATOR) {
            event.setCancelled(true);
            return;
        }
        // Paper applies the normal food, sound, effects and cooldown before putting this copy in the hand.
        WeaponMaintenance.hurt(player, hand, 10);
        event.setReplacement(player.getInventory().getItem(hand).clone());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onStrike(EntityDamageByEntityEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK || event.getFinalDamage() <= 0
                || !(event.getDamager() instanceof LivingEntity attacker)
                || !(event.getEntity() instanceof LivingEntity target)) return;
        strike(attacker, target, ThreadLocalRandom.current());
    }

    void strike(LivingEntity attacker, LivingEntity target, RandomGenerator random) {
        if (attacker.getEquipment() == null || attacker.isDead() || !target.getWorld().equals(attacker.getWorld())) return;
        var sword = attacker.getEquipment().getItemInMainHand();
        if (WeaponMaintenance.disabled(sword)) return;
        String id = SpecialWeaponsModule.id(sword);
        var world = target.getWorld();
        if (WindBlessing.CANE.equals(id)) {
            if (random.nextFloat() < (SpellWeather.raining(world) ? .50f : .33f))
                wind(attacker, attacker.getEyeLocation(), random);
            return;
        }
        if (!HISOU.equals(id)) return;
        if (random.nextFloat() < .11f) {
            var feet = target.getLocation().subtract(0, .2, 0);
            world.strikeLightning(feet.getBlock().getLocation());
            world.playSound(target.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.WEATHER,
                    1, .8f + random.nextFloat() * .2f);
        }
        long now = world.getGameTime();
        if (!SpellWeather.raining(world) || now < nextWind.getOrDefault(attacker, 0L) || random.nextFloat() >= .15f) return;
        nextWind.put(attacker, now + 20);
        var origin = attacker.getLocation();
        if (SpellWeather.thundering(world)) {
            target.setFireTicks(40);
            world.playSound(origin, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.NEUTRAL, .5f, pitch(random));
        }
        wind(attacker, origin, random);
    }

    private static void wind(LivingEntity attacker, Location origin, RandomGenerator random) {
        var world = origin.getWorld();
        var motion = attacker.getVelocity();
        if (attacker.isOnGround()) motion.setY(0);
        Vector direction = attacker.getEyeLocation().getDirection()
                .add(new Vector(offset(random), offset(random), offset(random))).multiply(1.5).add(motion);
        world.spawn(origin, WindCharge.class, charge -> {
            charge.setShooter(attacker);
            charge.setVelocity(direction);
        });
        world.playSound(origin, Sound.ENTITY_WIND_CHARGE_THROW, SoundCategory.NEUTRAL, .5f, pitch(random));
    }

    private static float pitch(RandomGenerator random) { return .4f / (random.nextFloat() * .4f + .8f); }
    private static double offset(RandomGenerator random) { return (random.nextDouble() - random.nextDouble()) * .0172275; }
}
