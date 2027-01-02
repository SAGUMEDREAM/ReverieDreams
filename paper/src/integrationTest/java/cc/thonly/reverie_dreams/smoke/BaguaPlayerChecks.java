package cc.thonly.reverie_dreams.smoke;

import cc.thonly.reverie_dreams.paper.specialweapons.SpecialWeaponsModule;
import cc.thonly.reverie_dreams.paper.specialweapons.WeaponMaintenance;
import cc.thonly.reverie_dreams.paper.util.Ids;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Cow;
import org.bukkit.entity.Husk;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.SmallFireball;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;

import static cc.thonly.reverie_dreams.paper.specialweapons.SpecialWeaponsModule.id;
import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.damage;
import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.item;
import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.max;
import static io.papermc.paper.datacomponent.DataComponentTypes.CONSUMABLE;
import static io.papermc.paper.datacomponent.DataComponentTypes.DAMAGE;
import static org.bukkit.persistence.PersistentDataType.FLOAT;
import static org.bukkit.persistence.PersistentDataType.INTEGER;
import static org.bukkit.persistence.PersistentDataType.STRING;

final class BaguaPlayerChecks implements Listener {
    private static final String FURNACE = "reverie_dreams:bagua_furnace";
    private static final NamespacedKey OWNER = Ids.namespacedKey("bagua_owner");
    private static final NamespacedKey AGE = Ids.namespacedKey("bagua_age");
    private static final NamespacedKey YAW = Ids.namespacedKey("bagua_yaw");
    private static final NamespacedKey PITCH = Ids.namespacedKey("bagua_pitch");
    private final PlayerSmokeChecks tests;
    private final JavaPlugin plugin;
    private final Player player;
    private final ProbeActions actions;
    private final boolean restart;
    private final Runnable complete;
    private final World world;
    private final Location center, remote;
    private final Difficulty difficulty;
    private final List<Integer> pulses = new ArrayList<>();
    private boolean cancelNext;
    private int shots;
    private double width;
    private boolean persistent;
    private Cow direct, near, far;
    private Husk victim, behind;
    private ItemDisplay furnace;
    private String source;

    BaguaPlayerChecks(PlayerSmokeChecks tests, JavaPlugin plugin, Player player, boolean restart, Runnable complete) {
        this.tests = tests;
        this.plugin = plugin;
        this.player = player;
        this.restart = restart;
        this.complete = complete;
        actions = new ProbeActions(tests, player, restart);
        world = player.getWorld();
        difficulty = world.getDifficulty();
        center = center(world);
        // Chunk +32 must remain unloaded for the kitchen/beer restart fixtures.
        remote = center.clone().subtract(512, 0, 0);
        remote.setYaw(-37);
        remote.setPitch(12);
    }

    private static Location center(World world) { return new Location(world, 7.5, 213, 6.5, 0, 0); }

    void start() {
        player.getInventory().setHeldItemSlot(0);
        if (restart) {
            visitRemote(this::restored);
            return;
        }
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        world.setDifficulty(Difficulty.NORMAL);
        player.getInventory().clear();
        player.getInventory().setChestplate(new ItemStack(Material.ELYTRA));
        for (int x = 5; x <= 10; x++) for (int z = 5; z <= 15; z++)
            world.getBlockAt(x, 212, z).setType(Material.STONE, false);
        check(player.teleport(center), "test platform");
        var item = SpecialWeaponsModule.service().create(FURNACE);
        check(id(item).equals(FURNACE) && max(item) == 200 && damage(item) == 0 && item.getAmount() == 1
                && item.getData(CONSUMABLE).consumeSeconds() == 2, "single 200-use, 40-tick carrier");
        var worn = item.clone();
        worn.setData(DAMAGE, 100);
        var preview = SpecialWeaponsModule.service().repairs().preview(worn, item("power_block").asQuantity(3));
        check(preview != null && preview.materials() == 2 && damage(preview.result()) == 0
                && SpecialWeaponsModule.service().repairs().preview(worn, item("dream_crystal_fragment")) == null,
                "two Power blocks at anvil, fragments reserved for table");
        tests.next(5, () -> {
            cancelNext = true;
            actions.use(item, 4, this::cancelled);
        });
    }

