package cc.thonly.reverie_dreams.smoke;

import cc.thonly.reverie_dreams.paper.danmaku.DanmakuModule;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuService;
import cc.thonly.reverie_dreams.paper.specialweapons.SpecialWeaponsModule;
import cc.thonly.reverie_dreams.paper.specialweapons.SpellWeather;
import cc.thonly.reverie_dreams.paper.specialweapons.WeaponMaintenance;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LightningStrike;
import org.bukkit.entity.Player;
import org.bukkit.entity.Sheep;
import org.bukkit.entity.Snowball;
import org.bukkit.entity.WindCharge;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.random.RandomGenerator;

import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.damage;
import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.item;
import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.max;
import static io.papermc.paper.datacomponent.DataComponentTypes.ATTACK_RANGE;
import static io.papermc.paper.datacomponent.DataComponentTypes.BLOCKS_ATTACKS;
import static io.papermc.paper.datacomponent.DataComponentTypes.CONSUMABLE;
import static io.papermc.paper.datacomponent.DataComponentTypes.DAMAGE;
import static io.papermc.paper.datacomponent.DataComponentTypes.DAMAGE_RESISTANT;
import static io.papermc.paper.datacomponent.DataComponentTypes.EQUIPPABLE;
import static io.papermc.paper.datacomponent.DataComponentTypes.FOOD;
import static io.papermc.paper.datacomponent.DataComponentTypes.KINETIC_WEAPON;
import static io.papermc.paper.datacomponent.DataComponentTypes.PIERCING_WEAPON;
import static io.papermc.paper.datacomponent.DataComponentTypes.SWING_ANIMATION;
import static io.papermc.paper.datacomponent.DataComponentTypes.USE_COOLDOWN;

final class GuardPlayerChecks {
    private final PlayerSmokeChecks tests;
    private final Player player;
    private final ProbeActions actions;
    private final Runnable complete;
    private final DanmakuService bullets = DanmakuModule.service();
    private final SpecialWeaponsModule weapons = SpecialWeaponsModule.service();
    private static final List<PotionEffectType> DRINK = List.of(PotionEffectType.STRENGTH, PotionEffectType.SPEED,
            PotionEffectType.JUMP_BOOST, PotionEffectType.NAUSEA);

    GuardPlayerChecks(PlayerSmokeChecks tests, Player player, ProbeActions actions, Runnable complete) {
        this.tests = tests;
        this.player = player;
        this.actions = actions;
        this.complete = complete;
    }

    void start() {
        check(player.teleport(new Location(player.getWorld(), 7.5, 160, 7.5, 0, 0)), "positioned");
        var shield = item("tengu_shield");
        var block = shield.getData(BLOCKS_ATTACKS);
        var equipment = shield.getData(EQUIPPABLE);
        check(max(shield) == 600 && block != null && block.blockDelaySeconds() == .35f && block.bypassedBy() != null
                && block.damageReductions().getFirst().horizontalBlockingAngle() == 90
                && block.itemDamage().threshold() == 3 && block.itemDamage().damageToApply(5) == 6
                && equipment != null && equipment.slot() == EquipmentSlot.OFF_HAND && !equipment.swappable(),
                "shield delay, arc, offhand, damage function and bypass tag");
        check(WeaponMaintenance.materials(shield, false).isEmpty(), "shield does not use the strength table");
        actions.use(shield, 1, () -> {
            check(player.hasActiveItem() && !player.isBlocking(), "shield not yet blocking");
            tests.next(8, this::blocked);
        });
    }

    private void blocked() {
        check(player.isBlocking(), "shield blocks after seven ticks");
        var mob = sheep(2.5);
        var health = player.getHealth();
        var difficulty = player.getWorld().getDifficulty();
        // In peaceful, Player.hurtServer rejects mob damage before consulting the shield.
        player.getWorld().setDifficulty(Difficulty.NORMAL);
        player.setInvulnerable(false);
        try {
            player.setNoDamageTicks(0);
            player.damage(5, mob);
            double front = player.getHealth();
            int blocked = damage(held());
            mob.teleport(player.getLocation().add(0, 0, -2.5));
            player.setNoDamageTicks(0);
            player.damage(4, mob);
            check(front == health && blocked == 6, "front hit costs six durability, hp=" + front + ", wear=" + blocked);
            check(player.getHealth() < health && damage(held()) == 6, "back hit bypasses shield");
        } finally {
            player.setInvulnerable(true);
            player.setHealth(health);
            mob.remove();
            player.getWorld().setDifficulty(difficulty);
        }
        actions.input("release", 2, this::parasol);
    }

