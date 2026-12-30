package cc.thonly.reverie_dreams.paper.ofuda;

import cc.thonly.reverie_dreams.paper.util.Ids;
import io.papermc.paper.connection.PlayerGameConnection;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.event.player.PlayerCustomClickEvent;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.nbt.api.BinaryTagHolder;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The dialog sends only a short-lived choice. Positions and the actual item always come from the server. */
final class GapDialog implements Listener {
    private record View(String prefix, EquipmentSlot hand, int slot, ItemStack stack, boolean manage, int openedAt) {}
    private final Map<UUID, View> views = new HashMap<>();
    private static final BinaryTagHolder EMPTY = BinaryTagHolder.binaryTagHolder("{}");

    static Component message(String suffix, Component... args) {
        return Component.translatable("dialog.gap." + suffix, args);
    }

    private static Component number(int slot) { return Component.text(slot); }

    private static Component name(GapMemory.Point point) { return Component.text(point.name()); }

    private static Component current(GapMemory memory) {
        var selected = memory.target() != null ? message("selected_name", number(memory.selected()), name(memory.target()))
                : message("unselected");
        return message("current_target", selected);
    }

    void open(Player player, EquipmentSlot hand, boolean manage) {
        var held = player.getInventory().getItem(hand);
        if (!GapStorage.ball(held)) return;
        GapMemory memory;
        try { memory = GapStorage.read(held); }
        catch (IllegalArgumentException invalid) {
            player.sendMessage(message("invalid_data", Component.text("gap_recorder")));
            return;
        }
        var view = new View("gap/" + UUID.randomUUID() + "/", hand, player.getInventory().getHeldItemSlot(),
                held.clone(), manage, Bukkit.getCurrentTick());
        var body = new ArrayList<DialogBody>();
        var heading = manage ? message("title.manage") : held.effectiveName();
        var hint = message(manage ? "hint.manage" : "hint.main");
        body.add(DialogBody.plainMessage(manage ? hint : current(memory), 280));
        body.add(DialogBody.plainMessage(manage ? current(memory) : hint, 280));
        for (int i = 0; i < GapMemory.SIZE; i++) {
            var point = memory.points().get(i);
            boolean selected = point.enabled() && i == memory.selected();
            var icon = point.enabled() ? (selected ? Material.ENDER_EYE : Material.ENDER_PEARL)
                    : (manage ? Material.WRITABLE_BOOK : Material.BARRIER);
            var text = manage ? edit(view, point, i) : target(view, point, i, selected);
            body.add(DialogBody.item(new ItemStack(icon), DialogBody.plainMessage(text, 220), false, false, 16, 16));
        }
        var change = ActionButton.builder(message(manage ? "button.back" : "button.manage"))
                .action(DialogAction.customClick(Ids.namespacedKey(view.prefix + (manage ? "main" : "manage")), EMPTY)).build();
        var close = ActionButton.builder(message("button.close")).build();
        var dialog = Dialog.create(factory -> factory.empty()
                .base(DialogBase.builder(heading).canCloseWithEscape(true).pause(false).body(body).build())
                .type(DialogType.multiAction(List.of(change, close)).columns(2).build()));
        views.put(player.getUniqueId(), view);
        player.showDialog(dialog);
    }

    private Component link(View view, Component label, String action, int slot, NamedTextColor color) {
        return label.color(color).decorate(TextDecoration.UNDERLINED)
                .clickEvent(ClickEvent.custom(Ids.namespacedKey(view.prefix + action + "/" + slot), EMPTY));
    }

    private Component details(GapMemory.Point point, String kind) {
        return (point.enabled() ? message(kind + ".details", Component.text(point.world()), Component.text(point.position()))
                : message("not_recorded")).color(NamedTextColor.WHITE);
    }

    private Component target(View view, GapMemory.Point point, int slot, boolean selected) {
        var base = message(selected ? "target.selected" : "target.normal", number(slot));
        var title = point.enabled() ? link(view, message("target.recorded", base, name(point)), "select", slot,
                selected ? NamedTextColor.GOLD : NamedTextColor.AQUA) : message("target.empty", base).color(NamedTextColor.WHITE);
        return Component.empty().append(title).append(details(point, "target"));
    }

    private Component edit(View view, GapMemory.Point point, int slot) {
        var title = point.enabled() ? message("slot.recorded", number(slot), name(point)) : message("slot.empty", number(slot));
        Component label = Component.empty().append(title.color(NamedTextColor.WHITE)).append(details(point, "slot"))
                .appendNewline().append(link(view, message("action.record"), "record", slot, NamedTextColor.GREEN));
        if (point.enabled()) label = label.append(Component.text("  "))
                .append(link(view, message("action.clear"), "delete", slot, NamedTextColor.RED));
        return label;
    }

    @EventHandler public void quit(PlayerQuitEvent event) { views.remove(event.getPlayer().getUniqueId()); }

    @EventHandler public void click(PlayerCustomClickEvent event) {
        if (!Bukkit.isPrimaryThread() || !(event.getCommonConnection() instanceof PlayerGameConnection connection)
                || !event.getIdentifier().namespace().equals(Ids.MOD_ID)) return;
        var player = connection.getPlayer();
        var id = event.getIdentifier().value();
        var view = views.get(player.getUniqueId());
        if (view == null || !id.startsWith(view.prefix)) return;
        views.remove(player.getUniqueId());
        var inventory = player.getInventory();
        var held = inventory.getItem(view.hand);
        if (Bukkit.getCurrentTick() - view.openedAt > 2400 || !player.isOnline() || player.isDead() || player.getGameMode() == GameMode.SPECTATOR
                || view.hand == EquipmentSlot.HAND && inventory.getHeldItemSlot() != view.slot
                || !GapStorage.ball(held) || !held.equals(view.stack)) {
            player.sendMessage(message("not_in_hand"));
            return;
        }
        var action = id.substring(view.prefix.length());
        if (action.equals(view.manage ? "main" : "manage")) {
            open(player, view.hand, !view.manage);
            return;
        }
        int slash = action.lastIndexOf('/');
        if (slash < 1 || slash + 2 != action.length()) return;
        int slot = action.charAt(slash + 1) - '0';
        if (!GapMemory.valid(slot)) return;
        var memory = GapStorage.read(held);
        GapMemory next;
        Component result;
        switch (action.substring(0, slash)) {
            case "record" -> {
                if (!view.manage) return;
                var at = player.getLocation();
                next = memory.save(slot, player.getWorld().getKey().toString(), at.getBlockX(), at.getBlockY(), at.getBlockZ());
                result = message("recorded", number(slot));
            }
            case "select" -> {
                if (view.manage || !memory.points().get(slot).enabled()) return;
                next = memory.choose(slot);
                result = message("selected", number(slot), name(next.target()));
            }
            case "delete" -> {
                if (!view.manage || !memory.points().get(slot).enabled()) return;
                next = memory.delete(slot);
                result = message("cleared", number(slot));
            }
            default -> { return; }
        }
        inventory.setItem(view.hand, GapStorage.with(held, next));
        player.playSound(player, Sound.UI_BUTTON_CLICK, 1, 1);
        player.sendMessage(result);
        open(player, view.hand, view.manage);
    }
}
