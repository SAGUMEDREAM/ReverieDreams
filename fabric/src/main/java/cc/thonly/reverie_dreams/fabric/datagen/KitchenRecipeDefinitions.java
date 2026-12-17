package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.fabric.datagen.generator.AbstractRecipeTypeProvider.Factory;
import cc.thonly.reverie_dreams.item.IngredientStack;
import cc.thonly.reverie_dreams.recipe.entry.KitchenRecipe;
import net.minecraft.world.level.ItemLike;
import java.util.ArrayList;
import java.util.List;

final class KitchenRecipeDefinitions {
    private final Factory<KitchenRecipe> factory;

    KitchenRecipeDefinitions(Factory<KitchenRecipe> factory) { this.factory = factory; }

    void register() {
        CookingPotRecipeDefinitions.register(factory);
        GrillRecipeDefinitions.register(factory);
        CuttingBoardRecipeDefinitions.register(factory);
        FryingPanRecipeDefinitions.register(factory);
        SteamerRecipeDefinitions.register(factory);
    }

    static List<IngredientStack> ingredients(ItemLike... items) {
        List<IngredientStack> ingredients = new ArrayList<>(items.length);
        for (ItemLike item : items) {
            ingredients.add(IngredientStack.of(item));
        }
        return ingredients;
    }
}
