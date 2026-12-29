package cc.thonly.reverie_dreams.data.danmaku.stg.runtime;

import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuBulletSpec;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuLaser;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuMath;
import cc.thonly.reverie_dreams.data.danmaku.stg.motion.DanmakuMotion;
import cc.thonly.reverie_dreams.data.danmaku.stg.motion.MotionSegment;
import cc.thonly.reverie_dreams.data.danmaku.stg.shape.EmitShape;
import cc.thonly.reverie_dreams.data.danmaku.stg.shape.EmitShape.Shot;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Block-scale geometry sampled at release. +Z points down the firing line, even in vertical combat. */
record SpellFormation(Vec3 focus, SpellAimFrame frame, double distance) {
    static final double FREE_AIM_RANGE = 12;
    private static final double LANE_SPACING = 1.55;

    static SpellFormation towards(Vec3 origin, Vec3 focus, float fallbackYaw) {
        Vec3 delta = focus.subtract(origin);
        float[] angles = DanmakuMath.pitchYaw(origin, focus);
        float yaw = delta.horizontalDistanceSqr() < 1e-8 ? fallbackYaw : angles[1];
        return new SpellFormation(focus, new SpellAimFrame(angles[0], yaw), delta.length());
    }

    /** Keep remote sources on the caster's side of the encounter, including at melee distance. */
    Vec3 offset(Vec3 local) {
        double reach = Math.min(7, distance * .48);
        if (local.lengthSqr() > reach * reach) local = local.normalize().scale(reach);
        return frame.toWorld(local);
    }

    private float spacing() {
        return (float) Math.toDegrees(2 * Math.atan2(LANE_SPACING * .5, Math.clamp(distance, 4, 24)));
    }

    List<Shot> shots(EmitShape shape, float pitch, float yaw, int tick, int available) {
        if (available <= 0) return List.of();
        return switch (shape.type()) {
            case AIM -> shape.emit(pitch, yaw);
            case MATRIX -> {
                var shots = shape.emit(pitch, yaw);
                yield shots.subList(0, Math.min(available, shots.size()));
            }
            case FAN -> fan(shape.count(), shape.spread(), pitch, yaw, tick, available);
            case RING, MULTI_RING -> rings(shape, pitch, yaw, tick, available);
        };
    }

    private List<Shot> fan(int count, float spread, float pitch, float yaw, int tick, int available) {
        // Zero spread is a scatter emitter. It samples an independent velocity for each pellet.
        if (spread == 0) return EmitShape.fan(Math.min(count, available), 0).emit(pitch, yaw);
        float step = spacing();
        int fit = Math.max(3, 1 + (int) (Math.abs(spread) / step));
        int lanes = Math.min(Math.min(count, available), Math.min(fit, 29));
        // Preserve the aimed centre of an odd fan and the central gap of an even one.
        if (lanes > 1 && (lanes & 1) != (count & 1)) lanes--;
        if (lanes == 1) return List.of(new Shot(pitch, yaw, 1, Vec3.ZERO));
        float width = Math.copySign(Math.max(Math.abs(spread), (lanes - 1) * step), spread);
        var shots = new ArrayList<Shot>(lanes);
        // Bank the outer lanes about the centre. A whole sweep keeps its authored yaw and handedness.
        double rise = tick / 20 % 2 == 0 ? .65 : -.65;
        for (int i = 0; i < lanes; i++) {
            float across = 2f * i / (lanes - 1) - 1;
            shots.add(new Shot(pitch - elevation(across * rise), yaw + across * width * .5f, 1, Vec3.ZERO));
        }
        return shots;
    }

