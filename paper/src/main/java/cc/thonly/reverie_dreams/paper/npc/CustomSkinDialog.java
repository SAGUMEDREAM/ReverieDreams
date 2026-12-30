package cc.thonly.reverie_dreams.paper.npc;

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
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.entity.Wolf;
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

/** A server-owned selection. A click carries no NPC ID, skin resource, path or texture value. */
final class CustomSkinDialog implements Listener {
    static final String ITEM = Ids.MOD_ID + ":custom_skin_selector";
    private static final int PAGE_SIZE = 12;
    private static final BinaryTagHolder EMPTY = BinaryTagHolder.binaryTagHolder("{}");
    private final NPCService service;
    private final Map<UUID, View> views = new HashMap<>();

    private record View(UUID npc, UUID world, EquipmentSlot hand, int slot, ItemStack selector,
                        String prefix, int page, List<String> actions, int opened) {}

    CustomSkinDialog(NPCService service) { this.service = service; }
    void clear() { views.clear(); }
    @EventHandler public void quit(PlayerQuitEvent event) { views.remove(event.getPlayer().getUniqueId()); }

    void open(Player player, EquipmentSlot hand, UUID id) {
        show(player, hand, service.carrier(id), 0);
    }

    private void show(Player player, EquipmentSlot hand, Wolf wolf, int page) {
        if (!inRange(player, wolf)) return;
        var choices = service.customSkins().choices();
        int start = page * PAGE_SIZE;
        if (page < 0 || page > 0 && start >= choices.size()) return;
        String prefix = "skin/" + UUID.randomUUID() + "/";
        var body = new ArrayList<DialogBody>();
        var actions = new ArrayList<String>();
        var role = service.roleOf(wolf);
        var selected = service.selected(wolf);
        body.add(row(new ItemStack(Material.STICK), role.displayName(), prefix + "0", selected.id().equals(role.skinId())));
        actions.add(CustomSkins.RECOVERY);
        for (var choice : choices.subList(start, Math.min(start + PAGE_SIZE, choices.size()))) {
            var outfit = choice.outfit();
            body.add(row(icon(choice.icon()), outfit.name(), prefix + actions.size(), selected.equals(outfit)));
            actions.add(outfit.id());
        }
        var buttons = new ArrayList<ActionButton>();
        if (page > 0) buttons.add(navigate("◀", prefix + "prev"));
        buttons.add(ActionButton.builder(Component.translatable("gui.reverie_dreams.close").fallback("Close")).build());
        if (start + PAGE_SIZE < choices.size()) buttons.add(navigate("▶", prefix + "next"));
        var heading = Component.translatable("gui.reverie_dreams.custom_skin_selector.title").fallback("Third-Party Skin Selector");
        var dialog = Dialog.create(factory -> factory.empty()
                .base(DialogBase.builder(heading).canCloseWithEscape(true).pause(false).body(body).build())
                .type(DialogType.multiAction(buttons).columns(buttons.size()).build()));
        var inventory = player.getInventory();
        views.put(player.getUniqueId(), new View(wolf.getUniqueId(), wolf.getWorld().getUID(), hand,
                inventory.getHeldItemSlot(), inventory.getItem(hand).clone(), prefix, page,
                List.copyOf(actions), Bukkit.getCurrentTick()));
        player.showDialog(dialog);
    }

    private static ActionButton navigate(String text, String key) {
        return ActionButton.builder(Component.text(text)).action(DialogAction.customClick(Ids.namespacedKey(key), EMPTY)).build();
    }

    private static DialogBody row(ItemStack icon, Component name, String key, boolean selected) {
        var text = name.color(selected ? NamedTextColor.GOLD : NamedTextColor.AQUA)
                .clickEvent(ClickEvent.custom(Ids.namespacedKey(key), EMPTY));
        return DialogBody.item(icon, DialogBody.plainMessage(text, 200), false, false, 16, 16);
    }

    private static ItemStack icon(String id) {
        if (id.startsWith("minecraft:")) {
            var material = Material.matchMaterial(id);
            if (material != null && material.isItem() && !material.isAir()) return new ItemStack(material);
        } else {
            var item = CraftEngineItems.byId(id);
            if (item != null) return item.buildBukkitItem();
        }
        return new ItemStack(Material.VILLAGER_SPAWN_EGG);
    }

    private static boolean inRange(Player player, Wolf wolf) {
        return player.isOnline() && !player.isDead() && player.getGameMode() != GameMode.SPECTATOR
                && player.getWorld() == wolf.getWorld() && player.getLocation().distanceSquared(wolf.getLocation()) <= 64 * 64;
    }

    @EventHandler public void click(PlayerCustomClickEvent event) {
        if (!Bukkit.isPrimaryThread() || !(event.getCommonConnection() instanceof PlayerGameConnection connection)
                || !Ids.MOD_ID.equals(event.getIdentifier().namespace())) return;
        var player = connection.getPlayer();
        var actor = player.getUniqueId();
        var view = views.get(actor);
        String key = event.getIdentifier().value();
        if (view == null || !key.startsWith(view.prefix)) return;
        views.remove(actor);
        var inventory = player.getInventory();
        if (Bukkit.getCurrentTick() - view.opened > 2400
                || view.hand == EquipmentSlot.HAND && inventory.getHeldItemSlot() != view.slot
                || !view.selector.equals(inventory.getItem(view.hand))) return;
        Wolf wolf;
        try { wolf = service.carrier(view.npc); }
        catch (IllegalArgumentException gone) { return; }
        // Creative players may inspect, but the Mod handler also requires ownership to commit.
        if (!view.world.equals(wolf.getWorld().getUID()) || !inRange(player, wolf)) return;
        String action = key.substring(view.prefix.length());
        if (action.equals("prev") || action.equals("next")) {
            show(player, view.hand, wolf, view.page + (action.equals("prev") ? -1 : 1));
            return;
        }
        if (!actor.equals(service.ownerId(wolf))) return;
        for (int i = 0; i < view.actions.size(); i++) {
            if (!Integer.toString(i).equals(action)) continue;
            service.selectCustomSkin(view.npc, actor, view.actions.get(i));
            player.closeDialog();
            return;
        }
    }
}
