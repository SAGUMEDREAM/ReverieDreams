package cc.thonly.reverie_dreams.recipe.view;

import cc.thonly.reverie_dreams.api.proxy.SafeClientAccess;
import cc.thonly.reverie_dreams.component.DanmakuProperties;
import cc.thonly.reverie_dreams.component.DanmakuUpgrades;
import cc.thonly.reverie_dreams.item.danmaku.DanmakuItem;
import cc.thonly.reverie_dreams.item.danmaku.BoundDanmaku;
import cc.thonly.reverie_dreams.item.weapon.WeaponMaintenance;
import cc.thonly.reverie_dreams.recipe.entry.StrengthTableRecipe;
import cc.thonly.reverie_dreams.recipe.type.DanmakuStrengthening;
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
        if (upgrade.status() != StrengthTableRecipeType.UpgradeStatus.READY) return new StrengthTablePreview(ItemStack.EMPTY, ItemStack.EMPTY);
        int cost = upgrade.cost(false);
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
            case CLEAR_TEMPLATE -> zh ? "拆回轨迹模板" : "Recover template";
            case UNBIND -> zh ? "解绑弹幕" : "Detach ammo";
            case BIND -> zh ? "绑定弹幕" : "Bind danmaku";
            case SPEED -> zh ? "强化速度" : "Increase speed";
            case COUNT -> zh ? "分裂" : "Split";
            case RAPID -> zh ? "速射" : "Rapid fire";
            case PRECISION -> zh ? "精准" : "Precision";
            case DAMAGE -> zh ? "强化伤害" : "Increase damage";
            case TEMPLATE -> zh ? "应用轨迹模板" : "Apply trajectory";
            case NONE -> zh ? "强化台" : "Strength table";
        };
    }

    public static void ranks(Consumer<Component> lines, ItemStack ammo, boolean zh) {
        var ranks = DanmakuUpgrades.of(ammo);
        var current = ammo.get(RDDataComponentTypes.DANMAKU_PROPERTIES.value());
        if (current == null || !(ammo.getItem() instanceof DanmakuItem item)) return;
        if (DanmakuStrengthening.legacy(ammo, current, item.baseProperties())) {
            lines.accept(Component.literal(zh ? "旧版强化 · 核心重置后可升级" : "Legacy stats · reset with a core to upgrade")
                    .withStyle(ChatFormatting.YELLOW));
            return;
        }
        var summary = Component.literal((zh ? "强化 " : "Upgrades ") + ranks.total() + "/" + DanmakuUpgrades.CAPACITY);
        for (var path : DanmakuStrengthening.values()) {
            int rank = ranks.rank(path.stat);
            if (rank > 0) summary.append("  " + label(path.fee, zh) + " " + rank + "/" + path.stat.limit);
        }
        lines.accept(summary.withStyle(ChatFormatting.AQUA));
        if (ranks.rapid() > 0 && item.type() != null) {
            lines.accept(Component.literal((zh ? "射击间隔 " : "Cooldown ")
                    + ranks.cooldown(item.type().getCooldownTicks()) + (zh ? " 刻" : " ticks")));
        }
        if (ranks.precision() > 0) lines.accept(Component.literal((zh ? "散布 −" : "Spread −") + ranks.precision() * 15 + "%"));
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
                lines.accept(Component.literal(zh ? "核心重置并补满，返还一半宝玉。牛奶桶拆回模板" : "Core resets and refills, refunds half the orbs. Milk recovers the template."));
                var ranks = DanmakuUpgrades.of(ammo);
                if (properties != null && ammo.getItem() instanceof DanmakuItem item
                        && !DanmakuStrengthening.legacy(ammo, properties, item.baseProperties())) {
                    for (var path : DanmakuStrengthening.values()) {
                        if (!ranks.canRaise(path.stat)) continue;
                        int target = ranks.rank(path.stat) + 1;
                        var material = path.material(target);
                        lines.accept(Component.literal(label(path.fee, zh) + " " + target + "/" + path.stat.limit + "  ")
                                .append(material.getHoverName()).append(" ×" + material.getCount()));
                    }
                }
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
        if (upgrade.fee() != Fee.UNBIND) {
            lines.add(Component.literal((zh ? "材料消耗 ×" : "Materials ×") + upgrade.materialCount()));
        }
        if (upgrade.fee() == Fee.UNBIND) {
            lines.add(Component.literal(zh ? "剪刀消耗 1 点耐久" : "Uses 1 shears durability"));
        } else if (upgrade.fee() == Fee.RESET) {
            lines.add(Component.literal(zh ? "重置全部强化，保留轨迹" : "Reset all upgrades. Keep trajectory."));
        }
        for (var returned : upgrade.returns()) {
            lines.add(Component.literal(zh ? "返还 " : "Returns ").append(returned.getHoverName()).append(" ×" + returned.getCount()));
        }
        var ranks = DanmakuUpgrades.of(after);
        if (!ranks.equals(DanmakuUpgrades.of(before))) {
            ranks(lines::add, after, zh);
            if (upgrade.fee() == Fee.COUNT) {
                lines.add(Component.literal(zh ? "每级增加一束，齐射总威力 +30%，由各束分摊" : "One extra lane per rank, sharing +30% total volley damage per rank."));
            }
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
