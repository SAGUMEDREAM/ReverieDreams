package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.data.danmaku.stg.OrientedBoxVolume;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Blow;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Strike;

/** A single committed blow. A new instance, and therefore a fresh hit set, is created for each follow-up. */
final class BossMelee {
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private final Strike strike;
    private final Vec3 start, end, forward;
    private final int hand;
    private final Set<UUID> contacted = new HashSet<>();
    private boolean stopped;

    BossMelee(Strike strike, Vec3 start, Vec3 feet, Vec3 forward, int hand) {
        this.strike = strike;
        this.start = start;
        this.forward = forward;
        this.hand = hand;
        double distance = feet.subtract(start).horizontalDistance();
        // Finish just past the locked position. A second attack must telegraph its new facing.
        double length = Math.min(strike.reach(), distance + 1.15);
        double rise = Math.clamp(feet.y - start.y, -2, 2) * Math.min(1, length / Math.max(1, distance));
        end = start.add(forward.scale(length)).add(0, rise, 0);
    }

    Vec3 path(double fraction) {
        double arc = strike.blow() == Blow.DIVE ? 1.25 * Math.sin(fraction * Math.PI) : 0;
        return start.lerp(end, fraction).add(0, arc, 0);
    }

    Vec3 blade(double fraction) {
        return forward.yRot((float) Math.toRadians(hand * (fraction - .5) * 132));
    }

    Vec3 warning(double fraction) {
        return switch (strike.blow()) {
            case DASH, DIVE -> path(fraction).add(0, .22, 0);
            case SLASH -> start.add(blade(fraction).scale(strike.reach())).add(0, .85, 0);
            case STOMP -> start.add(forward.yRot((float) (Math.PI * 2 * fraction)).scale(strike.reach())).add(0, .12, 0);
            case THRUST, PALM, LIFT -> start.add(forward.scale(fraction * strike.reach())).add(0, .76, 0);
        };
    }

    private static OrientedBoxVolume box(Vec3 center, Vec3 facing, double halfWidth, double height, double depth) {
        return new OrientedBoxVolume(center, new Vec3(halfWidth, height, depth),
                UP.cross(facing), UP, facing);
    }

    boolean intersects(AABB body, Vec3 before, Vec3 after, int frame) {
        double reach = strike.reach();
        double radius = strike.radius();
        return switch (strike.blow()) {
            case DASH, DIVE -> {
                Vec3 motion = after.subtract(before);
                if (motion.lengthSqr() < 1.0E-8) yield false;
                Vec3 axis = motion.normalize();
                Vec3 right = UP.cross(axis).normalize();
                // Use only the successfully traversed segment, never the desired endpoint.
                yield new OrientedBoxVolume(before.lerp(after, .5).add(0, .88, 0),
                        new Vec3(radius, .69, motion.length() * .5 + .24),
                        right, axis.cross(right), axis).intersects(body);
            }
            case SLASH -> {
                // Sample the moving blade, not the rectangular hull of the entire sector.
                boolean hit = false;
                for (int i = 0; i <= 4 && !hit; i++) {
                    Vec3 dir = blade((frame + i / 4.0) / strike.active());
                    hit = box(start.add(dir.scale(reach * .5)).add(0, .97, 0),
                            dir, radius, .55, reach * .5).intersects(body);
                }
                yield hit;
            }
            case STOMP -> {
                double x = Math.clamp(start.x, body.minX, body.maxX) - start.x;
                double z = Math.clamp(start.z, body.minZ, body.maxZ) - start.z;
                yield x * x + z * z <= reach * reach && body.minY <= start.y + .56 && body.maxY > start.y - radius;
            }
            case PALM, THRUST, LIFT -> box(start.add(forward.scale(reach * .5)).add(0,
                            strike.blow() == Blow.LIFT ? .56 + .6 * frame : .95, 0),
                    forward, radius, strike.blow() == Blow.THRUST ? .38 : .67, reach * .5).intersects(body);
        };
    }

    void apply(ArenaOpponent boss, BossFlight flight, List<ServerPlayer> fighters,
               int frame, float damage, BossTelegraph effects) {
        if (stopped) return;
        Vec3 before = boss.position();
        if (strike.blow().travels()) stopped = !flight.chargeTo(path((frame + 1.0) / strike.active()));
        Vec3 after = boss.position();
        effects.swing(this, strike, frame);
        boolean sounded = false;
        for (var player : fighters) {
            if (!player.isAlive() || player.isRemoved() || player.level() != boss.level()
                    || player.isSpectator() || player.isCreative() || player.getAbilities().invulnerable
                    || !flight.contains(player.position()) || contacted.contains(player.getUUID())) continue;
            var body = player.getBoundingBox();
            if (!intersects(body, before, after, frame)) continue;
            var level = player.level();
            if (level.clip(new ClipContext(after.add(0, .9, 0), body.getCenter(),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, boss)).getType() != HitResult.Type.MISS) continue;
            // Respect shields and vanilla immunity. An attack held against a shield cannot hit again.
            contacted.add(player.getUUID());
            if (!player.hurtServer(level, boss.damageSources().mobAttack(boss), damage)) continue;
            if (strike.blow() == Blow.LIFT || strike.blow() == Blow.STOMP) {
                Vec3 away = player.position().subtract(after).multiply(1, 0, 1).normalize();
                player.push(away.x * .18, strike.blow() == Blow.LIFT ? .32 : .14, away.z * .18);
                player.hurtMarked = true;
            }
            effects.impact(body.getCenter(), !sounded);
            sounded = true;
        }
    }
}
