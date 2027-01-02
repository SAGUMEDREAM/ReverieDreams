package cc.thonly.reverie_dreams.smoke;

import cc.thonly.reverie_dreams.paper.danmaku.DanmakuModule;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuService;
import cc.thonly.reverie_dreams.paper.specialweapons.GunsService;
import cc.thonly.reverie_dreams.paper.specialweapons.LunarWeaponType;
import cc.thonly.reverie_dreams.paper.specialweapons.MagazineService;
import cc.thonly.reverie_dreams.paper.specialweapons.SpecialWeaponsModule;
import cc.thonly.reverie_dreams.paper.specialweapons.WeaponMaintenance;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.text.Component;
import org.bukkit.Difficulty;
import org.bukkit.Material;
import org.bukkit.entity.Husk;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.List;

import static cc.thonly.reverie_dreams.paper.specialweapons.LunarWeaponType.PISTOL;
import static cc.thonly.reverie_dreams.paper.specialweapons.LunarWeaponType.RIFLE;
import static cc.thonly.reverie_dreams.paper.specialweapons.LunarWeaponType.SMG;
import static cc.thonly.reverie_dreams.paper.specialweapons.LunarWeaponType.SNIPER;

/** Uses only vanilla input packets for starting, scoping, firing, releasing and changing slots. */
final class LunarPlayerChecks {
    private final PlayerSmokeChecks tests;
    private final Player player;
    private final ProbeActions actions;
    private final Runnable complete;
    private final SpecialWeaponsModule module = SpecialWeaponsModule.service();
    private final GunsService guns = module.guns();
    private final MagazineService ammo = module.magazines();
    private final DanmakuService bullets = DanmakuModule.service();
    private long startCount;

    LunarPlayerChecks(PlayerSmokeChecks tests, Player player, ProbeActions actions, Runnable complete) {
        this.tests = tests;
        this.player = player;
        this.actions = actions;
        this.complete = complete;
    }

    void start() {
        clear();
        var inv = player.getInventory();
        inv.setHeldItemSlot(0);
        player.setRotation(0, 0);
        player.setLevel(0);
        inv.setItemInMainHand(gun(RIFLE, 4));
        verifyAim();
        var spare = module.create(PISTOL.magazinePath());
        spare.editMeta(meta -> meta.displayName(Component.text("Source only")));
        inv.setItemInOffHand(spare);
        inv.setItem(1, module.create(PISTOL.magazinePath()));
        inv.setItem(2, null);
        actions.input("sneak", 2, () -> {
            check(player.isSneaking(), "shift pressed");
            actions.use(gun(PISTOL, 4), 1, () -> {
                check(player.hasActiveItem() && rounds() == 4 && damage() == 0, "sneak starts use without reloading");
                actions.input("release", 3, this::reloaded);
            });
        });
    }

    private void verifyAim() {
        var world = player.getWorld();
        var difficulty = world.getDifficulty();
        world.setDifficulty(Difficulty.NORMAL);
        var eye = player.getEyeLocation();
        var wall = eye.clone().add(0, 0, 3).getBlock();
        var previous = wall.getBlockData();
        var target = world.spawn(eye.clone().add(.7, -1, 10), Husk.class, mob -> {
            mob.setAI(false);
            mob.setGravity(false);
            mob.setBaby(false);
        });
        try {
            var delta = target.getBoundingBox().getCenter().subtract(eye.toVector());
            var manual = eye.getDirection();
            var expected = Math.min(1.5, Math.toDegrees(manual.angle(delta)) * .35);
            target.setVelocity(new Vector(.65, 0, 0));
            var assisted = bullets.firearmAim(player, false).getDirection();
            var angle = Math.toDegrees(manual.angle(assisted));
            check(Math.abs(angle - expected) < .002 && assisted.getX() > 0,
                    "gun corrects 35 percent without lead, expected=" + expected + ", actual=" + angle);
            check(manual.distance(bullets.firearmAim(player, true).getDirection()) < 1.e-6,
                    "scoped sniper ignores aim assist");
            wall.setType(Material.STONE, false);
            check(manual.distance(bullets.firearmAim(player, false).getDirection()) < 1.e-6, "no assist through cover");
        } finally {
            wall.setBlockData(previous, false);
            target.remove();
            world.setDifficulty(difficulty);
        }
    }

    private void reloaded() {
        var inv = player.getInventory();
        var old = inv.getItem(2);
        check(!player.hasActiveItem() && rounds() == 15 && damage() == 0 && player.getCooldown(held()) > 0,
                "short release loads 15 with no shot and starts 26 tick cooldown");
        check(inv.getItemInOffHand().isEmpty() && ammo.rounds(inv.getItem(1)) == 15
                && ammo.rounds(old) == 4 && !old.getItemMeta().hasDisplayName(),
                "offhand preferred, old four rounds ejected without duplicating name");
        inv.setItem(1, null);
        inv.setItem(2, null);
        startCount = guns.launchedCount();
        actions.use(gun(PISTOL, 3), 9, () -> {
            aimed(PISTOL);
            actions.input("release", 3, () -> {
                check(!player.hasActiveItem() && fired() == 1 && rounds() == 2 && damage() == 1,
                        "aimed release fires only once on a second pistol");
                check(last().spec().divergence() == PISTOL.spread(true), "aimed pistol spread");
                swapFire();
            });
        });
    }

    private void swapFire() {
        startCount = guns.launchedCount();
        player.getInventory().setItemInOffHand(new ItemStack(Material.FLINT));
        actions.use(gun(SNIPER, 3), 10, () -> {
            aimed(SNIPER);
            actions.input("swap", 27, () -> {
                check(player.hasActiveItem() && rounds() == 2 && fired() == 1 && damage() == 1
                        && last().spec().divergence() == SNIPER.spread(true)
                        && player.getInventory().getItemInOffHand().getType() == Material.FLINT,
                        "swap fires scoped sniper without switching hands");
                actions.input("release", 2, () -> {
                    check(!player.hasActiveItem() && fired() == 1, "lowering after scoped fire cannot fire twice");
                    swapAuto();
                });
            });
        });
    }

