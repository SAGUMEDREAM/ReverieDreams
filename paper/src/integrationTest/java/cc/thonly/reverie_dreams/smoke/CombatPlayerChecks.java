package cc.thonly.reverie_dreams.smoke;

import cc.thonly.reverie_dreams.paper.danmaku.DanmakuCombat;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuModule;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuService;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Cow;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.UUID;

import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.item;

final class CombatPlayerChecks implements Listener {
    private final PlayerSmokeChecks tests;
    private final Player player;
    private final PlayerInventory inventory;
    private final ProbeActions actions;
    private final boolean restart;
    private final Runnable complete;
    private final World world;
    private final Difficulty difficulty;
    private final Location home;
    private final DanmakuService service = DanmakuModule.service();
    private final DanmakuCombat combat = service.combat();
    private final ItemStack ammo = service.rules().create("amulet", "red");
    private Player guest;
    private Zombie foe;
    private Cow neutral;
    private boolean reject;
    private int swaps;

    CombatPlayerChecks(PlayerSmokeChecks tests, JavaPlugin plugin, Player player, boolean restart, Runnable complete) {
        this.tests = tests;
        this.player = player;
        this.inventory = player.getInventory();
        this.actions = new ProbeActions(tests, player, restart);
        this.restart = restart;
        this.complete = complete;
        world = player.getWorld();
        difficulty = world.getDifficulty();
        home = new Location(world, 6.5, 210, 6.5);
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void swap(PlayerSwapHandItemsEvent event) {
        if (event.getPlayer() == player && reject) {
            event.setCancelled(true);
            swaps++;
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void damage(EntityDamageEvent event) {
        if (event.getEntity() == player && reject) event.setCancelled(true);
    }

    void start() {
        check(status().selected() == null && status().spirit() == 100 && status().cooldown() == 0,
                "clean connection");
        if (restart) {
            check(item("bomb").equals(inventory.getItem(8)), "one remaining bomb persisted");
            finish();
            return;
        }
        inventory.setHeldItemSlot(0);
        inventory.setItemInOffHand(null);
        inventory.setItemInMainHand(new ItemStack(Material.PAPER));
        check(!combat.armed(player) && !combat.toggle(player), "ordinary paper grants no lock");
        for (var id : new String[]{"knife", "trumpet_gun", "lunar_type_1_rifle", "hakurei_cane",
                "papilio_pattern_fan", "vaisravanas_pagoda", "horai-dama_no_eda"}) {
            inventory.setItemInOffHand(item(id));
            check(combat.armed(player), "offhand shooter " + id);
        }
        inventory.setItemInMainHand(ammo.clone());
        inventory.setItemInOffHand(null);
        check(combat.armed(player), "nested projectile tag");
        for (int x = 0; x < 16; x++) for (int z = 0; z <= 18; z++)
            world.getBlockAt(x, 209, z).setType(Material.STONE, false);
        guest = Bukkit.getPlayerExact("RDGuest");
        check(guest != null && guest.getAddress().getAddress().isLoopbackAddress(), "second loopback player");
        guest.setGameMode(GameMode.SURVIVAL);
        check(player.teleport(home) && guest.teleport(home.clone().add(-4, 0, 0)), "platform");
        world.setDifficulty(Difficulty.NORMAL);
        foe = world.spawn(home.clone().add(3, 0, 10), Zombie.class, zombie -> {
            zombie.setAI(false);
            zombie.setAdult();
            zombie.setShouldBurnInDay(false);
            zombie.setSilent(true);
        });
        neutral = world.spawn(home.clone().add(-2, 0, 9), Cow.class, cow -> cow.setAI(false));
        actions.input("swap", 5, this::optIn);
    }

    private void optIn() {
        check(inventory.getItemInMainHand().isEmpty() && ammo.equals(inventory.getItemInOffHand())
                && !combat.hasSelection(player), "default preserves swap");
        inventory.setItemInOffHand(null);
        inventory.setItemInMainHand(ammo.clone());
        check(foe.isValid() && !foe.isDead() && player.hasLineOfSight(foe), "live visible monster before locking");
        check(Math.abs(service.projectileAim(player, 1).getDirection().getX()) < .001, "17 degrees outside assist");
        command("controls on");
        reject = true;
        actions.input("swap", 4, () -> {
            check(swaps == 1 && !combat.hasSelection(player), "cancelled swap cannot lock");
            reject = false;
            actions.input("swap", 5, this::selected);
        });
    }

    private void selected() {
        check(combat.target(player) == foe && ammo.equals(inventory.getItemInMainHand()),
                "hostile in 25 degree cone, no inventory swap");
        check(!combat.hasSelection(guest), "separate viewer state");
        check(aimsAt(service.projectileAim(player, 1), foe) && aimsAt(service.firearmAim(player, false), foe)
                && aimsAt(combat.directAim(player), foe), "locked projectile, gun and direct aim");
        check(Math.abs(service.firearmAim(player, true).getDirection().getX()) < .001, "manual sniper unchanged");
        var result = service.fire(player, EquipmentSlot.HAND);
        check(result.status() == DanmakuService.FireStatus.FIRED && !result.bullets().isEmpty(), "fire real projectile");
        var shot = service.snapshots().stream().filter(it -> result.bullets().contains(it.id())).findFirst().orElseThrow();
        check(shot.velocity().getX() > 0 && shot.velocity().normalize().dot(combat.directAim(player).getDirection()) > .97,
                "actual launch follows lock");
        for (var id : result.bullets()) service.cancel(id);
        var standing = pass(0, 1.32);
        tests.next(2, () -> {
            check(impact(standing) && !grazed(standing), "normal body catches upper shot");
            actions.input("sneak", 5, this::focused);
        });
    }

    private void focused() {
        check(player.isSneaking(), "sneak received");
        var high = pass(0, 1.32);
        var core = pass(0, player.getHeight() / 2);
        tests.next(2, () -> {
            check(!impact(high) && grazed(high) && impact(core) && !grazed(core),
                    "focused 0.24 box evades high shot but not center");
            check(status().grazes() == 1 && status().points() == 10, "focused graze scored");
            service.cancel(high);
            actions.input("stand", 4, this::dashing);
        });
    }

    private void dashing() {
        command("dash left");
        check(status().remaining() == 5 && status().cooldown() == 40 && status().spirit() == 80, "start dash");
        command("dash right");
        check(status().spirit() == 80, "cooldown prevents second debit");
        var one = pass(1, .65);
        var two = pass(-1, .65);
        tests.next(2, () -> {
            check(grazed(one) && grazed(two) && status().precise() == 1 && status().grazes() == 3,
                    "two bullets during dash, one precise award");
            check(status().points() == 130 && status().spirit() == 94, "precision and two graze refunds");
            service.cancel(one);
            service.cancel(two);
            tests.next(5, this::transfer);
        });
    }

    private void transfer() {
        check(status().remaining() == 0 && Math.abs(player.getVelocity().getX()) < .01, "five impulses then stop");
        face(neutral);
        tests.next(3, () -> {
            command("lock");
            check(combat.target(player) == neutral && status().points() == 130 && status().cooldown() > 0,
                    "direct selection of neutral transfers same attempt");
            face(foe);
            tests.next(3, () -> {
                command("lock");
                check(combat.target(player) == foe, "direct transfer back");
                player.setInvulnerable(false);
                player.setNoDamageTicks(0);
                reject = true;
                player.damage(2);
                check(status().hits() == 0, "cancelled damage is not scored");
                reject = false;
                player.setNoDamageTicks(0);
                player.damage(2);
                check(status().hits() == 1 && status().points() == 0, "effective loss counts and points floor at zero");
                player.setInvulnerable(true);
                inventory.setItem(8, item("bomb").asQuantity(2));
                check(player.teleport(home), "return to original sight line");
                wall(true);
                tests.next(3, this::blocked);
            });
        });
    }

    private void blocked() {
        check(combat.hasSelection(player) && combat.target(player) == null && status().blocked() > 0,
                "occlusion suspends aim but preserves selection");
        check(Math.abs(service.projectileAim(player, 1).getDirection().getX()) < .001 && !combat.bomb(player),
                "no tracking through wall or quick bomb while blocked");
        wall(false);
        tests.next(3, () -> {
            check(combat.target(player) == foe && status().hits() == 1 && status().grazes() == 3,
                    "short occlusion preserves attempt");
            actions.input("sneak", 4, () -> actions.input("swap", 4, this::bomb));
        });
    }

    private void bomb() {
        check(status().bombs() == 1 && item("bomb").equals(inventory.getItem(8)) && player.hasCooldown(item("bomb")),
                "quick bomb debits and scores exactly once");
        command("bomb");
        check(status().bombs() == 1 && item("bomb").equals(inventory.getItem(8)), "quick command respects cooldown");
        actions.input("stand", 4, () -> {
            wall(true);
            tests.next(11, this::released);
        });
    }

    private void released() {
        check(!combat.hasSelection(player) && status().grazes() == 0 && status().bombs() == 0 && status().hits() == 0,
                "ten ticks of occlusion clear attempt");
        wall(false);
        command("lock");
        check(combat.target(player) == foe, "reacquired after occlusion");
        actions.steer("left", 0, 0, 3, () -> {
            actions.input("swap", 3, () -> {
                check(status().cooldown() > 0 && status().remaining() > 0 && status().spirit() <= 81,
                        "movement and swap starts a dash");
                actions.steer("idle", 0, 0, 6, this::unarmed);
            });
        });
    }

    private void unarmed() {
        inventory.setItemInMainHand(null);
        tests.next(2, () -> {
            check(!combat.hasSelection(player) && status().cooldown() > 0 && status().spirit() < 100,
                    "unarmed clears selection but not cooldown or spirit");
            inventory.setItemInMainHand(ammo.clone());
            command("lock");
            command("dash right");
            check(combat.hasSelection(player) && status().remaining() == 0 && status().spirit() > 80,
                    "relock does not bypass cooldown");
            command("unlock");
            var high = pass(0, 1.32);
            tests.next(2, () -> {
                check(impact(high) && !grazed(high), "normal collision restored");
                command("status");
                command("controls off");
                inventory.setItemInMainHand(null);
                neutral.remove();
                foe.remove();
                finish();
            });
        });
    }

    private void wall(boolean built) {
        for (int x = 7; x <= 9; x++) for (int y = 210; y <= 213; y++)
            world.getBlockAt(x, y, 11).setType(built ? Material.STONE : Material.AIR, false);
    }

    private void face(LivingEntity target) {
        var delta = target.getBoundingBox().getCenter().subtract(player.getEyeLocation().toVector());
        check(player.teleport(home.clone().setDirection(delta)), "face " + target.getType());
    }

    private boolean aimsAt(Location eye, LivingEntity target) {
        var axis = target.getBoundingBox().getCenter().subtract(eye.toVector()).normalize();
        return eye.getDirection().dot(axis) > .9999;
    }

    private UUID pass(double offset, double y) {
        var spec = new DanmakuService.LaunchSpec(service.rules().properties(ammo).withDamage(0), 10, 0, 0, false);
        return service.launchOne(foe, ammo, home.clone().add(offset, y, -4), 0, 0, spec);
    }

    private boolean grazed(UUID id) {
        return service.recentGrazes().stream().anyMatch(g -> g.viewer().equals(player.getUniqueId()) && g.projectile().equals(id));
    }

    private boolean impact(UUID id) {
        return service.recentImpacts().stream().anyMatch(i -> i.bullet().equals(id) && player.getUniqueId().equals(i.target()));
    }

    private DanmakuCombat.Status status() { return combat.status(player); }
    private void command(String action) {
        check(player.performCommand("touhou combat " + action), "command " + action);
    }

    private void finish() {
        if (!restart) world.setDifficulty(difficulty);
        HandlerList.unregisterAll(this);
        complete.run();
    }

    private void check(boolean passed, String reason) {
        if (!passed) reason += " [" + status() + ",held=" + inventory.getItemInMainHand().getType()
                + ",foe=" + (foe == null ? "-" : foe.getUniqueId() + "/" + foe.isValid()) + ",pos=" + player.getLocation().toVector()
                + ",yaw=" + player.getYaw() + ",pitch=" + player.getPitch() + ",sneak=" + player.isSneaking()
                + ",ground=" + player.isOnGround() + ",left=" + player.getCurrentInput().isLeft() + "]";
        tests.check(passed, "Combat " + reason);
    }
}
