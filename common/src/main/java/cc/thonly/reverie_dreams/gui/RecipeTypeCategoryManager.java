package cc.thonly.reverie_dreams.gui;

import cc.thonly.reverie_dreams.recipe.view.StrengthTablePreview;
import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.data.danmaku.DanmakuType;
import cc.thonly.reverie_dreams.gui.recipe.GuiOpeningPrevCallback;
import cc.thonly.reverie_dreams.gui.recipe.RecipeTypeGetter;
import cc.thonly.reverie_dreams.gui.recipe.RecipeTypeGuiInfo;
import cc.thonly.reverie_dreams.gui.recipe.display.BrewingBlockDisplayView;
import cc.thonly.reverie_dreams.gui.recipe.display.DanmakuShapeDisplayView;
import cc.thonly.reverie_dreams.gui.recipe.display.DanmakuTableDisplayView;
import cc.thonly.reverie_dreams.gui.recipe.display.DisplayView;
import cc.thonly.reverie_dreams.gui.recipe.display.GensokyoAltarDisplayView;
import cc.thonly.reverie_dreams.gui.recipe.display.KitchenBlockDisplayView;
import cc.thonly.reverie_dreams.gui.recipe.display.StrengthTableDisplayView;
import cc.thonly.reverie_dreams.item.IngredientStack;
import cc.thonly.reverie_dreams.recipe.BaseRecipe;
import cc.thonly.reverie_dreams.recipe.BaseRecipeType;
import cc.thonly.reverie_dreams.recipe.entry.BrewingBarrelRecipe;
import cc.thonly.reverie_dreams.recipe.entry.DanmakuRecipe;
import cc.thonly.reverie_dreams.recipe.entry.DanmakuShapeDrawRecipe;
import cc.thonly.reverie_dreams.recipe.entry.GensokyoAltarRecipe;
import cc.thonly.reverie_dreams.recipe.entry.KitchenRecipe;
import cc.thonly.reverie_dreams.recipe.entry.StrengthTableRecipe;
import cc.thonly.reverie_dreams.recipe.type.BrewingBarrelRecipeType;
import cc.thonly.reverie_dreams.recipe.type.DanmakuRecipeType;
import cc.thonly.reverie_dreams.recipe.type.DanmakuShapeDrawRecipeType;
import cc.thonly.reverie_dreams.recipe.type.GensokyoAltarRecipeType;
import cc.thonly.reverie_dreams.recipe.type.KitchenRecipeType;
import cc.thonly.reverie_dreams.recipe.type.StrengthTableRecipeType;
import cc.thonly.reverie_dreams.recipe.view.RecipeKeyEntry;
import cc.thonly.reverie_dreams.registry.content.block.RDKitchenBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.danmaku.DanmakuTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.util.item.GuiElementBuilderSetter;
import cc.thonly.reverie_dreams.util.sound.SoundEventPlayUtils;
import eu.pb4.sgui.api.elements.GuiElementBuilder;
import eu.pb4.sgui.api.gui.SimpleGui;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStackTemplate;

import java.util.LinkedList;
import java.util.List;
import java.util.Map;

@Slf4j
@SuppressWarnings("unchecked")
public class RecipeTypeCategoryManager {
    public static final Map<Identifier, RecipeTypeGuiInfo<? extends BasePageGui>> REGISTRIES = new Object2ObjectOpenHashMap<>();
    public static final List<RecipeTypeGuiInfo<? extends BasePageGui>> CATEGORY_ENTRIES = new LinkedList<>();

    public static final Identifier DANMAKU_TABLE_ICON = ReverieDreams.id("recipe/danmaku_table");
    public static final Identifier DANMAKU_SHAPE_ICON = ReverieDreams.id("recipe/danmaku_shape");
    public static final Identifier GENSOKYO_ALTAR_ICON = ReverieDreams.id("recipe/gensokyo_altar");
    public static final Identifier STRENGTH_TABLE_ICON = ReverieDreams.id("recipe/strength_table");
    public static final Identifier KITCHEN_ICON = ReverieDreams.id("recipe/kitchen");
    public static final Identifier BREWING_ICON = ReverieDreams.id("recipe/brewing");

