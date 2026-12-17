package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.recipe.RDKitchenRecipeKeys;

import cc.thonly.reverie_dreams.fabric.datagen.generator.AbstractRecipeTypeProvider.Factory;
import cc.thonly.reverie_dreams.item.IngredientStack;
import cc.thonly.reverie_dreams.recipe.entry.KitchenRecipe;
import cc.thonly.reverie_dreams.recipe.type.KitchenRecipeType;
import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import cc.thonly.reverie_dreams.registry.content.item.RDIngredientItems;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;
import static cc.thonly.reverie_dreams.fabric.datagen.KitchenRecipeDefinitions.ingredients;

public final class FryingPanRecipeDefinitions {
    private static final Identifier COOKING_POT = KitchenRecipeType.TypeInstance.COOKING_POT.toId();
    private static final Identifier GRILL = KitchenRecipeType.TypeInstance.GRILL.toId();
    private static final Identifier CUTTING_BOARD = KitchenRecipeType.TypeInstance.CUTTING_BOARD.toId();
    private static final Identifier STEAMER = KitchenRecipeType.TypeInstance.STEAMER.toId();
    private static final Identifier FRYING_PAN = KitchenRecipeType.TypeInstance.FRYING_PAN.toId();

    private FryingPanRecipeDefinitions() {}

