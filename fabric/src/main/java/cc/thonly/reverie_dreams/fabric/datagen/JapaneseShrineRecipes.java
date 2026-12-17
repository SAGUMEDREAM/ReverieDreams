package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseShrineBlocks;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;

public final class JapaneseShrineRecipes extends AbstractRecipeDefinitions {
    public JapaneseShrineRecipes(HolderLookup.Provider registries, RecipeOutput output) { super(registries, output); }

    @Override
    public void buildRecipes() {
        buildJapaneseShrine();
    }

    public void buildJapaneseShrine() {
        shaped(RecipeCategory.DECORATIONS, RDJapaneseShrineBlocks.SHIMENAWA.asItem(), 2)
                .pattern("WWW")
                .pattern("SSS")
                .pattern("PPP")
                .define('W', Items.WHEAT)
                .define('S', Items.STRING)
                .define('P', Items.PAPER)
                .unlockedBy("has_wheat", has(Items.WHEAT))
                .save(output, getSimpleRecipeName(RDJapaneseShrineBlocks.SHIMENAWA.asItem()));
        shapeless(RecipeCategory.DECORATIONS, RDJapaneseShrineBlocks.GOHEI.asItem())
                .requires(Items.PAPER, 2)
                .requires(Items.STICK)
                .requires(Items.STRING)
                .unlockedBy("has_paper", has(Items.PAPER))
                .save(output, getSimpleRecipeName(RDJapaneseShrineBlocks.GOHEI.asItem()));
        shaped(RecipeCategory.DECORATIONS, RDJapaneseShrineBlocks.SAISEN_BAKO.asItem())
                .pattern("PIP")
                .pattern("PIP")
                .pattern("PPP")
                .define('P', ItemTags.PLANKS)
                .define('I', Items.IRON_INGOT)
                .unlockedBy("has_iron_ingot", has(Items.IRON_INGOT))
                .save(output, getSimpleRecipeName(RDJapaneseShrineBlocks.SAISEN_BAKO.asItem()));
        shaped(RecipeCategory.DECORATIONS, RDJapaneseShrineBlocks.OMIKUJI_RACK.asItem())
                .pattern("SSS")
                .pattern("P P")
                .pattern("PPP")
                .define('S', Items.PAPER)
                .define('P', ItemTags.PLANKS)
                .unlockedBy("has_paper", has(Items.PAPER))
                .save(output, getSimpleRecipeName(RDJapaneseShrineBlocks.OMIKUJI_RACK.asItem()));
        shaped(RecipeCategory.DECORATIONS, RDJapaneseShrineBlocks.INCENSE_BURNER.asItem())
                .pattern(" C ")
                .pattern("SIS")
                .pattern("SSS")
                .define('C', Items.CHARCOAL)
                .define('S', Items.STONE)
                .define('I', Items.COPPER_INGOT)
                .unlockedBy("has_copper_ingot", has(Items.COPPER_INGOT))
                .save(output, getSimpleRecipeName(RDJapaneseShrineBlocks.INCENSE_BURNER.asItem()));
        shaped(RecipeCategory.DECORATIONS, RDJapaneseShrineBlocks.JIZO_STATUE.asItem())
                .pattern(" S ")
                .pattern("SSS")
                .pattern("SRS")
                .define('S', Items.STONE)
                .define('R', Items.RED_DYE)
                .unlockedBy("has_stone", has(Items.STONE))
                .save(output, getSimpleRecipeName(RDJapaneseShrineBlocks.JIZO_STATUE.asItem()));
        shaped(RecipeCategory.DECORATIONS, RDJapaneseShrineBlocks.YUKIMI_LANTERN.asItem())
                .pattern("SSS")
                .pattern("STS")
                .pattern("S S")
                .define('S', Items.STONE)
                .define('T', Items.TORCH)
                .unlockedBy("has_stone", has(Items.STONE))
                .save(output, getSimpleRecipeName(RDJapaneseShrineBlocks.YUKIMI_LANTERN.asItem()));
        shaped(RecipeCategory.DECORATIONS, RDJapaneseShrineBlocks.HOKORA.asItem())
                .pattern("PPP")
                .pattern("SAS")
                .pattern("SSS")
                .define('P', ItemTags.PLANKS)
                .define('S', Items.STONE)
                .define('A', Items.PAPER)
                .unlockedBy("has_stone", has(Items.STONE))
                .save(output, getSimpleRecipeName(RDJapaneseShrineBlocks.HOKORA.asItem()));
    }
}
