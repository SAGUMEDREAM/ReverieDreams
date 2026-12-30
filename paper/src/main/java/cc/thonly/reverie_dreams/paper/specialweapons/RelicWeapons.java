package cc.thonly.reverie_dreams.paper.specialweapons;

import cc.thonly.reverie_dreams.paper.danmaku.DanmakuModule;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuRules;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuService;
import cc.thonly.reverie_dreams.paper.danmaku.ShotEffect;
import cc.thonly.reverie_dreams.paper.util.Ids;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import org.bukkit.GameMode;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

import static cc.thonly.reverie_dreams.paper.specialweapons.GunsService.Status;
import static cc.thonly.reverie_dreams.paper.specialweapons.GunsService.UseResult;

/** Altar weapons share the straight projectile factory and cancel delayed waves on shutdown. */
final class RelicWeapons {
    private static final String MOD = Ids.MOD_ID + ":";
    private static final String GOHEI = MOD + "hakurei_cane";
    private static final String BRANCH = MOD + "horai-dama_no_eda";
    private static final String KNIFE = MOD + "knife";
    private static final int[] LANES = {0, -1, 1};
    private static final int[] KNIFE_YAWS = {0, -6, -3, 3, 6};
    private static final int MAX_BULLETS = 64;
    private static final DanmakuRules.Properties KNIFE_DEFAULTS = new DanmakuRules.Properties(
            MOD + "single", 1, 2, MOD + "danmaku_generic", 1.8f, 1.4f, 0, false, false, 1, -1);

    private final JavaPlugin plugin;
    private final Set<BukkitRunnable> pending = new HashSet<>();

    RelicWeapons(JavaPlugin plugin) { this.plugin = plugin; }

    static boolean handles(String id) {
        return Pagoda.ID.equals(id) || GOHEI.equals(id) || BRANCH.equals(id) || KNIFE.equals(id);
    }

    UseResult use(Player player, EquipmentSlot hand, String id) {
        var stack = player.getInventory().getItem(hand);
        if (player.hasCooldown(stack)) return new UseResult(Status.COOLDOWN, 0, true);
        return switch (id) {
            case GOHEI -> {
                boolean focused = player.isSneaking();
                int lanes = consumePower(player, focused ? 3 : 1);
                if (lanes == 0) yield new UseResult(Status.REFUSED, 0, true);
                int immediate = amulets(player, lanes, focused);
                schedule(player, () -> amulets(player, lanes, focused), 4, 10);
                yield finish(player, hand, stack, 5, 1, immediate);
            }
            case BRANCH -> {
                schedule(player, () -> fireballs(player), 5, 10, 15);
                yield finish(player, hand, stack, 100, 1, 0);
            }
            case KNIFE -> knives(player, hand, stack);
            case Pagoda.ID -> {
                boolean domain = player.isSneaking();
                int cost = domain ? 10 : 1;
                if (player.getGameMode() != GameMode.CREATIVE && Pagoda.remaining(stack) < cost)
                    yield new UseResult(Status.REFUSED, 0, true);
                if (domain) {
                    var pulse = Pagoda.activate(player);
                    schedule(player, pulse, 0, 40, 80, 120, 160, 200, 240);
                }
                yield finish(player, hand, stack, domain ? 900 : 120, cost, domain ? 0 : Pagoda.fire(player));
            }
            default -> throw new IllegalArgumentException(id);
        };
    }

    private UseResult finish(Player player, EquipmentSlot hand, ItemStack stack, int cooldown, int wear, int emitted) {
        player.setCooldown(stack, cooldown);
        WeaponMaintenance.hurt(player, hand, wear);
        return new UseResult(Status.CAST, emitted, false);
    }

    private static int consumePower(Player player, int limit) {
        if (player.getGameMode() == GameMode.CREATIVE) return limit;
        var inventory = player.getInventory();
        int consumed = 0;
        for (int slot = 0; slot < inventory.getSize() && consumed < limit; slot++) {
            var ammo = inventory.getItem(slot);
            if (!SpecialWeaponsModule.id(ammo).equals(MOD + "power")) continue;
            int used = Math.min(ammo.getAmount(), limit - consumed);
            inventory.setItem(slot, used == ammo.getAmount() ? null : ammo.asQuantity(ammo.getAmount() - used));
            consumed += used;
        }
        return consumed;
    }

