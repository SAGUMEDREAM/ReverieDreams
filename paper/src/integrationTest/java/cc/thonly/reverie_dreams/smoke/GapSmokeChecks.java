package cc.thonly.reverie_dreams.smoke;

import cc.thonly.reverie_dreams.paper.food.KanjuPotion;
import cc.thonly.reverie_dreams.paper.util.Ids;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.Arrays;
import java.util.List;

import static cc.thonly.reverie_dreams.smoke.OfudaSmokeChecks.rifts;

/** Loopback-only. Use server-supplied dialog choices and real use/drink packets. Position and damage on the server. */
final class GapSmokeChecks {
    private static final NamespacedKey VISITS = Ids.namespacedKey("gap/visits");
    private static final NamespacedKey CROSSED = Ids.namespacedKey("torii/crossed");
    private static final NamespacedKey RECORDS = Ids.namespacedKey("gap_recorder");
    private static final NamespacedKey INDEX = Ids.namespacedKey("gap_target_index");
    private static final NamespacedKey TICKS = Ids.namespacedKey("kanju_ticks");
    private static final NamespacedKey POINT = Ids.namespacedKey("kanju_point");
    private static final NamespacedKey WORLD = Ids.namespacedKey("kanju_world");
    private static final NamespacedKey HEALTH = Ids.namespacedKey("max_health_modifier");
    private final PlayerSmokeChecks tests;
    private final Player player;
    private final ProbeActions actions;
    private final boolean restart;
    private final Runnable complete;
    private final World home;
    private final Location start;
    private final Location destination;
    private int opened;

    GapSmokeChecks(PlayerSmokeChecks tests, Player player, ProbeActions actions, boolean restart, Runnable complete) {
        this.tests = tests;
        this.player = player;
        this.actions = actions;
        this.restart = restart;
        this.complete = complete;
        this.home = player.getWorld();
        this.start = new Location(home, 7.5, 142, 7.5);
        this.destination = new Location(Bukkit.getWorld(Ids.namespacedKey("gensokyo")), 11383.5, 768, 5015.5);
    }

    void start() {
        var visits = player.getPersistentDataContainer().getOrDefault(VISITS, PersistentDataType.LIST.strings(), List.of());
        check(visits.containsAll(List.of(home.getKey().toString(), destination.getWorld().getKey().toString())),
                "Gap ball has individual visit history in two dimensions");
        if (restart) {
            player.getInventory().setHeldItemSlot(8);
            check(saved(1, destination, true) && saved(4, start, true) && index() == 1,
                    "Five gap slots, both destinations and selected index survive restart");
            check(ticks() > 3000 && ticks() < 3600 && bound(start), "Kanju anchor and live ticks survive restart, left=" + ticks());
            move(destination);
            tests.next(8, this::damage);
            return;
        }
        player.getInventory().setHeldItemSlot(6);
        var ball = CraftEngineItems.byId(Ids.key("gap_ball")).buildBukkitItem();
        actions.use(ball, 5, () -> choices(this::homeSaved, "manage", "record/4"));
    }

    private void choices(Runnable after, String... steps) {
        if (steps.length == 0) after.run();
        else actions.choice(steps[0], 4, () -> choices(after, Arrays.copyOfRange(steps, 1, steps.length)));
    }

    private boolean saved(int slot, Location location, boolean enabled) {
        var data = held().getPersistentDataContainer().get(RECORDS, PersistentDataType.LIST.dataContainers());
        if (data == null || data.size() != 5) return false;
        var tag = data.get(slot);
        return tag.getOrDefault(Ids.namespacedKey("enable"), PersistentDataType.BOOLEAN, !enabled) == enabled
                && ("位置 " + slot).equals(tag.get(Ids.namespacedKey("name"), PersistentDataType.STRING))
                && location.getWorld().getKey().toString().equals(tag.get(Ids.namespacedKey("world"), PersistentDataType.STRING))
                && Arrays.equals(tag.get(Ids.namespacedKey("value"), PersistentDataType.INTEGER_ARRAY), xyz(location));
    }

    private void homeSaved() {
        check(index() == 4 && saved(4, start, true), "Dialog recorded slot 4 at player position and selected it");
        var ball = held().clone();
        player.getInventory().setItemInMainHand(new ItemStack(Material.STONE));
        actions.choice("delete/4", 5, () -> {
            check(held().getType() == Material.STONE && !held().getPersistentDataContainer().has(RECORDS),
                    "A stale gap choice cannot change the replacement item");
            move(destination);
            tests.next(8, () -> actions.use(ball, 4, () -> choices(this::selected,
                    "manage", "record/1", "main", "select/1")));
        });
    }

    private void selected() {
        check(index() == 1 && saved(1, destination, true) && saved(4, start, true),
                "Gap selection switched to the new world without overwriting slot 4");
        choices(() -> {
            check(index() == 4 && saved(1, destination, false), "Clearing the selected slot falls back to slot 4");
            choices(() -> {
                check(index() == 1 && saved(1, destination, true), "Gap target can be recorded and selected again");
                move(start);
                tests.next(8, this::access);
            }, "record/1", "main", "select/1");
        }, "manage", "delete/1");
    }

