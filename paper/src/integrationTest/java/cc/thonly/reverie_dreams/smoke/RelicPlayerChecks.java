package cc.thonly.reverie_dreams.smoke;

import cc.thonly.reverie_dreams.paper.danmaku.BoundDanmaku;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuModule;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuService;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuService.BulletSnapshot;
import cc.thonly.reverie_dreams.paper.danmaku.ShotEffect;
import cc.thonly.reverie_dreams.paper.specialweapons.GunsService;
import cc.thonly.reverie_dreams.paper.specialweapons.SpecialWeaponsModule;
import cc.thonly.reverie_dreams.paper.specialweapons.WeaponMaintenance;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Husk;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Sheep;
import org.bukkit.entity.Wither;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;
import java.util.UUID;

import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.damage;
import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.item;
import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.max;
import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.plan;

/** Linked to the weapons fixture so all hand actions use the same ordered client receipts. */
final class RelicPlayerChecks {
    private final PlayerSmokeChecks tests;
    private final Player player;
    private final ProbeActions actions;
    private final Runnable complete;
    private Difficulty originalDifficulty;
    private final DanmakuService bullets = DanmakuModule.service();
    private final SpecialWeaponsModule weapons = SpecialWeaponsModule.service();

    RelicPlayerChecks(PlayerSmokeChecks tests, Player player, ProbeActions actions, Runnable complete) {
        this.tests = tests;
        this.player = player;
        this.actions = actions;
        this.complete = complete;
    }

    void start() {
        clear();
        var world = player.getWorld();
        world.getBlockAt(7, 159, 7).setType(Material.STONE, false);
        check(player.teleport(new Location(world, 7.5, 160, 7.5, 0, 0)), "positioned above other test entities");
        var staff = item("hakurei_cane");
        var branch = item("horai-dama_no_eda");
        var knife = item("knife");
        check(max(staff) == 250 && max(branch) == 300 && max(knife) == 240, "original durability 250, 300 and 240");
        knife.setData(DataComponentTypes.DAMAGE, 120);
        check(plan(knife, item("silver_ingot")) == null && WeaponMaintenance.materials(knife, false).isEmpty(),
                "silver knife cannot use the strength table repair path");
        branch.setData(DataComponentTypes.DAMAGE, 150);
        var preview = weapons.repairs().preview(branch, item("green_orb_block").asQuantity(4));
        check(preview != null && preview.materials() == 2 && damage(preview.result()) == 0,
                "exact two-orb anvil preview, no third material");
        var inv = player.getInventory();
        inv.setItemInMainHand(staff);
        var result = weapons.use(player, EquipmentSlot.HAND);
        check(result.status() == GunsService.Status.REFUSED && !player.hasCooldown(staff) && damage(held()) == 0
                && shots().isEmpty(), "no Power makes no bullet, wear or cooldown");
        player.setGameMode(GameMode.CREATIVE);
        player.setSneaking(true);
        result = weapons.use(player, EquipmentSlot.HAND);
        check(result.emitted() == 3 && damage(held()) == 0 && player.getCooldown(staff) == 5,
                "creative focus starts with three lanes, no Power and a five-tick cooldown");
        check(weapons.use(player, EquipmentSlot.HAND).status() == GunsService.Status.COOLDOWN,
                "repeat click cannot create a fourth wave");
        player.setGameMode(GameMode.SURVIVAL);
        tests.next(13, () -> {
            wave(3, true);
            clear();
            inv.setItem(4, item("power"));
            inv.setItemInOffHand(item("power"));
            player.setSneaking(true);
            actions.use(item("hakurei_cane"), 14, this::focused);
        });
    }

