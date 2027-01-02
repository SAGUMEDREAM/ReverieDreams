package cc.thonly.reverie_dreams.smoke;

import cc.thonly.reverie_dreams.paper.danmaku.DanmakuModule;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuService;
import cc.thonly.reverie_dreams.paper.specialweapons.SpecialWeaponsModule;
import cc.thonly.reverie_dreams.paper.specialweapons.SpellWeather;
import cc.thonly.reverie_dreams.paper.specialweapons.WeaponMaintenance;
import org.bukkit.Bukkit;
import org.bukkit.Difficulty;
import org.bukkit.GameRules;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Sheep;
import org.bukkit.entity.WindCharge;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.damage;
import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.item;
import static cc.thonly.reverie_dreams.smoke.WeaponMaintenanceChecks.max;
import static io.papermc.paper.datacomponent.DataComponentTypes.CONSUMABLE;
import static io.papermc.paper.datacomponent.DataComponentTypes.DAMAGE;
import static io.papermc.paper.datacomponent.DataComponentTypes.DYED_COLOR;
import static io.papermc.paper.datacomponent.DataComponentTypes.USE_COOLDOWN;

final class BlessingPlayerChecks {
    private static final String CANE = "wind_blessing_cane";
    private static final String PAGODA = "vaisravanas_pagoda";
    private final DanmakuService bullets = DanmakuModule.service();
    private final PlayerSmokeChecks tests;
    private final Player player;
    private final World world;
    private final ProbeActions actions;
    private final Runnable complete;
    private final List<LivingEntity> mobs = new ArrayList<>();
    private final List<Integer> pulses = new ArrayList<>();
    private final Difficulty difficulty;
    private final boolean drops, rain, thunder;
    private final int weather, storm;
    private Block wall;
    private BlockData previous;

    BlessingPlayerChecks(PlayerSmokeChecks tests, Player player, ProbeActions actions, Runnable complete) {
        this.tests = tests;
        this.player = player;
        this.world = player.getWorld();
        this.actions = actions;
        this.complete = complete;
        difficulty = world.getDifficulty();
        drops = world.getGameRuleValue(GameRules.MOB_DROPS);
        rain = world.hasStorm();
        thunder = world.isThundering();
        weather = world.getWeatherDuration();
        storm = world.getThunderDuration();
    }

    void start() {
        check(player.teleport(new Location(world, 7.5, 160, 7.5, 0, 0)), "positioned");
        world.setDifficulty(Difficulty.NORMAL);
        world.setGameRule(GameRules.MOB_DROPS, false);
        world.setThundering(false);
        rain(false);
        var cane = item(CANE);
        var use = cane.getData(CONSUMABLE);
        check(max(cane) == 250 && use != null && use.consumeSeconds() == 5
                && cane.getData(USE_COOLDOWN).seconds() == 360, "100-tick prayer and 360s cooldown");
        var ally = spawn(Sheep.class, 3, 0, 0);
        spawn(Creeper.class, -3, 0, 0);
        spawn(Sheep.class, 4, 13, 0);
        player.getInventory().setItemInMainHand(cane);
        var weapons = SpecialWeaponsModule.service();
        RandomGenerator middle = new RandomGenerator() {
            @Override public float nextFloat() { return .4f; }
            @Override public long nextLong() { return 0; }
        };
        weapons.weaponStrike(player, ally, middle);
        check(charges().isEmpty(), "40% roll misses in clear weather");
        rain(true);
        afterWeather(true, 105, () -> {
            weapons.weaponStrike(player, ally, middle);
            weapons.weaponStrike(player, ally, middle);
            var charges = charges();
            check(charges.size() == 2 && charges.stream().allMatch(c -> c.getShooter() == player
                    && Math.abs(c.getY() - player.getEyeLocation().getY()) < .001), "rain gives 50%, eye height, no proc cooldown");
            charges.forEach(Entity::remove);
            player.removePotionEffect(PotionEffectType.LUCK);
            player.removePotionEffect(PotionEffectType.REGENERATION);
            player.setExhaustion(0);
            player.setFoodLevel(4);
            player.setSaturation(0);
            actions.use(null, 3, () -> {
                check(!player.hasActiveItem(), "standing in rain cannot pray");
                actions.input("sneak", 3, () -> actions.use(null, 3, this::lowFood));
            });
        });
    }

    private void lowFood() {
        check(player.isSneaking() && !player.hasActiveItem() && !player.hasCooldown(held()), "needs five food or saturation");
        player.setFoodLevel(15);
        player.setSaturation(2.5f);
        rain(false);
        afterWeather(false, 105, () -> actions.use(null, 4, () -> {
            check(!player.hasActiveItem(), "no prayer in clear weather");
            rain(true);
            afterWeather(true, 105, () -> actions.use(null, 12, () -> {
                check(player.hasActiveItem(), "started in rain");
                rain(false);
                afterWeather(false, 90, () -> tests.next(2, this::weatherStopped));
            }));
        }));
    }

