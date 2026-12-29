package cc.thonly.reverie_dreams.recipe.view;

import cc.thonly.reverie_dreams.api.proxy.SafeClientAccess;
import cc.thonly.reverie_dreams.component.DanmakuProperties;
import cc.thonly.reverie_dreams.item.danmaku.DanmakuItem;
import cc.thonly.reverie_dreams.item.danmaku.BoundDanmaku;
import cc.thonly.reverie_dreams.item.weapon.WeaponMaintenance;
import cc.thonly.reverie_dreams.recipe.entry.StrengthTableRecipe;
import cc.thonly.reverie_dreams.recipe.type.StrengthTableRecipeType;
import cc.thonly.reverie_dreams.recipe.type.StrengthTableRecipeType.Fee;
import cc.thonly.reverie_dreams.recipe.type.StrengthTableRecipeType.Upgrade;
import cc.thonly.reverie_dreams.registry.content.component.RDDataComponentTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** The cost icon is informational. Neither inputs nor searchable outputs receive display-only components. */
public record StrengthTablePreview(ItemStack costIcon, ItemStack returned) {
    public static StrengthTablePreview of(StrengthTableRecipe recipe) {
        return of(recipe, SafeClientAccess.safeClientAccess().usesChinese());
    }

    public static StrengthTablePreview of(StrengthTableRecipe recipe, boolean zh) {
        var upgrade = StrengthTableRecipeType.getInstance().evaluateUpgrade(recipe.getMainItem(), recipe.getOffItem());
        if (upgrade.fee() == Fee.NONE) return new StrengthTablePreview(ItemStack.EMPTY, ItemStack.EMPTY);
        int cost = upgrade.fee().cost(false);
        var icon = new ItemStack(Items.EXPERIENCE_BOTTLE, cost);
        icon.set(DataComponents.CUSTOM_NAME, Component.literal(label(upgrade.fee(), zh)).withStyle(ChatFormatting.GOLD));
        var lore = new ArrayList<Component>();
        lore.add(Component.literal(zh ? "消耗 " + cost + " 级经验" : cost + (cost == 1 ? " level" : " levels"))
                .withStyle(ChatFormatting.GREEN));
        lore.addAll(details(upgrade, recipe.getMainItem().build(), recipe.getOutput().build(), zh));
        icon.set(DataComponents.LORE, new ItemLore(lore));
        return new StrengthTablePreview(icon, upgrade.returned());
    }

    public static String label(Fee fee, boolean zh) {
        return switch (fee) {
            case REPAIR -> zh ? "修复武器" : "Repair weapon";
            case REFILL -> zh ? "补充弹幕 15%" : "Refill 15%";
            case REFILL_FULL -> zh ? "补满弹幕" : "Full refill";
            case RESET -> zh ? "重置强化并补满" : "Reset stats and refill";
            case CLEAR_TEMPLATE -> zh ? "清除轨迹模板和参数" : "Clear trajectory template and settings";
            case UNBIND -> zh ? "解绑弹幕" : "Detach ammo";
            case BIND -> zh ? "绑定弹幕" : "Bind danmaku";
            case SPEED -> zh ? "强化速度" : "Increase speed";
            case COUNT -> zh ? "强化数量" : "Increase count";
            case DAMAGE -> zh ? "强化伤害" : "Increase damage";
            case TEMPLATE -> zh ? "应用轨迹模板" : "Apply trajectory";
            case NONE -> zh ? "强化台" : "Strength table";
        };
    }

    public static void hints(Consumer<Component> lines, ItemStack subject, boolean zh) {
        boolean bound = subject.has(RDDataComponentTypes.BOUND_DANMAKU.value());
        if (bound || subject.getItem() instanceof DanmakuItem) {
            var ammo = bound ? subject.get(RDDataComponentTypes.BOUND_DANMAKU.value()).create() : subject;
            var properties = ammo.get(RDDataComponentTypes.DANMAKU_PROPERTIES.value());
            if (properties != null && !properties.infinite()) {
                lines.accept(Component.literal(zh ? "P 点补充 15% 弹幕，P 点块补满" : "Power restores 15% ammo, a Power Block refills it"));
            }
            if (bound) {
                lines.accept(Component.literal(zh ? "剪刀解绑并返还弹幕" : "Shears detach and return the ammo"));
            } else {
                lines.accept(Component.literal(zh ? "弹幕核心重置强化并补满，牛奶桶清除轨迹" : "Core resets stats and refills, milk clears the trajectory"));
            }
        }
        if (!bound && !(subject.getItem() instanceof DanmakuItem) && subject.getMaxStackSize() == 1 && BoundDanmaku.isWeaponOrTool(subject)) {
            lines.accept(Component.literal(zh ? "可绑定的武器或工具 + 弹幕" : "Eligible weapon or tool + danmaku"));
        }
        if (WeaponMaintenance.canRepair(subject.getItem())) {
            var line = Component.literal(zh ? "武器修复 25%  " : "Repair weapon 25%  ");
            var materials = WeaponMaintenance.materials(subject).limit(4).toList();
            materials.stream().limit(3).forEach(item -> line.append(item.getDefaultInstance().getHoverName()).append(" "));
            if (materials.size() > 3) line.append("…");
            lines.accept(line);
        }
    }

    public static List<Component> details(Upgrade upgrade, ItemStack before, ItemStack after, boolean zh) {
        var lines = new ArrayList<Component>();
        if (upgrade.fee() == Fee.UNBIND) {
            lines.add(Component.literal(zh ? "剪刀消耗 1 点耐久" : "Uses 1 shears durability"));
        } else if (upgrade.fee() == Fee.RESET) {
            lines.add(Component.literal(zh ? "重置伤害、速度和数量，保留轨迹" : "Reset damage, speed and count. Keep trajectory."));
        }
        if (!upgrade.returned().isEmpty()) {
            lines.add(Component.literal(zh ? "返还 " : "Returns ").append(upgrade.returned().getHoverName()));
        }
        var binding = RDDataComponentTypes.BOUND_DANMAKU.value();
        if ((upgrade.fee() == Fee.REFILL || upgrade.fee() == Fee.REFILL_FULL) && before.has(binding)) {
            before = before.get(binding).create();
            after = after.get(binding).create();
        }
        if (before.getDamageValue() != after.getDamageValue()) {
            int max = after.getMaxDamage();
            lines.add(Component.literal((max - before.getDamageValue()) + " → " + (max - after.getDamageValue()) + "/" + max));
        }
        addChanges(lines, before, after);
        return lines;
    }

    private static void addChanges(List<Component> lines, ItemStack mainStack, ItemStack result) {
        var type = RDDataComponentTypes.DANMAKU_PROPERTIES.value();
        var before = mainStack.getOrDefault(type, DanmakuProperties.ofDefault());
        var after = result.getOrDefault(type, DanmakuProperties.ofDefault());
        if (before.actualSpeed() != after.actualSpeed()) {
            lines.add(Component.translatableWithFallback("gui.reverie_dreams.strength.speed", "Speed: %s → %s",
                    number(before.actualSpeed()), number(after.actualSpeed())));
        }
        if (before.count() != after.count()) {
            lines.add(Component.translatableWithFallback("gui.reverie_dreams.strength.count", "Projectiles: %s → %s",
                    before.count(), after.count()));
        }
        if (before.damage() != after.damage()) {
            lines.add(Component.translatableWithFallback("gui.reverie_dreams.strength.damage", "Damage: %s → %s",
                    number(before.damage()), number(after.damage())));
        }
    }

    private static String number(float value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

}
