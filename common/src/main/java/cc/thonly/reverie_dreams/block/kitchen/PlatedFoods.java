package cc.thonly.reverie_dreams.block.kitchen;

import cc.thonly.reverie_dreams.ReverieDreams;
import net.minecraft.resources.Identifier;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Standalone displays only. No foreign registry lookups or changes to the edible stack. */
public final class PlatedFoods {
    private PlatedFoods() {}

    public static final Map<Identifier, Identifier> MODELS;

    static {
        Map<Identifier, Identifier> models = new LinkedHashMap<>();
        add(models, "minecraft",
                "apple", "baked_potato", "beef", "beetroot", "beetroot_soup",
                "bread", "cake", "carrot", "chicken", "chorus_fruit",
                "cod", "cooked_beef", "cooked_chicken", "cooked_cod", "cooked_mutton",
                "cooked_porkchop", "cooked_rabbit", "cooked_salmon", "cookie", "dried_kelp",
                "enchanted_golden_apple", "glow_berries", "golden_apple", "golden_carrot", "honey_bottle",
                "melon_slice", "mushroom_stew", "mutton", "poisonous_potato", "porkchop",
                "potato", "pufferfish", "pumpkin_pie", "rabbit", "rabbit_stew",
                "rotten_flesh", "salmon", "spider_eye", "suspicious_stew", "sweet_berries",
                "tropical_fish");
        add(models, "reverie_dreams",
                "ingredient/venison", "ingredient/wild_boar_meat", "ingredient/tofu", "ingredient/onion", "ingredient/white_radish",
                "ingredient/trout", "ingredient/hagfish", "ingredient/salmon", "ingredient/tuna", "ingredient/black_pork",
                "ingredient/wagyu_beef", "ingredient/truffle", "ingredient/supreme_tuna", "ingredient/peach", "ingredient/ginkgo",
                "ingredient/shrimp", "ingredient/cicada_shell", "ingredient/udumbara", "ingredient/dew", "ingredient/butter",
                "ingredient/flour", "ingredient/rice", "ingredient/sticky_rice", "ingredient/soybean", "ingredient/soy_milk",
                "ingredient/moonflower", "ingredient/chili", "ingredient/grape", "ingredient/cucumber", "ingredient/octopus",
                "ingredient/sea_urchin", "ingredient/black_salt", "ingredient/cream", "ingredient/crab", "ingredient/twin_lotus",
                "ingredient/lemon", "ingredient/cheese", "ingredient/lotus_nuts", "ingredient/sweet_potato", "ingredient/pine_nut",
                "ingredient/chestnut", "ingredient/plum", "ingredient/red_beans", "ingredient/flowers", "ingredient/toon",
                "ingredient/tomato", "ingredient/broccoli", "ingredient/puff_yo_fruit", "ingredient/ficus_microcarpa", "ingredient/tremella",
                "ingredient/capsaicin",
                "large_bamboo_shoot");
        MODELS = Collections.unmodifiableMap(models);
    }

    private static void add(Map<Identifier, Identifier> models, String namespace, String... paths) {
        for (String path : paths) {
            Identifier item = Identifier.fromNamespaceAndPath(namespace, path);
            Identifier display = ReverieDreams.id("plated_food/" + namespace + "/" + path);
            if (models.putIfAbsent(item, display) != null)
                throw new IllegalArgumentException("Duplicate plate display for " + item);
        }
    }
}
