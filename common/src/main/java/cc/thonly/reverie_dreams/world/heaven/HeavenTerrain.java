package cc.thonly.reverie_dreams.world.heaven;

import static cc.thonly.reverie_dreams.world.moon.MoonTerrain.noise;
import static cc.thonly.reverie_dreams.world.moon.MoonTerrain.smooth;

/** Heights are inclusive block coordinates. A column with no land contains neither water nor bedrock. */
public final class HeavenTerrain {
    public static final int MIN_Y = 0;
    public static final int HEIGHT = 320;
    public static final int LANDING = 112;
    public static final int MEADOW = 145;
    public static final int SEA = 141;

    public enum Region { CLOUD_SEA, FLOWER_MEADOW, PEACH_GROVE, PEAKS, MIRROR_LAKE, FLOATING_ROCKS, THUNDERHEAD }

    public record Column(int bottom, int floor, int surface, Region region) {
        public boolean solid() { return floor >= bottom; }
        public boolean wet() { return surface > floor; }
    }

    private static final Column AIR = new Column(MIN_Y, MIN_Y - 1, MIN_Y - 1, Region.CLOUD_SEA);
    private static final long CORE = 0x6b616e616d65L;

    private HeavenTerrain() {}

    static final int CLEAR_SKY = 148;

    static Region biomeAt(Column column, int y) {
        // The cloud deck ends below the flight path over the plateau.
        return column.region() == Region.CLOUD_SEA && y >= CLEAR_SKY ? Region.FLOATING_ROCKS : column.region();
    }

    public static Column sample(long seed, int x, int z) {
        // A fixed promontory opens onto the meadow. Beyond its shoulders land breaks into
        // seed-dependent shelves. Rotate the noise axes independently from the arrival path.
        double radius = ellipse(x, z - 130, 152, 172);
        double wilderness = smooth(.86, 1.47, radius);
        double u = x + z * .39, v = z - x * .39;
        double ledge = 0;
        double y = 0;
        double orchard = 0;
        double tooth = 0;
        if (wilderness < 1) {
            double shoal = 1 - Math.min(ellipse(x, z - 145, 148, 144), ellipse(x, z - 54, 38, 86));
            double rock = Math.min(ellipse(x - 80, z - 4, 17, 14), ellipse(x + 76, z + 12, 11, 17));
            double islet = .16 * (1 - rock);
            tooth = smooth(-.12, .03, islet - shoal);
            ledge = Math.max(shoal, islet) + .055 * noise(CORE, u, v, 37) + .024 * noise(CORE + 1, u, v, 11);
            y = innerHeight(x, z, u, v) + tooth * (11 + 9 * noise(CORE + 2, u, v, 37));
            orchard = 1 - ellipse(x + 69, z - 131, 36, 49) + .16 * noise(CORE + 3, u, v, 15);
        }
        if (wilderness > 0) {
            double mass = noise(seed + 1, u, v, 162);
            double relief = noise(seed + 2, v, -u, 69);
            double ridges = 1 - Math.abs(noise(seed + 3, u, v, 53));
            double crags = noise(seed + 4, u, v, 20);
            double range = smooth(.15, .86, relief + .26 * mass);
            double shelf = .10 + .62 * mass + .24 * noise(seed + 5, v, -u, 62) + .074 * crags;
            double outer = 148 + 17 * noise(seed + 6, u, v, 96) + 4 * crags
                    + range * (13 + 49 * ridges * ridges + 7 * crags);
            ledge += wilderness * (shelf - ledge);
            y += wilderness * (outer - y);
            orchard += wilderness * (noise(seed + 7, u, v, 88) + .23 * crags - .27 - orchard);
        }
        // Break the saddle between the east crag and the headland, right down to the void.
        if (x > 47 && x < 113 && z > -24 && z < 32) {
            double east = ellipse(x - 80, z - 4, 17, 14);
            ledge = Math.min(ledge, Math.max(.24 * (1.05 - east), 2.6 * (east - 1.64)));
        }
        // Open the western lip of the landing towards the clouds.
        if (x < -8 && x > -55 && z < 52 && z > -45) {
            double lip = 14 + 4 * noise(CORE + 12, u, v, 14) + 44 * smooth(16, 52, z);
            ledge = Math.min(ledge, (x + lip) / 11);
        }
        boolean storm = wilderness == 1 && noise(seed + 17, u, v, 108) > .32;
        if (ledge <= 0) return storm ? STORM_AIR : AIR;

        // Raise a lip *before* the cliff. Even the neighbouring dry column of a lake
        // must reach water level. The low entrance is dry and separated by the crest.
        double edge = Math.max(Math.abs(x) - 54, Math.max(-z - 47, z - 96));
        double basin = smooth(.10, .28, ledge) * smooth(0, 14, edge);
        double rim = SEA + 3 - 20 * basin - 53 * smooth(0, 20, -edge);
        y = Math.max(y, rim);
        int floor = (int) Math.round(y);
        int water = edge <= 0 ? floor : Math.max(floor, SEA);
        int depth = (int) Math.round(6 + smooth(0, .52, ledge)
                * (64 + 12 * noise(CORE + 10, u, v, 53) + 5 * noise(CORE + 11, u, v, 19)));
        int bottom = Math.max(32, floor - depth);
        Region region;
        if (water > floor) region = Region.MIRROR_LAKE;
        else if (storm) region = Region.THUNDERHEAD;
        else if (edge <= 0 && floor <= SEA + 1) region = Region.CLOUD_SEA;
        else if (tooth * (1 - wilderness) > .5 || ledge < .10) region = Region.FLOATING_ROCKS;
        else if (floor >= 167) region = Region.PEAKS;
        else if (orchard > 0 && floor > SEA + 1) region = Region.PEACH_GROVE;
        else region = Region.FLOWER_MEADOW;
        return new Column(bottom, floor, water, region);
    }

