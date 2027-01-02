package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

import static cc.thonly.reverie_dreams.registry.content.block.RDTenguBlocks.BELL;
import static cc.thonly.reverie_dreams.registry.content.block.RDTenguBlocks.MAIL;
import static cc.thonly.reverie_dreams.registry.content.block.RDTenguBlocks.NEWSSTAND;
import static cc.thonly.reverie_dreams.registry.content.block.RDTenguBlocks.PRESS;
import static cc.thonly.reverie_dreams.registry.content.block.RDTenguBlocks.RACK;
import static cc.thonly.reverie_dreams.registry.content.block.RDTenguBlocks.SHOGI;
import static cc.thonly.reverie_dreams.registry.content.block.RDTenguBlocks.VAT;
import static cc.thonly.reverie_dreams.registry.content.block.RDTenguBlocks.VENT;
import static cc.thonly.reverie_dreams.registry.content.item.RDTenguItems.ALBUM;
import static cc.thonly.reverie_dreams.registry.content.item.RDTenguItems.GETA;
import static cc.thonly.reverie_dreams.registry.content.item.RDTenguItems.KITE;
import static cc.thonly.reverie_dreams.registry.content.item.RDTenguItems.MANTLE;
import static cc.thonly.reverie_dreams.registry.content.item.RDTenguItems.SCOPE;

final class TenguIndustryRecipes extends AbstractRecipeDefinitions {
    TenguIndustryRecipes(HolderLookup.Provider registries, RecipeOutput output) { super(registries, output); }

    @Override public void buildRecipes() {
        workshop(VAT, "W W", "WBW", "WWW", Items.CAULDRON);
        workshop(RACK, "WBW", "W W", "W W", Items.STRING);
        workshop(PRESS, "WWW", " B ", "WWW", Items.PISTON);
        workshop(MAIL, "WWW", "WBW", " W ", Items.CHEST);
        workshop(NEWSSTAND, "WWW", "WBW", "W W", Items.LECTERN);
        shaped(RecipeCategory.TOOLS, KITE).pattern(" P ").pattern("PBP").pattern("RSP")
                .define('P', Items.PAPER).define('B', Items.BAMBOO).define('S', Items.STRING).define('R', Items.RED_DYE)
                .unlockedBy("has_paper", has(Items.PAPER)).save(output, getSimpleRecipeName(KITE));
        workshop(SHOGI, "BBB", "WWW", "W W", Items.BAMBOO_BUTTON);
        shaped(RecipeCategory.REDSTONE, VENT).pattern("CFC").pattern("FDF").pattern("CFC")
                .define('D', Items.DISPENSER).define('F', Items.FEATHER).define('C', Items.COPPER_INGOT)
                .unlockedBy("has_dispenser", has(Items.DISPENSER)).save(output, getSimpleRecipeName(VENT));
        shaped(RecipeCategory.REDSTONE, BELL).pattern(" C ").pattern("CBC").pattern(" R ")
                .define('B', Items.BELL).define('R', Items.REDSTONE).define('C', Items.COPPER_INGOT)
                .unlockedBy("has_bell", has(Items.BELL)).save(output, getSimpleRecipeName(BELL));
        shaped(RecipeCategory.TOOLS, ALBUM).pattern("LP").pattern("SP")
                .define('L', Items.LEATHER).define('S', Items.STRING).define('P', Items.PAPER)
                .unlockedBy("has_paper", has(Items.PAPER)).save(output, getSimpleRecipeName(ALBUM));
        shaped(RecipeCategory.TOOLS, SCOPE).pattern(" A ").pattern("CSC").pattern(" F ")
                .define('S', Items.SPYGLASS).define('C', Items.COPPER_INGOT)
                .define('F', Items.FEATHER).define('A', Items.AMETHYST_SHARD)
                .unlockedBy("has_spyglass", has(Items.SPYGLASS)).save(output, getSimpleRecipeName(SCOPE));
        shaped(RecipeCategory.TOOLS, MANTLE).pattern("FSF").pattern("FMF").pattern("F F")
                .define('F', Items.FEATHER).define('S', RDItems.SPEED_FEATHER).define('M', Items.PHANTOM_MEMBRANE)
                .unlockedBy("has_feather", has(Items.FEATHER)).save(output, getSimpleRecipeName(MANTLE));
        shaped(RecipeCategory.TOOLS, GETA).pattern("S S").pattern("B B").pattern("F F")
                .define('F', Items.FEATHER).define('S', Items.STRING).define('B', Items.BAMBOO_SLAB)
                .unlockedBy("has_bamboo", has(Items.BAMBOO)).save(output, getSimpleRecipeName(GETA));
    }

    private void workshop(ItemLike result, String top, String middle, String bottom, ItemLike part) {
        shaped(RecipeCategory.DECORATIONS, result).pattern(top).pattern(middle).pattern(bottom)
                .define('B', part).define('W', ItemTags.PLANKS)
                .unlockedBy("has_part", has(part)).save(output, getSimpleRecipeName(result));
    }
}
