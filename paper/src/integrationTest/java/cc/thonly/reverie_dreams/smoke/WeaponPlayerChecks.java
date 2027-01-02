package cc.thonly.reverie_dreams.smoke;

import cc.thonly.reverie_dreams.paper.danmaku.BoundDanmaku;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuModule;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuRules;
import cc.thonly.reverie_dreams.paper.danmakucrafting.DanmakuCraftingModule;
import cc.thonly.reverie_dreams.paper.danmakucrafting.DanmakuTableController;
import cc.thonly.reverie_dreams.paper.specialweapons.LunarWeaponType;
import cc.thonly.reverie_dreams.paper.specialweapons.SpecialWeaponsModule;
import cc.thonly.reverie_dreams.paper.specialweapons.WeaponMaintenance;
import cc.thonly.reverie_dreams.paper.util.Ids;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.text.Component;
import net.momirealms.craftengine.bukkit.api.CraftEngineBlocks;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.entity.Sheep;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.Random;

import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.damage;
import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.item;
import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.max;
import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.plan;
import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.upgraded;

/** Player inventory, levels, native damage and loopback use packets in a disposable world. */
final class WeaponPlayerChecks {
    private final PlayerSmokeChecks tests;
    private final Player player;
    private final ProbeActions actions;
    private final boolean restart;
    private final Runnable complete;
    private final DanmakuRules rules = DanmakuModule.service().rules();
    private final Block bench;
    private DanmakuTableController table;
    private ItemStack host;
    private ItemStack ammo;
    private ItemStack reloaded;

    WeaponPlayerChecks(PlayerSmokeChecks tests, Player player, boolean restart, Runnable complete) {
        this.tests = tests;
        this.player = player;
        this.restart = restart;
        this.complete = complete;
        this.actions = new ProbeActions(tests, player, restart);
        this.bench = player.getWorld().getBlockAt(7, 142, 9);
    }

    void start() {
        var inv = player.getInventory();
        check(player.teleport(new Location(bench.getWorld(), 7.5, 142, 7.5, 0, 10)), "Weapon player positioned");
        inv.setHeldItemSlot(5);
        if (restart) {
            var stored = inv.getItem(8);
            var restored = BoundDanmaku.read(stored, rules);
            check(restored != null && damage(restored) == 476 && rules.upgrades(restored).total() == 1
                            && rules.properties(restored).templateId().equals("reverie_dreams:ramp_shot")
                            && Component.text("Saved leaf").equals(restored.getItemMeta().displayName()),
                    "Bound upgraded bullet survives restart with rank, trajectory, name and exact remaining ammo");
            check(WeaponMaintenance.disabled(inv.getItem(7)) && damage(inv.getItem(7)) == 1200,
                    "Broken gun survives restart at maximum damage");
            table = DanmakuCraftingModule.controllerAt(bench);
            check(table != null && table.item(0) == null && damage(table.item(1)) == 1,
                    "Unbinding keeps a worn pair of shears in the station through restart");
            inv.setHeldItemSlot(0);
            complete.run();
            return;
        }
        check(CraftEngineBlocks.place(bench.getLocation(), CraftEngineBlocks.byId(Ids.key("strength_table")).defaultState(), false),
                "Place dedicated strength table");
        table = DanmakuCraftingModule.controllerAt(bench);
        host = item("silver_sword");
        host.editMeta(meta -> meta.displayName(Component.text("Test sword")));
        host.setData(DataComponentTypes.DAMAGE, 8);
        ammo = upgraded();
        player.setLevel(1);
        check(table != null && table.offer(0, host) == null && table.offer(1, ammo) == null, "Load real strength table");
        tests.next(5, () -> actions.click(new ItemStack(Material.AIR), bench, 1, 6, this::bind));
    }

    private void bind() {
        var top = player.getOpenInventory().getTopInventory();
        check(top.getSize() == 9 && top.getItem(0) != null && BoundDanmaku.has(top.getItem(6)),
                "Real table use opens weapon hint and bound preview");
        tests.click(6, ClickType.LEFT);
        var inv = player.getInventory();
        check(table.item(0).equals(host) && table.item(1).equals(ammo) && player.getLevel() == 1 && inv.getItem(0) == null,
                "One level cannot pay two-level binding");
        player.setLevel(7);
        tests.click(6, ClickType.LEFT);
        var bound = inv.getItem(0);
        check(player.getLevel() == 5 && table.item(0) == null && table.item(1) == null && top.getItem(6) == null
                        && ammo.equals(BoundDanmaku.read(bound, rules)) && damage(bound) == 8,
                "Binding consumes both inputs and exactly two player levels");
        player.closeInventory();
        inv.setItem(0, null);
        inv.setItemInOffHand(new ItemStack(Material.STONE));
        actions.use(bound, 6, () -> {
            check(held().equals(bound) && !player.hasCooldown(ammo), "Busy offhand suppresses automatic bound shot");
            player.setSneaking(true);
            actions.use(held(), 4, this::fired);
        });
    }

    private void fired() {
        var payload = BoundDanmaku.read(held(), rules);
        check(payload != null && damage(payload) == max(payload) && player.hasCooldown(ammo)
                        && damage(held()) == damage(host) && rules.upgrades(payload).total() == 1,
                "Forced shot spends the last upgraded charge but keeps the host and depleted ammo, damage="
                        + (payload == null ? -1 : damage(payload)) + ", cooldown=" + player.getCooldown(ammo));
        var empty = held().clone();
        tests.next(player.getCooldown(ammo) + 2, () -> actions.use(held(), 5, () -> {
            check(empty.equals(held()) && !player.hasCooldown(ammo), "Depleted binding cannot fire again");
            player.setSneaking(false);
            player.getInventory().setItemInOffHand(null);
            reload(empty);
        }));
    }

