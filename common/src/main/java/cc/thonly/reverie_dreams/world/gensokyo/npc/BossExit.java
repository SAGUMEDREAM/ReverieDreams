package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.entity.misc.GapPortalEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.ChallengeText.message;

/** One non-saving portal per cleared field. The arena retains each winner's own return record. */
final class BossExit {
    private static final int WINDOW = 3 * 60 * 20;
    private static final int OPENING = 16;
    final ArenaPool.Lease lease;
    private final BossEffects.Farewell flourish;
    private final int opened;
    private final GapPortalEntity portal;

    BossExit(ServerLevel level, ArenaPool.Lease lease, Vec3 lastHit, int now) {
        this.lease = lease;
        this.opened = now;
        this.flourish = new BossEffects.Farewell(lease, lastHit.add(0, 1, 0), now + OPENING);
        portal = GapPortalEntity.arenaExit(level, WINDOW + 20);
        // The entry area stays ticketed, even when the last hit was high in the air or across the map.
        var spot = findSpot(level, lease);
        if (spot != null) {
            portal.setPos(Vec3.atBottomCenterOf(spot));
            if (level.addFreshEntity(portal)) return;
        }
        portal.discard();
    }

    private static BlockPos findSpot(ServerLevel level, ArenaPool.Lease lease) {
        var origin = lease.spawn();
        for (int radius = 2; radius <= 9; radius++) {
            for (int y : new int[]{0, 1, -1, 2, -2}) {
                for (int x = -radius; x <= radius; x++) {
                    for (int z = -radius; z <= radius; z++) {
                        if (Math.max(Math.abs(x), Math.abs(z)) != radius) continue;
                        var pos = origin.offset(x, y, z);
                        if (!lease.bounds().contains(Vec3.atCenterOf(pos)) || !BossStageCopy.safe(level, pos)) continue;
                        var box = new AABB(pos).inflate(.05, 0, .05).expandTowards(0, 1.2, 0);
                        if (level.noCollision(box) && level.players().stream()
                                .noneMatch(p -> p.getBoundingBox().intersects(box.inflate(.6)))) return pos;
                    }
                }
            }
        }
        return null;
    }

    private Component directions() {
        return portal.isRemoved() ? message("exit.blocked")
                : message("exit.portal", portal.blockPosition().toShortString());
    }

    boolean staying(ServerPlayer player, int now) {
        if (now - opened >= WINDOW || !player.isAlive() || !lease.bounds().contains(player.position())) return false;
        if (flourish.tick(player, now)) return true;
        if ((now - opened) % 20 == 0) {
            player.sendOverlayMessage(message("exit.time", directions(), Math.ceilDiv(WINDOW - (now - opened), 20)));
        }
        return portal.isRemoved() || !portal.getBoundingBox().intersects(player.getBoundingBox());
    }

    void close() {
        portal.discard();
    }
}