    private void parasol() {
        var umbrella = item("yuka_flower_umbrella");
        var charge = umbrella.getData(KINETIC_WEAPON);
        var reach = umbrella.getData(ATTACK_RANGE);
        check(max(umbrella) == 800 && umbrella.hasData(DAMAGE_RESISTANT) && umbrella.hasData(PIERCING_WEAPON)
                && charge != null && charge.delayTicks() == 8 && charge.damageMultiplier() == 1.2f
                && charge.dismountConditions().minSpeed() == 7 && charge.knockbackConditions().maxDurationTicks() == 110
                && charge.damageConditions().maxDurationTicks() == 175 && reach != null && reach.minReach() == 2
                && reach.maxReach() == 4.5f && umbrella.getData(SWING_ANIMATION).duration() == 23,
                "parasol preserves sword and spear data");
        var mount = sheep(0);
        check(mount.addPassenger(player), "mounted");
        actions.use(umbrella, 4, () -> {
            check(player.hasActiveItem() && player.getCooldown(held()) > 85 && player.getCooldown(held()) <= 100,
                    "parasol cooldown starts on raise");
            for (var entity : List.of(player, mount)) {
                var speed = entity.getPotionEffect(PotionEffectType.SPEED);
                var resistance = entity.getPotionEffect(PotionEffectType.RESISTANCE);
                check(speed != null && speed.getAmplifier() == 2 && resistance != null && resistance.getAmplifier() == 1,
                        "speed III and resistance II on " + entity.getType());
            }
            player.leaveVehicle();
            mount.remove();
            var center = new Location(player.getWorld(), 7.5, 160, 7.5, 0, 0);
            check(player.teleport(center), "back on the guard platform");
            tests.next(2, this::projectiles);
        });
    }

    private void projectiles() {
        player.setRotation(0, 0);
        var incoming = snowball(.2, 2.5, -.1);
        var behind = snowball(.2, -2.5, .1);
        var leaving = snowball(-1, 2, .1);
        UUID front = bullet(0, 2, 180, null), back = bullet(0, -2, 0, null), own = bullet(-.5, 2, 180, player);
        var wall = player.getEyeLocation().add(1, 0, 1).getBlock();
        var previous = wall.getBlockData();
        wall.setType(Material.STONE, false);
        UUID covered = bullet(2, 2, 135, null);
        tests.next(2, () -> {
            try {
                check(player.equals(incoming.getShooter()) && incoming.getVelocity().getZ() > .04
                                && incoming.getVelocity().getZ() <= .051, "snowball reflected at half speed and attributed");
                check(behind.getShooter() == null && leaving.getShooter() == null, "rear and outgoing shots pass");
                check(!exists(front) && exists(back) && exists(own) && exists(covered),
                        "parasol dispels only visible incoming foreign rounds");
            } finally {
                for (var entity : List.of(incoming, behind, leaving)) entity.remove();
                for (var id : List.of(front, back, own, covered)) bullets.cancel(id);
                wall.setBlockData(previous, false);
            }
            var wave = new ArrayList<UUID>();
            for (int i = 0; i < 10; i++) wave.add(bullet(0, 2, 180, null));
            tests.next(1, () -> {
                long left = wave.stream().filter(GuardPlayerChecks::exists).count();
                check(left == 2, "eight per tick, remaining=" + left);
                tests.next(1, () -> {
                    check(wave.stream().noneMatch(GuardPlayerChecks::exists), "second tick clears remaining shots");
                    tests.next(42, () -> {
                        check(!player.hasActiveItem() && player.hasCooldown(held()) && !player.hasPotionEffect(PotionEffectType.SPEED)
                                && !player.hasPotionEffect(PotionEffectType.RESISTANCE), "guard ends before cooldown");
                        actions.input("release", 1, this::gourd);
                    });
                });
            });
        });
    }

    private UUID bullet(double x, double z, float yaw, Player owner) {
        var item = bullets.rules().create("fireball", "blue");
        var spec = new DanmakuService.LaunchSpec(bullets.rules().properties(item).withDamage(0), .05f, 0, 0, false);
        return bullets.launchOne(owner, item, player.getEyeLocation().add(x, 0, z), 0, yaw, spec);
    }

    private static boolean exists(UUID id) { return id != null && Bukkit.getEntity(id) != null; }

    private Snowball snowball(double x, double z, double velocity) {
        return player.getWorld().spawn(player.getEyeLocation().add(x, 0, z), Snowball.class, ball -> {
            ball.setGravity(false);
            ball.setVelocity(new Vector(0, 0, velocity));
        });
    }

    private void gourd() {
        var gourd = item("ibukiho");
        var use = gourd.getData(CONSUMABLE);
        check(max(gourd) == 1561 && gourd.hasData(DAMAGE_RESISTANT) && gourd.getData(FOOD).canAlwaysEat()
                && use != null && use.consumeSeconds() == 3 && use.consumeEffects().size() == 2
                && gourd.getData(USE_COOLDOWN).seconds() == 130, "gourd drink, fireproof and cooldown data");
        player.setFoodLevel(20);
        DRINK.forEach(player::removePotionEffect);
        actions.use(gourd, 8, () -> {
            check(player.hasActiveItem() && damage(held()) == 0, "can drink at full hunger");
            actions.input("release", 3, () -> {
                check(!player.hasActiveItem() && !player.hasCooldown(held()) && damage(held()) == 0
                        && DRINK.stream().noneMatch(player::hasPotionEffect), "early release is free");
                actions.use(null, 65, this::drank);
            });
        });
    }