    private static final Column STORM_AIR = new Column(MIN_Y, MIN_Y - 1, MIN_Y - 1, Region.THUNDERHEAD);

    private static double innerHeight(int x, int z, double u, double v) {
        double fold = noise(CORE + 4, u, v, 27);
        double grain = noise(CORE + 5, u, v, 9);
        double ridge = Math.max(spire(x - 26, z - 218, 49, 55, 71),
                Math.max(spire(x + 89, z - 195, 53, 40, 39), spire(x - 119, z - 95, 33, 54, 46)));
        ridge = Math.max(ridge, Math.max(spire(x - 41, z - 204, 20, 25, 46),
                spire(x + 4, z - 212, 26, 29, 33)));
        double relief = Math.max(SEA + 2, MEADOW + 5 * fold + 1.6 * grain)
                + ridge * (1 + .19 * fold + .10 * grain);
        double basin = ellipse(x - 72, z - 150, 32, 39) + .09 * fold + .05 * grain;
        relief -= 17 * (1 - smooth(.06, 1.16, basin));

        // Preserve the full width of the walk from the landing to both outlooks.
        // Off that route, the two rocky shoulders give way to the grass of the plateau.
        double rise = smooth(8, 96, z);
        double track = LANDING + (MEADOW - LANDING) * rise;
        double width = 9 + 15 * smooth(64, 102, z);
        double edge = Math.max(Math.abs(x) - width, z - 146);
        edge = Math.min(edge, Math.min(clearance(x + 40, z - 112), clearance(x - 40, z - 136)));
        double flank = smooth(0, 14 + 25 * (1 - rise), edge);
        double plateau = track + flank * (relief - track);
        if (z >= 96 || z <= -47 || Math.abs(x) >= 54) return plateau;

        // The walking strip stays level across its width. Outside it, the western face
        // falls away and the eastern shoulder rises in irregular outcrops.
        double landing = 1 - smooth(8, 22, Math.abs(z));
        double margin = Math.abs(x) - 4 - 4 * landing;
        double shoulder = smooth(0, 8 + 3 * grain, margin);
        double crags = noise(CORE + 13, u, v, 5);
        double slope = x < 0 ? -8 + 7 * fold : 7 + 12 * fold;
        double reliefAtSide = slope + 6 * grain + 3 * crags;
        double toe = smooth(55 + 9 * grain, 96, z);
        double reach = smooth(-47, -26, z) * (1 - smooth(28, 54, Math.abs(x)));
        double spur = track + shoulder * (reliefAtSide * (1 - toe) + toe * (plateau - track));
        return plateau + reach * (spur - plateau);
    }

    private static double clearance(int x, int z) {
        return Math.max(Math.abs(x), Math.abs(z)) - 7;
    }

    static boolean clearOfPlants(int x, int z) {
        return Math.abs(x) <= 8 && Math.abs(z) <= 8
                || clearance(x + 40, z - 112) <= 0 || clearance(x - 40, z - 136) <= 0;
    }

    private static double spire(double x, double z, int width, int length, int height) {
        double t = Math.max(0, 1 - ellipse(x, z, width, length));
        return height * t * t;
    }

    private static double ellipse(double x, double z, double width, double length) {
        return Math.sqrt((x * x) / (width * width) + (z * z) / (length * length));
    }
}
