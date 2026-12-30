package cc.thonly.reverie_dreams.paper.specialweapons;

import cc.thonly.reverie_dreams.paper.ReverieDreamsPlugin;
import cc.thonly.reverie_dreams.paper.util.Ids;
import com.destroystokyo.paper.event.server.ServerTickEndEvent;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.event.player.PlayerStopUsingItemEvent;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Guardian;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Trident;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerRiptideEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.event.world.EntitiesUnloadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static cc.thonly.reverie_dreams.paper.specialweapons.GunsService.Status;
import static cc.thonly.reverie_dreams.paper.specialweapons.GunsService.UseResult;
import static cc.thonly.reverie_dreams.paper.specialweapons.SpecialWeaponsModule.id;

/** Kinetic spear and held trident share the vanilla thrown entity, but not the input or charge window. */
final class ThrownWeapons implements Listener {
    private static final String MOD = Ids.MOD_ID + ":";
    static final String GUNGNIR = MOD + "gungnir";
    static final String THROWING = MOD + "gungnir_throwing";
    static final String NUE = MOD + "nue_trident";
    private final Map<UUID, TridentVisual> visuals = new HashMap<>();

    static boolean handles(String id) { return GUNGNIR.equals(id) || NUE.equals(id); }

    private static boolean ready(Player player, ItemStack item) {
        return player.isOnline() && !player.isDead() && player.getGameMode() != GameMode.SPECTATOR
                && item.getAmount() == 1 && !WeaponMaintenance.disabled(item)
                && (item.getEnchantmentLevel(Enchantment.RIPTIDE) == 0
                || ReverieDreamsPlugin.getMod().getEquipment().isInWaterOrRain(player));
    }

