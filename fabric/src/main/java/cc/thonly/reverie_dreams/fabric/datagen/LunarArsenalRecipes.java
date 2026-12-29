package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.fabric.datagen.entry.ShapedStackRecipeBuilder;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.component.RDDataComponentTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;

public final class LunarArsenalRecipes extends AbstractRecipeDefinitions {
    // Unlocked recipes are stored under these IDs. Only the first empty magazine used the mod namespace.
    private static final ResourceKey<Recipe<?>> TYPE_1_EMPTY = ResourceKey.create(Registries.RECIPE, ReverieDreams.id("magazine"));
    private static final ResourceKey<Recipe<?>> TYPE_2_EMPTY = ResourceKey.create(
            Registries.RECIPE, Identifier.withDefaultNamespace("lunar_type_2_magazine"));
    private static final ResourceKey<Recipe<?>> TYPE_3_EMPTY = ResourceKey.create(
            Registries.RECIPE, Identifier.withDefaultNamespace("lunar_type_3_magazine"));
    private static final ResourceKey<Recipe<?>> TYPE_4_EMPTY = ResourceKey.create(
            Registries.RECIPE, Identifier.withDefaultNamespace("lunar_type_4_magazine"));
    private static final ResourceKey<Recipe<?>> TYPE_5_EMPTY = ResourceKey.create(
            Registries.RECIPE, Identifier.withDefaultNamespace("lunar_type_5_magazine"));

    public LunarArsenalRecipes(HolderLookup.Provider registries, RecipeOutput output) {
        super(registries, output);
    }

    @Override
    public void buildRecipes() {
        shaped(RecipeCategory.COMBAT, RDItems.LUNAR_TYPE_1_RIFLE)
                .pattern("IQR").pattern("SMI").pattern(" S ")
                .define('I', Items.IRON_INGOT).define('Q', Items.QUARTZ).define('R', Items.REDSTONE)
                .define('S', RDItems.SILVER_INGOT).define('M', RDBlocks.MOON_STONE.block())
                .unlockedBy("has_moon_stone", has(RDBlocks.MOON_STONE.block()))
                .save(output, ResourceKey.create(Registries.RECIPE, RDItems.LUNAR_TYPE_1_RIFLE.getId()));
        shaped(RecipeCategory.COMBAT, RDItems.LUNAR_TYPE_2_PISTOL)
                .pattern("QI ").pattern(" SM").pattern(" S ")
                .define('Q', Items.QUARTZ).define('I', Items.IRON_INGOT)
                .define('S', RDItems.SILVER_INGOT).define('M', RDBlocks.MOON_STONE.block())
                .unlockedBy("has_moon_stone", has(RDBlocks.MOON_STONE.block()))
                .save(output, ResourceKey.create(Registries.RECIPE, RDItems.LUNAR_TYPE_2_PISTOL.getId()));
        shaped(RecipeCategory.COMBAT, RDItems.LUNAR_TYPE_3_SHOTGUN)
                .pattern("III").pattern("QMR").pattern("SS ")
                .define('I', Items.IRON_INGOT).define('Q', Items.QUARTZ).define('R', Items.REDSTONE)
                .define('S', RDItems.SILVER_INGOT).define('M', RDBlocks.MOON_STONE.block())
                .unlockedBy("has_moon_stone", has(RDBlocks.MOON_STONE.block()))
                .save(output, ResourceKey.create(Registries.RECIPE, RDItems.LUNAR_TYPE_3_SHOTGUN.getId()));
        shaped(RecipeCategory.COMBAT, RDItems.LUNAR_TYPE_4_SMG)
                .pattern("IRQ").pattern("IMS").pattern(" S ")
                .define('I', Items.IRON_INGOT).define('R', Items.REDSTONE).define('Q', Items.QUARTZ)
                .define('S', RDItems.SILVER_INGOT).define('M', RDBlocks.MOON_STONE.block())
                .unlockedBy("has_moon_stone", has(RDBlocks.MOON_STONE.block()))
                .save(output, ResourceKey.create(Registries.RECIPE, RDItems.LUNAR_TYPE_4_SMG.getId()));
        shaped(RecipeCategory.COMBAT, RDItems.LUNAR_TYPE_5_SNIPER)
                .pattern("AQI").pattern("SMR").pattern(" S ")
                .define('A', Items.AMETHYST_SHARD).define('Q', Items.QUARTZ).define('I', Items.IRON_INGOT)
                .define('S', RDItems.SILVER_INGOT).define('M', RDBlocks.MOON_STONE.block()).define('R', Items.REDSTONE)
                .unlockedBy("has_moon_stone", has(RDBlocks.MOON_STONE.block()))
                .save(output, ResourceKey.create(Registries.RECIPE, RDItems.LUNAR_TYPE_5_SNIPER.getId()));
        emptyMagazine(RDItems.LUNAR_TYPE_1_MAGAZINE)
                .pattern("III").pattern("NMN").pattern("III")
                .define('I', Items.IRON_NUGGET).define('N', Items.COPPER_NUGGET).define('M', Items.COPPER_INGOT)
                .unlockedBy("has_copper_nugget", has(Items.COPPER_NUGGET)).save(output, TYPE_1_EMPTY);
        emptyMagazine(RDItems.LUNAR_TYPE_2_MAGAZINE)
                .pattern(" I ").pattern("NCN").pattern(" I ")
                .define('I', Items.IRON_NUGGET).define('N', Items.COPPER_NUGGET).define('C', Items.COPPER_INGOT)
                .unlockedBy("has_copper_nugget", has(Items.COPPER_NUGGET))
                .save(output, TYPE_2_EMPTY);
        emptyMagazine(RDItems.LUNAR_TYPE_3_MAGAZINE)
                .pattern("IGI").pattern("CRC").pattern("IGI")
                .define('I', Items.IRON_NUGGET).define('G', Items.GUNPOWDER).define('C', Items.COPPER_INGOT).define('R', Items.REDSTONE)
                .unlockedBy("has_gunpowder", has(Items.GUNPOWDER))
                .save(output, TYPE_3_EMPTY);
        emptyMagazine(RDItems.LUNAR_TYPE_4_MAGAZINE)
                .pattern("INI").pattern("NCN").pattern("INI")
                .define('I', Items.IRON_NUGGET).define('N', Items.COPPER_NUGGET).define('C', Items.COPPER_INGOT)
                .unlockedBy("has_copper_nugget", has(Items.COPPER_NUGGET))
                .save(output, TYPE_4_EMPTY);
        emptyMagazine(RDItems.LUNAR_TYPE_5_MAGAZINE)
                .pattern(" I ").pattern("CQC").pattern(" I ")
                .define('I', Items.IRON_NUGGET).define('C', Items.COPPER_INGOT).define('Q', Items.QUARTZ)
                .unlockedBy("has_quartz", has(Items.QUARTZ))
                .save(output, TYPE_5_EMPTY);
        for (var magazine : RDItems.LUNAR_MAGAZINES) {
            shapeless(RecipeCategory.COMBAT, magazine)
                    .requires(magazine)
                    .requires(RDBlocks.POWER_BLOCK)
                    .requires(Items.GUNPOWDER, magazine == RDItems.LUNAR_TYPE_2_MAGAZINE ? 3 : 5)
                    .unlockedBy("has_magazine", has(magazine))
                    .save(output, ResourceKey.create(Registries.RECIPE, magazine.getId().withSuffix("_fill")));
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
