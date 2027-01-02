package cc.thonly.reverie_dreams.smoke;

import com.google.gson.Gson;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.momirealms.craftengine.bukkit.api.CraftEngineBlocks;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import net.momirealms.craftengine.bukkit.block.entity.renderer.constant.ItemDisplayBlockEntityElementConfig;
import net.momirealms.craftengine.bukkit.api.event.CraftEngineReloadEvent;
import net.momirealms.craftengine.core.block.property.Property;
import net.momirealms.craftengine.core.util.Key;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Map;
import java.util.TreeMap;

final class WoolStateChecks {
    private record Row(String id, Map<String, String> properties, String display, float[] rotation) {}

    static void watchReload(JavaPlugin plugin, Map<String, ConfigurationSection> blocks, boolean restart) {
        Bukkit.getPluginManager().registerEvents(new Listener() {
            @EventHandler(priority = EventPriority.MONITOR)
            public void onReload(CraftEngineReloadEvent event) {
                if (blocks.isEmpty()) return;
                Bukkit.getScheduler().runTask(plugin, () -> {
                    try {
                        var result = capture(blocks, restart);
                        Files.writeString(Path.of("wool-reload-" + (restart ? "restart" : "initial") + ".txt"), result);
                    } catch (IOException failure) {
                        throw new IllegalStateException(failure);
                    }
                });
            }
        }, plugin);
    }

    static String capture(Map<String, ConfigurationSection> blocks, boolean restart) throws IOException {
        var rows = new ArrayList<Row>();
        var shears = Items.SHEARS.getDefaultInstance();
        float speed = shears.getDestroySpeed(Blocks.WHITE_WOOL.defaultBlockState());
        int occluding = 0;
        for (var entry : blocks.entrySet()) {
            if (!entry.getValue().getString("states.template", "").startsWith("reverie_dreams:wool/")) continue;
            String id = entry.getKey();
            var block = CraftEngineBlocks.byId(Key.of(id));
            if (CraftEngineItems.byId(id).settings().fuelTime() != 100) throw new AssertionError("Fuel " + id);
            for (var state : block.variantProvider().states()) {
                var values = new TreeMap<String, String>();
                state.propertyEntries().forEach((property, value) -> values.put(property.name(),
                        Property.formatValue(property, value)));
                var carrier = (BlockState) state.visualBlockState().minecraftState();
                var visual = new TreeMap<String, String>();
                for (var prop : carrier.getProperties()) visual.put(prop.getName(), BuildingStateChecks.value(carrier, prop));
                if (!values.equals(visual)) throw new AssertionError("Wool shape " + state + " " + carrier);
                var nativeState = (BlockState) state.customBlockState().minecraftState();
                if (!nativeState.is(BlockTags.DAMPENS_VIBRATIONS)
                        || !nativeState.is(id.endsWith("_slab") ? BlockTags.SLABS : BlockTags.STAIRS)
                        || speed <= 1 || shears.getDestroySpeed(nativeState) != speed)
                    throw new AssertionError("Tags " + state + " " + nativeState.tags().toList()
                            + " shears=" + shears.getDestroySpeed(nativeState) + " expected=" + speed);
                if (nativeState.is(BlockTags.OCCLUDES_VIBRATION_SIGNALS)) occluding++;
                var settings = state.settings();
                boolean wet = Boolean.parseBoolean(values.get("waterlogged"));
                if (settings.burnable() == wet || settings.fluidState() != wet
                        || settings.hardness() != .8f || settings.resistance() != (wet ? 1200f : .8f)
                        || (!wet && (settings.burnChance() != 30 || settings.fireSpreadChance() != 60)))
                    throw new AssertionError("Physical properties " + state + " wet=" + settings.fluidState()
                            + " resistance=" + settings.resistance() + " burn=" + settings.burnable());
                var renderers = state.constantRenderers();
                if (renderers.length != 1 || !(renderers[0] instanceof ItemDisplayBlockEntityElementConfig display)
                        || Math.abs(display.scale().x - 1.005f) > .0001)
                    throw new AssertionError("Wool display " + state);
                var q = display.rotation();
                rows.add(new Row(id, values, display.itemId().toString(), new float[]{q.x, q.y, q.z, q.w}));
            }
        }
        if (occluding != 0 || !Blocks.WHITE_WOOL.defaultBlockState().is(BlockTags.OCCLUDES_VIBRATION_SIGNALS))
            throw new AssertionError("Unexpected wool vibration isolation, custom count=" + occluding);
        if (rows.size() != 1376) throw new AssertionError("Wool states " + rows.size());
        Files.writeString(Path.of(restart ? "probe-wool-restart.json" : "probe-wool-initial.json"), new Gson().toJson(rows));
        return "wool collision and display states=" + rows.size() + " shears=" + speed + " occluding=" + occluding;
    }

    private WoolStateChecks() {}
}
