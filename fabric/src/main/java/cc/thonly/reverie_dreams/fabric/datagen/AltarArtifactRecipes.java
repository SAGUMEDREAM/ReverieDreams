package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.recipe.entry.GensokyoAltarRecipe;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import net.minecraft.world.item.Items;

import java.util.List;

final class AltarArtifactRecipes {
    static void generate(GensokyoAltarRecipeProvider provider) {
        provider.factory.register(RDItems.YIN_YANG_ORB,
                new GensokyoAltarRecipe(
                        provider.ofItem(Items.DIAMOND),
                        List.of(
                                provider.ofItem(Items.BLACK_WOOL), provider.ofItem(Items.GOLDEN_APPLE), provider.ofItem(Items.WHITE_WOOL),
                                provider.ofItem(Items.BLACK_WOOL), provider.ofItem(Items.WHITE_WOOL),
                                provider.ofItem(Items.BLACK_WOOL), provider.ofItem(Items.GOLDEN_APPLE), provider.ofItem(Items.WHITE_WOOL)
                        ),
                        provider.ofItem(RDItems.YIN_YANG_ORB)
                )
        );
        provider.factory.register(RDItems.HORAI_DAMA_NO_EDA,
                new GensokyoAltarRecipe(
                        provider.ofItem(Items.DIAMOND_BLOCK, 2),
                        List.of(
                                provider.ofItem(RDItems.RED_ORB, 20), provider.ofItem(RDItems.BLUE_ORB, 20), provider.ofItem(RDItems.YELLOW_ORB, 20),
                                provider.ofEmpty(), provider.ofItem(RDItems.GREEN_ORB, 10),
                                provider.ofItem(Items.BLAZE_ROD), provider.ofEmpty(), provider.ofItem(RDItems.PURPLE_ORB, 20)
                        ),
                        provider.ofItem(RDItems.HORAI_DAMA_NO_EDA)
                )
        );
        provider.factory.register(RDItems.CROSSING_CHISEL, new GensokyoAltarRecipe(
                provider.ofItem(Items.GOLDEN_HOE),
                List.of(
                        provider.ofItem(Items.ENDER_PEARL, 2), provider.ofItem(Items.GOLD_BLOCK), provider.ofItem(Items.ENDER_PEARL, 4),
                        provider.ofItem(Items.GOLD_INGOT, 4), provider.ofItem(Items.GOLD_INGOT, 4),
                        provider.ofItem(Items.ENDER_PEARL, 8), provider.ofItem(Items.GOLD_BLOCK), provider.ofItem(Items.ENDER_PEARL, 16)
                ),
                provider.ofItem(RDItems.CROSSING_CHISEL)
        ));
        provider.factory.register(RDItems.GAP_BALL, new GensokyoAltarRecipe(
                provider.ofItem(Items.COMPASS),
                List.of(
                        provider.ofItem(Items.PURPLE_DYE, 2), provider.ofItem(Items.ENDER_PEARL, 6), provider.ofItem(Items.REDSTONE_BLOCK, 1),
                        provider.ofItem(Items.MAGENTA_DYE, 2), provider.ofItem(Items.COPPER_INGOT),
                        provider.ofItem(Items.COPPER_INGOT, 6), provider.ofItem(Items.COPPER_INGOT, 7), provider.ofItem(Items.COPPER_INGOT, 8)
                ),
                provider.ofItem(RDItems.GAP_BALL)
        ));
        provider.factory.register(RDItems.BAGUA_FURNACE, new GensokyoAltarRecipe(
                provider.ofItem(Items.COMPASS),
                List.of(
                        provider.ofItem(Items.REDSTONE_BLOCK, 8), provider.ofItem(Items.IRON_INGOT, 12), provider.ofItem(Items.COAL_BLOCK),
                        provider.ofItem(Items.NETHERITE_INGOT, 4), provider.ofItem(Items.COPPER_INGOT, 16),
                        provider.ofItem(Items.COAL_BLOCK), provider.ofItem(Items.IRON_INGOT, 12), provider.ofItem(Items.REDSTONE_BLOCK, 8)
                ),
                provider.ofItem(RDItems.BAGUA_FURNACE)
        ));
        provider.factory.register(RDItems.TIME_STOP_CLOCK, new GensokyoAltarRecipe(
                provider.ofItem(Items.CLOCK),
                List.of(
                        provider.ofItem(Items.PURPLE_DYE, 4), provider.ofItem(Items.REDSTONE_BLOCK, 2), provider.ofItem(Items.PURPLE_DYE, 4),
                        provider.ofItem(Items.GOLD_INGOT, 5), provider.ofItem(Items.ECHO_SHARD, 2),
                        provider.ofItem(Items.PURPLE_DYE, 4), provider.ofItem(Items.REDSTONE_BLOCK, 2), provider.ofItem(Items.PURPLE_DYE, 4)
                ),
                provider.ofItem(RDItems.TIME_STOP_CLOCK)
        ));
        provider.factory.register(RDItems.MAPLE_LEAF_FAN, new GensokyoAltarRecipe(
                provider.ofItem(Items.OAK_LEAVES, 48),
                List.of(
                        provider.ofItem(Items.WIND_CHARGE, 16), provider.ofItem(Items.GOLD_INGOT, 9), provider.ofItem(Items.WIND_CHARGE, 16),
                        provider.ofItem(Items.GOLD_INGOT, 9), provider.ofItem(Items.GOLD_INGOT, 9),
                        provider.ofItem(Items.BREEZE_ROD, 2), provider.ofItem(Items.GOLD_INGOT, 9), provider.ofItem(Items.WIND_CHARGE, 16)
                ),
                provider.ofItem(RDItems.MAPLE_LEAF_FAN)
        ));
        provider.factory.register(RDItems.EARPHONE, new GensokyoAltarRecipe(
                provider.ofItem(Items.IRON_HELMET),
                List.of(
                        provider.ofItem(Items.AMETHYST_SHARD, 5), provider.ofItem(Items.GOLD_INGOT, 6), provider.ofItem(Items.AMETHYST_SHARD, 5),
                        provider.ofItem(Items.SCULK_SENSOR, 9), provider.ofItem(Items.SCULK_SENSOR, 9),
                        provider.ofEmpty(), provider.ofItem(Items.REDSTONE, 18), provider.ofEmpty()
                ),
                provider.ofItem(RDItems.EARPHONE)
        ));
        provider.factory.register(RDItems.KOISHI_HAT, new GensokyoAltarRecipe(
                provider.ofItem(Items.IRON_HELMET),
                List.of(
                        provider.ofItem(Items.BLACK_DYE, 2), provider.ofItem(Items.IRON_INGOT, 1), provider.ofItem(Items.BLACK_DYE, 2),
                        provider.ofItem(Items.IRON_INGOT, 1), provider.ofItem(Items.IRON_INGOT, 1),
                        provider.ofItem(Items.YELLOW_DYE, 3), provider.ofItem(Items.BLACK_DYE, 2), provider.ofItem(Items.YELLOW_DYE, 3)
                ),
                provider.ofItem(RDItems.KOISHI_HAT)
        ));
    }
    private AltarArtifactRecipes() {}
}
