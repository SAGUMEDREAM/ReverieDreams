package cc.thonly.reverie_dreams.smoke;

import cc.thonly.reverie_dreams.paper.danmaku.BoundDanmaku;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuModule;
import cc.thonly.reverie_dreams.paper.util.Ids;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Cow;
import org.bukkit.entity.Item;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Pig;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityPlaceEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;

import java.util.List;
import java.util.function.DoubleConsumer;

import static cc.thonly.reverie_dreams.paper.specialweapons.SpecialWeaponsModule.id;
import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.damage;
import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.item;
import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.max;
import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.plan;
import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.upgraded;
import static io.papermc.paper.datacomponent.DataComponentTypes.DAMAGE;
import static org.bukkit.persistence.PersistentDataType.BYTE_ARRAY;
import static org.bukkit.persistence.PersistentDataType.INTEGER;
import static org.bukkit.persistence.PersistentDataType.STRING;

/** Real player input controls the carrier. A second loopback client exercises the non-owner path. */
final class BroomPlayerChecks implements Listener {
    private static final String BROOM = "reverie_dreams:magic_broom";
    private static final String MODEL = "reverie_dreams:holder/magic_broom_display";
    private static final Component NAME = Component.text("Named broom");
    private static final NamespacedKey OWNER = Ids.namespacedKey("broom_owner");
    private static final NamespacedKey STACK = Ids.namespacedKey("broom_item");
    private static final NamespacedKey WEAR = Ids.namespacedKey("broom_damage_tick");
    private static final NamespacedKey FLIGHT = Ids.namespacedKey("touhou_people_can_fly");
    private final PlayerSmokeChecks tests;
    private final JavaPlugin plugin;
    private final Player player;
    private final ProbeActions actions;
    private final boolean restart;
    private final Runnable complete;
    private final World world;
    private final Location base, point;
    private Player guest;
    private Cow victim;
    private Pig pig;
    private boolean critical, cancelPlacement, cancelDrop, guestClicked;
    private double dealt;
    private int hits;
    private ItemStack original;

    BroomPlayerChecks(PlayerSmokeChecks tests, JavaPlugin plugin, Player player, boolean restart, Runnable complete) {
        this.tests = tests;
        this.plugin = plugin;
        this.player = player;
        this.restart = restart;
        this.complete = complete;
        actions = new ProbeActions(tests, player, restart);
        world = player.getWorld();
        base = new Location(world, 7.5, 210, 6.5, 0, 0);
        point = base.clone().add(0, 0, 2);
    }

