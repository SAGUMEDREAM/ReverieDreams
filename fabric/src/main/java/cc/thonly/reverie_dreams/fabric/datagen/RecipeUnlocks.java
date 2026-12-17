package cc.thonly.reverie_dreams.fabric.datagen;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementRequirements;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.criterion.RecipeUnlockedTrigger;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Recipe;

/** Preserves published unlock IDs and criterion names while native builders encode recipes. */
final class RecipeUnlocks {
    static RecipeOutput decorations(RecipeOutput delegate, String materialName, Criterion<?> material, String recipeName) {
        return new RecipeOutput() {
            @Override public void accept(ResourceKey<Recipe<?>> id, Recipe<?> recipe, AdvancementHolder ignored) {
                AdvancementHolder unlock = delegate.advancement()
                        .addCriterion(materialName, material)
                        .addCriterion(recipeName, RecipeUnlockedTrigger.unlocked(id))
                        .rewards(AdvancementRewards.Builder.recipe(id))
                        .requirements(AdvancementRequirements.Strategy.OR)
                        .build(id.identifier().withPrefix("recipes/decorations/"));
                delegate.accept(id, recipe, unlock);
            }
            @Override public Advancement.Builder advancement() { return delegate.advancement(); }
            @Override public void includeRootAdvancement() { delegate.includeRootAdvancement(); }
        };
    }

    static RecipeOutput withoutAdvancement(RecipeOutput delegate) {
        return new RecipeOutput() {
            @Override public void accept(ResourceKey<Recipe<?>> id, Recipe<?> recipe, AdvancementHolder ignored) {
                delegate.accept(id, recipe, null);
            }
            @Override public Advancement.Builder advancement() { return delegate.advancement(); }
            @Override public void includeRootAdvancement() { delegate.includeRootAdvancement(); }
        };
    }

    private RecipeUnlocks() {}
}
