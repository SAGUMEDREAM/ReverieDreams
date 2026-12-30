package cc.thonly.reverie_dreams.smoke;

import com.google.gson.Gson;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.momirealms.craftengine.bukkit.api.CraftEngineBlocks;
import net.momirealms.craftengine.core.util.Key;
import org.bukkit.configuration.ConfigurationSection;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Map;
import java.util.TreeMap;

/** Record CE's live client assignments so the launcher can resolve them in the final resource pack. */
final class BuildingStateChecks {
    private record Row(String id, Map<String, String> custom, String carrier, Map<String, String> visual) {}

    static int capture(Map<String, ConfigurationSection> blocks, boolean restart) throws IOException {
        var rows = new ArrayList<Row>();
        for (var entry : blocks.entrySet()) {
            if (!entry.getValue().getString("states.template", "").startsWith("reverie_dreams:block_state/")) continue;
            String id = entry.getKey();
            var block = CraftEngineBlocks.byId(Key.of(id));
            for (var state : block.variantProvider().states()) {
                var custom = new TreeMap<String, String>();
                state.propertyEntries().forEach((property, value) -> custom.put(property.name(),
                        net.momirealms.craftengine.core.block.property.Property.formatValue(property, value)));
                var wrapper = state.visualBlockState();
                var visual = (BlockState) wrapper.minecraftState();
                var properties = new TreeMap<String, String>();
                for (var property : visual.getProperties()) {
                    properties.put(property.getName(), value(visual, property));
                }
                rows.add(new Row(id, custom, wrapper.ownerId().toString(), properties));
            }
        }
        var file = Path.of(restart ? "probe-building-restart.json" : "probe-building-initial.json");
        Files.writeString(file, new Gson().toJson(rows));
        return rows.size();
    }

    static <T extends Comparable<T>> String value(BlockState state, Property<T> property) {
        return property.getName(state.getValue(property));
    }

    private BuildingStateChecks() {}
}
