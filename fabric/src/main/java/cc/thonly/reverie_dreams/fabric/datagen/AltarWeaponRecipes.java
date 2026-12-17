package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.recipe.entry.GensokyoAltarRecipe;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.item.RDIngredientItems;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import net.minecraft.world.item.Items;

import java.util.List;

final class AltarWeaponRecipes {
    static void generate(GensokyoAltarRecipeProvider provider) {
        provider.factory.register(RDItems.HAKUREI_CANE, new GensokyoAltarRecipe(
                provider.ofItem(Items.WOODEN_SWORD),
                List.of(
                        provider.ofEmpty(), provider.ofItem(Items.PAPER, 6), provider.ofItem(Items.PAPER, 6),
                        provider.ofItem(Items.IRON_INGOT, 1), provider.ofItem(Items.PAPER, 6),
                        provider.ofItem(Items.STICK, 1), provider.ofEmpty(), provider.ofItem(Items.PAPER, 3)
                ),
                provider.ofItem(RDItems.HAKUREI_CANE)
        ));
        provider.factory.register(RDItems.WIND_BLESSING_CANE, new GensokyoAltarRecipe(
                provider.ofItem(Items.WOODEN_SWORD),
                List.of(
                        provider.ofEmpty(), provider.ofItem(Items.PAPER, 5), provider.ofItem(Items.PAPER, 7),
                        provider.ofItem(Items.WIND_CHARGE, 12), provider.ofItem(Items.PAPER, 5),
                        provider.ofItem(Items.STICK, 1), provider.ofEmpty(), provider.ofItem(Items.PAPER, 2)
                ),
                provider.ofItem(RDItems.WIND_BLESSING_CANE)
        ));
        provider.factory.register(RDItems.MAGIC_BROOM, new GensokyoAltarRecipe(
                provider.ofItem(Items.REDSTONE_BLOCK, 3),
                List.of(
                        provider.ofItem(Items.HAY_BLOCK, 2), provider.ofItem(Items.LEAD), provider.ofItem(Items.SADDLE),
                        provider.ofItem(Items.HAY_BLOCK, 2), provider.ofItem(Items.STICK, 3),
                        provider.ofItem(Items.HAY_BLOCK, 2), provider.ofItem(Items.SLIME_BALL), provider.ofItem(Items.ENDER_PEARL, 2)
                ),
                provider.ofItem(RDItems.MAGIC_BROOM)
        ));
        provider.factory.register(RDItems.KNIFE, new GensokyoAltarRecipe(
                provider.ofItem(RDBlocks.SILVER_BLOCK, 3),
                List.of(
                        provider.ofItem(RDItems.SILVER_SWORD), provider.ofEmpty(), provider.ofItem(RDItems.SILVER_INGOT, 6),
                        provider.ofItem(RDItems.SILVER_SWORD), provider.ofItem(Items.DIAMOND, 4),
                        provider.ofItem(Items.STICK, 6), provider.ofEmpty(), provider.ofEmpty()
                ),
                provider.ofItem(RDItems.KNIFE)
        ));
        provider.factory.register(RDItems.ROKANKEN, new GensokyoAltarRecipe(
                provider.ofItem(Items.DIAMOND_SWORD),
                List.of(
                        provider.ofItem(Items.SOUL_SAND, 7), provider.ofItem(Items.SOUL_SAND, 8), provider.ofItem(RDItems.SILVER_INGOT, 12),
                        provider.ofItem(Items.SOUL_SAND, 6), provider.ofEmpty(),
                        provider.ofItem(Items.STRIPPED_CHERRY_LOG, 4), provider.ofEmpty(), provider.ofEmpty()
                ),
                provider.ofItem(RDItems.ROKANKEN)
        ));
        provider.factory.register(RDItems.HAKUROKEN, new GensokyoAltarRecipe(
                provider.ofItem(Items.DIAMOND_SWORD),
                List.of(
                        provider.ofItem(Items.SOUL_SAND, 8), provider.ofItem(Items.SOUL_SAND, 9), provider.ofItem(RDItems.SILVER_INGOT, 12),
                        provider.ofItem(Items.SOUL_SAND, 7), provider.ofEmpty(),
                        provider.ofItem(Items.STRIPPED_CHERRY_LOG, 4), provider.ofEmpty(), provider.ofItem(RDItems.SPEED_FEATHER, 4)
                ),
                provider.ofItem(RDItems.HAKUROKEN)
        ));
        provider.factory.register(RDItems.PAPILIO_PATTERN_FAN, new GensokyoAltarRecipe(
                provider.ofItem(Items.IRON_INGOT, 1),
                List.of(
                        provider.ofEmpty(), provider.ofItem(Items.BLUE_WOOL, 3), provider.ofItem(Items.PURPLE_WOOL, 3),
                        provider.ofItem(Items.SOUL_SAND, 9), provider.ofItem(Items.PINK_WOOL, 3),
                        provider.ofItem(Items.STRIPPED_CHERRY_LOG, 5), provider.ofItem(Items.CHERRY_SAPLING), provider.ofEmpty()
                ),
                provider.ofItem(RDItems.PAPILIO_PATTERN_FAN)
        ));
        provider.factory.register(RDItems.GUNGNIR, new GensokyoAltarRecipe(
                provider.ofItem(Items.DIAMOND_AXE),
                List.of(
                        provider.ofItem(Items.DIAMOND, 2), provider.ofItem(Items.IRON_INGOT, 5), provider.ofItem(Items.REDSTONE_BLOCK, 2),
                        provider.ofItem(Items.SOUL_SAND, 9), provider.ofItem(Items.IRON_INGOT, 5),
                        provider.ofItem(Items.BREEZE_ROD, 5), provider.ofItem(Items.SOUL_SAND, 6), provider.ofEmpty()
                ),
                provider.ofItem(RDItems.GUNGNIR)
        ));
        provider.factory.register(RDItems.LEVATIN, new GensokyoAltarRecipe(
                provider.ofItem(Items.NETHERITE_HOE),
                List.of(
                        provider.ofItem(Items.NETHERITE_INGOT, 2), provider.ofItem(Items.GOLD_INGOT, 5), provider.ofItem(Items.NETHERITE_INGOT, 1),
                        provider.ofItem(Items.REDSTONE, 3), provider.ofItem(Items.IRON_INGOT, 5),
                        provider.ofItem(Items.BLAZE_ROD, 4), provider.ofItem(Items.SOUL_SAND, 4), provider.ofItem(Items.COAL, 11)
                ),
                provider.ofItem(RDItems.LEVATIN)
        ));
        provider.factory.register(RDItems.IBUKIHO, new GensokyoAltarRecipe(
                provider.ofItem(Items.HONEY_BOTTLE),
                List.of(
                        provider.ofItem(Items.GOLD_INGOT, 8), provider.ofItem(Items.GOLD_INGOT, 5), provider.ofItem(Items.SUGAR, 1),
                        provider.ofItem(Items.REDSTONE, 8), provider.ofItem(Items.GHAST_TEAR, 8),
                        provider.ofItem(Items.DIAMOND, 4), provider.ofItem(Items.BLAZE_ROD, 8), provider.ofItem(Items.FERMENTED_SPIDER_EYE, 8)
                ),
                provider.ofItem(RDItems.IBUKIHO)
        ));
        provider.factory.register(RDItems.SWORD_OF_HISOU, new GensokyoAltarRecipe(
                provider.ofItem(Items.DIAMOND_SWORD),
                List.of(
                        provider.ofItem(Items.GOLD_INGOT, 7), provider.ofItem(Items.DIAMOND, 5), provider.ofItem(Items.COPPER_INGOT, 2),
                        provider.ofItem(Items.REDSTONE, 6), provider.ofItem(Items.REDSTONE, 6),
                        provider.ofItem(Items.BLAZE_ROD, 4), provider.ofItem(RDIngredientItems.PEACH, 7), provider.ofItem(Items.APPLE, 6)
                ),
                provider.ofItem(RDItems.SWORD_OF_HISOU)
        ));
        provider.factory.register(RDItems.MANPOZUCHI, new GensokyoAltarRecipe(
                provider.ofItem(Items.MACE),
                List.of(
                        provider.ofItem(Items.GOLD_INGOT, 2), provider.ofItem(Items.END_ROD, 1), provider.ofItem(Items.IRON_INGOT, 2),
                        provider.ofItem(Items.REDSTONE, 8), provider.ofItem(Items.COPPER_INGOT, 7),
                        provider.ofItem(Items.IRON_NUGGET, 18), provider.ofItem(Items.DIAMOND, 4), provider.ofItem(Items.GOLD_NUGGET, 18)
                ),
                provider.ofItem(RDItems.MANPOZUCHI)
        ));
        provider.factory.register(RDItems.NUE_TRIDENT, new GensokyoAltarRecipe(
                provider.ofItem(Items.TRIDENT),
                List.of(
                        provider.ofEmpty(), provider.ofEmpty(), provider.ofItem(Items.COMPASS),
                        provider.ofItem(Items.HEART_OF_THE_SEA), provider.ofItem(Items.COD, 3),
                        provider.ofItem(Items.NETHERITE_INGOT), provider.ofItem(Items.OAK_LOG, 8), provider.ofEmpty()
                ),
                provider.ofItem(RDItems.NUE_TRIDENT)
        ));
        provider.factory.register(RDItems.TREASURE_HUNTING_ROD, new GensokyoAltarRecipe(
                provider.ofItem(Items.DIAMOND_PICKAXE),
                List.of(
                        provider.ofItem(Items.IRON_INGOT, 5), provider.ofItem(Items.IRON_INGOT, 6), provider.ofItem(Items.RABBIT_FOOT, 9),
                        provider.ofItem(Items.NETHERITE_INGOT), provider.ofItem(Items.GOLD_INGOT, 10),
                        provider.ofItem(Items.NETHERITE_INGOT), provider.ofItem(Items.REDSTONE, 8), provider.ofItem(Items.STONE_BUTTON, 1)
                ),
                provider.ofItem(RDItems.TREASURE_HUNTING_ROD)
        ));
        provider.factory.register(RDItems.TRUMPET_GUN, new GensokyoAltarRecipe(
                provider.ofItem(Items.CROSSBOW),
                List.of(
                        provider.ofItem(RDBlocks.POWER_BLOCK, 5), provider.ofItem(Items.FERMENTED_SPIDER_EYE, 2), provider.ofItem(Items.RABBIT_FOOT, 5),
                        provider.ofItem(RDBlocks.POWER_BLOCK, 4), provider.ofItem(Items.GOLD_INGOT, 5),
                        provider.ofItem(Items.HONEYCOMB), provider.ofItem(Items.IRON_NUGGET, 3), provider.ofItem(Items.BLAZE_ROD, 3)
                ),
                provider.ofItem(RDItems.TRUMPET_GUN)
        ));
        provider.factory.register(RDItems.DEATH_SCYTHE, new GensokyoAltarRecipe(
                provider.ofItem(Items.NETHERITE_HOE),
                List.of(
                        provider.ofItem(Items.SOUL_SAND, 32), provider.ofItem(Items.SOUL_SAND, 16), provider.ofItem(Items.SOUL_SAND, 8),
                        provider.ofItem(Items.NETHERITE_INGOT, 2), provider.ofItem(Items.DIAMOND, 5),
                        provider.ofItem(Items.ROTTEN_FLESH, 8), provider.ofItem(Items.BONE, 7)
                ),
                provider.ofItem(RDItems.DEATH_SCYTHE)
        ));

    }
    private AltarWeaponRecipes() {}
}
