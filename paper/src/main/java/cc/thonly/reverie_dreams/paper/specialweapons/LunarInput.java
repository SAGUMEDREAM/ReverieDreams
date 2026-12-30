package cc.thonly.reverie_dreams.paper.specialweapons;

import com.destroystokyo.paper.event.server.ServerTickEndEvent;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.event.player.PlayerStopUsingItemEvent;
import net.kyori.adventure.key.Key;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/** One transient use per player. A trigger belongs to a specific hand and gun, never to a saved item. */
final class LunarInput implements Listener {
    private static final int AIM_HOLD_TICKS = 6;
    private static final int AIM_EFFECT_TICKS = 4;

    private static final class Hold {
        final EquipmentSlot hand;
        final int slot;
        final LunarWeaponType type;
        final Key group;
        final boolean aiming;
        int readyAt;
        boolean usedSwap;
        boolean repeating;

        Hold(Player player, EquipmentSlot hand, LunarWeaponType type, Key group, boolean aiming) {
            this.hand = hand;
            this.slot = player.getInventory().getHeldItemSlot();
            this.type = type;
            this.group = group;
            this.aiming = aiming;
            this.readyAt = Bukkit.getCurrentTick() + player.getCooldown(player.getInventory().getItem(hand));
        }

        boolean matches(Player player) {
            if (!player.hasActiveItem() || player.getActiveItemHand() != hand) return false;
            if (hand == EquipmentSlot.HAND && player.getInventory().getHeldItemSlot() != slot) return false;
            ItemStack held = player.getInventory().getItem(hand);
            return group.equals(groupOf(player.getActiveItem())) && group.equals(groupOf(held))
                    && LunarWeaponType.weapon(held) == type;
        }

        boolean valid(Player player) {
            return !player.isDead() && player.getGameMode() != GameMode.SPECTATOR
                    && player.isSneaking() == aiming && !WeaponMaintenance.disabled(player.getInventory().getItem(hand));
        }
    }

    private final GunsService guns;
    private final Map<UUID, Hold> active = new HashMap<>();

    LunarInput(GunsService guns) {
        this.guns = guns;
    }

    private static Key groupOf(ItemStack item) {
        if (item == null || item.isEmpty()) return null;
        var cooldown = item.getData(DataComponentTypes.USE_COOLDOWN);
        return cooldown == null ? null : cooldown.cooldownGroup();
    }

    boolean begin(Player player, EquipmentSlot hand, LunarWeaponType type, boolean aiming) {
        Key group = groupOf(player.getInventory().getItem(hand));
        if (group == null || player.hasActiveItem()) return false;
        Hold hold = new Hold(player, hand, type, group, aiming);
        player.startUsingItem(hand);
        if (!hold.matches(player)) return false;
        active.put(player.getUniqueId(), hold);
        return true;
    }

    // Bukkit tasks run before Player.tick advances ItemCooldowns. Evaluate held input after that
    // advance, or the first repeat after a packet can be one tick late.
    @EventHandler
    public void tickEnd(ServerTickEndEvent event) {
        if (active.isEmpty()) return;
        for (Player player : Bukkit.getOnlinePlayers()) tick(player);
    }

    private void tick(Player player) {
        Hold hold = active.get(player.getUniqueId());
        if (hold == null) return;
        if (!hold.matches(player)) {
            active.remove(player.getUniqueId());
            // Minecraft may carry use over to another stack of the same base material.
            if (player.hasActiveItem() && hold.group.equals(groupOf(player.getActiveItem()))) player.clearActiveItem();
            return;
        }
        ItemStack item = player.getInventory().getItem(hold.hand);
        if (!hold.valid(player) || !hold.aiming && guns.rounds(item) == 0) {
            stop(player);
            return;
        }
        if (hold.aiming) {
            if (player.getActiveItemUsedTime() < AIM_HOLD_TICKS) return;
            slow(player, hold.type.aimSlowness());
            if (!hold.repeating) return;
            if (guns.rounds(item) == 0) {
                hold.repeating = false;
                return;
            }
        }
        if (hold.type.automatic() && !player.hasCooldown(item)) shoot(player, hold);
    }

    private void shoot(Player player, Hold hold) {
        int now = Bukkit.getCurrentTick();
        // Packets can also arrive before the player's own tick. In that case the native cooldown
        // may expire one tick early. Respect both the group's cooldown and the source interval.
        if (now - hold.readyAt < 0) return;
        if (guns.fireShot(hold.type, player, hold.hand, hold.aiming, ThreadLocalRandom.current()))
            hold.readyAt = now + hold.type.shotInterval();
    }

    private static void slow(Player player, int amplifier) {
        PotionEffect current = player.getPotionEffect(PotionEffectType.SLOWNESS);
        if (current != null && current.getAmplifier() >= amplifier
                && (current.isInfinite() || current.getDuration() >= AIM_EFFECT_TICKS)) return;
        player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, AIM_EFFECT_TICKS, amplifier, false, false, false));
    }

    // Vanilla suppresses attack input during use, but still sends SWAP_ITEM_WITH_OFFHAND.
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void scopedFire(PlayerSwapHandItemsEvent event) {
        Player player = event.getPlayer();
        Hold hold = active.get(player.getUniqueId());
        if (hold == null || !hold.aiming || !hold.matches(player) || !hold.valid(player)
                || player.getActiveItemUsedTime() < AIM_HOLD_TICKS) return;
        event.setCancelled(true);
        hold.usedSwap = true;
        if (hold.type.automatic()) {
            hold.repeating = !hold.repeating;
            if (!hold.repeating) return;
        }
        shoot(player, hold);
    }

    @EventHandler
    public void release(PlayerStopUsingItemEvent event) {
        Player player = event.getPlayer();
        Hold hold = active.remove(player.getUniqueId());
        if (hold == null || !hold.aiming || hold.usedSwap || !hold.group.equals(groupOf(event.getItem()))
                || !hold.matches(player) || !hold.valid(player)) return;
        int ticks = event.getTicksHeldFor();
        if (ticks >= AIM_HOLD_TICKS) shoot(player, hold);
        else if (ticks >= 0) guns.tryReload(player, hold.hand, hold.type);
    }

    @EventHandler
    public void consume(PlayerItemConsumeEvent event) {
        if (LunarWeaponType.weapon(event.getItem()) == null) return;
        event.setCancelled(true);
        stop(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void changeSlot(PlayerItemHeldEvent event) {
        Hold hold = active.get(event.getPlayer().getUniqueId());
        if (hold != null && hold.hand == EquipmentSlot.HAND && event.getNewSlot() != hold.slot) stop(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void swap(PlayerSwapHandItemsEvent event) { stop(event.getPlayer()); }
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void died(PlayerDeathEvent event) { stop(event.getEntity()); }
    @EventHandler public void quit(PlayerQuitEvent event) { stop(event.getPlayer()); }
    @EventHandler public void changedWorld(PlayerChangedWorldEvent event) { stop(event.getPlayer()); }

    private void stop(Player player) {
        Hold hold = active.remove(player.getUniqueId());
        if (hold != null && player.hasActiveItem() && hold.group.equals(groupOf(player.getActiveItem()))) {
            player.clearActiveItem();
        }
    }

    void disable() {
        for (Player player : Bukkit.getOnlinePlayers()) stop(player);
        active.clear();
        HandlerList.unregisterAll(this);
    }
}
