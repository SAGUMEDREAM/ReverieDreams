package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseHomeBlocks;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;

public final class JapaneseHomeRecipes extends AbstractRecipeDefinitions {
    public JapaneseHomeRecipes(HolderLookup.Provider registries, RecipeOutput output) { super(registries, output); }

    @Override
    public void buildRecipes() {
        buildJapaneseHome();
    }

    public void buildJapaneseHome() {
        shaped(RecipeCategory.DECORATIONS, RDJapaneseHomeBlocks.KOTATSU.asItem())
                .pattern("WWW")
                .pattern("PCP")
                .pattern("L L")
                .define('W', ItemTags.WOOL)
                .define('P', ItemTags.PLANKS)
                .define('C', Items.CHARCOAL)
                .define('L', Items.STICK)
                .unlockedBy("has_wool", has(ItemTags.WOOL))
                .save(output, getSimpleRecipeName(RDJapaneseHomeBlocks.KOTATSU.asItem()));
        shapeless(RecipeCategory.DECORATIONS, RDJapaneseHomeBlocks.HIBACHI.asItem())
                .requires(Items.TERRACOTTA, 4)
                .requires(Items.IRON_INGOT)
                .requires(Items.CHARCOAL)
                .unlockedBy("has_terracotta", has(Items.TERRACOTTA))
                .save(output, getSimpleRecipeName(RDJapaneseHomeBlocks.HIBACHI.asItem()));
        shaped(RecipeCategory.DECORATIONS, RDJapaneseHomeBlocks.KAMIDANA.asItem())
                .pattern("PPP")
                .pattern("PWP")
                .pattern(" S ")
                .define('P', ItemTags.PLANKS)
                .define('W', Items.PAPER)
                .define('S', Items.STICK)
                .unlockedBy("has_paper", has(Items.PAPER))
                .save(output, getSimpleRecipeName(RDJapaneseHomeBlocks.KAMIDANA.asItem()));
        shaped(RecipeCategory.DECORATIONS, RDJapaneseHomeBlocks.SHOJI_DOOR.asItem(), 3)
                .pattern("PP")
                .pattern("WW")
                .pattern("PP")
                .define('P', ItemTags.PLANKS)
                .define('W', Items.PAPER)
                .unlockedBy("has_paper", has(Items.PAPER))
                .save(output, getSimpleRecipeName(RDJapaneseHomeBlocks.SHOJI_DOOR.asItem()));
        shaped(RecipeCategory.DECORATIONS, RDJapaneseHomeBlocks.BUTSUDAN.asItem())
                .pattern("PPP")
                .pattern("PWP")
                .pattern("PGP")
                .define('P', ItemTags.PLANKS)
                .define('W', Items.PAPER)
                .define('G', Items.GOLD_INGOT)
                .unlockedBy("has_gold_ingot", has(Items.GOLD_INGOT))
                .save(output, getSimpleRecipeName(RDJapaneseHomeBlocks.BUTSUDAN.asItem()));
    }
}
