package cc.thonly.reverie_dreams.smoke;

import cc.thonly.reverie_dreams.paper.danmaku.BoundDanmaku;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuModule;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuService;
import cc.thonly.reverie_dreams.paper.specialweapons.GunsService;
import cc.thonly.reverie_dreams.paper.specialweapons.SpecialWeaponsModule;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Cow;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.Wolf;
import org.bukkit.entity.Zombie;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntitySpawnEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;

import java.util.List;
import java.util.UUID;

import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.damage;
import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.item;

/** Real right-click packets, live CraftBukkit stacks and deterministic edits between two delayed pulses. */
final class FanPlayerChecks implements Listener {
    private final PlayerSmokeChecks tests;
    private final Player player;
    private final PlayerInventory inventory;
    private final World world;
    private final Difficulty difficulty;
    private final ProbeActions actions;
    private final boolean restart;
    private final Runnable complete;
    private final Location home;
    private final DanmakuService service = DanmakuModule.service();
    private final SpecialWeaponsModule weapons = SpecialWeaponsModule.service();
    private final GunsService guns = weapons.guns();
    private final ItemStack fan = item("papilio_pattern_fan");
    private final ItemStack gun = item("trumpet_gun");
    private boolean deny;
    private String reject;
    private int cancelled, startTick, beforeShots;
    private List<UUID> marked;
    private Zombie foe;
    private Cow target;
    private Wolf friend;

