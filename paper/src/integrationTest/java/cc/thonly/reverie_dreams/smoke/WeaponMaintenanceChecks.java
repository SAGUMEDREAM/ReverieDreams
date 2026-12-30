package cc.thonly.reverie_dreams.smoke;

import cc.thonly.reverie_dreams.paper.danmaku.BoundDanmaku;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuModule;
import cc.thonly.reverie_dreams.paper.danmakucrafting.DanmakuCraftingModule;
import cc.thonly.reverie_dreams.paper.danmakucrafting.DanmakuCraftingRules;
import cc.thonly.reverie_dreams.paper.danmakucrafting.DanmakuTableController;
import cc.thonly.reverie_dreams.paper.specialweapons.LunarWeaponType;
import cc.thonly.reverie_dreams.paper.specialweapons.WeaponMaintenance;
import cc.thonly.reverie_dreams.paper.util.Ids;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;
import java.util.function.BiConsumer;

final class WeaponMaintenanceChecks {
    private WeaponMaintenanceChecks() {}

    static void verify(BiConsumer<Boolean, String> check, DanmakuTableController strength) {
        var rules = DanmakuModule.service().rules();
        for (var type : LunarWeaponType.values()) {
            var weapon = item(type.itemPath());
            check.accept(max(weapon) == 1200 && damage(weapon) == 0 && WeaponMaintenance.materials(weapon, false)
                    .equals(List.of("reverie_dreams:lunar_signal_coil", "reverie_dreams:silver_ingot")),
                    "Weapon maintenance has both source lunar repair materials and 1200 uses " + type);
        }
        for (String pair : List.of("lunar_type_3_shotgun silver_ingot", "lunar_type_1_rifle lunar_signal_coil",
                "trumpet_gun minecraft:gold_ingot", "time_stop_clock minecraft:gold_ingot", "papilio_pattern_fan minecraft:red_wool",
                "maple_leaf_fan minecraft:gold_ingot", "hakuroken silver_block", "rokanken silver_block",
                "levatin minecraft:netherite_ingot", "death_scythe minecraft:netherite_ingot", "iron_bar minecraft:iron_block",
                "oni_iron_bar oni_horn", "treasure_hunting_rod minecraft:diamond", "sunflower power_block",
                "magic_broom power_block", "magic_broom dream_crystal_fragment",
                "bagua_furnace power_block", "bagua_furnace dream_crystal_fragment",
                "sunflower dream_crystal_fragment", "hakurei_cane minecraft:iron_ingot", "hakurei_cane purifying_ofuda",
                "hakurei_cane boundary_ofuda", "horai-dama_no_eda red_orb_block", "horai-dama_no_eda blue_orb_block",
                "horai-dama_no_eda yellow_orb_block", "horai-dama_no_eda green_orb_block",
                "horai-dama_no_eda purple_orb_block", "yuka_flower_umbrella silver_ingot",
                "sword_of_hisou ingredient/peach", "ibukiho minecraft:nether_wart_block",
                "ibukiho minecraft:warped_wart_block", "ibukiho oni_horn", "wind_blessing_cane minecraft:iron_ingot",
                "wind_blessing_cane purifying_ofuda", "wind_blessing_cane boundary_ofuda",
                "vaisravanas_pagoda minecraft:blaze_powder", "gungnir minecraft:netherite_ingot",
                "nue_trident minecraft:netherite_ingot", "manpozuchi minecraft:gold_ingot")) {
            var names = pair.split(" ");
            var host = item(names[0]);
            int max = max(host);
            host.setData(DataComponentTypes.DAMAGE, max);
            boolean retained = !names[0].endsWith("iron_bar") && !names[0].equals("magic_broom");
            check.accept(max > 0 && WeaponMaintenance.disabled(host) == retained,
                    "Weapon maintenance keeps only source persistent weapons " + names[0]);
            var material = names[1].startsWith("minecraft:") ? new ItemStack(Material.matchMaterial(names[1])) : item(names[1]);
            strength.offer(0, host);
            strength.offer(1, material.asQuantity(2));
            var plan = strength.preview();
            check.accept(plan != null && plan.levels() == 1 && plan.recipeId().equals("reverie_dreams:strengthen/repair"),
                    "Weapon maintenance accepts " + pair + " choices=" + WeaponMaintenance.materials(host, false));
            var result = strength.craft().output();
            check.accept(damage(result) == max - (int) Math.ceil(max * .25) && !WeaponMaintenance.disabled(result)
                            && strength.take(1, 64).getAmount() == 1 && strength.preview() == null,
                    "Weapon maintenance restores a rounded-up quarter and consumes one " + pair);
        }
        var trumpet = item("trumpet_gun");
        trumpet.setData(DataComponentTypes.DAMAGE, 8);
        check.accept(plan(trumpet, new ItemStack(Material.GOLD_BLOCK)) == null &&
                plan(item("trumpet_gun"), new ItemStack(Material.GOLD_INGOT)) == null,
                "Weapon maintenance rejects stale gold-block repair and full weapon");
        var host = item("hakuroken");
        host.editMeta(meta -> meta.displayName(Component.text("Host")));
        host.setData(DataComponentTypes.DAMAGE, 301);
        var ammo = upgraded();
        check.accept(!BoundDanmaku.canBind(item("time_stop_clock"), ammo, rules)
                        && !BoundDanmaku.canBind(new ItemStack(Material.PAPER), ammo, rules)
                        && !BoundDanmaku.canBind(ammo, ammo, rules)
                        && !BoundDanmaku.canBind(host, ammo.asQuantity(2), rules)
                        && BoundDanmaku.canBind(new ItemStack(Material.BOW), ammo, rules)
                        && BoundDanmaku.canBind(new ItemStack(Material.DIAMOND_PICKAXE), ammo, rules),
                "Bound danmaku requires a single weapon/tool and one genuine bullet");
        var bind = plan(host, ammo);
        check.accept(bind != null && bind.levels() == 2 && bind.returns().isEmpty(), "Bound danmaku costs two levels");
        var bound = ItemStack.deserializeBytes(bind.output().serializeAsBytes());
        check.accept(ammo.equals(BoundDanmaku.read(bound, rules)) && plan(bound, ammo) == null,
                "Bound danmaku preserves name, colour, rank, trajectory and wear without nesting");
        var fixed = plan(bound, item("silver_block")).output();
        check.accept(damage(fixed) == 76 && ammo.equals(BoundDanmaku.read(fixed, rules)),
                "Weapon maintenance does not consume bound ammunition");
        var refill = plan(bound, item("power"));
        var expected = ammo.clone();
        expected.setData(DataComponentTypes.DAMAGE, damage(ammo) - 84);
        check.accept(refill.levels() == 1 && expected.equals(BoundDanmaku.read(refill.output(), rules))
                        && damage(refill.output()) == damage(host), "Bound Power refill acts on ammo alone");
        var full = plan(refill.output(), item("power_block"));
        check.accept(full.levels() == 2 && damage(BoundDanmaku.read(full.output(), rules)) == 0
                        && plan(full.output(), item("power")) == null && plan(full.output(), item("power_block")) == null,
                "Bound Power block completely refills once");
        var bad = new ItemStack(Material.SHEARS);
        bad.setData(DataComponentTypes.DAMAGE, max(bad));
        check.accept(plan(bound, bad) == null, "Bound danmaku rejects broken shears");
        var invalid = host.clone();
        invalid.editPersistentDataContainer(data -> data.set(Ids.namespacedKey("bound_danmaku"), PersistentDataType.STRING, "bad"));
        check.accept(plan(invalid, ammo) == null && plan(invalid, new ItemStack(Material.SHEARS)) == null
                        && plan(invalid, item("silver_block")) == null, "Malformed binding is never overwritten or refunded");
        var shears = new ItemStack(Material.SHEARS);
        shears.setData(DataComponentTypes.DAMAGE, max(shears) - 1);
        strength.offer(0, bound);
        strength.offer(1, shears);
        var unbind = strength.craft();
        check.accept(host.equals(unbind.output()) && unbind.returns().equals(List.of(ammo))
                        && strength.item(1) == null && strength.preview() == null,
                "Bound danmaku returns both items exactly once and spends the final shears durability");
    }

    static ItemStack upgraded() {
        var ammo = DanmakuModule.service().rules().create("leaf", "green");
        ammo = plan(ammo, new ItemStack(Material.GUNPOWDER, 4)).output();
        ammo = plan(ammo, DanmakuCraftingModule.rules().createTemplate("ramp_shot")).output();
        ammo.editMeta(meta -> meta.displayName(Component.text("Saved leaf")));
        ammo.setData(DataComponentTypes.DAMAGE, max(ammo) - 1);
        return ammo;
    }

    static int max(ItemStack item) { return item.getDataOrDefault(DataComponentTypes.MAX_DAMAGE, 0); }
    static int damage(ItemStack item) { return item.getDataOrDefault(DataComponentTypes.DAMAGE, 0); }
    static ItemStack item(String path) { return DanmakuCraftingRules.create("reverie_dreams:" + path); }

    static DanmakuCraftingRules.Plan plan(ItemStack subject, ItemStack material) {
        return DanmakuCraftingModule.rules().strengthen(new ItemStack[]{subject, material});
    }
}
