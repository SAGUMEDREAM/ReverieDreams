package cc.thonly.reverie_dreams.world.gensokyo.gen;

import java.util.Arrays;

import static cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoRiverbed.noise;

/** Cooling joints on both banks, measured from the resolved shoreline rather than a fitted centreline. */
final class GenbuRavineRelief {
    static final int WEST = 10020, EAST = 10280, NORTH = 2245, SOUTH = 2400;
    static final int WIDTH = EAST - WEST + 1;
    static final int SIZE = WIDTH * (SOUTH - NORTH + 1);
    private static final int SLOPE = 54;
    private final int[] distanceSquared = new int[SIZE];

    GenbuRavineRelief(boolean[] water) {
        Arrays.fill(distanceSquared, SLOPE * SLOPE);
        // Only water on the perimeter can be the nearest wet cell to a land column.
        for (int z = NORTH; z <= SOUTH; z++) {
            for (int x = WEST; x <= EAST; x++) {
                int i = index(x, z);
                if (!water[i]) continue;
                distanceSquared[i] = 0;
                if (x > WEST && x < EAST && z > NORTH && z < SOUTH &&
                        water[i - 1] && water[i + 1] && water[i - WIDTH] && water[i + WIDTH]) continue;
                for (int v = Math.max(NORTH, z - SLOPE); v <= Math.min(SOUTH, z + SLOPE); v++) {
                    int dz2 = (v - z) * (v - z);
                    for (int u = Math.max(WEST, x - SLOPE); u <= Math.min(EAST, x + SLOPE); u++) {
                        int j = index(u, v);
                        distanceSquared[j] = Math.min(distanceSquared[j], dz2 + (u - x) * (u - x));
                    }
                }
            }
        }
    }

    static boolean contains(int x, int z) {
        return x >= WEST && x <= EAST && z >= NORTH && z <= SOUTH;
    }

    static int index(int x, int z) {
        return (z - NORTH) * WIDTH + x - WEST;
    }

    double distance(int x, int z) {
        return Math.sqrt(distanceSquared[index(x, z)]);
    }

    // Leave the triangular spur open all the way from the market to the confluence.
    static double strength(int x, int z) {
        if (z < 2307 && x - z > 7829 && x + z < 12459) return 0;
        return ramp(2248, 2303, z) * ramp(2396, 2350, z)
                * ramp(10027, 10099, x) * ramp(10274, 10227, x);
    }

    /** Staggered, slightly displaced crystallisation centres give mostly six-sided prisms.
     * The seam belongs to the gap between the closest two centres, even across chunks. */
    record Joint(int x, int z, double tone, boolean seam) {
        static Joint at(int x, int z) {
            int row = (int) Math.round(z / 4.33);
            double first = Double.MAX_VALUE, second = Double.MAX_VALUE;
            int cx = 0, cz = 0;
            for (int j = row - 1; j <= row + 1; j++) {
                double shift = (j & 1) * 2.5;
                int col = (int) Math.round((x - shift) / 5);
                for (int i = col - 1; i <= col + 1; i++) {
                    double u = i * 5 + shift + 0.65 * noise(i, j, 1, 2731);
                    double v = j * 4.33 + 0.65 * noise(i, j, 1, 7813);
                    double d = (x - u) * (x - u) + (z - v) * (z - v);
                    if (d < first) {
                        second = first;
                        first = d;
                        cx = (int) Math.round(u);
                        cz = (int) Math.round(v);
                    } else second = Math.min(second, d);
                }
            }
            return new Joint(cx, cz, noise(cx, cz, 1, 20167), second - first < 3.9);
        }
    }

    int rise(int x, int z, double shore, double strength, Joint joint) {
        // A continuous low shelf beside the water is the walkable route into both grottoes.
        if (shore < 3.5) return 0;
        double axis = distance(joint.x, joint.z);
        double rim = 21 + 5 * noise(x, z, 28, 913) + 3 * noise(x, z, 13, 513);
        double shoulder = ramp(SLOPE, 14, shore);
        double front = 4.5 + 1.2 * noise(joint.x, joint.z, 14, 2006);
        if (axis < front) return 0;
        double tooth = 0.46 + 0.54 * ramp(front, 13, axis) + joint.tone * 0.28;
        double relief = rim * shoulder * (1 + (tooth - 1) * ramp(21, 11, shore));
        return (int) Math.round(strength * relief);
    }

    static double ramp(double from, double to, double value) {
        double t = Math.clamp((value - from) / (to - from), 0.0, 1.0);
        return t * t * (3 - 2 * t);
    }
}
