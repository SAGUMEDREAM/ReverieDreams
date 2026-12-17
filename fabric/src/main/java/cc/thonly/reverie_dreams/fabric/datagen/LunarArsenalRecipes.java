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

public final class LunarArsenalRecipes extends AbstractRecipeDefinitions {
    public LunarArsenalRecipes(HolderLookup.Provider registries, RecipeOutput output) { super(registries, output); }

    @Override
    public void buildRecipes() {
        shaped(RecipeCategory.COMBAT, RDItems.LUNAR_TYPE_1_RIFLE)
                .pattern("IQR").pattern("SMI").pattern(" S ")
                .define('I', Items.IRON_INGOT).define('Q', Items.QUARTZ).define('R', Items.REDSTONE)
                .define('S', RDItems.SILVER_INGOT).define('M', RDBlocks.MOON_STONE.block())
                .unlockedBy("has_moon_stone", has(RDBlocks.MOON_STONE.block()))
                .save(output, getSimpleRecipeName(RDItems.LUNAR_TYPE_1_RIFLE));
        shaped(RecipeCategory.COMBAT, RDItems.LUNAR_TYPE_2_PISTOL)
                .pattern("QI ").pattern(" SM").pattern(" S ")
                .define('Q', Items.QUARTZ).define('I', Items.IRON_INGOT)
                .define('S', RDItems.SILVER_INGOT).define('M', RDBlocks.MOON_STONE.block())
                .unlockedBy("has_moon_stone", has(RDBlocks.MOON_STONE.block()))
                .save(output, getSimpleRecipeName(RDItems.LUNAR_TYPE_2_PISTOL));
        shaped(RecipeCategory.COMBAT, RDItems.LUNAR_TYPE_3_SHOTGUN)
                .pattern("III").pattern("QMR").pattern("SS ")
                .define('I', Items.IRON_INGOT).define('Q', Items.QUARTZ).define('R', Items.REDSTONE)
                .define('S', RDItems.SILVER_INGOT).define('M', RDBlocks.MOON_STONE.block())
                .unlockedBy("has_moon_stone", has(RDBlocks.MOON_STONE.block()))
                .save(output, getSimpleRecipeName(RDItems.LUNAR_TYPE_3_SHOTGUN));
        shaped(RecipeCategory.COMBAT, RDItems.LUNAR_TYPE_4_SMG)
                .pattern("IRQ").pattern("IMS").pattern(" S ")
                .define('I', Items.IRON_INGOT).define('R', Items.REDSTONE).define('Q', Items.QUARTZ)
                .define('S', RDItems.SILVER_INGOT).define('M', RDBlocks.MOON_STONE.block())
                .unlockedBy("has_moon_stone", has(RDBlocks.MOON_STONE.block()))
                .save(output, getSimpleRecipeName(RDItems.LUNAR_TYPE_4_SMG));
        shaped(RecipeCategory.COMBAT, RDItems.LUNAR_TYPE_5_SNIPER)
                .pattern("AQI").pattern("SMR").pattern(" S ")
                .define('A', Items.AMETHYST_SHARD).define('Q', Items.QUARTZ).define('I', Items.IRON_INGOT)
                .define('S', RDItems.SILVER_INGOT).define('M', RDBlocks.MOON_STONE.block()).define('R', Items.REDSTONE)
                .unlockedBy("has_moon_stone", has(RDBlocks.MOON_STONE.block()))
                .save(output, getSimpleRecipeName(RDItems.LUNAR_TYPE_5_SNIPER));
        // Keep the existing recipe ID so previously unlocked rifle magazines stay available.
        emptyMagazine(RDItems.LUNAR_TYPE_1_MAGAZINE)
                .pattern("III").pattern("NMN").pattern("III")
                .define('I', Items.IRON_NUGGET).define('N', Items.COPPER_NUGGET).define('M', Items.COPPER_INGOT)
                .unlockedBy("has_copper_nugget", has(Items.COPPER_NUGGET)).save(output, ReverieDreams.MOD_ID + ":magazine");
        emptyMagazine(RDItems.LUNAR_TYPE_2_MAGAZINE)
                .pattern(" I ").pattern("NCN").pattern(" I ")
                .define('I', Items.IRON_NUGGET).define('N', Items.COPPER_NUGGET).define('C', Items.COPPER_INGOT)
                .unlockedBy("has_copper_nugget", has(Items.COPPER_NUGGET))
                .save(output, getSimpleRecipeName(RDItems.LUNAR_TYPE_2_MAGAZINE));
        emptyMagazine(RDItems.LUNAR_TYPE_3_MAGAZINE)
                .pattern("IGI").pattern("CRC").pattern("IGI")
                .define('I', Items.IRON_NUGGET).define('G', Items.GUNPOWDER).define('C', Items.COPPER_INGOT).define('R', Items.REDSTONE)
                .unlockedBy("has_gunpowder", has(Items.GUNPOWDER))
                .save(output, getSimpleRecipeName(RDItems.LUNAR_TYPE_3_MAGAZINE));
        emptyMagazine(RDItems.LUNAR_TYPE_4_MAGAZINE)
                .pattern("INI").pattern("NCN").pattern("INI")
                .define('I', Items.IRON_NUGGET).define('N', Items.COPPER_NUGGET).define('C', Items.COPPER_INGOT)
                .unlockedBy("has_copper_nugget", has(Items.COPPER_NUGGET))
                .save(output, getSimpleRecipeName(RDItems.LUNAR_TYPE_4_MAGAZINE));
        emptyMagazine(RDItems.LUNAR_TYPE_5_MAGAZINE)
                .pattern(" I ").pattern("CQC").pattern(" I ")
                .define('I', Items.IRON_NUGGET).define('C', Items.COPPER_INGOT).define('Q', Items.QUARTZ)
                .unlockedBy("has_quartz", has(Items.QUARTZ))
                .save(output, getSimpleRecipeName(RDItems.LUNAR_TYPE_5_MAGAZINE));
        for (var magazine : RDItems.LUNAR_MAGAZINES) {
            shapeless(RecipeCategory.COMBAT, magazine)
                    .requires(magazine)
                    .requires(RDBlocks.POWER_BLOCK)
                    .requires(Items.GUNPOWDER, magazine == RDItems.LUNAR_TYPE_2_MAGAZINE ? 3 : 5)
                    .unlockedBy("has_magazine", has(magazine))
                    .save(output, getSimpleRecipeName(magazine) + "_fill");
        }
    }

    private ShapedStackRecipeBuilder emptyMagazine(ItemLike magazine) {
        DataComponentPatch components = DataComponentPatch.builder()
                .set(RDDataComponentTypes.MAGAZINE_ROUNDS.get(), 0)
                .build();
        return shapedItemStack(RecipeCategory.COMBAT,
                new ItemStackTemplate(magazine.asItem().builtInRegistryHolder(), 1, components));
    }

}
