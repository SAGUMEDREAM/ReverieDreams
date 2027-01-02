package cc.thonly.reverie_dreams.paper.workshop;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** Read Common's finished recipe rows verbatim. The pack manifest only enumerates IDs. */
final class WorkshopRecipes {
    private static final String ROOT = "data/reverie_dreams/";
    private static final String HERBS = "#reverie_dreams:workshop_fresh_herbs";
    private static final Pattern KEY = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
    private final Map<WorkshopKind, List<Recipe>> catalogs = new EnumMap<>(WorkshopKind.class);
    private final Map<WorkshopKind, Map<String, Recipe>> byInput = new EnumMap<>(WorkshopKind.class);

    record Recipe(String id, String ingredient, List<String> inputs, String output, int count, int work) {
        String signature() { return id + "/" + work + "/" + count + " " + output; }
    }

    WorkshopRecipes() {
        var index = read("workshop-shared-assets.json");
        var tag = read(ROOT + "tags/item/workshop_fresh_herbs.json");
        var herbs = new LinkedHashSet<String>();
        if (!Set.of("replace", "values").containsAll(tag.keySet())) throw new IllegalArgumentException(HERBS);
        for (var value : tag.getAsJsonArray("values")) herbs.add(key(value));
        if (herbs.isEmpty()) throw new IllegalArgumentException("Empty " + HERBS);
        for (var kind : WorkshopKind.values()) {
            var recipes = new ArrayList<Recipe>();
            var ids = new HashSet<String>();
            for (var value : index.getAsJsonArray(kind.recipeType + "RecipeIds")) {
                String id = key(value);
                if (!id.startsWith("reverie_dreams:") || !ids.add(id)) throw new IllegalArgumentException(id);
                String path = ROOT + kind.recipeType + "_recipe/" + id.substring(id.indexOf(':') + 1) + ".json";
                try {
                    recipes.add(decode(id, read(path), List.copyOf(herbs)));
                } catch (RuntimeException ex) {
                    throw new IllegalArgumentException("Invalid workshop recipe " + path, ex);
                }
            }
            if (recipes.isEmpty()) throw new IllegalArgumentException("Empty " + kind.recipeType);
            catalogs.put(kind, List.copyOf(recipes));
            byInput.put(kind, index(recipes));
        }
    }

    static Map<String, Recipe> index(List<Recipe> recipes) {
        var result = new HashMap<String, Recipe>();
        recipes.stream().sorted(Comparator.comparing((Recipe r) -> r.ingredient.startsWith("#"))
                        .thenComparing(Recipe::id))
                .forEach(recipe -> recipe.inputs.forEach(input -> result.putIfAbsent(input, recipe)));
        return Map.copyOf(result);
    }

    List<Recipe> recipes(WorkshopKind kind) { return catalogs.get(kind); }
    Recipe match(WorkshopKind kind, String input) { return input == null ? null : byInput.get(kind).get(input); }

    static Recipe decode(String id, JsonObject row, List<String> herbs) {
        if (!Set.of("ingredient", "output", "work").containsAll(row.keySet())) throw new IllegalArgumentException(id);
        var ingredient = row.get("ingredient");
        boolean tag = ingredient != null && ingredient.isJsonPrimitive() && HERBS.equals(ingredient.getAsString());
        String input = tag ? HERBS : key(ingredient);
        JsonObject output = row.getAsJsonObject("output");
        if (output == null || !output.has("count") || !Set.of("id", "count").containsAll(output.keySet()) || tag && herbs.isEmpty()) {
            throw new IllegalArgumentException("Unsupported input or output for " + id);
        }
        return new Recipe(id, input, tag ? List.copyOf(herbs) : List.of(input), key(output.get("id")),
                number(output, "count", 1, 64), number(row, "work", 8, 72000));
    }

    private static int number(JsonObject row, String name, int fallback, int maximum) {
        if (!row.has(name)) return fallback;
        JsonElement value = row.get(name);
        if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()) {
            int n = value.getAsBigDecimal().intValueExact();
            if (n >= 1 && n <= maximum) return n;
        }
        throw new IllegalArgumentException("Invalid " + name + " " + value);
    }

    private static String key(JsonElement value) {
        if (value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()) {
            String key = value.getAsString();
            if (KEY.matcher(key).matches() && !key.contains("..") && !key.equals("minecraft:air")) return key;
        }
        throw new IllegalArgumentException("Invalid item or recipe " + value);
    }

    private static JsonObject read(String path) {
        var stream = WorkshopRecipes.class.getResourceAsStream("/migration/" + path);
        if (stream == null) throw new IllegalStateException("Missing " + path);
        try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException ex) {
            throw new IllegalStateException("Cannot load " + path, ex);
        }
    }
}