    private void drank() {
        check(SpecialWeaponsModule.id(held()).equals("reverie_dreams:ibukiho") && damage(held()) == 10
                && player.getCooldown(held()) > 2580 && player.getCooldown(held()) <= 2600, "gourd retained and charged once");
        for (var kind : DRINK) {
            var effect = player.getPotionEffect(kind);
            check(effect != null && effect.getDuration() > 1180 && effect.getDuration() <= 1200 && effect.getAmplifier() == 0,
                    "sixty second " + kind.getKey());
            player.removePotionEffect(kind);
        }
        player.setCooldown(held(), 0);
        var worn = held().clone();
        worn.setData(DAMAGE, 1559);
        actions.use(worn, 65, () -> {
            check(WeaponMaintenance.disabled(held()) && damage(held()) == 1561, "final use keeps a disabled gourd");
            DRINK.forEach(player::removePotionEffect);
            player.setCooldown(held(), 0);
            player.setGameMode(GameMode.CREATIVE);
            actions.use(item("ibukiho"), 65, () -> {
                check(max(held()) == 1561 && damage(held()) == 0 && player.hasPotionEffect(PotionEffectType.STRENGTH),
                        "creative drink is free");
                DRINK.forEach(player::removePotionEffect);
                player.setGameMode(GameMode.SURVIVAL);
                weather();
            });
        });
    }

    private void weather() {
        var world = player.getWorld();
        boolean rain = world.hasStorm(), thunder = world.isThundering();
        int weather = world.getWeatherDuration(), storm = world.getThunderDuration();
        var target = sheep(3);
        var sword = item("sword_of_hisou");
        player.getInventory().setItemInMainHand(sword);
        player.setRotation(0, 0);
        var peach = item("ingredient/peach");
        sword.setData(DAMAGE, 300);
        var repair = weapons.repairs().preview(sword, peach.asQuantity(2));
        check(max(sword) == 1200 && repair != null && repair.materials() == 1 && repair.restored() == 300,
                "one peach restores 300 durability");
        world.setStorm(false);
        world.setThundering(false);
        RandomGenerator low = () -> 0L;
        RandomGenerator high = () -> -1L;
        weapons.weaponStrike(player, target, high);
        check(nearby(LightningStrike.class).isEmpty() && nearby(WindCharge.class).isEmpty(), "high roll is inert");
        weapons.weaponStrike(player, target, low);
        check(nearby(LightningStrike.class).size() == 1 && nearby(WindCharge.class).isEmpty(), "clear sky lightning only");
        nearby(LightningStrike.class).forEach(Entity::remove);
        world.setStorm(true);
        world.setThundering(true);
        world.setWeatherDuration(12000);
        world.setThunderDuration(12000);
        check(!SpellWeather.raining(world) && !SpellWeather.thundering(world), "weather switches precede rain intensity");
        tests.next(103, () -> {
            try {
                check(SpellWeather.thundering(world), "thunder reached this dimension");
                weapons.weaponStrike(player, target, low);
                var charges = nearby(WindCharge.class);
                check(charges.size() == 1 && player.equals(charges.getFirst().getShooter())
                        && charges.getFirst().getVelocity().getZ() > 1.45 && target.getFireTicks() == 40,
                        "thunder ignites and launches an attributed wind charge");
                weapons.weaponStrike(player, target, low);
                check(nearby(WindCharge.class).size() == 1, "wind cooldown suppresses second proc");
            } finally {
                nearby(LightningStrike.class).forEach(Entity::remove);
                nearby(WindCharge.class).forEach(Entity::remove);
                target.remove();
                world.setStorm(rain);
                world.setThundering(thunder);
                world.setWeatherDuration(weather);
                world.setThunderDuration(storm);
                player.getInventory().setItemInMainHand(null);
            }
            tests.next(102, complete);
        });
    }

    private <T extends Entity> List<T> nearby(Class<T> type) {
        return List.copyOf(player.getWorld().getNearbyEntitiesByType(type, player.getLocation(), 6));
    }

    private Sheep sheep(double z) {
        return player.getWorld().spawn(player.getLocation().add(0, 0, z), Sheep.class, entity -> {
            entity.setAI(false);
            entity.setGravity(false);
            entity.setSilent(true);
            entity.setAdult();
            entity.getAttribute(Attribute.MAX_HEALTH).setBaseValue(60);
            entity.setHealth(60);
        });
    }

    private ItemStack held() { return player.getInventory().getItemInMainHand(); }
    private void check(boolean condition, String detail) {
        if (!condition) detail += " [use=" + player.hasActiveItem() + ", ticks=" + player.getActiveItemUsedTime()
                + ", held=" + SpecialWeaponsModule.id(held()) + ", damage=" + damage(held())
                + ", cooldown=" + player.getCooldown(held()) + ", hp=" + player.getHealth() + "]";
        tests.check(condition, "Guard " + detail);
    }
}
