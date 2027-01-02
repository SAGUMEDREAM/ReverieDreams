package cc.thonly.reverie_dreams.paper.specialweapons;

import com.google.gson.JsonParser;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WeaponMaintenanceTest {
    @Test void includesAllLunarTypesWithoutClaimingAnotherNamespace() {
        for (var type : LunarWeaponType.values()) {
            assertEquals(type, LunarWeaponType.weapon(type.itemPath()));
            assertEquals(type, LunarWeaponType.weapon(type.itemId()));
            assertNull(LunarWeaponType.weapon("addon:" + type.itemPath()));
            assertNull(LunarWeaponType.magazine("addon:" + type.magazinePath()));
            assertTrue(WeaponMaintenance.keepsBroken(type.itemPath()));
            assertFalse(WeaponMaintenance.keepsBroken(type.magazinePath()));
        }
        assertNull(LunarWeaponType.weapon("reverie_dreams:weapon_of_the_moon"));
        assertNull(LunarWeaponType.magazine("reverie_dreams:magazine"));
        assertTrue(WeaponMaintenance.keepsBroken("trumpet_gun"));
        assertTrue(WeaponMaintenance.keepsBroken("sunflower"));
        assertTrue(WeaponMaintenance.keepsBroken("bagua_furnace"));
        assertFalse(WeaponMaintenance.keepsBroken("magic_broom"));
        assertTrue(WeaponMaintenance.keepsBroken("hakurei_cane"));
        assertTrue(WeaponMaintenance.keepsBroken("horai-dama_no_eda"));
        assertTrue(WeaponMaintenance.keepsBroken("wind_blessing_cane"));
        assertTrue(WeaponMaintenance.keepsBroken("vaisravanas_pagoda"));
        assertTrue(WeaponMaintenance.keepsBroken("gungnir"));
        assertTrue(WeaponMaintenance.keepsBroken("nue_trident"));
        assertTrue(WeaponMaintenance.keepsBroken("manpozuchi"));
        assertFalse(WeaponMaintenance.keepsBroken("knife"));
        assertFalse(WeaponMaintenance.keepsBroken("iron_bar"));
        assertFalse(WeaponMaintenance.keepsBroken("oni_iron_bar"));
        assertFalse(WeaponMaintenance.keepsBroken("crossing_chisel"));
    }

    @Test void assembledGunsKeepNativeDurabilityAndCorrectTrumpetMaterial() throws Exception {
        var file = Path.of(System.getProperty("craftengine.packDirectory"), "configuration", "specialweapons.yml");
        var config = new YamlConfiguration();
        config.load(file.toFile());
        var items = config.getConfigurationSection("items");
        assertNotNull(items);
        for (var type : LunarWeaponType.values()) {
            String prefix = type.itemId() + ".data.components.";
            assertEquals(type.shotInterval() / 20.0, items.getDouble(prefix + "minecraft:use_cooldown.seconds"), .00001);
            assertTrue(items.getStringList(type.itemId() + ".data.lore").contains(
                    "<!i><lang:item.tooltip.magazine.loaded:0:" + type.capacity() + ">"));
            assertTrue(items.getStringList(type.magazineId() + ".data.lore").contains(
                    "<!i><lang:item.tooltip.magazine.rounds:" + type.capacity() + ":" + type.capacity() + ">"));
            String recipe = type == LunarWeaponType.RIFLE ? "reverie_dreams:magazine" : type.magazineId();
            var modifiers = config.getMapList("recipes." + recipe + ".result.post_processors");
            assertEquals(1, modifiers.size(), recipe);
            var data = (Map<?, ?>) modifiers.getFirst().get("data");
            var lore = (List<?>) data.get("lore");
            assertTrue(lore.contains("<!i><lang:item.tooltip.magazine.rounds:0:" + type.capacity() + ">"), recipe);
            assertEquals(1200, items.getInt(prefix + "minecraft:max_damage"));
            assertEquals(0, items.getInt(prefix + "minecraft:damage", -1));
        }
        assertFalse(items.contains("reverie_dreams:weapon_of_the_moon"));
        assertFalse(items.contains("reverie_dreams:magazine"));
        assertEquals(List.of("minecraft:gold_ingot"),
                items.getStringList("reverie_dreams:trumpet_gun.data.components.minecraft:repairable.items"));
    }

    @Test void rightClickVolleysHaveIndependentCooldownsAndASingleHandler() throws Exception {
        var dir = Path.of(System.getProperty("craftengine.packDirectory"), "configuration");
        for (var id : List.of("papilio_pattern_fan", "trumpet_gun", "sunflower")) {
            var config = new YamlConfiguration();
            config.load(dir.resolve(id.equals("papilio_pattern_fan") ? "specialitems.yml" : "specialweapons.yml").toFile());
            var section = config.getConfigurationSection("items.reverie_dreams:" + id);
            assertNotNull(section);
            var data = section.getConfigurationSection("data.components");
            assertNotNull(data);
            String group = "minecraft:use_cooldown.";
            assertEquals("reverie_dreams:" + id, data.getString(group + "cooldown_group"));
            assertEquals(switch (id) { case "papilio_pattern_fan" -> 60; case "trumpet_gun" -> 10; default -> 50; },
                    Math.round(20 * data.getDouble(group + "seconds")));
            assertEquals(id.equals("sunflower"), section.contains("behavior"));
            if (id.equals("papilio_pattern_fan")) {
                assertEquals(370, data.getInt("minecraft:max_damage"));
                assertEquals("#minecraft:wool", data.getString("minecraft:repairable.items"));
                assertEquals(1, data.getInt("minecraft:weapon.item_damage_per_attack"));
                assertTrue(section.getStringList("data.lore").getFirst().contains("papilio_pattern_fan.description.0"));
            }
        }
    }

    @Test void altarSwordsUseNativeComponentsAndSeparateCooldownGroups() throws Exception {
        var file = Path.of(System.getProperty("craftengine.packDirectory"), "configuration", "relics.yml");
        var config = new YamlConfiguration();
        config.load(file.toFile());
        for (String id : List.of("hakurei_cane", "horai-dama_no_eda", "knife", "wind_blessing_cane")) {
            String key = "reverie_dreams:" + id;
            var item = config.getConfigurationSection("items." + key);
            assertNotNull(item);
            assertEquals("iron_sword", item.getString("material"));
            var data = item.getConfigurationSection("data.components");
            assertNotNull(data);
            var attributes = data.getMapList("minecraft:attribute_modifiers");
            assertEquals(id.equals("knife") ? 5 : 4.5, ((Number) attributes.get(0).get("amount")).doubleValue());
            assertEquals(id.equals("knife") ? -1.6f : -2.4f, ((Number) attributes.get(1).get("amount")).floatValue());
            assertEquals(1, data.getInt("minecraft:weapon.item_damage_per_attack"));
            assertEquals(key, data.getString("minecraft:use_cooldown.cooldown_group"));
            assertEquals(switch (id) { case "hakurei_cane" -> 5; case "knife" -> 40; case "wind_blessing_cane" -> 7200; default -> 100; },
                    (int) (20 * data.getDouble("minecraft:use_cooldown.seconds")));
        }
    }

    @Test void blessingSpendsSaturationFirstAndRoundsUpOnlyTheRemainder() {
        assertEquals(16, WindBlessing.remainingFood(16, 7));
        assertEquals(16, WindBlessing.remainingFood(16, 5));
        assertEquals(13, WindBlessing.remainingFood(16, 2.5f));
        assertEquals(0, WindBlessing.remainingFood(2, 0));
        assertEquals(0, WindBlessing.remainingFood(0, 5));
    }

    @Test void pagodaPreservesRepairMaterialAndUnlistedVisual() throws Exception {
        var file = Path.of(System.getProperty("craftengine.packDirectory"), "configuration", "relics.yml");
        var config = new YamlConfiguration();
        config.load(file.toFile());
        var data = config.getConfigurationSection("items.reverie_dreams:vaisravanas_pagoda.data.components");
        assertNotNull(data);
        assertEquals(250, data.getInt("minecraft:max_damage"));
        assertEquals(tag("vaisravanas_pagoda_materials"), data.getStringList("minecraft:repairable.items"));
        assertEquals("reverie_dreams:item/danmaku/laser", config.getString("items.reverie_dreams:danmaku/laser.model"));
        assertFalse(config.contains("items.reverie_dreams:danmaku/laser.behavior"));
        assertEquals(List.of("reverie_dreams:tick_wave"),
                config.getStringList("sounds.reverie_dreams:tick_wave.sounds"));
    }

    @Test void thrownWeaponsReflectFinalToolAndSpearComponents() throws Exception {
        var file = Path.of(System.getProperty("craftengine.packDirectory"), "configuration", "relics.yml");
        var config = new YamlConfiguration();
        config.load(file.toFile());
        for (String name : List.of("gungnir", "nue_trident")) {
            boolean spear = name.equals("gungnir");
            var item = config.getConfigurationSection("items.reverie_dreams:" + name);
            assertNotNull(item);
            assertEquals("minecraft:display_context", item.getString("model.property"));
            assertEquals("minecraft:using_item", item.getString("model.fallback.property"));
            var data = item.getConfigurationSection("data.components");
            assertNotNull(data);
            assertEquals(spear ? 1561 : 450, data.getInt("minecraft:max_damage"));
            assertEquals(spear ? 11 : 1, data.getInt("minecraft:enchantable.value"));
            assertEquals("#minecraft:netherite_tool_materials", data.getString("minecraft:repairable.items"));
            var modifiers = data.getMapList("minecraft:attribute_modifiers");
            assertEquals(spear ? 5.8f : 9f, ((Number) modifiers.get(0).get("amount")).floatValue());
            assertEquals(spear ? 1f / .95f - 4f : -2.8f, ((Number) modifiers.get(1).get("amount")).floatValue());
            assertEquals(spear ? 1 : 2, data.getInt("minecraft:weapon.item_damage_per_attack"));
            if (spear) {
                var kinetic = data.getConfigurationSection("minecraft:kinetic_weapon");
                assertNotNull(kinetic);
                assertEquals(10, kinetic.getInt("delay_ticks"));
                assertEquals(52, kinetic.getInt("dismount_conditions.max_duration_ticks"));
                assertEquals(135, kinetic.getInt("knockback_conditions.max_duration_ticks"));
                assertEquals(325, kinetic.getInt("damage_conditions.max_duration_ticks"));
                assertEquals(1.3, kinetic.getDouble("damage_multiplier"));
                assertEquals(19, data.getInt("minecraft:swing_animation.duration"));
            } else {
                assertEquals(3600, data.getDouble("minecraft:consumable.consume_seconds"));
                assertFalse(data.getBoolean("minecraft:tool.can_destroy_blocks_in_creative"));
                var rules = data.getMapList("minecraft:tool.rules");
                assertEquals(2, rules.size());
                assertEquals(List.of("minecraft:bedrock", "minecraft:barrier"), rules.getFirst().get("blocks"));
                assertEquals(Boolean.FALSE, rules.getFirst().get("correct_for_drops"));
                assertEquals(4.5, rules.getLast().get("speed"));
            }
        }
    }

    @Test void broomIsRepairableSwordWithDistinctRideModel() throws Exception {
        var file = Path.of(System.getProperty("craftengine.packDirectory"), "configuration", "relics.yml");
        var config = new YamlConfiguration();
        config.load(file.toFile());
        var key = "reverie_dreams:magic_broom";
        var data = config.getConfigurationSection("items." + key + ".data.components");
        assertNotNull(data);
        assertEquals(600, data.getInt("minecraft:max_damage"));
        assertEquals(10, data.getInt("minecraft:enchantable.value"));
        assertEquals(1, data.getInt("minecraft:weapon.item_damage_per_attack"));
        var attributes = data.getMapList("minecraft:attribute_modifiers");
        assertEquals(3, ((Number) attributes.getFirst().get("amount")).doubleValue());
        assertEquals(-2.4f, ((Number) attributes.getLast().get("amount")).floatValue());
        assertFalse(data.contains("minecraft:use_cooldown"));
        assertEquals("reverie_dreams:item/holder/magic_broom_display",
                config.getString("items.reverie_dreams:holder/magic_broom_display.model"));
    }

    @Test void malletAndDecoyRetainToolRulesAndIndependentCooldown() throws Exception {
        var file = Path.of(System.getProperty("craftengine.packDirectory"), "configuration", "relics.yml");
        var config = new YamlConfiguration();
        config.load(file.toFile());
        var mallet = config.getConfigurationSection("items.reverie_dreams:manpozuchi.data.components");
        assertNotNull(mallet);
        assertEquals(59, mallet.getInt("minecraft:max_damage"));
        assertEquals("#minecraft:gold_tool_materials", mallet.getString("minecraft:repairable.items"));
        var rules = mallet.getMapList("minecraft:tool.rules");
        assertEquals("#minecraft:incorrect_for_wooden_tool", rules.getFirst().get("blocks"));
        assertEquals("#minecraft:mineable/pickaxe", rules.getLast().get("blocks"));
        assertEquals(2, ((Number) rules.getLast().get("speed")).floatValue());
        var key = "reverie_dreams:cursed_decoy_doll";
        var cooldown = config.getConfigurationSection("items." + key + ".data.components.minecraft:use_cooldown");
        assertNotNull(cooldown);
        assertEquals(key, cooldown.getString("cooldown_group"));
        assertEquals(20, cooldown.getDouble("seconds"));
        assertFalse(config.contains("items.reverie_dreams:holder/cursed_decoy_display.behavior"));
    }

    @Test void parasolOnlyProtectsAgainstMovingShotsWithinItsFrontArc() {
        var front = new Vector(0, 0, 1);
        var back = new Vector(0, 0, -1);
        var side = new Vector(1, 0, .1);
        assertTrue(GuardWeapons.approaching(front, front, back));
        assertFalse(GuardWeapons.approaching(front, back, front));
        assertFalse(GuardWeapons.approaching(front, side, back));
        assertFalse(GuardWeapons.approaching(front, front, front));
        assertFalse(GuardWeapons.approaching(front, front, new Vector()));
        assertFalse(GuardWeapons.approaching(front, front, new Vector(1, 0, 0)));
        assertFalse(GuardWeapons.approaching(front, new Vector(0, 0, .001), back));
    }

    @Test void customRepairInputsMatchCurrentModTags() throws IOException {
        for (var type : LunarWeaponType.values()) {
            assertEquals(tag("silver_tool_materials"), WeaponMaintenance.customIngredients(type.itemPath()));
        }
        assertEquals(tag("silver_block"), WeaponMaintenance.customIngredients("hakuroken"));
        assertEquals(tag("silver_block"), WeaponMaintenance.customIngredients("rokanken"));
        assertEquals(tag("silver_tool_materials"), WeaponMaintenance.customIngredients("yuka_flower_umbrella"));
        assertEquals(tag("peach"), WeaponMaintenance.customIngredients("sword_of_hisou"));
        assertEquals(tag("orb"), WeaponMaintenance.customIngredients("horai-dama_no_eda"));
        assertEquals(tag("power_block"), WeaponMaintenance.customIngredients("sunflower"));
        assertEquals(tag("power_block"), WeaponMaintenance.customIngredients("bagua_furnace"));
        assertEquals(tag("power_block"), WeaponMaintenance.customIngredients("magic_broom"));
        for (String id : List.of("iron_bar", "oni_iron_bar"))
            assertEquals(tag("iron_bar_materials").stream().filter(s -> !s.startsWith("minecraft:")).toList(),
                    WeaponMaintenance.customIngredients(id));
    }

    private static List<String> tag(String path) throws IOException {
        var file = Path.of(System.getProperty("mod.sourceDirectory"),
                "generated/resources/data/reverie_dreams/tags/item", path + ".json");
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject().getAsJsonArray("values").asList()
                .stream().map(e -> e.getAsString()).toList();
    }
}
