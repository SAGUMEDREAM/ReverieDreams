package cc.thonly.reverie_dreams.compat.rei.impl;

import cc.thonly.reverie_dreams.compat.rei.IDisplayRegisterView;
import cc.thonly.reverie_dreams.compat.rei.display.BrewingBarrelDisplay;
import cc.thonly.reverie_dreams.compat.rei.display.DanmakuCraftingTableDisplay;
import cc.thonly.reverie_dreams.compat.rei.display.DanmakuShapeDrawDisplay;
import cc.thonly.reverie_dreams.compat.rei.display.GensokyoAltarRecipeDisplay;
import cc.thonly.reverie_dreams.compat.rei.display.KitchenDisplay;
import cc.thonly.reverie_dreams.compat.rei.display.StrengthTableDisplay;
import cc.thonly.reverie_dreams.recipe.RecipeManager;
import cc.thonly.reverie_dreams.recipe.entry.StrengthTableRecipe;

public class DisplayImpls {
    public static void register(IDisplayRegisterView view) {
        view.registerType(
                RecipeManager.DANMAKU,
                DanmakuCraftingTableDisplay::new
        );
        view.registerType(
                RecipeManager.DANMAKU_SHAPE_DRAW,
                DanmakuShapeDrawDisplay::new
        );
        view.registerType(
                RecipeManager.GENSOKYO_ALTAR,
                GensokyoAltarRecipeDisplay::new
        );
        view.register(
                StrengthTableRecipe.createRecipeList(),
                StrengthTableDisplay::new
        );
        view.registerType(
                RecipeManager.KITCHEN_TYPE,
                KitchenDisplay::new
        );
        view.registerType(
                RecipeManager.BREWING_BARREL,
                BrewingBarrelDisplay::new
        );
    }
}