    private void focused() {
        wave(2, true);
        check(player.getInventory().getItem(4) == null && player.getInventory().getItemInOffHand().isEmpty()
                        && damage(held()) == 1, "two Power across hands paid once for six amulets");
        player.setSneaking(false);
        clear();
        player.getInventory().setItem(4, item("power").asQuantity(4));
        var ammo = bullets.rules().create("ball", "purple");
        var bound = plan(item("hakurei_cane"), ammo).output();
        actions.use(bound, 14, () -> {
            wave(1, false);
            check(damage(held()) == 1 && player.getInventory().getItem(4).getAmount() == 3
                            && ammo.equals(BoundDanmaku.read(held(), bullets.rules())),
                    "ordinary click gives native cast priority, leaves bound ammo alone");
            clear();
            player.setSneaking(true);
            actions.use(held(), 4, () -> {
                var payload = BoundDanmaku.read(held(), bullets.rules());
                var power = player.getInventory().getItem(4);
                check(payload != null && damage(payload) == 1 && damage(held()) == 1
                                && power != null && power.getAmount() == 3 && shots().size() == 1,
                        "forced use spends only the bound round, ammo=" + (payload == null ? -1 : damage(payload))
                                + ", host=" + damage(held()) + ", Power=" + (power == null ? 0 : power.getAmount())
                                + ", shots=" + shots().size() + ", sneaking=" + player.isSneaking());
                clear();
                player.getInventory().setItem(4, null);
                player.setSneaking(false);
                branch();
            });
        });
    }

    private void wave(int lanes, boolean focused) {
        var shots = shots();
        check(shots.size() == 3 * lanes, "amulet count " + shots.size() + " for " + lanes + " lanes");
        check(shots.getFirst().age() - shots.get(lanes).age() == 4
                        && shots.get(lanes).age() - shots.get(2 * lanes).age() == 6,
                "waves at 0, 4, 10 ticks, ages " + shots.stream().map(BulletSnapshot::age).toList());
        var red = bullets.rules().create("amulet", "red").getData(DataComponentTypes.DYED_COLOR);
        for (int i = 0; i < shots.size(); i++) {
            var shot = shots.get(i);
            int side = switch (i % lanes) { case 1 -> -1; case 2 -> 1; default -> 0; };
            var display = (ItemDisplay) Bukkit.getEntity(shot.id());
            double dx = shot.velocity().getX();
            var origin = shot.position().toVector().subtract(shot.velocity().clone().multiply(.99f * shot.age()))
                    .subtract(shot.velocity().clone().normalize().multiply(.8f));
            check(Math.abs(origin.getX() - (7.5 - side)) < .002 && Math.abs(dx - Math.sin(Math.toRadians(side)) * 1.2) < .0001
                            && Math.abs(shot.velocity().length() - 1.2) < .0001 && shot.properties().speed() == 3.4f
                            && shot.properties().damage() == 2 && red.equals(display.getItemStack().getData(DataComponentTypes.DYED_COLOR))
                            && state(display).contains("FOCUSED") == focused,
                    "red amulet " + i + " correct lane " + side + " and speed, x=" + origin.getX() + ", dx=" + dx);
        }
    }

    private void branch() {
        var stack = item("horai-dama_no_eda");
        player.getInventory().setItemInMainHand(stack);
        var result = weapons.use(player, EquipmentSlot.HAND);
        check(result.status() == GunsService.Status.CAST && shots().isEmpty() && damage(held()) == 1
                && player.getCooldown(stack) == 100, "branch spends one durability and waits five ticks");
        tests.next(6, () -> {
            check(shots().size() == 3, "first fireball wave");
            player.setRotation(90, 0);
            tests.next(11, () -> {
                var shots = shots();
                check(shots.size() == 9 && shots.get(0).age() - shots.get(3).age() == 5
                                && shots.get(3).age() - shots.get(6).age() == 5,
                        "three waves of three at 5, 10 and 15 ticks");
                for (int i = 0; i < 9; i++) {
                    var shot = shots.get(i);
                    var p = shot.properties();
                    int yaw = (i < 3 ? 0 : 90) + switch (i % 3) { case 1 -> -10; case 2 -> 10; default -> 0; };
                    var visual = ((ItemDisplay) Bukkit.getEntity(shot.id())).getItemStack();
                    check(p.damage() == 3 && p.speed() == 1.5f && p.scale() == 1.15f && p.collisionScale() == 1.1f
                                    && Math.abs(shot.velocity().length() - 1.1) < .0001
                                    && Math.abs(shot.velocity().getX() + Math.sin(Math.toRadians(yaw)) * 1.1) < .0001
                                    && visual.hasData(DataComponentTypes.DYED_COLOR), "fireball " + i + " aimed at " + yaw);
                }
                clear();
                player.setRotation(0, 0);
                var target = subject(Sheep.class, 2);
                player.setCooldown(held(), 0);
                actions.use(item("horai-dama_no_eda"), 8, () -> {
                    check(target.getFireTicks() >= 50 && target.getHealth() <= 57
                                    && player.hasCooldown(held()) && damage(held()) == 1,
                            "branch ignites on real damage, ticks=" + target.getFireTicks() + ", hp=" + target.getHealth());
                    target.remove();
                    tests.next(10, this::knife);
                });
            });
        });
    }

