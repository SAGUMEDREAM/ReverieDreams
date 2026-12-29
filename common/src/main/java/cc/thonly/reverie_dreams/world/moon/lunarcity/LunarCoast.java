package cc.thonly.reverie_dreams.world.moon.lunarcity;

import cc.thonly.reverie_dreams.world.moon.MoonTerrain;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

import java.util.Objects;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** Version one uses a single immutable coastal coordinate system for terrain and architecture. */
public record LunarCoast(long seed, int x, int z, int turns, int[] ruinX, int[] ruinZ, int layoutVersion) {
    private static final long SALT = 0x4C554E4152563101L;
    public static final int TERRACE = 20;
    static final int CURRENT_LAYOUT = 5;
    static final int NORTH_QUAY = -151, SOUTH_QUAY = 147;
    static final int LANDING_OFFSET = 33;
    static final int LANDING_EDGE = -255, LANDING_SLOPE = -224;
    /** Promenade level of the planned capital, six blocks above the tide, and its seaward face. */
    static final int PROMENADE = -10, SEAWALL = -200;

    public LunarCoast(long seed, int x, int z, int turns, int[] ruinX, int[] ruinZ) {
        this(seed, x, z, turns, ruinX, ruinZ, CURRENT_LAYOUT);
    }

    public LunarCoast withLayoutVersion(int version) {
        return new LunarCoast(seed, x, z, turns, ruinX, ruinZ, version);
    }

    /** Elevation of the finished street surface in the plan's local frame. */
    public int grade(int u, int v) {
        if (layoutVersion < 3) return TERRACE;
        if (layoutVersion >= 5) return capitalGrade(u, v);
        if (u <= LANDING_SLOPE && landingDistance(v) <= 7) {
            return -4 - Math.clamp((LANDING_SLOPE - u) / 2, 0, 10);
        }
        // Three level landings separate the quay, canal and outer city.
        int fromQuay = Math.clamp((u + 178) / 3, 0, 4);
        int fromCanal = Math.clamp((u + 146) / 3, 0, 8);
        int palaceDistance = Math.max(Math.abs(u) - 58, Math.abs(v + 4) - 57);
        int palaceRise = Math.clamp((18 - Math.max(0, palaceDistance)) / 3, 0, 6);
        // Recess two public harbours into the rock. Their apron is a level
        // quay at -4, twelve blocks below the inland promenade. Away from the
        // wharves a broad shoulder blends this notch into the natural shore.
        int pierEnd = quayDistance(v);
        int riseFromPier = Math.max(Math.clamp((u+204)/2,0,12),
                Math.clamp((pierEnd-35)/2,0,12));
        int ridgeWalk = Math.min(Math.clamp((v-290)/6,0,5),
                Math.clamp((76-Math.abs(u-14))/4,0,5));
        return -4 + riseFromPier + fromQuay + fromCanal + palaceRise + ridgeWalk;
    }

    // Terraces of the planned capital. Beyond its side walls each step widens into a slope.
    private static int capitalGrade(int u, int v) {
        double spread = 0.6 * Math.max(0, Math.max(-196 - v, v - 250));
        return PROMENADE + (int) Math.round(7 * step(-178, u, spread) + 7 * step(-168, u, spread)
                + 6 * step(-88, u, spread) + 6 * step(6, u, spread));
    }

    private static double step(int edge, int u, double spread) {
        return spread == 0 ? (u >= edge ? 1 : 0) : MoonTerrain.smooth(edge - spread, edge + spread, u);
    }

    static int quayDistance(int v) {
        return Math.min(Math.abs(v - NORTH_QUAY), Math.abs(v - SOUTH_QUAY));
    }

    static int landingDistance(int v) {
        return quayDistance(v - LANDING_OFFSET);
    }

    /** Where visitors arrive: the head of the sea road, or the older avenue before the palace gate. */
    public BlockPos arrival() {
        if (layoutVersion >= 5) return new BlockPos(worldX(-325, 0), PROMENADE + 1, worldZ(-325, 0));
        return new BlockPos(worldX(0, 64), grade(0, 64) + 1, worldZ(0, 64));
    }

    /** Facing the palace from {@link #arrival()}. */
    public float arrivalYaw() {
        return (layoutVersion >= 5 ? 270.0F : 180.0F) + 90.0F * turns;
    }

