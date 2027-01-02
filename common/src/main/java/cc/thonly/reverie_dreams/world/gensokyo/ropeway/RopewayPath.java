package cc.thonly.reverie_dreams.world.gensokyo.ropeway;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Arc lengths from the first floor anchor, or from the village on the two Moriya tracks.
 * Only the fixed tracks share saddles and a curved guide with different radii.
 */
public final class RopewayPath {
    public static final double HANGER = 4.5;
    static final double CUSTOM_SPEED = .45;
    private static final double SAG_RATIO = .016;
    private static final Vec3 LOWER = new Vec3(6400.5, 688.5, 5100.5);
    private static final Vec3 UPPER = new Vec3(5613.5, 823.5, 4848.5);
    private static final Vec3 CORNER = new Vec3(UPPER.x, 843.5, 4882.5);
    private static final Vec3 OUTWARD = LOWER.subtract(CORNER).multiply(1, 0, 1).normalize();
    private static final Vec3 RIGHT = new Vec3(OUTWARD.z, 0, -OUTWARD.x);
    private static final double RADIUS = 10;
    private static final double TURN = Math.acos(OUTWARD.z);
    private static final double GUIDE_Z = CORNER.z - RADIUS * Math.tan(TURN / 2);
    private static final double STEP = 0.25;
    private static final List<Vec3> TOWERS = List.of(
            saddle(6300.5, 743.5), saddle(6190.5, 765.5),
            saddle(5942.5, 812.5), saddle(5807.5, 838.5));
    private static final RopewayPath EAST = new RopewayPath(2);
    private static final RopewayPath WEST = new RopewayPath(-2);

    private final Vec3[] points;
    private final double[] distances;
    private final int[] saddles;
    private final double[] customLimits;
    private final double bendStart;
    private final double bendEnd;

    private static Vec3 saddle(double x, double y) {
        return new Vec3(x, y, CORNER.z + (x - CORNER.x) * OUTWARD.z / OUTWARD.x);
    }

    public static List<Vec3> towers() {
        return TOWERS;
    }

    public static RopewayPath of(int lane) {
        return switch (lane) {
            case 0 -> EAST;
            case 1 -> WEST;
            default -> throw new IllegalArgumentException("Unknown ropeway lane " + lane);
        };
    }

    public static RopewayPath custom(List<BlockPos> nodes) {
        String error = RopewaySurvey.geometry(nodes);
        if (error != null) throw new IllegalArgumentException(error);
        return new RopewayPath(nodes);
    }

    private RopewayPath(double offset) {
        saddles = new int[TOWERS.size()];
        customLimits = null;
        List<Vec3> samples = new ArrayList<>();
        Vec3 shift = RIGHT.scale(offset);
        samples.add(LOWER.add(shift));
        for (int i = 0; i < TOWERS.size(); i++) {
            span(samples, TOWERS.get(i).add(shift), i == 0, false);
            saddles[i] = samples.size() - 1;
        }
        double radius = RADIUS - offset;
        Vec3 center = new Vec3(CORNER.x + RADIUS, CORNER.y, GUIDE_Z);
        span(samples, center.subtract(RIGHT.scale(radius)), false, false);
        int enter = samples.size() - 1;
        int segments = (int) Math.ceil(radius * TURN / STEP);
        for (int i = 1; i <= segments; i++) {
            double angle = TURN * (1.0 - (double) i / segments);
            samples.add(center.add(-radius * Math.cos(angle), 0, radius * Math.sin(angle)));
        }
        int leave = samples.size() - 1;
        span(samples, UPPER.add(offset, 0, 0), false, true);
        points = samples.toArray(Vec3[]::new);
        distances = mileage(points);
        bendStart = distances[enter];
        bendEnd = distances[leave];
    }

    private RopewayPath(List<BlockPos> nodes) {
        var anchors = nodes.stream().map(pos -> Vec3.atBottomCenterOf(pos).add(0, HANGER, 0)).toList();
        var directions = new Vec3[anchors.size() - 1];
        var tangents = new Vec3[anchors.size()];
        saddles = new int[nodes.size() - 2];
        customLimits = new double[saddles.length];
        for (int i = 0; i < directions.length; i++) {
            directions[i] = anchors.get(i + 1).subtract(anchors.get(i)).multiply(1, 0, 1).normalize();
            if (i > 0) {
                tangents[i] = directions[i - 1].add(directions[i]).normalize();
                customLimits[i - 1] = directions[i - 1].dot(directions[i]) < .99 ? .14 : .32;
            }
        }
        tangents[0] = directions[0];
        tangents[tangents.length - 1] = directions[directions.length - 1];
        List<Vec3> samples = new ArrayList<>();
        samples.add(anchors.getFirst());
        for (int i = 0; i < directions.length; i++) {
            if (i > 0) saddles[i - 1] = samples.size() - 1;
            customSpan(samples, anchors.get(i + 1), tangents[i].subtract(directions[i]),
                    tangents[i + 1].subtract(directions[i]));
        }
        points = samples.toArray(Vec3[]::new);
        distances = mileage(points);
        // There is no separate Moriya guide on a player-built line.
        bendStart = bendEnd = length();
    }

