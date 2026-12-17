package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.block.RDKitchenBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import java.util.Map;
import java.util.Set;

public final class KitchenBlockRecipes extends AbstractRecipeDefinitions {
    public KitchenBlockRecipes(HolderLookup.Provider registries, RecipeOutput output) { super(registries, output); }

    @Override
    public void buildRecipes() {
        buildBaseKitchenBlockRecipe();
        buildKitchenBlockUpgradeRecipes();
    }

    public void buildBaseKitchenBlockRecipe() {
        // 厨具
        shaped(RecipeCategory.DECORATIONS, RDKitchenBlocks.COOKING_POT)
                .pattern(" Y ")
                .pattern("X X")
                .pattern("XXX")
                .define('X', Items.IRON_INGOT)
                .define('Y', Items.IRON_NUGGET)
                .unlockedBy("always", has(Items.AIR))
                .save(output, getSimpleRecipeName(RDKitchenBlocks.COOKING_POT));

        shaped(RecipeCategory.DECORATIONS, RDKitchenBlocks.CUTTING_BOARD)
                .pattern(" Y ")
                .pattern("XXX")
                .define('X', Items.OAK_SLAB)
                .define('Y', Items.IRON_SWORD)
                .unlockedBy("always", has(Items.AIR))
                .save(output, getSimpleRecipeName(RDKitchenBlocks.CUTTING_BOARD));

        shaped(RecipeCategory.DECORATIONS, RDKitchenBlocks.FRYING_PAN)
                .pattern(" XX")
                .pattern(" XX")
                .pattern("Y  ")
                .define('X', Items.IRON_INGOT)
                .define('Y', Items.IRON_NUGGET)
                .unlockedBy("always", has(Items.AIR))
                .save(output, getSimpleRecipeName(RDKitchenBlocks.FRYING_PAN));

        shaped(RecipeCategory.DECORATIONS, RDKitchenBlocks.GRILL)
                .pattern("YYY")
                .pattern("X X")
                .pattern("XXX")
                .define('X', Items.IRON_INGOT)
                .define('Y', Items.IRON_NUGGET)
                .unlockedBy("always", has(Items.AIR))
                .save(output, getSimpleRecipeName(RDKitchenBlocks.GRILL));

        shaped(RecipeCategory.DECORATIONS, RDKitchenBlocks.STEAMER)
                .pattern("YYY")
                .pattern("X X")
                .pattern("XXX")
                .define('X', Items.IRON_INGOT)
                .define('Y', Items.OAK_SLAB)
                .unlockedBy("always", has(Items.AIR))
                .save(output, getSimpleRecipeName(RDKitchenBlocks.STEAMER));
        shaped(RecipeCategory.DECORATIONS, RDBlocks.PLATE)
                .pattern("YXY")
                .pattern(" Y ")
                .define('X', Items.ITEM_FRAME)
                .define('Y', Items.QUARTZ)
                .unlockedBy("always", has(Items.AIR))
                .save(output, getSimpleRecipeName(RDBlocks.PLATE));
    }