    void start() {
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        var inv = player.getInventory();
        inv.setHeldItemSlot(0);
        for (int x = 3; x <= 13; x++) for (int z = 3; z <= 15; z++)
            world.getBlockAt(x, 209, z).setType(Material.STONE, false);
        for (int x = 4; x <= 10; x++) for (int y = 210; y <= 214; y++)
            world.getBlockAt(x, y, 13).setType(Material.STONE, false);
        check(player.teleport(base), "test position");
        if (restart) {
            inv.setHeldItemSlot(3);
            tests.next(5, this::restored);
            return;
        }
        inv.clear();
        inv.setChestplate(new ItemStack(Material.ELYTRA));
        melee(0, () -> melee(2, () -> melee(10, this::collision)));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void hit(EntityDamageByEntityEvent event) {
        if (!event.getDamager().equals(player) || !event.getEntity().equals(victim)) return;
        dealt = event.getDamage();
        critical = event.isCritical();
        hits++;
    }

    @EventHandler
    public void place(EntityPlaceEvent event) {
        if (cancelPlacement && event.getEntity() instanceof Pig) {
            event.setCancelled(true);
            cancelPlacement = false;
        }
    }

    @EventHandler
    public void drop(ItemSpawnEvent event) {
        if (cancelDrop && id(event.getEntity().getItemStack()).equals(BROOM)) {
            event.setCancelled(true);
            cancelDrop = false;
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void guest(PlayerInteractEntityEvent event) {
        if (event.getPlayer().equals(guest) && event.getRightClicked().equals(pig)) guestClicked = event.isCancelled();
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void guestAt(PlayerInteractAtEntityEvent event) { guest(event); }

    private void melee(int distance, Runnable after) {
        var weapon = item("magic_broom");
        check(max(weapon) == 600 && damage(weapon) == 0, "original durability");
        player.getInventory().setItemInMainHand(weapon);
        check(player.teleport(distance == 0 ? base : base.clone().add(0, .75, 0)), "ready to attack");
        victim = world.spawn(point, Cow.class, mob -> {
            mob.setAI(false);
            mob.setSilent(true);
            mob.getAttribute(Attribute.MAX_HEALTH).setBaseValue(100);
            mob.setHealth(100);
        });
        tests.next(22, () -> {
            hits = 0;
            // The loopback client sends no physics movement. A fall counter alone leaves the rider grounded.
            var attacker = ((CraftPlayer) player).getHandle();
            attacker.setOnGround(distance == 0);
            player.setFallDistance(distance);
            check(attacker.onGround() == (distance == 0) && !attacker.onClimbable()
                    && !attacker.isInWater() && !attacker.isFallFlying(), "attack stance at " + distance);
            player.attack(victim);
            double bonus = distance == 0 ? 0 : 2 + .5 * Math.min(distance, 6);
            double expected = (4 + bonus) * (critical ? 1.5 : 1);
            check(hits == 1 && Math.abs(dealt - expected) < .01 && Math.abs(100 - victim.getHealth() - expected) < .01
                    && damage(held()) == 1, "fall=" + distance + " damage=" + dealt + " expected=" + expected);
            victim.remove();
            attacker.setOnGround(true);
            player.setFallDistance(0);
            if (distance > 0) check(player.teleport(base), "return to floor");
            after.run();
        });
    }

    private void collision() {
        point.getBlock().setType(Material.STONE, false);
        click(item("magic_broom"), () -> {
            check(brooms().isEmpty() && models().isEmpty() && id(held()).equals(BROOM), "occupied space does not consume");
            point.getBlock().setType(Material.AIR, false);
            cancelPlacement = true;
            click(null, () -> {
                check(!cancelPlacement && brooms().isEmpty() && id(held()).equals(BROOM), "cancelled placement leaves stack");
                var broken = item("magic_broom");
                broken.setData(DAMAGE, 600);
                click(broken, () -> {
                    check(brooms().isEmpty() && damage(held()) == 600, "broken stack rejected");
                    bind();
                });
            });
        });
    }

    private void bind() {
        var rules = DanmakuModule.service().rules();
        var broom = item("magic_broom");
        broom.setData(DAMAGE, 11);
        broom.editMeta(meta -> meta.displayName(NAME));
        broom.addUnsafeEnchantment(Enchantment.SHARPNESS, 2);
        var bound = BoundDanmaku.with(broom, upgraded(), rules);
        var preview = plan(bound, item("power_block"));
        check(preview != null && preview.recipeId().endsWith("/refill_full") && damage(preview.output()) == 11
                && damage(BoundDanmaku.read(preview.output(), rules)) == 0, "bound Power reserved for ammo");
        actions.input("sneak", 3, () -> click(bound, () -> {
            var round = BoundDanmaku.read(held(), rules);
            check(brooms().isEmpty() && round != null && damage(round) == max(round) && damage(held()) == 11,
                    "forced cast takes priority and never places");
            original = held().clone();
            actions.input("stand", 4, () -> click(null, this::placed));
        }));
    }

    private void click(ItemStack item, Runnable after) {
        actions.click(item, point.clone().subtract(0, 1, 0).getBlock(), 1, 5, after);
    }

    private void placed() {
        pig = only();
        check(held().isEmpty() && stored().equals(original) && pig.isInvisible() && pig.isPersistent()
                && pig.getHealth() == 40 && pig.getAttribute(Attribute.FLYING_SPEED).getBaseValue() == .15
                && pig.getLocation().distance(point) < .01 && wear() == 0, "placed once with exact identity, position and attributes");
        checkModel();
        guest = Bukkit.getPlayerExact("RDGuest");
        check(guest != null && guest.getAddress().getAddress().isLoopbackAddress(), "second loopback player available");
        guest.setInvulnerable(true);
        check(guest.teleport(point.clone().add(2, 0, 0)), "visitor approached");
        tests.next(7, () -> actions.interact(null, pig, true, 4, this::denied));
    }

    private void denied() {
        check(guestClicked && !guest.isInsideVehicle() && pig.isEmpty() && !pig.addPassenger(guest),
                "visitor interaction and direct mount denied");
        guest.attack(pig);
        guest.setSneaking(true);
        guest.attack(pig);
        check(pig.isValid() && pig.getHealth() == 40 && drops().isEmpty(), "visitor cannot damage or recover");
        guest.setSneaking(false);
        player.setGameMode(GameMode.CREATIVE);
        actions.interact(null, pig, 5, this::ride);
    }

    private void ride() {
        check(player.getVehicle() == pig && !pig.hasGravity() && pig.getPassengers().size() == 1
                && player.getPersistentDataContainer().has(FLIGHT), "owner mounted once and flight trigger was recorded");
        actions.steer("forward", 0, 0, 17, () -> {
            var here = pig.getLocation();
            check(here.getZ() > 12.45 && here.getZ() < 12.61 && Math.abs(here.getY() - 210) < .1,
                    "forward collision z=" + here.getZ());
            actions.steer("up", 0, 0, 18, () -> {
                check(pig.getY() > 219 && pig.getZ() < 12.61, "jump climbs above wall");
                actions.steer("forward", 0, -45, 16, () -> climb(here));
            });
        });
    }

    private void climb(Location wall) {
        var high = pig.getLocation();
        check(high.getY() > 223 && high.getZ() > wall.getZ() + 7 && Math.abs(pig.getPitch() + 22.5) < .1,
                "look up and fly over wall " + high.toVector());
        check(wear() == 0 && stored().equals(original), "creative has no wear after 50+ ticks");
        actions.steer("forward", 0, 0, 16, () -> sample(normal ->
                actions.steer("boost", 0, 0, 16, () -> sample(boost -> {
                    check(normal > .71 && normal < .78 && boost > 1.29 && boost < 1.37,
                            "normal and boosted speed " + normal + "/" + boost);
                    var level = pig.getLocation();
                    actions.steer("forward", 0, 45, 12, () -> dive(level));
                }))));
    }

    private void sample(DoubleConsumer result) {
        double z = pig.getZ();
        tests.next(5, () -> result.accept((pig.getZ() - z) / 5));
    }

    private void dive(Location level) {
        check(pig.getY() < level.getY() - 2 && Math.abs(pig.getPitch() - 22.5) < .1, "look down to dive");
        var x = pig.getX();
        actions.steer("left", 0, 0, 16, () -> {
            check(pig.getX() > x + 3, "lateral flight");
            actions.steer("idle", 0, 0, 34, () -> {
                var stop = pig.getLocation();
                tests.next(5, () -> {
                    check(stop.distance(pig.getLocation()) < .01 && stored().equals(original), "hover with drag");
                    player.setGameMode(GameMode.SURVIVAL);
                    tests.next(39, () -> {
                        check(wear() == 39 && damage(stored()) == 11, "no wear before tick forty");
                        tests.next(1, this::worn);
                    });
                });
            });
        });
    }

    private void worn() {
        check(wear() == 0 && damage(stored()) == 12 && player.getVehicle() == pig,
                "one use lost after exactly forty survival ticks");
        actions.input("sneak", 5, () -> {
            check(!player.isInsideVehicle() && pig.isEmpty() && pig.hasGravity(), "sneak dismount restores gravity");
            int partial = wear();
            actions.input("stand", 6, () -> {
                check(wear() == partial && pig.getHealth() == 40, "unoccupied wear paused");
                check(player.teleport(base) && pig.teleport(point), "returned to restart platform");
                pig.setVelocity(new Vector());
                actions.interact(null, pig, 13, () -> actions.input("sneak", 5, this::save));
            });
        });
    }

    private void save() {
        check(pig.isEmpty() && wear() > 10 && wear() < 35 && damage(stored()) == 12,
                "saved partial wear " + wear());
        var data = player.getPersistentDataContainer();
        data.set(OWNER, STRING, pig.getUniqueId().toString());
        data.set(STACK, BYTE_ARRAY, stored().serializeAsBytes());
        data.set(WEAR, INTEGER, wear());
        actions.input("stand", 5, () -> {
            check(player.teleport(base), "safe logout");
            HandlerList.unregisterAll(this);
            complete.run();
        });
    }

    private void restored() {
        pig = only();
        var data = player.getPersistentDataContainer();
        original = ItemStack.deserializeBytes(data.get(STACK, BYTE_ARRAY));
        check(data.get(OWNER, STRING).equals(pig.getUniqueId().toString()) && data.get(WEAR, INTEGER) == wear()
                && original.equals(stored()) && pig.hasGravity() && pig.isEmpty()
                && original.getEnchantmentLevel(Enchantment.SHARPNESS) == 2 && BoundDanmaku.has(original)
                && NAME.equals(original.getItemMeta().displayName()), "identity, name, enchantments, binding and partial wear restored");
        checkModel();
        actions.interact(null, pig, 5, () -> {
            check(player.getVehicle() == pig && wear() > data.get(WEAR, INTEGER) && wear() < 40, "owner can remount");
            tests.next(40 - wear(), () -> {
                check(wear() == 0 && damage(stored()) == 13, "partial wear resumed through restart");
                actions.input("sneak", 5, this::recover);
            });
        });
    }

    private void recover() {
        check(pig.isEmpty() && player.teleport(base), "in position for recovery");
        actions.input("stand", 3, () -> actions.input("sneak", 5, this::cancelRecovery));
    }

    private void cancelRecovery() {
        check(player.isSneaking() && held().isEmpty(), "owner crouches with empty hand after dismount");
        original.setData(DAMAGE, 13);
        cancelDrop = true;
        player.attack(pig);
        check(!cancelDrop && pig.isValid() && drops().isEmpty() && original.equals(stored()),
                "cancelled return keeps rider item and permits retry");
        tests.next(12, () -> {
            player.attack(pig);
            tests.next(2, () -> {
                var dropped = onlyDrop();
                check(original.equals(dropped.getItemStack()) && !pig.isValid() && models().isEmpty(),
                        "owner's direct sneak hit returns the exact worn item once");
                dropped.remove();
                actions.input("stand", 3, this::death);
            });
        });
    }

    private void death() {
        var item = item("magic_broom");
        item.setData(DAMAGE, 41);
        player.setGameMode(GameMode.CREATIVE);
        click(item, () -> {
            pig = only();
            check(held().equals(item), "creative placement preserves held item");
            pig.damage(80);
            tests.next(3, () -> {
                var dropped = onlyDrop();
                check(item.equals(dropped.getItemStack()) && models().isEmpty(), "death returns one worn item, no pork");
                dropped.remove();
                player.setGameMode(GameMode.SURVIVAL);
                tests.next(23, this::destroy);
            });
        });
    }

    private void destroy() {
        var last = item("magic_broom");
        last.setData(DAMAGE, 599);
        click(last, () -> {
            pig = only();
            actions.interact(null, pig, 45, () -> {
                check(held().isEmpty() && !player.isInsideVehicle() && !pig.isValid() && drops().isEmpty()
                        && models().isEmpty(), "last durability consumes vehicle with no item return");
                HandlerList.unregisterAll(this);
                complete.run();
            });
        });
    }

    private List<Pig> brooms() {
        return world.getNearbyEntitiesByType(Pig.class, point, 4).stream()
                .filter(body -> body.getPersistentDataContainer().has(OWNER)).toList();
    }

    private Pig only() {
        var bodies = brooms();
        check(bodies.size() == 1 && player.getUniqueId().toString().equals(
                bodies.getFirst().getPersistentDataContainer().get(OWNER, STRING)), "one owned carrier, count=" + bodies.size());
        return bodies.getFirst();
    }

    private List<ItemDisplay> models() {
        return world.getNearbyEntitiesByType(ItemDisplay.class, point, 4).stream()
                .filter(model -> MODEL.equals(id(model.getItemStack()))).toList();
    }

    private void checkModel() {
        var all = models();
        check(all.size() == 1 && !all.getFirst().isPersistent()
                && all.getFirst().getItemDisplayTransform() == ItemDisplay.ItemDisplayTransform.HEAD
                && Boolean.TRUE.equals(all.getFirst().getItemStack().getItemMeta().getEnchantmentGlintOverride()),
                "one temporary holder inherits glint");
    }

    private List<Item> drops() { return List.copyOf(world.getNearbyEntitiesByType(Item.class, point, 4)); }

    private Item onlyDrop() {
        var items = drops();
        check(items.size() == 1, "exactly one dropped item, count=" + items.size());
        return items.getFirst();
    }

    private int wear() { return pig.getPersistentDataContainer().getOrDefault(WEAR, INTEGER, -1); }
    private ItemStack stored() { return ItemStack.deserializeBytes(pig.getPersistentDataContainer().get(STACK, BYTE_ARRAY)); }
    private ItemStack held() { return player.getInventory().getItemInMainHand(); }

    private void check(boolean success, String message) {
        if (!success) message += " [held=" + id(held()) + ",mounted=" + player.isInsideVehicle()
                + ",pitch=" + player.getPitch() + ",sneak=" + player.isSneaking() + ",carrier="
                + (pig == null ? "-" : pig.getLocation().toVector() + "/pitch=" + pig.getPitch() + "/wear=" + wear())
                + ",cancelDrop=" + cancelDrop + ",hp=" + (pig == null || !pig.isValid() ? "-" : pig.getHealth())
                + ",drops=" + drops().size() + ",guestClick=" + guestClicked + ",models=" + models().size() + "]";
        tests.check(success, "Broom " + message);
    }
}
