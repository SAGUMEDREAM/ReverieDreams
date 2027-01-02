package cc.thonly.reverie_dreams.compat.rei;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.compat.rei.display.BrewingBarrelDisplay;
import cc.thonly.reverie_dreams.compat.rei.display.DanmakuCraftingTableDisplay;
import cc.thonly.reverie_dreams.compat.rei.display.DanmakuShapeDrawDisplay;
import cc.thonly.reverie_dreams.compat.rei.display.GensokyoAltarRecipeDisplay;
import cc.thonly.reverie_dreams.compat.rei.display.KitchenDisplay;
import cc.thonly.reverie_dreams.compat.rei.display.StrengthTableDisplay;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;

public class REICategoryIdentifiers {
    public static final CategoryIdentifier<DanmakuCraftingTableDisplay> DANMAKU_CRAFTING_TABLE = CategoryIdentifier.of(ReverieDreams.id("danmaku_crafting_table"));
    public static final CategoryIdentifier<DanmakuShapeDrawDisplay> DANMAKU_SHAPE_DRAW = CategoryIdentifier.of(ReverieDreams.id("danmaku_shape_draw"));
    public static final CategoryIdentifier<GensokyoAltarRecipeDisplay> GENSOKYO_ALTAR = CategoryIdentifier.of(ReverieDreams.id("gensokyo_altar"));
    public static final CategoryIdentifier<StrengthTableDisplay> STRENGTH_TABLE = CategoryIdentifier.of(ReverieDreams.id("strength_table"));
    public static final CategoryIdentifier<KitchenDisplay> KITCHEN = CategoryIdentifier.of(ReverieDreams.id("kitchen"));
    public static final CategoryIdentifier<BrewingBarrelDisplay> BREWING_BARREL = CategoryIdentifier.of(ReverieDreams.id("brewing_barrel"));

}
