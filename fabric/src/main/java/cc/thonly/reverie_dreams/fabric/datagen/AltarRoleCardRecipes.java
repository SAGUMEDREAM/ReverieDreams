package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.item.IngredientStack;
import cc.thonly.reverie_dreams.registry.content.RoleCards;
import cc.thonly.reverie_dreams.registry.content.item.RDIngredientItems;
import net.minecraft.world.item.Items;


final class AltarRoleCardRecipes {
    static void generate(GensokyoAltarRecipeProvider provider) {
        provider.registerRoleCard(RoleCards.PROTAGONIST_GROUP
                .createRecipeBuilder()
                .itemStack(IngredientStack.of(Items.REDSTONE_BLOCK, 2), IngredientStack.of(Items.OBSIDIAN, 5))
                .build());
        provider.registerRoleCard(RoleCards.KOUMAKYOU
                .createRecipeBuilder()
                .itemStack(IngredientStack.of(Items.SOUL_SAND, 12), IngredientStack.of(Items.NETHERRACK, 12))
                .build());
        provider.registerRoleCard(RoleCards.YOUYOUMU
                .createRecipeBuilder()
                .itemStack(IngredientStack.of(Items.CHERRY_LEAVES, 26), IngredientStack.of(Items.IRON_SWORD, 1))
                .build());
        provider.registerRoleCard(RoleCards.EIYASHOU
                .createRecipeBuilder()
                .itemStack(IngredientStack.of(Items.BAMBOO, 50), IngredientStack.of(Items.END_STONE, 24))
                .build());
        provider.registerRoleCard(RoleCards.KAEIZUKA
                .createRecipeBuilder()
                .itemStack(IngredientStack.of(Items.DANDELION, 30), IngredientStack.of(Items.ALLIUM, 30))
                .build());
        provider.registerRoleCard(RoleCards.FUUJINROKU
                .createRecipeBuilder()
                .itemStack(IngredientStack.of(Items.LEAF_LITTER, 40), IngredientStack.of(Items.STONE, 40))
                .build());
        provider.registerRoleCard(RoleCards.CHIREIDEN
                .createRecipeBuilder()
                .itemStack(IngredientStack.of(Items.ROSE_BUSH, 40), IngredientStack.of(Items.NETHERRACK, 45))
                .build());
        provider.registerRoleCard(RoleCards.SEIRENSEN
                .createRecipeBuilder()
                .itemStack(IngredientStack.of(Items.GOLD_INGOT, 28), IngredientStack.of(Items.BIRCH_BOAT, 1))
                .build());
        provider.registerRoleCard(RoleCards.SHINREIBYOU
                .createRecipeBuilder()
                .itemStack(IngredientStack.of(Items.SOUL_SAND, 38), IngredientStack.of(Items.ROTTEN_FLESH, 18))
                .build());
        provider.registerRoleCard(RoleCards.KISHINJOU
                .createRecipeBuilder()
                .itemStack(IngredientStack.of(Items.BLAZE_ROD, 26), IngredientStack.of(Items.NETHER_BRICKS, 30))
                .build());
        provider.registerRoleCard(RoleCards.KANJUDEN
                .createRecipeBuilder()
                .itemStack(IngredientStack.of(Items.END_STONE, 32), IngredientStack.of(Items.NETHERRACK, 32))
                .build());
        provider.registerRoleCard(RoleCards.TENKUUSHOU
                .createRecipeBuilder()
                .itemStack(IngredientStack.of(Items.GRASS_BLOCK, 29), IngredientStack.of(Items.LEAF_LITTER, 43))
                .build());
        provider.registerRoleCard(RoleCards.KIKEIJUU
                .createRecipeBuilder()
                .itemStack(IngredientStack.of(Items.DIRT, 44), IngredientStack.of(Items.BLAZE_POWDER, 30))
                .build());
        provider.registerRoleCard(RoleCards.KOURYUUDOU
                .createRecipeBuilder()
                .itemStack(IngredientStack.of(Items.GOLD_INGOT, 31), IngredientStack.of(Items.DIAMOND, 23))
                .build());
        provider.registerRoleCard(RoleCards.JUUOUEN
                .createRecipeBuilder()
                .itemStack(IngredientStack.of(Items.LEATHER, 26), IngredientStack.of(Items.PORKCHOP, 20))
                .build());
        provider.registerRoleCard(RoleCards.KINJOUKYOU
                .createRecipeBuilder()
                .itemStack(IngredientStack.of(Items.STONE, 31), IngredientStack.of(Items.GOLD_INGOT, 38))
                .build());
        provider.registerRoleCard(RoleCards.SANGETSUSEI
                .createRecipeBuilder()
                .itemStack(IngredientStack.of(Items.END_STONE, 28), IngredientStack.of(Items.GLOWSTONE, 26))
                .build());
        provider.registerRoleCard(RoleCards.HIFUU
                .createRecipeBuilder()
                .itemStack(IngredientStack.of(Items.BOOK, 19), IngredientStack.of(Items.ENDER_EYE, 20))
                .build());
        provider.registerRoleCard(RoleCards.TASOGARE_FURONTIA
                .createRecipeBuilder()
                .itemStack(IngredientStack.of(Items.GLASS_BOTTLE, 20), IngredientStack.of(RDIngredientItems.PEACH, 15))
                .build());
        }
    private AltarRoleCardRecipes() {}
}
