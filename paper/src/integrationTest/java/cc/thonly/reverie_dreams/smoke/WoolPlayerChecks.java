package cc.thonly.reverie_dreams.smoke;

import net.momirealms.craftengine.bukkit.api.CraftEngineBlocks;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import net.momirealms.craftengine.core.block.property.Property;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Furnace;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.FurnaceBurnEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

final class WoolPlayerChecks implements Listener {
    private static final String SLAB = "reverie_dreams:red_wool_slab";
    private static final String STAIRS = "reverie_dreams:blue_wool_stairs";
    private final PlayerSmokeChecks tests;
    private final JavaPlugin plugin;
    private final Player player;
    private final boolean restart;
    private final ProbeActions actions;
    private final Runnable done;
    private final Block slab, wet, stair, neighbour, fuel;
    private int burnTime;

    WoolPlayerChecks(PlayerSmokeChecks tests, JavaPlugin plugin, Player player, boolean restart, Runnable done) {
        this.tests = tests;
        this.plugin = plugin;
        this.player = player;
        this.restart = restart;
        this.actions = new ProbeActions(tests, player, restart);
        this.done = done;
        var world = player.getWorld();
        slab = world.getBlockAt(9, 142, 7);
        wet = world.getBlockAt(9, 142, 9);
        stair = world.getBlockAt(5, 142, 7);
        neighbour = stair.getRelative(BlockFace.SOUTH);
        fuel = world.getBlockAt(7, 142, 9);
    }

    void start() {
        player.getInventory().setHeldItemSlot(4);
        actions.arrive(() -> {
            if (restart) {
                combined();
                corner();
                check("true".equals(properties(wet, SLAB).get("waterlogged")), "waterlogged slab restored");
                breakAndCount(slab, SLAB, 2, () -> breakAndCount(neighbour, STAIRS, 1, () -> {
                    check("straight".equals(properties(stair, STAIRS).get("shape")), "corner after neighbour removed");
                    done.run();
                }));
            } else furnace();
        });
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBurn(FurnaceBurnEvent event) {
        if (event.getBlock().equals(fuel) && SmokeProbe.matches(event.getFuel(), SLAB, 1)) burnTime = event.getBurnTime();
    }

    private void furnace() {
        Bukkit.getPluginManager().registerEvents(this, plugin);
        fuel.setType(Material.FURNACE);
        var inventory = ((Furnace) fuel.getState()).getInventory();
        inventory.setSmelting(new ItemStack(Material.IRON_ORE));
        inventory.setFuel(item(SLAB));
        tests.next(8, () -> {
            HandlerList.unregisterAll(this);
            var current = (Furnace) fuel.getState();
            check(burnTime == 100 && current.getBurnTime() > 0 && current.getCookTime() > 0,
                    "actual burn event=" + burnTime + " remaining=" + current.getBurnTime());
            place(slab, SLAB, () -> {
                check("bottom".equals(properties(slab, SLAB).get("type")), "single slab");
                actions.click(item(SLAB), slab, 1, 5, () -> {
                    combined();
                    water();
                });
            });
        });
    }

    private void combined() {
        var properties = properties(slab, SLAB);
        check("double".equals(properties.get("type")) && "false".equals(properties.get("waterlogged"))
                && player.getInventory().getItemInMainHand().isEmpty(), "two slab items become one full block");
    }

    private void water() {
        for (var side : List.of(BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST))
            wet.getRelative(side).setType(Material.GLASS, false);
        wet.setType(Material.WATER, false);
        place(wet, SLAB, () -> {
            var properties = properties(wet, SLAB);
            check("true".equals(properties.get("waterlogged")) && "bottom".equals(properties.get("type")), "water retained");
            actions.steer("idle", 0, 45, 3, () -> place(stair, STAIRS, () -> {
                var first = properties(stair, STAIRS);
                check("south".equals(first.get("facing")) && "straight".equals(first.get("shape")), "straight south stair " + first);
                actions.steer("idle", 90, 45, 3, () -> place(neighbour, STAIRS, () -> {
                    corner();
                    done.run();
                }));
            }));
        });
    }

    private void corner() {
        var first = properties(stair, STAIRS);
        var second = properties(neighbour, STAIRS);
        check("west".equals(second.get("facing")) && "outer_right".equals(first.get("shape")),
                "south to west corner " + first + " / " + second);
    }

    private void place(Block block, String key, Runnable after) {
        actions.click(item(key), block.getRelative(BlockFace.DOWN), 1, 5, () -> {
            check(player.getInventory().getItemInMainHand().isEmpty(), "placed " + key);
            after.run();
        });
    }

    private void breakAndCount(Block block, String key, int count, Runnable after) {
        player.getInventory().setItemInMainHand(new ItemStack(Material.SHEARS));
        check(player.breakBlock(block), "break " + key);
        tests.next(3, () -> {
            var drops = block.getWorld().getNearbyEntitiesByType(Item.class, block.getLocation().toCenterLocation(), 2.5)
                    .stream().filter(item -> SmokeProbe.matches(item.getItemStack(), key, item.getItemStack().getAmount())).toList();
            int amount = drops.stream().mapToInt(item -> item.getItemStack().getAmount()).sum();
            check(amount == count && block.isEmpty(), "drop " + key + " x" + amount);
            drops.forEach(Item::remove);
            after.run();
        });
    }

    private Map<String, String> properties(Block block, String key) {
        var state = CraftEngineBlocks.getCustomBlockState(block);
        if (state == null || !state.owner().value().id().toString().equals(key))
            throw new AssertionError("Missing " + key + ", got " + block.getBlockData() + " / " + state);
        var result = new TreeMap<String, String>();
        state.propertyEntries().forEach((property, value) -> result.put(property.name(),
                Property.formatValue(property, value)));
        return result;
    }

    private static ItemStack item(String key) { return CraftEngineItems.byId(key).buildBukkitItem(); }
    private void check(boolean passed, String text) { tests.check(passed, "Wool " + text); }
}
