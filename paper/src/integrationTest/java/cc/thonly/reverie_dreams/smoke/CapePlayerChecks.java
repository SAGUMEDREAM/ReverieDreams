package cc.thonly.reverie_dreams.smoke;

import cc.thonly.reverie_dreams.data.danmaku.CombatAttempt.Direction;
import cc.thonly.reverie_dreams.paper.ReverieDreamsPlugin;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuCombat;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuModule;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuService;
import cc.thonly.reverie_dreams.paper.wardrobe.CombatCharm;
import cc.thonly.reverie_dreams.paper.wardrobe.WardrobeModule;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Cow;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataType;

import java.util.Arrays;
import java.util.Objects;

import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.item;
import static cc.thonly.reverie_dreams.paper.wardrobe.CombatCharm.BELL;
import static cc.thonly.reverie_dreams.paper.wardrobe.CombatCharm.NONE;
import static cc.thonly.reverie_dreams.paper.wardrobe.CombatCharm.RIBBON;
import static cc.thonly.reverie_dreams.paper.wardrobe.CombatCharm.TENGU;

final class CapePlayerChecks {
    private static final NamespacedKey CONTENTS = new NamespacedKey("reverie_dreams", "wardrobe/items_v1");
    private static final Direction LEFT = new Direction(0, -1);
    private final PlayerSmokeChecks tests;
    private final Player player;
    private final PlayerInventory inventory;
    private final ProbeActions actions;
    private final boolean restart;
    private final Runnable complete;
    private final Location home;
    private final WardrobeModule wardrobe = ReverieDreamsPlugin.getMod().getWardrobe();
    private final DanmakuService service = DanmakuModule.service();
    private final DanmakuCombat combat = service.combat();
    private final ItemStack ammo = service.rules().create("amulet", "red");
    private final ItemStack ribbon = item("hakurei_ribbon");
    private Cow target;

    CapePlayerChecks(PlayerSmokeChecks tests, Player player, boolean restart, Runnable complete) {
        this.tests = tests;
        this.player = player;
        this.inventory = player.getInventory();
        this.actions = new ProbeActions(tests, player, restart);
        this.restart = restart;
        this.complete = complete;
        home = new Location(player.getWorld(), 6.5, 210, 6.5);
        ribbon.editMeta(meta -> meta.displayName(Component.text("RD Cape")));
    }

    void start() {
        check(inventory.getChestplate() != null && inventory.getChestplate().getType() == Material.ELYTRA,
                "chest slot untouched");
        if (restart) {
            check(cape() == RIBBON && ribbon.equals(slots()[3]) && state().flight() == 60, "named cape restored once");
            wardrobe.open(player);
            tests.click(7, ClickType.LEFT);
            tests.click(7, ClickType.LEFT);
            check(cape() == NONE && inventory.all(ribbon.getType()).values().stream().filter(ribbon::equals).count() == 1,
                    "single exact return");
            player.closeInventory();
            complete.run();
            return;
        }
        check(cape() == NONE, "no active effects initially");
        var stored = slots();
        check(stored.length == 4 && stored[0] != null && stored[1] != null && stored[2] != null, "three original wearables");
        player.getPersistentDataContainer().set(CONTENTS, PersistentDataType.BYTE_ARRAY,
                ItemStack.serializeItemsAsBytes(Arrays.copyOf(stored, 3)));
        inventory.setHeldItemSlot(0);
        for (int x = 4; x <= 10; x++) for (int z = 4; z <= 16; z++)
            home.getWorld().getBlockAt(x, 209, z).setType(Material.STONE, false);
        target = home.getWorld().spawn(home.clone().add(0, 0, 8), Cow.class, cow -> cow.setAI(false));
        check(player.teleport(home), "private platform");
        tests.next(6, () -> actions.use(item("tengu_charm"), 5, () -> equipment(stored)));
    }

    private void equipment(ItemStack[] original) {
        check(cape() == TENGU && inventory.getItemInMainHand().isEmpty(), "use equips a single charm");
        check(Arrays.equals(Arrays.copyOf(slots(), 3), Arrays.copyOf(original, 3)), "legacy three stacks preserved");
        wardrobe.open(player);
        for (int i = 0; i < 36; i++) inventory.setItem(i, new ItemStack(Material.STONE));
        tests.click(7, ClickType.LEFT);
        check(cape() == TENGU && inventory.contains(Material.STONE, 36), "full inventory does not consume cape");
        inventory.remove(Material.STONE);
        inventory.setItem(3, item("graze_bell"));
        tests.click(39, ClickType.LEFT);
        check(cape() == BELL && item("tengu_charm").equals(inventory.getItem(3)), "exclusive equip swaps actual stack");
        tests.click(7, ClickType.RIGHT);
        check(cape() == BELL, "cape has no cosmetic toggle");
        player.closeInventory();
        inventory.setItemInMainHand(ammo.clone());
        var delta = target.getBoundingBox().getCenter().subtract(player.getEyeLocation().toVector());
        check(player.teleport(home.clone().setDirection(delta)), "look at direct target");
        tests.next(5, this::bell);
    }

