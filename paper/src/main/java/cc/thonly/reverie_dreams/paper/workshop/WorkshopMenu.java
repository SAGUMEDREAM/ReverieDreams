package cc.thonly.reverie_dreams.paper.workshop;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** One player and one page per read-only catalogue. The backing slots are ghost buttons. */
final class WorkshopMenu implements InventoryHolder {
    private final Player player;
    private final WorkshopController host;
    private final WorkshopKind kind;
    private final Inventory inventory;
    private final int page;
    private final int pages;
    private final int footer;
    private final int close;
    private final Component name;

    WorkshopMenu(Player player, WorkshopController host, int requestedPage) {
        this.player = player;
        this.host = host;
        kind = host.kind();
        name = Component.translatable("block.reverie_dreams." + kind.id(), switch (kind) {
            case YAGEN -> "Yagen";
            case STONE_MILL -> "Stone Mill";
            case HERB_DRYING_TRAY -> "Herb Drying Tray";
        });
        var recipes = WorkshopModule.recipes(kind);
        pages = Math.max(1, Math.ceilDiv(recipes.size(), kind.pageSize));
        page = Math.clamp(requestedPage, 0, pages - 1);
        footer = kind.tray() ? 18 : 45;
        close = footer + (kind == WorkshopKind.STONE_MILL ? 5 : 6);
        inventory = Bukkit.createInventory(this, footer + 9, title());
        int start = page * kind.pageSize;
        for (int i = 0; i < kind.pageSize && start + i < recipes.size(); i++) {
            var recipe = recipes.get(start + i);
            if (kind.tray()) drying(i * 9, recipe);
            else grinding(i, recipe);
        }
        guide();
        if (page > 0) show(footer, arrow(false), text("previous"));
        if (page + 1 < pages) show(footer + 8, arrow(true), text("next"));
        show(close, ItemStack.of(Material.BARRIER), text("close"));
        refreshStatus();
    }

    WorkshopController host() { return host; }
    @Override public Inventory getInventory() { return inventory; }
    void open() { player.openInventory(inventory); }