    private void reload(ItemStack empty) {
        var inv = player.getInventory();
        inv.setItemInMainHand(null);
        table.offer(0, empty);
        table.offer(1, item("power"));
        check(table.craftTo(inv).status() == DanmakuTableController.Status.SUCCESS && player.getLevel() == 4,
                "Bound Power refill costs one player level");
        reloaded = inv.getItem(0).clone();
        inv.setItem(0, null);
        var payload = BoundDanmaku.read(reloaded, rules);
        check(damage(payload) == 476 && damage(reloaded) == 8, "Power restores 84 rounds without repairing the host");
        table.offer(0, reloaded);
        table.offer(1, new ItemStack(Material.SHEARS));
        for (int i = 1; i < 36; i++) inv.setItem(i, new ItemStack(Material.STONE, 64));
        check(table.craftTo(inv).status() == DanmakuTableController.Status.INVENTORY_FULL
                        && table.item(0).equals(reloaded) && damage(table.item(1)) == 0 && player.getLevel() == 4
                        && inv.getItem(0) == null, "One free slot cannot unbind two items or spend shears and levels");
        inv.remove(Material.STONE);
        check(table.craftTo(inv).status() == DanmakuTableController.Status.SUCCESS && player.getLevel() == 2
                        && inv.getItem(0).equals(host) && inv.getItem(1).equals(payload)
                        && damage(table.item(1)) == 1 && table.item(0) == null,
                "Unbinding returns exact items, uses two levels and one shears durability");
        inv.setItem(0, null);
        inv.setItem(1, null);
        var creative = reloaded.clone();
        table.offer(0, creative);
        player.setGameMode(GameMode.CREATIVE);
        check(table.craftTo(inv).status() == DanmakuTableController.Status.SUCCESS && damage(table.item(1)) == 1
                        && player.getLevel() == 2 && inv.getItem(0).equals(host) && inv.getItem(1).equals(payload),
                "Creative unbinding does not spend shears durability or experience");
        player.setGameMode(GameMode.SURVIVAL);
        inv.setItem(0, null);
        inv.setItem(1, null);
        var plain = rules.create("leaf", "red");
        plain.setData(DataComponentTypes.DAMAGE, max(plain) - 1);
        var pick = new ItemStack(Material.DIAMOND_PICKAXE);
        actions.use(plan(pick, plain).output(), 5, () -> {
            check(held().equals(pick) && !BoundDanmaku.has(held()) && player.hasCooldown(plain),
                    "Normal use fires bound ammo and removes only the spent plain bullet");
            shotgun();
        });
    }

    private void shotgun() {
        var module = SpecialWeaponsModule.service();
        var type = LunarWeaponType.SHOTGUN;
        var gun = module.create(type.itemPath());
        module.magazines().setRounds(gun, type.capacity());
        gun.setData(DataComponentTypes.DAMAGE, 1199);
        var inventory = player.getInventory();
        inventory.setItemInMainHand(gun);
        long before = module.guns().launchedCount();
        check(module.guns().fireShot(type, player, EquipmentSlot.HAND, false, new Random(17))
                        && module.guns().launchedCount() == before + type.pellets() && module.magazines().rounds(held()) == 7
                        && damage(held()) == 1200 && WeaponMaintenance.disabled(held()),
                "Lunar shotgun spends one round and one durability for eight pellets, held=" + held().getType()
                        + ", damage=" + damage(held()) + ", ammo=" + module.magazines().rounds(held()));
        player.setCooldown(held(), 0);
        check(!module.guns().fireShot(type, player, EquipmentSlot.HAND, false, new Random(17))
                && module.magazines().rounds(held()) == 7, "Broken gun cannot fire after cooldown");
        var broken = held().clone();
        var repaired = plan(broken, item("lunar_signal_coil")).output();
        check(damage(repaired) == 900 && module.magazines().rounds(repaired) == 7, "Gun repair preserves loaded rounds");
        var sheep = bench.getWorld().spawn(player.getLocation().add(1.5, 0, 0), Sheep.class, entity -> {
            entity.setAI(false);
            entity.setGravity(false);
        });
        try {
            var weapon = item("hakuroken");
            weapon.setData(DataComponentTypes.DAMAGE, max(weapon) - 1);
            inventory.setItemInMainHand(weapon);
            player.damageItemStack(EquipmentSlot.HAND, 1);
            double health = sheep.getHealth();
            player.attack(sheep);
            check(sheep.getHealth() == health && WeaponMaintenance.disabled(held()), "Broken sword cannot perform a melee attack");
            inventory.setItemInMainHand(plan(held(), item("silver_block")).output());
            player.attack(sheep);
            check(sheep.getHealth() < health, "Repaired sword can attack the same target again");
        } finally {
            sheep.remove();
        }
        var normal = item("iron_bar");
        normal.setData(DataComponentTypes.DAMAGE, max(normal) - 1);
        inventory.setItemInMainHand(normal);
        player.damageItemStack(EquipmentSlot.HAND, 1);
        check(held().isEmpty(), "Ordinary repairable bar still breaks at zero durability");
        inventory.setItem(7, broken);
        inventory.setItem(8, reloaded);
        new RelicPlayerChecks(tests, player, actions,
                () -> new LunarPlayerChecks(tests, player, actions,
                        () -> new GuardPlayerChecks(tests, player, actions,
                                () -> new BlessingPlayerChecks(tests, player, actions, complete).start()).start()).start()).start();
    }

    private ItemStack held() { return player.getInventory().getItemInMainHand(); }
    private void check(boolean condition, String message) { tests.check(condition, message); }
}