    public static LunarCoast select(long seed, RandomSpreadStructurePlacement ruins) {
        return candidates(seed, ruins).findFirst().orElse(null);
    }

    public static Stream<LunarCoast> candidates(long seed, RandomSpreadStructurePlacement ruins) {
        return IntStream.range(0, 4096).mapToObj(i -> candidate(seed, ruins, i))
                .filter(Objects::nonNull);
    }

    private static LunarCoast candidate(long seed, RandomSpreadStructurePlacement ruins, int i) {
        int cx = ((int) (MoonTerrain.unit(seed ^ SALT, i, 0) * 96) - 48) * 800 + 448;
        int cz = ((int) (MoonTerrain.unit(seed ^ SALT, i, 1) * 96) - 48) * 800 + 448;
        boolean dry = true;
        for (int dx = -320; dx <= 320 && dry; dx += 32)
            for (int dz = -320; dz <= 320; dz += 32) {
                var sample = MoonTerrain.sample(seed, cx + dx, cz + dz);
                if (sample.seaWeight() > 0 || sample.iceWeight() > 0.015) {
                    dry = false;
                    break;
                }
            }
        if (!dry) return null;
        int spacing = ruins.spacing();
        int gx = Math.floorDiv(cx - 2048, 16 * spacing),
                gz = Math.floorDiv(cz - 2048, 16 * spacing);
        int endX = Math.floorDiv(cx + 2048, 16 * spacing),
                endZ = Math.floorDiv(cz + 2048, 16 * spacing);
        int count = (endX - gx + 1) * (endZ - gz + 1);
        int[] rx = new int[count], rz = new int[count];
        int n = 0;
        for (int a = gx; a <= endX; a++)
            for (int b = gz; b <= endZ; b++) {
                var chunk = ruins.getPotentialStructureChunk(seed, a * spacing, b * spacing);
                rx[n] = chunk.getMiddleBlockX();
                rz[n] = chunk.getMiddleBlockZ();
                if (Math.max(Math.abs(rx[n] - cx), Math.abs(rz[n] - cz)) < 392) dry = false;
                n++;
            }
        if (dry)
            return new LunarCoast(
                    seed, cx, cz, (int) (MoonTerrain.unit(seed ^ SALT, i, 2) * 4), rx, rz);
        return null;
    }

    public int localX(int wx, int wz) {
        return switch (turns) {
            case 1 -> wz - z;
            case 2 -> x - wx;
            case 3 -> z - wz;
            default -> wx - x;
        };
    }

    public int localZ(int wx, int wz) {
        return switch (turns) {
            case 1 -> x - wx;
            case 2 -> z - wz;
            case 3 -> wx - x;
            default -> wz - z;
        };
    }

    public int worldX(int u, int v) {
        return x
                + switch (turns) {
                    case 1 -> -v;
                    case 2 -> -u;
                    case 3 -> v;
                    default -> u;
                };
    }

    public int worldZ(int u, int v) {
        return z
                + switch (turns) {
                    case 1 -> u;
                    case 2 -> -v;
                    case 3 -> -u;
                    default -> v;
                };
    }

    public boolean near(int wx, int wz) {
        return Math.abs(wx - x) < 1700 && Math.abs(wz - z) < 1700;
    }

    public boolean isQuayBank(int wx, int wz) {
        int u = localX(wx,wz), v = localZ(wx,wz);
        return u < -181 && u > -262 && Math.abs(v) < 260;
    }

    // Signed distance from an undulating elliptical coast. Negative is offshore.
    private double shore(int u, int v) {
        return (Math.hypot((u + 865) / 640.0, v / 865.0) - 1) * 640
                + 11 * Math.sin(v / 59.0)
                + 7 * MoonTerrain.noise(seed ^ SALT, u, v, 84);
    }

