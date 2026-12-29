package cc.thonly.reverie_dreams.fabric.datagen;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeOutput;

public class RDRecipeGenerator extends AbstractRecipeDefinitions {
    protected RDRecipeGenerator(HolderLookup.Provider registries, RecipeOutput output) {
        super(registries, output);
    }

    @Override
    public void buildRecipes() {
        var equipment = new EquipmentRecipes(registries, output);
        var starter = new StarterRecipes(registries, output);
        var furniture = new FurnitureRecipes(registries, output);

        equipment.buildDirectedDreamStep();
        starter.buildStarterRecipes();
        starter.buildMedicines();
        new TenguIndustryRecipes(registries, output).buildRecipes();
        equipment.buildCombatAndRoleRecipes();
        equipment.buildTrajectoryTemplates();
        starter.buildUtilityItemRecipes();

        // Preserve the existing recipe and unlock registration order.
        furniture.buildTablesAndTrading();
        new LunarArsenalRecipes(registries, output).buildRecipes();
        furniture.buildStorageAndPantry();
        furniture.buildDecorativeBlock();

        equipment.buildWorkBlock();
        equipment.buildOrb();
        equipment.buildSilver();
        equipment.buildMaid();
        equipment.buildMagicIce();
        equipment.buildDream();
        equipment.buildWings();
        equipment.buildMusicBlock();
        new IngredientRecipes(registries, output).buildRecipes();
        new KitchenBlockRecipes(registries, output).buildRecipes();
        new RedstoneRecipes(registries, output).buildRedstones();
        new JapaneseDecorRecipes(registries, output).buildJapaneseDecor();
        new JapaneseShrineRecipes(registries, output).buildJapaneseShrine();
        new JapaneseHomeRecipes(registries, output).buildJapaneseHome();
        new JapaneseLivingRecipes(registries, output).buildRecipes();
        new WorkshopCraftingRecipes(registries, output).buildRecipes();
    }
}
