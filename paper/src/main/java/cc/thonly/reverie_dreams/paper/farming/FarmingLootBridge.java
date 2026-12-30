package cc.thonly.reverie_dreams.paper.farming;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import net.momirealms.craftengine.core.util.Key;
import org.bukkit.Bukkit;
import org.bukkit.ExplosionResult;
import org.bukkit.GameRules;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.LeavesDecayEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.world.LootGenerateEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

/** Add the Mod's extra loot without replacing vanilla or another plugin's pools. */
public final class FarmingLootBridge implements Listener {
    public static final Set<String> CHESTS = Set.of("minecraft:chests/village/village_weaponsmith", "minecraft:chests/end_city_treasure",
            "minecraft:chests/abandoned_mineshaft", "minecraft:chests/nether_bridge", "minecraft:chests/village/village_plains_house",
            "minecraft:chests/village/village_savanna_house", "minecraft:chests/pillager_outpost", "minecraft:chests/simple_dungeon",
            "minecraft:chests/shipwreck_supply", "minecraft:chests/shipwreck_treasure", "minecraft:chests/desert_pyramid");

    private final JavaPlugin plugin;
    private final FarmingDrops drops;
    private final Map<UUID, Block> vines = new HashMap<>();

    FarmingLootBridge(JavaPlugin plugin, FarmingDrops drops) {
        this.plugin = plugin;
        this.drops = drops;
    }

    private static ItemStack item(String id) {
        var type = CraftEngineItems.byId(Key.of(id));
        if (type == null) throw new IllegalStateException("Missing migrated loot " + id);
        return type.buildBukkitItem();
    }

    private static boolean enabled(Block block) {
        return FarmingModule.enabled() && Boolean.TRUE.equals(block.getWorld().getGameRuleValue(GameRules.BLOCK_DROPS));
    }

    private static void spawn(Block block, List<String> ids) {
        for (var id : ids) block.getWorld().dropItemNaturally(block.getLocation().add(.5, .5, .5), item(id));
    }

    // Paper applies durability before BlockDropItemEvent. Preserve the tool even on its last use.
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void beforeBreak(BlockBreakEvent event) {
        if (event.getBlock().getType() != Material.VINE || !event.isDropItems()
                || !event.getPlayer().getInventory().getItemInMainHand().getType().name().endsWith("_HOE")) return;
        var id = event.getPlayer().getUniqueId();
        var block = event.getBlock();
        vines.put(id, block);
        Bukkit.getScheduler().runTask(plugin, () -> vines.remove(id, block));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockDrops(BlockDropItemEvent event) {
        var block = event.getBlock();
        if (!enabled(block)) return;
        var original = event.getBlockState().getType();
        boolean hoe = original == Material.VINE && block.equals(vines.remove(event.getPlayer().getUniqueId()));
        spawn(block, drops.block(original.name(), hoe, ThreadLocalRandom.current()));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void decay(LeavesDecayEvent event) {
        if (enabled(event.getBlock())) afterRemoval(event, event.getBlock());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void explode(EntityExplodeEvent event) {
        explode(event, event.getExplosionResult(), event.blockList());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void explode(BlockExplodeEvent event) {
        explode(event, event.getExplosionResult(), event.blockList());
    }

    private void explode(Cancellable event, ExplosionResult result, List<Block> blocks) {
        if (result != ExplosionResult.DESTROY && result != ExplosionResult.DESTROY_WITH_DECAY) return;
        if (blocks.isEmpty() || !enabled(blocks.getFirst())) return;
        for (var block : blocks) afterRemoval(event, block);
    }

    // Decay and explosions deliver a pre-change event. Only emit winning rolls if the block actually went away.
    private void afterRemoval(Cancellable event, Block block) {
        var type = block.getType();
        var ids = drops.block(type.name(), false, ThreadLocalRandom.current());
        if (ids.isEmpty()) return;
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!event.isCancelled() && block.getWorld().isChunkLoaded(block.getX() >> 4, block.getZ() >> 4)
                    && enabled(block) && block.getType() != type) spawn(block, ids);
        });
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDeath(EntityDeathEvent event) {
        if (!FarmingModule.enabled() || !Boolean.TRUE.equals(event.getEntity().getWorld().getGameRuleValue(GameRules.MOB_DROPS))) return;
        for (var id : FarmingDrops.mob(event.getEntityType().name(), ThreadLocalRandom.current())) event.getDrops().add(item(id));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onChestLoot(LootGenerateEvent event) {
        if (!FarmingModule.enabled() || !CHESTS.contains(event.getLootTable().getKey().asString())) return;
        for (var id : drops.chest(ThreadLocalRandom.current())) event.getLoot().add(item(id));
    }
}