    private void swapAuto() {
        startCount = guns.launchedCount();
        actions.use(gun(RIFLE, 20), 10, () -> {
            aimed(RIFLE);
            actions.input("swap", 11, () -> {
                check(fired() >= 3 && last().spec().divergence() == RIFLE.spread(true), "aimed rifle repeats");
                spacing(RIFLE);
                actions.input("swap", 4, () -> {
                    long stopped = fired();
                    tests.next(6, () -> {
                        check(player.hasActiveItem() && fired() == stopped && rounds() == 20 - stopped,
                                "second swap stops scoped automatic fire");
                        actions.input("stand", 3, () -> {
                            check(!player.hasActiveItem() && fired() == stopped, "standing lowers gun without a shot");
                            refill();
                        });
                    });
                });
            });
        });
    }

    private void refill() {
        startCount = guns.launchedCount();
        player.getInventory().setItemInOffHand(module.create(SMG.magazinePath()));
        actions.use(gun(SMG, 0), 8, () -> {
            check(rounds() == 40 && fired() == 0 && player.hasActiveItem() && player.hasCooldown(held()),
                    "empty trigger keeps use active during reload");
            tests.next(35, () -> {
                check(fired() >= 5 && rounds() == 40 - fired() && damage() == fired(), "SMG fires after reload");
                spacing(SMG);
                actions.input("release", 3, () -> {
                    long stopped = fired();
                    tests.next(4, () -> {
                        check(!player.hasActiveItem() && fired() == stopped && damage() == stopped, "release stops SMG");
                        semi();
                    });
                });
            });
        });
    }

    private void semi() {
        startCount = guns.launchedCount();
        actions.use(gun(PISTOL, 3), 14, () -> {
            check(fired() == 1 && rounds() == 2 && damage() == 1 && player.hasActiveItem(), "held pistol is semi-auto");
            actions.input("release", 2, () -> {
                startCount = guns.launchedCount();
                actions.use(gun(SMG, 3), 7, () -> {
                    check(!player.hasActiveItem() && rounds() == 0 && damage() == 3 && fired() == 3, "dry trigger stops");
                    broken();
                });
            });
        });
    }

    private void broken() {
        startCount = guns.launchedCount();
        var gun = gun(SMG, 5);
        gun.setData(DataComponentTypes.DAMAGE, 1198);
        actions.use(gun, 6, () -> {
            check(WeaponMaintenance.disabled(held()) && fired() == 2 && rounds() == 3 && !player.hasActiveItem(),
                    "automatic fire stops on final durability without losing gun");
            startCount = guns.launchedCount();
            player.getInventory().setItem(1, gun(RIFLE, 27));
            actions.use(gun(RIFLE, 30), 8, () -> {
                check(fired() >= 2 && rounds() == 30 - fired(), "hip rifle repeats");
                actions.input("next_slot", 7, () -> {
                    check(!player.hasActiveItem() && rounds() == 27 && damage() == 0
                                    && ammo.rounds(player.getInventory().getItem(0)) == 30 - fired(),
                            "switching to same model stops trigger and preserves both magazines");
                    clear();
                    var inv = player.getInventory();
                    inv.setItem(0, null);
                    inv.setItem(1, null);
                    inv.setHeldItemSlot(0);
                    complete.run();
                });
            });
        });
    }

    private void aimed(LunarWeaponType type) {
        var slow = player.getPotionEffect(PotionEffectType.SLOWNESS);
        check(player.hasActiveItem() && fired() == 0 && slow != null && slow.getAmplifier() == type.aimSlowness()
                && slow.getDuration() <= 4, "using and slowed after six ticks " + type);
    }

    private void spacing(LunarWeaponType type) {
        List<GunsService.Shot> shots = guns.recentShots();
        int size = shots.size();
        for (int i = size - (int) fired() + 1; i < size; i++) {
            int gap = shots.get(i).serverTick() - shots.get(i - 1).serverTick();
            if (gap != type.shotInterval()) throw new AssertionError("Lunar " + type + " interval " + gap
                    + " at " + i + "/" + size + " ticks="
                    + shots.subList(size - (int) fired(), size).stream().map(GunsService.Shot::serverTick).toList());
        }
        check(fired() >= 2, type + " shot interval=" + type.shotInterval());
    }

    private ItemStack gun(LunarWeaponType type, int count) {
        var item = module.create(type.itemPath());
        ammo.setRounds(item, count);
        return item;
    }

    private void clear() {
        for (var shot : bullets.snapshots()) if (player.getUniqueId().equals(shot.owner())) bullets.cancel(shot.id());
    }

    private GunsService.Shot last() { return guns.recentShots().getLast(); }
    private long fired() { return guns.launchedCount() - startCount; }
    private ItemStack held() { return player.getInventory().getItemInMainHand(); }
    private int rounds() { return ammo.rounds(held()); }
    private int damage() { return held().getDataOrDefault(DataComponentTypes.DAMAGE, 0); }
    private void check(boolean passed, String detail) {
        if (!passed) detail += " [use=" + player.hasActiveItem() + ", held=" + player.getActiveItemUsedTime()
                + ", sneak=" + player.isSneaking() + ", rounds=" + rounds() + ", damage=" + damage()
                + ", cooldown=" + player.getCooldown(held()) + ", count=" + fired() + "]";
        tests.check(passed, "Lunar " + detail);
    }
}
