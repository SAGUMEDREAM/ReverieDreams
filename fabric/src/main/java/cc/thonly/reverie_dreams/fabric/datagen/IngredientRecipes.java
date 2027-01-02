package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.block.bundle.CropBlockBundle;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDWoodBlocks;
import cc.thonly.reverie_dreams.registry.content.item.RDIngredientItems;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.level.ItemLike;
import java.util.List;
import java.util.Map;

public final class IngredientRecipes extends AbstractRecipeDefinitions {
    public IngredientRecipes(HolderLookup.Provider registries, RecipeOutput output) { super(registries, output); }

    @Override
    public void buildRecipes() {
        buildIngredient();
        buildPlant2Ingredient();
        buildSeedDecompose();
        buildPaddyField();
    }

    public void buildIngredient() {
        shapeless(RecipeCategory.FOOD, RDIngredientItems.PEACH)
                .requires(RDItems.CELESTIAL_PEACH)
                .unlockedBy("has_celestial_peach", has(RDItems.CELESTIAL_PEACH))
                .save(output, ResourceKey.create(Registries.RECIPE, ReverieDreams.id("peach_from_celestial_peach")));
        shaped(RecipeCategory.FOOD, RDIngredientItems.CHEESE, 2)
                .pattern("##")
                .pattern("##")
                .define('#', Items.MILK_BUCKET)
                .unlockedBy("has_milk", has(Items.MILK_BUCKET))
                .save(output, getSimpleRecipeName(RDIngredientItems.CHEESE));
        shaped(RecipeCategory.FOOD, RDIngredientItems.BUTTER)
                .pattern("#")
                .pattern("#")
                .pattern("X")
                .define('#', Items.MILK_BUCKET)
                .define('X', Items.BOWL)
                .unlockedBy("has_milk", has(RDIngredientItems.FLOUR))
                .save(output, getSimpleRecipeName(RDIngredientItems.BUTTER));
        shaped(RecipeCategory.FOOD, RDIngredientItems.FLOUR)
                .pattern("##")
                .pattern("##")
                .define('#', Items.WHEAT)
                .unlockedBy("has_wheat", has(Items.WHEAT))
                .save(output, getSimpleRecipeName(RDIngredientItems.FLOUR));
        // 豆浆点卤：大豆磨浆后以盐卤（黑盐）点凝，再压制成豆腐。
        shapeless(RecipeCategory.FOOD, RDIngredientItems.TOFU)
                .requires(RDIngredientItems.SOY_MILK)
                .requires(RDIngredientItems.BLACK_SALT)
                .unlockedBy("has_soy_milk", has(RDIngredientItems.SOY_MILK))
                .save(output, getSimpleRecipeName(RDIngredientItems.TOFU));
        shaped(RecipeCategory.FOOD, RDIngredientItems.CAPSAICIN)
                .pattern("#")
                .pattern("X")
                .define('#', RDIngredientItems.CHILI)
                .define('X', Items.GLASS_BOTTLE)
                .unlockedBy("has_chili", has(RDIngredientItems.CHILI))
                .save(output, getSimpleRecipeName(RDIngredientItems.CAPSAICIN));
        shaped(RecipeCategory.FOOD, RDIngredientItems.CREAM)
                .pattern("#")
                .pattern("#")
                .pattern("X")
                .define('#', Items.MILK_BUCKET)
                .define('X', Items.GLASS_BOTTLE)
                .unlockedBy("has_chili", has(RDIngredientItems.CHILI))
                .save(output, getSimpleRecipeName(RDIngredientItems.CREAM));

        oreSmelting(List.of(RDIngredientItems.BLACK_PORK, RDIngredientItems.WILD_BOAR_MEAT), RecipeCategory.MISC, CookingBookCategory.FOOD, Items.COOKED_PORKCHOP, 0.7F, 160, "food");
    }

    public void buildPlant2Ingredient() {
        shaped(RecipeCategory.FOOD, RDIngredientItems.UDUMBARA)
                .pattern("#")
                .define('#', RDWoodBlocks.UDUMBARA_FLOWER)
                .unlockedBy("always", has(Items.AIR))
                .save(output, getSimpleRecipeName(RDIngredientItems.UDUMBARA));
        shaped(RecipeCategory.FOOD, RDIngredientItems.TREMELLA)
                .pattern("#")
                .define('#', RDWoodBlocks.TREMELLA)
                .unlockedBy("always", has(Items.AIR))
                .save(output, getSimpleRecipeName(RDIngredientItems.TREMELLA));
    }

    public void buildSeedDecompose() {
        final int SEED_DECOMPOSE_COUNT = 2;
        for (Map.Entry<Identifier, CropBlockBundle.Entry> view : CropBlockBundle.getViews()) {
            CropBlockBundle.Entry entry = view.getValue();
            ItemLike product = entry.getProduct();
            ItemLike seed = entry.getSeed();
            if (product == null || seed == null || entry.isSelfSeed() || product.asItem() == seed.asItem()) {
                continue;
            }
            String productName = getSimpleRecipeName(product);
            int slash = productName.lastIndexOf('/');
            if (slash >= 0) {
                productName = productName.substring(slash + 1);
            }
            this.shapeless(RecipeCategory.MISC, seed, SEED_DECOMPOSE_COUNT)
                    .requires(product)
                    .unlockedBy("has_" + productName, this.has(product))
                    .save(this.output, getSimpleRecipeName(seed));
        }
    }

    public void buildPaddyField() {
        this.shapeless(RecipeCategory.DECORATIONS, RDBlocks.PADDY_FIELD, 1)
                .requires(Items.DIRT, 2)
                .requires(Items.CLAY)
                .unlockedBy("has_clay", this.has(Items.CLAY))
                .save(this.output, getSimpleRecipeName(RDBlocks.PADDY_FIELD));
    }
}
