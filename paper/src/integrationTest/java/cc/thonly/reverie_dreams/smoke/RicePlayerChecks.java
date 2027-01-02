package cc.thonly.reverie_dreams.smoke;

import cc.thonly.reverie_dreams.paper.danmakucrafting.DanmakuCraftingModule;
import cc.thonly.reverie_dreams.paper.farming.FarmingModule;
import net.momirealms.craftengine.bukkit.api.CraftEngineBlocks;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import net.momirealms.craftengine.bukkit.api.event.CustomBlockBreakEvent;
import net.momirealms.craftengine.bukkit.api.event.CustomBlockPlaceEvent;
import net.momirealms.craftengine.core.util.Key;
import org.bukkit.Bukkit;
import org.bukkit.GameRules;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Farmland;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockGrowEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Collection;
import java.util.random.RandomGenerator;

import static cc.thonly.reverie_dreams.smoke.SmokeProbe.matches;

/** Exercise the seed, hoe/soil rules and actual vanilla fertilization path with a survival client. */
final class RicePlayerChecks implements Listener {
    private static final String NS = "reverie_dreams:";
    private static final String SEED = NS + "rice_seeds";
    private static final String PRODUCT = NS + "ingredient/rice";
    private final PlayerSmokeChecks tests;
    private final Player player;
    private final World world;
    private final Block soil, crop;
    private final ProbeActions actions;
    private final boolean restart;
    private final Runnable done;
    private boolean denyPlant, denyGrow, denyHarvest;
    private int places, grows, breaks;

