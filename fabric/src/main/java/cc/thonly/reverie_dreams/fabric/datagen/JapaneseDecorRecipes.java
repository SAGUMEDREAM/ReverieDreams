package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDWoodBlocks;
import cc.thonly.reverie_dreams.registry.tag.RDItemTags;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import java.util.List;

public final class JapaneseDecorRecipes extends AbstractRecipeDefinitions {
    public JapaneseDecorRecipes(HolderLookup.Provider registries, RecipeOutput output) { super(registries, output); }

    @Override
    public void buildRecipes() {
        buildJapaneseDecor();
    }

    public void buildJapaneseDecor() {
        Item planks = RDWoodBlocks.IROHA_MAPLE_BUNDLE.planks().asItem();

        shaped(RecipeCategory.DECORATIONS, RDBlocks.TATAMI.asItem(), 2)
                .pattern("XXX")
                .pattern(" X ")
                .define('X', Items.WHEAT)
                .unlockedBy("has_wheat", has(Items.WHEAT))
                .save(output, getSimpleRecipeName(RDBlocks.TATAMI.asItem()));
        shaped(RecipeCategory.DECORATIONS, RDBlocks.TATAMI_BLOCK.asItem(), 1)
                .pattern("##")
                .pattern("##")
                .define('#', RDBlocks.TATAMI.asItem())
                .unlockedBy("has_tatami", has(RDBlocks.TATAMI.asItem()))
                .save(output, getSimpleRecipeName(RDBlocks.TATAMI_BLOCK.asItem()));
        shapeless(RecipeCategory.DECORATIONS, RDBlocks.TATAMI.asItem(), 4)
                .requires(RDBlocks.TATAMI_BLOCK.asItem())
                .unlockedBy("has_tatami_block", has(RDBlocks.TATAMI_BLOCK.asItem()))
                .save(output, "tatami_from_block");
        shapeless(RecipeCategory.DECORATIONS, RDBlocks.TATAMI.asItem())
                .requires(RDBlocks.TATAMI_CORNER.asItem())
                .unlockedBy("has_tatami_corner", has(RDBlocks.TATAMI_CORNER.asItem()))
                .save(output, "tatami_from_corner");
        shapeless(RecipeCategory.DECORATIONS, RDBlocks.TATAMI_CORNER.asItem())
                .requires(RDBlocks.TATAMI.asItem())
                .unlockedBy("has_tatami", has(RDBlocks.TATAMI.asItem()))
                .save(output, "tatami_corner_from_tatami");
        shaped(RecipeCategory.DECORATIONS, RDBlocks.TATAMI_CORNER.asItem(), 1)
                .pattern("X  ")
                .pattern("XXX")
                .define('X', Items.WHEAT)
                .unlockedBy("has_wheat", has(Items.WHEAT))
                .save(output, getSimpleRecipeName(RDBlocks.TATAMI_CORNER.asItem()));
        shaped(RecipeCategory.DECORATIONS, RDBlocks.SHOJI_PANE.asItem(), 4)
                .pattern("XX")
                .pattern("XX")
                .define('X', Items.PAPER)
                .unlockedBy("has_paper", has(Items.PAPER))
                .save(output, getSimpleRecipeName(RDBlocks.SHOJI_PANE.asItem()));
        shaped(RecipeCategory.REDSTONE, RDBlocks.FUSUMA_DOOR.asItem(), 1)
                .pattern("#P")
                .pattern("#P")
                .pattern("##")
                .define('#', planks)
                .define('P', Items.PAPER)
                .unlockedBy("has_planks", has(planks))
                .save(output, getSimpleRecipeName(RDBlocks.FUSUMA_DOOR.asItem()));
        shaped(RecipeCategory.DECORATIONS, RDBlocks.RANMA.asItem(), 4)
                .pattern("##")
                .pattern("PP")
                .define('#', planks)
                .define('P', Items.PAPER)
                .unlockedBy("has_planks", has(planks))
                .save(output, getSimpleRecipeName(RDBlocks.RANMA.asItem()));
        shaped(RecipeCategory.DECORATIONS, RDBlocks.SUDARE.asItem(), 2)
                .pattern("BBB")
                .pattern("SSS")
                .pattern("BBB")
                .define('B', Items.BAMBOO)
                .define('S', Items.STRING)
                .unlockedBy("has_bamboo", has(Items.BAMBOO))
                .save(output, getSimpleRecipeName(RDBlocks.SUDARE.asItem()));
        shaped(RecipeCategory.DECORATIONS, RDBlocks.ANDON.asItem(), 1)
                .pattern("PPP")
                .pattern("PTP")
                .pattern("PPP")
                .define('P', Items.PAPER)
                .define('T', Items.TORCH)
                .unlockedBy("has_paper", has(Items.PAPER))
                .save(output, getSimpleRecipeName(RDBlocks.ANDON.asItem()));
        shaped(RecipeCategory.DECORATIONS, RDBlocks.CHOCHIN.asItem(), 1)
                .pattern(" P ")
                .pattern("PGP")
                .pattern(" P ")
                .define('P', Items.PAPER)
                .define('G', Items.GLOWSTONE_DUST)
                .unlockedBy("has_glowstone", has(Items.GLOWSTONE_DUST))
                .save(output, getSimpleRecipeName(RDBlocks.CHOCHIN.asItem()));
        shaped(RecipeCategory.DECORATIONS, RDBlocks.ZABUTON.asItem(), 2)
                .pattern("WWW")
                .pattern("WWW")
                .pattern("WSW")
                .define('W', Items.WHITE_WOOL)
                .define('S', Items.STRING)
                .unlockedBy("has_wool", has(Items.WHITE_WOOL))
                .save(output, getSimpleRecipeName(RDBlocks.ZABUTON.asItem()));
        RDBlocks.ZABUTONS.forEach((color, block) -> {
            Item wool = BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(color.getName() + "_wool"));
            Item dye = BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(color.getName() + "_dye"));
            shaped(RecipeCategory.DECORATIONS, block.asItem(), 2)
                    .pattern("WWW").pattern("WSW").pattern("WWW")
                    .define('W', wool).define('S', Items.STRING)
                    .group(ReverieDreams.MOD_ID + ":zabutons")
                    .unlockedBy("has_wool", has(wool))
                    .save(output, getSimpleRecipeName(block.asItem()));
            shapeless(RecipeCategory.DECORATIONS, block.asItem())
                    .requires(RDItemTags.ZABUTONS).requires(dye)
                    .group(ReverieDreams.MOD_ID + ":zabuton_dyeing")
                    .unlockedBy("has_zabuton", has(RDItemTags.ZABUTONS))
                    .save(output, getSimpleRecipeName(block.asItem()) + "_from_dye");
        });
        shaped(RecipeCategory.DECORATIONS, RDBlocks.CHABUDAI.asItem(), 1)
                .pattern("PPP")
                .pattern("S S")
                .pattern("S S")
                .define('P', ItemTags.PLANKS)
                .define('S', Items.STICK)
                .unlockedBy("has_planks", has(ItemTags.PLANKS))
                .save(output, getSimpleRecipeName(RDBlocks.CHABUDAI.asItem()));
        shaped(RecipeCategory.DECORATIONS, RDBlocks.TEA_SET.asItem())
                .pattern(" B ").pattern("BCB").pattern("PPP")
                .define('B', Items.BRICK).define('C', Items.CLAY_BALL).define('P', ItemTags.PLANKS)
                .unlockedBy("has_brick", has(Items.BRICK))
                .save(output, getSimpleRecipeName(RDBlocks.TEA_SET.asItem()));
        for (var board : List.of(RDBlocks.XIANGQI_BOARD, RDBlocks.CHESS_BOARD, RDBlocks.GO_BOARD)) {
            shaped(RecipeCategory.DECORATIONS, board.asItem()).pattern("ABA").pattern("PPP")
                    .define('P', ItemTags.PLANKS)
                    .define('A', board == RDBlocks.XIANGQI_BOARD ? Items.RED_DYE : Items.WHITE_DYE)
                    .define('B', board == RDBlocks.CHESS_BOARD ? Items.IRON_NUGGET : Items.BLACK_DYE)
                    .unlockedBy("has_planks", has(ItemTags.PLANKS))
                    .save(output, getSimpleRecipeName(board.asItem()));
        }
        shaped(RecipeCategory.DECORATIONS, RDBlocks.BYOBU.asItem(), 1)
                .pattern("P#P")
                .pattern("P#P")
                .pattern("P#P")
                .define('P', Items.PAPER)
                .define('#', planks)
                .unlockedBy("has_paper", has(Items.PAPER))
                .save(output, getSimpleRecipeName(RDBlocks.BYOBU.asItem()));
        shaped(RecipeCategory.DECORATIONS, RDBlocks.KAKEJIKU.asItem(), 1)
                .pattern(" P ")
                .pattern(" P ")
                .pattern(" S ")
                .define('P', Items.PAPER)
                .define('S', Items.STICK)
                .unlockedBy("has_paper", has(Items.PAPER))
                .save(output, getSimpleRecipeName(RDBlocks.KAKEJIKU.asItem()));

        Item[] wools = {
                Items.BLUE_WOOL, Items.WHITE_WOOL, Items.RED_WOOL,
                Items.BLACK_WOOL, Items.BROWN_WOOL, Items.GREEN_WOOL
        };
        Item[] noren = {
                RDBlocks.NOREN_INDIGO.asItem(), RDBlocks.NOREN_WHITE.asItem(),
                RDBlocks.NOREN_RED.asItem(), RDBlocks.NOREN_BLACK.asItem(),
                RDBlocks.NOREN_BROWN.asItem(), RDBlocks.NOREN_GREEN.asItem()
        };
        for (int i = 0; i < noren.length; i++) {
            Item wool = wools[i];
            Item result = noren[i];
            shaped(RecipeCategory.DECORATIONS, result, 2)
                    .pattern("WSW")
                    .pattern("WWW")
                    .pattern("WWW")
                    .define('W', wool)
                    .define('S', Items.STRING)
                    .unlockedBy("has_wool", has(wool))
                    .save(output, getSimpleRecipeName(result));
        }

        // Japanese exterior batch 1.
        shaped(RecipeCategory.DECORATIONS, RDBlocks.ENGAWA.asItem(), 3)
                .pattern("PPP")
                .define('P', Items.OAK_SLAB)
                .unlockedBy("has_oak_slab", has(Items.OAK_SLAB))
                .save(output, getSimpleRecipeName(RDBlocks.ENGAWA.asItem()));
        shaped(RecipeCategory.DECORATIONS, RDBlocks.YOTSUME_GAKI.asItem(), 3)
                .pattern("BSB")
                .pattern("BSB")
                .define('B', Items.BAMBOO)
                .define('S', Items.STRING)
                .unlockedBy("has_bamboo", has(Items.BAMBOO))
                .save(output, getSimpleRecipeName(RDBlocks.YOTSUME_GAKI.asItem()));
        shaped(RecipeCategory.DECORATIONS, RDBlocks.BAMBOO_FENCE.asItem(), 3)
                .pattern("BSB")
                .pattern("BSB")
                .define('B', Items.BAMBOO)
                .define('S', Items.STICK)
                .unlockedBy("has_bamboo", has(Items.BAMBOO))
                .save(output, getSimpleRecipeName(RDBlocks.BAMBOO_FENCE.asItem()));
        shaped(RecipeCategory.DECORATIONS, RDBlocks.MUSHIKO_MADO.asItem(), 4)
                .pattern("SSS")
                .pattern("SGS")
                .pattern("SSS")
                .define('S', Items.STICK)
                .define('G', Items.GLASS_PANE)
                .unlockedBy("has_glass_pane", has(Items.GLASS_PANE))
                .save(output, getSimpleRecipeName(RDBlocks.MUSHIKO_MADO.asItem()));
        shaped(RecipeCategory.BUILDING_BLOCKS, RDBlocks.SHIKKUI_BLOCK.asItem(), 4)
                .pattern("SE")
                .pattern("SS")
                .define('E', Items.GRAVEL)
                .define('S', Items.SAND)
                .unlockedBy("has_sand", has(Items.SAND))
                .save(output, getSimpleRecipeName(RDBlocks.SHIKKUI_BLOCK.asItem()));
        shaped(RecipeCategory.BUILDING_BLOCKS, RDBlocks.SHIKKUI_SLAB.asItem(), 6)
                .pattern("XXX")
                .define('X', RDBlocks.SHIKKUI_BLOCK.asItem())
                .unlockedBy("has_shikkui", has(RDBlocks.SHIKKUI_BLOCK.asItem()))
                .save(output, getSimpleRecipeName(RDBlocks.SHIKKUI_SLAB.asItem()));
        shaped(RecipeCategory.BUILDING_BLOCKS, RDBlocks.SHIKKUI_STAIRS.asItem(), 4)
                .pattern("X  ")
                .pattern("XX ")
                .pattern("XXX")
                .define('X', RDBlocks.SHIKKUI_BLOCK.asItem())
                .unlockedBy("has_shikkui", has(RDBlocks.SHIKKUI_BLOCK.asItem()))
                .save(output, getSimpleRecipeName(RDBlocks.SHIKKUI_STAIRS.asItem()));
        shaped(RecipeCategory.DECORATIONS, RDBlocks.SHIKKUI_WALL.asItem(), 6)
                .pattern("XXX")
                .pattern("XXX")
                .define('X', RDBlocks.SHIKKUI_BLOCK.asItem())
                .unlockedBy("has_shikkui", has(RDBlocks.SHIKKUI_BLOCK.asItem()))
                .save(output, getSimpleRecipeName(RDBlocks.SHIKKUI_WALL.asItem()));
        shaped(RecipeCategory.BUILDING_BLOCKS, RDBlocks.KAWARA_TILES.asItem(), 4)
                .pattern("BB ")
                .pattern(" BB")
                .define('B', Items.BRICK)
                .unlockedBy("has_brick", has(Items.BRICK))
                .save(output, getSimpleRecipeName(RDBlocks.KAWARA_TILES.asItem()));
        shaped(RecipeCategory.BUILDING_BLOCKS, RDBlocks.KAWARA_TILES_SLAB.asItem(), 6)
                .pattern("XXX")
                .define('X', RDBlocks.KAWARA_TILES.asItem())
                .unlockedBy("has_kawara", has(RDBlocks.KAWARA_TILES.asItem()))
                .save(output, getSimpleRecipeName(RDBlocks.KAWARA_TILES_SLAB.asItem()));
        shaped(RecipeCategory.BUILDING_BLOCKS, RDBlocks.KAWARA_TILES_STAIRS.asItem(), 4)
                .pattern("X  ")
                .pattern("XX ")
                .pattern("XXX")
                .define('X', RDBlocks.KAWARA_TILES.asItem())
                .unlockedBy("has_kawara", has(RDBlocks.KAWARA_TILES.asItem()))
                .save(output, getSimpleRecipeName(RDBlocks.KAWARA_TILES_STAIRS.asItem()));
        shaped(RecipeCategory.DECORATIONS, RDBlocks.STONE_LANTERN.asItem(), 4)
                .pattern(" S ")
                .pattern("CCC")
                .define('S', Items.STONE)
                .define('C', Items.COBBLESTONE)
                .unlockedBy("has_stone", has(Items.STONE))
                .save(output, getSimpleRecipeName(RDBlocks.STONE_LANTERN.asItem()));
        shaped(RecipeCategory.DECORATIONS, RDBlocks.TSUKUBAI.asItem(), 2)
                .pattern("CWC")
                .pattern("CCC")
                .define('W', Items.WATER_BUCKET)
                .define('C', Items.COBBLESTONE)
                .unlockedBy("has_cobblestone", has(Items.COBBLESTONE))
                .save(output, getSimpleRecipeName(RDBlocks.TSUKUBAI.asItem()));
        shaped(RecipeCategory.DECORATIONS, RDBlocks.STEPPING_STONE.asItem(), 4)
                .pattern("S ")
                .pattern(" S")
                .define('S', Items.STONE)
                .unlockedBy("has_stone", has(Items.STONE))
                .save(output, getSimpleRecipeName(RDBlocks.STEPPING_STONE.asItem()));
        shaped(RecipeCategory.DECORATIONS, RDBlocks.RAKED_GRAVEL.asItem(), 4)
                .pattern("GG")
                .pattern("GG")
                .define('G', Items.GRAVEL)
                .unlockedBy("has_gravel", has(Items.GRAVEL))
                .save(output, getSimpleRecipeName(RDBlocks.RAKED_GRAVEL.asItem()));
    }
}
