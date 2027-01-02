package cc.thonly.reverie_dreams.gui.block;

import cc.thonly.reverie_dreams.advancement.JourneyEvents;
import cc.thonly.reverie_dreams.recipe.view.StrengthTablePreview;
import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.block.entity.StrengthenTableBlockEntity;
import cc.thonly.reverie_dreams.gui.GuiCommon;
import cc.thonly.reverie_dreams.item.IngredientStack;
import cc.thonly.reverie_dreams.recipe.RecipeManager;
import cc.thonly.reverie_dreams.recipe.type.StrengthTableRecipeType;
import cc.thonly.reverie_dreams.recipe.type.StrengthTableRecipeType.Fee;
import cc.thonly.reverie_dreams.recipe.type.StrengthTableRecipeType.UpgradeStatus;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.util.advancements.SimpleTriggerFactory;
import cc.thonly.reverie_dreams.util.advancements.SimpleTriggerKeys;
import cc.thonly.reverie_dreams.util.sound.SoundEventPlayUtils;
import eu.pb4.sgui.api.elements.GuiElementBuilder;
import eu.pb4.sgui.api.gui.SimpleGui;
import lombok.Getter;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;


@Getter
public class StrengthTableGui extends SimpleGui implements GuiCommon {
    public static final String[][] GRID = new String[][]{
            {"X", "X", "I", "I", "X", "X", "I", "X", "X"}
    };
    private static final int RETURN_SLOT = 7;
    private static final int COST_SLOT = 8;
    StrengthenTableBlockEntity blockEntity;
    GuiElementBuilder output;

    public StrengthTableGui(ServerPlayer player, StrengthenTableBlockEntity blockEntity, boolean manipulatePlayerSlots) {
        super(MenuType.GENERIC_9x1, player, manipulatePlayerSlots);
        this.blockEntity = blockEntity;
        this.init();
    }

    public void init() {
        this.setTitle(
                Component.empty()
                        .append(Component.translatable("space.-8"))
                        .append(Component.literal("\ub004")
                                .withStyle(Style.EMPTY.withColor(ChatFormatting.WHITE)
                                        .withFont(new FontDescription.Resource(ReverieDreams.id("reverie_dreams")))))
                        .append(Component.translatable("space.-168"))
                        .append(Component.translatable(RDBlocks.STRENGTH_TABLE.asBlock().getDescriptionId()).withStyle(ChatFormatting.WHITE))
        );
        this.setSlot(2, new Slot(this.blockEntity.getInventory(), 0, 0, 0));
        this.setSlot(3, new Slot(this.blockEntity.getInventory(), 1, 0, 0));
        this.refreshOutput();
    }

    @Override
    public void onTick() {
        super.onTick();
        if (!this.hasTable()) {
            this.close();
            return;
        }
        this.refreshOutput();
    }

    private boolean hasTable() {
        if (this.blockEntity == null || this.blockEntity.getLevel() == null) return false;
        var level = this.blockEntity.getLevel();
        var pos = this.blockEntity.getBlockPos();
        return level.getBlockEntity(pos) == this.blockEntity
                && level.getBlockState(pos).is(RDBlocks.STRENGTH_TABLE.asBlock());
    }