    UseResult begin(Player player, EquipmentSlot hand) {
        var held = player.getInventory().getItem(hand);
        if (player.hasCooldown(held)) return new UseResult(Status.COOLDOWN, 0, true);
        if (player.hasActiveItem() || !ready(player, held)) return new UseResult(Status.REFUSED, 0, true);
        player.startUsingItem(hand);
        return player.hasActiveItem() && player.getActiveItemHand() == hand
                ? new UseResult(Status.CAST, 0, false) : new UseResult(Status.REFUSED, 0, true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void throwSpear(PlayerSwapHandItemsEvent event) {
        var player = event.getPlayer();
        if (!player.hasActiveItem() || !GUNGNIR.equals(id(player.getActiveItem()))) return;
        event.setCancelled(true);
        var hand = player.getActiveItemHand();
        var held = player.getInventory().getItem(hand);
        if (!held.equals(player.getActiveItem()) || !ready(player, held)) return;
        var kinetic = held.getData(DataComponentTypes.KINETIC_WEAPON);
        int ticks = player.getActiveItemUsedTime();
        if (kinetic == null || kinetic.damageConditions() == null || ticks < kinetic.delayTicks()
                || ticks > kinetic.delayTicks() + kinetic.damageConditions().maxDurationTicks()
                || player.getCooledAttackStrength(5) < held.getDataOrDefault(DataComponentTypes.MINIMUM_ATTACK_CHARGE, 0f))
            return;
        player.clearActiveItem();
        if (launch(player, hand, held)) {
            player.resetCooldown();
            player.swingHand(hand);
        }
    }

    @EventHandler
    public void release(PlayerStopUsingItemEvent event) {
        if (event.getTicksHeldFor() < 10 || !NUE.equals(id(event.getItem()))) return;
        var player = event.getPlayer();
        if (!player.hasActiveItem()) return;
        var hand = player.getActiveItemHand();
        var held = player.getInventory().getItem(hand);
        if (event.getItem().equals(held) && ready(player, held)) launch(player, hand, held);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void holdLimit(PlayerItemConsumeEvent event) {
        if (NUE.equals(id(event.getItem()))) event.setCancelled(true);
    }

    private boolean launch(Player player, EquipmentSlot hand, ItemStack held) {
        int riptide = held.getEnchantmentLevel(Enchantment.RIPTIDE);
        var original = held.clone();
        if (riptide > 0) return spin(player, hand, original, riptide);
        boolean creative = player.getGameMode() == GameMode.CREATIVE;
        // A cancelled projectile launch must leave the actual held item and its wear untouched.
        var pickup = creative ? original.clone() : player.damageItemStack(original.clone(), 1);
        if (pickup.isEmpty() || !original.equals(player.getInventory().getItem(hand))) return false;
        var world = player.getWorld();
        var at = player.getEyeLocation().subtract(0, .1, 0);
        var inherited = player.getVelocity();
        if (player.isOnGround()) inherited.setY(0);
        var motion = at.getDirection().add(new Vector(noise(), noise(), noise())).multiply(2.5).add(inherited);
        var shot = world.spawn(at, Trident.class, projectile -> {
            projectile.setShooter(player);
            projectile.setItemStack(pickup);
            projectile.setLoyaltyLevel(Math.min(127, pickup.getEnchantmentLevel(Enchantment.LOYALTY)));
            projectile.setGlint(pickup.getDataOrDefault(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE,
                    !pickup.getEnchantments().isEmpty()));
            projectile.setPickupStatus(creative ? AbstractArrow.PickupStatus.CREATIVE_ONLY : AbstractArrow.PickupStatus.ALLOWED);
            projectile.setVelocity(motion);
        });
        if (!shot.isValid()) return false;
        if (!original.equals(player.getInventory().getItem(hand))) {
            shot.remove();
            return false;
        }
        if (!creative) player.getInventory().setItem(hand, null);
        track(shot);
        world.playSound(at, Sound.ITEM_TRIDENT_THROW, SoundCategory.PLAYERS, 1, 1);
        return true;
    }

    private static double noise() {
        var random = ThreadLocalRandom.current();
        return (random.nextDouble() - random.nextDouble()) * .0172275;
    }

    private static boolean spin(Player player, EquipmentSlot hand, ItemStack original, int level) {
        var boost = player.getEyeLocation().getDirection().multiply(1.5 + (level - 1) * .75);
        var spin = new PlayerRiptideEvent(player, original.clone(), boost);
        if (!spin.callEvent() || !original.equals(player.getInventory().getItem(hand))) return false;
        WeaponMaintenance.hurt(player, hand, 1);
        var motion = player.getVelocity().add(spin.getVelocity());
        player.startRiptideAttack(20, 8, player.getInventory().getItem(hand));
        if (player.isOnGround()) {
            var raised = player.getLocation().add(0, 1.1999999284744263, 0);
            if (!player.collidesAt(raised)) player.teleport(raised);
        }
        player.setVelocity(motion);
        Sound sound = switch (level) {
            case 1 -> Sound.ITEM_TRIDENT_RIPTIDE_1;
            case 2 -> Sound.ITEM_TRIDENT_RIPTIDE_2;
            default -> Sound.ITEM_TRIDENT_RIPTIDE_3;
        };
        player.getWorld().playSound(player.getLocation(), sound, SoundCategory.PLAYERS, 1, 1);
        return true;
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void melee(EntityDamageByEntityEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK || !(event.getEntity() instanceof Guardian)
                || !(event.getDamager() instanceof LivingEntity attacker) || attacker.getEquipment() == null) return;
        var stack = attacker.getEquipment().getItemInMainHand();
        if (NUE.equals(id(stack)) && !WeaponMaintenance.disabled(stack)) event.setDamage(event.getDamage() + 4);
    }

    @EventHandler
    public void tick(ServerTickEndEvent event) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            // The carrier can start use independently of the CE callback. Riptide only needs
            // water at the start and on release, never continuously during the charge.
            if (player.hasActiveItem() && player.getActiveItemUsedTime() <= 1
                    && handles(id(player.getActiveItem())) && !ready(player, player.getActiveItem()))
                player.clearActiveItem();
            if (!player.isInWater() || player.isDead() || player.getGameMode() == GameMode.SPECTATOR) continue;
            var inventory = player.getInventory();
            if (!NUE.equals(id(inventory.getItemInMainHand())) && !NUE.equals(id(inventory.getItemInOffHand()))) continue;
            var grace = player.getPotionEffect(PotionEffectType.DOLPHINS_GRACE);
            if (grace == null || !grace.isInfinite() && grace.getDuration() <= 10)
                player.addPotionEffect(new PotionEffect(PotionEffectType.DOLPHINS_GRACE, 20, 0, false, false, true));
        }
        visuals.values().removeIf(visual -> !visual.tick());
    }

    void restore() {
        for (var world : Bukkit.getWorlds()) world.getEntitiesByClass(Trident.class).forEach(this::track);
    }

    private void track(Trident shot) {
        var type = id(shot.getItemStack());
        if (handles(type)) visuals.computeIfAbsent(shot.getUniqueId(), ignored -> new TridentVisual(shot, GUNGNIR.equals(type)));
    }

    @EventHandler
    public void load(EntitiesLoadEvent event) {
        for (var entity : event.getEntities()) if (entity instanceof Trident shot) track(shot);
    }

    @EventHandler
    public void unload(EntitiesUnloadEvent event) {
        for (var entity : event.getEntities()) {
            if (!(entity instanceof Trident)) continue;
            var visual = visuals.remove(entity.getUniqueId());
            if (visual != null) visual.remove();
        }
    }

    void disable() {
        visuals.values().forEach(TridentVisual::remove);
        visuals.clear();
    }
}
