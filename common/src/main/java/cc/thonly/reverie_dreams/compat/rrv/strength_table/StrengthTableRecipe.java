package cc.thonly.reverie_dreams.compat.rrv.strength_table;

import cc.thonly.reverie_dreams.recipe.view.StrengthTablePreview;
import cc.cassian.rrv.api.recipe.ReliableClientRecipe;
import cc.cassian.rrv.api.recipe.ReliableClientRecipeType;
import cc.cassian.rrv.common.recipe.inventory.RecipeViewMenu;
import cc.cassian.rrv.common.recipe.inventory.RecipeViewScreen;
import cc.cassian.rrv.common.recipe.inventory.SlotContent;
import cc.thonly.reverie_dreams.compat.rrv.RRVPlugin;
import cc.thonly.reverie_dreams.compat.rrv.RRVRecipeTypes;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

import java.util.List;

public class StrengthTableRecipe implements ReliableClientRecipe {

    private final Identifier id;
    private final cc.thonly.reverie_dreams.recipe.entry.StrengthTableRecipe recipe;
    private final List<SlotContent> inputs;
    private final List<SlotContent> results;

    public StrengthTableRecipe(Identifier id, cc.thonly.reverie_dreams.recipe.entry.StrengthTableRecipe recipe) {
        this.id = id;
        this.recipe = recipe;
        this.inputs = List.of(SlotContent.of(recipe.getMainItem().build()), SlotContent.of(recipe.getOffItem().build()));
        var output = SlotContent.of(recipe.getOutput().build());
        var returned = StrengthTablePreview.of(recipe).returned();
        this.results = returned.isEmpty() ? List.of(output) : List.of(output, SlotContent.of(returned));
    }

    @Override
    public Identifier getId() {
        return this.id;
    }

    @Override
    public ReliableClientRecipeType getType() {
        return RRVRecipeTypes.STRENGTH_TABLE_RECIPE_TYPE;
    }

    @Override
    public void bindSlots(RecipeViewMenu.SlotFillContext context) {
        context.bindOptionalSlot(0, inputs.get(0), RRVPlugin.RENDERER);
        context.bindOptionalSlot(1, inputs.get(1), RRVPlugin.RENDERER);
        context.bindOptionalSlot(2, results.get(0), RRVPlugin.RENDERER);
        if (results.size() > 1) context.bindOptionalSlot(3, results.get(1), RRVPlugin.RENDERER);
        var cost = StrengthTablePreview.of(recipe).costIcon();
        if (!cost.isEmpty()) context.bindOptionalSlot(4, SlotContent.of(cost), RRVPlugin.RENDERER);
    }

    @Override
    public void renderRecipe(RecipeViewScreen screen, RecipePosition recipePosition, GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTicks) {

    }

    @Override
    public List<SlotContent> getIngredients() {
        return List.copyOf(this.inputs);
    }

    @Override
    public List<SlotContent> getResults() {
        return results;
    }
}