    RicePlayerChecks(PlayerSmokeChecks tests, JavaPlugin plugin, Player player, boolean restart, Runnable done) {
        this.tests = tests;
        this.player = player;
        world = player.getWorld();
        soil = world.getBlockAt(7, 302, 9);
        crop = soil.getRelative(0, 1, 0);
        actions = new ProbeActions(tests, player, restart);
        this.restart = restart;
        this.done = done;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    @EventHandler public void place(CustomBlockPlaceEvent event) {
        if (event.getPlayer() != player || !event.bukkitBlock().equals(crop)) return;
        places++;
        if (denyPlant) event.setCancelled(true);
    }

    @EventHandler public void grow(BlockGrowEvent event) {
        if (!event.getBlock().equals(crop)) return;
        grows++;
        if (denyGrow) event.setCancelled(true);
    }

    @EventHandler public void harvest(CustomBlockBreakEvent event) {
        if (event.getPlayer() != player || !event.bukkitBlock().equals(crop)) return;
        breaks++;
        if (denyHarvest) event.setCancelled(true);
    }

    void start() {
        player.getInventory().setHeldItemSlot(4);
        player.getInventory().setItemInMainHand(ItemStack.empty());
        player.getInventory().setItemInOffHand(ItemStack.empty());
        world.setGameRule(GameRules.RANDOM_TICK_SPEED, 0);
        if (!restart) {
            for (int x = 4; x <= 10; x++) for (int z = 4; z <= 12; z++) {
                world.getBlockAt(x, 301, z).setType(Material.STONE, false);
            }
        }
        check(player.teleport(new Location(world, 7.5, 302, 6.5)), "survival player beside field");
        actions.arrive(restart ? this::restore : this::prepare);
    }

    private void prepare() {
        var matrix = new ItemStack[9];
        matrix[4] = item(PRODUCT, 1);
        check(matches(Bukkit.craftItem(matrix, world), SEED, 2), "one rice makes two plantable seeds");
        for (var id : new String[]{"ingredient/truffle", "magic_ice", "ice_scales", "toon_seeds", "grape_seeds",
                "ingredient/grape", "white_radish_seeds", "sweet_potato_seeds"}) {
            check(matches(item(NS + id, 1), NS + id, 1), "supplemental item " + id);
        }
        var module = DanmakuCraftingModule.service();
        check(module.monsterLoot(roll(35)).isEmpty(), "35/100 misses monster reward");
        var pair = module.monsterLoot(roll(34));
        check(pair.size() == 2 && matches(pair.getFirst(), NS + "power", 1) && matches(pair.getLast(), NS + "point", 2),
                "34/100 grants independent power and point amounts in 1..2");
        actions.click(item(SEED, 2), soil.getRelative(0, -1, 0), 1, 4, () -> {
            check(soil.isEmpty() && matches(held(), SEED, 2), "bare stone rejects seeds without charge");
            actions.click(item(NS + "paddy_field", 2), soil.getRelative(0, -1, 0), 1, 4, this::plant);
        });
    }

    private static RandomGenerator roll(int value) {
        return new RandomGenerator() {
            int count;
            @Override public long nextLong() { throw new AssertionError(); }
            @Override public int nextInt(int bound) {
                if (bound != 100) throw new AssertionError("Unexpected chance bound");
                return value;
            }
            @Override public int nextInt(int origin, int bound) {
                if (origin != 1 || bound != 3) throw new AssertionError("Unexpected amount bounds");
                return ++count;
            }
        };
    }

    private void plant() {
        FarmingModule.assertPaddyRoundTrip(soil.getBlockData());
        check(matches(held(), NS + "paddy_field", 1), "placed a permanently wet paddy");
        denyPlant = true;
        actions.click(item(SEED, 2), soil, 1, 4, () -> {
            check(places == 1 && crop.isEmpty() && matches(held(), SEED, 2), "cancelled seed placement refunded");
            denyPlant = false;
            actions.click(null, soil, 1, 4, this::fertilize);
        });
    }

    private void fertilize() {
        check(places == 2 && FarmingModule.age(crop) == 0 && matches(held(), SEED, 1), "seed consumed once");
        check(FarmingModule.sourceMoisture(crop) == 4 && FarmingModule.growthDenominator(crop) == 4,
                "isolated hydrated soil adds three");
        denyGrow = true;
        check(!FarmingModule.boneMeal(crop, 3) && grows == 1 && FarmingModule.age(crop) == 0,
                "cancelled growth cannot mutate the crop");
        denyGrow = false;
        actions.click(ItemStack.of(Material.BONE_MEAL, 3), crop, 1, 5, () -> {
            int age = FarmingModule.age(crop);
            check(grows == 2 && age >= 1 && age <= 3 && matches(held(), "minecraft:bone_meal", 2),
                    "one bone meal adds one to three stages age=" + age + " grows=" + grows + " held=" + held().getAmount());
            moisture();
            check(FarmingModule.advance(crop, 4) && FarmingModule.age(crop) == 4, "rice matures at four");
            denyHarvest = true;
            actions.click(ItemStack.empty(), crop, 1, 4, this::cancelled);
        });
    }

    private void moisture() {
        soil.setBlockData(CraftEngineBlocks.getBukkitBlockData(FarmingModule.paddyState(0)), false);
        check(FarmingModule.sourceMoisture(crop) == 2 && FarmingModule.growthDenominator(crop) == 8,
                "dry paddy reads persisted moisture even with wet display");
        soil.setBlockData(CraftEngineBlocks.getBukkitBlockData(FarmingModule.paddyState(7)), false);
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            if (x == 0 && z == 0) continue;
            var neighbor = soil.getRelative(x, 0, z);
            if (x == 0) {
                var farmland = (Farmland) Material.FARMLAND.createBlockData();
                farmland.setMoisture(7);
                neighbor.setBlockData(farmland, false);
            } else neighbor.setBlockData(FarmingModule.nativePaddyData(), false);
        }
        check(FarmingModule.sourceMoisture(crop) == 10 && FarmingModule.growthDenominator(crop) == 2,
                "mixed 3x3 field counts eight quarter-strength neighbors");
        var west = crop.getRelative(-1, 0, 0);
        var north = crop.getRelative(0, 0, -1);
        var diagonal = crop.getRelative(1, 0, 1);
        check(CraftEngineBlocks.place(west.getLocation(), Key.of(NS + "rice"), false)
                        && CraftEngineBlocks.place(north.getLocation(), Key.of(NS + "chill"), false)
                        && FarmingModule.sourceMoisture(crop) == 10, "single row and different crop do not penalize growth");
        CraftEngineBlocks.remove(north, null, false, false, true);
        check(CraftEngineBlocks.place(north.getLocation(), Key.of(NS + "rice"), false)
                        && FarmingModule.sourceMoisture(crop) == 5 && FarmingModule.growthDenominator(crop) == 4,
                "two axes with same species halve growth factor");
        CraftEngineBlocks.remove(north, null, false, false, true);
        check(CraftEngineBlocks.place(diagonal.getLocation(), Key.of(NS + "rice"), false)
                        && FarmingModule.sourceMoisture(crop) == 5, "diagonal alone halves growth factor");
        CraftEngineBlocks.remove(diagonal, null, false, false, true);
        CraftEngineBlocks.remove(west, null, false, false, true);
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            if (x != 0 || z != 0) soil.getRelative(x, 0, z).setType(Material.AIR, false);
        }
    }

    private void cancelled() {
        check(breaks == 1 && FarmingModule.age(crop) == 4 && drops().isEmpty(), "cancelled harvest leaves plant and drops nothing");
        denyHarvest = false;
        actions.click(null, crop, 1, 3, () -> {
            int seeds = 0, rice = 0;
            for (var drop : drops()) {
                var stack = drop.getItemStack();
                int amount = stack.getAmount();
                if (matches(stack, SEED, amount)) seeds += amount;
                else if (matches(stack, PRODUCT, amount)) rice += amount;
                else throw new AssertionError("Unexpected rice drop " + stack);
                drop.remove();
            }
            check(breaks == 2 && FarmingModule.age(crop) == 0 && seeds >= 2 && seeds <= 3 && rice >= 1 && rice <= 3,
                    "replant with full harvest seeds=" + seeds + " rice=" + rice);
            check(FarmingModule.advance(crop, 2) && FarmingModule.age(crop) == 2, "partly grown rice left for restart");
            finish();
        });
    }

    private void restore() {
        FarmingModule.assertPaddyRoundTrip(soil.getBlockData());
        check(FarmingModule.age(crop) == 2 && FarmingModule.inspect(crop).id().equals(NS + "rice")
                && FarmingModule.sourceMoisture(crop) == 4, "partial rice growth persisted on paddy");
        check(CraftEngineBlocks.remove(soil, player, false, true, true), "removed supporting paddy");
        tests.next(3, () -> {
            var loot = drops();
            check(crop.isEmpty() && loot.size() == 1 && matches(loot.iterator().next().getItemStack(), "minecraft:dirt", 1),
                    "support removal destroys immature crop with only one dirt drop");
            loot.forEach(Item::remove);
            soil.setType(Material.FARMLAND, false);
            player.getInventory().setItemInOffHand(item(SEED, 2));
            actions.click(ItemStack.empty(), soil, 1, true, 4, () -> {
                check(FarmingModule.age(crop) == 0 && matches(player.getInventory().getItemInOffHand(), SEED, 1)
                        && held().isEmpty(), "offhand planting on ordinary farmland");
                CraftEngineBlocks.remove(crop, null, false, false, true);
                soil.setType(Material.AIR, false);
                player.getInventory().setItemInOffHand(ItemStack.empty());
                finish();
            });
        });
    }

    private void finish() {
        HandlerList.unregisterAll(this);
        done.run();
    }

    private Collection<Item> drops() {
        return world.getNearbyEntitiesByType(Item.class, crop.getLocation().add(.5, .5, .5), 2.2);
    }

    private ItemStack held() { return player.getInventory().getItemInMainHand(); }
    private static ItemStack item(String id, int amount) { return CraftEngineItems.byId(Key.of(id)).buildBukkitItem().asQuantity(amount); }
    private void check(boolean ok, String message) { tests.check(ok, "Rice " + message); }
}