    private void knife() {
        clear();
        var stack = item("knife");
        player.getInventory().setItemInMainHand(stack);
        var result = weapons.use(player, EquipmentSlot.HAND);
        check(result.emitted() == 5 && shots().size() == 5 && player.getCooldown(stack) == 40 && damage(held()) == 5,
                "knife costs five wear for one fan and 40 ticks");
        int i = 0;
        for (int yaw : new int[]{0, -6, -3, 3, 6}) {
            var shot = shots().get(i++);
            var visual = ((ItemDisplay) Bukkit.getEntity(shot.id())).getItemStack();
            check(SpecialWeaponsModule.id(visual).equals("reverie_dreams:holder/knife_display")
                            && shot.properties().scale() == 1.8f && shot.properties().speed() == 3
                            && shot.properties().damage() == (yaw == 0 ? 5.5f : 4.5f)
                            && shot.position().distance(player.getEyeLocation()) < .001
                            && Math.abs(shot.velocity().getX() + Math.sin(Math.toRadians(yaw)) * 3) <= .0182,
                    "knife " + i + " model, eye origin, angle " + yaw + " with 0.35 spread");
        }
        clear();
        originalDifficulty = player.getWorld().getDifficulty();
        player.getWorld().setDifficulty(Difficulty.NORMAL);
        var undead = subject(Husk.class, 1.65);
        var second = subject(Sheep.class, 3);
        undead.setMaximumNoDamageTicks(0);
        second.setMaximumNoDamageTicks(0);
        player.setCooldown(stack, 0);
        stack = item("knife");
        stack.setData(DataComponentTypes.DAMAGE, 239);
        actions.use(stack, 5, () -> {
            check(held().isEmpty(), "last throw breaks the ordinary silver knife");
            check(undead.isValid() && second.isValid(), "undead and second target present for the entire fan");
            check(Math.abs(undead.getHealth() - 46) < .01 && Math.abs(second.getHealth() - 51) < .01,
                    "two hits per target, +2 magic per undead hit, hp=" + undead.getHealth() + "/" + second.getHealth());
            undead.remove();
            second.remove();
            clear();
            immunity();
        });
    }

