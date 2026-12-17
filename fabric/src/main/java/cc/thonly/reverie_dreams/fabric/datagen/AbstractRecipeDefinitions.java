package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.util.item.ItemStackTemplateHelper;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.fabric.datagen.entry.ShapedStackRecipeBuilder;
import cc.thonly.reverie_dreams.mixin.accessor.RecipeProviderAccessor;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.component.RDDataComponentTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import com.google.common.collect.ImmutableList;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

public abstract class AbstractRecipeDefinitions extends RecipeProvider {
    public static final ImmutableList<ItemLike> SILVER = ImmutableList.of(RDBlocks.SILVER_ORE.asItem(), RDBlocks.DEEPSLATE_SILVER_ORE.asItem(), RDItems.RAW_SILVER);
    public static final ImmutableList<ItemLike> MOON_IRON = ImmutableList.of(RDBlocks.MOON_IRON_ORE.asItem());
    public static final ImmutableList<ItemLike> MOON_GOLD = ImmutableList.of(RDBlocks.MOON_GOLD_ORE.asItem());
    public static final ImmutableList<ItemLike> MOON_DIAMOND = ImmutableList.of(RDBlocks.MOON_DIAMOND_ORE.asItem());
    public static final ImmutableList<ItemLike> MOON_QUARTZ = ImmutableList.of(RDBlocks.MOON_QUARTZ_ORE.asItem());
    public static final ImmutableList<ItemLike> DREAM = ImmutableList.of(RDBlocks.DREAM_CRYSTAL_ORE.asItem());


    protected AbstractRecipeDefinitions(HolderLookup.Provider registries, RecipeOutput output) {
        super(registries, output);
    }

    protected void offerSwordRecipe(RecipeOutput exporter, Item result, Item ingot) {
        shaped(RecipeCategory.COMBAT, result)
                .pattern("X")
                .pattern("X")
                .pattern("#")
                .define('X', ingot)
                .define('#', Items.STICK)
                .unlockedBy("has_ingot", has(ingot))
                .save(exporter, getSimpleRecipeName(result));
    }

    protected void offerPickaxeRecipe(RecipeOutput exporter, Item result, Item ingot) {
        shaped(RecipeCategory.TOOLS, result)
                .pattern("XXX")
                .pattern(" # ")
                .pattern(" # ")
                .define('X', ingot)
                .define('#', Items.STICK)
                .unlockedBy("has_ingot", has(ingot))
                .save(exporter, getSimpleRecipeName(result));
    }

    protected void offerAxeRecipe(RecipeOutput exporter, Item result, Item ingot) {
        shaped(RecipeCategory.TOOLS, result)
                .pattern("XX")
                .pattern("X#")
                .pattern(" #")
                .define('X', ingot)
                .define('#', Items.STICK)
                .unlockedBy("has_ingot", has(ingot))
                .save(exporter, getSimpleRecipeName(result));
    }

    protected void offerShovelRecipe(RecipeOutput exporter, Item result, Item ingot) {
        shaped(RecipeCategory.TOOLS, result)
                .pattern("X")
                .pattern("#")
                .pattern("#")
                .define('X', ingot)
                .define('#', Items.STICK)
                .unlockedBy("has_ingot", has(ingot))
                .save(exporter, getSimpleRecipeName(result));
    }

    protected void offerHoeRecipe(RecipeOutput exporter, Item result, Item ingot) {
        shaped(RecipeCategory.TOOLS, result)
                .pattern("XX")
                .pattern(" #")
                .pattern(" #")
                .define('X', ingot)
                .define('#', Items.STICK)
                .unlockedBy("has_ingot", has(ingot))
                .save(exporter, getSimpleRecipeName(result));
    }

    protected void offerSpearRecipe(RecipeOutput exporter, Item result, Item ingot) {
        shaped(RecipeCategory.COMBAT, result)
                .pattern("  X")
                .pattern(" # ")
                .pattern("#  ")
                .define('X', ingot)
                .define('#', Items.STICK)
                .unlockedBy("has_ingot", has(ingot))
                .save(exporter, getSimpleRecipeName(result));
    }

