package cc.thonly.reverie_dreams.paper;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CraftEnginePackTest {
    private final Path pack = Path.of(System.getProperty("craftengine.packDirectory"));
    private final Path mod = Path.of(System.getProperty("mod.sourceDirectory"));
    private final Set<String> atlasSprites = new HashSet<>();

    @Test
    void contentUsesVanillaMaterialsAndResolvableCustomItemReferences() throws Exception {
        Set<String> itemIds = new HashSet<>();
        Map<String, Integer> itemTags = new LinkedHashMap<>();
        try (var files = Files.list(pack.resolve("configuration"))) {
            for (Path file : files.filter(path -> path.toString().endsWith(".yml")).toList()) {
                YamlConfiguration config = readYaml(file);
                ConfigurationSection items = config.getConfigurationSection("items");
                if (items == null) continue;
                for (String id : items.getKeys(false)) {
                    assertTrue(itemIds.add(id), "Duplicate custom item: " + id);
                    String material = items.getString(id + ".material");
                    assertNotNull(material, "Missing vanilla material: " + id);
                    assertNotNull(Material.matchMaterial(material), "Invalid vanilla material for " + id + ": " + material);
                    Object model = items.get(id + ".model");
                    assertNotNull(model, "Missing model: " + id);
                    assertTrue(checkModelDefinition(model) > 0, "No resolvable model paths: " + id);
                    for (String tag : items.getStringList(id + ".settings.tags")) {
                        itemTags.merge(tag, 1, Integer::sum);
                    }
                }
            }
        }
        assertTrue(itemIds.contains("reverie_dreams:silver_ingot"));
        assertTrue(itemIds.contains("reverie_dreams:silver_block"));
        assertTrue(itemIds.contains("reverie_dreams:chair"));

        for (ConfigurationSection recipe : recipes().values()) {
            if ("dye".equals(recipe.getString("type"))) {
                assertItemReference(itemIds, itemTags, recipe.getString("target"));
                assertItemReference(itemIds, itemTags, recipe.getString("dye"));
                continue;
            }
            assertItemReference(itemIds, itemTags, recipe.getString("result.id"));
            ConfigurationSection shaped = recipe.getConfigurationSection("ingredients");
            if (shaped != null) {
                for (String symbol : shaped.getKeys(false)) assertItemReference(itemIds, itemTags, shaped.getString(symbol));
            } else {
                for (String ingredient : recipe.getStringList("ingredients")) assertItemReference(itemIds, itemTags, ingredient);
                if (recipe.isString("ingredients")) assertItemReference(itemIds, itemTags, recipe.getString("ingredients"));
            }
            if (recipe.contains("ingredient")) assertItemReference(itemIds, itemTags, recipe.getString("ingredient"));
        }
    }

    @Test
    void migratedRecipesPreserveSourceInputsOutputsAndCookingSettings() throws Exception {
        Set<String> covered = new HashSet<>();
        for (var entry : recipes().entrySet()) {
            String id = entry.getKey();
            ConfigurationSection migrated = entry.getValue();
            // These deliberate adapters have no original JSON. Reference closure
            // and actual server crafting cover them separately from source parity.
            if (id.startsWith("reverie_dreams:compat/") || "dye".equals(migrated.getString("type"))) continue;
            // LunarArsenalRecipes uses the historical Minecraft namespace for these unlocks.
            String sourceId = id.matches("reverie_dreams:lunar_type_[2-5]_magazine")
                    ? id.replace("reverie_dreams:", "minecraft:") : id;
            assertTrue(covered.add(sourceId), "Duplicate source recipe: " + sourceId);
            JsonObject source = original("recipe", sourceId);
            String type = source.get("type").getAsString().substring("minecraft:".length()).replace("crafting_", "");
            assertEquals(type, migrated.getString("type"), id);
            JsonObject result = source.getAsJsonObject("result");
            assertEquals(result.get("id").getAsString(), migrated.getString("result.id"), id);
            assertEquals(result.has("count") ? result.get("count").getAsInt() : 1, migrated.getInt("result.count"), id);
            assertEquals(source.has("group") ? source.get("group").getAsString() : null, migrated.getString("group"), id);
            if (result.has("components")) {
                var components = result.getAsJsonObject("components");
                assertTrue(result.get("id").isJsonPrimitive(), id);
                var processors = migrated.getMapList("result.post_processors");
                assertEquals(1, processors.size(), id);
                assertEquals("apply_data", processors.getFirst().get("type"), id);
                var data = (Map<?, ?>) processors.getFirst().get("data");
                if (result.get("id").getAsString().equals("reverie_dreams:danmaku_trajectory_template")) {
                    assertEquals(Set.of("reverie_dreams:danmaku_properties", "reverie_dreams:danmaku_trajectory_config"), components.keySet(), id);
                    var pdc = (Map<?, ?>) data.get("pdc");
                    assertEquals(components.keySet(), pdc.keySet(), id);
                    for (String key : components.keySet())
                        assertEquals(components.get(key), JsonParser.parseString((String) pdc.get(key)), id);
                    assertEquals("<!i><lang:reverie_dreams." + id.substring(id.lastIndexOf('/') + 1) + ">", data.get("item_name"), id);
                } else {
                    assertEquals(Set.of("reverie_dreams:magazine_rounds"), components.keySet(), id);
                    assertEquals(Map.of("reverie_dreams:magazine_rounds", components.get("reverie_dreams:magazine_rounds").getAsInt()), data.get("pdc"), id);
                }
            } else {
                assertTrue(!migrated.contains("result.post_processors"), id);
            }
            if (source.has("cookingtime")) {
                assertEquals(source.get("cookingtime").getAsInt(), migrated.getInt("time"), id);
                assertEquals(source.get("experience").getAsDouble(), migrated.getDouble("experience"), 0.00001, id);
                assertEquals(source.get("ingredient").getAsString(), migrated.getString("ingredient"), id);
            } else if (type.equals("stonecutting")) {
                assertEquals(source.get("ingredient").getAsString(), migrated.getString("ingredients"), id);
            } else if (type.equals("shaped")) {
                var pattern = new ArrayList<String>();
                source.getAsJsonArray("pattern").forEach(value -> pattern.add(value.getAsString()));
                assertEquals(pattern, migrated.getStringList("pattern"), id);
                var actualKeys = migrated.getConfigurationSection("ingredients");
                assertNotNull(actualKeys, id);
                assertEquals(source.getAsJsonObject("key").keySet(), actualKeys.getKeys(false), id);
                for (var ingredient : source.getAsJsonObject("key").entrySet()) {
                    assertEquals(ingredient.getValue().getAsString(), actualKeys.getString(ingredient.getKey()), id);
                }
            } else {
                var ingredients = new ArrayList<String>();
                source.getAsJsonArray("ingredients").forEach(value -> ingredients.add(value.getAsString()));
                assertEquals(ingredients, migrated.getStringList("ingredients"), id);
            }
        }
        assertTrue(covered.containsAll(Set.of("reverie_dreams:ingredient/black_salt", "reverie_dreams:dream_pickaxe",
                "reverie_dreams:danmaku_recipe_creator", "reverie_dreams:paddy_field")));
        for (int i = 1; i <= 5; i++) {
            assertTrue(covered.contains(i == 1 ? "reverie_dreams:magazine" : "minecraft:lunar_type_" + i + "_magazine"));
            assertTrue(covered.contains("reverie_dreams:lunar_type_" + i + "_magazine_fill"));
        }
    }

    private JsonObject original(String folder, String id) throws IOException {
        var parts = id.split(":", 2);
        String path = "resources/data/" + parts[0] + "/" + folder + "/" + parts[1] + ".json";
        var sources = List.of(mod.resolve("generated").resolve(path), mod.resolve("main").resolve(path))
                .stream().filter(Files::isRegularFile).toList();
        assertEquals(1, sources.size(), "Expected one source for " + path);
        return JsonParser.parseString(Files.readString(sources.getFirst())).getAsJsonObject();
    }

    @Test
    void supportedStationRecipesMatchTheSource() throws IOException {
        verifyRows("danmakucrafting-domain", "tableRecipeIds", "danmaku_recipe", 432);
        verifyRows("danmakucrafting-domain", "shapeRecipeIds", "danmaku_shape_draw_recipe", 27);
        verifyRows("production-recipes", "barrel_recipes", "barrel_recipe", 46);
        verifyRows("kitchen-recipes", "recipes", "kitchen_recipe", 163);
        verifyRows("altar-recipes", "altarRecipeIds", "gensokyo_altar_recipe", 104);
        verifyRows("workshop-shared-assets", "grindingRecipeIds", "grinding_recipe", 21);
        verifyRows("workshop-shared-assets", "millingRecipeIds", "milling_recipe", 2);
        verifyRows("workshop-shared-assets", "herb_dryingRecipeIds", "herb_drying_recipe", 1);
    }

    private void verifyRows(String file, String group, String folder, int expected) throws IOException {
        try (var stream = getClass().getResourceAsStream("/migration/" + file + ".json")) {
            assertNotNull(stream);
            var domain = JsonParser.parseString(new String(stream.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
            Set<String> ids = new HashSet<>();
            for (var row : domain.getAsJsonArray(group)) {
                boolean linked = group.endsWith("RecipeIds");
                String id = linked ? row.getAsString() : row.getAsJsonObject().get("id").getAsString();
                assertTrue(ids.add(id), id);
                var source = original(folder, id);
                if (linked) {
                    var parts = id.split(":", 2);
                    String path = "/migration/data/" + parts[0] + "/" + folder + "/" + parts[1] + ".json";
                    try (var packed = getClass().getResourceAsStream(path)) {
                        assertNotNull(packed, path);
                        assertEquals(source, JsonParser.parseString(new String(packed.readAllBytes(), StandardCharsets.UTF_8)), id);
                    }
                } else {
                    source.addProperty("id", id);
                    assertEquals(source, row, id);
                }
            }
            assertEquals(expected, ids.size(), folder);
        }
    }

    @Test
    void ordinaryDanmakuMatchCombatRulesAndHaveDyeRecipes() throws Exception {
        var config = readYaml(pack.resolve("configuration/danmaku.yml")).getConfigurationSection("items");
        assertNotNull(config);
        var registered = recipes();
        try (var stream = getClass().getResourceAsStream("/migration/danmaku-domain.json")) {
            assertNotNull(stream);
            var domain = JsonParser.parseString(new String(stream.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
            var types = new LinkedHashMap<String, JsonObject>();
            for (var row : domain.getAsJsonArray("types")) {
                var type = row.getAsJsonObject();
                assertTrue(types.putIfAbsent(type.get("id").getAsString(), type) == null);
            }
            assertEquals(27, types.size());
            assertEquals(27, config.getKeys(false).size(), "one registered ID per type");
            assertEquals(domain.getAsJsonObject("items").keySet(), config.getKeys(false));
            for (var entry : domain.getAsJsonObject("items").entrySet()) {
                String id = entry.getKey();
                var item = entry.getValue().getAsJsonObject();
                var type = types.get(item.get("type").getAsString());
                assertNotNull(type, id);
                var components = config.getConfigurationSection(id + ".data.components");
                assertNotNull(components, id);
                assertEquals(type.get("durability").getAsInt(), components.getInt("minecraft:max_damage"), id);
                assertEquals(item.get("rgb").getAsInt(), components.getInt("minecraft:dyed_color"), id);
                assertEquals(id, registered.get(id.replace(":danmaku/", ":danmaku_dye/")).getString("target"), id);
            }
        }
    }

    private Map<String, ConfigurationSection> recipes() throws Exception {
        Map<String, ConfigurationSection> result = new LinkedHashMap<>();
        try (var files = Files.list(pack.resolve("configuration"))) {
            for (Path file : files.filter(path -> path.toString().endsWith(".yml")).sorted().toList()) {
                ConfigurationSection recipes = readYaml(file).getConfigurationSection("recipes");
                if (recipes == null) continue;
                for (String id : recipes.getKeys(false)) {
                    assertTrue(!result.containsKey(id), "Duplicate recipe: " + id);
                    result.put(id, recipes.getConfigurationSection(id));
                }
            }
        }
        assertTrue(!result.isEmpty());
        return result;
    }

    @Test
    void customModelParentsAndTexturesAreBundled() throws IOException {
        // The ore variants are stitched by the vanilla blocks atlas, not separate block PNGs.
        var atlas = pack.resolve("resourcepack/assets/minecraft/atlases/blocks.json");
        for (var entry : JsonParser.parseString(Files.readString(atlas)).getAsJsonObject().getAsJsonArray("sources")) {
            var source = entry.getAsJsonObject();
            if (!source.get("type").getAsString().equals("minecraft:paletted_permutations")) continue;
            assertResourceExists("textures", source.get("palette_key").getAsString(), ".png");
            for (var texture : source.getAsJsonArray("textures")) {
                assertResourceExists("textures", texture.getAsString(), ".png");
                for (var palette : source.getAsJsonObject("permutations").entrySet()) {
                    assertResourceExists("textures", palette.getValue().getAsString(), ".png");
                    assertTrue(atlasSprites.add(texture.getAsString() + "_" + palette.getKey()));
                }
            }
        }
        try (var files = Files.walk(pack.resolve("resourcepack/assets/reverie_dreams/models"))) {
            for (Path file : files.filter(path -> path.toString().endsWith(".json")).toList()) {
                JsonObject model = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
                if (model.has("parent")) assertResourceExists("models", model.get("parent").getAsString(), ".json");
                JsonObject textures = model.getAsJsonObject("textures");
                if (textures != null) {
                    for (JsonElement texture : textures.asMap().values()) {
                        String reference = texture.getAsString();
                        if (!reference.startsWith("#") && !atlasSprites.contains(reference)) assertResourceExists("textures", reference, ".png");
                    }
                }
            }
        }
    }

    private static YamlConfiguration readYaml(Path file) throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString(Files.readString(file, StandardCharsets.UTF_8));
        return config;
    }

    private static void assertItemReference(Set<String> ids, Map<String, Integer> tags, String reference) {
        assertNotNull(reference);
        if (reference.startsWith("#")) {
            if (reference.startsWith("#minecraft:")) return;
            String tag = reference.substring(1);
            assertTrue(reference.startsWith("#reverie_dreams:") && tags.getOrDefault(tag, 0) > 0, "Unresolved tag: " + reference);
            return;
        }
        assertTrue(reference.startsWith("minecraft:") || ids.contains(reference), "Unresolved item: " + reference);
    }

    private void assertResourceExists(String directory, String reference, String extension) {
        String[] parts = reference.split(":", 2);
        if (parts.length == 1 || parts[0].equals("minecraft")) return;
        Path resource = pack.resolve("resourcepack/assets/" + parts[0] + "/" + directory + "/" + parts[1] + extension).normalize();
        assertTrue(resource.startsWith(pack), "Resource outside pack: " + reference);
        assertTrue(Files.isRegularFile(resource), "Missing resource: " + resource);
    }

    private int checkModelDefinition(Object value) {
        if (value instanceof String reference) {
            assertResourceExists("models", reference, ".json");
            return 1;
        }
        if (value instanceof ConfigurationSection section) return checkModelDefinition(section.getValues(false));
        int count = 0;
        if (value instanceof Map<?, ?> fields) {
            for (var entry : fields.entrySet()) {
                Object child = entry.getValue();
                if ((entry.getKey().equals("path") || entry.getKey().equals("model") || entry.getKey().equals("base") || entry.getKey().equals("fallback")) && child instanceof String) {
                    count += checkModelDefinition(child);
                } else if (child instanceof ConfigurationSection || child instanceof Map<?, ?> || child instanceof List<?>) count += checkModelDefinition(child);
            }
        } else if (value instanceof List<?> children) {
            for (Object child : children) if (!(child instanceof String)) count += checkModelDefinition(child);
        }
        return count;
    }

    @Test
    void equipmentLayersReferenceBundledOriginalTextures() throws IOException {
        Path directory = pack.resolve("resourcepack/assets/reverie_dreams/equipment");
        if (!Files.isDirectory(directory)) return;
        try (var files = Files.list(directory)) {
            for (Path file : files.filter(path -> path.toString().endsWith(".json")).toList()) {
                JsonObject layers = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("layers");
                assertTrue(!layers.isEmpty(), "No wearable layers: " + file);
                for (var entry : layers.entrySet()) for (var element : entry.getValue().getAsJsonArray()) {
                    String texture = element.getAsJsonObject().get("texture").getAsString();
                    String[] parts = texture.split(":", 2);
                    if (parts.length == 2 && parts[0].equals("reverie_dreams")) assertResourceExists("textures", parts[0] + ":entity/equipment/" + entry.getKey() + "/" + parts[1], ".png");
                }
            }
        }
    }
}