    private void access() {
        var data = player.getPersistentDataContainer();
        var visits = data.get(VISITS, PersistentDataType.LIST.strings());
        data.set(VISITS, PersistentDataType.LIST.strings(), List.of(home.getKey().toString()));
        data.remove(CROSSED);
        var base = home.getBlockAt(7, 141, 5);
        actions.click(held(), base, 1, 5, () -> {
            check(!player.hasCooldown(held()) && rifts(home).size() == 2, "Borrowed ball cannot bypass the dimension visit check");
            data.set(VISITS, PersistentDataType.LIST.strings(), visits);
            data.set(CROSSED, PersistentDataType.BYTE, (byte) 1);
            var ceiling = base.getRelative(0, 2, 0);
            ceiling.setType(Material.STONE);
            actions.click(held(), base, 1, 5, () -> {
                check(!player.hasCooldown(held()) && rifts(home).size() == 2, "Gap requires two replaceable blocks");
                ceiling.setType(Material.AIR);
                opened = Bukkit.getCurrentTick();
                actions.click(held(), base, 1, 5, () -> {
                    int left = player.getCooldown(held());
                    check(held().getAmount() == 1 && index() == 1 && left >= 85 && left <= 100
                            && rifts(home).size() == 4 && rifts(destination.getWorld()).size() == 2,
                            "One-way gap costs no item, has a 100 tick cooldown and no return portal, left=" + left);
                    move(base.getLocation().add(.5, 1, .5));
                    tests.next(player.getPortalCooldown() + 16, this::arrived);
                });
            });
        });
    }

    private void arrived() {
        var at = player.getLocation();
        check(at.getWorld() == destination.getWorld() && at.distanceSquared(destination) <= 18
                && at.getBlockY() == destination.getBlockY() && player.getPortalCooldown() > 0,
                "Single gap transfers to the saved destination with arrival cooldown");
        var inventory = player.getInventory();
        inventory.setItem(8, held().clone());
        inventory.setItemInMainHand(null);
        inventory.setHeldItemSlot(7);
        move(start);
        tests.next(8, () -> drink(() -> actions.use(new ItemStack(Material.MILK_BUCKET), 40, () -> {
            check(held().getType() == Material.BUCKET && cleared(), "Milk clears Kanju and returns a bucket");
            drink(() -> {
                inventory.setItemInOffHand(new ItemStack(Material.TOTEM_OF_UNDYING));
                player.getPersistentDataContainer().set(HEALTH, PersistentDataType.FLOAT, 2f);
                move(destination);
                tests.next(10, this::damage);
            });
        })));
    }

    private void drink(Runnable after) {
        actions.use(KanjuPotion.create(), 40, () -> {
            check(held().getType() == Material.GLASS_BOTTLE && bound(start) && ticks() >= 3580 && ticks() <= 3600,
                    "Drinkable Kanju returns the bottle and records 3600 game ticks, held=" + held().getType() + ", left=" + ticks());
            after.run();
        });
    }

    private void damage() {
        player.setInvulnerable(false);
        player.setNoDamageTicks(0);
        player.damage(200);
        tests.next(8, () -> {
            var inventory = player.getInventory();
            check(!player.isDead() && player.getHealth() == player.getAttribute(Attribute.MAX_HEALTH).getValue()
                    && player.getWorld() == home && player.getLocation().distanceSquared(start) < .01 && cleared(),
                    "Kanju cancels one lethal hit, restores maximum health and returns across worlds, health="
                            + player.getHealth() + ", world=" + player.getWorld().getKey() + ", left=" + ticks());
            check(inventory.getChestplate() != null && inventory.getChestplate().getType() == Material.ELYTRA
                    && player.getPersistentDataContainer().getOrDefault(HEALTH, PersistentDataType.FLOAT, 0f) == 2f,
                    "Cancelled death preserves equipment and auxiliary health");
            if (restart) {
                player.setInvulnerable(true);
                check(inventory.getItemInOffHand().isEmpty(), "Restored Kanju works without a totem");
                finish();
                return;
            }
            check(inventory.getItemInOffHand().getType() == Material.TOTEM_OF_UNDYING, "Kanju precedes vanilla totem consumption");
            player.setNoDamageTicks(0);
            player.damage(200);
            tests.next(5, this::totem);
        });
    }

    private void totem() {
        check(!player.isDead() && player.getInventory().getItemInOffHand().isEmpty() && cleared(),
                "Second lethal hit consumes the original totem normally");
        player.setInvulnerable(true);
        player.clearActivePotionEffects();
        player.setHealth(player.getAttribute(Attribute.MAX_HEALTH).getValue());
        tests.next(Math.max(1, 590 - (Bukkit.getCurrentTick() - opened)), () -> {
            check(rifts(home).size() == 4 && !player.hasCooldown(player.getInventory().getItem(8)),
                    "Ball rift outlives the item cooldown and is present at tick 590");
            tests.next(22, () -> {
                check(rifts(home).size() == 2 && rifts(destination.getWorld()).size() == 2,
                        "After 30 seconds only the earlier paired rift remains");
                drink(this::finish);
            });
        });
    }

    private void finish() {
        player.getInventory().setItem(7, null);
        player.getInventory().setHeldItemSlot(0);
        complete.run();
    }

    private boolean bound(Location at) {
        var data = player.getPersistentDataContainer();
        return at.getWorld().getKey().toString().equals(data.get(WORLD, PersistentDataType.STRING))
                && Arrays.equals(xyz(at), data.get(POINT, PersistentDataType.INTEGER_ARRAY));
    }

    private static int[] xyz(Location point) { return new int[]{point.getBlockX(), point.getBlockY(), point.getBlockZ()}; }
    private boolean cleared() {
        var data = player.getPersistentDataContainer();
        return !data.has(WORLD) && !data.has(POINT) && !data.has(TICKS);
    }

    private int ticks() { return player.getPersistentDataContainer().getOrDefault(TICKS, PersistentDataType.INTEGER, 0); }
    private int index() { return held().getPersistentDataContainer().getOrDefault(INDEX, PersistentDataType.INTEGER, -1); }
    private ItemStack held() { return player.getInventory().getItemInMainHand(); }
    private void check(boolean passed, String message) { tests.check(passed, message); }
    private void move(Location at) { if (!player.teleport(at)) throw new AssertionError("Cannot position gap player at " + at); }
}
