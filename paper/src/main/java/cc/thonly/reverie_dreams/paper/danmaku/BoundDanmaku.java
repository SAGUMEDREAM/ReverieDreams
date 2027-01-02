package cc.thonly.reverie_dreams.paper.danmaku;

import cc.thonly.reverie_dreams.paper.specialweapons.SpecialWeaponsModule;
import cc.thonly.reverie_dreams.paper.specialweapons.WeaponMaintenance;
import cc.thonly.reverie_dreams.paper.util.Ids;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

/** A single native stack, including its dye, upgrade history, trajectory, enchantments and custom name. */
public final class BoundDanmaku implements Listener {
    private static final NamespacedKey KEY = Ids.namespacedKey("bound_danmaku");
    private static final String LABEL = "message.reverie_dreams.strength.bound";
    private static final int MAX_STACK_BYTES = 65_536;
    private final DanmakuService service;

    BoundDanmaku(DanmakuService service) { this.service = service; }

    public static boolean has(ItemStack host) {
        return host != null && !host.isEmpty() && host.getPersistentDataContainer().has(KEY);
    }

    public static boolean host(ItemStack item, DanmakuRules rules) {
        if (item == null || item.getAmount() != 1 || item.getMaxStackSize() != 1 || rules.type(item) != null) return false;
        var type = item.getType();
        return item.hasData(DataComponentTypes.TOOL) || item.hasData(DataComponentTypes.WEAPON)
                || item.hasData(DataComponentTypes.PIERCING_WEAPON) || item.hasData(DataComponentTypes.KINETIC_WEAPON)
                || type == Material.BOW || type == Material.CROSSBOW || Tag.ITEMS_ENCHANTABLE_WEAPON.isTagged(type)
                || Tag.ITEMS_ENCHANTABLE_MINING.isTagged(type) || Tag.ITEMS_ENCHANTABLE_TRIDENT.isTagged(type)
                || Tag.ITEMS_ENCHANTABLE_FISHING.isTagged(type);
    }

    private static boolean valid(ItemStack ammo, DanmakuRules rules) {
        if (ammo == null || ammo.getAmount() != 1 || has(ammo) || rules.type(ammo) == null) return false;
        // Unmodified CE stacks inherit their properties from the registered type.
        rules.properties(ammo);
        rules.upgrades(ammo);
        rules.trajectory(ammo);
        return true;
    }

    public static boolean canBind(ItemStack host, ItemStack ammo, DanmakuRules rules) {
        return !has(host) && host(host, rules) && valid(ammo, rules);
    }

    /** Null with has(host)==true means invalid data. Leave that item intact, never replace or refund it. */
    public static ItemStack read(ItemStack host, DanmakuRules rules) {
        if (!has(host) || !host(host, rules)) return null;
        try {
            var bytes = host.getPersistentDataContainer().get(KEY, PersistentDataType.BYTE_ARRAY);
            if (bytes == null || bytes.length == 0 || bytes.length > MAX_STACK_BYTES) return null;
            var ammo = ItemStack.deserializeBytes(bytes);
            return valid(ammo, rules) ? ammo : null;
        } catch (RuntimeException invalid) {
            return null;
        }
    }

    public static ItemStack with(ItemStack host, ItemStack ammo, DanmakuRules rules) {
        if (!host(host, rules) || (ammo != null && !valid(ammo, rules)))
            throw new IllegalArgumentException("Invalid danmaku binding");
        var result = host.clone();
        var lore = new ArrayList<Component>();
        if (host.lore() != null) lore.addAll(host.lore());
        if (has(host)) lore.removeIf(line -> line instanceof TranslatableComponent t && LABEL.equals(t.key()));
        if (ammo == null) {
            result.editPersistentDataContainer(data -> data.remove(KEY));
        } else {
            var bytes = ammo.serializeAsBytes();
            if (bytes.length > MAX_STACK_BYTES) throw new IllegalArgumentException("Bound danmaku too large");
            result.editPersistentDataContainer(data -> data.set(KEY, PersistentDataType.BYTE_ARRAY, bytes));
            int max = ammo.getDataOrDefault(DataComponentTypes.MAX_DAMAGE, rules.type(ammo).durability());
            var shots = rules.properties(ammo).infinite() ? "∞" : Integer.toString(Math.max(0, max - ammo.getDataOrDefault(DataComponentTypes.DAMAGE, 0)));
            lore.add(Component.translatable(LABEL, ammo.effectiveName(), Component.text(shots))
                    .decoration(TextDecoration.ITALIC, false).color(NamedTextColor.AQUA));
        }
        result.lore(lore.isEmpty() ? null : lore);
        return result;
    }

    // Sneaking takes precedence over a tool's own use. An ordinary click yields to other use actions first.
    @EventHandler(priority = EventPriority.LOWEST)
    public void forced(PlayerInteractEvent event) {
        if (event.getPlayer().isSneaking()) interact(event, true);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void fallback(PlayerInteractEvent event) {
        if (!event.getPlayer().isSneaking()) interact(event, false);
    }

    private void interact(PlayerInteractEvent event, boolean forced) {
        var player = event.getPlayer();
        var hand = event.getHand();
        if (!event.getAction().isRightClick() || hand == null || !has(event.getItem())
                || event.useItemInHand() == Event.Result.DENY || player.isDead() || player.getGameMode() == GameMode.SPECTATOR) return;
        var host = player.getInventory().getItem(hand);
        if (!host.equals(event.getItem()) || WeaponMaintenance.disabled(host) || player.hasCooldown(host)) return;
        if (!forced && (player.hasActiveItem() || hand == EquipmentSlot.HAND && !player.getInventory().getItemInOffHand().isEmpty()
                || nativeUse(host, event))) return;
        event.setCancelled(true);
        var ammo = read(host, service.rules());
        if (ammo != null) service.fireBound(player, hand, host, ammo);
    }

    /** CE also dispatches its item behavior directly. A binding owns that use even if its round is cooling down. */
    public static DanmakuService.FireResult forcedCast(Player player, EquipmentSlot hand) {
        if (!player.isSneaking()) return null;
        var host = player.getInventory().getItem(hand);
        if (!has(host)) return null;
        var service = DanmakuModule.service();
        var ammo = read(host, service.rules());
        if (ammo == null || player.isDead() || player.getGameMode() == GameMode.SPECTATOR || WeaponMaintenance.disabled(host))
            return new DanmakuService.FireResult(DanmakuService.FireStatus.INVALID_PROPERTIES, List.of(), 0);
        if (player.hasCooldown(host))
            return new DanmakuService.FireResult(DanmakuService.FireStatus.COOLDOWN, List.of(), player.getCooldown(host));
        return service.fireBound(player, hand, host, ammo);
    }

    private static boolean nativeUse(ItemStack host, PlayerInteractEvent event) {
        var type = host.getType();
        if (SpecialWeaponsModule.hasNativeCast(host)) return true;
        if (host.hasData(DataComponentTypes.CONSUMABLE) || host.hasData(DataComponentTypes.BLOCKS_ATTACKS)
                || host.hasData(DataComponentTypes.KINETIC_WEAPON) || type == Material.BOW || type == Material.CROSSBOW
                || type == Material.TRIDENT || type == Material.FISHING_ROD) return true;
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return false;
        if (SpecialWeaponsModule.hasNativeBlockUse(host)) return true;
        return event.getClickedBlock() == null || event.getClickedBlock().getType().isInteractable()
                || Tag.ITEMS_AXES.isTagged(type) || Tag.ITEMS_HOES.isTagged(type) || Tag.ITEMS_SHOVELS.isTagged(type)
                || type == Material.SHEARS;
    }
}
