package cc.thonly.reverie_dreams.paper.specialitems2;

import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Follows CombatEffects.Shockwave, including the client's four-wave limit per viewer. */
final class BombWaves {
    private static final Particle.DustOptions GOLD = new Particle.DustOptions(Color.fromRGB(0xffe6a2), .76f);
    private final Map<UUID, ArrayDeque<Wave>> viewers = new HashMap<>();

    void show(Location origin, List<Location> fragments) {
        for (var viewer : origin.getWorld().getPlayers()) {
            if (viewer.getLocation().distanceSquared(origin) > 32 * 32) continue;
            var pending = viewers.computeIfAbsent(viewer.getUniqueId(), ignored -> new ArrayDeque<>());
            if (pending.size() == 4) pending.removeFirst();
            pending.addLast(new Wave(origin.clone().add(0, .6, 0), fragments));
            viewer.playSound(origin, Sound.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, .28f, .78f);
        }
    }

    void tick() {
        if (viewers.isEmpty()) return;
        viewers.entrySet().removeIf(entry -> {
            var viewer = Bukkit.getPlayer(entry.getKey());
            if (viewer == null) return true;
            entry.getValue().removeIf(wave -> wave.tick(viewer));
            return entry.getValue().isEmpty();
        });
    }

    void clear() { viewers.clear(); }

    private static final class Wave {
        private final Location center;
        private final List<Location> fragments;
        private int age;

        Wave(Location center, List<Location> fragments) {
            this.center = center;
            this.fragments = fragments;
        }

        boolean tick(Player viewer) {
            if (center.getWorld() != viewer.getWorld()) return true;
            if (age == 4 && !fragments.isEmpty())
                viewer.playSound(center, Sound.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, .65f, 1.6f);
            for (var fragment : fragments) {
                int elapsed = age - (int) (center.distance(fragment) / 2.5);
                if (elapsed == 0) {
                    viewer.spawnParticle(Particle.ELECTRIC_SPARK, fragment, 0, 0, .04, 0, 1);
                } else if (elapsed > 0 && elapsed <= 8 && elapsed % 2 == 0) {
                    double t = elapsed * elapsed / 64.0;
                    var glint = fragment.clone().add((center.getX() - fragment.getX()) * t,
                            (center.getY() - fragment.getY()) * t, (center.getZ() - fragment.getZ()) * t);
                    viewer.spawnParticle(Particle.DUST, glint, 1, 0, 0, 0, 0, GOLD);
                }
            }
            return ++age > 24;
        }
    }
}