    private static double[] mileage(Vec3[] points) {
        double[] distances = new double[points.length];
        for (int i = 1; i < points.length; i++) {
            distances[i] = distances[i - 1] + points[i - 1].distanceTo(points[i]);
        }
        return distances;
    }

    // Local Hermite corrections meet on the angle bisector at the selected point and
    // fade to zero with zero derivative before the straight middle of a long span.
    private static void customSpan(List<Vec3> samples, Vec3 end, Vec3 entry, Vec3 exit) {
        Vec3 start = samples.getLast();
        double horizontal = start.subtract(end).horizontalDistance();
        double blend = Math.min(6, horizontal / 2);
        double ease = Math.min(.25, 3 / horizontal);
        int count = (int) Math.ceil(start.distanceTo(end) / STEP);
        for (int i = 1; i < count; i++) {
            double t = (double) i / count;
            double edge = Math.min(t, 1 - t);
            double ramp = (edge < ease ? edge * edge / (2 * ease) : edge - ease / 2) / (1 - ease);
            double u = t <= .5 ? ramp : 1 - ramp;
            double sag = 4 * SAG_RATIO * horizontal * u * (1 - u);
            Vec3 point = start.lerp(end, t);
            point = new Vec3(point.x, start.y + (end.y - start.y) * u - sag, point.z);
            double distance = edge * horizontal;
            if (distance < blend) {
                double weight = 1 - distance / blend;
                Vec3 correction = t <= .5 ? entry : exit;
                point = point.add(correction.scale((t <= .5 ? distance : -distance) * weight * weight));
            }
            samples.add(point);
        }
        samples.add(end);
    }

    // Parabolic sag on the free spans. Ease the pitch to zero over the station aprons.
    private static void span(List<Vec3> points, Vec3 end, boolean departure, boolean approach) {
        Vec3 start = points.getLast();
        double horizontal = start.subtract(end).horizontalDistance();
        double sag = horizontal * SAG_RATIO;
        int count = (int) Math.ceil(start.distanceTo(end) / STEP);
        for (int i = 1; i <= count; i++) {
            double t = (double) i / count;
            double u = t;
            if (departure || approach) {
                double ease = 4 / horizontal;
                // The short hillside apron is level at both the guide and the station.
                if (approach && t > 1 - ease) u = 1 - (1 - t) * (1 - t) / (2 * ease * (1 - ease));
                else {
                    double ramp = t < ease ? t * t / (2 * ease) : t - ease / 2;
                    u = ramp / (approach ? 1 - ease : 1 - ease / 2);
                }
            }
            Vec3 point = start.lerp(end, t);
            double y = start.y + (end.y - start.y) * u - 4 * sag * u * (1 - u);
            points.add(new Vec3(point.x, y, point.z));
        }
    }

    public double length() { return distances[distances.length - 1]; }
    public double bendStart() { return bendStart; }
    public double bendEnd() { return bendEnd; }
    public int towerCount() { return saddles.length; }
    public double towerDistance(int index) { return distances[saddles[index]]; }

    public Vec3 cable(double distance) {
        if (distance <= 0) return points[0];
        if (distance >= length()) return points[points.length - 1];
        int index = Arrays.binarySearch(distances, distance);
        if (index >= 0) return points[index];
        int next = -index - 1;
        double t = (distance - distances[next - 1]) / (distances[next] - distances[next - 1]);
        return points[next - 1].lerp(points[next], t);
    }

    public Vec3 floor(double distance) {
        return cable(distance).subtract(0, HANGER, 0);
    }

    /** Rotated cabin, including the sill two pixels below the floor and the sheaves above the rope. */
    public AABB bounds(double distance) {
        var floor = floor(distance);
        double angle = Math.toRadians(yaw(distance));
        double sin = Math.abs(Math.sin(angle));
        double cos = Math.abs(Math.cos(angle));
        double x = 1.30 * cos + 1.60 * sin;
        double z = 1.60 * cos + 1.30 * sin;
        return new AABB(floor.x - x, floor.y - .125, floor.z - z,
                floor.x + x, floor.y + HANGER + .5, floor.z + z);
    }

    public AABB sweep(double from, double to) {
        return bounds(from).minmax(bounds(to));
    }

    public float yaw(double distance) {
        Vec3 direction = cable(distance + 0.25).subtract(cable(distance - 0.25));
        double angle = Math.toDegrees(Math.atan2(-direction.x, direction.z));
        return (float) (angle < 0 ? angle + 360 : angle);
    }

    /** Blocks per tick. Brake before releasing the grip onto the slow guide. */
    public double speed(double distance) {
        if (customLimits != null) {
            // A symmetric braking envelope works in both directions, including close bends.
            double squared = CUSTOM_SPEED * CUSTOM_SPEED;
            for (int i = 0; i < customLimits.length; i++) {
                double room = Math.max(0, Math.abs(distance - towerDistance(i)) - 4);
                squared = Math.min(squared, customLimits[i] * customLimits[i] + .006 * room);
            }
            return Math.sqrt(squared);
        }
        if (distance > bendEnd) return Math.min(0.20, 0.15 + (distance - bendEnd) * 0.005);
        double remaining = Math.max(0, bendStart - distance);
        return Math.min(0.55, Math.sqrt(0.15 * 0.15 + 0.007 * remaining));
    }
}