    private void weatherStopped() {
        freeInterrupt("clearing skies");
        rain(true);
        afterWeather(true, 105, () -> actions.use(null, 12, () -> {
            check(player.hasActiveItem(), "restarted in rain");
            actions.input("stand", 4, () -> {
                freeInterrupt("standing");
                actions.input("sneak", 3, () -> actions.use(null, 106, this::blessed));
            });
        }));
    }

    private void freeInterrupt(String reason) {
        check(!player.hasActiveItem() && !player.hasCooldown(held()) && !player.hasPotionEffect(PotionEffectType.LUCK)
                && player.getFoodLevel() == 15 && player.getSaturation() == 2.5f, reason + " interrupts without cost");
    }

    private void blessed() {
        check(!player.hasActiveItem() && max(held()) == 250 && damage(held()) == 0
                        && player.getFoodLevel() == 12 && player.getSaturation() == 0
                        && player.getCooldown(held()) > 7175 && player.getCooldown(held()) <= 7200,
                "paid saturation then three hunger, no durability loss");
        for (LivingEntity ally : List.of(player, mobs.getFirst())) {
            var luck = ally.getPotionEffect(PotionEffectType.LUCK);
            var regen = ally.getPotionEffect(PotionEffectType.REGENERATION);
            check(luck != null && luck.getDuration() > 3575 && luck.getAmplifier() == 1
                    && regen != null && regen.getDuration() > 1175 && regen.getAmplifier() == 0,
                    "luck II and regeneration I on " + ally.getType());
        }
        check(!mobs.get(1).hasPotionEffect(PotionEffectType.LUCK)
                && !mobs.get(2).hasPotionEffect(PotionEffectType.LUCK), "hostiles and high targets outside blessing");
        clearMobs();
        player.setCooldown(held(), 0);
        player.removePotionEffect(PotionEffectType.LUCK);
        player.removePotionEffect(PotionEffectType.REGENERATION);
        player.setFoodLevel(20);
        player.setSaturation(5);
        rain(false);
        var pagoda = item(PAGODA);
        pagoda.setData(DAMAGE, 241);
        afterWeather(false, 105, () -> actions.use(pagoda, 4, () -> {
            check(damage(held()) == 241 && !player.hasCooldown(held()) && !player.hasPotionEffect(PotionEffectType.STRENGTH),
                    "nine durability cannot fund a field");
            actions.input("stand", 2, () -> actions.use(null, 2, this::fan));
        }));
    }

    private void fan() {
        var shots = lasers();
        check(shots.size() == 5 && damage(held()) == 242 && player.getCooldown(held()) > 100,
                "direct fan and durability, shots=" + shots.size());
        var angles = shots.stream().map(b -> Math.round(Math.toDegrees(Math.atan2(-b.velocity().getX(),
                b.velocity().getZ())))).sorted().toList();
        check(angles.equals(List.of(-12L, -6L, 0L, 6L, 12L)), "fan angles " + angles);
        for (var b : shots) {
            var p = b.properties();
            check(p.damage() == 7 && p.collisionScale() == 1 && p.scale() == 1.25f && b.duration() == 120
                    && Math.abs(b.velocity().length() - 2.5) < .001 && b.position().getWorld().getEntity(b.id())
                    instanceof ItemDisplay display && display.getItemStack().getData(DYED_COLOR).color().asRGB() == 16776998,
                    "yellow direct laser, speed, scale, hitbox and duration");
            bullets.cancel(b.id());
        }
        check(!spawn(Creeper.class, 0, 0, 5).isInRain(), "direct burn target is dry");
        player.setCooldown(held(), 0);
        actions.use(null, 6, () -> {
            var enemy = mobs.getFirst();
            check(enemy.getFireTicks() > 65 && hits(enemy, 7) == 1, "direct hit burns, hp=" + enemy.getHealth()
                    + " fire=" + enemy.getFireTicks());
            lasers().forEach(b -> bullets.cancel(b.id()));
            clearMobs();
            player.setCooldown(held(), 0);
            actions.input("sneak", 3, this::field);
        });
    }

    private void field() {
        spawn(Creeper.class, 4, 0, 0);
        spawn(Creeper.class, -5, 0, 0);
        spawn(Creeper.class, 0, 0, 6);
        spawn(Creeper.class, 5, 0, 5);
        spawn(Creeper.class, 0, 0, -4);
        wall = player.getEyeLocation().subtract(0, 0, 2).getBlock();
        previous = wall.getBlockData();
        wall.setType(Material.STONE, false);
        check(!player.hasLineOfSight(mobs.getLast()), "obscured close target");
        var pagoda = item(PAGODA);
        pagoda.setData(DAMAGE, 240);
        actions.use(pagoda, 4, () -> {
            check(damage(held()) == 250 && WeaponMaintenance.disabled(held()) && player.getCooldown(held()) > 875,
                    "field spends the last ten durability without breaking");
            watch(0);
        });
    }

