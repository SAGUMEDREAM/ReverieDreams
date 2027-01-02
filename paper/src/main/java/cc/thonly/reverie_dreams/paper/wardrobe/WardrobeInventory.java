package cc.thonly.reverie_dreams.paper.wardrobe;

import cc.thonly.reverie_dreams.paper.util.Ids;
import cc.thonly.reverie_dreams.paper.wardrobe.WearableCatalog.Piece;
import cc.thonly.reverie_dreams.paper.wardrobe.WearableCatalog.Slot;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.Arrays;

/** Three cosmetic slots and one functional cape slot. Carry the exact stack, including rename, enchants and custom component data. */
final class WardrobeInventory {
    private static final NamespacedKey CONTENTS = Ids.namespacedKey("wardrobe/items_v1");
    private static final NamespacedKey HIDDEN = Ids.namespacedKey("wardrobe/hidden");
    private final WearableCatalog catalog;
    private final ItemStack[] items;
    private final int hidden;

    private WardrobeInventory(WearableCatalog catalog, ItemStack[] items, int hidden) {
        this.catalog = catalog;
        this.items = items;
        this.hidden = hidden;
    }

    static WardrobeInventory read(PersistentDataContainer source, WearableCatalog catalog) {
        var bytes = source.get(CONTENTS, PersistentDataType.BYTE_ARRAY);
        int hidden = source.getOrDefault(HIDDEN, PersistentDataType.INTEGER, 0);
        var items = bytes == null ? new ItemStack[Slot.values().length] : ItemStack.deserializeItemsFromBytes(bytes);
        if (items.length == Slot.CAPE.ordinal()) items = Arrays.copyOf(items, Slot.values().length);
        if (items.length != Slot.values().length) throw new IllegalStateException("Unexpected wardrobe size");
        for (var slot : Slot.values()) {
            var item = items[slot.ordinal()];
            if (empty(item)) continue;
            if (catalog.slot(id(item)) != slot || item.getAmount() != 1)
                throw new IllegalStateException("Unrecognised wearable in " + slot);
        }
        return new WardrobeInventory(catalog, items, hidden);
    }

    static boolean empty(ItemStack item) { return item == null || item.isEmpty(); }

    static String id(ItemStack item) {
        if (empty(item)) return null;
        var key = CraftEngineItems.getCustomItemId(item);
        return key == null ? null : key.asString();
    }

    ItemStack item(Slot slot) {
        var item = items[slot.ordinal()];
        return empty(item) ? null : item.clone();
    }

    CombatCharm cape() { return CombatCharm.of(id(items[Slot.CAPE.ordinal()])); }
    Piece piece(Slot slot) { return catalog.find(id(items[slot.ordinal()])); }
    boolean visible(Slot slot) { return (hidden & (1 << slot.ordinal())) == 0; }

    WardrobeInventory toggle(Slot slot) {
        return new WardrobeInventory(catalog, items, hidden ^ (1 << slot.ordinal()));
    }

    WardrobeInventory replace(Slot slot, ItemStack item, boolean creative) {
        var old = items[slot.ordinal()];
        if (!empty(old) && !creative && old.containsEnchantment(Enchantment.BINDING_CURSE))
            throw new IllegalArgumentException("Bound wearable");
        if (!empty(item)) {
            if (catalog.slot(id(item)) != slot || item.getAmount() != 1)
                throw new IllegalArgumentException("Invalid wearable for " + slot);
        }
        var next = items.clone();
        next[slot.ordinal()] = empty(item) ? null : item.clone();
        return new WardrobeInventory(catalog, next, hidden);
    }

    byte[] encode() { return ItemStack.serializeItemsAsBytes(items); }

    void store(PersistentDataContainer target) {
        target.set(CONTENTS, PersistentDataType.BYTE_ARRAY, encode());
        target.set(HIDDEN, PersistentDataType.INTEGER, hidden);
    }

    static void clear(PersistentDataContainer target) { target.remove(CONTENTS); }
}
