package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.recipe.entry.GensokyoAltarRecipe;
import cc.thonly.reverie_dreams.registry.content.item.Keepsake;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.registry.content.item.RDWorkshopItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.List;

final class AltarKeepsakeRecipes {
    private AltarKeepsakeRecipes() {}

    static void generate(GensokyoAltarRecipeProvider provider) {
        offer(provider, Keepsake.REIMU, Items.PAPER, Items.RED_DYE, Items.GOLD_NUGGET);
        offer(provider, Keepsake.MARISA, Items.BOOK, Items.GLOWSTONE_DUST, Items.AMETHYST_SHARD);
        offer(provider, Keepsake.CIRNO, Items.BLUE_ICE, Items.SNOWBALL, Items.LAPIS_LAZULI);
        offer(provider, Keepsake.SAKUYA, Items.CLOCK, Items.QUARTZ, Items.IRON_INGOT);
        offer(provider, Keepsake.YOUMU, Items.GHAST_TEAR, Items.IRON_SWORD, Items.SOUL_LANTERN);
        offer(provider, Keepsake.ALICE, Items.WHITE_WOOL, Items.STRING, Items.BLUE_DYE);
        offer(provider, Keepsake.SANAE, Items.LILY_PAD, Items.SLIME_BALL, Items.EMERALD);
        offer(provider, Keepsake.YUKARI, Items.ENDER_PEARL, Items.PURPLE_DYE, Items.GOLD_INGOT);
        offer(provider, Keepsake.IKU, Items.RED_WOOL, Items.LIGHTNING_ROD, Items.PINK_DYE);
        offer(provider, Keepsake.TENSHI, Items.OBSIDIAN, Items.HEAVY_CORE, Items.RED_DYE);
        offer(provider, Keepsake.YUYUKO, Items.PINK_WOOL, Items.SOUL_SAND, Items.CHERRY_SAPLING);
        offer(provider, Keepsake.KAPPA, Items.HOPPER, Items.COPPER_INGOT, Items.REDSTONE);
        offer(provider, Keepsake.RAN, Items.MAP, Items.PAPER, Items.GLOW_INK_SAC);
        offer(provider, Keepsake.OKINA, Items.DARK_OAK_DOOR, Items.ENDER_PEARL, Items.GOLD_INGOT);
        offer(provider, Keepsake.SHOU, Items.GOLD_BLOCK, Items.GLOWSTONE, Items.ORANGE_DYE);
        offer(provider, Keepsake.DOREMY, Items.RED_BED, Items.FEATHER, Items.AMETHYST_SHARD);
        offer(provider, Keepsake.MYSTIA, Items.WHITE_CARPET, Items.BOWL, Items.PINK_DYE);
        offer(provider, Keepsake.AKYUU, Items.WRITABLE_BOOK, Items.FEATHER, Items.INK_SAC);
        offer(provider, Keepsake.NAZRIN, Items.COMPASS, Items.IRON_INGOT, Items.AMETHYST_SHARD);
        offer(provider, Keepsake.MINORIKO, Items.HAY_BLOCK, Items.WHEAT_SEEDS, Items.CARROT);
        offer(provider, Keepsake.REISEN, Items.LEATHER, Items.GLISTERING_MELON_SLICE, Items.RED_DYE);
        offer(provider, Keepsake.KOMACHI, Items.GOLD_NUGGET, Items.IRON_NUGGET, Items.STRING);
        offer(provider, Keepsake.MOKOU, Items.FEATHER, Items.MAGMA_CREAM, Items.BLAZE_POWDER);
        offer(provider, Keepsake.WRIGGLE, Items.GLOW_BERRIES, Items.LANTERN, Items.LIME_DYE);
    }

    private static void offer(GensokyoAltarRecipeProvider provider, Keepsake piece, Item top, Item left, Item right) {
        provider.factory.register(piece.item, new GensokyoAltarRecipe(
                provider.ofItem(RDWorkshopItems.OMAMORI),
                List.of(provider.ofItem(RDItems.FAIRY_DUST), provider.ofItem(top), provider.ofItem(RDItems.FAIRY_DUST),
                        provider.ofItem(left), provider.ofItem(right), provider.ofItem(Items.STRING),
                        provider.ofItem(RDItems.POWER, 8), provider.ofItem(Items.STRING)),
                provider.ofItem(piece.item)));
    }
}