    void click(int slot) {
        if (!WorkshopModule.valid(player, host)) {
            player.closeInventory();
            return;
        }
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1, 1);
        if (slot == close) player.closeInventory();
        else if (slot == footer && page > 0) new WorkshopMenu(player, host, page - 1).open();
        else if (slot == footer + 8 && page + 1 < pages) new WorkshopMenu(player, host, page + 1).open();
    }

    private Component title() {
        Component heading = name.color(TextColor.color(kind.titleColor));
        if (kind == WorkshopKind.STONE_MILL || kind.tray() && pages > 1) {
            var indicator = Component.translatable("gui.recipebook.page", Component.text(page + 1), Component.text(pages));
            heading = heading.append(Component.text("  ·  ")).append(kind.tray() ? indicator : indicator.color(TextColor.color(0x50686B)));
        }
        if (!player.hasResourcePack()) return heading;
        String panel = Character.toString(0xd0000 - 8) + kind.glyph + Character.toString(0xd0000 - 168);
        return Component.empty().append(Component.text(panel, NamedTextColor.WHITE).font(Key.key("reverie_dreams:workshop")))
                .append(heading);
    }

    private static Component text(String key, Component... args) {
        return Component.translatable("workshop.reverie_dreams." + key, args);
    }

    private static Component hint(String key) {
        return Component.translatable("item.reverie_dreams.decoration." + key);
    }

    private static ItemStack arrow(boolean next) {
        var icon = WorkshopModule.build("reverie_dreams:sgui/elements/" + (next ? "next" : "prev"), 1);
        return icon == null ? ItemStack.of(Material.ARROW) : icon;
    }

    private void guide() {
        var book = ItemStack.of(Material.BOOK);
        if (kind.tray()) show(21, book, text("drying.guide"), hint("drying"), text("dry_conditions"),
                hint("drying_view"), hint("drying_take"));
        else {
            var lines = new ArrayList<>(List.of(hint("yagen_insert"), hint("yagen_work")));
            if (pages > 1) lines.add(Component.translatable("book.pageIndicator", Component.text(page + 1), Component.text(pages)));
            show(kind == WorkshopKind.YAGEN ? 49 : 48, book, name, lines.toArray(Component[]::new));
        }
    }

    private void grinding(int index, WorkshopRecipes.Recipe recipe) {
        var options = choices(recipe);
        Component names = Component.empty();
        for (int i = 0; i < Math.min(4, options.size()); i++) {
            if (i > 0) names = names.append(Component.text(" / "));
            names = names.append(options.get(i).effectiveName());
        }
        if (options.isEmpty() || options.size() > 4) names = names.append(Component.text(
                options.isEmpty() ? recipe.ingredient() : " / … (" + recipe.ingredient() + ")"));
        var label = text("ingredient", names);
        var work = text("click_work", Component.text(recipe.work()));
        boolean mill = kind == WorkshopKind.STONE_MILL;
        if (mill && !options.isEmpty()) show(index * 9 + 2, options.getFirst(), null, label, work);
        show(mill ? index * 9 + 6 : index, WorkshopModule.build(recipe.output(), recipe.count()), null, label, work);
    }

    private static List<ItemStack> choices(WorkshopRecipes.Recipe recipe) {
        return recipe.inputs().stream().map(key -> WorkshopModule.build(key, 1)).filter(Objects::nonNull)
                .sorted(Comparator.comparingInt(item -> item.getType().ordinal())).toList();
    }

    private void drying(int base, WorkshopRecipes.Recipe recipe) {
        var options = choices(recipe);
        var choice = text("drying.choose_one");
        for (int i = 0; i < Math.min(4, options.size()); i++) {
            show(base + i + 1, options.get(i), null, options.size() > 1 ? new Component[]{choice} : new Component[0]);
        }
        var time = text("dry_work", Component.text(Math.ceilDiv(recipe.work(), 20)));
        var tips = new ArrayList<>(List.of(text("dry_conditions")));
        if (options.size() > 1) tips.add(choice);
        if (options.isEmpty()) tips.add(text("drying.no_ingredient", Component.text(recipe.ingredient())));
        show(base + 5, ItemStack.of(Material.SUNFLOWER), time, tips.toArray(Component[]::new));
        show(base + 6, arrow(true), time);
        show(base + 7, WorkshopModule.build(recipe.output(), recipe.count()), null, time);
    }

    void refreshStatus() {
        if (!kind.tray()) return;
        var conditions = host.conditions();
        var icon = switch (conditions) {
            case SUNNY -> Material.SUNFLOWER;
            case RAIN -> Material.WATER_BUCKET;
            case COVERED -> Material.OAK_SLAB;
            case LOW_LIGHT -> Material.BLACK_DYE;
        };
        var lines = new ArrayList<Component>();
        boolean processing = false;
        for (int i = 0; i < 4; i++) {
            var item = host.item(i);
            if (item == null) continue;
            var recipe = host.processing(i);
            var slot = Component.text(i + 1);
            if (recipe == null) {
                lines.add(text("drying.slot_pickup", slot, item.effectiveName(), Component.text(item.getAmount())));
            } else {
                processing = true;
                lines.add(text("drying.slot_progress", slot, item.effectiveName(), Component.text(host.currentWork(i, recipe) / 20),
                        Component.text(Math.ceilDiv(recipe.work(), 20))));
            }
        }
        String state = processing && conditions == WorkshopController.Conditions.SUNNY ? "active"
                : conditions.name().toLowerCase(Locale.ROOT);
        var status = text("drying.status", text("drying." + state), Component.text(lines.size()), Component.text(4));
        show(22, ItemStack.of(icon), status, lines.toArray(Component[]::new));
    }

    private void show(int slot, ItemStack item, Component label, Component... lines) {
        if (item == null) return;
        if (label != null) item.editMeta(meta -> meta.displayName(label.decoration(TextDecoration.ITALIC, false)));
        if (lines.length > 0) {
            var existing = item.lore();
            var lore = existing == null ? new ArrayList<Component>() : new ArrayList<>(existing);
            for (var line : lines) lore.add(line.decoration(TextDecoration.ITALIC, false));
            item.lore(lore);
        }
        if (!item.equals(inventory.getItem(slot))) inventory.setItem(slot, item);
    }
}
