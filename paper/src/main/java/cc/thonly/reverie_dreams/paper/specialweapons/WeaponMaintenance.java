package cc.thonly.reverie_dreams.paper.specialweapons;

import cc.thonly.reverie_dreams.paper.util.Ids;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.LinkedHashSet;
import java.util.List;

/** Mirrors WeaponMaintenance and the broken-item guards in ItemStackMixin/PlayerEntityMixin. */
public final class WeaponMaintenance implements Listener {
    private static final String MOD = Ids.MOD_ID + ":";

    private static String local(ItemStack stack) {
        String id = SpecialWeaponsModule.id(stack);
        return id.startsWith(MOD) ? id.substring(MOD.length()) : "";
    }

    static boolean keepsBroken(String path) {
        return switch (path) {
            case "hakurei_cane", "wind_blessing_cane", "vaisravanas_pagoda", "horai-dama_no_eda",
                    "yuka_flower_umbrella", "ibukiho", "sword_of_hisou", "manpozuchi", "gungnir", "nue_trident",
                    "levatin", "rokanken", "hakuroken", "papilio_pattern_fan", "maple_leaf_fan",
                    "trumpet_gun", "treasure_hunting_rod", "death_scythe", "time_stop_clock", "sunflower", "bagua_furnace" -> true;
            default -> LunarWeaponType.weapon(path) != null;
        };
    }

    public static boolean disabled(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        int max = stack.getDataOrDefault(DataComponentTypes.MAX_DAMAGE, 0);
        return max > 0 && stack.getDataOrDefault(DataComponentTypes.DAMAGE, 0) >= max && keepsBroken(local(stack));
    }

    /** Custom ingredients in REPAIRABLE are represented by CE's anvil_repair_item in the client pack. */
    static List<String> customIngredients(String path) {
        if (LunarWeaponType.weapon(path) != null || path.equals("yuka_flower_umbrella"))
            return List.of(MOD + "silver_ingot");
        return switch (path) {
            case "hakuroken", "rokanken" -> List.of(MOD + "silver_block");
            case "iron_bar", "oni_iron_bar" -> List.of(MOD + "oni_horn");
            case "horai-dama_no_eda" -> List.of(MOD + "red_orb_block", MOD + "yellow_orb_block",
                    MOD + "blue_orb_block", MOD + "green_orb_block", MOD + "purple_orb_block");
            case "sunflower", "bagua_furnace", "magic_broom" -> List.of(MOD + "power_block");
            case "sword_of_hisou" -> List.of(MOD + "ingredient/peach");
            default -> List.of();
        };
    }

    /** Additional strength-table inputs precede the normal repair materials. Never match a CE carrier as vanilla. */
    public static List<String> materials(ItemStack host, boolean bound) {
        String path = local(host);
        if (!keepsBroken(path) && !path.equals("iron_bar") && !path.equals("oni_iron_bar")
                && !path.equals("magic_broom")) return List.of();
        var choices = new LinkedHashSet<String>();
        if (LunarWeaponType.weapon(path) != null) choices.add(MOD + "lunar_signal_coil");
        if (path.equals("hakurei_cane") || path.equals("wind_blessing_cane")) {
            choices.add(MOD + "purifying_ofuda");
            choices.add(MOD + "boundary_ofuda");
        }
        if (path.equals("ibukiho")) choices.add(MOD + "oni_horn");
        if (path.equals("sunflower") || path.equals("bagua_furnace") || path.equals("magic_broom"))
            choices.add(MOD + "dream_crystal_fragment");
        choices.addAll(customIngredients(path));
        var nativeSet = host.getData(DataComponentTypes.REPAIRABLE);
        if (nativeSet != null) for (var type : nativeSet.types()) choices.add(type.key().asString());
        if (bound) {
            choices.remove(MOD + "power");
            choices.remove(MOD + "power_block");
        }
        return List.copyOf(choices);
    }

    public static void hurt(Player player, EquipmentSlot hand, int amount) {
        if (amount > 0 && player.getGameMode() != GameMode.CREATIVE && !disabled(player.getInventory().getItem(hand)))
            player.damageItemStack(hand, amount);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void keep(PlayerItemDamageEvent event) {
        // Paper passes the live CraftItemStack mirror after applying durability enchantments.
        var item = event.getItem();
        int max = item.getDataOrDefault(DataComponentTypes.MAX_DAMAGE, 0);
        int old = item.getDataOrDefault(DataComponentTypes.DAMAGE, 0);
        if (max <= 0 || event.getDamage() <= 0 || event.getDamage() < max - old || !keepsBroken(local(item))) return;
        item.setData(DataComponentTypes.DAMAGE, max);
        event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void attack(PrePlayerAttackEntityEvent event) {
        if (disabled(event.getPlayer().getInventory().getItemInMainHand())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void interact(PlayerInteractEvent event) {
        if (event.getAction().isRightClick() && disabled(event.getItem())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void interact(PlayerInteractEntityEvent event) {
        if (disabled(event.getPlayer().getInventory().getItem(event.getHand()))) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void interactAt(PlayerInteractAtEntityEvent event) { interact(event); }
}
