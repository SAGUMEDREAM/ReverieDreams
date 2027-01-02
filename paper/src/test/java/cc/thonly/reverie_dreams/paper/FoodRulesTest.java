package cc.thonly.reverie_dreams.paper;

import cc.thonly.reverie_dreams.paper.food.FoodRules;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Random;
import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FoodRulesTest {
    private FoodRules rules() throws Exception {
        try (var reader = new InputStreamReader(getClass().getResourceAsStream("/migration/food-domain.json"), StandardCharsets.UTF_8)) {
            return new FoodRules(JsonParser.parseReader(reader).getAsJsonObject());
        }
    }

    @Test
    void defaultCuisineUsesOnlyOriginalProperties() throws Exception {
        var plan = rules().plan("reverie_dreams:cuisine/roasted_mushrooms", List.of(), List.of(), true, false, new Random(1));
        assertFalse(plan.clearEffects());
        assertEquals(0, plan.fireTicks());
        assertTrue(plan.effects().isEmpty());
    }

    @Test
    void explicitStackPropertiesReplaceDefaultsAndIngredientsSkipBonuses() throws Exception {
        var plan = rules().plan("reverie_dreams:cuisine/roasted_mushrooms", List.of("reverie_dreams:spicy"), List.of(), true, false, new Random(1));
        assertEquals(60, plan.fireTicks());
        assertEquals(List.of("minecraft:strength", "minecraft:resistance"), plan.effects().stream().map(FoodRules.Effect::id).toList());
        var ingredient = rules().plan("minecraft:beef", List.of("reverie_dreams:spicy"), List.of(), true, false, new Random(1));
        assertEquals(0, ingredient.fireTicks());
        assertTrue(ingredient.effects().isEmpty());
    }

    @Test
    void coolAndSpicyKeepSourceOrder() throws Exception {
        var rules = rules();
        var cooled = rules.plan("minecraft:bread", List.of("reverie_dreams:spicy", "reverie_dreams:cool"),
                List.of(), true, false, new Random(2));
        assertTrue(cooled.clearFire());
        assertEquals(0, cooled.fireTicks());
        var hot = rules.plan("minecraft:bread", List.of("reverie_dreams:cool", "reverie_dreams:spicy"),
                List.of(), true, false, new Random(2));
        assertFalse(hot.clearFire());
        assertEquals(60, hot.fireTicks());
    }

    @Test
    void milkProtectionFiltersOnlyAlcoholPenalties() throws Exception {
        var milk = rules().plan("reverie_dreams:beverage/milk", List.of(), List.of(), true, false, new Random(1));
        assertTrue(milk.clearEffects());
        assertEquals(1800, milk.alcoholProtectionTicks());
        var unprotected = rules().plan("minecraft:bread", List.of(), List.of("reverie_dreams:high_alcohol"), true, false, new Random(1));
        var protectedPlan = rules().plan("minecraft:bread", List.of(), List.of("reverie_dreams:high_alcohol"), true, true, new Random(1));
        assertEquals(4, unprotected.effects().size());
        assertEquals(List.of("minecraft:strength", "minecraft:resistance"), protectedPlan.effects().stream().map(FoodRules.Effect::id).toList());
        var beer = rules().plan("reverie_dreams:beverage/beer", List.of(), List.of(), true, true, new Random(1));
        assertTrue(beer.effects().stream().anyMatch(e -> e.id().equals("minecraft:slowness") && e.duration() == 60));
        assertTrue(beer.effects().stream().anyMatch(e -> e.id().equals("minecraft:mining_fatigue")));
        assertTrue(beer.effects().stream().noneMatch(e -> e.id().equals("minecraft:nausea")));
    }

    @Test
    void alcoholPropertiesAccumulateLevelsAndUseTheLongestBaseDuration() throws Exception {
        var plan = rules().plan("reverie_dreams:beverage/beer", List.of(),
                List.of("reverie_dreams:low_alcohol", "reverie_dreams:high_alcohol", "reverie_dreams:low_alcohol"),
                true, false, new Random(12));
        assertEquals(3, plan.tipsyLevels());
        assertEquals(1500, plan.tipsyBaseTicks());
        assertEquals(6, plan.effects().size());
        assertTrue(plan.effects().stream().allMatch(FoodRules.Effect::drink));
        assertEquals(120, plan.effects().getFirst().duration());
        assertTrue(plan.effects().stream().anyMatch(e -> e.id().equals("minecraft:nausea") && e.duration() == 160));
        assertFalse(plan.clearFire());
    }

    @Test
    void cocktailUsesTheOriginalFloatThresholdAndOneBranch() throws Exception {
        for (float roll : new float[]{0, .599f, .6f, .99f}) {
            var plan = rules().plan("minecraft:bread", List.of(), List.of("reverie_dreams:cocktail"),
                    true, false, new Random() { @Override public float nextFloat() { return roll; } });
            assertEquals(1, plan.effects().size());
            var choice = plan.effects().getFirst();
            assertEquals(roll < .6f ? "minecraft:luck" : "minecraft:unluck", choice.id());
            assertEquals(roll < .6f ? 300 : 120, choice.duration());
            assertEquals(roll >= .6f, choice.negative());
        }
    }

    @Test
    void bizarreChoosesOneRandomBranchInsteadOfCombiningBoth() throws Exception {
        var domainRules = rules();
        var random = new Random(41);
        var outcomes = new HashSet<List<FoodRules.Effect>>();
        for (int i = 0; i < 64; i++) {
            var plan = domainRules.plan("reverie_dreams:cuisine/roasted_mushrooms", List.of("reverie_dreams:bizarre"), List.of(), true, false, random);
            assertTrue(plan.effects().stream().anyMatch(effect -> effect.id().equals("minecraft:nausea")));
            outcomes.add(plan.effects());
        }
        assertEquals(2, outcomes.size());
    }
}
