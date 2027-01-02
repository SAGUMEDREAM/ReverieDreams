package cc.thonly.reverie_dreams.paper.spellcard;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpellcardPackTest {
    private final Path ce = Path.of(System.getProperty("craftengine.packDirectory"));
    private final Path pack = ce.resolve("resourcepack/assets/reverie_dreams");
    private final Path common = Path.of(System.getProperty("mod.sourceDirectory"));
    private final Path generated = common.resolve("generated/resources/assets/reverie_dreams");
    private final Path originals = common.resolve("main/resources/assets/reverie_dreams");

    @Test void onlyTheTwoCardCarriersHaveAUseBehaviour() throws IOException {
        var yaml = YamlConfiguration.loadConfiguration(ce.resolve("configuration/spellcards.yml").toFile());
        var items = yaml.getConfigurationSection("items");
        assertNotNull(items);
        assertEquals(6, items.getKeys(false).size());
        for (var id : List.of("spellcard", "combat_technique")) {
            assertEquals("reverie_dreams:pattern", items.getString("reverie_dreams:" + id + ".behavior.type"));
        }
        for (var id : List.of("big_laser", "short_laser", "lunatic_moon", "familiar")) {
            assertTrue(items.contains("reverie_dreams:danmaku/" + id + ".model"));
            assertFalse(items.contains("reverie_dreams:danmaku/" + id + ".behavior"));
        }
        String base = "reverie_dreams:spellcard.";
        assertEquals(3, items.getInt(base + "data.components.minecraft:max_damage"));
        assertEquals(1, items.getInt(base + "data.components.minecraft:max_stack_size"));
        assertEquals(0xFFFFFF, items.getInt(base + "data.components.minecraft:dyed_color"));
        var fallback = json(generated.resolve("items/spellcard.json")).getAsJsonObject("model").getAsJsonObject("fallback");
        assertEquals(fallback.get("property").getAsString(), items.getString(base + "model.property"));
        assertEquals(fallback.get("component").getAsString(), items.getString(base + "model.component"));
        for (String side : List.of("on_false", "on_true")) {
            assertEquals(fallback.getAsJsonObject(side).get("model").getAsString(),
                    items.getString(base + "model." + side + ".model"));
        }
        assertFalse(Files.exists(pack.resolve("items/spellcard.json")), "CE generates the vanilla fallback");
    }

    @Test void allHiddenDisplayModelsAndTexturesComeFromCommon() throws IOException {
        for (var type : List.of("laser", "big_laser", "short_laser", "lunatic_moon", "familiar")) {
            boolean dyed = type.equals("familiar") || type.equals("short_laser");
            for (var suffix : dyed ? List.of("", "_dyed") : List.of("")) {
                var model = Path.of("models/item/danmaku/" + type + suffix + ".json");
                var source = Files.exists(originals.resolve(model)) ? originals : generated;
                assertEquals(json(source.resolve(model)), json(pack.resolve(model)));
                for (var value : json(pack.resolve(model)).getAsJsonObject("textures").entrySet()) {
                    var path = Path.of("textures/" + value.getValue().getAsString().split(":")[1] + ".png");
                    assertEquals(-1, Files.mismatch(originals.resolve(path), pack.resolve(path)), path.toString());
                }
            }
        }
    }

    @Test void standaloneSelectorsAndLayersMatchEveryDispatchCase() throws IOException {
        var cases = json(generated.resolve("items/spellcard.json")).getAsJsonObject("model").getAsJsonArray("cases");
        var languages = new TreeMap<String, JsonObject>();
        var source = new TreeMap<String, JsonObject>();
        for (String locale : List.of("en_us", "zh_cn", "zh_tw", "ja_jp")) {
            var file = "lang/" + locale + ".json";
            languages.put(locale, json(pack.resolve(file)));
            source.put(locale, json(generated.resolve(file)));
        }
        var seen = new HashSet<String>();
        for (var row : cases) {
            var variant = row.getAsJsonObject();
            String key = variant.get("when").getAsString();
            assertTrue(seen.add(key), key);
            assertTrue(key.matches("reverie_dreams:touhou/th[0-9]+/[a-z0-9_]+"), key);
            String path = "spellcard/" + key.split(":")[1];
            String selector = "items/" + path + ".json";
            String model = "models/item/" + path + ".json";
            String texture = "textures/item/" + path + ".png";
            assertEquals(variant.get("model"), json(pack.resolve(selector)).get("model"), key);
            assertEquals(-1L, Files.mismatch(generated.resolve(selector), pack.resolve(selector)), selector);
            assertEquals(-1L, Files.mismatch(generated.resolve(model), pack.resolve(model)), model);
            assertEquals(-1L, Files.mismatch(originals.resolve(texture), pack.resolve(texture)), texture);
            String label = "danmaku_pattern." + key.replace(':', '.').replace('/', '.');
            for (Map.Entry<String, JsonObject> locale : languages.entrySet()) {
                var expected = source.get(locale.getKey()).get(label);
                assertNotNull(expected, label);
                assertEquals(expected, locale.getValue().get(label), locale.getKey() + " " + label);
            }
        }
        assertFalse(seen.isEmpty());
        try (var files = Files.walk(pack.resolve("items/spellcard"))) {
            assertEquals(seen.size(), files.filter(Files::isRegularFile).count());
        }
    }

    private static JsonObject json(Path path) throws IOException {
        try (var reader = Files.newBufferedReader(path)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }
}
