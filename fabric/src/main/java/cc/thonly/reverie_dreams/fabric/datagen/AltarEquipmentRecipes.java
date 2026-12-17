package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.recipe.entry.GensokyoAltarRecipe;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.effect.RDPotions;
import cc.thonly.reverie_dreams.registry.content.item.RDIngredientItems;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;

import java.util.List;

final class AltarEquipmentRecipes {
    static void generate(GensokyoAltarRecipeProvider provider) {
        ItemStackTemplate kanjuKusuri = RDPotions.createStackTemplate(RDPotions.KANJU_KUSURI_POTION);
        provider.factory.register(ReverieDreams.id("kanju_kusuri"), new GensokyoAltarRecipe(
                provider.ofItem(Items.GLASS_BOTTLE),
                List.of(
                        provider.ofItem(Items.SOUL_SAND, 20), provider.ofItem(Items.SAND, 20), provider.ofItem(Items.NETHER_WART, 5),
                        provider.ofItem(Items.BLAZE_POWDER, 8), provider.ofItem(Items.GOLDEN_APPLE, 1),
                        provider.ofItem(Items.GOLDEN_CARROT, 2), provider.ofItem(RDItems.SILVER_INGOT, 4), provider.ofItem(Items.ENDER_PEARL, 1)
                ),
                provider.ofItem(kanjuKusuri)
        ));
        provider.factory.register(RDItems.CURSED_DECOY_DOLL, new GensokyoAltarRecipe(
                        provider.ofItem(Items.ARMOR_STAND),
                        List.of(
                                provider.ofItem(Items.SOUL_SAND, 16), provider.ofItem(Items.RED_WOOL), provider.ofItem(Items.STRING, 2),
                                provider.ofItem(Items.PAPER, 4), provider.ofItem(Items.GUNPOWDER, 2),
                                provider.ofItem(Items.GLOWSTONE_DUST, 2), provider.ofItem(Items.GOLD_INGOT), provider.ofItem(Items.INK_SAC)
                        ),
                        provider.ofItem(RDItems.CURSED_DECOY_DOLL)
                )
        );
        provider.factory.register(RDItems.VAISRAVANAS_PAGODA, new GensokyoAltarRecipe(
                provider.ofItem(RDBlocks.POWER_BLOCK, 10),
                List.of(
                        provider.ofItem(Items.STONE, 15), provider.ofItem(Items.GOLD_INGOT, 20), provider.ofItem(Items.STONE, 15),
                        provider.ofItem(Items.COPPER_INGOT, 10), provider.ofItem(Items.BLAZE_POWDER, 8),
                        provider.ofItem(Items.STONE, 15), provider.ofItem(Items.IRON_INGOT, 20), provider.ofItem(Items.STONE, 15)
                ),
                provider.ofItem(RDItems.VAISRAVANAS_PAGODA)
        ));
        provider.factory.register(RDItems.TENGU_SHIELD, new GensokyoAltarRecipe(
                provider.ofItem(Items.SHIELD, 1),
                List.of(
                        provider.ofItem(Items.FEATHER, 3), provider.ofItem(Items.FEATHER, 5), provider.ofItem(Items.FEATHER, 2),
                        provider.ofItem(RDItems.SILVER_INGOT, 7), provider.ofItem(RDItems.SILVER_INGOT, 7),
                        provider.ofItem(Items.DIAMOND, 3), provider.ofItem(Items.IRON_INGOT, 6), provider.ofItem(Items.BONE, 3)
                ),
                provider.ofItem(RDItems.TENGU_SHIELD)
        ));
        provider.factory.register(RDItems.TENGU_CAMERA, new GensokyoAltarRecipe(
                provider.ofItem(Items.IRON_BLOCK, 1),
                List.of(
                        provider.ofItem(Items.GLOWSTONE_DUST, 8), provider.ofItem(Items.STONE_BUTTON, 2), provider.ofItem(Items.GLOWSTONE_DUST, 8),
                        provider.ofItem(RDItems.SILVER_INGOT, 6), provider.ofItem(Items.IRON_INGOT, 6),
                        provider.ofItem(Items.REDSTONE, 23), provider.ofItem(Items.IRON_INGOT, 6), provider.ofItem(Items.REDSTONE, 13)
                ),
                provider.ofItem(RDItems.TENGU_CAMERA)
        ));
        provider.factory.register(RDItems.BAD_APPLE, new GensokyoAltarRecipe(
                provider.ofItem(Items.GOLDEN_APPLE, 1),
                List.of(
                        provider.ofItem(Items.BLACK_DYE, 2), provider.ofItem(RDItems.POWER, 11), provider.ofItem(Items.BLACK_DYE, 2),
                        provider.ofItem(Items.REDSTONE, 6), provider.ofItem(Items.REDSTONE, 6),
                        provider.ofItem(Items.BLACK_DYE, 2), provider.ofItem(RDItems.POINT, 8), provider.ofItem(Items.BLACK_DYE, 2)
                ),
                provider.ofItem(RDItems.BAD_APPLE)
        ));
        provider.factory.register(RDItems.EXORCISM_PAPER, new GensokyoAltarRecipe(
                provider.ofItem(Items.PAPER, 6),
                List.of(
                        provider.ofItem(Items.BONE, 12), provider.ofItem(Items.ROTTEN_FLESH, 12), provider.ofItem(Items.RED_DYE, 3),
                        provider.ofItem(Items.PAPER, 6), provider.ofItem(Items.PAPER, 8),
                        provider.ofItem(Items.PAPER, 6), provider.ofItem(Items.PAPER, 8), provider.ofItem(Items.REDSTONE, 7)
                ),
                provider.ofItem(RDItems.EXORCISM_PAPER, 16)
        ));
        provider.factory.register(RDItems.YUKA_FLOWER_UMBRELLA, new GensokyoAltarRecipe(
                provider.ofItem(Items.IRON_SWORD),
                List.of(
                        provider.ofItem(Items.SUNFLOWER, 16), provider.ofItem(Items.NETHERITE_INGOT), provider.ofItem(Items.WHITE_WOOL, 8),
                        provider.ofItem(Items.ROSE_BUSH, 16), provider.ofItem(RDIngredientItems.UDUMBARA, 4),
                        provider.ofItem(RDItems.POINT, 24), provider.ofItem(Items.BAMBOO, 2), provider.ofItem(RDItems.POWER, 36)
                ),
                provider.ofItem(RDItems.YUKA_FLOWER_UMBRELLA)
        ));
        // 鬼族：鬼金棒（金棒的上位，可用鬼角修复）
        provider.factory.register(RDItems.ONI_IRON_BAR, new GensokyoAltarRecipe(
                provider.ofItem(RDItems.IRON_BAR),
                List.of(
                        provider.ofItem(RDItems.ONI_HORN, 4), provider.ofItem(RDItems.POWER, 32), provider.ofItem(RDItems.SILVER_INGOT, 12),
                        provider.ofItem(Items.GOLD_BLOCK, 4), provider.ofItem(Items.IRON_BLOCK, 8),
                        provider.ofItem(Items.BLAZE_POWDER, 16), provider.ofItem(Items.MAGMA_CREAM, 8), provider.ofItem(Items.NETHERITE_INGOT)
                ),
                provider.ofItem(RDItems.ONI_IRON_BAR)
        ));
        // 鬼族：鬼面（头盔，佩戴后散发鬼之威压）
        provider.factory.register(RDItems.ONI_MASK, new GensokyoAltarRecipe(
                provider.ofItem(Items.IRON_HELMET),
                List.of(
                        provider.ofItem(RDItems.ONI_HORN, 2), provider.ofItem(RDItems.POWER, 16), provider.ofItem(Items.IRON_INGOT, 8),
                        provider.ofItem(Items.LEATHER, 4), provider.ofItem(Items.RED_DYE, 8),
                        provider.ofItem(Items.GOLD_INGOT, 4), provider.ofItem(Items.COAL, 8), provider.ofItem(Items.BONE, 4)
                ),
                provider.ofItem(RDItems.ONI_MASK)
        ));
        provider.factory.register(RDItems.SUNFLOWER, new GensokyoAltarRecipe(
                provider.ofItem(Items.GOLDEN_HOE),
                List.of(
                        provider.ofItem(Items.SUNFLOWER, 32), provider.ofItem(Items.ROSE_BUSH, 16), provider.ofItem(Items.PEONY, 16),
                        provider.ofItem(RDItems.FAIRY_DUST, 16), provider.ofItem(Items.BONE_MEAL, 16), provider.ofItem(Items.HONEYCOMB, 8),
                        provider.ofItem(RDItems.POINT, 24), provider.ofItem(RDItems.POWER, 32)
                ),
                provider.ofItem(RDItems.SUNFLOWER)
        ));
        provider.factory.register(RDItems.SATORI_EYE, new GensokyoAltarRecipe(
                provider.ofItem(Items.ENDER_EYE),
                List.of(
                        provider.ofItem(Items.SPIDER_EYE, 2), provider.ofItem(Items.ENDER_PEARL, 2), provider.ofItem(Items.GOLD_INGOT, 3),
                        provider.ofItem(Items.IRON_INGOT, 5), provider.ofItem(Items.IRON_INGOT, 5),
                        provider.ofItem(Items.REDSTONE, 4), provider.ofItem(RDItems.POINT, 12), provider.ofItem(RDItems.POWER, 12)
                ),
                provider.ofItem(RDItems.SATORI_EYE)
        ));
        provider.factory.register(RDItems.LOW_GRAVITY_BOOT, new GensokyoAltarRecipe(
                provider.ofItem(Items.IRON_BOOTS),
                List.of(
                        provider.ofItem(Items.FEATHER, 3), provider.ofItem(Items.FEATHER, 3), provider.ofItem(Items.FEATHER, 3),
                        provider.ofItem(RDItems.POWER, 20), provider.ofItem(RDItems.POINT, 20),
                        provider.ofItem(Items.FEATHER, 3), provider.ofItem(Items.FEATHER, 3), provider.ofItem(Items.FEATHER, 3)
                ),
                provider.ofItem(RDItems.LOW_GRAVITY_BOOT)
        ));
        provider.factory.register(RDItems.CROWN_OF_THE_UNDERWORLD, new GensokyoAltarRecipe(
                provider.ofItem(Items.GOLDEN_HELMET),
                List.of(
                        provider.ofItem(RDItems.GHOST_VEIL, 16), provider.ofItem(Items.CHERRY_LEAVES, 11),
                        provider.ofItem(Items.CHERRY_LEAVES, 11), provider.ofItem(RDItems.POWER, 20),
                        provider.ofItem(Items.NETHERITE_INGOT, 1), provider.ofItem(RDItems.POWER, 20),
                        provider.ofItem(Items.WITHER_SKELETON_SKULL, 3), provider.ofItem(RDItems.POWER, 20)
                ),
                provider.ofItem(RDItems.CROWN_OF_THE_UNDERWORLD)
        ));
        }
    private AltarEquipmentRecipes() {}
}