    FanPlayerChecks(PlayerSmokeChecks tests, JavaPlugin plugin, Player player, boolean restart, Runnable complete) {
        this.tests = tests;
        this.player = player;
        this.inventory = player.getInventory();
        this.world = player.getWorld();
        this.difficulty = world.getDifficulty();
        this.actions = new ProbeActions(tests, player, restart);
        this.restart = restart;
        this.complete = complete;
        home = new Location(world, 6.5, 210, 6.5);
        if (!restart) Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    @EventHandler public void reject(PlayerInteractEvent event) {
        if (deny && event.getPlayer() == player && event.getAction().isRightClick()) {
            cancelled++;
            event.setCancelled(true);
        }
    }

    @EventHandler public void reject(EntitySpawnEvent event) {
        if (reject != null && event.getEntity() instanceof ItemDisplay display
                && SpecialWeaponsModule.id(display.getItemStack()).equals("reverie_dreams:danmaku/" + reject)) {
            event.setCancelled(true);
            cancelled++;
        }
    }

    void start() {
        if (restart) {
            var saved = inventory.getItem(8);
            check(saved != null && SpecialWeaponsModule.id(saved).equals("reverie_dreams:trumpet_gun")
                    && damage(saved) == 1 && item("power").equals(inventory.getItem(7)), "saved per-shot costs");
            check(guns.bursts().stream().noneMatch(b -> b.caster().equals(player.getUniqueId()))
                    && mine().isEmpty(), "no replay of finished bursts or short-lived butterflies");
            complete.run();
            return;
        }
        inventory.setHeldItemSlot(0);
        for (int i = 0; i < 36; i++) inventory.setItem(i, null);
        inventory.setItemInOffHand(null);
        for (int x = 3; x < 14; x++) for (int z = 3; z < 25; z++)
            world.getBlockAt(x, 209, z).setType(Material.STONE, false);
        check(player.teleport(home), "private platform");
        tests.next(6, () -> {
            deny = true;
            actions.use(fan, 3, this::cancelledFan);
        });
    }

    private void cancelledFan() {
        check(cancelled > 0 && mine().isEmpty() && !player.hasCooldown(fan), "cancelled use launches nothing");
        deny = false;
        cancelled = 0;
        reject = "butterfly";
        check(cast().sourceReturnsFail() && cancelled == 7 && mine().isEmpty() && !player.hasCooldown(fan),
                "all seven spawns cancelled without cooldown");
        reject = null;
        var box = world.getBlockAt(6, 210, 8);
        box.setType(Material.CHEST, false);
        actions.click(fan, box, 2, 4, () -> {
            check(player.getOpenInventory().getTopInventory().getSize() == 27 && mine().isEmpty()
                    && !player.hasCooldown(fan), "chest interaction wins");
            player.closeInventory();
            box.setType(Material.AIR, false);
            actions.use(fan, 4, this::openAir);
        });
    }

    private void openAir() {
        var shots = mine();
        check(shots.size() == 7 && player.getCooldown(fan) >= 50 && player.getCooldown(fan) <= 60,
                "seven real shots with 60 tick cooldown");
        check(player.getLocation().distance(home) < .01 && player.getVelocity().getY() < .2
                && fan.equals(inventory.getItemInMainHand()), "no push or durability loss");
        var colours = List.of("light_blue", "purple", "pink", "white", "magenta", "orange", "yellow");
        for (int i = 0; i < shots.size(); i++) {
            var shot = shots.get(i);
            var visual = (ItemDisplay) Bukkit.getEntity(shot.id());
            check(visual != null && !visual.isPersistent() && shot.duration() == 23
                    && shot.properties().damage() == 4 && shot.properties().collisionScale() == .78f
                    && service.rules().create("butterfly", colours.get(i)).equals(visual.getItemStack()),
                    "colour, damage, hitbox and lifetime " + i);
        }
        check(cast().status() == GunsService.Status.COOLDOWN && mine().size() == 7, "no immediate recast");
        tests.next(5, () -> {
            var left = mine().getFirst();
            int age = left.age();
            double t = age / 23d;
            var expected = player.getEyeLocation().add(3.8 * 4 * t * (1 - t), .14 * 3.8 * 4 * t * (1 - t), 32 * t);
            check(left.position().distance(expected) < .002 && mine().getLast().position().getX() < home.getX() - 3,
                    "actual spread and acceleration match discrete arc");
            tests.next(15, this::bound);
        });
    }

    private void bound() {
        check(mine().isEmpty(), "all wings expired by prescribed duration");
        player.setCooldown(fan, 0);
        var bound = BoundDanmaku.with(fan, service.rules().create("amulet", "red"), service.rules());
        actions.input("sneak", 3, () -> actions.use(bound, 4, () -> {
            var stack = inventory.getItemInMainHand();
            var embedded = BoundDanmaku.read(stack, service.rules());
            check(embedded != null && damage(embedded) == 1 && damage(stack) == 0
                    && !player.hasCooldown(stack) && mine().size() == 1, "sneak fires bound ammo once");
            clear();
            actions.input("stand", 3, this::aim);
        }));
    }

    private void aim() {
        inventory.setItemInMainHand(fan);
        world.setDifficulty(Difficulty.NORMAL);
        foe = world.spawn(home.clone().add(.85, .55, 16), Zombie.class, zombie -> {
            zombie.setAI(false);
            zombie.setGravity(false);
            zombie.setAdult();
            zombie.setShouldBurnInDay(false);
        });
        check(cast().emitted() == 7 && mine().get(3).velocity().getX() > .04
                && mine().get(3).duration() == 12, "visible near-axis hostile assisted");
        clear();
        player.setCooldown(fan, 0);
        check(service.combat().toggle(player) && service.combat().target(player) == foe, "lock on foe");
        check(foe.teleport(home.clone().add(4, .55, 16)), "move lock sideways");
        target = cow(10);
        check(cast().emitted() == 7 && mine().get(3).velocity().getX() > .25, "lock wins over direct cow");
        clear();
        player.setCooldown(fan, 0);
        service.combat().unlock(player);
        foe.remove();
        friend = world.spawn(home.clone().add(0, 1, 5), Wolf.class, wolf -> {
            wolf.setOwner(player);
            wolf.setAI(false);
            wolf.setGravity(false);
        });
        check(cast().emitted() == 7 && mine().getFirst().duration() == 7, "skip pet and aim inside direct target");
        var first = mine().get(3);
        check(Math.abs(first.velocity().getZ() * 7 * .99f
                - (target.getBoundingBox().getMinZ() - home.getZ() + .18)) < .001, "aim .18 past front face");
        marked = mine().stream().map(DanmakuService.BulletSnapshot::id).toList();
        tests.next(9, this::impact);
    }

    private void impact() {
        var hits = service.recentImpacts().stream().filter(hit -> marked.contains(hit.bullet())).toList();
        check(hits.stream().anyMatch(hit -> target.getUniqueId().equals(hit.target()) && hit.damage() == 4)
                && hits.stream().noneMatch(hit -> friend.getUniqueId().equals(hit.target())), "direct hit and pet immunity");
        target.remove();
        friend.remove();
        world.setDifficulty(difficulty);
        player.setCooldown(fan, 0);
        wall(true);
        check(cast().emitted() == 7 && mine().getFirst().duration() == 6, "near wall clamps lifetime");
        marked = mine().stream().map(DanmakuService.BulletSnapshot::id).toList();
        check(Math.abs(mine().get(3).velocity().getZ() * 6 * .99f - .5) < .001, "endpoint is on the wall");
        tests.next(8, () -> {
            check(mine().isEmpty() && service.recentImpacts().stream().filter(i -> marked.contains(i.bullet()))
                    .allMatch(i -> i.block() && i.position().getZ() <= 7.001), "fan cannot cross wall");
            wall(false);
            actions.use(gun, 3, this::dry);
        });
    }

    private void dry() {
        check(shots().isEmpty() && !player.hasCooldown(gun) && damage(inventory.getItemInMainHand()) == 0
                && cast().status() == GunsService.Status.DRY, "no Power, no burst or cooldown");
        inventory.setItem(5, item("power").asQuantity(3));
        inventory.setItemInMainHand(gun);
        deny = true;
        actions.use(null, 4, () -> {
            check(!player.hasCooldown(gun) && shots().isEmpty(), "interaction cancellation");
            deny = false;
            startTick = Bukkit.getCurrentTick();
            check(cast().status() == GunsService.Status.CAST && player.getCooldown(gun) == 10
                    && damage(inventory.getItemInMainHand()) == 0 && shots().isEmpty(), "start has no costs");
            check(cast().status() == GunsService.Status.COOLDOWN, "burst cannot overlap");
            tests.next(3, this::first);
        });
    }

    private void first() {
        check(shots().size() == 1 && shots().getFirst().serverTick() == startTick + 2
                && inventory.getItem(5).getAmount() == 2 && damage(inventory.getItemInMainHand()) == 1,
                "first successful pulse costs one of each");
        check(player.teleport(home.clone().add(1, 0, 0).setDirection(new Vector(-1, 0, 0))),
                "turn and move between pulses");
        tests.next(4, () -> {
            var burst = shots();
            check(burst.stream().map(s -> s.serverTick() - startTick).toList().equals(List.of(2, 4, 6)),
                    "2/4/6 server ticks");
            check(burst.stream().allMatch(s -> s.spec().initialSpeed() == 1.1f * 1.15f
                    && s.spec().properties().actualSpeed() == s.spec().initialSpeed()
                    && s.spec().divergence() == 0 && s.spec().forwardOffset() == 1.5f), "speed set before spawn");
            check(burst.get(0).origin().getX() == home.getX() && burst.get(1).origin().getX() == home.getX() + 1
                    && mine().getFirst().velocity().getZ() > 1.26 && mine().getLast().velocity().getX() < -1.26,
                    "new eye and direction on later pulses");
            check(inventory.getItem(5) == null && damage(inventory.getItemInMainHand()) == 1, "burst totals");
            clear();
            check(player.teleport(home), "return");
            inventory.setItem(5, item("power"));
            tests.next(5, this::refill);
        });
    }

    private void refill() {
        beforeShots = shots().size();
        inventory.setItemInMainHand(gun);
        check(cast().status() == GunsService.Status.CAST, "one Power starts another burst");
        tests.next(5, () -> {
            check(shots().size() == beforeShots + 1 && inventory.getItem(5) == null, "dry second pulse skipped");
            inventory.setItemInOffHand(item("power"));
            tests.next(2, () -> {
                check(shots().size() == beforeShots + 2 && inventory.getItemInOffHand().isEmpty()
                        && damage(inventory.getItemInMainHand()) == 1, "third pulse consumes offhand refill");
                clear();
                player.setCooldown(gun, 0);
                interrupt();
            });
        });
    }

    private void interrupt() {
        beforeShots = shots().size();
        inventory.setItem(5, item("power").asQuantity(4));
        inventory.setItemInMainHand(gun);
        check(cast().status() == GunsService.Status.CAST, "start identity test");
        inventory.setItemInMainHand(gun.clone());
        tests.next(7, () -> {
            check(shots().size() == beforeShots && damage(inventory.getItemInMainHand()) == 0
                    && inventory.getItem(5).getAmount() == 4, "identical replacement does not inherit pulses");
            player.setCooldown(gun, 0);
            cancelled = 0;
            reject = "bullet";
            check(cast().status() == GunsService.Status.CAST, "start spawn rejection");
            tests.next(3, this::retry);
        });
    }

    private void retry() {
        check(cancelled == 1 && inventory.getItem(5).getAmount() == 4 && damage(inventory.getItemInMainHand()) == 0
                && shots().size() == beforeShots, "cancelled first projectile costs nothing");
        reject = null;
        tests.next(5, () -> {
            check(shots().size() == beforeShots + 2 && inventory.getItem(5).getAmount() == 2
                    && damage(inventory.getItemInMainHand()) == 1, "later success pays durability once");
            clear();
            inventory.setItemInMainHand(null);
            inventory.setItemInOffHand(gun);
            player.setCooldown(gun, 0);
            wall(true);
            actions.useOffHand(9, this::muzzle);
        });
    }

    private void muzzle() {
        var pair = shots().subList(beforeShots + 2, shots().size());
        check(pair.size() == 2 && inventory.getItem(5) == null && damage(inventory.getItemInOffHand()) == 1,
                "real offhand use consumes both remaining Power");
        for (var shot : pair) check(service.recentImpacts().stream().anyMatch(i ->
                i.bullet().equals(shot.bullet()) && i.block() && Math.abs(i.position().getZ() - 7) < .001),
                "muzzle clips to near side of wall");
        wall(false);
        clear();
        beforeShots = shots().size();
        player.setGameMode(GameMode.CREATIVE);
        player.setCooldown(gun, 0);
        inventory.setItemInOffHand(null);
        actions.use(gun, 8, () -> {
            check(shots().size() == beforeShots + 3 && damage(inventory.getItemInMainHand()) == 0,
                    "creative has free ammunition and no wear");
            clear();
            player.setGameMode(GameMode.SURVIVAL);
            player.setCooldown(gun, 0);
            var broken = gun.clone();
            broken.setData(DataComponentTypes.DAMAGE, 150);
            inventory.setItemInMainHand(broken);
            check(cast().status() == GunsService.Status.REFUSED && !player.hasCooldown(gun), "broken gun disabled");
            sunflower();
        });
    }

    private void sunflower() {
        target = cow(2);
        target.getAttribute(Attribute.MAX_HEALTH).setBaseValue(80);
        target.setHealth(80);
        target.setMaximumNoDamageTicks(0);
        inventory.setItemInMainHand(item("sunflower"));
        var result = weapons.use(player, EquipmentSlot.HAND, target);
        check(result.emitted() == 5 && damage(inventory.getItemInMainHand()) == 1, "five bubble volley");
        tests.next(7, () -> {
            check(target.getHealth() == 69.5, "three successful bubble hits per target");
            tests.next(30, () -> {
                check(target.getHealth() == 48.5, "each of the three waves gets its own hit budget");
                target.remove();
                clear();
                HandlerList.unregisterAll(this);
                inventory.setItemInMainHand(gun);
                inventory.setItem(7, item("power").asQuantity(4));
                player.setCooldown(gun, 0);
                actions.use(null, 8, this::finish);
            });
        });
    }

    private void finish() {
        check(damage(inventory.getItemInMainHand()) == 1 && item("power").equals(inventory.getItem(7)),
                "normal right click consumed three Power");
        clear();
        inventory.setItem(8, inventory.getItemInMainHand());
        inventory.setItemInMainHand(null);
        complete.run();
    }

    private Cow cow(int distance) {
        return world.spawn(home.clone().add(0, .85, distance), Cow.class, cow -> {
            cow.setAI(false);
            cow.setGravity(false);
            cow.setAdult();
        });
    }

    private void wall(boolean solid) {
        world.getBlockAt(6, 211, 7).setType(solid ? Material.STONE : Material.AIR, false);
    }

    private List<GunsService.Shot> shots() {
        return guns.recentShots().stream().filter(s -> player.getUniqueId().equals(s.caster())
                && s.weapon().equals("trumpet_gun")).toList();
    }

    private List<DanmakuService.BulletSnapshot> mine() {
        return service.snapshots().stream().filter(s -> player.getUniqueId().equals(s.owner())).toList();
    }

    private void clear() { for (var shot : mine()) service.cancel(shot.id()); }
    private GunsService.UseResult cast() { return weapons.use(player, EquipmentSlot.HAND); }

    private void check(boolean ok, String name) {
        if (!ok) name += " [tick=" + Bukkit.getCurrentTick() + ", fan=" + player.getCooldown(fan)
                + ", gun=" + player.getCooldown(gun) + ", shots=" + shots().size() + ", cancelled=" + cancelled
                + ", active=" + mine().size() + ", first=" + (mine().isEmpty() ? "-" : mine().getFirst())
                + ", wear=" + damage(inventory.getItemInMainHand()) + ", target=" + (target == null ? "-" : target.getHealth()) + "]";
        tests.check(ok, "Volley " + name);
    }
}
