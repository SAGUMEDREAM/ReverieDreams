package cc.thonly.reverie_dreams.paper.danmakucrafting;

import cc.thonly.reverie_dreams.paper.danmaku.BoundDanmaku;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuModule;
import cc.thonly.reverie_dreams.paper.specialweapons.WeaponMaintenance;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuUpgrades;
import cc.thonly.reverie_dreams.paper.danmaku.PlayerTrajectoryType;
import com.google.gson.JsonParseException;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** All hints are built on view copies. They never become a part of the recipe or of a returned stack. */
final class StrengthPreview {
    private StrengthPreview() {}

    static ItemStack status(ItemStack ammo) {
        var rules = DanmakuModule.service().rules();
        if (ammo == null || ammo.isEmpty()) return null;
        if (rules.type(ammo) == null) return weapon(ammo);
        var icon = new ItemStack(Material.ANVIL);
        try {
            var ranks = rules.upgrades(ammo);
            icon.setData(DataComponentTypes.ITEM_NAME, message("capacity", ranks.total(), DanmakuUpgrades.CAPACITY));
            var lines = new ArrayList<Component>();
            stats(lines, ammo);
            for (var stat : DanmakuUpgrades.Stat.values()) {
                int rank = ranks.rank(stat);
                lines.add(message("rank", message(stat.name().toLowerCase(Locale.ROOT)), rank, stat.limit).color(NamedTextColor.GOLD));
                if (ranks.total() == DanmakuUpgrades.CAPACITY || rank >= stat.limit) continue;
                var cost = stat.cost(rank + 1);
                var item = cost.id().startsWith("minecraft:")
                        ? new ItemStack(Material.valueOf(cost.id().substring(10).toUpperCase(Locale.ROOT)))
                        : DanmakuCraftingRules.create(cost.id());
                if (item != null) lines.add(message("next", item.effectiveName(), cost.amount())
                        .append(Component.text(" · ")).append(message("levels", rank + 1)));
                if (stat == DanmakuUpgrades.Stat.SPEED && rank == 0) lines.add(message("feather"));
            }
            icon.lore(lines);
            return icon;
        } catch (IllegalArgumentException | JsonParseException invalid) {
            return null;
        }
    }

    private static ItemStack weapon(ItemStack subject) {
        var rules = DanmakuModule.service().rules();
        var lines = new ArrayList<Component>();
        var bound = BoundDanmaku.read(subject, rules);
        if (bound != null) {
            lines.add(bound.effectiveName().color(NamedTextColor.AQUA));
            stats(lines, bound);
            lines.add(message("refill"));
            lines.add(message("unbind"));
        } else if (BoundDanmaku.has(subject)) {
            return null;
        } else if (BoundDanmaku.host(subject, rules)) {
            lines.add(message("bind"));
        }
        var materials = WeaponMaintenance.materials(subject, bound != null);
        if (!materials.isEmpty()) {
            Component line = message("repair").color(NamedTextColor.GREEN);
            for (String id : materials.stream().limit(3).toList()) {
                var nativeType = id.startsWith("minecraft:") ? Material.matchMaterial(id) : null;
                var material = nativeType != null ? new ItemStack(nativeType) : DanmakuCraftingRules.create(id);
                if (material != null) line = line.appendSpace().append(material.effectiveName());
            }
            if (materials.size() > 3) line = line.append(Component.text("…"));
            lines.add(line);
        }
        if (lines.isEmpty()) return null;
        var icon = new ItemStack(Material.ANVIL);
        icon.setData(DataComponentTypes.ITEM_NAME, subject.effectiveName());
        icon.lore(lines);
        return icon;
    }

    static ItemStack output(DanmakuCraftingRules.Plan plan) {
        var preview = plan.output().clone();
        var lines = new ArrayList<Component>();
        if (preview.lore() != null) lines.addAll(preview.lore());
        var bound = BoundDanmaku.read(preview, DanmakuModule.service().rules());
        stats(lines, bound == null ? preview : bound);
        if (plan.recipeId().endsWith("/unbind")) lines.add(message("shears"));
        else if (plan.costs().length == 2) lines.add(message("materials", plan.costs()[1]));
        lines.add(message("levels", plan.levels()).color(NamedTextColor.GREEN));
        for (var item : plan.returns()) lines.add(message("return", item.effectiveName(), item.getAmount()));
        preview.lore(lines);
        return preview;
    }

    private static void stats(List<Component> lines, ItemStack ammo) {
        var rules = DanmakuModule.service().rules();
        var type = rules.type(ammo);
        if (type == null) return;
        var properties = rules.properties(ammo);
        var ranks = rules.upgrades(ammo);
        var trajectory = PlayerTrajectoryType.fromId(properties.templateId());
        if (trajectory != null) lines.add(message("trajectory", Component.translatable(trajectory.translationKey())));
        lines.add(message("damage", String.format(Locale.ROOT, "%.2f", properties.damage()), properties.count()));
        lines.add(message("speed_cooldown", properties.actualSpeed(), ranks.cooldown(type.cooldownTicks())));
        lines.add(message("spread", Math.round(ranks.spreadFactor() * 100)));
        int max = ammo.getDataOrDefault(DataComponentTypes.MAX_DAMAGE, type.durability());
        if (!properties.infinite()) lines.add(message("shots", max - ammo.getDataOrDefault(DataComponentTypes.DAMAGE, 0), max));
    }

    private static Component message(String key, Object... values) {
        var args = new ArrayList<Component>();
        for (Object value : values) args.add(value instanceof Component c ? c : Component.text(value.toString()));
        return Component.translatable("message.reverie_dreams.strength." + key, args.toArray(Component[]::new))
                .decoration(TextDecoration.ITALIC, false);
    }
}
