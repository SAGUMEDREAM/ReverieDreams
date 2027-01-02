package cc.thonly.reverie_dreams.gui.block;

import cc.thonly.reverie_dreams.advancement.JourneyEvents;
import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.block.cooking.AbstractKitchenwareBlock;
import cc.thonly.reverie_dreams.block.entity.KitchenSupplies;
import cc.thonly.reverie_dreams.block.entity.KitchenwareBlockEntity;
import cc.thonly.reverie_dreams.gui.GuiCommon;
import cc.thonly.reverie_dreams.recipe.BaseRecipe;
import cc.thonly.reverie_dreams.recipe.BaseRecipeType;
import cc.thonly.reverie_dreams.recipe.RecipeManager;
import cc.thonly.reverie_dreams.recipe.entry.KitchenRecipe;
import cc.thonly.reverie_dreams.recipe.type.KitchenRecipeType;
import cc.thonly.reverie_dreams.registry.content.FoodProperties;
import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import cc.thonly.reverie_dreams.registry.content.item.RDGuiPlaceholderItems;
import cc.thonly.reverie_dreams.util.WeakHashSet;
import cc.thonly.reverie_dreams.util.advancements.SimpleTriggerFactory;
import cc.thonly.reverie_dreams.util.advancements.SimpleTriggerKeys;
import cc.thonly.reverie_dreams.util.item.ItemUtils;
import cc.thonly.reverie_dreams.util.sound.SoundEventPlayUtils;
import eu.pb4.sgui.api.elements.GuiElementBuilder;
import eu.pb4.sgui.api.gui.SimpleGui;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class KitchenBlockGui<R extends BaseRecipe> extends SimpleGui implements GuiCommon {
    public static final String[][] GRID = new String[][]{
            {"X", "Z", "Z", "Z", "Z", "Z", "Z", "Z", "X"},
            {"X", "Z", "Z", "Z", "Z", "Z", "Z", "Z", "X"},
            {"X", "Z", "Z", "Z", "Z", "Z", "Z", "Z", "X"},
            {"X", "P", "X", "X", "X", "X", "X", "N", "X"},
            {"X", "Q", "W", "E", "R", "T", "X", "O", "X"},
            {"X", "X", "X", "X", "X", "X", "X", "X", "X"},
    };
    public static final Map<String, Integer> CHAR2INDEX = Map.of(
            "Q", 0,
            "W", 1,
            "E", 2,
            "R", 3,
            "T", 4,
            "O", 5
    );
    private static final int PREVIOUS_SLOT = 28;
    private static final int STATUS_SLOT = 31;
    private static final int NEXT_SLOT = 34;

    private final Block block;
    private final KitchenwareBlockEntity blockEntity;
    private final KitchenRecipeType.TypeInstance recipeType;
    private final List<Integer> displayIndexes = new ArrayList<>();
    private int page = 0;
    private int maxPage = 0;

    public KitchenBlockGui(Block block, KitchenwareBlockEntity blockEntity, ServerPlayer player) {
        super(MenuType.GENERIC_9x6, player, false);
        this.block = block;
        this.blockEntity = blockEntity;
        this.recipeType = blockEntity.getTypeInstance();
        this.init();
    }

    @Override
    public void init() {
        Set<KitchenBlockGui<?>> session = KitchenwareBlockEntity.SESSIONS.computeIfAbsent(this.blockEntity.getUuid(), (map) -> new WeakHashSet<>());
        session.add(this);
        this.displayIndexes.clear();
        this.setTitle(
                Component.empty()
                        .append(Component.translatable("space.-8"))
                        .append(Component.literal("\ub003")
                                .withStyle(Style.EMPTY.withColor(ChatFormatting.WHITE)
                                        .withFont(new FontDescription.Resource(ReverieDreams.id("reverie_dreams")))))
                        .append(Component.translatable("space.-168"))
                        .append(Component.translatable(this.block.getDescriptionId()).withStyle(ChatFormatting.WHITE))
        );
        for (int row = 0; row < GRID.length; row++) {
            for (int col = 0; col < GRID[row].length; col++) {
                String posChar = GRID[row][col];
                int index = row * 9 + col;

                switch (posChar) {
                    case "X" -> this.setSlot(index, new GuiElementBuilder(Items.AIR));
                    case "N", "P" -> { }
                    case "Z" -> this.displayIndexes.add(index);
                    case "O" -> this.setSlot(index, new Slot(this.blockEntity.getInventory(),
                            KitchenwareBlockEntity.OUTPUT_SLOT, 0, 0) {
                        @Override
                        public boolean mayPlace(ItemStack stack) {
                            return false;
                        }
                    });
                    default -> {
                        Integer invIndex = CHAR2INDEX.get(posChar);
                        if (invIndex != null) {
                            this.setSlot(index, new Slot(this.blockEntity.getInventory(), invIndex, 0, 0));
                        }
                    }
                }
            }
        }
    }

    private void handleCrafting(KitchenRecipe recipe) {
        if (!this.blockEntity.acceptsQuestCooking()) {
            this.player.sendSystemMessage(Component.literal("上一批料理正在登记，请稍后再试。"));
            return;
        }
        ItemStack output = this.blockEntity.startCooking(recipe, false, this.player);
        if (output.isEmpty()) {
            this.onTick();
            return;
        }
        this.blockEntity.setQuestCooker(this.player.getUUID());
        SoundEventPlayUtils.playUISound(this.player, 1.0f, 1.0f);
        // A first dish can also satisfy a child criterion in the same interaction.
        SimpleTriggerFactory.create(SimpleTriggerKeys.KITCHEN_COOKING).trigger(this.player);
        if (!output.is(RDCuisineItems.DARK_CUISINE.asItem())) {
            JourneyEvents.cook(this.player, new ItemStack(this.blockEntity.getBlockState().getBlock()), output);
        }
        if (output.is(RDCuisineItems.DARK_CUISINE.asItem())) {
            SimpleTriggerFactory.create(SimpleTriggerKeys.KITCHEN_DARK_CUISINE).trigger(this.player);
        } else if (FoodProperties.get(output).size() >= 5) {
            SimpleTriggerFactory.create(SimpleTriggerKeys.KITCHEN_COOKING_AMOUNT_OF_5_TAG).trigger(this.player);
        }
        Set<KitchenBlockGui<?>> session = KitchenwareBlockEntity.SESSIONS.computeIfAbsent(this.blockEntity.getUuid(), (map) -> new WeakHashSet<>());
        for (KitchenBlockGui<?> gui : session) {
            if (gui.isOpen()) {
                gui.close();
            }
        }
        session.clear();
        this.close();
    }

    @Override
    public void onTick() {
        super.onTick();
        if (!this.canUseKitchen()) {
            this.close();
            return;
        }

        var supplies = new KitchenSupplies(this.blockEntity, this.player);
        List<KitchenSupplies.Dish> matches = this.getRecipeTypeInstance().getRecipeView(this.recipeType).values().stream()
                .map(supplies::preview)
                .flatMap(Optional::stream)
                .sorted(Comparator.comparing(dish -> dish.recipe().getId()))
                .toList();
        int recipesPerPage = this.displayIndexes.size();
        this.maxPage = Math.max(0, (matches.size() - 1) / recipesPerPage);
        this.page = Math.min(this.page, this.maxPage);
        int start = this.page * recipesPerPage;
        var pageRecipes = matches.subList(start, Math.min(matches.size(), start + recipesPerPage));

        for (int index = 0; index < recipesPerPage; index++) {
            int slot = this.displayIndexes.get(index);
            if (index >= pageRecipes.size()) {
                this.clearSlot(slot);
                continue;
            }
            var dish = pageRecipes.get(index);
            KitchenRecipe recipe = dish.recipe();
            ItemStack preview = ItemUtils.buildFoodTags(recipe, recipe.getOutput(), dish.inputs()).build();
            GuiElementBuilder builder = new GuiElementBuilder(preview)
                    .addLoreLine(Component.translatableWithFallback("gui.reverie_dreams.kitchen.start", "Click to start cooking"))
                    .addLoreLine(Component.translatableWithFallback("gui.reverie_dreams.kitchen.consume", "Uses one item from each occupied ingredient slot"))
                    .setCallback((slotIndex, clickType, input, slotBasedGui) -> this.startCooking(recipe));
            for (ItemStack item : dish.fromCounters()) {
                builder.addLoreLine(Component.translatable("block.reverie_dreams.connected_counter")
                        .append(" · ").append(item.getHoverName()).append(" ×" + item.getCount()));
            }
            this.setSlot(slot, builder);
        }

        var status = new GuiElementBuilder(matches.isEmpty() ? Items.PAPER : Items.BOOK)
                .setName(matches.isEmpty()
                        ? Component.translatableWithFallback("gui.reverie_dreams.kitchen.no_matches", "No dishes match these ingredients")
                        : Component.translatableWithFallback("gui.reverie_dreams.kitchen.page", "Dishes %s/%s · %s available",
                                this.page + 1, this.maxPage + 1, matches.size()))
                .addLoreLine(Component.translatableWithFallback("gui.reverie_dreams.kitchen.help",
                        "Place ingredients below and select a dish above"))
                .setCallback(() -> SoundEventPlayUtils.playUISound(this.player, 1.0f, 1.0f));
        if (supplies.counterCount() > 0) {
            status.addLoreLine(Component.translatable("block.reverie_dreams.connected_counter")
                    .append(" ×" + supplies.counterCount()).withStyle(ChatFormatting.GREEN));
        }
        this.setSlot(STATUS_SLOT, status);
        this.setPageControl(PREVIOUS_SLOT, -1);
        this.setPageControl(NEXT_SLOT, 1);
    }

    private boolean canUseKitchen() {
        var level = this.blockEntity.getLevel();
        return level != null && level.getBlockEntity(this.blockEntity.getBlockPos()) == this.blockEntity
                && level.getBlockState(this.blockEntity.getBlockPos()).getBlock() instanceof AbstractKitchenwareBlock
                && (this.blockEntity.getPreOutput() == null || this.blockEntity.getPreOutput().isEmpty());
    }

    private void setPageControl(int slot, int step) {
        if (this.page + step < 0 || this.page + step > this.maxPage) {
            this.clearSlot(slot);
            return;
        }
        var item = step < 0 ? RDGuiPlaceholderItems.PREV.value() : RDGuiPlaceholderItems.NEXT.value();
        this.setSlot(slot, new GuiElementBuilder(item).setCallback((index, click, action, gui) -> {
            this.page += step;
            SoundEventPlayUtils.playUISound(this.player, 1.0f, 1.0f);
            this.onTick();
        }));
    }

    private void startCooking(KitchenRecipe selected) {
        if (!this.canUseKitchen()) {
            this.close();
            return;
        }
        KitchenRecipe recipe = this.getRecipeTypeInstance().getRecipeView(this.recipeType).get(selected.getId());
        if (recipe == null) {
            this.onTick();
            return;
        }
        this.handleCrafting(recipe);
    }

    public KitchenRecipeType getRecipeTypeInstance() {
        BaseRecipeType<KitchenRecipe> recipeType = RecipeManager.KITCHEN_TYPE;
        return (KitchenRecipeType) recipeType;
    }

    @Override
    public void onPlayerClose(boolean success) {
        super.onPlayerClose(success);
        this.blockEntity.setChanged();
    }

}
