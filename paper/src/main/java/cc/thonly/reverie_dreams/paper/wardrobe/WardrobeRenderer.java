package cc.thonly.reverie_dreams.paper.wardrobe;

import cc.thonly.reverie_dreams.paper.wardrobe.WearableCatalog.Piece;
import cc.thonly.reverie_dreams.paper.wardrobe.WearableCatalog.Slot;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.EnumMap;
import java.util.HashSet;

/** Runtime entities are never the inventory. A failed display cannot lose, replace or drop an item. */
final class WardrobeRenderer implements AutoCloseable {
    private final JavaPlugin plugin;
    private final EnumMap<Slot, Piece> visible = new EnumMap<>(Slot.class);
    private final EnumMap<Slot, WearableDisplays> active = new EnumMap<>(Slot.class);

    WardrobeRenderer(JavaPlugin plugin, WardrobeInventory clothes) {
        this.plugin = plugin;
        for (var slot : Slot.values()) {
            var piece = clothes.piece(slot);
            if (piece != null && clothes.visible(slot)) visible.put(slot, piece);
        }
    }

    boolean empty() { return visible.isEmpty(); }

    void update(Player player) {
        if (player.isDead() || player.isInvisible() || player.isSleeping() || player.getGameMode() == GameMode.SPECTATOR) {
            close();
            return;
        }
        var inventory = player.getInventory();
        var helmet = WardrobeInventory.id(inventory.getHelmet());
        boolean blocked = "reverie_dreams:oni_mask".equals(helmet) || "reverie_dreams:koishi_hat".equals(helmet);
        var chest = inventory.getChestplate();
        boolean fold = visible.containsKey(Slot.WINGS) || !WardrobeInventory.empty(chest) && chest.hasData(DataComponentTypes.GLIDER);
        String food = WardrobeInventory.id(inventory.getItemInMainHand());
        var location = player.getLocation();
        var viewers = new HashSet<>(player.getTrackedBy());
        viewers.removeIf(viewer -> !viewer.canSee(player));
        viewers.add(player);
        for (var entry : visible.entrySet()) {
            var slot = entry.getKey();
            var piece = entry.getValue();
            var parts = active.get(slot);
            if (slot == Slot.HORNS && blocked) {
                if (parts != null) active.remove(slot).close();
                continue;
            }
            boolean create = parts == null || !parts.valid(location);
            if (create) {
                if (parts != null) parts.close();
                parts = new WearableDisplays(plugin, piece, location, false);
                active.put(slot, parts);
            }
            var frame = parts.motion.sample(player, piece, location, fold, food);
            parts.update(location, WearableMotion.body(player, location, slot), frame, create ? 0 : 2);
            parts.viewers(viewers);
            if (slot == Slot.WINGS) parts.effects(location, frame, viewers);
        }
    }

    @Override public void close() {
        active.values().forEach(WearableDisplays::close);
        active.clear();
    }
}