    public int floor(int wx, int wz, int natural, MoonTerrain.Sample sample, double strength) {
        if (!near(wx, wz) || sample.seaWeight() > 0 || sample.iceWeight() > 0.015 || strength < 1)
            return natural;
        int u = localX(wx, wz), v = localZ(wx, wz);
        double distance = shore(u, v);
        int edge = Math.max(Math.abs(u), Math.abs(v));
        if (distance > 100 && edge >= (layoutVersion >= 3 ? 384 : 352)) return natural;
        double slope = edge;
        if (layoutVersion >= 5 && edge > 258 && edge < 352 && u > -180) {
            // Break up long parallel contours beyond the walls. Both ends of the
            // transition stay fixed, as do the harbour, building lots and older plans.
            double t = (edge - 258) / 94.0;
            double bend = 13 * MoonTerrain.noise(seed + 821, u, v, 54)
                    + 4 * MoonTerrain.noise(seed + 823, u, v, 23);
            slope += bend * 4 * t * (1 - t) * MoonTerrain.smooth(-180, -100, u);
        }
        double terrace = 1 - MoonTerrain.smooth(258, 352, slope);
        if (v > 240 && v < 352) {
            double garden =
                    (1 - MoonTerrain.smooth(14, 48, Math.abs(u)))
                            * (1 - MoonTerrain.smooth(294, 352, v));
            terrace = Math.max(terrace, garden);
        }
        if (layoutVersion >= 3 && layoutVersion < 5 && v > 250 && v < 384 && u > -64 && u < 96) {
            double ridge = (1 - MoonTerrain.smooth(42,80,Math.abs(u-16)))
                    * (1 - MoonTerrain.smooth(350,384,v));
            terrace = Math.max(terrace,ridge);
        }
        double land = natural + (grade(u, v) - natural) * terrace;
        double shelf = MoonTerrain.SEA_LEVEL + distance * 0.52;
        double bed = Math.max(shelf, -57 + 6 * MoonTerrain.noise(seed, u, v, 83));
        double blend = 1 - MoonTerrain.smooth(4, 92, distance);
        // Bring the rising shore to grade before the first quay foundation. Taper the
        // protection around both ends of the promenade as well as down to the beach.
        double headland = -190 + 5 * Math.sin(v / 37.0) + 3 * Math.sin(v / 16.0);
        double quay = MoonTerrain.smooth(headland - 42, Math.min(-185, headland + 6), u)
                * (1 - MoonTerrain.smooth(252, 330, Math.abs(v)));
        if (layoutVersion >= 3 && layoutVersion < 5) {
            int pierEnd = quayDistance(v);
            double apron = MoonTerrain.smooth(-235,-220,u)
                    * (1 - MoonTerrain.smooth(35,65,pierEnd));
            quay = Math.max(quay, apron);
            int pierSide = landingDistance(v);
            if (u <= LANDING_SLOPE && pierSide <= 11) {
                double landing = MoonTerrain.smooth(LANDING_EDGE - 5, LANDING_EDGE, u)
                        * (1 - MoonTerrain.smooth(6, 11, pierSide));
                // Retain a narrow apron beyond the wharf, then meet the natural shelf.
                quay = Math.max(quay, landing);
            }
        }
        blend *= 1 - quay;
        double adjusted = land + (bed - land) * blend;
        if (layoutVersion >= 5 && u < SEAWALL) {
            // The sea reaches the foot of the promenade; the beach resumes past both ends of it.
            double dredged = MoonTerrain.SEA_LEVEL - 2 - 0.35 * (SEAWALL - 1 - u);
            adjusted += Math.min(0, dredged - adjusted) * (1 - MoonTerrain.smooth(186, 226, Math.abs(v)));
        }
        double protection = 1;
        if (edge > 320) {
            for (int i = 0; i < ruinX.length; i++) {
                int delta = Math.max(Math.abs(wx - ruinX[i]), Math.abs(wz - ruinZ[i]));
                if (delta < 100)
                    protection = Math.min(protection, MoonTerrain.smooth(56, 100, delta));
            }
        }
        protection *= 1 - MoonTerrain.smooth(0, 0.015, sample.iceWeight());
        return (int) Math.round(natural + (adjusted - natural) * protection);
    }

    public boolean ocean(int wx, int wz, MoonTerrain.Sample sample) {
        if (!near(wx, wz) || sample.seaWeight() > 0 || sample.iceWeight() > 0) return false;
        int u = localX(wx, wz), v = localZ(wx, wz);
        boolean harbour = layoutVersion >= 5 && u < SEAWALL && Math.abs(v) < 226;
        return (harbour || shore(u, v) < (layoutVersion >= 5 ? 0 : -3))
                && floor(wx, wz, TERRACE, sample, 1) < MoonTerrain.SEA_LEVEL;
    }
}
