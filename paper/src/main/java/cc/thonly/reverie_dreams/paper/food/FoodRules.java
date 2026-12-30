package cc.thonly.reverie_dreams.paper.food;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.random.RandomGenerator;

/** Source-derived rules; the native CE consumable already applies its base food values. */
public final class FoodRules {
    private final JsonObject domain;

    public FoodRules(JsonObject domain) {
        if (domain.get("schemaVersion").getAsInt() != 1) throw new IllegalArgumentException("Unsupported food schema");
        this.domain = domain.deepCopy();
    }

    public record Effect(String id, int duration, int amplifier, boolean drink, boolean negative) {}
    public record Plan(List<Effect> effects, boolean clearEffects, boolean clearFire, int fireTicks,
                       int alcoholProtectionTicks, boolean drink, int tipsyLevels, int tipsyBaseTicks) {}

    public Plan plan(String id, List<String> foodOverride, List<String> drinkOverride, boolean hasFoodComponent,
                     boolean protectedFromAlcohol, RandomGenerator random) {
        JsonObject item = domain.getAsJsonObject("items").has(id) ? domain.getAsJsonObject("items").getAsJsonObject(id) : null;
        List<String> food = properties(id, item, "foodProperties", foodOverride);
        List<String> drink = properties(id, item, "beverageProperties", drinkOverride);
        boolean ingredient = strings(domain.getAsJsonObject("foodConsumption").getAsJsonArray("skipIngredientItems")).contains(id);
        boolean eligible = hasFoodComponent || item != null && item.get("category").getAsString().equals("cuisine");
        List<Effect> effects = new ArrayList<>();
        boolean[] clear = {false};
        int[] fire = {0};
        if (!ingredient && eligible) {
            for (String property : food) append(domain.getAsJsonObject("foodProperties"), property, false, random, effects, clear, fire);
        }
        boolean beverage = hasFoodComponent && !drink.isEmpty()
                || item != null && item.get("category").getAsString().equals("beverage");
        int levels = 0, baseTicks = 0;
        if (beverage) {
            var definitions = domain.getAsJsonObject("beverageProperties");
            for (String property : drink) {
                append(definitions, property, true, random, effects, clear, fire);
                var tipsy = definitions.getAsJsonObject(property).getAsJsonObject("tipsy");
                if (tipsy == null) continue;
                levels += tipsy.get("levels").getAsInt();
                baseTicks = Math.max(baseTicks, tipsy.get("durationTicks").getAsInt());
            }
            if (protectedFromAlcohol) effects.removeIf(e -> e.drink() && e.negative() && switch (e.id()) {
                case "minecraft:nausea", "minecraft:weakness", "minecraft:blindness" -> true;
                default -> false;
            });
        }
        JsonObject milk = domain.getAsJsonObject("beverageConsumption").getAsJsonObject("milkProtection");
        int protection = id.equals(milk.get("item").getAsString()) ? milk.get("durationTicks").getAsInt() : 0;
        return new Plan(List.copyOf(effects), protection > 0, clear[0], fire[0], protection, beverage, levels, baseTicks);
    }

    private List<String> properties(String id, JsonObject item, String category, List<String> override) {
        Set<String> result = new LinkedHashSet<>();
        if (override != null && !override.isEmpty()) {
            for (String property : override) if (domain.getAsJsonObject(category).has(property)) result.add(property);
        } else if (item != null) {
            result.addAll(strings(item.getAsJsonArray(category)));
        } else {
            for (var entry : domain.getAsJsonObject(category).entrySet()) {
                if (strings(entry.getValue().getAsJsonObject().getAsJsonArray("items")).contains(id)) result.add(entry.getKey());
            }
        }
        return List.copyOf(result);
    }

    private static void append(JsonObject definitions, String property, boolean drink, RandomGenerator random,
                               List<Effect> effects, boolean[] clear, int[] fire) {
        if (!definitions.has(property)) return;
        JsonObject definition = definitions.getAsJsonObject(property);
        appendEffects(definition.getAsJsonArray("effects"), drink, effects);
        JsonArray choices = definition.getAsJsonArray("randomChoice");
        int total = 0;
        for (var choice : choices) total += choice.getAsJsonObject().get("weight").getAsInt();
        if (total > 0) {
            float roll = drink ? random.nextFloat() * total : random.nextInt(total);
            for (var choice : choices) {
                JsonObject branch = choice.getAsJsonObject();
                roll -= branch.get("weight").getAsInt();
                if (roll < 0) {
                    appendEffects(branch.getAsJsonArray("effects"), drink, effects);
                    break;
                }
            }
        }
        if (definition.get("clearFire").getAsBoolean()) {
            clear[0] = true;
            fire[0] = 0;
        }
        int ticks = definition.get("fireTicks").getAsInt();
        if (ticks > 0) {
            clear[0] = false;
            fire[0] = ticks;
        }
    }

    private static void appendEffects(JsonArray input, boolean drink, List<Effect> output) {
        for (var element : input) {
            JsonObject effect = element.getAsJsonObject();
            output.add(new Effect(effect.get("id").getAsString(), effect.get("durationTicks").getAsInt(),
                    effect.get("amplifier").getAsInt(), drink, effect.get("negative").getAsBoolean()));
        }
    }

    private static List<String> strings(JsonArray array) {
        List<String> result = new ArrayList<>();
        if (array != null) for (var value : array) result.add(value.getAsString());
        return result;
    }
}
