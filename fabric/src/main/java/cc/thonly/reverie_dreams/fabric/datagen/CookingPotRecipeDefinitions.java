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
import java.util.List;
import static cc.thonly.reverie_dreams.fabric.datagen.KitchenRecipeDefinitions.ingredients;

public final class CookingPotRecipeDefinitions {
    private static final Identifier COOKING_POT = KitchenRecipeType.TypeInstance.COOKING_POT.toId();
    private static final Identifier GRILL = KitchenRecipeType.TypeInstance.GRILL.toId();
    private static final Identifier CUTTING_BOARD = KitchenRecipeType.TypeInstance.CUTTING_BOARD.toId();
    private static final Identifier STEAMER = KitchenRecipeType.TypeInstance.STEAMER.toId();
    private static final Identifier FRYING_PAN = KitchenRecipeType.TypeInstance.FRYING_PAN.toId();

    private CookingPotRecipeDefinitions() {}

    public static void register(Factory<KitchenRecipe> factory) {
        factory.register(RDKitchenRecipeKeys.SEAFOOD_MISO_SOUP, new KitchenRecipe(
                COOKING_POT,
                List.of(
                        IngredientStack.of(Items.KELP)
                ),
                IngredientStack.of(RDCuisineItems.SEAFOOD_MISO_SOUP),
                6.0
        ));
        factory.register(RDKitchenRecipeKeys.TOFU_MISO, new KitchenRecipe(
                COOKING_POT,
                ingredients(RDIngredientItems.TOFU),
                IngredientStack.of(RDCuisineItems.TOFU_MISO),
                7.0
        ));
        factory.register(RDKitchenRecipeKeys.STRENGTH_SOUP, new KitchenRecipe(
                COOKING_POT,
                ingredients(RDIngredientItems.WILD_BOAR_MEAT, Items.KELP),
                IngredientStack.of(RDCuisineItems.STRENGTH_SOUP),
                7.0
        ));
        factory.register(RDKitchenRecipeKeys.GAME_SOUP, new KitchenRecipe(
                COOKING_POT,
                ingredients(Items.POTATO, Items.PUMPKIN, RDIngredientItems.BLACK_PORK),
                IngredientStack.of(RDCuisineItems.GAME_SOUP),
                7.0
        ));
        factory.register(RDKitchenRecipeKeys.PORK_RICE, new KitchenRecipe(
                COOKING_POT,
                ingredients(Items.PORKCHOP),
                IngredientStack.of(RDCuisineItems.PORK_RICE),
                7.0
        ));
        factory.register(RDKitchenRecipeKeys.BEEF_RICE, new KitchenRecipe(
                COOKING_POT,
                ingredients(Items.BEEF),
                IngredientStack.of(RDCuisineItems.BEEF_RICE),
                7.0
        ));
        factory.register(RDKitchenRecipeKeys.SNOW_WHITE, new KitchenRecipe(
                COOKING_POT,
                ingredients(Items.PUFFERFISH, RDIngredientItems.HAGFISH, Items.KELP),
                IngredientStack.of(RDCuisineItems.SNOW_WHITE),
                12.0
        ));
        factory.register(RDKitchenRecipeKeys.TOFU_POT, new KitchenRecipe(
                COOKING_POT,
                ingredients(RDIngredientItems.TOFU),
                IngredientStack.of(RDCuisineItems.TOFU_POT),
                5.0
        ));
        factory.register(RDKitchenRecipeKeys.ZHAJI, new KitchenRecipe(
                COOKING_POT,
                ingredients(Items.KELP, RDIngredientItems.TOFU, RDIngredientItems.TROUT),
                IngredientStack.of(RDCuisineItems.ZHAJI),
                5.0
        ));
        factory.register(RDKitchenRecipeKeys.GRAND_BANQUET, new KitchenRecipe(
                COOKING_POT,
                ingredients(RDIngredientItems.BLACK_PORK, RDIngredientItems.WAGYU_BEEF, RDIngredientItems.PUFF_YO_FRUIT),
                IngredientStack.of(RDCuisineItems.GRAND_BANQUET),
                10.0
        ));
        factory.register(RDKitchenRecipeKeys.TONKOTSU_RAMEN, new KitchenRecipe(
                COOKING_POT,
                ingredients(Items.PORKCHOP, Items.EGG, Items.KELP),
                IngredientStack.of(RDCuisineItems.TONKOTSU_RAMEN),
                8.0
        ));
        factory.register(RDKitchenRecipeKeys.MAGMA, new KitchenRecipe(
                COOKING_POT,
                ingredients(Items.BEEF, RDIngredientItems.WAGYU_BEEF, RDIngredientItems.PUFF_YO_FRUIT, RDIngredientItems.TRUFFLE),
                IngredientStack.of(RDCuisineItems.MAGMA),
                8.0
        ));
        factory.register(RDKitchenRecipeKeys.PEACH_BLOSSOM_SOUP, new KitchenRecipe(
                COOKING_POT,
                ingredients(RDIngredientItems.PEACH, RDBlocks.MAGIC_ICE_BLOCK.asItem(), RDIngredientItems.DEW),
                IngredientStack.of(RDCuisineItems.PEACH_BLOSSOM_SOUP),
                8.0
        ));
        factory.register(RDKitchenRecipeKeys.REAL_SEAFOOD_MISO_SOUP, new KitchenRecipe(
                COOKING_POT,
                ingredients(RDIngredientItems.SALMON, RDIngredientItems.TROUT),
                IngredientStack.of(RDCuisineItems.REAL_SEAFOOD_MISO_SOUP),
                8.0
        ));
        factory.register(RDKitchenRecipeKeys.COOKING_TOFU, new KitchenRecipe(
                COOKING_POT,
                ingredients(RDIngredientItems.TOFU),
                IngredientStack.of(RDCuisineItems.COOKING_TOFU),
                7.0
        ));
        factory.register(RDKitchenRecipeKeys.GINKO_AND_RADISH_PORK_RIB_SOUP, new KitchenRecipe(
                COOKING_POT,
                ingredients(RDIngredientItems.GINKGO, RDIngredientItems.WHITE_RADISH, Items.PORKCHOP),
                IngredientStack.of(RDCuisineItems.GINKGO_AND_RADISH_PORK_RIB_SOUP),
                7.0
        ));
        factory.register(RDKitchenRecipeKeys.BOILED_FISH, new KitchenRecipe(
                COOKING_POT,
                ingredients(RDIngredientItems.TROUT, RDIngredientItems.CHILI),
                IngredientStack.of(RDCuisineItems.BOILED_FISH),
                8.0
        ));
        factory.register(RDKitchenRecipeKeys.DUMPLING, new KitchenRecipe(
                COOKING_POT,
                ingredients(RDIngredientItems.FLOUR),
                IngredientStack.of(RDCuisineItems.DUMPLING),
                5.0
        ));
        factory.register(RDKitchenRecipeKeys.GLUTINOUS_RICE_BALLS, new KitchenRecipe(
                COOKING_POT,
                ingredients(RDIngredientItems.STICKY_RICE),
                IngredientStack.of(RDCuisineItems.GLUTINOUS_RICE_BALLS),
                5.0
        ));
        factory.register(RDKitchenRecipeKeys.PSEUDO_JIRITAMA, new KitchenRecipe(
                COOKING_POT,
                ingredients(RDIngredientItems.VENISON, RDIngredientItems.TRUFFLE, RDIngredientItems.CICADA_SHELL),
                IngredientStack.of(RDCuisineItems.PSEUDO_JIRITAMA),
                12.0
        ));
        factory.register(RDKitchenRecipeKeys.SECRET_MUSHROOM_CASSEROLE, new KitchenRecipe(
                COOKING_POT,
                ingredients(RDIngredientItems.TRUFFLE, Items.BROWN_MUSHROOM, RDIngredientItems.DEW),
                IngredientStack.of(RDCuisineItems.SECRET_MUSHROOM_CASSEROLE),
                9.0
        ));
        factory.register(RDKitchenRecipeKeys.MUSHROOM_GIRLS_DANCE_STEW, new KitchenRecipe(
                COOKING_POT,
                ingredients(Items.BROWN_MUSHROOM, RDIngredientItems.SHRIMP, RDIngredientItems.OCTOPUS, RDIngredientItems.CHILI),
                IngredientStack.of(RDCuisineItems.MUSHROOM_GIRLS_DANCE_STEW),
                14.0
        ));
        factory.register(RDKitchenRecipeKeys.MILKY_MUSHROOM_SOUP, new KitchenRecipe(
                COOKING_POT,
                ingredients(Items.BROWN_MUSHROOM, Items.POTATO, RDIngredientItems.CREAM),
                IngredientStack.of(RDCuisineItems.MILKY_MUSHROOM_SOUP),
                8.0
        ));
        factory.register(RDKitchenRecipeKeys.GENSOKYO_BUDDHA_JUMPS_OVER_THE_WALL, new KitchenRecipe(
                COOKING_POT,
                ingredients(RDIngredientItems.WAGYU_BEEF, RDIngredientItems.SUPREME_TUNA, RDIngredientItems.BLACK_PORK, Items.PUFFERFISH, RDIngredientItems.TRUFFLE),
                IngredientStack.of(RDCuisineItems.GENSOKYO_BUDDHA_JUMPS_OVER_THE_WALL),
                18.0
        ));
        factory.register(RDKitchenRecipeKeys.SCREAMING_ODEN, new KitchenRecipe(
                COOKING_POT,
                ingredients(RDIngredientItems.CHILI, RDIngredientItems.CHILI, Items.BEEF, RDIngredientItems.WHITE_RADISH, RDIngredientItems.TOFU),
                IngredientStack.of(RDCuisineItems.SCREAMING_ODEN),
                12.0
        ));
        factory.register(RDKitchenRecipeKeys.LION_HEAD, new KitchenRecipe(
                COOKING_POT,
                ingredients(Items.BEEF),
                IngredientStack.of(RDCuisineItems.LION_HEAD),
                7.0
        ));
        factory.register(RDKitchenRecipeKeys.LUOHAN_VEGETARIAN, new KitchenRecipe(
                COOKING_POT,
                ingredients(RDIngredientItems.UDUMBARA, RDIngredientItems.BAMBOO_SHOOTS, RDIngredientItems.TRUFFLE, RDIngredientItems.PINE_NUT, RDIngredientItems.LOTUS_NUTS),
                IngredientStack.of(RDCuisineItems.LUOHAN_VEGETARIAN),
                12.0
        ));
        factory.register(RDKitchenRecipeKeys.TAICHI_BAGUA_FISH_MAW, new KitchenRecipe(
                COOKING_POT,
                ingredients(RDIngredientItems.SUPREME_TUNA, Items.BROWN_MUSHROOM, RDIngredientItems.WHITE_RADISH, Items.EGG, RDIngredientItems.GINKGO),
                IngredientStack.of(RDCuisineItems.TAICHI_BAGUA_FISH_MAW),
                14.0
        ));
        factory.register(RDKitchenRecipeKeys.TIANSHI_BRAISED_CHESTNUT_MUSHROOMS, new KitchenRecipe(
                COOKING_POT,
                ingredients(RDIngredientItems.CHESTNUT, Items.BROWN_MUSHROOM, RDIngredientItems.TRUFFLE),
                IngredientStack.of(RDCuisineItems.TIANSHI_BRAISED_CHESTNUT_MUSHROOMS),
                8.0
        ));
        factory.register(RDKitchenRecipeKeys.THE_BEAUTY_OF_HAN_PALACE, new KitchenRecipe(
                COOKING_POT,
                ingredients(RDIngredientItems.HAGFISH, RDIngredientItems.TOFU, RDIngredientItems.CRAB, Items.BAMBOO, RDIngredientItems.DEW),
                IngredientStack.of(RDCuisineItems.THE_BEAUTY_OF_HAN_PALACE),
                12.0
        ));
        factory.register(RDKitchenRecipeKeys.BAMBOO_SHOOTS_STEWED_IN_STONE_POT, new KitchenRecipe(
                COOKING_POT,
                ingredients(Items.BAMBOO, RDIngredientItems.BAMBOO_SHOOTS, Items.BEEF),
                IngredientStack.of(RDCuisineItems.BAMBOO_SHOOTS_STEWED_IN_STONE_POT),
                7.0
        ));
        factory.register(RDKitchenRecipeKeys.PLUM_TEA_RICE, new KitchenRecipe(
                COOKING_POT,
                ingredients(RDIngredientItems.PLUM, Items.KELP),
                IngredientStack.of(RDCuisineItems.PLUM_TEA_RICE),
                4.0
        ));
        factory.register(RDKitchenRecipeKeys.GREEN_FAIRY_MUSHROOM, new KitchenRecipe(
                COOKING_POT,
                ingredients(RDIngredientItems.TOON, Items.BROWN_MUSHROOM),
                IngredientStack.of(RDCuisineItems.GREEN_FAIRY_MUSHROOM),
                6.0
        ));
        factory.register(RDKitchenRecipeKeys.POISONOUS_GARDEN, new KitchenRecipe(
                COOKING_POT,
                ingredients(Items.PUFFERFISH, RDIngredientItems.PLUM, RDIngredientItems.HAGFISH, RDIngredientItems.GINKGO),
                IngredientStack.of(RDCuisineItems.POISONOUS_GARDEN),
                8.0
        ));
        factory.register(RDKitchenRecipeKeys.BEEF_HOT_POT, new KitchenRecipe(
                COOKING_POT,
                ingredients(RDIngredientItems.CHILI, RDIngredientItems.WHITE_RADISH, RDIngredientItems.TRUFFLE, Items.BEEF, RDIngredientItems.WAGYU_BEEF),
                IngredientStack.of(RDCuisineItems.BEEF_HOT_POT),
                5.0
        ));
        factory.register(RDKitchenRecipeKeys.SEA_URCHIN_SHINGEN_PANCAKE, new KitchenRecipe(
                COOKING_POT,
                ingredients(RDIngredientItems.SEA_URCHIN, RDIngredientItems.TUNA, RDIngredientItems.TREMELLA, RDIngredientItems.DEW),
                IngredientStack.of(RDCuisineItems.SEA_URCHIN_SHINGEN_PANCAKE),
                12.0
        ));
        factory.register(RDKitchenRecipeKeys.HEART_PORRIDGE_GRUEL, new KitchenRecipe(
                COOKING_POT,
                ingredients(RDIngredientItems.TREMELLA, RDIngredientItems.LOTUS_NUTS),
                IngredientStack.of(RDCuisineItems.HEART_PORRIDGE_GRUEL),
                5.0
        ));
        factory.register(RDKitchenRecipeKeys.SUPERME_SEAFOOD_NOODLES, new KitchenRecipe(
                COOKING_POT,
                ingredients(RDIngredientItems.SUPREME_TUNA, Items.KELP, RDIngredientItems.OCTOPUS, RDIngredientItems.CRAB, RDIngredientItems.SHRIMP),
                IngredientStack.of(RDCuisineItems.SUPERME_SEAFOOD_NOODLES),
                12.0
        ));
    }
}