    @EventHandler
    public void launching(ProjectileLaunchEvent event) {
        if (!(event.getEntity() instanceof SmallFireball ball) || !player.equals(ball.getShooter())) return;
        shots++;
        width = ball.getWidth();
        persistent = ball.isPersistent();
        if (cancelNext) {
            cancelNext = false;
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void hurt(EntityDamageByEntityEvent event) {
        if (!event.getEntity().equals(victim)) return;
        var origin = event.getDamageSource();
        source = origin.getDamageType().getKey().asString() + "/" + event.getDamage() + "/"
                + player.equals(origin.getCausingEntity()) + "/" + furnace.equals(origin.getDirectEntity());
        pulses.add(Bukkit.getCurrentTick());
    }

    private <M extends Mob> M target(Class<M> type, double x, double y, double z) {
        return world.spawn(center.clone().add(x, y, z), type, mob -> {
            mob.setAI(false);
            mob.setGravity(false);
            mob.setSilent(true);
            mob.setRemoveWhenFarAway(false);
            if (mob instanceof Husk husk) husk.setAdult();
            mob.getAttribute(Attribute.MAX_HEALTH).setBaseValue(120);
            mob.getAttribute(Attribute.ARMOR).setBaseValue(0);
            mob.setHealth(120);
        });
    }

    private void cancelled() {
        check(shots == 1 && !cancelNext && damage(held()) == 0 && !player.hasCooldown(held()),
                "cancelled launch costs nothing");
        direct = target(Cow.class, 0, .8, 4);
        near = target(Cow.class, 1.55, .8, 4);
        far = target(Cow.class, -2.95, .8, 4);
        actions.use(null, 6, this::impact);
    }

    private void impact() {
        check(shots == 2 && width == .5 && !persistent && damage(held()) == 1 && player.hasCooldown(held())
                && player.getCooldown(held()) <= 20 && !player.hasActiveItem(), "nonpersistent .5 fireball, wear and cooldown");
        check(direct.getHealth() == 115 && direct.getFireTicks() > 25 && direct.getFireTicks() <= 40
                && near.getHealth() > 117 && near.getHealth() <= 119.5 && near.getFireTicks() > 0
                && far.getHealth() == 120 && far.getFireTicks() <= 0 && player.getFireTicks() <= 0,
                "direct/splash/outside HP " + direct.getHealth() + "/" + near.getHealth() + "/" + far.getHealth()
                        + " burn=" + direct.getFireTicks());
        direct.remove();
        near.remove();
        far.remove();
        actions.use(null, 3, () -> {
            check(shots == 2 && damage(held()) == 1, "cooldown blocks rapid repeat");
            tests.next(16, this::block);
        });
    }

    private void block() {
        var block = center.clone().add(0, 1, 3).getBlock();
        block.setType(Material.STONE, false);
        near = target(Cow.class, 1.6, .8, 2.5);
        actions.click(null, block, 2, 6, () -> {
            check(shots == 3 && near.getHealth() < 120 && block.getRelative(0, 0, -1).isEmpty()
                    && block.getType() == Material.STONE && damage(held()) == 2, "use on block splashes without placing fire");
            near.remove();
            block.setType(Material.AIR, false);
            player.setCooldown(held(), 0);
            player.getInventory().setItemInOffHand(held());
            player.getInventory().setItemInMainHand(null);
            player.setGameMode(GameMode.CREATIVE);
            actions.useOffHand(5, this::offHand);
        });
    }

    private void offHand() {
        var item = player.getInventory().getItemInOffHand();
        check(shots == 4 && damage(item) == 2 && player.hasCooldown(item), "creative offhand fires without wear");
        player.setCooldown(item, 0);
        player.setGameMode(GameMode.SURVIVAL);
        actions.input("sneak", 3, () -> actions.useOffHand(6, () -> {
            check(player.hasActiveItem() && player.getActiveItemUsedTime() < 40, "offhand started charging");
            actions.input("release", 4, this::early);
        }));
    }

    private void early() {
        var off = player.getInventory().getItemInOffHand();
        check(!player.hasActiveItem() && damage(off) == 2 && !player.hasCooldown(off)
                && furnaces(center).isEmpty(), "early release has no cost or deployment");
        player.getInventory().setItemInMainHand(off);
        player.getInventory().setItemInOffHand(null);
        actions.use(null, 5, () -> actions.input("next_slot", 42, () -> {
            check(!player.hasActiveItem() && damage(player.getInventory().getItem(0)) == 2
                    && furnaces(center).isEmpty(), "hotbar switch cancels charge");
            player.getInventory().setHeldItemSlot(0);
            actions.use(null, 6, () -> {
                check(player.hasActiveItem(), "main hand starts");
                actions.input("stand", 23, () -> {
                    check(!player.isSneaking() && player.hasActiveItem() && furnaces(center).isEmpty()
                            && damage(held()) == 2, "can stand and keep charging, no early spawn");
                    tests.next(15, this::deployed);
                });
            });
        }));
    }

    private void deployed() {
        furnace = only(center);
        var at = furnace.getLocation();
        int age = age(furnace);
        check(!player.hasActiveItem() && id(held()).equals(FURNACE) && damage(held()) == 12
                && player.getCooldown(held()) > 760 && player.getCooldown(held()) <= 800,
                "deployment adds ten damage and forty seconds cooldown");
        check(at.distance(center.clone().add(0, player.getEyeHeight() - .8, 1.1)) < .01
                && age > 0 && age < 18 && parts(at) == 13 && furnace.isPersistent(),
                "fires without a target, correct eye-relative origin and 13 transient parts age=" + age);
        player.setCooldown(held(), 0);
        wall(Material.STONE);
        behind = target(Husk.class, 0, .65, 8);
        direct = target(Cow.class, 0, .8, 3);
        tests.next(23, () -> {
            check(behind.getHealth() == 120 && direct.getHealth() == 120, "wall blocks beam, cow is excluded");
            wall(Material.AIR);
            victim = behind;
            tests.next(34, this::pierce);
        });
    }

    private void wall(Material type) {
        for (int x = 6; x <= 8; x++) for (int y = 213; y <= 216; y++)
            world.getBlockAt(x, y, 11).setType(type, false);
    }

    private void pierce() {
        check(pulses.size() >= 3 && pulses.size() <= 4 && victim.getHealth() == 120 - 8 * pulses.size()
                && direct.getHealth() == 120 && "reverie_dreams:danmaku_generic/8.0/true/true".equals(source),
                "pulse damage with owner and direct entity " + pulses + " hp=" + victim.getHealth() + " source=" + source);
        for (int i = 1; i < pulses.size(); i++)
            check(pulses.get(i) - pulses.get(i - 1) == 10, "ten ticks between beam hits");
        victim.remove();
        direct.remove();
        pulses.clear();
        victim = target(Husk.class, 6, 4, 1.1);
        float yaw = angle(furnace, YAW);
        float pitch = angle(furnace, PITCH);
        tests.next(1, () -> {
            float dy = angle(furnace, YAW) - yaw;
            float dp = angle(furnace, PITCH) - pitch;
            check(Math.abs(dy + 8) < .01 && Math.abs(dp + 6) < .01, "dead target replaced immediately, yaw/pitch " + dy + "/" + dp);
            tests.next(26, this::tracking);
        });
    }

    private void tracking() {
        check(Math.abs(angle(furnace, YAW) + 90) < .1 && angle(furnace, PITCH) < -20
                && !pulses.isEmpty() && victim.getHealth() < 120, "tracked elevated enemy after turn");
        victim.remove();
        victim = null;
        furnace.remove();
        tests.next(3, () -> {
            check(parts(center) == 0, "external removal cleans beam");
            var last = held();
            last.setData(DAMAGE, 199);
            player.getInventory().setItemInOffHand(last);
            player.getInventory().setItemInMainHand(null);
            center.clone().add(0, 1, 1).getBlock().setType(Material.STONE, false);
            actions.input("sneak", 4, () -> actions.useOffHand(45, this::lastUse));
        });
    }

    private void lastUse() {
        var item = player.getInventory().getItemInOffHand();
        var saved = only(center);
        check(WeaponMaintenance.disabled(item) && damage(item) == 200 && item.getAmount() == 1
                && player.getCooldown(item) > 760, "last point deploys and keeps broken furnace in off hand");
        double z = saved.getLocation().getZ();
        check(Math.abs(z - (center.getZ() - .05)) < .001 && parts(center) == 13, "near wall retracts muzzle z=" + z);
        player.setCooldown(item, 0);
        actions.useOffHand(5, () -> {
            check(!player.hasActiveItem() && furnaces(center).size() == 1, "broken carrier cannot restart");
            player.getInventory().setItem(8, item);
            player.getInventory().setItemInOffHand(null);
            visitRemote(this::reserve);
        });
    }

    private void visitRemote(Runnable ready) {
        // The main probe can run longer than a furnace lives. Keep the second chunk unloaded until rejoin.
        var requested = world.getChunkAtAsync(remote, !restart);
        waitFor(240, () -> {
            if (!requested.isDone()) return false;
            check(requested.join() != null, "isolated persisted chunk loaded");
            return true;
        }, () -> {
            remote.clone().add(0, -1, 0).getBlock().setType(Material.STONE, false);
            var arrival = player.teleportAsync(remote);
            waitFor(240, () -> {
                if (!arrival.isDone()) return false;
                check(arrival.join(), "player arrived in remote chunk");
                return true;
            }, () -> tests.next(24, ready));
        });
    }

    private void waitFor(int ticks, BooleanSupplier condition, Runnable after) {
        if (condition.getAsBoolean()) after.run();
        else if (ticks <= 0) throw new AssertionError("Bagua remote chunk timeout");
        else tests.next(1, () -> waitFor(ticks - 1, condition, after));
    }

    private void reserve() {
        player.setGameMode(GameMode.CREATIVE);
        actions.input("sneak", 3, () -> actions.use(item("bagua_furnace"), 45, () -> {
            var saved = only(remote);
            check(damage(held()) == 0 && player.hasCooldown(held()) && parts(remote) == 13
                    && angle(saved, YAW) == -37 && angle(saved, PITCH) == 12,
                    "creative deployment, separate loaded chunk");
            var data = player.getPersistentDataContainer();
            data.set(OWNER, STRING, saved.getUniqueId().toString());
            data.set(AGE, INTEGER, age(saved));
            data.set(PITCH, FLOAT, angle(saved, PITCH));
            data.set(YAW, FLOAT, angle(saved, YAW));
            player.getInventory().setItemInMainHand(null);
            player.setGameMode(GameMode.SURVIVAL);
            actions.input("stand", 3, () -> {
                var home = player.teleportAsync(center);
                waitFor(240, () -> home.isDone() && home.join(), () -> {
                    HandlerList.unregisterAll(this);
                    world.setDifficulty(difficulty);
                    complete.run();
                });
            });
        }));
    }

    static void offline(World world, BiConsumer<Boolean, String> check) {
        var center = center(world);
        var all = furnaces(center);
        check.accept(all.size() == 1 && Bukkit.getOnlinePlayers().isEmpty(), "Bagua restored one furnace without owner");
        var saved = all.getFirst();
        int age = age(saved);
        check.accept(age > 50 && age < 600 && parts(center) == 0 && saved.isTicking(),
                "Bagua advances without owner but does not fire, age=" + age);
    }

    private void restored() {
        var saved = only(remote);
        var data = player.getPersistentDataContainer();
        var item = player.getInventory().getItem(8);
        check(FURNACE.equals(id(item)) && damage(item) == 200 && WeaponMaintenance.disabled(item),
                "depleted furnace kept through restart");
        int age = age(saved);
        check(saved.getUniqueId().toString().equals(data.get(OWNER, STRING)) && age > data.get(AGE, INTEGER)
                && angle(saved, YAW) == data.get(YAW, FLOAT) && angle(saved, PITCH) == data.get(PITCH, FLOAT)
                && parts(remote) == 13, "loaded original identity, angles and age, one reconstructed beam age=" + age);
        tests.next(600 - age, () -> {
            check(saved.isValid() && age(saved) == 600, "active exactly through tick 600, age=" + age(saved));
            tests.next(2, () -> {
                check(!saved.isValid() && parts(remote) == 0 && furnaces(remote).isEmpty(), "expires without orphan parts");
                complete.run();
            });
        });
    }

    private static int age(ItemDisplay item) { return item.getPersistentDataContainer().getOrDefault(AGE, INTEGER, -1); }
    private static float angle(ItemDisplay item, NamespacedKey key) {
        return item.getPersistentDataContainer().getOrDefault(key, FLOAT, Float.NaN);
    }

    private ItemDisplay only(Location at) {
        var all = furnaces(at);
        check(all.size() == 1, "exactly one deployed furnace at " + at.getBlockX() + ", found " + all.size());
        var item = all.getFirst();
        check(player.getUniqueId().toString().equals(item.getPersistentDataContainer().get(OWNER, STRING)), "matched owner UUID");
        return item;
    }

    private static List<ItemDisplay> furnaces(Location at) {
        return at.getWorld().getNearbyEntitiesByType(ItemDisplay.class, at, 4).stream()
                .filter(item -> FURNACE.equals(id(item.getItemStack()))).toList();
    }

    private static long parts(Location at) {
        return at.getWorld().getNearbyEntitiesByType(BlockDisplay.class, at, 4).stream()
                .filter(part -> !part.isPersistent() && part.getBrightness() != null).count();
    }

    private ItemStack held() { return player.getInventory().getItemInMainHand(); }

    private void check(boolean success, String message) {
        if (!success) message += " [held=" + id(held()) + ",damage=" + damage(held()) + ",shots=" + shots
                + ",active=" + player.hasActiveItem() + ",sneaking=" + player.isSneaking()
                + ",parts=" + parts(center) + ",off=" + id(player.getInventory().getItemInOffHand()) + "]";
        tests.check(success, "Bagua " + message);
    }
}
