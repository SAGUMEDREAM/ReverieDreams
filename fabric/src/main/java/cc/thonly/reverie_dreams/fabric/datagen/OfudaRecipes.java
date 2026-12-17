package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.recipe.entry.GensokyoAltarRecipe;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.registry.content.item.RDOfudaItems;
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
    }
    private static void paper(GensokyoAltarRecipeProvider provider, ItemLike result, ItemLike catalyst, ItemLike ink) {
        provider.factory.register(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(result.asItem()),
                new GensokyoAltarRecipe(provider.ofItem(cc.thonly.reverie_dreams.registry.content.item.RDWorkshopItems.OFUDA, 8), List.of(
                        provider.ofEmpty(), provider.ofItem(ink), provider.ofEmpty(),
                        provider.ofItem(RDItems.FAIRY_DUST, 2), provider.ofItem(catalyst),
                        provider.ofEmpty(), provider.ofItem(RDItems.POWER, 2), provider.ofEmpty()), provider.ofItem(result, 8)));
    }
    private OfudaRecipes() {}
}
