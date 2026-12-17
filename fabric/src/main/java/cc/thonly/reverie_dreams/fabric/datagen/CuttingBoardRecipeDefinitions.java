package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.recipe.RDKitchenRecipeKeys;

import cc.thonly.reverie_dreams.fabric.datagen.generator.AbstractRecipeTypeProvider.Factory;
import cc.thonly.reverie_dreams.item.IngredientStack;
import cc.thonly.reverie_dreams.recipe.entry.KitchenRecipe;
import cc.thonly.reverie_dreams.recipe.type.KitchenRecipeType;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import cc.thonly.reverie_dreams.registry.content.item.RDIngredientItems;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;
import static cc.thonly.reverie_dreams.fabric.datagen.KitchenRecipeDefinitions.ingredients;

public final class CuttingBoardRecipeDefinitions {
    private static final Identifier COOKING_POT = KitchenRecipeType.TypeInstance.COOKING_POT.toId();
    private static final Identifier GRILL = KitchenRecipeType.TypeInstance.GRILL.toId();
    private static final Identifier CUTTING_BOARD = KitchenRecipeType.TypeInstance.CUTTING_BOARD.toId();
    private static final Identifier STEAMER = KitchenRecipeType.TypeInstance.STEAMER.toId();
    private static final Identifier FRYING_PAN = KitchenRecipeType.TypeInstance.FRYING_PAN.toId();

    private CuttingBoardRecipeDefinitions() {}