    private void bell() {
        check(combat.toggle(player) && combat.target(player) == target, "direct lock");
        check(combat.dash(player, LEFT) && state().cooldown() == 40, "stored tengu has no effect");
        var spec = new DanmakuService.LaunchSpec(service.rules().properties(ammo).withDamage(0), 10, 0, 0, false);
        var id = service.launchOne(target, ammo, home.clone().add(1, .65, -4), 0, 0, spec);
        tests.next(2, () -> {
            check(state().precise() == 1 && state().grazes() == 1 && state().spirit() == 99, "bell refunds 4 plus 15");
            service.cancel(id);
            tests.next(40, this::airborne);
        });
    }

    private void airborne() {
        wardrobe.open(player);
        tests.click(39, ClickType.LEFT);
        check(cape() == TENGU && item("graze_bell").equals(inventory.getItem(3)), "swap to tengu");
        player.closeInventory();
        check(player.teleport(home.clone().add(0, 4, 0)), "above platform");
        actions.steer("idle", 0, 0, 4, () -> airDash(1));
    }

    private void airDash(int count) {
        check(!player.isOnGround() && combat.target(player) == target, "airborne " + count);
        boolean started = combat.dash(player, LEFT);
        if (count <= 2) {
            check(started && state().cooldown() == 30, "tengu air dash " + count);
            tests.next(31, () -> airDash(count + 1));
        } else {
            check(!started && state().cooldown() == 0, "no third air dash");
            wardrobe.open(player);
            inventory.setItem(4, ribbon.clone());
            tests.click(40, ClickType.LEFT);
            check(cape() == RIBBON && item("tengu_charm").equals(inventory.getItem(4)), "switch to ribbon");
            player.closeInventory();
            check(player.teleport(home), "land between dash and flight trials");
            actions.steer("land", 0, 0, 4, () -> {
                check(player.isOnGround() && state().flight() == 60, "new flight starts grounded");
                check(player.teleport(home.clone().add(0, 4, 0)), "lift off for ribbon test");
                actions.steer("fly", 0, 0, 5, this::climb);
            });
        }
    }

    private void climb() {
        int flight = state().flight();
        var velocity = player.getVelocity();
        check(flight < 60 && flight >= 50 && velocity.getY() > .09 && velocity.getZ() > .19,
                "jump plus forward consumes flight and ascends");
        actions.steer("descend", 0, 0, 4, () -> {
            var down = player.getVelocity();
            check(state().flight() < flight && down.getY() < -.04 && down.getX() < -.07,
                    "jump and sneak descend");
            actions.steer("idle", 0, 0, 4, this::pause);
        });
    }

    private void pause() {
        int before = state().flight();
        tests.next(5, () -> {
            check(before > 0 && state().flight() == before, "releasing jump preserves remaining flight");
            actions.steer("fly", 0, 0, before + 3, () -> {
                check(state().flight() == 0 && state().spirit() < 30, "60 cumulative flight ticks exhausted");
                check(player.getY() > home.getY() + 7 && player.getZ() > home.getZ() + 8,
                        "client movement follows actual server impulses");
                actions.steer("land", 0, 0, 4, () -> {
                    check(state().flight() == 0, "no recharge from unsupported ground flag");
                    check(player.teleport(home), "back above solid floor");
                    actions.steer("land", 0, 0, 4, this::landed);
                });
            });
        });
    }

    private void landed() {
        check(state().flight() == 60 && player.isOnGround(), "solid landing replenishes flight");
        inventory.setItemInMainHand(null);
        inventory.setItem(3, null);
        inventory.setItem(4, null);
        target.remove();
        check(ribbon.equals(slots()[3]), "exact renamed ribbon ready to persist");
        complete.run();
    }

    private CombatCharm cape() { return wardrobe.activeCape(player); }
    private DanmakuCombat.Status state() { return combat.status(player); }
    private ItemStack[] slots() {
        return ItemStack.deserializeItemsFromBytes(Objects.requireNonNull(
                player.getPersistentDataContainer().get(CONTENTS, PersistentDataType.BYTE_ARRAY)));
    }

    private void check(boolean passed, String reason) {
        if (!passed) reason += " [" + state() + ",cape=" + cape() + ",ground=" + player.isOnGround()
                + ",pos=" + player.getLocation().toVector() + ",velocity=" + player.getVelocity()
                + ",jump=" + player.getCurrentInput().isJump() + ",sneaking=" + player.isSneaking() + "]";
        tests.check(passed, "Cape " + reason);
    }
}