    private void schedule(Player player, Runnable wave, int... delays) {
        var world = player.getWorld();
        for (int delay : delays) {
            var job = new BukkitRunnable() {
                @Override public void run() {
                    pending.remove(this);
                    if (player.isOnline() && player.isValid() && !player.isDead() && player.getWorld() == world) wave.run();
                }
            };
            job.runTaskLater(plugin, delay);
            pending.add(job);
        }
    }

    void disable() {
        pending.forEach(BukkitRunnable::cancel);
        pending.clear();
    }

    private static int amulets(Player player, int lanes, boolean focused) {
        var service = DanmakuModule.service();
        var eye = service.projectileAim(player, 3.4f);
        var right = eye.getDirection().crossProduct(new Vector(0, 1, 0));
        if (right.lengthSquared() > 1e-8) right.normalize();
        else right.zero();
        var item = service.rules().create("amulet", "red");
        var base = service.rules().properties(item);
        // spawnByItemStack shoots with the original velocity before the weapon replaces the component.
        var spec = new DanmakuService.LaunchSpec(base.withSpeed(3.4f, 1), base.actualSpeed(), 0, .8f, false);
        int emitted = 0;
        for (int i = 0; i < lanes; i++) {
            int side = LANES[i];
            var source = eye.clone().add(right.clone().multiply(side));
            if (service.launchOne(player, item, source, eye.getPitch(), eye.getYaw() - side, spec,
                    focused ? ShotEffect.Basic.FOCUSED : ShotEffect.Basic.ORDINARY) != null) emitted++;
        }
        player.getWorld().playSound(player.getLocation(), MOD + "fire", SoundCategory.NEUTRAL, 1, 1);
        return emitted;
    }

    private static void fireballs(Player player) {
        var service = DanmakuModule.service();
        var eye = service.projectileAim(player, 1.5f);
        for (int side : LANES) {
            var item = service.rules().randomColour("fireball");
            var base = service.rules().properties(item);
            var properties = base.withDamage(3).withSpeed(1.5f, 1).withScale(1.15f);
            var spec = new DanmakuService.LaunchSpec(properties, base.actualSpeed(), 0, .8f, false);
            var id = service.launchOne(player, item, eye, eye.getPitch(), eye.getYaw() + side * 10, spec,
                    ShotEffect.Basic.IGNITE);
            if (side == 0 && id != null) player.getWorld().playSound(eye, MOD + "fire", SoundCategory.BLOCKS, 1, 1);
        }
    }

    private UseResult knives(Player player, EquipmentSlot hand, ItemStack stack) {
        var service = DanmakuModule.service();
        var base = DanmakuRules.propertiesOrDefault(stack, KNIFE_DEFAULTS).withSpeed(3, 1);
        var visual = Objects.requireNonNull(CraftEngineItems.byId(MOD + "holder/knife_display")).buildBukkitItem();
        int launched = 0;
        int budget = MAX_BULLETS;
        for (int i = 0; i < base.count() && budget > 0; i++) {
            var group = ShotEffect.knives();
            // Knife uses Aim.from (manual direction unless a target was explicitly locked).
            var eye = service.combat().directAim(player);
            for (int yaw : KNIFE_YAWS) {
                if (budget-- <= 0) break;
                var properties = base.withDamage(yaw == 0 ? 5.5f : 4.5f);
                var spec = new DanmakuService.LaunchSpec(properties, properties.actualSpeed(), .35f, 0, false);
                if (service.launchOne(player, visual, eye, eye.getPitch(), eye.getYaw() + yaw, spec, group) != null)
                    launched++;
            }
        }
        player.getWorld().playSound(player.getLocation(), MOD + "fire", SoundCategory.NEUTRAL, 1, 1);
        return finish(player, hand, stack, 40, base.infinite() ? 0 : 5, launched);
    }
}