    public static void register(Factory<KitchenRecipe> factory) {
        factory.register(RDKitchenRecipeKeys.RICE_BALL, new KitchenRecipe(
                CUTTING_BOARD,
                ingredients(Items.KELP),
                IngredientStack.of(RDCuisineItems.RICE_BALL),
                5.0
        ));
        factory.register(RDKitchenRecipeKeys.GRILLED_PORK_RICE_BALLS, new KitchenRecipe(
                CUTTING_BOARD,
                ingredients(Items.PORKCHOP),
                IngredientStack.of(RDCuisineItems.GRILLED_PORK_RICE_BALLS),
                6.0
        ));
        factory.register(RDKitchenRecipeKeys.WARM_RICE_BALL, new KitchenRecipe(
                CUTTING_BOARD,
                ingredients(RDIngredientItems.ONION, RDIngredientItems.TROUT),
                IngredientStack.of(RDCuisineItems.WARM_RICE_BALL),
                8.0
        ));
        factory.register(RDKitchenRecipeKeys.FAILING_SAKURA_SNOW, new KitchenRecipe(
                CUTTING_BOARD,
                ingredients(RDIngredientItems.SUPREME_TUNA),
                IngredientStack.of(RDCuisineItems.FAILING_SAKURA_SNOW),
                12.0
        ));
        factory.register(RDKitchenRecipeKeys.COLD_TOFU, new KitchenRecipe(
                CUTTING_BOARD,
                ingredients(RDIngredientItems.WHITE_RADISH, RDIngredientItems.TOFU),
                IngredientStack.of(RDCuisineItems.COLD_TOFU),
                5.0
        ));
        factory.register(RDKitchenRecipeKeys.VEGETABLE_SPECIAL, new KitchenRecipe(
                CUTTING_BOARD,
                ingredients(Items.POTATO, RDIngredientItems.ONION, Items.PUMPKIN),
                IngredientStack.of(RDCuisineItems.VEGETABLE_SPECIAL),
                5.0
        ));
        factory.register(RDKitchenRecipeKeys.SASHIMI_PLATTER, new KitchenRecipe(
                CUTTING_BOARD,
                ingredients(RDIngredientItems.SALMON, RDIngredientItems.TUNA),
                IngredientStack.of(RDCuisineItems.SASHIMI_PLATTER),
                5.0
        ));
        factory.register(RDKitchenRecipeKeys.SECRET_DRIED_FISH, new KitchenRecipe(
                CUTTING_BOARD,
                ingredients(RDIngredientItems.TROUT),
                IngredientStack.of(RDCuisineItems.SECRET_DRIED_FISH),
                8.0
        ));
        factory.register(RDKitchenRecipeKeys.COLD_DISH_CARVING, new KitchenRecipe(
                CUTTING_BOARD,
                ingredients(RDIngredientItems.WHITE_RADISH),
                IngredientStack.of(RDCuisineItems.COLD_DISH_CARVING),
                5.0
        ));
        factory.register(RDKitchenRecipeKeys.ARCTIC_SWEET_SHRIMP_AND_PEACH_SALAD, new KitchenRecipe(
                CUTTING_BOARD,
                ingredients(RDIngredientItems.PEACH, RDBlocks.MAGIC_ICE_BLOCK.asItem(), RDIngredientItems.SHRIMP),
                IngredientStack.of(RDCuisineItems.ARCTIC_SWEET_SHRIMP_AND_PEACH_SALAD),
                10.0
        ));
        factory.register(RDKitchenRecipeKeys.MOONLIGHT_DUMPLINGS, new KitchenRecipe(
                CUTTING_BOARD,
                ingredients(RDIngredientItems.MOONFLOWER, RDIngredientItems.STICKY_RICE),
                IngredientStack.of(RDCuisineItems.MOONLIGHT_DUMPLINGS),
                8.0
        ));
        factory.register(RDKitchenRecipeKeys.MOCHI, new KitchenRecipe(
                CUTTING_BOARD,
                ingredients(RDIngredientItems.STICKY_RICE),
                IngredientStack.of(RDCuisineItems.MOCHI),
                7.0
        ));
        factory.register(RDKitchenRecipeKeys.WHITE_PEACH_EIGHT_BRIDGE, new KitchenRecipe(
                CUTTING_BOARD,
                ingredients(RDIngredientItems.STICKY_RICE, RDIngredientItems.PEACH),
                IngredientStack.of(RDCuisineItems.WHITE_PEACH_EIGHT_BRIDGE),
                5.0
        ));
        factory.register(RDKitchenRecipeKeys.MOON_LOVER, new KitchenRecipe(
                CUTTING_BOARD,
                ingredients(RDIngredientItems.BUTTER, RDIngredientItems.FLOUR, Items.EGG, RDIngredientItems.MOONFLOWER),
                IngredientStack.of(RDCuisineItems.MOON_LOVERS),
                10.0
        ));
        factory.register(RDKitchenRecipeKeys.FLOWING_WATER_NOODLES, new KitchenRecipe(
                CUTTING_BOARD,
                ingredients(RDIngredientItems.FLOUR, Items.BAMBOO),
                IngredientStack.of(RDCuisineItems.FLOWING_WATER_NOODLES),
                10.0
        ));
        factory.register(RDKitchenRecipeKeys.MAOYU_TRICOLOR_ICE_CREAM, new KitchenRecipe(
                CUTTING_BOARD,
                ingredients(RDIngredientItems.DEW, RDIngredientItems.TOFU, Items.HONEY_BOTTLE, Items.EGG),
                IngredientStack.of(RDCuisineItems.MAOYU_TRICOLOR_ICE_CREAM),
                8.0
        ));
        factory.register(RDKitchenRecipeKeys.MAOYU_LAVA_TOFU, new KitchenRecipe(
                CUTTING_BOARD,
                ingredients(RDIngredientItems.TOFU, RDIngredientItems.CHILI, Items.BEEF, RDIngredientItems.ONION),
                IngredientStack.of(RDCuisineItems.MAOYU_LAVA_TOFU),
                8.0
        ));
        factory.register(RDKitchenRecipeKeys.SCARLET_DEVILS_CAKE, new KitchenRecipe(
                CUTTING_BOARD,
                ingredients(RDIngredientItems.DEW, Items.PUMPKIN, Items.POTATO, Items.HONEY_BOTTLE),
                IngredientStack.of(RDCuisineItems.SCARLET_DEVILS_CAKE),
                8.0
        ));
        factory.register(RDKitchenRecipeKeys.UNCONSCIOUS_MONSTER_MOUSSE, new KitchenRecipe(
                CUTTING_BOARD,
                ingredients(RDIngredientItems.TOFU, RDIngredientItems.BUTTER, Items.HONEY_BOTTLE, RDIngredientItems.ONION),
                IngredientStack.of(RDCuisineItems.UNCONSCIOUS_MONSTER_MOUSSE),
                8.0
        ));
        factory.register(RDKitchenRecipeKeys.PICKLED_CUCUMBERS, new KitchenRecipe(
                CUTTING_BOARD,
                ingredients(RDIngredientItems.CUCUMBER, RDIngredientItems.BLACK_SALT),
                IngredientStack.of(RDCuisineItems.PICKLED_CUCUMBERS),
                6.0
        ));
        factory.register(RDKitchenRecipeKeys.SEA_URCHIN_SASHIMI, new KitchenRecipe(
                CUTTING_BOARD,
                ingredients(RDIngredientItems.SEA_URCHIN, RDIngredientItems.DEW),
                IngredientStack.of(RDCuisineItems.SEA_URCHIN_SASHIMI),
                8.0
        ));
        factory.register(RDKitchenRecipeKeys.NIGIRI_SUSHI, new KitchenRecipe(
                CUTTING_BOARD,
                ingredients(RDIngredientItems.SALMON, RDIngredientItems.TUNA),
                IngredientStack.of(RDCuisineItems.NIGIRI_SUSHI),
                6.0
        ));
        factory.register(RDKitchenRecipeKeys.GLOOMY_FRUIT_PIE, new KitchenRecipe(
                CUTTING_BOARD,
                ingredients(RDIngredientItems.LEMON, RDIngredientItems.GRAPE, RDIngredientItems.CHEESE),
                IngredientStack.of(RDCuisineItems.GLOOMY_FRUIT_PIE),
                8.0
        ));
        factory.register(RDKitchenRecipeKeys.CRISP_CYCLONE, new KitchenRecipe(
                CUTTING_BOARD,
                ingredients(RDIngredientItems.FLOUR, Items.HONEY_BOTTLE, RDIngredientItems.CICADA_SHELL),
                IngredientStack.of(RDCuisineItems.CRISP_CYCLONE),
                5.0
        ));
        factory.register(RDKitchenRecipeKeys.OEDO_BOAT_FESTIVAL, new KitchenRecipe(
                CUTTING_BOARD,
                ingredients(RDIngredientItems.SALMON, RDIngredientItems.TUNA, RDIngredientItems.SUPREME_TUNA, RDIngredientItems.TROUT, RDBlocks.MAGIC_ICE_BLOCK.asItem()),
                IngredientStack.of(RDCuisineItems.OEDO_BOAT_FESTIVAL),
                24.0
        ));
        factory.register(RDKitchenRecipeKeys.CAT_FOOD, new KitchenRecipe(
                CUTTING_BOARD,
                ingredients(RDIngredientItems.TROUT, RDIngredientItems.DEW, RDIngredientItems.FLOUR),
                IngredientStack.of(RDCuisineItems.CAT_FOOD),
                5.0
        ));
        factory.register(RDKitchenRecipeKeys.SKINNY_HORSE_DUMPLING, new KitchenRecipe(
                CUTTING_BOARD,
                ingredients(RDIngredientItems.STICKY_RICE, RDIngredientItems.STICKY_RICE),
                IngredientStack.of(RDCuisineItems.SKINNY_HORSE_DUMPLING),
                9.0
        ));
        factory.register(RDKitchenRecipeKeys.GENSOKYO_STAR_LOTUS_SHIP, new KitchenRecipe(
                CUTTING_BOARD,
                ingredients(Items.PUMPKIN, RDIngredientItems.LOTUS_NUTS, RDIngredientItems.TUNA, RDIngredientItems.TWIN_LOTUS, RDIngredientItems.MOONFLOWER),
                IngredientStack.of(RDCuisineItems.GENSOKYO_STAR_LOTUS_SHIP),
                13.0
        ));
        factory.register(RDKitchenRecipeKeys.CANDIED_CHESTNUTS, new KitchenRecipe(
                CUTTING_BOARD,
                ingredients(Items.HONEY_BOTTLE, RDIngredientItems.CHESTNUT),
                IngredientStack.of(RDCuisineItems.CANDIED_CHESTNUTS),
                6.0
        ));
        factory.register(RDKitchenRecipeKeys.REVERSING_THE_WORLD, new KitchenRecipe(
                CUTTING_BOARD,
                ingredients(Items.BAMBOO, RDIngredientItems.FLOWERS, RDIngredientItems.PLUM, RDIngredientItems.BLACK_PORK, RDIngredientItems.TRUFFLE),
                IngredientStack.of(RDCuisineItems.REVERSING_THE_WORLD),
                12.0
        ));
        factory.register(RDKitchenRecipeKeys.RED_BEAN_DAIFUKU, new KitchenRecipe(
                CUTTING_BOARD,
                ingredients(RDIngredientItems.RED_BEANS, RDIngredientItems.STICKY_RICE),
                IngredientStack.of(RDCuisineItems.RED_BEAN_DAIFUKU),
                7.0
        ));
        factory.register(RDKitchenRecipeKeys.BAMBOO_TUBE_ROASTED_DRUNKEN_SHRIMP, new KitchenRecipe(
                CUTTING_BOARD,
                ingredients(Items.BAMBOO, RDIngredientItems.SHRIMP, RDIngredientItems.BROCCOLI),
                IngredientStack.of(RDCuisineItems.BAMBOO_TUBE_ROASTED_DRUNKEN_SHRIMP),
                5.0
        ));
        factory.register(RDKitchenRecipeKeys.CATS_PLAYING_IN_WATER, new KitchenRecipe(
                CUTTING_BOARD,
                ingredients(RDIngredientItems.PEACH, RDIngredientItems.FICUS_MICROCARPA, RDIngredientItems.CREAM, RDIngredientItems.FLOUR, Items.COCOA_BEANS),
                IngredientStack.of(RDCuisineItems.CATS_PLAYING_IN_WATER),
                12.0
        ));
        factory.register(RDKitchenRecipeKeys.MOONLIGHT_OVER_LOTUS_POND, new KitchenRecipe(
                CUTTING_BOARD,
                ingredients(RDIngredientItems.GRAPE, RDIngredientItems.FICUS_MICROCARPA, RDIngredientItems.CREAM, RDIngredientItems.TREMELLA),
                IngredientStack.of(RDCuisineItems.MOONLIGHT_OVER_LOTUS_POND),
                12.0
        ));
        factory.register(RDKitchenRecipeKeys.LONGYIN_PEACH, new KitchenRecipe(
                CUTTING_BOARD,
                ingredients(Items.COCOA_BEANS, RDIngredientItems.PEACH, RDIngredientItems.PEACH, RDIngredientItems.PEACH, RDIngredientItems.PEACH),
                IngredientStack.of(RDCuisineItems.LONGYIN_PEACH),
                18.0
        ));
        factory.register(RDKitchenRecipeKeys.MOLECULAR_EGG, new KitchenRecipe(
                CUTTING_BOARD,
                ingredients(Items.COCOA_BEANS, Items.PUMPKIN, RDIngredientItems.CREAM),
                IngredientStack.of(RDCuisineItems.MOLECULAR_EGG),
                18.0
        ));
    }
}
