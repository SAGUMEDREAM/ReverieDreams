package cc.thonly.reverie_dreams.world.gensokyo.npc;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Per fighter, sampled every four active ticks. */
final class BossCover {
    static final int SAMPLE = 4;
    private int debt, nextCast, nextMove, fireAt;
    private boolean hidden;
    private Vec3 mark, familiar;

    void reset() {
        debt = nextCast = nextMove = 0;
        hidden = false;
        mark = familiar = null;
    }

    void observe(boolean blocked) {
        hidden = blocked;
        debt = Math.clamp(debt + (blocked ? SAMPLE : -SAMPLE), 0, 240);
    }

    boolean sheltered() { return hidden && debt >= 80; }
    boolean prolonged() { return hidden && debt >= 200; }

    static boolean obscured(BossSkillField field, ServerPlayer player) {
        Vec3 eye = field.boss.getEyePosition();
        Vec3 center = player.getBoundingBox().getCenter();
        Vec3 side = center.subtract(eye).cross(new Vec3(0, 1, 0)).normalize().scale(player.getBbWidth() * .42);
        return !field.clear(eye, player.getEyePosition()) && !field.clear(eye, center)
                && !field.clear(eye, center.add(side)) && !field.clear(eye, center.subtract(side));
    }

    void sample(BossSkillField field, ServerPlayer player, boolean focus, int age) {
        observe(field.eligible(player) && obscured(field, player));
        if (!hidden) {
            mark = familiar = null;
            return;
        }
        if (focus && debt >= 40 && age >= nextMove) {
            field.flight.seekSight(field, player.getBoundingBox().getCenter());
            nextMove = age + 16;
        }
        if (!sheltered() || age < nextCast || mark != null) return;
        mark = player.getBoundingBox().getCenter();
        fireAt = age + 24;
        nextCast = age + (prolonged() ? 52 : 72);
        player.sendOverlayMessage(Component.literal("掩体暴露 · 离开警示圈"));
        if (debt < 120) return;
        for (int i = 0; i < 8; i++) {
            Vec3 point = mark.add(field.right.yRot(i * .7853982f).scale(4));
            if (field.flight.open(point) && field.clear(point, mark)) {
                familiar = point;
                break;
            }
        }
    }

    void cast(BossSkillField field, ServerPlayer player, List<ServerPlayer> party, BossAttacks attacks, int age) {
        if (mark == null) return;
        if (age < fireAt) {
            if (age % SAMPLE == 0) {
                field.ring(mark.add(0, -.45, 0), 1.2, ParticleTypes.FLAME);
                field.ring(mark, 1.2 * (fireAt - age) / 24, field.tint);
                if (familiar != null) {
                    field.ring(familiar, .35, field.tint);
                    field.line(familiar, mark, ParticleTypes.END_ROD);
                }
            }
            return;
        }
        if (field.eligible(player) && obscured(field, player)) {
            field.disk(List.of(player), mark, 1.2, age, 3f, false);
            Vec3 source = familiar;
            if (source != null && field.flight.open(source) && field.clear(source, mark)
                    && party.stream().noneMatch(p -> p.getBoundingBox().getCenter().distanceToSqr(source) < 9))
                attacks.fan(source, mark, 3, 14, 0, .18f);
        }
        mark = familiar = null;
    }
}
