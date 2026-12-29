package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.item.IngredientStack;
import cc.thonly.reverie_dreams.recipe.entry.GensokyoAltarRecipe;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.registry.content.item.RDOfudaItems;
import cc.thonly.reverie_dreams.registry.content.item.RDWorkshopItems;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

import java.util.List;

final class OfudaRecipes {
    static void generate(GensokyoAltarRecipeProvider provider) {
        paper(provider, RDOfudaItems.WARD_OFUDA, Items.IRON_INGOT, Items.GREEN_DYE);
        paper(provider, RDOfudaItems.SEALING_OFUDA, Items.IRON_CHAIN, Items.BLUE_DYE);
        paper(provider, RDOfudaItems.ALARM_OFUDA, Items.REDSTONE, Items.ORANGE_DYE);
        paper(provider, RDOfudaItems.PURIFYING_OFUDA, Items.AMETHYST_SHARD, Items.CYAN_DYE);
        paper(provider, RDOfudaItems.GUIDANCE_OFUDA, Items.FEATHER, Items.YELLOW_DYE);
        paper(provider, RDOfudaItems.REVEALING_OFUDA, Items.GLOW_INK_SAC, Items.PINK_DYE);
        paper(provider, RDItems.BOUNDARY_OFUDA, 4, Items.PURPLE_DYE, provider.ofItem(Items.ENDER_PEARL, 2), 4);
    }

    private static void paper(GensokyoAltarRecipeProvider provider, ItemLike result, ItemLike catalyst, ItemLike ink) {
        paper(provider, result, 8, ink, provider.ofItem(catalyst), 2);
    }

    private static void paper(GensokyoAltarRecipeProvider provider, ItemLike result, int batchSize,
                              ItemLike ink, IngredientStack catalyst, int power) {
        provider.factory.register(result, new GensokyoAltarRecipe(
                provider.ofItem(RDWorkshopItems.OFUDA, batchSize),
                List.of(
                        provider.ofEmpty(), provider.ofItem(ink), provider.ofEmpty(),
                        provider.ofItem(RDItems.FAIRY_DUST, 2), catalyst,
                        provider.ofEmpty(), provider.ofItem(RDItems.POWER, power), provider.ofEmpty()
                ),
                provider.ofItem(result, batchSize)
        ));
    }

    private OfudaRecipes() {}
}
