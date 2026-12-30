package cc.thonly.reverie_dreams.paper.specialweapons;

import cc.thonly.reverie_dreams.paper.danmaku.DanmakuModule;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuRules;
import cc.thonly.reverie_dreams.paper.danmaku.DanmakuService;
import cc.thonly.reverie_dreams.paper.danmaku.ShotEffect;
import cc.thonly.reverie_dreams.paper.util.Ids;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.Comparator;

final class Pagoda {
    private static final String MOD = Ids.MOD_ID + ":";
    static final String ID = MOD + "vaisravanas_pagoda";
    private static final DanmakuService.LaunchSpec DIRECT = laser(7, 2.5f, 1.25f, 1, 120);
    private static final DanmakuService.LaunchSpec FIELD = laser(5, 2.7f, 1, .85f, 100);

    private Pagoda() {}

    static int remaining(ItemStack stack) {
        return stack.getDataOrDefault(DataComponentTypes.MAX_DAMAGE, 0)
                - stack.getDataOrDefault(DataComponentTypes.DAMAGE, 0);
    }

    private static DanmakuService.LaunchSpec laser(float damage, float speed, float scale, float hitbox, int ticks) {
        // This is DanmakuTrajectory.spawnByItemStack, not the persistent beam entity.
        var properties = new DanmakuRules.Properties(MOD + "single", 1, damage, MOD + "danmaku_generic",
                scale, speed, 0, false, false, 1, hitbox);
        return new DanmakuService.LaunchSpec(properties, speed, 0, .9f, false, ticks, false);
    }

    static int fire(Player player) {
        var service = DanmakuModule.service();
        var eye = service.projectileAim(player, 0);
        var visual = service.rules().pagodaLaser();
        var group = ShotEffect.pagoda(true);
        int count = 0;
        for (int i = -2; i <= 2; i++) {
            if (service.launchOne(player, visual, eye, eye.getPitch(), eye.getYaw() + i * 6, DIRECT, group) != null)
                count++;
        }
        player.getWorld().playSound(player.getLocation(), MOD + "fire", SoundCategory.PLAYERS, 1, .8f);
        return count;
    }

    static Runnable activate(Player player) {
        player.getWorld().playSound(player.getLocation(), MOD + "spell_card", SoundCategory.PLAYERS, 1, 1);
        rings(player.getLocation());
        var group = ShotEffect.pagoda(false);
        return () -> pulse(player, group);
    }

    private static void pulse(Player player, ShotEffect group) {
        var eye = player.getEyeLocation();
        var world = player.getWorld();
        var targets = world.getNearbyLivingEntities(eye, 14, 8, 14,
                        e -> e instanceof Enemy && !e.isDead() && player.hasLineOfSight(e))
                .stream().sorted(Comparator.comparingDouble(e -> eye.distanceSquared(e.getLocation())))
                .limit(3).toList();
        if (!targets.isEmpty()) {
            var service = DanmakuModule.service();
            var visual = service.rules().pagodaLaser();
            for (LivingEntity enemy : targets) {
                var aim = eye.clone().setDirection(enemy.getEyeLocation().subtract(eye).toVector());
                service.launchOne(player, visual, eye, aim.getPitch(), aim.getYaw(), FIELD, group);
            }
        }
        var teams = Bukkit.getScoreboardManager().getMainScoreboard();
        var team = teams.getEntityTeam(player);
        // The aura runs from feet -4 to feet +6, independently of the enemy search at eye height.
        for (Player ally : world.getNearbyPlayers(player.getLocation().add(0, 1, 0), 14, 5, 14)) {
            if (ally.isDead() || ally.getGameMode() == GameMode.SPECTATOR) continue;
            if (player != ally && (team == null || !team.equals(teams.getEntityTeam(ally)))) continue;
            ally.addPotionEffect(new PotionEffect(PotionEffectType.LUCK, 120, 1));
            ally.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 100, 0));
            ally.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 100, 0));
        }
        rings(player.getLocation());
        world.playSound(player.getLocation(), MOD + "fire", SoundCategory.PLAYERS, .8f, 1.25f);
    }

    private static void rings(Location center) {
        ring(center, 3, .15);
        ring(center, 2.2, 1.2);
        ring(center, 1.4, 2.4);
        center.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, center.add(0, .9, 0), 12, 1.6, .5, 1.6, .02);
    }

    private static void ring(Location center, double radius, double height) {
        for (int i = 0; i < 16; i++) {
            double angle = Math.TAU * i / 16;
            center.getWorld().spawnParticle(Particle.END_ROD, center.getX() + Math.cos(angle) * radius,
                    center.getY() + height, center.getZ() + Math.sin(angle) * radius, 1, 0, 0, 0, 0);
        }
    }
}
