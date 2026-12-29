package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.recipe.entry.GensokyoAltarRecipe;
import cc.thonly.reverie_dreams.registry.content.item.Adornment;
import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.registry.content.item.RDWorkshopItems;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

import java.util.List;

/** Horns and tails use the same altar layout. The nine-tail ritual consumes a finished fox tail. */
final class AltarAdornmentRecipes {
    private AltarAdornmentRecipes() {}

    static void generate(GensokyoAltarRecipeProvider provider) {
        charm(provider, Adornment.STAR, RDItems.ONI_HORN, Items.RED_DYE, Items.GOLD_NUGGET, 6);
        charm(provider, Adornment.KNOTTED, Items.RED_WOOL, RDItems.ONI_HORN, RDItems.ONI_HORN, 8);
        charm(provider, Adornment.HAKUTAKU, Items.WRITABLE_BOOK, Items.QUARTZ, Items.QUARTZ, 8);
        charm(provider, Adornment.JADE_HORNS, Items.PRISMARINE_CRYSTALS, RDItems.ICE_SCALES, RDItems.ICE_SCALES, 10);

        // These offerings are also the treats that trigger each tail's animation.
        charm(provider, Adornment.WOLF, RDCuisineItems.BAMBOO_SHOOTS_FRIED_MEAT, Items.WHITE_WOOL, Items.LIGHT_GRAY_WOOL, 4);
        charm(provider, Adornment.FOX, RDCuisineItems.FRIED_TOFU, Items.ORANGE_WOOL, Items.WHITE_WOOL, 6);
        charm(provider, Adornment.CAT, RDCuisineItems.SECRET_DRIED_FISH, Items.BLACK_WOOL, Items.BLACK_WOOL, 6);
        charm(provider, Adornment.TANUKI, RDCuisineItems.RICE_BALL, Items.BROWN_WOOL, Items.BLACK_WOOL, 4);
        charm(provider, Adornment.RABBIT, RDCuisineItems.MOCHI, Items.WHITE_WOOL, Items.WHITE_WOOL, 4);

        charm(provider, Adornment.HORSE, Items.GOLD_NUGGET, Items.BLACK_WOOL, Items.PURPLE_WOOL, 4);
        charm(provider, Adornment.DRAGON, RDItems.ICE_SCALES, Items.PRISMARINE_SHARD, Items.CYAN_DYE, 10);
        ritual(provider, Adornment.NINE, Adornment.FOX.item, RDItems.DREAM_CRYSTAL_FRAGMENT,
                RDWorkshopItems.OFUDA, RDWorkshopItems.OFUDA, 4, 16);
    }

    private static void charm(GensokyoAltarRecipeProvider provider, Adornment piece, ItemLike top,
                              ItemLike left, ItemLike right, int power) {
        ritual(provider, piece, RDWorkshopItems.OMAMORI, top, left, right, 1, power);
    }

    private static void ritual(GensokyoAltarRecipeProvider provider, Adornment piece, ItemLike core, ItemLike top,
                               ItemLike left, ItemLike right, int perSide, int power) {
        provider.factory.register(piece.item, new GensokyoAltarRecipe(
                provider.ofItem(core),
                List.of(
                        provider.ofItem(RDItems.FAIRY_DUST), provider.ofItem(top), provider.ofItem(RDItems.FAIRY_DUST),
                        provider.ofItem(left, perSide), provider.ofItem(right, perSide),
                        provider.ofItem(Items.STRING), provider.ofItem(RDItems.POWER, power), provider.ofItem(Items.STRING)
                ),
                provider.ofItem(piece.item)
        ));
    }
}