    public static void register(Factory<KitchenRecipe> factory) {
        factory.register(RDKitchenRecipeKeys.FRIED_PORK_SHREDS, new KitchenRecipe(
                FRYING_PAN,
                ingredients(Items.PORKCHOP),
                IngredientStack.of(RDCuisineItems.FRIED_PORK_SHREDS),
                8.0
        ));
        factory.register(RDKitchenRecipeKeys.BRAISED_EEL, new KitchenRecipe(
                FRYING_PAN,
                ingredients(RDIngredientItems.ONION, RDIngredientItems.HAGFISH),
                IngredientStack.of(RDCuisineItems.BRAISED_EEL),
                6.0
        ));
        factory.register(RDKitchenRecipeKeys.FRIED_HAGFISH, new KitchenRecipe(
                FRYING_PAN,
                ingredients(RDIngredientItems.HAGFISH),
                IngredientStack.of(RDCuisineItems.FRIED_HAGFISH),
                7.0
        ));
        factory.register(RDKitchenRecipeKeys.FRIED_TOFU, new KitchenRecipe(
                FRYING_PAN,
                ingredients(RDIngredientItems.TOFU),
                IngredientStack.of(RDCuisineItems.FRIED_TOFU),
                7.0
        ));
        factory.register(RDKitchenRecipeKeys.POTATO_CROQUETTES, new KitchenRecipe(
                FRYING_PAN,
                ingredients(Items.POTATO),
                IngredientStack.of(RDCuisineItems.POTATO_CROQUETTES),
                7.0
        ));
        factory.register(RDKitchenRecipeKeys.DEEP_FRIED_CICADA_SHELLS, new KitchenRecipe(
                FRYING_PAN,
                ingredients(RDIngredientItems.TOFU, RDIngredientItems.CICADA_SHELL),
                IngredientStack.of(RDCuisineItems.DEEP_FRIED_CICADA_SHELLS),
                7.0
        ));
        factory.register(RDKitchenRecipeKeys.FRIED_PORK_CUTLET, new KitchenRecipe(
                FRYING_PAN,
                ingredients(Items.PORKCHOP),
                IngredientStack.of(RDCuisineItems.FRIED_PORK_CUTLET),
                7.0
        ));
        factory.register(RDKitchenRecipeKeys.BUTTER_STEAK, new KitchenRecipe(
                FRYING_PAN,
                ingredients(RDIngredientItems.WAGYU_BEEF),
                IngredientStack.of(RDCuisineItems.BUTTER_STEAK),
                7.0
        ));
        factory.register(RDKitchenRecipeKeys.BEEF_WELLINGTON, new KitchenRecipe(
                FRYING_PAN,
                ingredients(RDIngredientItems.WAGYU_BEEF, RDIngredientItems.FLOUR, Items.EGG, RDIngredientItems.BUTTER, RDIngredientItems.TRUFFLE),
                IngredientStack.of(RDCuisineItems.BEEF_WELLINGTON),
                14.0
        ));
        factory.register(RDKitchenRecipeKeys.EGGS_BENEDICT, new KitchenRecipe(
                FRYING_PAN,
                ingredients(Items.EGG, RDIngredientItems.BAMBOO_SHOOTS, RDIngredientItems.BUTTER, RDIngredientItems.FLOUR),
                IngredientStack.of(RDCuisineItems.EGGS_BENEDICT),
                7.0
        ));
        factory.register(RDKitchenRecipeKeys.HOT_WAFFLES, new KitchenRecipe(
                FRYING_PAN,
                ingredients(Items.HONEY_BOTTLE, RDIngredientItems.FLOUR, Items.EGG),
                IngredientStack.of(RDCuisineItems.HOT_WAFFLES),
                9.0
        ));
        factory.register(RDKitchenRecipeKeys.PAN_FRIED_SALMON, new KitchenRecipe(
                FRYING_PAN,
                ingredients(RDIngredientItems.SALMON, RDIngredientItems.BAMBOO_SHOOTS),
                IngredientStack.of(RDCuisineItems.PAN_FRIED_SALMON),
                10.0
        ));
        factory.register(RDKitchenRecipeKeys.BAMBOO_SHOOTS_FRIED_MEAT, new KitchenRecipe(
                FRYING_PAN,
                ingredients(RDIngredientItems.BAMBOO_SHOOTS, Items.PORKCHOP),
                IngredientStack.of(RDCuisineItems.BAMBOO_SHOOTS_FRIED_MEAT),
                10.0
        ));
        factory.register(RDKitchenRecipeKeys.STINKY_TOFU, new KitchenRecipe(
                FRYING_PAN,
                ingredients(RDIngredientItems.TOFU, RDIngredientItems.CHILI),
                IngredientStack.of(RDCuisineItems.STINKY_TOFU),
                5.0
        ));
        factory.register(RDKitchenRecipeKeys.COLORFUL_JADE_FRIED_BUNS, new KitchenRecipe(
                FRYING_PAN,
                ingredients(Items.BROWN_MUSHROOM, RDIngredientItems.BLACK_PORK),
                IngredientStack.of(RDCuisineItems.COLORFUL_JADE_FRIED_BUNS),
                8.0
        ));
        factory.register(RDKitchenRecipeKeys.MAPO_TOFU, new KitchenRecipe(
                FRYING_PAN,
                ingredients(RDIngredientItems.TOFU, Items.PORKCHOP, RDIngredientItems.CHILI),
                IngredientStack.of(RDCuisineItems.MAPO_TOFU),
                6.0
        ));
        factory.register(RDKitchenRecipeKeys.FRIED_SHRIMP_TEMPURA, new KitchenRecipe(
                FRYING_PAN,
                ingredients(RDIngredientItems.SHRIMP, RDIngredientItems.FLOUR),
                IngredientStack.of(RDCuisineItems.FRIED_SHRIMP_TEMPURA),
                6.0
        ));
        factory.register(RDKitchenRecipeKeys.GOLDEN_CRISPY_FISH_CAKE, new KitchenRecipe(
                FRYING_PAN,
                ingredients(RDIngredientItems.TROUT, RDIngredientItems.FLOUR, Items.HONEY_BOTTLE),
                IngredientStack.of(RDCuisineItems.GOLDEN_CRISPY_FISH_CAKE),
                9.0
        ));
        factory.register(RDKitchenRecipeKeys.BAKED_CRAB_WITH_CREAM, new KitchenRecipe(
                FRYING_PAN,
                ingredients(RDIngredientItems.CREAM, RDIngredientItems.CRAB),
                IngredientStack.of(RDCuisineItems.BAKED_CRAB_WITH_CREAM),
                12.0
        ));
        factory.register(RDKitchenRecipeKeys.OKONOMIYAKI, new KitchenRecipe(
                FRYING_PAN,
                ingredients(RDIngredientItems.FLOUR, Items.EGG, RDIngredientItems.WHITE_RADISH),
                IngredientStack.of(RDCuisineItems.OKONOMIYAKI),
                6.0
        ));
        factory.register(RDKitchenRecipeKeys.TAKOYAKI, new KitchenRecipe(
                FRYING_PAN,
                ingredients(RDIngredientItems.FLOUR, Items.KELP, RDIngredientItems.OCTOPUS),
                IngredientStack.of(RDCuisineItems.TAKOYAKI),
                8.0
        ));
        factory.register(RDKitchenRecipeKeys.MUSHROOM_MEAT_SLICES, new KitchenRecipe(
                FRYING_PAN,
                ingredients(Items.BROWN_MUSHROOM, Items.PORKCHOP),
                IngredientStack.of(RDCuisineItems.MUSHROOM_MEAT_SLICES),
                6.0
        ));
        factory.register(RDKitchenRecipeKeys.GIANT_TAMAGOYAKI, new KitchenRecipe(
                FRYING_PAN,
                ingredients(RDIngredientItems.FLOUR, RDIngredientItems.FLOUR, Items.EGG, Items.EGG),
                IngredientStack.of(RDCuisineItems.GIANT_TAMAGOYAKI),
                12.0
        ));
        factory.register(RDKitchenRecipeKeys.SALMON_TEMPURA, new KitchenRecipe(
                FRYING_PAN,
                ingredients(RDIngredientItems.SALMON, RDIngredientItems.BUTTER, Items.EGG, RDIngredientItems.FLOUR),
                IngredientStack.of(RDCuisineItems.SALMON_TEMPURA),
                8.0
        ));
        factory.register(RDKitchenRecipeKeys.CHEESE_EGG, new KitchenRecipe(
                FRYING_PAN,
                ingredients(Items.EGG, RDIngredientItems.CHEESE),
                IngredientStack.of(RDCuisineItems.CHEESE_EGG),
                6.0
        ));
        factory.register(RDKitchenRecipeKeys.HELL_THRILL_WARNING, new KitchenRecipe(
                FRYING_PAN,
                ingredients(RDIngredientItems.CHILI, RDIngredientItems.CHILI, RDIngredientItems.CHILI, RDIngredientItems.CHEESE, Items.BEEF),
                IngredientStack.of(RDCuisineItems.HELL_THRILL_WARNING),
                12.0
        ));
        factory.register(RDKitchenRecipeKeys.YUNSHAN_COTTON_CANDY, new KitchenRecipe(
                FRYING_PAN,
                ingredients(Items.HONEY_BOTTLE, RDIngredientItems.PEACH),
                IngredientStack.of(RDCuisineItems.YUNSHAN_COTTON_CANDY),
                8.0
        ));
        factory.register(RDKitchenRecipeKeys.CANDIED_SWEET_POTATO, new KitchenRecipe(
                FRYING_PAN,
                ingredients(RDIngredientItems.SWEET_POTATO, Items.HONEY_BOTTLE),
                IngredientStack.of(RDCuisineItems.CANDIED_SWEET_POTATO),
                6.0
        ));
        factory.register(RDKitchenRecipeKeys.PAN_FRIED_MUSHROOM_MEAT_ROLL, new KitchenRecipe(
                FRYING_PAN,
                ingredients(Items.PORKCHOP, Items.BROWN_MUSHROOM, RDIngredientItems.TRUFFLE),
                IngredientStack.of(RDCuisineItems.PAN_FRIED_MUSHROOM_MEAT_ROLL),
                9.0
        ));
        factory.register(RDKitchenRecipeKeys.ASSORTED_TEMPURA, new KitchenRecipe(
                FRYING_PAN,
                ingredients(RDIngredientItems.BLACK_PORK, RDIngredientItems.TRUFFLE, RDIngredientItems.HAGFISH, RDIngredientItems.MOONFLOWER),
                IngredientStack.of(RDCuisineItems.ASSORTED_TEMPURA),
                7.0
        ));
        factory.register(RDKitchenRecipeKeys.FRIED_TOMATO_STRIPS, new KitchenRecipe(
                FRYING_PAN,
                ingredients(RDIngredientItems.TOMATO, Items.POTATO),
                IngredientStack.of(RDCuisineItems.FRIED_TOMATO_STRIPS),
                6.0
        ));
        factory.register(RDKitchenRecipeKeys.BRAISED_PORK_WITH_PEACH, new KitchenRecipe(
                FRYING_PAN,
                ingredients(Items.HONEY_BOTTLE, RDIngredientItems.PEACH, Items.PORKCHOP),
                IngredientStack.of(RDCuisineItems.BRAISED_PORK_WITH_PEACH),
                8.0
        ));
        factory.register(RDKitchenRecipeKeys.DORAYAKI, new KitchenRecipe(
                FRYING_PAN,
                ingredients(RDIngredientItems.RED_BEANS, Items.EGG, RDIngredientItems.FLOUR),
                IngredientStack.of(RDCuisineItems.DORAYAKI),
                6.0
        ));
        factory.register(RDKitchenRecipeKeys.TOON_PANCAKES, new KitchenRecipe(
                FRYING_PAN,
                ingredients(RDIngredientItems.TWIN_LOTUS, Items.EGG),
                IngredientStack.of(RDCuisineItems.TOON_PANCAKES),
                6.0
        ));
        factory.register(RDKitchenRecipeKeys.EEL_EGG_DONBURI, new KitchenRecipe(
                FRYING_PAN,
                ingredients(RDIngredientItems.HAGFISH, Items.EGG),
                IngredientStack.of(RDCuisineItems.EEL_EGG_DONBURI),
                5.0
        ));
        factory.register(RDKitchenRecipeKeys.HULA_SOUP, new KitchenRecipe(
                FRYING_PAN,
                ingredients(RDIngredientItems.CHILI, Items.BEEF, RDIngredientItems.TOFU),
                IngredientStack.of(RDCuisineItems.HULA_SOUP),
                8.0
        ));
    }
}
