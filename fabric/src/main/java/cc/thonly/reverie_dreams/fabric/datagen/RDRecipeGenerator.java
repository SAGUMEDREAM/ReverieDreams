package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.SmithingTransformRecipeBuilder;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

public class RDRecipeGenerator extends AbstractRecipeDefinitions {
    protected RDRecipeGenerator(HolderLookup.Provider registries, RecipeOutput output) { super(registries, output); }

    @Override
    public void buildRecipes() {
        SmithingTransformRecipeBuilder.smithing(Ingredient.of(Items.AMETHYST_SHARD), Ingredient.of(RDItems.DREAM_STEP.asItem()),
                        Ingredient.of(RDItems.NIGHTMARE_CRYSTAL.asItem()), RecipeCategory.TOOLS, RDItems.DIRECTED_DREAM_STEP.asItem())
                .unlocks("has_nightmare_crystal", has(RDItems.NIGHTMARE_CRYSTAL.asItem()))
                .save(output, "reverie_dreams:directed_dream_step");
        new StarterRecipes(registries, output).buildStarterRecipes();
        new StarterRecipes(registries, output).buildMedicines();
        new EquipmentRecipes(registries, output).buildCombatAndRoleRecipes();
        new EquipmentRecipes(registries, output).buildTrajectoryTemplates();
        new StarterRecipes(registries, output).buildUtilityItemRecipes();
        new FurnitureRecipes(registries, output).buildFurnitureAndPantryRecipes();
        new FurnitureRecipes(registries, output).buildDecorativeBlock();

        new EquipmentRecipes(registries, output).buildWorkBlock();
        new EquipmentRecipes(registries, output).buildOrb();
        new EquipmentRecipes(registries, output).buildSilver();
        new EquipmentRecipes(registries, output).buildMaid();
        new EquipmentRecipes(registries, output).buildMagicIce();
        new EquipmentRecipes(registries, output).buildDream();
        new EquipmentRecipes(registries, output).buildMusicBlock();
        new IngredientRecipes(registries, output).buildIngredient();
        new IngredientRecipes(registries, output).buildPlant2Ingredient();
        new IngredientRecipes(registries, output).buildSeedDecompose();
        new IngredientRecipes(registries, output).buildPaddyField();
        new KitchenBlockRecipes(registries, output).buildBaseKitchenBlockRecipe();
        new KitchenBlockRecipes(registries, output).buildKitchenBlockUpgradeRecipes();
        new RedstoneRecipes(registries, output).buildRedstones();
        new JapaneseDecorRecipes(registries, output).buildJapaneseDecor();
        new JapaneseShrineRecipes(registries, output).buildJapaneseShrine();
        new JapaneseHomeRecipes(registries, output).buildJapaneseHome();
        new JapaneseLivingRecipes(registries, output).buildRecipes();
        new WorkshopCraftingRecipes(registries, output).buildRecipes();
    }
}