    public static void addCategoryType(RecipeTypeGuiInfo<? extends BasePageGui> type) {
        CATEGORY_ENTRIES.add(type);
        REGISTRIES.put(type.getId(), type);
    }

    public static void open(Identifier categoryRecipeTypeId, ServerPlayer player, GuiOpeningPrevCallback prevGuiCallback) {
        player.closeContainer();
        RecipeTypeGuiInfo<BasePageGui> category = getCategory(categoryRecipeTypeId);
        if (category != null) {
            category.create(player, prevGuiCallback);
        }
    }

    public static void open(Identifier categoryRecipeTypeId, Identifier recipeId, ServerPlayer player, GuiOpeningPrevCallback prevGuiCallback) {
        player.closeContainer();
        RecipeTypeGuiInfo<BasePageGui> category = getCategory(categoryRecipeTypeId);
        if (category != null) {
            RecipeTypeGetter registryGetter = category.getRegistryGetter();
            BaseRecipeType<?> baseRecipeType = registryGetter.get();
            BaseRecipe recipe = baseRecipeType.getRecipeById(recipeId);
            if (recipe == null) {
                return;
            }
            RecipeKeyEntry<?> key2ValueEntry = new RecipeKeyEntry<>(recipe.getId(), recipe);
            Class<? extends DisplayView> viewClazz = category.getViewClazz();
            try {
                SimpleGui recipeView = DisplayView.create((Class<? extends SimpleGui>) viewClazz, player, key2ValueEntry, prevGuiCallback);
                if (recipeView != null) {
                    recipeView.open();
                }
            } catch (Exception e) {
                log.error("Can't create view type instance", e);
            }
        }
    }

    @SuppressWarnings("unchecked")
    public static <T extends BasePageGui> RecipeTypeGuiInfo<T> getCategory(Identifier categoryRecipeTypeId) {
        return (RecipeTypeGuiInfo<T>) REGISTRIES.get(categoryRecipeTypeId);
    }

