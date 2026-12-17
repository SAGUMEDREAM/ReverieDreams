package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.block.*;
import cc.thonly.reverie_dreams.registry.content.recipe.RDJapaneseRecipeKeys;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;

public final class JapaneseLivingRecipes extends AbstractRecipeDefinitions {
    public JapaneseLivingRecipes(HolderLookup.Provider registries, RecipeOutput output) { super(registries, output); }

    @Override
    public void buildRecipes() {
        shaped(RecipeCategory.DECORATIONS, RDJapaneseLivingBlocks.SHRINE_BELL.asItem(), 1)
                .pattern(" G ")
                .pattern("GIG")
                .pattern(" G ")
                .define('G', Items.GOLD_INGOT)
                .define('I', Items.IRON_NUGGET)
                .unlockedBy("has_material", has(Items.GOLD_INGOT))
                .save(RecipeUnlocks.decorations(output, "has_material", has(Items.GOLD_INGOT), "has_the_recipe"), RDJapaneseRecipeKeys.SHRINE_BELL);
        shaped(RecipeCategory.DECORATIONS, RDJapaneseLivingBlocks.BELL_ROPE.asItem(), 4)
                .pattern("S")
                .pattern("S")
                .pattern("W")
                .define('S', Items.STRING)
                .define('W', Items.WHITE_WOOL)
                .unlockedBy("has_material", has(Items.STRING))
                .save(RecipeUnlocks.decorations(output, "has_material", has(Items.STRING), "has_the_recipe"), RDJapaneseRecipeKeys.BELL_ROPE);
        shaped(RecipeCategory.DECORATIONS, RDJapaneseLivingBlocks.WIND_CHIME.asItem(), 1)
                .pattern(" I ")
                .pattern("GAG")
                .pattern(" P ")
                .define('I', Items.IRON_NUGGET)
                .define('G', Items.GLASS)
                .define('A', Items.AMETHYST_SHARD)
                .define('P', Items.PAPER)
                .unlockedBy("has_material", has(Items.IRON_NUGGET))
                .save(RecipeUnlocks.decorations(output, "has_material", has(Items.IRON_NUGGET), "has_the_recipe"), RDJapaneseRecipeKeys.WIND_CHIME);
        shaped(RecipeCategory.DECORATIONS, RDJapaneseLivingBlocks.OSHIIRE.asItem(), 1)
                .pattern("PPP")
                .pattern("DCD")
                .pattern("PPP")
                .define('P', ItemTags.PLANKS)
                .define('D', Items.PAPER)
                .define('C', Items.CHEST)
                .unlockedBy("has_material", has(ItemTags.PLANKS))
                .save(RecipeUnlocks.decorations(output, "has_material", has(ItemTags.PLANKS), "has_the_recipe"), RDJapaneseRecipeKeys.OSHIIRE);
        shaped(RecipeCategory.DECORATIONS, RDJapaneseLivingBlocks.TANSU.asItem(), 1)
                .pattern("PPP")
                .pattern("ICI")
                .pattern("PPP")
                .define('P', ItemTags.PLANKS)
                .define('I', Items.IRON_NUGGET)
                .define('C', Items.CHEST)
                .unlockedBy("has_material", has(ItemTags.PLANKS))
                .save(RecipeUnlocks.decorations(output, "has_material", has(ItemTags.PLANKS), "has_the_recipe"), RDJapaneseRecipeKeys.TANSU);
        shaped(RecipeCategory.DECORATIONS, RDJapaneseLivingBlocks.FUTON.asItem(), 1)
                .pattern("WWW")
                .pattern("BBB")
                .pattern("SSS")
                .define('W', Items.WHITE_WOOL)
                .define('B', Items.BLUE_WOOL)
                .define('S', Items.STRING)
                .unlockedBy("has_material", has(Items.WHITE_WOOL))
                .save(RecipeUnlocks.decorations(output, "has_material", has(Items.WHITE_WOOL), "has_the_recipe"), RDJapaneseRecipeKeys.FUTON);
        shaped(RecipeCategory.DECORATIONS, RDJapaneseLivingBlocks.FOLDED_FUTON.asItem(), 1)
                .pattern("WWW")
                .pattern("BBB")
                .define('W', Items.WHITE_WOOL)
                .define('B', Items.BLUE_WOOL)
                .unlockedBy("has_material", has(Items.WHITE_WOOL))
                .save(RecipeUnlocks.decorations(output, "has_material", has(Items.WHITE_WOOL), "has_the_recipe"), RDJapaneseRecipeKeys.FOLDED_FUTON);
        shaped(RecipeCategory.DECORATIONS, RDJapaneseLivingBlocks.IRORI.asItem(), 1)
                .pattern("PPP")
                .pattern("PCP")
                .pattern("PPP")
                .define('P', ItemTags.PLANKS)
                .define('C', Items.CAMPFIRE)
                .unlockedBy("has_material", has(ItemTags.PLANKS))
                .save(RecipeUnlocks.decorations(output, "has_material", has(ItemTags.PLANKS), "has_the_recipe"), RDJapaneseRecipeKeys.IRORI);
        shaped(RecipeCategory.DECORATIONS, RDJapaneseLivingBlocks.JIZAIKAGI.asItem(), 1)
                .pattern(" I ")
                .pattern(" S ")
                .pattern(" C ")
                .define('I', Items.IRON_CHAIN)
                .define('S', Items.STICK)
                .define('C', Items.CAULDRON)
                .unlockedBy("has_material", has(Items.IRON_CHAIN))
                .save(RecipeUnlocks.decorations(output, "has_material", has(Items.IRON_CHAIN), "has_the_recipe"), RDJapaneseRecipeKeys.JIZAIKAGI);
        shaped(RecipeCategory.DECORATIONS, RDJapaneseLivingBlocks.TIMBER_WHITE_WALL.asItem(), 6)
                .pattern("SPS")
                .pattern("SPS")
                .pattern("SPS")
                .define('S', Items.STICK)
                .define('P', RDBlocks.SHIKKUI_BLOCK.asItem())
                .unlockedBy("has_material", has(Items.STICK))
                .save(RecipeUnlocks.decorations(output, "has_material", has(Items.STICK), "has_the_recipe"), RDJapaneseRecipeKeys.TIMBER_WHITE_WALL);
        shaped(RecipeCategory.DECORATIONS, RDJapaneseLivingBlocks.TIMBER_WHITE_WALL_HORIZONTAL.asItem(), 6)
                .pattern("SSS")
                .pattern("PPP")
                .pattern("SSS")
                .define('S', Items.STICK)
                .define('P', RDBlocks.SHIKKUI_BLOCK.asItem())
                .unlockedBy("has_material", has(Items.STICK))
                .save(RecipeUnlocks.decorations(output, "has_material", has(Items.STICK), "has_the_recipe"), RDJapaneseRecipeKeys.TIMBER_WHITE_WALL_HORIZONTAL);
        shaped(RecipeCategory.DECORATIONS, RDJapaneseLivingBlocks.TIMBER_WHITE_WALL_CROSS.asItem(), 6)
                .pattern("SPS")
                .pattern("SSS")
                .pattern("SPS")
                .define('S', Items.STICK)
                .define('P', RDBlocks.SHIKKUI_BLOCK.asItem())
                .unlockedBy("has_material", has(Items.STICK))
                .save(RecipeUnlocks.decorations(output, "has_material", has(Items.STICK), "has_the_recipe"), RDJapaneseRecipeKeys.TIMBER_WHITE_WALL_CROSS);
        shapeless(RecipeCategory.DECORATIONS, RDJapaneseLivingBlocks.TIMBER_WHITE_WALL_HORIZONTAL.asItem(), 1)
                .requires(RDJapaneseLivingBlocks.TIMBER_WHITE_WALL.asItem())
                .unlockedBy("has_material", has(RDJapaneseLivingBlocks.TIMBER_WHITE_WALL.asItem()))
                .save(RecipeUnlocks.withoutAdvancement(output), RDJapaneseRecipeKeys.TIMBER_WHITE_WALL_HORIZONTAL_FROM_TIMBER_WHITE_WALL);
        shapeless(RecipeCategory.DECORATIONS, RDJapaneseLivingBlocks.TIMBER_WHITE_WALL_CROSS.asItem(), 1)
                .requires(RDJapaneseLivingBlocks.TIMBER_WHITE_WALL_HORIZONTAL.asItem())
                .unlockedBy("has_material", has(RDJapaneseLivingBlocks.TIMBER_WHITE_WALL_HORIZONTAL.asItem()))
                .save(RecipeUnlocks.withoutAdvancement(output), RDJapaneseRecipeKeys.TIMBER_WHITE_WALL_CROSS_FROM_TIMBER_WHITE_WALL_HORIZONTAL);
        shapeless(RecipeCategory.DECORATIONS, RDJapaneseLivingBlocks.TIMBER_WHITE_WALL.asItem(), 1)
                .requires(RDJapaneseLivingBlocks.TIMBER_WHITE_WALL_CROSS.asItem())
                .unlockedBy("has_material", has(RDJapaneseLivingBlocks.TIMBER_WHITE_WALL_CROSS.asItem()))
                .save(RecipeUnlocks.withoutAdvancement(output), RDJapaneseRecipeKeys.TIMBER_WHITE_WALL_FROM_TIMBER_WHITE_WALL_CROSS);
    }
}
