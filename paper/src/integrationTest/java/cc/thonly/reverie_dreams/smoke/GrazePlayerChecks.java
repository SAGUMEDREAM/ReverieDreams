package cc.thonly.reverie_dreams.smoke;

import cc.thonly.reverie_dreams.paper.danmaku.DanmakuModule;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuService;
import cc.thonly.reverie_dreams.paper.specialitems2.SpecialItemsExpansion;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Cow;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Wolf;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.item;

final class GrazePlayerChecks implements Listener {
    private final PlayerSmokeChecks tests;
    private final Player player;
    private final ProbeActions actions;
    private final PlayerInventory inventory;
    private final boolean restart;
    private final Runnable complete;
    private final World world;
    private final DanmakuService service = DanmakuModule.service();
    private final Location left, right;
    private Player guest;
    private Cow foe;
    private Wolf pet;
    private boolean cancel;
    private UUID hostile, ally, own, orphan, far;

    GrazePlayerChecks(PlayerSmokeChecks tests, JavaPlugin plugin, Player player, boolean restart, Runnable complete) {
        this.tests = tests;
        this.player = player;
        this.actions = new ProbeActions(tests, player, restart);
        inventory = player.getInventory();
        this.restart = restart;
        this.complete = complete;
        world = player.getWorld();
        left = new Location(world, 6.5, 210, 6.5, 0, 0);
        right = new Location(world, 8.5, 210, 6.5, 0, 0);
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    void start() {
        if (restart) {
            check(service.recentGrazes().isEmpty(), "no stale feedback after restart");
            check(inventory.getItem(8) != null && inventory.getItem(8).equals(item("bomb").asQuantity(2)),
                    "exact remaining bombs persisted");
            finish();
            return;
        }
        inventory.setHeldItemSlot(0);
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++)
            world.getBlockAt(x, 209, z).setType(Material.STONE, false);
        guest = Bukkit.getPlayerExact("RDGuest");
        check(guest != null && guest.getAddress().getAddress().isLoopbackAddress(), "second protocol player");
        check(player.teleport(left) && guest.teleport(right), "stand to either side of trajectory");
        guest.setGameMode(GameMode.SURVIVAL);
        foe = world.spawn(left.clone().add(6, 0, -3), Cow.class, mob -> mob.setAI(false));
        pet = world.spawn(left.clone().add(-4, 0, -3), Wolf.class, wolf -> {
            wolf.setOwner(player);
            wolf.setAI(false);
        });
        tests.next(6, this::fast);
    }

    private UUID shot(LivingEntity owner, double x, double y, double z, float speed) {
        var item = service.rules().create("amulet", "red");
        var spec = new DanmakuService.LaunchSpec(service.rules().properties(item).withDamage(0), speed, 0, 0, false);
        var id = service.launchOne(owner, item, new Location(world, x, y, z), 0, 0, spec);
        if (id == null) throw new AssertionError("Combat lane not loaded " + x + "/" + z);
        return id;
    }

    private List<DanmakuService.Graze> passes(UUID id) {
        return service.recentGrazes().stream().filter(pass -> pass.projectile().equals(id)).toList();
    }

    private void fast() {
        var first = shot(foe, 7.5, 210.65, 2, 10);
        var next = shot(foe, 7.5, 210.65, 2, 10);
        var third = shot(foe, 7.5, 210.65, 2, 10);
        var shooter = shot(guest, 7.5, 210.65, 2, 10);
        var ownerless = shot(null, 7.5, 210.65, 2, 10);
        tests.next(2, () -> {
            for (var key : List.of(first, next, third)) {
                var records = passes(key);
                check(records.size() == 2 && records.stream().map(DanmakuService.Graze::viewer).collect(Collectors.toSet())
                        .equals(Set.of(player.getUniqueId(), guest.getUniqueId()))
                        && records.stream().allMatch(pass -> Math.abs(pass.z() - 6.5) < .01),
                        "both viewers crossed between endpoints " + records.size());
                check(records.stream().filter(DanmakuService.Graze::audible).count() == (key.equals(first) ? 2 : 0),
                        "sound throttle without losing credit");
            }
            check(passes(shooter).isEmpty() && passes(ownerless).isEmpty(), "no player-fired or unowned grazes");
            for (var key : List.of(first, next, third, shooter, ownerless)) service.cancel(key);
            tests.next(3, this::slow);
        });
    }

    private void slow() {
        var slow = shot(foe, 7.5, 210.65, 6.4, .01f);
        var friend = shot(pet, 5.5, 210.65, 2, 10);
        var farMiss = shot(foe, 4.9, 210.65, 2, 10);
        var nearHit = shot(foe, 6.1, 210.65, 2, 10);
        tests.next(9, () -> {
            check(passes(slow).size() == 2 && passes(slow).stream().allMatch(DanmakuService.Graze::audible),
                    "multiple ticks still award once per viewer");
            check(passes(friend).isEmpty() && passes(farMiss).isEmpty() && passes(nearHit).isEmpty(),
                    "pet, beyond radius and expanded collision excluded");
            for (var key : List.of(slow, friend, farMiss, nearHit)) service.cancel(key);
            block();
        });
    }