    private List<Shot> rings(EmitShape shape, float pitch, float yaw, int tick, int available) {
        int layers = Math.min(available, shape.rings());
        var shots = new ArrayList<Shot>();
        for (int layer = 0; layer < layers; layer++) {
            float radius = shape.radius() + layer * shape.ringRadiusStep();
            float speed = 1 + layer * shape.ringSpeedStep();
            float phase = shape.startAngle() + layer * shape.ringAngleStep();
            int beat = tick / 20 + layer;
            boolean hoop = shape.faceOutward() && shape.count() >= 6 && (beat & 1) != 0;
            int count = Math.min(shape.count(), available / layers);
            if (shape.faceOutward()) {
                count = Math.min(count, hoop ? 12 : Math.min(32, (int) (360 / spacing())));
            }
            for (int i = 0; i < count; i++) {
                float angle = phase + i * 360f / count;
                Vec3 offset = radius == 0 ? Vec3.ZERO : DanmakuMath.direction(0, yaw + angle).scale(radius);
                if (hoop) {
                    // A standing oval with a walkable opening to the left or right of the sampled target.
                    // Its lower edge passes just above the floor of a level duel.
                    double a = Math.toRadians(yaw + angle);
                    double x = 2.75 * Math.cos(a) + ((beat & 2) == 0 ? 2.35 : -2.35);
                    double y = .85 + 1.5 * Math.sin(a);
                    float[] aim = DanmakuMath.pitchYaw(Vec3.ZERO, new Vec3(x, y, Math.max(4, distance)));
                    shots.add(new Shot(pitch + aim[0], aim[1], speed, offset));
                } else if (shape.faceOutward()) {
                    // The ground wave meets a standing player's legs, leaving space for a jump.
                    shots.add(new Shot(pitch + elevation(.48), yaw + angle, speed, offset));
                } else {
                    // Parallel arrays and speed stacks keep their own offsets and timing.
                    shots.add(new Shot(pitch, yaw, speed, offset));
                }
            }
        }
        return shots;
    }

    private float elevation(double blocks) {
        return (float) Math.toDegrees(Math.atan2(blocks, Math.max(4, distance)));
    }

    /** Capture the same local axes for later turns and acceleration as for the initial shot. */
    DanmakuBulletSpec orient(DanmakuBulletSpec bullet) {
        DanmakuMotion motion = bullet.motion();
        List<MotionSegment> segments = motion.segments();
        List<MotionSegment> oriented = null;
        for (int i = 0; i < segments.size(); i++) {
            MotionSegment s = segments.get(i);
            if (s.is(MotionSegment.ROTATE) || s.is(MotionSegment.TURN) || s.is(MotionSegment.ORBIT)
                    || s.is(MotionSegment.ACCELERATE_VECTOR) || s.is(MotionSegment.LATERAL_WAVE)) {
                if (oriented == null) oriented = new ArrayList<>(segments);
                oriented.set(i, new MotionSegment(s.at(), s.type(), s.value(), frame.toWorld(s.axis()),
                        frame.toWorld(s.center()), s.centerMode(), s.duration(), s.payload(), s.beam()));
            }
        }
        return oriented == null ? bullet : bullet.withMotion(new DanmakuMotion(motion.velocity(),
                motion.acceleration(), motion.spin(), motion.origin(), oriented));
    }

    /** Preserve scripted stops, launches and splits. Free-flight shots need to cross a real arena. */
    DanmakuBulletSpec flight(DanmakuBulletSpec bullet, float scale) {
        var motion = bullet.motion();
        if (bullet.speed() <= 0 || scale <= 0 || motion.acceleration() != 0) return bullet;
        for (var segment : motion.segments()) {
            if (!segment.is(MotionSegment.ROTATE) && !segment.is(MotionSegment.LINEAR)) return bullet;
        }
        float raw = bullet.speed() * scale;
        // Compress both ends of the speed range without collapsing the order of multi-speed volleys.
        float ceiling = (float) Math.clamp(distance / 14, .3, .73);
        float speed = .18f + (ceiling - .18f) * raw / (.5f + raw);
        int life = bullet.lifetime();
        if (life > 0 && motion.segments().isEmpty()) {
            life = Math.max(life, (int) Math.ceil(Math.clamp(distance + 3, 16, 32) / speed));
        }
        return new DanmakuBulletSpec(bullet.type(), bullet.color(), bullet.randomColor(), speed / scale,
                bullet.scale(), bullet.damage(), life, motion, bullet.interceptable());
    }

    DanmakuLaser beam(DanmakuLaser cue) {
        Vec3 direction = frame.toWorld(DanmakuMath.direction(cue.pitch(), cue.yaw()));
        float[] angles = DanmakuMath.pitchYaw(Vec3.ZERO, direction);
        float length = Math.max(cue.length(), (float) Math.min(distance + 1.5, 24));
        return new DanmakuLaser(cue.at(), angles[0], angles[1], length, cue.width(),
                Math.max(12, cue.warnTicks()), cue.activeTicks(), cue.sweepPerTick(), cue.color(),
                cue.offset(), cue.sweepHalfAngle());
    }
}