    private void watch(int ticks) {
        if (player.hasPotionEffect(PotionEffectType.STRENGTH)) {
            var luck = player.getPotionEffect(PotionEffectType.LUCK);
            var strength = player.getPotionEffect(PotionEffectType.STRENGTH);
            var fire = player.getPotionEffect(PotionEffectType.FIRE_RESISTANCE);
            check(luck != null && luck.getAmplifier() == 1 && luck.getDuration() > 103 && strength.getAmplifier() == 0
                    && strength.getDuration() > 83 && fire != null && fire.getDuration() > 83 && fire.getAmplifier() == 0,
                    "aura pulse " + (pulses.size() + 1));
            pulses.add(ticks);
            player.removePotionEffect(PotionEffectType.STRENGTH);
        }
        if (ticks == 6) {
            for (int i = 0; i < 3; i++) {
                var target = mobs.get(i);
                check(hits(target, 5) == 1 && target.getFireTicks() > 39, "pulse hits nearest visible #" + i
                        + " hp=" + target.getHealth() + " fire=" + target.getFireTicks());
            }
            check(mobs.get(3).getHealth() == 100 && mobs.get(4).getHealth() == 100,
                    "field skips fourth and hidden targets");
            player.getInventory().setItemInMainHand(null);
        }
        if (ticks < 250) {
            tests.next(2, () -> watch(ticks + 2));
            return;
        }
        try {
            check(pulses.size() == 7 && pulses.getFirst() == 0, "all seven pulses after unequipping " + pulses);
            for (int i = 1; i < 7; i++) check(Math.abs(pulses.get(i) - 40 * i) <= 12, "pulse " + i + " on schedule");
            check(mobs.get(3).getHealth() == 100 && mobs.get(4).getHealth() == 100, "target filters held for 12s");
            check(mobs.subList(0, 3).stream().allMatch(target -> hits(target, 5) >= 6),
                    "repeated targeted hits " + mobs.stream().map(m -> hits(m, 5)).toList());
        } finally {
            wall.setBlockData(previous, false);
            clearMobs();
            lasers().forEach(b -> bullets.cancel(b.id()));
            world.setGameRule(GameRules.MOB_DROPS, drops);
            world.setStorm(rain);
            world.setThundering(thunder);
            world.setWeatherDuration(weather);
            world.setThunderDuration(storm);
            world.setDifficulty(difficulty);
            player.removePotionEffect(PotionEffectType.LUCK);
            player.removePotionEffect(PotionEffectType.FIRE_RESISTANCE);
        }
        actions.input("stand", 2, complete);
    }

    private List<DanmakuService.BulletSnapshot> lasers() {
        return bullets.snapshots().stream().filter(b -> player.getUniqueId().equals(b.owner())
                && Bukkit.getEntity(b.id()) instanceof ItemDisplay d
                && SpecialWeaponsModule.id(d.getItemStack()).equals("reverie_dreams:danmaku/laser")).toList();
    }

    private long hits(LivingEntity mob, double damage) {
        return bullets.recentImpacts().stream().filter(b -> mob.getUniqueId().equals(b.target())
                && Math.abs(b.damage() - damage) < .01).count();
    }

    private void afterWeather(boolean expected, int remaining, Runnable after) {
        if (SpellWeather.raining(world) == expected) after.run();
        else if (remaining <= 0) throw new AssertionError("Rain gradient did not reach " + expected);
        else tests.next(1, () -> afterWeather(expected, remaining - 1, after));
    }

    private void rain(boolean raining) {
        world.setStorm(raining);
        world.setWeatherDuration(12000);
    }

    private List<WindCharge> charges() {
        return List.copyOf(world.getNearbyEntitiesByType(WindCharge.class, player.getLocation(), 4));
    }

    private <T extends LivingEntity> T spawn(Class<T> kind, int x, int y, int z) {
        var mob = world.spawn(player.getLocation().add(x, y, z), kind, e -> {
            e.setAI(false);
            e.setGravity(false);
            e.setSilent(true);
            e.setRemoveWhenFarAway(false);
            e.getAttribute(Attribute.MAX_HEALTH).setBaseValue(100);
            e.getAttribute(Attribute.KNOCKBACK_RESISTANCE).setBaseValue(1);
            e.setHealth(100);
        });
        mobs.add(mob);
        return mob;
    }

    private void clearMobs() {
        mobs.forEach(Entity::remove);
        mobs.clear();
    }

    private ItemStack held() { return player.getInventory().getItemInMainHand(); }

    private void check(boolean condition, String message) {
        if (!condition) message += " [active=" + player.hasActiveItem() + ", sneak=" + player.isSneaking()
                + ", rain=" + world.hasStorm() + ", food=" + player.getFoodLevel() + "+" + player.getSaturation()
                + ", held=" + SpecialWeaponsModule.id(held()) + ", damage=" + damage(held())
                + ", cd=" + (held().isEmpty() ? 0 : player.getCooldown(held())) + "]";
        tests.check(condition, "Blessing " + message);
    }
}