    private void refreshOutput() {
        ItemStack mainStack = this.blockEntity.getInventory().getItem(0).copy();
        ItemStack offStack = this.blockEntity.getInventory().getItem(1).copy();
        var type = (StrengthTableRecipeType) RecipeManager.STRENGTH_TABLE;
        var upgrade = type.evaluateUpgrade(new IngredientStack(mainStack), new IngredientStack(offStack));
        boolean chinese = player.clientInformation().language().startsWith("zh");
        this.clearSlot(RETURN_SLOT);
        if (upgrade.status() == UpgradeStatus.READY) {
            ItemStack result = upgrade.output().getLazyStack().copy();
            boolean creative = player.isCreative();
            int cost = upgrade.cost(creative);
            int available = player.experienceLevel;
            boolean affordable = upgrade.canAfford(available, creative);
            Component price = Component.literal(creative
                    ? (chinese ? "创造模式免费" : "Free in Creative")
                    : (chinese ? "经验消耗：" + cost + " 级" : "Cost: " + cost + (cost == 1 ? " level" : " levels")))
                    .withStyle(affordable ? ChatFormatting.GREEN : ChatFormatting.RED);
            Component balance = Component.literal(chinese ? "当前等级：" + available : "Current level: " + available)
                    .withStyle(ChatFormatting.GRAY);
            var bottle = new GuiElementBuilder(Items.EXPERIENCE_BOTTLE)
                    .setCount(Math.max(1, cost)).setName(price).addLoreLine(balance);
            this.output = new GuiElementBuilder(result)
                    .setCallback((index, click, action, basedGui) -> this.clickOutput(mainStack, offStack));
            var operation = Component.literal(StrengthTablePreview.label(upgrade.fee(), chinese)).withStyle(ChatFormatting.GOLD);
            this.output.addLoreLine(operation);
            bottle.addLoreLine(operation);
            StrengthTablePreview.details(upgrade, mainStack, result, chinese).forEach(this.output::addLoreLine);
            if (!upgrade.returned().isEmpty()) {
                this.setSlot(RETURN_SLOT, new GuiElementBuilder(upgrade.returned().copy())
                        .addLoreLine(Component.literal(chinese ? "确认后一起返还" : "Returned on confirmation").withStyle(ChatFormatting.GREEN)));
            }
            this.output.addLoreLine(price).addLoreLine(balance);
            if (affordable) {
                this.output.addLoreLine(Component.literal(chinese ? "点击确认" : "Click to confirm"));
            } else {
                int missing = cost - available;
                Component warning = Component.literal(chinese ? "还需要 " + missing + " 级经验"
                        : "Need " + missing + (missing == 1 ? " more level" : " more levels")).withStyle(ChatFormatting.RED);
                this.output.addLoreLine(warning);
                bottle.addLoreLine(warning);
            }
            this.setSlot(COST_SLOT, bottle);
        } else {
            this.clearSlot(COST_SLOT);
            this.output = new GuiElementBuilder(upgrade.status() == UpgradeStatus.INVALID ? Items.BARRIER : Items.PAPER)
                    .setName(switch (upgrade.status()) {
                        case MISSING_SUBJECT -> Component.literal(chinese ? "放入弹幕、武器或绑定工具" : "Insert danmaku, a weapon or a bound tool");
                        case MISSING_MATERIAL -> Component.literal(chinese ? "放入强化或维护材料" : "Add upgrade or maintenance material");
                        case NO_CHANGE -> Component.literal(chinese ? "没有变化，无需消耗" : "No change needed");
                        case NEEDS_MATERIAL -> Component.literal(chinese ? "请按下方提示放入对应材料和数量" : "Check required material and amount below");
                        case LEGACY -> Component.literal(chinese ? "旧版强化，请先用弹幕核心重置" : "Reset legacy stats with a Danmaku Core first");
                        case INVALID -> Component.translatableWithFallback("gui.reverie_dreams.strength.invalid", "These items cannot be combined");
                        case LIMIT -> Component.translatableWithFallback("gui.reverie_dreams.strength.limit", "This upgrade exceeds the limit");
                        case READY -> throw new IllegalStateException("Upgrade has a result");
                    })
                    .setCallback(() -> SoundEventPlayUtils.playUISound(this.player, 1.0f, 1.0f));
            if (upgrade.status() == UpgradeStatus.MISSING_MATERIAL || upgrade.status() == UpgradeStatus.INVALID
                    || upgrade.status() == UpgradeStatus.NEEDS_MATERIAL) {
                StrengthTablePreview.hints(this.output::addLoreLine, mainStack, chinese);
            }
        }
        this.setSlot(6, this.output);
    }

    private void clickOutput(ItemStack previewSubject, ItemStack previewMaterial) {
        if (!this.hasTable() || player.isSpectator()) {
            return;
        }
        SimpleContainer inventory = this.blockEntity.getInventory();
        ItemStack subject = inventory.getItem(0);
        ItemStack material = inventory.getItem(1);
        // A second viewer may have replaced the inputs since this preview was sent.
        if (!ItemStack.matches(subject, previewSubject) || !ItemStack.matches(material, previewMaterial)) {
            this.refreshOutput();
            return;
        }
        var type = (StrengthTableRecipeType) RecipeManager.STRENGTH_TABLE;
        var upgrade = type.evaluateUpgrade(new IngredientStack(subject), new IngredientStack(material));
        if (upgrade.status() != UpgradeStatus.READY) {
            this.refreshOutput();
            return;
        }
        ItemStack result = upgrade.output().build();
        if (result.isEmpty() || !upgrade.consume(subject, material, player.experienceLevel,
                player.isCreative(), player::giveExperienceLevels)) {
            this.refreshOutput();
            return;
        }
        if (upgrade.fee() == Fee.UNBIND) {
            material.hurtAndBreak(1, player.level(), player, ignored -> {});
        }
        inventory.setChanged();
        this.blockEntity.setChanged();
        ItemStack upgraded = result.copy();
        player.getInventory().placeItemBackInInventory(result);
        for (var returned : upgrade.returns()) {
            player.getInventory().placeItemBackInInventory(returned.copy());
        }
        this.refreshOutput();
        switch (upgrade.fee()) {
            case SPEED, COUNT, DAMAGE, RAPID, PRECISION, TEMPLATE, BIND -> SimpleTriggerFactory.create(SimpleTriggerKeys.DANMAKU_UPGRADE).trigger(player);
            default -> { }
        }
        JourneyEvents.upgraded(player, upgrade.fee(), upgraded);
        SoundEventPlayUtils.playUISound(player, SoundEvents.ANVIL_USE, 1.0f, 1.0f);
    }

    @Override
    public void onOpen() {
        super.onOpen();
    }

    @Override
    public void onPlayerClose(boolean success) {
        super.onPlayerClose(success);
        this.blockEntity.setChanged();
    }
}
