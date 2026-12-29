package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.data.danmaku.DanmakuCombat;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuBulletSpec;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuSpawner;
import cc.thonly.reverie_dreams.data.danmaku.stg.motion.DanmakuMotion;
import cc.thonly.reverie_dreams.data.danmaku.stg.motion.MotionSegment;
import cc.thonly.reverie_dreams.entity.misc.DanmakuEntity;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/** One timeline per duel bar. Telegraphs and shots share the same immutable sight lines. */
final class DuelCast {
    private static final int WARNING = 6;
    private static final int LIFETIME = 70;
    private final float damage;
    private record Expiry(int age, DanmakuEntity bullet) {}
    private final ArrayDeque<Expiry> deadlines = new ArrayDeque<>();
    private final DuelPatterns.Card card;
    private final DustParticleOptions ink;
    private final List<Muzzle> pending = new ArrayList<>();
    private int volley;
    private int nextWarning;
    private int fireAt = -1;

    private record Muzzle(Vec3 position, Vec3 direction, DanmakuBulletSpec bullet) {}

    DuelCast(DuelPatterns.Card card, BossPlan.Difficulty difficulty) {
        // Fast knives and round bullets can connect four times in a two-second window.
        float ceiling = switch (difficulty) {
            case EASY -> 1.5f;
            case NORMAL -> 2f;
            case HARD -> 2.25f;
            case LUNATIC -> 2.75f;
        };
        damage = Math.min(ceiling, BuiltInRegistryProviders.DANMAKU_TYPE.getValue(card.type()).getDamage());
        this.card = card;
        ink = new DustParticleOptions(card.accent(), .83f);
    }

    void cancel() {
        pending.clear();
        fireAt = -1;
        nextWarning = 0;
    }

    int tick(int age, ArenaOpponent boss, ServerPlayer player, BossFlight flight, Vec3 target,
             int color, double speedScale, List<DanmakuEntity> live) {
        ServerLevel world = player.level();
        // A projectile outside entity-ticking chunks stops ageing. Count its lifetime
        // against the duel clock too, so it cannot reserve a slot for the rest of the bar.
        while (!deadlines.isEmpty() && deadlines.peekFirst().age <= age) {
            var expired = deadlines.removeFirst().bullet;
            if (!expired.isRemoved()) {
                expired.discard();
                live.remove(expired);
            }
        }
        int before = live.size();
        // Flash where a bullet actually changes course, including the thaw after a time stop.
        for (var bullet : live) {
            if (bullet.tickCount == 0) continue;
            for (var segment : bullet.getDanmakuMotion().segments()) {
                if (bullet.tickCount == segment.at() || segment.is(MotionSegment.FREEZE)
                        && bullet.tickCount == segment.at() + segment.duration()) {
                    glint(world, bullet.position(), ink);
                    break;
                }
            }
        }
        if (age == fireAt - 3) {
            for (var muzzle : pending) {
                glint(world, muzzle.position.add(muzzle.direction.scale(.65)), ink);
            }
        }
        if (age >= fireAt && fireAt >= 0) {
            DanmakuBulletSpec first = null;
            for (var muzzle : pending) {
                if (live.size() >= 96) break;
                if (!safe(world, flight, muzzle.position)) continue;
                var aim = DanmakuCombat.Aim.towards(muzzle.direction);
                var bullet = DanmakuSpawner.spawn(world, boss, muzzle.position, aim.pitch(), aim.yaw(),
                        muzzle.bullet, (float) speedScale);
                if (bullet != null) {
                    if (first == null) first = muzzle.bullet;
                    bullet.disableNoteRicochet();
                    deadlines.addLast(new Expiry(age + LIFETIME, bullet));
                    live.add(bullet);
                }
            }
            if (first != null) {
                boss.fireSound(DuelSound.volley(first.type().getPath(), first.motion().segments(),
                        live.size() - before, card.interval(volley - 1)));
            }
            fireAt = -1;
            pending.clear();
        }
        if (age >= nextWarning && fireAt < 0) {
            for (int i = 0; i < card.lanes(); i++) {
                var shot = card.plot(i, volley);
                if (shot == null) continue;
                Vec3 source = flight.at(shot.x(), 1.55 + shot.y(), shot.z());
                if (!safe(world, flight, source)) continue;
                Vec3 aim = target.add(flight.right.scale(shot.aimX())).add(0, shot.aimY(), 0);
                Vec3 direction = aim.subtract(source).normalize();
                if (direction.lengthSqr() < .5) continue;
                int tint = (i + volley) % 3 == 0 ? color : card.accent();
                var motion = DanmakuMotion.of(Vec3.ZERO, 0, 0, shot.motion());
                var spec = new DanmakuBulletSpec(card.type(), tint, false, (float) shot.speed(),
                        .8f, damage, LIFETIME, motion, true);
                pending.add(new Muzzle(source, direction, spec));
                glint(world, source, new DustParticleOptions(tint, 1.15f));
            }
            fireAt = age + WARNING;
            nextWarning = age + card.interval(volley++);
        }
        return live.size() - before;
    }

    private static boolean safe(ServerLevel world, BossFlight flight, Vec3 source) {
        if (!flight.open(source)) return false;
        for (Player player : world.players()) {
            if (!player.isSpectator() && source.distanceToSqr(player.getBoundingBox().getCenter()) < 4) return false;
        }
        return true;
    }

    private static void glint(ServerLevel world, Vec3 point, DustParticleOptions color) {
        // Keep the cue for other observers when one fighter passes through the effect.
        for (ServerPlayer viewer : world.players()) {
            if (viewer.getEyePosition().distanceToSqr(point) < 2.25) continue;
            world.sendParticles(viewer, color, false, false, point.x, point.y, point.z, 1, 0, 0, 0, 0);
        }
    }
}
