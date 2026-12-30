package cc.thonly.reverie_dreams.paper.plate;

import cc.thonly.reverie_dreams.paper.util.Ids;
import net.momirealms.craftengine.bukkit.api.BukkitAdaptor;
import net.momirealms.craftengine.core.block.behavior.BlockBehaviors;
import net.momirealms.craftengine.core.world.BlockPos;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Drain visual updates after CE has completed the current chunk or block transaction. */
public final class PlateModule implements Listener {
    private static final Map<World, Map<Long, PlateController>> LOADED = new HashMap<>();
    private static final Set<PlateController> DIRTY = new HashSet<>();
    private static PlateModule instance;
    private static boolean registered;
    private final BukkitTask ticker;

    private PlateModule(JavaPlugin plugin) {
        ticker = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 1, 1);
    }

    public static void registerTypes() {
        if (registered) return;
        BlockBehaviors.register(Ids.key("plate"), (definition, section) -> new PlateBlock(definition));
        registered = true;
    }

    public static void enable(JavaPlugin plugin) {
        if (instance != null) return;
        instance = new PlateModule(plugin);
        Bukkit.getPluginManager().registerEvents(instance, plugin);
        LOADED.values().forEach(plates -> DIRTY.addAll(plates.values()));
    }

    public static void disable() {
        if (instance == null) return;
        HandlerList.unregisterAll(instance);
        instance.ticker.cancel();
        instance = null;
        for (var plates : List.copyOf(LOADED.values()))
            for (var plate : List.copyOf(plates.values())) plate.onUnload();
        DIRTY.clear();
    }

    static boolean enabled() { return instance != null; }
    static void loaded(PlateController plate) {
        var at = plate.location();
        LOADED.computeIfAbsent(at.getWorld(), ignored -> new HashMap<>()).put(
                net.minecraft.core.BlockPos.asLong(at.getBlockX(), at.getBlockY(), at.getBlockZ()), plate);
        queue(plate);
    }

    static void unloaded(PlateController plate) {
        var at = plate.location();
        var plates = LOADED.get(at.getWorld());
        if (plates != null) {
            plates.remove(net.minecraft.core.BlockPos.asLong(at.getBlockX(), at.getBlockY(), at.getBlockZ()), plate);
            if (plates.isEmpty()) LOADED.remove(at.getWorld());
        }
        DIRTY.remove(plate);
    }

    /** MoveToBlockGoal probes many positions. Look up loaded controllers without any chunk requests. */
    public static PlateController loadedAt(World world, long packedPos) {
        PlateController.requireThread();
        var plates = LOADED.get(world);
        return plates == null ? null : plates.get(packedPos);
    }
    static void queue(PlateController plate) { DIRTY.add(plate); }

    private void tick() {
        if (Bukkit.getCurrentTick() % 20 == 0) {
            for (var plates : LOADED.values())
                for (var plate : plates.values()) if (plate.missingDisplay()) queue(plate);
        }
        if (DIRTY.isEmpty()) return;
        var pending = List.copyOf(DIRTY);
        DIRTY.clear();
        for (var plate : pending) plate.render();
    }

    public static PlateController controllerAt(Block block) {
        PlateController.requireThread();
        if (!block.getWorld().isChunkLoaded(block.getX() >> 4, block.getZ() >> 4)) return null;
        var entity = BukkitAdaptor.adapt(block.getWorld()).storageWorld().getBlockEntityAtIfLoaded(
                new BlockPos(block.getX(), block.getY(), block.getZ()));
        return entity == null ? null : entity.controller.get(PlateController.class, 0);
    }

    private static boolean protect(Block block) {
        var plate = controllerAt(block);
        return plate != null && plate.protectedFromBreak();
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void breaking(BlockBreakEvent event) {
        if (protect(event.getBlock())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void explode(BlockExplodeEvent event) { event.blockList().removeIf(PlateModule::protect); }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void explode(EntityExplodeEvent event) { event.blockList().removeIf(PlateModule::protect); }
}
