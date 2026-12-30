package cc.thonly.reverie_dreams.paper.ofuda;

import cc.thonly.reverie_dreams.paper.util.Ids;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;

final class GapStorage {
    private static final NamespacedKey RECORDS = Ids.namespacedKey("gap_recorder");
    private static final NamespacedKey INDEX = Ids.namespacedKey("gap_target_index");
    private static final NamespacedKey NAME = Ids.namespacedKey("name");
    private static final NamespacedKey WORLD = Ids.namespacedKey("world");
    private static final NamespacedKey POS = Ids.namespacedKey("value");
    private static final NamespacedKey ENABLED = Ids.namespacedKey("enable");

    static boolean ball(ItemStack stack) {
        return stack != null && stack.getAmount() == 1 && Ids.key("gap_ball").equals(CraftEngineItems.getCustomItemId(stack));
    }

    static GapMemory read(ItemStack stack) {
        var data = stack.getPersistentDataContainer();
        if (!data.has(RECORDS)) return GapMemory.empty();
        var tags = data.get(RECORDS, PersistentDataType.LIST.dataContainers());
        if (tags == null || tags.size() != GapMemory.SIZE) throw new IllegalArgumentException("Invalid gap record count");
        var points = new ArrayList<GapMemory.Point>();
        for (var tag : tags) {
            var pos = tag.get(POS, PersistentDataType.INTEGER_ARRAY);
            if (pos == null || pos.length != 3) throw new IllegalArgumentException("Invalid gap record position");
            var world = tag.getOrDefault(WORLD, PersistentDataType.STRING, "minecraft:overworld");
            var name = tag.get(NAME, PersistentDataType.STRING);
            boolean enabled = tag.getOrDefault(ENABLED, PersistentDataType.BOOLEAN, false);
            points.add(new GapMemory.Point(name, world, pos[0], pos[1], pos[2], enabled));
        }
        return new GapMemory(points, data.getOrDefault(INDEX, PersistentDataType.INTEGER, 0));
    }

    static ItemStack with(ItemStack stack, GapMemory memory) {
        var updated = stack.clone();
        updated.editPersistentDataContainer(data -> {
            var tags = memory.points().stream().map(point -> {
                var tag = data.getAdapterContext().newPersistentDataContainer();
                tag.set(NAME, PersistentDataType.STRING, point.name());
                tag.set(WORLD, PersistentDataType.STRING, point.world());
                tag.set(POS, PersistentDataType.INTEGER_ARRAY, new int[]{point.x(), point.y(), point.z()});
                tag.set(ENABLED, PersistentDataType.BOOLEAN, point.enabled());
                return tag;
            }).toList();
            data.set(RECORDS, PersistentDataType.LIST.dataContainers(), tags);
            data.set(INDEX, PersistentDataType.INTEGER, memory.selected());
        });
        return updated;
    }

    private GapStorage() {}
}
