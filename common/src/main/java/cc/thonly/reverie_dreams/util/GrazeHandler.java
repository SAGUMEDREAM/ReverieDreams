package cc.thonly.reverie_dreams.util;

import cc.thonly.reverie_dreams.data.danmaku.DanmakuCombat;
import cc.thonly.reverie_dreams.item.prop.BombItem;
import cc.thonly.reverie_dreams.networking.payload.CombatVisuals;
import dev.architectury.networking.NetworkManager;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import cc.thonly.reverie_dreams.entity.misc.BaseDanmakuEntity;
import cc.thonly.reverie_dreams.registry.content.sound.RDSoundEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import cc.thonly.reverie_dreams.util.sound.SoundEventPlayUtils;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Server-side graze detection driven by each projectile.
 *
 * Test the completed motion segment, once per eligible player per bullet.
 */
public final class GrazeHandler {
    private static final int SOUND_COOLDOWN_TICKS = 3;
    private static final double GRAZE_RADIUS = 1.5D;
    private static final double HIT_EXCLUSION = 0.05D;
    private static final Map<UUID, Integer> LAST_GRAZE_SOUND = new HashMap<>();

    private GrazeHandler() {
    }

    public static void clear() {
        LAST_GRAZE_SOUND.clear();
    }

    public static void tryGraze(BaseDanmakuEntity bullet, Vec3 start, int hitId) {
        if (!(bullet.level() instanceof ServerLevel level) || level.players().isEmpty()) return;
        Entity owner = bullet.getOwner();
        if (owner == null || owner instanceof Player) return;
        Vec3 end = bullet.position();
        double reach = GRAZE_RADIUS + Math.max(Math.abs(start.x - end.x), Math.abs(start.z - end.z));
        for (ServerPlayer player : level.players()) {
            double dx = player.getX() - end.x, dz = player.getZ() - end.z;
            if (Math.abs(dx) > reach || Math.abs(dz) > reach || player.getId() == hitId
                    || !player.isAlive() || player.isSpectator()
                    || player.isCreative() || !BombItem.hostile(player, bullet)) continue;
            double half = bullet.getBbHeight() * .5;
            Vec3 near = nearestPass(start.add(0, half, 0), end.add(0, half, 0),
                    DanmakuCombat.hitbox(player), bullet.getBbWidth() * .5, half);
            if (near == null || !bullet.markGrazed(player.getUUID())) continue;
            DanmakuCombat.graze(player, bullet);
            feedback(level, player, near);
        }
    }

    static Vec3 nearestPass(Vec3 start, Vec3 end, AABB box, double radius, double halfHeight) {
        Vec3 center = box.getCenter();
        Vec3 motion = end.subtract(start);
        double length = motion.lengthSqr();
        double t = length == 0 ? 0 : Math.clamp(center.subtract(start).dot(motion) / length, 0, 1);
        Vec3 near = start.lerp(end, t);
        if (near.distanceToSqr(center) > GRAZE_RADIUS * GRAZE_RADIUS) return null;
        AABB hit = box.inflate(radius + HIT_EXCLUSION, halfHeight + HIT_EXCLUSION, radius + HIT_EXCLUSION);
        return hit.contains(start) || hit.contains(end) || hit.clip(start, end).isPresent() ? null : near;
    }

    private static void feedback(ServerLevel level, ServerPlayer player, Vec3 near) {
        int now = level.getServer().getTickCount();
        Integer lastSound = LAST_GRAZE_SOUND.get(player.getUUID());
        if (lastSound != null && now - lastSound < SOUND_COOLDOWN_TICKS) {
            return;
        }

        LAST_GRAZE_SOUND.put(player.getUUID(), now);
        if (NetworkManager.canPlayerReceive(player, CombatVisuals.Impact.TYPE)) {
            CombatVisuals.send(player, new CombatVisuals.Impact(CombatVisuals.Kind.GRAZE, near));
        } else {
            SoundEventPlayUtils.playUISound(player, RDSoundEvents.GRAZE.value(), .45f, 1.3f);
        }
    }
}
