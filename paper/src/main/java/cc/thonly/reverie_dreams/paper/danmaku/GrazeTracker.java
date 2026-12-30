package cc.thonly.reverie_dreams.paper.danmaku;

import cc.thonly.reverie_dreams.paper.util.Ids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The sound throttle is per viewer. A silent graze still counts once per projectile and viewer. */
final class GrazeTracker {
    private static final double RADIUS = 1.5;
    private static final double HIT_EXCLUSION = .05;
    private final Map<UUID, Integer> lastSound = new HashMap<>();
    private final ArrayDeque<DanmakuService.Graze> recent = new ArrayDeque<>();

    private final DanmakuCombat combat;

    GrazeTracker(DanmakuCombat combat) {
        this.combat = combat;
    }

    void scan(DanmakuService.Bullet bullet, Entity owner, Location start, Location end, Entity hit) {
        if (owner == null || owner instanceof Player) return;
        double half = .25 * bullet.properties.collisionScale();
        double reach = RADIUS + Math.max(Math.abs(end.getX() - start.getX()), Math.abs(end.getZ() - start.getZ()));
        var from = new Vec3(start.getX(), start.getY() + half, start.getZ());
        var to = new Vec3(end.getX(), end.getY() + half, end.getZ());
        for (var player : start.getWorld().getPlayers()) {
            if (Math.abs(player.getX() - end.getX()) > reach || Math.abs(player.getZ() - end.getZ()) > reach
                    || player == hit || player.isDead() || player.getGameMode() == GameMode.SPECTATOR
                    || player.getGameMode() == GameMode.CREATIVE || DanmakuTargets.friendly(player, owner)) continue;
            var bounds = combat.hitbox(player);
            var pass = nearest(from, to, bounds, half);
            if (pass == null || !bullet.markGrazed(player.getUniqueId())) continue;
            combat.graze(player);
            feedback(player, bullet.display.getUniqueId(), pass);
        }
    }

    static Vec3 nearest(Vec3 start, Vec3 end, AABB bounds, double half) {
        Vec3 center = bounds.getCenter();
        Vec3 motion = end.subtract(start);
        double length = motion.lengthSqr();
        double t = length == 0 ? 0 : Math.clamp(center.subtract(start).dot(motion) / length, 0, 1);
        Vec3 near = start.lerp(end, t);
        if (near.distanceToSqr(center) > RADIUS * RADIUS) return null;
        AABB collision = bounds.inflate(half + HIT_EXCLUSION);
        if (collision.contains(start) || collision.contains(end) || collision.clip(start, end).isPresent()) return null;
        return near;
    }

    private void feedback(Player player, UUID bullet, Vec3 near) {
        int tick = Bukkit.getCurrentTick();
        var viewer = player.getUniqueId();
        boolean audible = tick - lastSound.getOrDefault(viewer, Integer.MIN_VALUE / 2) >= 3;
        if (audible) {
            lastSound.put(viewer, tick);
            player.playSound(player.getLocation(), Ids.MOD_ID + ":graze", SoundCategory.UI, .45f, 1.3f);
        }
        recent.addLast(new DanmakuService.Graze(bullet, viewer, tick, near.x, near.y, near.z, audible));
        if (recent.size() > 128) recent.removeFirst();
    }

    List<DanmakuService.Graze> recent() { return List.copyOf(recent); }
    void quit(UUID player) { lastSound.remove(player); }
    void clear() { lastSound.clear(); recent.clear(); }
}