    public void buildKitchenBlockUpgradeRecipes() {
        Map<Block, Block> mystiaUpgrade = new Object2ObjectOpenHashMap<>();
        mystiaUpgrade.put(RDKitchenBlocks.COOKING_POT.asBlock(), RDKitchenBlocks.MYSTIA_COOKING_POT.asBlock());
        mystiaUpgrade.put(RDKitchenBlocks.CUTTING_BOARD.asBlock(), RDKitchenBlocks.MYSTIA_CUTTING_BOARD.asBlock());
        mystiaUpgrade.put(RDKitchenBlocks.FRYING_PAN.asBlock(), RDKitchenBlocks.MYSTIA_FRYING_PAN.asBlock());
        mystiaUpgrade.put(RDKitchenBlocks.GRILL.asBlock(), RDKitchenBlocks.MYSTIA_GRILL.asBlock());
        mystiaUpgrade.put(RDKitchenBlocks.STEAMER.asBlock(), RDKitchenBlocks.MYSTIA_STEAMER.asBlock());
        this.offerUpgradeRecipes(mystiaUpgrade, Items.FEATHER);

        Map<Block, Block> superUpgrade = new Object2ObjectOpenHashMap<>();
        superUpgrade.put(RDKitchenBlocks.COOKING_POT.asBlock(), RDKitchenBlocks.SUPER_COOKING_POT.asBlock());
        superUpgrade.put(RDKitchenBlocks.CUTTING_BOARD.asBlock(), RDKitchenBlocks.SUPER_CUTTING_BOARD.asBlock());
        superUpgrade.put(RDKitchenBlocks.FRYING_PAN.asBlock(), RDKitchenBlocks.SUPER_FRYING_PAN.asBlock());
        superUpgrade.put(RDKitchenBlocks.GRILL.asBlock(), RDKitchenBlocks.SUPER_GRILL.asBlock());
        superUpgrade.put(RDKitchenBlocks.STEAMER.asBlock(), RDKitchenBlocks.SUPER_STEAMER.asBlock());
        this.offerUpgradeRecipes(superUpgrade, Items.GOLD_INGOT);

        Map<Block, Block> extremeUpgrade = new Object2ObjectOpenHashMap<>();
        extremeUpgrade.put(RDKitchenBlocks.COOKING_POT.asBlock(), RDKitchenBlocks.EXTREME_COOKING_POT.asBlock());
        extremeUpgrade.put(RDKitchenBlocks.CUTTING_BOARD.asBlock(), RDKitchenBlocks.EXTREME_CUTTING_BOARD.asBlock());
        extremeUpgrade.put(RDKitchenBlocks.FRYING_PAN.asBlock(), RDKitchenBlocks.EXTREME_FRYING_PAN.asBlock());
        extremeUpgrade.put(RDKitchenBlocks.GRILL.asBlock(), RDKitchenBlocks.EXTREME_GRILL.asBlock());
        extremeUpgrade.put(RDKitchenBlocks.STEAMER.asBlock(), RDKitchenBlocks.EXTREME_STEAMER.asBlock());
        this.offerUpgradeRecipes(extremeUpgrade, Items.DIAMOND);

        Map<Block, Block> nukeUpgrade = new Object2ObjectOpenHashMap<>();
        nukeUpgrade.put(RDKitchenBlocks.COOKING_POT.asBlock(), RDKitchenBlocks.NUKE_COOKING_POT.asBlock());
        nukeUpgrade.put(RDKitchenBlocks.CUTTING_BOARD.asBlock(), RDKitchenBlocks.NUKE_CUTTING_BOARD.asBlock());
        nukeUpgrade.put(RDKitchenBlocks.FRYING_PAN.asBlock(), RDKitchenBlocks.NUKE_FRYING_PAN.asBlock());
        nukeUpgrade.put(RDKitchenBlocks.GRILL.asBlock(), RDKitchenBlocks.NUKE_GRILL.asBlock());
        nukeUpgrade.put(RDKitchenBlocks.STEAMER.asBlock(), RDKitchenBlocks.NUKE_STEAMER.asBlock());
        this.offerUpgradeRecipes(nukeUpgrade, Items.NETHER_BRICKS);
    }

    private void offerUpgradeRecipes(Map<Block, Block> blockBlockMap, Item upgradeMaterial) {
        Set<Map.Entry<Block, Block>> entries = blockBlockMap.entrySet();
        for (Map.Entry<Block, Block> entry : entries) {
            Block key = entry.getKey();
            Block value = entry.getValue();
            shaped(RecipeCategory.DECORATIONS, value)
                    .pattern("YYY")
                    .pattern("YXY")
                    .pattern("YYY")
                    .define('X', key)
                    .define('Y', upgradeMaterial)
                    .unlockedBy("always", has(Items.AIR))
                    .save(output, getSimpleRecipeName(value));
        }
    }
}
