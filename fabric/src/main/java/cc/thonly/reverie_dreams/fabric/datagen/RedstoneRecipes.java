package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;

public final class RedstoneRecipes extends AbstractRecipeDefinitions {
    public RedstoneRecipes(HolderLookup.Provider registries, RecipeOutput output) { super(registries, output); }

    @Override
    public void buildRecipes() {
        buildRedstones();
    }

    public void buildRedstones() {
        shaped(RecipeCategory.REDSTONE, RDBlocks.RAIL_CONTROLLER_BLOCK)
                .pattern(" X ")
                .pattern("Y#Y")
                .pattern(" X ")
                .define('X', Items.REDSTONE)
                .define('Y', Items.LEVER)
                .define('#', Items.RAIL)
                .unlockedBy("has_rail", has(Items.RAIL))
                .save(this.output, getSimpleRecipeName(RDBlocks.RAIL_CONTROLLER_BLOCK));
        shaped(RecipeCategory.REDSTONE, RDBlocks.SIGNAL_RAIL_BLOCK)
                .pattern("XYX")
                .pattern("X#X")
                .pattern("XXX")
                .define('X', Items.REDSTONE)
                .define('Y', ItemTags.SIGNS)
                .define('#', Items.RAIL)
                .unlockedBy("has_rail", has(Items.RAIL))
                .save(this.output, getSimpleRecipeName(RDBlocks.SIGNAL_RAIL_BLOCK));
        shaped(RecipeCategory.REDSTONE, RDBlocks.SIGNAL_DELAYER_BLOCK)
                .pattern("###")
                .pattern("XYX")
                .pattern("###")
                .define('X', Items.REDSTONE)
                .define('Y', Items.CLOCK)
                .define('#', Items.COBBLESTONE)
                .unlockedBy("has_rail", has(Items.CLOCK))
                .save(this.output, getSimpleRecipeName(RDBlocks.SIGNAL_DELAYER_BLOCK));
        shaped(RecipeCategory.REDSTONE, RDBlocks.REMOTE_CLIENT)
                .pattern("#X#")
                .pattern("###")
                .define('X', Items.REDSTONE)
                .define('#', Items.IRON_INGOT)
                .unlockedBy("has_rail", has(Items.REDSTONE))
                .save(this.output, getSimpleRecipeName(RDBlocks.REMOTE_CLIENT));
        shaped(RecipeCategory.REDSTONE, RDBlocks.REMOTE_SERVER)
                .pattern("#X#")
                .pattern("###")
                .define('X', Items.REDSTONE_TORCH)
                .define('#', Items.IRON_INGOT)
                .unlockedBy("has_rail", has(Items.REDSTONE_TORCH))
                .save(this.output, getSimpleRecipeName(RDBlocks.REMOTE_SERVER));
        shaped(RecipeCategory.REDSTONE, RDBlocks.SPEAKER)
                .pattern("X#")
                .pattern("#Y")
                .define('X', Items.NOTE_BLOCK)
                .define('Y', Items.REDSTONE)
                .define('#', Items.IRON_INGOT)
                .unlockedBy("has_rail", has(Items.NOTE_BLOCK))
                .save(this.output, getSimpleRecipeName(RDBlocks.SPEAKER));
    }
}
