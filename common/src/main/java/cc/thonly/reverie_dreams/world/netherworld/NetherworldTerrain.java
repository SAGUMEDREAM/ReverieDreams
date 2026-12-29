package cc.thonly.reverie_dreams.world.netherworld;

/** Horizontal survey shared by the biome source, the generator and outlying grove placement. */
public final class NetherworldTerrain {
    public static final int MIN_Y = 0;
    public static final int HEIGHT = 320;
    public static final int SEA = 99;
    public static final int GARDEN = 143;
    public static final int LANDING = 79;
    public static final int CORE_RADIUS = 160;
    public static final int BLEND = 112;
    static final long GARDEN_SEED = 0x793487FA9B531L;

    public enum Region { CHERRY, MIST, MEADOW, MAPLE, BUTTERFLY, LAKE, GRAVES, BAMBOO }

    public record Column(int floor, int surface, Region region) {
        public boolean wet() {
            return surface > floor;
        }
    }

    private NetherworldTerrain() {}

    /** A capsule lets the approach descend for 92 blocks without pushing the wilderness away on either side. */
    public static double distance(int x, int z) {
        double dz = z - Math.clamp(z, -82, 166);
        return Math.sqrt((double) x * x + dz * dz);
    }

    public static Column sample(long seed, int x, int z) {
        double distance = distance(x, z);
        if (distance <= CORE_RADIUS) {
            int y = gardenHeight(x, z);
            return new Column(y, y, Region.CHERRY);
        }

        // Vegetation and material boundaries never choose a different height function.
        double basins = noise(seed + 1, x, z, 186);
        double ridges = noise(seed + 2, x, z, 122);
        double folds = noise(seed + 3, x, z, 58);
        double detail = noise(seed + 4, x, z, 21);
        double range = smooth((ridges + basins * .32 - .12) * 1.7);
        double relief = 112 + 36 * basins + 10 * ridges + 7 * folds + 2.3 * detail
                + range * (39 + 22 * (1 - Math.abs(folds)));
        // The inner shoulder of the blend carries the roots of every crown reaching the fixed core.
        double blend = smooth((distance - CORE_RADIUS - 12) / (BLEND - 12));
        if (blend < 1) {
            relief = lerp(gardenHeight(x, z), relief, blend);
        }
        // Raise a low watershed around the approach. Every lake has a horizontal surface, even
        // where its shore crosses the blend. Below-sea-level ground inside the watershed stays dry.
        if (blend < .85) {
            double shore = smooth(blend / .45) * smooth((.85 - blend) / .32);
            relief = lerp(relief, Math.max(SEA + 4 + detail, relief), shore);
        }
        int floor = (int) Math.round(relief);
        if (blend >= .5 && floor < SEA) return new Column(floor, SEA, Region.LAKE);

        Region biome;
        if (blend < .16) {
            biome = Region.CHERRY;
        } else if (range > .22) {
            biome = Region.MIST;
        } else {
            double heat = noise(seed + 6, x, z, 139) + detail * .09;
            double rain = noise(seed + 7, x, z, 103) + folds * .16;
            if (rain > .43) biome = Region.BAMBOO;
            else if (rain < -.46) biome = Region.GRAVES;
            else if (heat < -.38) biome = Region.MAPLE;
            else if (heat > .40) biome = Region.BUTTERFLY;
            else biome = rain > .04 ? Region.CHERRY : Region.MEADOW;
        }
        return new Column(floor, floor, biome);
    }

    private static int gardenHeight(int x, int z) {
        // The abutments use the same integer survey as the stairs, including all seven resting platforms.
        int run = Math.clamp(248 - z, 0, 92);
        int steps = 8 * (run / 12) + Math.min(8, run % 12);
        int terrace = LANDING + steps;
        int ax = Math.abs(x);
        if (ax <= 12 && z >= 150 && z <= 278) return terrace;
        double open = Math.max(smooth((ax - 94) / 58.0),
                Math.max(smooth((-z - 164) / 51.0), smooth((z - 144) / 26.0)));
        if (open == 0) return GARDEN;
        double flank = Math.max(smooth((ax - 12) / 60.0), smooth((z - 278) / 42.0));
        double roll = 12 * noise(GARDEN_SEED, x, z, 60) + 3 * noise(GARDEN_SEED + 1, x, z, 19);
        double slope = lerp(GARDEN, LANDING, smooth((z - 142) / 117.0));
        return (int) Math.round(lerp(terrace, slope + roll, open * flank));
    }

    static long hash(long seed, int x, int z) {
        long v = seed + x * 0x9E3779B97F4A7C15L + z * 0xD1B54A32D192ED03L;
        v = (v ^ (v >>> 30)) * 0xBF58476D1CE4E5B9L;
        v = (v ^ (v >>> 27)) * 0x94D049BB133111EBL;
        return v ^ (v >>> 31);
    }

    private static double point(long seed, int x, int z) {
        return (hash(seed, x, z) >>> 11) * 0x1.0p-52 - 1;
    }

    private static double noise(long seed, int x, int z, int span) {
        // Offset the lattice so the two axes are not long straight biome edges.
        double u = (x + .37 * z) / span;
        double v = (z - .37 * x) / span;
        int ix = (int) Math.floor(u);
        int iz = (int) Math.floor(v);
        double a = smooth(u - ix);
        return lerp(lerp(point(seed, ix, iz), point(seed, ix + 1, iz), a),
                lerp(point(seed, ix, iz + 1), point(seed, ix + 1, iz + 1), a), smooth(v - iz));
    }

    private static double smooth(double value) {
        double t = Math.clamp(value, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static double lerp(double from, double to, double t) {
        return from + (to - from) * t;
    }
}
