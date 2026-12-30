package cc.thonly.reverie_dreams.paper.ofuda;

import java.util.Comparator;
import java.util.List;

/** Mirrors GuidanceOfudaItem. Positional ties follow the original signed BlockPos packing. */
final class OfudaRoute {
    static final int RADIUS = 48;

    record Marker(int x, int y, int z, long placed) {
        long packed() {
            return ((long) x & 0x3ffffffL) << 38 | ((long) z & 0x3ffffffL) << 12 | (y & 4095L);
        }

        boolean near(int px, int py, int pz) {
            return distanceSquared(px + .5, py + .5, pz + .5) <= RADIUS * RADIUS;
        }

        double distanceSquared(double px, double py, double pz) {
            double dx = x + .5 - px, dy = y + .5 - py, dz = z + .5 - pz;
            return dx * dx + dy * dy + dz * dz;
        }
    }

    static Marker destination(List<Marker> route, double x, double y, double z, boolean reverse) {
        if (route.isEmpty()) return null;
        var sorted = route.stream().sorted(Comparator.comparingLong(Marker::placed).thenComparingLong(Marker::packed)).toList();
        int closest = 0;
        double nearest = Double.POSITIVE_INFINITY;
        for (int i = 0; i < sorted.size(); i++) {
            double distance = sorted.get(i).distanceSquared(x, y, z);
            if (distance < nearest) {
                nearest = distance;
                closest = i;
            }
        }
        if (nearest < 9) closest += reverse ? -1 : 1;
        return closest < 0 || closest >= sorted.size() ? null : sorted.get(closest);
    }

    private OfudaRoute() {}
}