    private void immunity() {
        var target = subject(Husk.class, 2);
        player.getInventory().setItemInMainHand(item("knife"));
        var melee = DamageSource.builder(DamageType.PLAYER_ATTACK).withDirectEntity(player).withCausingEntity(player).build();
        target.damage(4, melee);
        check(Math.abs(target.getHealth() - 54) < .01, "silver melee adds two once to the original four");
        target.setNoDamageTicks(20);
        target.setLastDamage(100);
        var ball = bullets.rules().create("fireball", "blue");
        var props = bullets.rules().properties(ball);
        var eye = player.getEyeLocation();
        UUID id = bullets.launchOne(player, ball, eye, 0, 0, new DanmakuService.LaunchSpec(props, 3, 0, 0, false),
                ShotEffect.Basic.IGNITE);
        tests.next(3, () -> {
            check(target.getHealth() == 54 && target.getFireTicks() <= 0 && target.getNoDamageTicks() > 10
                            && bullets.recentImpacts().stream().anyMatch(hit -> hit.bullet().equals(id) && hit.damage() == 0),
                    "immunity blocks damage and ignition without shortening the window");
            var pellet = item("lunar_bullet_pellet");
            var spec = new DanmakuService.LaunchSpec(props.withDamage(2.5f), 3, 0, 0, false);
            for (int i = 0; i < 8; i++) bullets.launchOne(player, pellet, eye, 0, 0, spec);
            tests.next(3, () -> {
                check(Math.abs(target.getHealth() - 34) < .01 && target.getNoDamageTicks() > 10,
                        "eight independent lunar pellets spend 20 hp, leave normal immunity, hp=" + target.getHealth());
                target.remove();
                check(ShotEffect.Basic.ORDINARY.damage(28, player, true, "reverie_dreams:lunar_bullet_sniper") == 28 * .65f
                                && ShotEffect.Basic.ORDINARY.damage(28, player, false, "reverie_dreams:lunar_bullet_sniper") == 28,
                        "player-to-player sniper scaling only");
                var boss = player.getWorld().spawn(eye.clone().add(0, 8, 0), Wither.class,
                        entity -> entity.setAI(false));
                try {
                    check(ShotEffect.Basic.FOCUSED.damage(2, boss, true, "reverie_dreams:amulet") == 2 * 1.15f
                                    && ShotEffect.Basic.ORDINARY.damage(2, boss, true, "reverie_dreams:amulet") == 2
                                    && ShotEffect.Basic.FOCUSED.damage(2, player, true, "reverie_dreams:amulet") == 2,
                            "focused amulets scale only against bosses");
                } finally {
                    boss.remove();
                    player.getWorld().setDifficulty(originalDifficulty);
                }
                var wall = eye.clone().add(0, 0, 1).getBlock();
                wall.setType(Material.STONE, false);
                var shotId = bullets.launchOne(player, ball, eye, 0, 0,
                        new DanmakuService.LaunchSpec(props, 1, 0, .8f, false));
                var shot = bullets.snapshots().stream().filter(s -> s.id().equals(shotId)).findFirst().orElseThrow();
                check(Math.abs(shot.position().getZ() - 7.8) < .0001, "muzzle stops 0.2 blocks before cover");
                wall.setType(Material.AIR, false);
                clear();
                player.getInventory().setItemInMainHand(null);
                player.getInventory().setHeldItemSlot(0);
                complete.run();
            });
        });
    }

    private <T extends Mob> T subject(Class<T> type, double distance) {
        return player.getWorld().spawn(player.getEyeLocation().add(0, -.75, distance), type, mob -> {
            mob.setAI(false);
            mob.setGravity(false);
            mob.setSilent(true);
            if (mob instanceof Ageable ageable) ageable.setAdult();
            if (mob instanceof Husk husk) husk.setBaby(false);
            mob.getAttribute(Attribute.MAX_HEALTH).setBaseValue(60);
            mob.getAttribute(Attribute.ARMOR).setBaseValue(0);
            mob.setHealth(60);
            if (mob.getEquipment() != null) mob.getEquipment().setArmorContents(new ItemStack[4]);
        });
    }

    private String state(ItemDisplay display) {
        return display.getPersistentDataContainer().get(new NamespacedKey("reverie_dreams", "danmaku_projectile"),
                PersistentDataType.STRING);
    }

    private ItemStack held() { return player.getInventory().getItemInMainHand(); }
    private List<BulletSnapshot> shots() {
        return bullets.snapshots().stream().filter(s -> player.getUniqueId().equals(s.owner())).toList();
    }
    private void clear() { for (var shot : shots()) bullets.cancel(shot.id()); }
    private void check(boolean passed, String detail) { tests.check(passed, "Relic volley " + detail); }
}