    @SuppressWarnings("unchecked")
    public static void registerCategories() {
        ReverieDreams.COMMON_LATE_INIT.add(() -> {
            addCategoryType(new RecipeTypeGuiInfo<>(new ItemStackTemplate(RDItems.POWER.asItem()), DANMAKU_TABLE_ICON, BasePageGui.class,
                    DanmakuTableDisplayView.class,
                    DanmakuRecipeType::getInstance,
                    ((gui, slotIndex) -> {
                        RecipeKeyEntry<DanmakuRecipe> key2ValueEntry = (RecipeKeyEntry<DanmakuRecipe>) gui.getEntries().get(slotIndex + gui.getPage() * BasePageGui.PER_PAGE_SIZE);
                        GuiElementBuilder icon = new GuiElementBuilder()
                                .setItem(key2ValueEntry.getValue().getOutput().getItem())
                                .setItemName(key2ValueEntry.getValue().getOutput().build().getHoverName())
                                .setCallback((slot, click, action, basedGui) -> {
                                    gui.close();
                                    SoundEventPlayUtils.playUISound(gui.getPlayer(), 1.0f, 1.0f);
                                    SimpleGui view = new DanmakuTableDisplayView(gui.getPlayer(), key2ValueEntry, () -> new BasePageGui(gui.getPlayer(), gui.getRecipeGuiInfo(), gui.getRecipeTypeInfo(), gui.getPrevGuiCallback()));
                                    view.open();
                                });
                        GuiElementBuilderSetter.setter(icon, key2ValueEntry.getValue().getOutput().build());
                        gui.setSlot(gui.getGridSlot(slotIndex), icon);
                    })
            ));
            addCategoryType(new RecipeTypeGuiInfo<>(new ItemStackTemplate(RDItems.DANMAKU_SHAPE_CREATOR.asItem()), DANMAKU_SHAPE_ICON, BasePageGui.class,
                    DanmakuShapeDisplayView.class,
                    DanmakuShapeDrawRecipeType::getInstance,
                    ((gui, slotIndex) -> {
                        RecipeKeyEntry<DanmakuShapeDrawRecipe> key2ValueEntry = (RecipeKeyEntry<DanmakuShapeDrawRecipe>) gui.getEntries().get(slotIndex + gui.getPage() * BasePageGui.PER_PAGE_SIZE);
                        GuiElementBuilder icon = new GuiElementBuilder()
                                .setItem(key2ValueEntry.getValue().getOutput().getItem())
                                .setItemName(key2ValueEntry.getValue().getOutput().build().getHoverName())
                                .setCallback((slot, click, action, basedGui) -> {
                                    gui.close();
                                    SoundEventPlayUtils.playUISound(gui.getPlayer(), 1.0f, 1.0f);
                                    SimpleGui view = new DanmakuShapeDisplayView(gui.getPlayer(), key2ValueEntry, () -> new BasePageGui(gui.getPlayer(), gui.getRecipeGuiInfo(), gui.getRecipeTypeInfo(), gui.getPrevGuiCallback()));
                                    view.open();
                                });
                        GuiElementBuilderSetter.setter(icon, key2ValueEntry.getValue().getOutput().build());
                        gui.setSlot(gui.getGridSlot(slotIndex), icon);
                    })
            ));
            addCategoryType(new RecipeTypeGuiInfo<>(new ItemStackTemplate(RDBlocks.GENSOKYO_ALTAR.asItem()), GENSOKYO_ALTAR_ICON, BasePageGui.class,
                    GensokyoAltarDisplayView.class,
                    GensokyoAltarRecipeType::getInstance,
                    ((gui, slotIndex) -> {
                        RecipeKeyEntry<GensokyoAltarRecipe> key2ValueEntry = (RecipeKeyEntry<GensokyoAltarRecipe>) gui.getEntries().get(slotIndex + gui.getPage() * BasePageGui.PER_PAGE_SIZE);
                        GuiElementBuilder icon = new GuiElementBuilder()
                                .setItem(key2ValueEntry.getValue().getOutput().getItem())
                                .setItemName(key2ValueEntry.getValue().getOutput().build().getHoverName())
                                .setCallback((slot, click, action, basedGui) -> {
                                    gui.close();
                                    SoundEventPlayUtils.playUISound(gui.getPlayer(), 1.0f, 1.0f);
                                    SimpleGui view = new GensokyoAltarDisplayView(gui.getPlayer(), key2ValueEntry, () -> new BasePageGui(gui.getPlayer(), gui.getRecipeGuiInfo(), gui.getRecipeTypeInfo(), gui.getPrevGuiCallback()));
                                    view.open();
                                });
                        GuiElementBuilderSetter.setter(icon, key2ValueEntry.getValue().getOutput().build());
                        gui.setSlot(gui.getGridSlot(slotIndex), icon);
                    })
            ));
            addCategoryType(new RecipeTypeGuiInfo<>(new ItemStackTemplate(RDBlocks.STRENGTH_TABLE.asItem()), STRENGTH_TABLE_ICON, BasePageGui.class,
                    StrengthTableDisplayView.class,
                    StrengthTableRecipeType::getInstance,
                    ((gui, slotIndex) -> {
                        RecipeKeyEntry<StrengthTableRecipe> key2ValueEntry = (RecipeKeyEntry<StrengthTableRecipe>) gui.getEntries().get(slotIndex + gui.getPage() * BasePageGui.PER_PAGE_SIZE);
                        StrengthTableRecipe recipe = key2ValueEntry.value;
                        IngredientStack output = recipe.getOutput();
                        DanmakuType type = DanmakuTypes.fromItem(output.build());
                        if (type != null && type.isDeleteFromList()) {
                            return;
                        }
                        GuiElementBuilder icon = new GuiElementBuilder()
                                .setItem(recipe.getOutput().getItem())
                                .setItemName(recipe.getOutput().build().getHoverName())
                                .setCallback((slot, click, action, basedGui) -> {
                                    gui.close();
                                    SoundEventPlayUtils.playUISound(gui.getPlayer(), 1.0f, 1.0f);
                                    SimpleGui view = new StrengthTableDisplayView(gui.getPlayer(), key2ValueEntry, () -> new BasePageGui(gui.getPlayer(), gui.getRecipeGuiInfo(), gui.getRecipeTypeInfo(), gui.getPrevGuiCallback()));
                                    view.open();
                                });
                        var preview = StrengthTablePreview.of(recipe, gui.getPlayer().clientInformation().language().startsWith("zh"));
                        if (!preview.costIcon().isEmpty()) icon.addLoreLine(preview.costIcon().getHoverName());
                        GuiElementBuilderSetter.setter(icon, recipe.getOutput().build());
                        gui.setSlot(gui.getGridSlot(slotIndex), icon);
                    })
            ));
            addCategoryType(new RecipeTypeGuiInfo<>(new ItemStackTemplate(RDKitchenBlocks.COOKING_POT.asItem()), KITCHEN_ICON, BasePageGui.class,
                    KitchenBlockDisplayView.class,
                    KitchenRecipeType::getInstance,
                    ((gui, slotIndex) -> {
                        RecipeKeyEntry<KitchenRecipe> key2ValueEntry = (RecipeKeyEntry<KitchenRecipe>) gui.getEntries().get(slotIndex + gui.getPage() * BasePageGui.PER_PAGE_SIZE);
                        GuiElementBuilder icon = new GuiElementBuilder()
                                .setItem(key2ValueEntry.getValue().getOutput().getItem())
                                .setItemName(key2ValueEntry.getValue().getOutput().build().getHoverName())
                                .setCallback((slot, click, action, basedGui) -> {
                                    gui.close();
                                    SoundEventPlayUtils.playUISound(gui.getPlayer(), 1.0f, 1.0f);
                                    SimpleGui view = new KitchenBlockDisplayView(gui.getPlayer(), key2ValueEntry, () -> new BasePageGui(gui.getPlayer(), gui.getRecipeGuiInfo(), gui.getRecipeTypeInfo(), gui.getPrevGuiCallback()));
                                    view.open();
                                });
                        GuiElementBuilderSetter.setter(icon, key2ValueEntry.getValue().getOutput().build());
                        gui.setSlot(gui.getGridSlot(slotIndex), icon);
                    })
            ));
            addCategoryType(new RecipeTypeGuiInfo<>(new ItemStackTemplate(RDBlocks.BREWING_BARREL.asItem()), BREWING_ICON, BasePageGui.class,
                    BrewingBlockDisplayView.class,
                    BrewingBarrelRecipeType::getInstance,
                    ((gui, slotIndex) -> {
                        RecipeKeyEntry<BrewingBarrelRecipe> key2ValueEntry = (RecipeKeyEntry<BrewingBarrelRecipe>) gui.getEntries().get(slotIndex + gui.getPage() * BasePageGui.PER_PAGE_SIZE);
                        GuiElementBuilder icon = new GuiElementBuilder()
                                .setItem(key2ValueEntry.getValue().getOutput().getItem())
                                .setItemName(key2ValueEntry.getValue().getOutput().build().getHoverName())
                                .setCallback((slot, click, action, basedGui) -> {
                                    gui.close();
                                    SoundEventPlayUtils.playUISound(gui.getPlayer(), 1.0f, 1.0f);
                                    SimpleGui view = new BrewingBlockDisplayView(gui.getPlayer(), key2ValueEntry, () -> new BasePageGui(gui.getPlayer(), gui.getRecipeGuiInfo(), gui.getRecipeTypeInfo(), gui.getPrevGuiCallback()));
                                    view.open();
                                });
                        GuiElementBuilderSetter.setter(icon, key2ValueEntry.getValue().getOutput().build());
                        gui.setSlot(gui.getGridSlot(slotIndex), icon);
                    })
            ));
        });
    }
}
