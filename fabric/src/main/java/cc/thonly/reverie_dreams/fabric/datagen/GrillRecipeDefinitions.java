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

public final class GrillRecipeDefinitions {
    private static final Identifier COOKING_POT = KitchenRecipeType.TypeInstance.COOKING_POT.toId();
    private static final Identifier GRILL = KitchenRecipeType.TypeInstance.GRILL.toId();
    private static final Identifier CUTTING_BOARD = KitchenRecipeType.TypeInstance.CUTTING_BOARD.toId();
    private static final Identifier STEAMER = KitchenRecipeType.TypeInstance.STEAMER.toId();
    private static final Identifier FRYING_PAN = KitchenRecipeType.TypeInstance.FRYING_PAN.toId();

    private GrillRecipeDefinitions() {}

    public static void register(Factory<KitchenRecipe> factory) {
        // 烧烤架
        factory.register(RDKitchenRecipeKeys.PORK_AND_TROUT_SMOKED, new KitchenRecipe(
                GRILL,
                ingredients(RDIngredientItems.TROUT, Items.PORKCHOP),
                IngredientStack.of(RDCuisineItems.PORK_AND_TROUT_SMOKED),
                7.0
        ));
        factory.register(RDKitchenRecipeKeys.GRILLED_HAGFISH, new KitchenRecipe(
                GRILL,
                ingredients(RDIngredientItems.HAGFISH),
                IngredientStack.of(RDCuisineItems.GRILLED_HAGFISH),
                7.0
        ));
        factory.register(RDKitchenRecipeKeys.ENERGY_STRING, new KitchenRecipe(
                GRILL,
                ingredients(Items.BEEF, RDIngredientItems.ONION, Items.PUMPKIN),
                IngredientStack.of(RDCuisineItems.ENERGY_STRING),
                12.0
        ));
        factory.register(RDKitchenRecipeKeys.TWO_HEAVENS_ONE_STYLE, new KitchenRecipe(
                GRILL,
                ingredients(RDIngredientItems.BLACK_PORK, RDIngredientItems.WILD_BOAR_MEAT),
                IngredientStack.of(RDCuisineItems.TWO_HEAVENS_ONE_STYLE),
                18.0
        ));
        factory.register(RDKitchenRecipeKeys.ROASTED_MUSHROOMS, new KitchenRecipe(
                GRILL,
                ingredients(Items.BROWN_MUSHROOM),
                IngredientStack.of(RDCuisineItems.ROASTED_MUSHROOMS),
                6.0
        ));
        factory.register(RDKitchenRecipeKeys.HONEY_BBQ_PORK, new KitchenRecipe(
                GRILL,
                ingredients(Items.PORKCHOP, Items.HONEY_BOTTLE),
                IngredientStack.of(RDCuisineItems.HONEY_BBQ_PORK),
                7.0
        ));
        factory.register(RDKitchenRecipeKeys.PHOENIX, new KitchenRecipe(
                GRILL,
                ingredients(RDIngredientItems.FLOUR, Items.HONEY_BOTTLE, Items.POTATO, RDIngredientItems.ONION, RDIngredientItems.WHITE_RADISH),
                IngredientStack.of(RDCuisineItems.PHOENIX),
                12.0
        ));
        factory.register(RDKitchenRecipeKeys.HORAI_DAMA_NO_RDA, new KitchenRecipe(
                GRILL,
                ingredients(Items.BAMBOO, Items.PORKCHOP, RDIngredientItems.SALMON, RDIngredientItems.WAGYU_BEEF, RDIngredientItems.VENISON),
                IngredientStack.of(RDCuisineItems.HORAI_DAMA_NO_EDA),
                13.0
        ));
        factory.register(RDKitchenRecipeKeys.ALL_MEAT_FEAST, new KitchenRecipe(
                GRILL,
                ingredients(RDIngredientItems.WILD_BOAR_MEAT, RDIngredientItems.VENISON, RDIngredientItems.BLACK_PORK, RDIngredientItems.WAGYU_BEEF),
                IngredientStack.of(RDCuisineItems.ALL_MEAT_FEAST),
                14.0
        ));
        factory.register(RDKitchenRecipeKeys.ONE_HIT_KILL, new KitchenRecipe(
                GRILL,
                ingredients(RDIngredientItems.WILD_BOAR_MEAT, RDIngredientItems.VENISON, RDIngredientItems.ONION),
                IngredientStack.of(RDCuisineItems.ONE_HIT_KILL),
                9.0
        ));
        factory.register(RDKitchenRecipeKeys.BAKED_SWEET_POTATOES, new KitchenRecipe(
                GRILL,
                ingredients(RDIngredientItems.SWEET_POTATO),
                IngredientStack.of(RDCuisineItems.BAKED_SWEET_POTATOES),
                6.0
        ));
        factory.register(RDKitchenRecipeKeys.BISCAY_BISCUITS, new KitchenRecipe(
                GRILL,
                ingredients(RDIngredientItems.FLOUR, RDIngredientItems.CHEESE),
                IngredientStack.of(RDCuisineItems.BISCAY_BISCUITS),
                5.0
        ));
        factory.register(RDKitchenRecipeKeys.PIRATE_BACON, new KitchenRecipe(
                GRILL,
                ingredients(Items.BEEF, RDIngredientItems.BLACK_SALT, RDIngredientItems.CHILI, Items.HONEY_BOTTLE),
                IngredientStack.of(RDCuisineItems.PIRATE_BACON),
                9.0
        ));
        factory.register(RDKitchenRecipeKeys.FANTASY_IS_ALL_THE_RAGE, new KitchenRecipe(
                GRILL,
                ingredients(RDIngredientItems.ONION, RDIngredientItems.WILD_BOAR_MEAT, Items.BEEF, RDIngredientItems.TRUFFLE, RDIngredientItems.TOMATO),
                IngredientStack.of(RDCuisineItems.FANTASY_IS_ALL_THE_RAGE),
                18.0
        ));
        factory.register(RDKitchenRecipeKeys.CAT_KULULI, new KitchenRecipe(
                GRILL,
                ingredients(Items.COCOA_BEANS, RDIngredientItems.FLOUR, Items.EGG),
                IngredientStack.of(RDCuisineItems.CAT_KULULI),
                7.0
        ));
        factory.register(RDKitchenRecipeKeys.CAT_PIZZA, new KitchenRecipe(
                GRILL,
                ingredients(Items.BROWN_MUSHROOM, RDIngredientItems.ONION, RDIngredientItems.BROCCOLI, RDIngredientItems.WILD_BOAR_MEAT),
                IngredientStack.of(RDCuisineItems.CAT_PIZZA),
                10.0
        ));
    }
}
