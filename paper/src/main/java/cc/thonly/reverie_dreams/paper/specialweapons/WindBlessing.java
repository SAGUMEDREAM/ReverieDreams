package cc.thonly.reverie_dreams.paper.specialweapons;

import cc.thonly.reverie_dreams.paper.util.Ids;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import static cc.thonly.reverie_dreams.paper.specialweapons.GunsService.Status;
import static cc.thonly.reverie_dreams.paper.specialweapons.GunsService.UseResult;

/** The bow animation provides the vanilla 100-tick use window. The cane itself is never eaten. */
final class WindBlessing {
    private static final String MOD = Ids.MOD_ID + ":";
    static final String CANE = MOD + "wind_blessing_cane";
    private static final float COST = 5;

    private WindBlessing() {}

    static UseResult begin(Player player, EquipmentSlot hand) {
        var held = player.getInventory().getItem(hand);
        if (player.hasCooldown(held)) return new UseResult(Status.COOLDOWN, 0, true);
        // A CE PASS here would let the consumable on the carrier start in clear weather.
        if (!canStart(player, hand) || player.hasActiveItem())
            return new UseResult(Status.REFUSED, 0, true);
        player.startUsingItem(hand);
        if (!player.hasActiveItem() || player.getActiveItemHand() != hand)
            return new UseResult(Status.REFUSED, 0, true);
        return new UseResult(Status.CAST, 0, false);
    }

    static boolean canStart(Player player, EquipmentSlot hand) {
        return player.getFoodLevel() + player.getSaturation() >= COST && allowed(player, hand)
                && !player.hasCooldown(player.getInventory().getItem(hand));
    }

    private static boolean allowed(Player player, EquipmentSlot hand) {
        var item = player.getInventory().getItem(hand);
        return !player.isDead() && player.getGameMode() != GameMode.SPECTATOR && player.isSneaking()
                && SpellWeather.raining(player.getWorld()) && CANE.equals(SpecialWeaponsModule.id(item))
                && !WeaponMaintenance.disabled(item);
    }

    static void tick(Player player) {
        // The native consumable can begin independently of CE's use callback. Enforce the cost
        // at entry on both paths, then allow normal exhaustion while the prayer is in progress.
        var hand = player.getActiveItemHand();
        int elapsed = player.getActiveItemUsedTime();
        if (elapsed <= 1 ? !canStart(player, hand) : !allowed(player, hand)) {
            player.clearActiveItem();
            return;
        }
        if (elapsed > 0 && elapsed <= 100 && (elapsed - 1) % 4 == 0) chant(player, elapsed - 1);
    }

    private static void chant(Player player, int elapsed) {
        var center = player.getLocation();
        var world = player.getWorld();
        for (int i = 0; i < 5; i++) {
            double a = -Math.PI / 2 + i * Math.TAU / 5;
            double b = a + 2 * Math.TAU / 5;
            var particle = (i + elapsed / 4) % 2 == 0 ? Particle.SOUL_FIRE_FLAME : Particle.HAPPY_VILLAGER;
            double x = Math.cos(a), z = Math.sin(a);
            double dx = Math.cos(b) - x, dz = Math.sin(b) - z;
            for (int j = 0; j <= 6; j++) {
                double t = j / 6.0;
                world.spawnParticle(particle, center.getX() + (x + dx * t) * 2.8, center.getY() + .15,
                        center.getZ() + (z + dz * t) * 2.8, 1, 0, 0, 0, 0);
            }
        }
        if (elapsed % 20 == 0) world.playSound(center, MOD + "tick_wave", SoundCategory.PLAYERS, .5f, 1.1f);
    }

    static void finish(PlayerItemConsumeEvent event) {
        event.setCancelled(true);
        Player player = event.getPlayer();
        var held = player.getInventory().getItem(event.getHand());
        if (!allowed(player, event.getHand()) || player.hasCooldown(held)) return;
        var world = player.getWorld();
        var start = player.getLocation().add(0, 1, 0);
        for (var ally : world.getNearbyLivingEntities(player.getLocation(), 24, 12, 24)) {
            if (ally.isDead() || ally instanceof Enemy ||
                    ally instanceof Player other && other.getGameMode() == GameMode.SPECTATOR) continue;
            ally.addPotionEffect(new PotionEffect(PotionEffectType.LUCK, 3600, 1));
            ally.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 1200, 0));
            trail(start, ally);
        }
        var center = player.getLocation().add(0, .8, 0);
        world.spawnParticle(Particle.SOUL_FIRE_FLAME, center, 36, 2.2, 1.2, 2.2, .02);
        world.spawnParticle(Particle.HAPPY_VILLAGER, center, 36, 2.2, 1.2, 2.2, .02);
        float saturation = player.getSaturation();
        player.setSaturation(Math.max(0, saturation - COST));
        player.setFoodLevel(remainingFood(player.getFoodLevel(), saturation));
        player.setCooldown(held, 7200);
        world.playSound(player.getLocation(), MOD + "spell_card", SoundCategory.PLAYERS, 1, 1);
    }

    static int remainingFood(int food, float saturation) {
        return Math.max(0, food - (int) Math.ceil(Math.max(0, COST - saturation)));
    }

    private static void trail(Location start, LivingEntity ally) {
        var end = ally.getLocation().add(0, ally.getHeight() * .5, 0);
        double distance = start.distance(end);
        if (distance < .1) return;
        int samples = Math.max(4, (int) (distance * 3));
        var step = end.toVector().subtract(start.toVector()).multiply(1.0 / samples);
        var point = start.clone();
        for (int i = 0; i <= samples; i++, point.add(step)) {
            start.getWorld().spawnParticle(i % 2 == 0 ? Particle.END_ROD : Particle.WAX_ON,
                    point, 1, .025, .025, .025, 0);
        }
        start.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, end, 8, .3, .4, .3, .05);
    }
}
