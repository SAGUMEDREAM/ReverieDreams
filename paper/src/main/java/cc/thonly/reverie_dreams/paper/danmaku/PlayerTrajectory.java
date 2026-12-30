package cc.thonly.reverie_dreams.paper.danmaku;

import cc.thonly.reverie_dreams.paper.danmaku.DanmakuMath.V;

import java.util.ArrayList;
import java.util.List;

/** PlayerTrajectory, PlayerTrajectoryCast and the motion segments used by the sixteen player templates. */
public final class PlayerTrajectory {
    public static final int LIFETIME = 65;
    public static final int FORK_TICK = 7;
    private static final V ZERO = new V(0, 0, 0);

    private PlayerTrajectory() {}

    public record Frame(V forward, V right, V up, V horizontal) {
        public static Frame of(float pitch, float yaw) {
            var forward = DanmakuMath.direction(pitch, yaw);
            var right = DanmakuMath.direction(0, yaw - 90);
            return new Frame(forward, right, forward.cross(right), DanmakuMath.direction(0, yaw));
        }

        public V direction(double degrees) {
            double angle = Math.toRadians(degrees);
            return forward.scale(Math.cos(angle)).add(right.scale(Math.sin(angle)));
        }
    }

    public record Shot(Frame frame, V offset, V velocity, float damage) {}
    public record Volley(int interval, List<List<Shot>> rounds) {}

    public static Volley plan(PlayerTrajectoryType type, float pitch, float yaw, float speed, float damage,
                              int count, DanmakuUpgrades ranks, int cooldown) {
        if (!(speed > 0) || !Float.isFinite(speed) || !Float.isFinite(pitch) || !Float.isFinite(yaw)
                || count <= 0 || !Float.isFinite(damage) || damage < 0)
            throw new IllegalArgumentException("Invalid trajectory parameters");
        float perLane = ranks.split() == 0 ? damage * Math.min(2, count) : damage;
        if (type == PlayerTrajectoryType.BEAT_BURST || type == PlayerTrajectoryType.LANE_SWEEP) {
            var frame = Frame.of(pitch, yaw);
            float sweep = type == PlayerTrajectoryType.LANE_SWEEP ? 12 * ranks.spreadFactor() : 0;
            var rounds = new ArrayList<List<Shot>>();
            for (float angle : new float[]{-sweep, 0, sweep}) {
                var volley = new ArrayList<Shot>();
                for (int i = 0; i <= ranks.split(); i++) {
                    V direction = yaw(frame.direction(angle), ranks.yawOffset(i));
                    volley.add(new Shot(frame, ZERO, direction.scale(speed), perLane / 3));
                }
                rounds.add(List.copyOf(volley));
            }
            return new Volley(Math.clamp((cooldown - 1) / 2, 1, 3), List.copyOf(rounds));
        }

        int lanes = type == PlayerTrajectoryType.PROXIMITY_SEED ? 1 : 1 + ranks.split();
        var volley = new ArrayList<Shot>();
        for (int i = 0; i < lanes; i++) {
            var frame = Frame.of(pitch, yaw + (lanes == 1 ? 0 : ranks.yawOffset(i)));
            if (type == PlayerTrajectoryType.RANGE_CONVERGENCE) {
                for (int side : new int[]{-1, 1}) {
                    V offset = frame.right.scale(side * .7);
                    V velocity = frame.forward.scale(10).add(offset.scale(-1)).normal().scale(speed);
                    volley.add(new Shot(frame, offset, velocity, perLane * .5f));
                }
                continue;
            }
            float factor = switch (type) {
                case NEEDLE_PIERCE -> .55f;
                case SHORT_GUIDANCE, PROXIMITY_SEED -> .75f;
                case INTERCEPT_SHOT -> .40f;
                case STAR_FORK -> .5f;
                default -> 1f;
            };
            volley.add(new Shot(frame, ZERO, initial(type, frame, speed), perLane * factor));
        }
        return new Volley(0, List.of(List.copyOf(volley)));
    }

    public static V yaw(V v, double degrees) {
        double s = Math.sin(Math.toRadians(degrees)), c = Math.cos(Math.toRadians(degrees));
        return new V(v.x() * c - v.z() * s, v.y(), v.x() * s + v.z() * c);
    }

    private static V initial(PlayerTrajectoryType type, Frame aim, float speed) {
        return switch (type) {
            case RAMP_SHOT -> aim.forward.scale(speed * .45);
            case LOB_SHOT -> aim.horizontal.scale(speed * .76)
                    .add(new V(0, Math.max(.25, .53 + aim.forward.y() * .38), 0));
            case RETURN_ARC -> aim.forward.scale(speed * .8);
            case PLUNGE_SHOT -> aim.horizontal.scale(speed * .7).add(new V(0, .72 + aim.forward.y() * .32, 0));
            case GROUND_SKIMMER -> aim.horizontal.scale(speed * .7).add(new V(0, -.16, 0));
            case PROXIMITY_SEED -> aim.horizontal.scale(speed * .58).add(new V(0, -.30, 0));
            default -> aim.forward.scale(speed);
        };
    }

    /** MotionState starts at age -1 and activates due segments before each displacement. */
    public static V step(PlayerTrajectoryType type, Frame aim, float speed, int age, V previous) {
        return switch (type) {
            case RAMP_SHOT -> {
                float target = Math.min(4, 1.2f * speed);
                yield aim.forward.scale(age >= 8 ? target : speed * .45 + (age + 1) * ((target - speed * .45f) / 8));
            }
            case LOB_SHOT -> previous.add(new V(0, -.065, 0));
            case WEAVE_SHOT, CORKSCREW_SHOT -> {
                double a = age * Math.PI / 6, b = (age + 1) * Math.PI / 6;
                boolean spiral = type == PlayerTrajectoryType.CORKSCREW_SHOT;
                double amplitude = spiral ? .45f : .75f;
                yield aim.forward.scale(speed).add(aim.right.scale((Math.sin(b) - Math.sin(a)) * amplitude))
                        .add(aim.up.scale(spiral ? (Math.cos(a) - Math.cos(b)) * amplitude : 0));
            }
            case RETURN_ARC -> aim.direction(Math.clamp(age - 6, 0, 9) * 20).scale(speed * .8);
            case PLUNGE_SHOT -> age < 8 ? previous : aim.horizontal.scale(speed * Math.cos(Math.toRadians(63)))
                    .add(new V(0, -speed * Math.sin(Math.toRadians(63)), 0));
            default -> previous;
        };
    }
}
