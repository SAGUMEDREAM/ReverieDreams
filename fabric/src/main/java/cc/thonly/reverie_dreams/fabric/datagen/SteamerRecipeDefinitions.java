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

public final class SteamerRecipeDefinitions {
    private static final Identifier COOKING_POT = KitchenRecipeType.TypeInstance.COOKING_POT.toId();
    private static final Identifier GRILL = KitchenRecipeType.TypeInstance.GRILL.toId();
    private static final Identifier CUTTING_BOARD = KitchenRecipeType.TypeInstance.CUTTING_BOARD.toId();
    private static final Identifier STEAMER = KitchenRecipeType.TypeInstance.STEAMER.toId();
    private static final Identifier FRYING_PAN = KitchenRecipeType.TypeInstance.FRYING_PAN.toId();

    private SteamerRecipeDefinitions() {}

    public static void register(Factory<KitchenRecipe> factory) {
        factory.register(RDKitchenRecipeKeys.DEW_BOILED_EGGS, new KitchenRecipe(
                STEAMER,
                ingredients(RDIngredientItems.DEW, Items.EGG),
                IngredientStack.of(RDCuisineItems.DEW_BOILED_EGGS),
                3.0
        ));
        factory.register(RDKitchenRecipeKeys.UDUMBARA_CAKE, new KitchenRecipe(
                STEAMER,
                ingredients(RDIngredientItems.UDUMBARA, RDIngredientItems.DEW),
                IngredientStack.of(RDCuisineItems.UDUMBARA_CAKE),
                7.0
        ));
        factory.register(RDKitchenRecipeKeys.BEAR_PAW, new KitchenRecipe(
                STEAMER,
                ingredients(RDIngredientItems.BLACK_PORK, RDIngredientItems.BAMBOO_SHOOTS, Items.PUFFERFISH),
                IngredientStack.of(RDCuisineItems.BEAR_PAW),
                12.0
        ));
        factory.register(RDKitchenRecipeKeys.POETRY_AND_GINKGO, new KitchenRecipe(
                STEAMER,
                ingredients(RDIngredientItems.GINKGO, Items.HONEY_BOTTLE),
                IngredientStack.of(RDCuisineItems.POETRY_AND_GINKGO),
                8.0
        ));
        factory.register(RDKitchenRecipeKeys.RISOTTO, new KitchenRecipe(
                STEAMER,
                ingredients(RDIngredientItems.ONION, Items.BROWN_MUSHROOM, RDIngredientItems.BAMBOO_SHOOTS, RDIngredientItems.BUTTER),
                IngredientStack.of(RDCuisineItems.RISOTTO),
                6.0
        ));
        factory.register(RDKitchenRecipeKeys.SCONES, new KitchenRecipe(
                STEAMER,
                ingredients(RDIngredientItems.BUTTER, RDIngredientItems.FLOUR),
                IngredientStack.of(RDCuisineItems.SCONES),
                7.0
        ));
        factory.register(RDKitchenRecipeKeys.CREAM_STEW, new KitchenRecipe(
                STEAMER,
                ingredients(Items.BROWN_MUSHROOM, RDIngredientItems.ONION, RDIngredientItems.BUTTER),
                IngredientStack.of(RDCuisineItems.CREAM_STEW),
                7.0
        ));
        factory.register(RDKitchenRecipeKeys.TAKETORIHIME, new KitchenRecipe(
                STEAMER,
                ingredients(Items.BAMBOO, RDIngredientItems.BAMBOO_SHOOTS, RDIngredientItems.TRUFFLE, RDIngredientItems.GINKGO, RDIngredientItems.BLACK_PORK),
                IngredientStack.of(RDCuisineItems.TAKETORIHIME),
                12.0
        ));
        factory.register(RDKitchenRecipeKeys.PIG_DEER_BUTTERFLY, new KitchenRecipe(
                STEAMER,
                ingredients(RDIngredientItems.WILD_BOAR_MEAT, RDIngredientItems.VENISON, RDIngredientItems.MOONFLOWER),
                IngredientStack.of(RDCuisineItems.PIG_DEER_BUTTERFLY),
                8.0
        ));
        factory.register(RDKitchenRecipeKeys.BAMBOO_STEAMED_EGG, new KitchenRecipe(
                STEAMER,
                ingredients(Items.BAMBOO, Items.EGG, Items.KELP, Items.BROWN_MUSHROOM),
                IngredientStack.of(RDCuisineItems.BAMBOO_STEAMED_EGG),
                6.0
        ));
        factory.register(RDKitchenRecipeKeys.MOON_CAKE, new KitchenRecipe(
                STEAMER,
                ingredients(RDIngredientItems.MOONFLOWER, RDIngredientItems.FLOUR),
                IngredientStack.of(RDCuisineItems.MOON_CAKE),
                10.0
        ));
        factory.register(RDKitchenRecipeKeys.ORDINARY_SMALL_CAKE, new KitchenRecipe(
                STEAMER,
                ingredients(Items.EGG, RDIngredientItems.GRAPE, RDIngredientItems.CREAM),
                IngredientStack.of(RDCuisineItems.ORDINARY_SMALL_CAKE),
                8.0
        ));
        factory.register(RDKitchenRecipeKeys.SEVEN_COLORED_YOKAN, new KitchenRecipe(
                STEAMER,
                ingredients(Items.KELP, RDIngredientItems.GRAPE, RDIngredientItems.DEW, RDIngredientItems.UDUMBARA),
                IngredientStack.of(RDCuisineItems.SEVEN_COLORED_YOKAN),
                8.0
        ));
        factory.register(RDKitchenRecipeKeys.PUMPKIN_SHRIMP_CAKE, new KitchenRecipe(
                STEAMER,
                ingredients(Items.PUMPKIN, RDIngredientItems.SHRIMP, RDIngredientItems.TOFU),
                IngredientStack.of(RDCuisineItems.PUMPKIN_SHRIMP_CAKE),
                9.0
        ));
        factory.register(RDKitchenRecipeKeys.DEPRESSED_CHEESE_STICKS, new KitchenRecipe(
                STEAMER,
                ingredients(RDIngredientItems.CHEESE, RDIngredientItems.GINKGO, RDIngredientItems.GINKGO),
                IngredientStack.of(RDCuisineItems.DEPRESSED_CHEESE_STICKS),
                6.0
        ));
        factory.register(RDKitchenRecipeKeys.LOOKING_UP_AT_THE_CEILING_FRUIT_PIE, new KitchenRecipe(
                STEAMER,
                ingredients(RDIngredientItems.TROUT, RDIngredientItems.FLOUR, RDIngredientItems.PEACH),
                IngredientStack.of(RDCuisineItems.LOOKING_UP_AT_THE_CEILING_FRUIT_PIE),
                9.0
        ));
        factory.register(RDKitchenRecipeKeys.BEETLE_STEAMED_CAKE, new KitchenRecipe(
                STEAMER,
                ingredients(RDIngredientItems.FLOUR, RDIngredientItems.BLACK_PORK, Items.HONEY_BOTTLE, RDIngredientItems.CICADA_SHELL),
                IngredientStack.of(RDCuisineItems.BEETLE_STEAMED_CAKE),
                12.0
        ));
        factory.register(RDKitchenRecipeKeys.SAKURA_PUDDING, new KitchenRecipe(
                STEAMER,
                ingredients(Items.HONEY_BOTTLE, RDIngredientItems.PEACH),
                IngredientStack.of(RDCuisineItems.SAKURA_PUDDING),
                6.0
        ));
        factory.register(RDKitchenRecipeKeys.REFRESHING_PUDDING, new KitchenRecipe(
                STEAMER,
                ingredients(RDIngredientItems.GRAPE, RDIngredientItems.GRAPE, RDIngredientItems.LEMON),
                IngredientStack.of(RDCuisineItems.REFRESHING_PUDDING),
                8.0
        ));
        factory.register(RDKitchenRecipeKeys.BURNT_PUDDING, new KitchenRecipe(
                STEAMER,
                ingredients(RDIngredientItems.GRAPE, Items.HONEY_BOTTLE, RDIngredientItems.LEMON, RDIngredientItems.LEMON),
                IngredientStack.of(RDCuisineItems.BURNT_PUDDING),
                8.0
        ));
        factory.register(RDKitchenRecipeKeys.FISH_LEAPS_OVER_DRAGON_GATE, new KitchenRecipe(
                STEAMER,
                ingredients(RDIngredientItems.SUPREME_TUNA, RDIngredientItems.VENISON, Items.HONEY_BOTTLE, RDIngredientItems.MOONFLOWER, RDIngredientItems.TRUFFLE),
                IngredientStack.of(RDCuisineItems.FISH_LEAPS_OVER_DRAGON_GATE),
                12.0
        ));
        factory.register(RDKitchenRecipeKeys.FRIGHT_ADVENTURE, new KitchenRecipe(
                STEAMER,
                ingredients(Items.BROWN_MUSHROOM, RDIngredientItems.UDUMBARA, Items.HONEY_BOTTLE, RDIngredientItems.CREAM),
                IngredientStack.of(RDCuisineItems.FRIGHT_ADVENTURE),
                12.0
        ));
        factory.register(RDKitchenRecipeKeys.HOLY_WHITE_LOTUS_SEED_CAKE, new KitchenRecipe(
                STEAMER,
                ingredients(RDIngredientItems.GINKGO, RDIngredientItems.LOTUS_NUTS, RDIngredientItems.FLOUR, RDIngredientItems.BUTTER),
                IngredientStack.of(RDCuisineItems.HOLY_WHITE_LOTUS_SEED_CAKE),
                10.0
        ));
        factory.register(RDKitchenRecipeKeys.PINE_NUT_CAKE, new KitchenRecipe(
                STEAMER,
                ingredients(RDIngredientItems.STICKY_RICE, RDIngredientItems.PINE_NUT),
                IngredientStack.of(RDCuisineItems.PINE_NUT_CAKE),
                8.0
        ));
        factory.register(RDKitchenRecipeKeys.SHIRAGA_SADAMATSU, new KitchenRecipe(
                STEAMER,
                ingredients(RDIngredientItems.VENISON, RDIngredientItems.GINKGO, RDIngredientItems.PINE_NUT),
                IngredientStack.of(RDCuisineItems.SHIRAGA_SADAMATSU),
                12.0
        ));
        factory.register(RDKitchenRecipeKeys.LOTUS_FISH_RICE_BOWL, new KitchenRecipe(
                STEAMER,
                ingredients(RDIngredientItems.SUPREME_TUNA, RDIngredientItems.TWIN_LOTUS, RDIngredientItems.LOTUS_NUTS, RDIngredientItems.DEW),
                IngredientStack.of(RDCuisineItems.LOTUS_FISH_RICE_BOWL),
                11.0
        ));
        factory.register(RDKitchenRecipeKeys.BAMBOO_TUBE_STEAMED_PORK, new KitchenRecipe(
                STEAMER,
                ingredients(RDIngredientItems.BAMBOO_SHOOTS, RDIngredientItems.DEW, RDIngredientItems.BLACK_PORK),
                IngredientStack.of(RDCuisineItems.BAMBOO_TUBE_STEAMED_PORK),
                9.0
        ));
        factory.register(RDKitchenRecipeKeys.GREEN_BAMBOO_WELCOMES_SPRING, new KitchenRecipe(
                STEAMER,
                ingredients(RDIngredientItems.CUCUMBER, Items.EGG, RDIngredientItems.WHITE_RADISH, RDIngredientItems.VENISON, RDIngredientItems.MOONFLOWER),
                IngredientStack.of(RDCuisineItems.GREEN_BAMBOO_WELCOMES_SPRING),
                14.0
        ));
        factory.register(RDKitchenRecipeKeys.STEAMED_EGG_WITH_SEA_URCHIN, new KitchenRecipe(
                STEAMER,
                ingredients(RDIngredientItems.SEA_URCHIN, Items.EGG),
                IngredientStack.of(RDCuisineItems.STEAMED_EGG_WITH_SEA_URCHIN),
                7.0
        ));
        factory.register(RDKitchenRecipeKeys.FLOWERS_BIRDS_WIND_AND_MOON, new KitchenRecipe(
                STEAMER,
                ingredients(RDIngredientItems.FLOWERS, RDIngredientItems.MOONFLOWER, RDIngredientItems.CREAM),
                IngredientStack.of(RDCuisineItems.FLOWERS_BIRDS_WIND_AND_MOON),
                9.0
        ));
        factory.register(RDKitchenRecipeKeys.THE_DREAM, new KitchenRecipe(
                STEAMER,
                ingredients(RDIngredientItems.FLOWERS, RDIngredientItems.UDUMBARA, RDIngredientItems.MOONFLOWER, RDIngredientItems.DEW, RDIngredientItems.CREAM),
                IngredientStack.of(RDCuisineItems.THE_DREAM),
                12.0
        ));
        factory.register(RDKitchenRecipeKeys.A_LITTLE_SWEET_POISON, new KitchenRecipe(
                STEAMER,
                ingredients(RDIngredientItems.UDUMBARA, RDIngredientItems.CREAM, RDIngredientItems.GRAPE, RDIngredientItems.GINKGO),
                IngredientStack.of(RDCuisineItems.A_LITTLE_SWEET_POISON),
                10.0
        ));
        factory.register(RDKitchenRecipeKeys.RAPUNZEL, new KitchenRecipe(
                STEAMER,
                ingredients(Items.PUMPKIN, RDIngredientItems.SHRIMP),
                IngredientStack.of(RDCuisineItems.RAPUNZEL),
                5.0
        ));
        factory.register(RDKitchenRecipeKeys.MAD_HATTER_TEA_PARTY, new KitchenRecipe(
                STEAMER,
                ingredients(Items.COCOA_BEANS, RDIngredientItems.CREAM, RDIngredientItems.FLOUR, Items.BROWN_MUSHROOM_BLOCK, RDIngredientItems.BROCCOLI),
                IngredientStack.of(RDCuisineItems.MAD_HATTER_TEA_PARTY),
                15.0
        ));
        factory.register(RDKitchenRecipeKeys.PEACH_BLOSSOM_GLAZE_ROLL, new KitchenRecipe(
                STEAMER,
                ingredients(RDIngredientItems.PEACH, RDIngredientItems.RED_BEANS, RDIngredientItems.FICUS_MICROCARPA),
                IngredientStack.of(RDCuisineItems.PEACH_BLOSSOM_GLAZE_ROLL),
                8.0
        ));
        factory.register(RDKitchenRecipeKeys.THE_SOURCE_OF_LIFE, new KitchenRecipe(
                STEAMER,
                ingredients(Items.COCOA_BEANS, RDIngredientItems.TREMELLA, Items.PUMPKIN, RDIngredientItems.DEW),
                IngredientStack.of(RDCuisineItems.THE_SOURCE_OF_LIFE),
                13.0
        ));
        factory.register(RDKitchenRecipeKeys.THE_MARS, new KitchenRecipe(
                STEAMER,
                ingredients(RDIngredientItems.FICUS_MICROCARPA, RDIngredientItems.GRAPE, RDIngredientItems.CRAB, RDIngredientItems.DEW),
                IngredientStack.of(RDCuisineItems.THE_MARS),
                24.0
        ));
    }
}