    protected void offerHelmetRecipe(RecipeOutput exporter, Item result, Item ingot) {
        shaped(RecipeCategory.COMBAT, result)
                .pattern("XXX")
                .pattern("X X")
                .define('X', ingot)
                .unlockedBy("has_ingot", has(ingot))
                .save(exporter, getSimpleRecipeName(result));
    }

    protected void offerChestplateRecipe(RecipeOutput exporter, Item result, Item ingot) {
        shaped(RecipeCategory.COMBAT, result)
                .pattern("X X")
                .pattern("XXX")
                .pattern("XXX")
                .define('X', ingot)
                .unlockedBy("has_ingot", has(ingot))
                .save(exporter, getSimpleRecipeName(result));
    }

    protected void offerLeggingsRecipe(RecipeOutput exporter, Item result, Item ingot) {
        shaped(RecipeCategory.COMBAT, result)
                .pattern("XXX")
                .pattern("X X")
                .pattern("X X")
                .define('X', ingot)
                .unlockedBy("has_ingot", has(ingot))
                .save(exporter, getSimpleRecipeName(result));
    }

    protected void offerBootsRecipe(RecipeOutput exporter, Item result, Item ingot) {
        shaped(RecipeCategory.COMBAT, result)
                .pattern("X X")
                .pattern("X X")
                .define('X', ingot)
                .unlockedBy("has_ingot", has(ingot))
                .save(exporter, getSimpleRecipeName(result));
    }

    protected void offer4To1Recipe(RecipeOutput exporter, Item input, Item export) {
        Identifier id = BuiltInRegistries.ITEM.getKey(input);
        shaped(RecipeCategory.BUILDING_BLOCKS, export)
                .pattern("XX")
                .pattern("XX")
                .define('X', input)
                .unlockedBy("has_" + id.getPath(), has(input))
                .save(exporter, getSimpleRecipeName(export));
    }

    protected void offer1To4Recipe(RecipeOutput exporter, Item input, Item export) {
        Identifier id = BuiltInRegistries.ITEM.getKey(input);
        shaped(RecipeCategory.BUILDING_BLOCKS, export, 4)
                .pattern("X")
                .define('X', input)
                .unlockedBy("has_" + id.getPath(), has(input))
                .save(exporter, getSimpleRecipeName(export));
    }

    protected void offerIngotToBlockRecipe(RecipeOutput exporter, Item ingot, Item block) {
        shaped(RecipeCategory.BUILDING_BLOCKS, block)
                .pattern("XXX")
                .pattern("XXX")
                .pattern("XXX")
                .define('X', ingot)
                .unlockedBy("has_ingot", has(ingot))
                .save(exporter, getSimpleRecipeName(block));
    }

    protected void offerBlockToIngotRecipe(RecipeOutput exporter, Item block, Item ingot) {
        shapeless(RecipeCategory.MISC, ingot, 9)
                .requires(block)
                .unlockedBy("has_block", has(block))
                .save(exporter, getSimpleRecipeName(ingot) + "_from_block");
    }

    public ShapedStackRecipeBuilder shapedItemStack(RecipeCategory recipeCategory, ItemStackTemplate template) {
        return ShapedStackRecipeBuilder.shaped(((RecipeProviderAccessor) this).reverie_dreams$getItems(), recipeCategory, template);
    }

    public ShapedStackRecipeBuilder shapedItemStack(RecipeCategory recipeCategory, ItemStackTemplate template, int i) {
        ItemStackTemplateHelper.modify(template, (template1, modifier) -> {
            modifier.setCount(i);
        });
        return ShapedStackRecipeBuilder.shaped(((RecipeProviderAccessor) this).reverie_dreams$getItems(), recipeCategory, template);
    }
}