    private void block() {
        world.getBlockAt(7, 210, 4).setType(Material.STONE, false);
        var wall = shot(foe, 7.5, 210.65, 2, 10);
        tests.next(2, () -> {
            check(passes(wall).isEmpty() && service.recentImpacts().stream()
                    .anyMatch(hit -> hit.block() && hit.bullet().equals(wall)), "wall stops sweep before both players");
            world.getBlockAt(7, 210, 4).setType(Material.AIR, false);
            check(guest.teleport(new Location(world, 7.5, 210, 9.5)), "direct hit behind first viewer");
            tests.next(4, this::impact);
        });
    }

    private void impact() {
        var shot = shot(foe, 7.5, 210.65, 2, 10);
        tests.next(2, () -> {
            check(passes(shot).size() == 1 && passes(shot).getFirst().viewer().equals(player.getUniqueId())
                            && service.recentImpacts().stream().anyMatch(hit -> shot.equals(hit.bullet())
                            && guest.getUniqueId().equals(hit.target())),
                    "credit for path before impact, never for struck viewer");
            guest.teleport(right);
            var team = Bukkit.getScoreboardManager().getMainScoreboard().registerNewTeam("graze_team");
            team.addEntry(player.getName());
            team.addEntry(guest.getName());
            team.setAllowFriendlyFire(true);
            prepareBomb();
        });
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void deny(PlayerInteractEvent event) {
        if (cancel && event.getPlayer() == player && event.getAction().isRightClick()) {
            event.setCancelled(true);
            cancel = false;
        }
    }

    private void prepareBomb() {
        own = shot(player, 4, 216, 3, .001f);
        ally = shot(guest, 5, 216, 3, .001f);
        orphan = shot(null, 6, 216, 3, .001f);
        hostile = shot(foe, 7, 216, 3, .001f);
        far = shot(foe, 28, 216, 3, .001f);
        cancel = true;
        actions.use(item("bomb").asQuantity(3), 5, () -> {
            check(!cancel && held().getAmount() == 3 && !player.hasCooldown(held()) && live(hostile)
                    && drops().isEmpty(), "cancelled use changes nothing");
            actions.click(null, world.getBlockAt(6, 209, 8), 1, 3, this::released);
        });
    }

    private void released() {
        int cooldown = player.getCooldown(held());
        check(held().getAmount() == 2 && cooldown >= 31 && cooldown <= 40, "one bomb, cooldown " + cooldown);
        check(!live(hostile) && live(own) && live(orphan) && live(ally) && live(far), "only hostile in bounds cleared");
        var items = drops();
        check(items.size() == 1 && items.getFirst().getItemStack().equals(item("point")), "one point at caster");
        items.getFirst().remove();
        actions.use(null, 4, () -> {
            check(held().getAmount() == 2 && player.getCooldown(held()) < cooldown && drops().isEmpty(),
                    "cooldown prevents second use");
            for (var key : List.of(own, orphan, ally, far)) service.cancel(key);
            Bukkit.getScoreboardManager().getMainScoreboard().getTeam("graze_team").unregister();
            tests.next(player.getCooldown(held()) + 1, this::quick);
        });
    }

    private void quick() {
        var service = SpecialItemsExpansion.service().bombs();
        inventory.setItem(8, held().clone());
        inventory.setItemInMainHand(null);
        inventory.setItemInOffHand(item("bomb"));
        check(service.quickRelease(player) && inventory.getItemInOffHand().isEmpty()
                && inventory.getItem(8).getAmount() == 2 && !service.quickRelease(player),
                "quick release prefers offhand then respects group cooldown");
        check(drops().isEmpty(), "zero points without enemy rounds");
        player.setCooldown(item("bomb"), 0);
        inventory.setItem(6, item("bomb"));
        check(service.quickRelease(player) && inventory.getItem(6) == null && inventory.getItem(8).getAmount() == 2,
                "first non-equipment stack in inventory");
        player.setCooldown(item("bomb"), 0);
        player.setGameMode(GameMode.CREATIVE);
        inventory.setItemInOffHand(item("bomb"));
        actions.useOffHand(4, () -> {
            check(inventory.getItemInOffHand().getAmount() == 1 && player.hasCooldown(item("bomb"))
                    && drops().isEmpty(), "creative offhand still cools down");
            inventory.setItemInOffHand(null);
            player.setGameMode(GameMode.SURVIVAL);
            foe.remove();
            pet.remove();
            tests.next(26, this::finish);
        });
    }

    private ItemStack held() { return inventory.getItemInMainHand(); }
    private List<Item> drops() { return List.copyOf(world.getNearbyEntitiesByType(Item.class, left, 3)); }
    private boolean live(UUID id) { return service.snapshots().stream().anyMatch(snapshot -> id.equals(snapshot.id())); }

    private void finish() {
        HandlerList.unregisterAll(this);
        complete.run();
    }

    private void check(boolean ok, String message) {
        if (!ok) message += " [held=" + SpecialItemsExpansion.id(held()) + " x" + held().getAmount()
                + ",drops=" + drops().size() + ",grazes=" + service.recentGrazes().size()
                + ",host=" + player.getLocation().toVector() + ",guest=" + (guest == null ? "-" : guest.getLocation().toVector()) + "]";
        tests.check(ok, "Graze " + message);
    }
}
