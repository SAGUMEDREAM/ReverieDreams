package cc.thonly.reverie_dreams.world.gensokyo.gen;

import com.google.gson.JsonParser;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReferenceArray;

/**
 * Deterministic scenery outside the authored rectangle. Kept in sync with border-terrain.js by parity vectors.
 */
public final class GensokyoBorderTerrain {
    public interface MapView {
        int width();

        int depth();

        int originX();

        int originZ();

        int minY();

        int worldHeight();

        int seaLevel();

        int heightAt(int x, int z);

        String surfaceAt(int x, int z);

        String biomeAt(int x, int z);
    }

    public record Settings(int version, int minWidth, int maxWidth, int widthDivisor, int contextDepth,
                           double surfaceBlendFraction, double waterReachFraction, double mountainOffset,
                           double broadRelief, double ridgeRelief) {
        public static Settings load() {
            try (var stream = GensokyoBorderTerrain.class.getResourceAsStream("/data/reverie_dreams/gensokyo/border-settings.json")) {
                var json = JsonParser.parseReader(new InputStreamReader(Objects.requireNonNull(stream), StandardCharsets.UTF_8)).getAsJsonObject();
                var value = new Settings(json.get("version").getAsInt(), json.get("min_width").getAsInt(), json.get("max_width").getAsInt(),
                        json.get("width_divisor").getAsInt(), json.get("context_depth").getAsInt(), json.get("surface_blend_fraction").getAsDouble(),
                        json.get("water_reach_fraction").getAsDouble(), json.get("mountain_offset").getAsDouble(),
                        json.get("broad_relief").getAsDouble(), json.get("ridge_relief").getAsDouble());
                if (value.version != 2 || value.minWidth < 32 || value.maxWidth < value.minWidth || value.widthDivisor < 1
                        || value.contextDepth < 1 || value.surfaceBlendFraction <= 0 || value.surfaceBlendFraction > 1
                        || value.waterReachFraction <= 0 || value.waterReachFraction > 1)
                    throw new IllegalArgumentException("Invalid border settings");
                return value;
            } catch (Exception error) {
                throw new IllegalStateException("Cannot read Gensokyo border settings", error);
            }
        }
    }

    public record Column(int groundY, int waterY, String surface, String biome, String flower) {
        public Column(int groundY, int waterY, String surface, String biome) {
            this(groundY, waterY, surface, biome, null);
        }

        public boolean water() {
            return waterY > groundY;
        }

        public int visibleY() {
            return water() ? waterY : groundY + (flower == null ? 0 : 1);
        }
    }

    public static final Settings SETTINGS = Settings.load();
    static final String SPIDER_LILY = "reverie_dreams:red_spider_lily";
    static final int HIGAN_EAST = 2473;
    static final int HIGAN_SOUTH = 6326;
    /**
     * Direct-mapped cache size; border columns are sampled by several concurrent worldgen stages.
     */
    private static final int CACHE_BITS = 14;
    private final MapView map;
    private final Settings settings;
    private final int width;
    private final Mouth[][] rivers;
    private final AtomicReferenceArray<CachedColumn> columnCache = new AtomicReferenceArray<>(1 << CACHE_BITS);

    public GensokyoBorderTerrain(MapView map) {
        this(map, SETTINGS);
    }

    public GensokyoBorderTerrain(MapView map, Settings settings) {
        this.map = map;
        this.settings = settings;
        this.width = (int) clamp(Math.min(map.width(), map.depth()) / settings.widthDivisor, settings.minWidth, settings.maxWidth);
        int x = map.originX(), z = map.originZ();
        rivers = map.width() == 12800 && map.depth() == 10240 ? new Mouth[][]{
                mouths(x, z, 1, 0, map.width()), mouths(x, z + map.depth() - 1, 1, 0, map.width()),
                mouths(x, z, 0, 1, map.depth()), mouths(x + map.width() - 1, z, 0, 1, map.depth())
        } : null;
    }

    public int width() {
        return width;
    }

    public double distance(int x, int z) {
        double dx = Math.max(0, Math.max(map.originX() - (double) x, x - (map.originX() + (double) map.width() - 1)));
        double dz = Math.max(0, Math.max(map.originZ() - (double) z, z - (map.originZ() + (double) map.depth() - 1)));
        return Math.hypot(dx, dz);
    }

    private int edgeX(int x) {
        return (int) clamp(x, map.originX(), map.originX() + map.width() - 1);
    }

    private int edgeZ(int z) {
        return (int) clamp(z, map.originZ(), map.originZ() + map.depth() - 1);
    }

    private int validHeight(int x, int z) {
        int h = map.heightAt(edgeX(x), edgeZ(z));
        return h == Short.MIN_VALUE ? map.seaLevel() : h;
    }

    private record CachedColumn(long key, Column column) {
    }

    public Column sample(int x, int z) {
        long key = ((long) x << 32) ^ (z & 0xFFFFFFFFL);
        int slot = (int) ((key * 0x9E3779B97F4A7C15L) >>> (64 - CACHE_BITS));
        CachedColumn cached = this.columnCache.get(slot);
        if (cached != null && cached.key() == key) {
            return cached.column();
        }
        Column column = this.sampleUncached(x, z);
        this.columnCache.set(slot, new CachedColumn(key, column));
        return column;
    }

    private Column sampleUncached(int x, int z) {
        int ex = edgeX(x), ez = edgeZ(z);
        double distance = distance(x, z), d = Math.max(0, distance - 1);
        int edge = validHeight(ex, ez);
        String edgeSurface = map.surfaceAt(ex, ez), edgeBiome = map.biomeAt(ex, ez);
        boolean edgeWater = edgeSurface.equals("minecraft:water");
        boolean cold = cold(edgeBiome) || edgeSurface.equals("minecraft:snow_block") || edgeSurface.equals("minecraft:snow");
        boolean alongX = x == ex || (z != ez && Math.abs(x - ex) < Math.abs(z - ez));
        int ax = alongX ? 1 : 0, az = alongX ? 0 : 1;
        double smoothEdge = (validHeight(ex - ax * 24, ez - az * 24) + validHeight(ex - ax * 12, ez - az * 12) * 2.0
                + edge * 4.0 + validHeight(ex + ax * 12, ez + az * 12) * 2.0 + validHeight(ex + ax * 24, ez + az * 24)) / 10.0;
        double nx = x - ex, nz = z - ez, length = Math.hypot(nx, nz);
        if (nx != 0 && nz != 0) {
            double sx = (validHeight(ex - 24, ez) + validHeight(ex - 12, ez) * 2.0 + edge * 4.0 + validHeight(ex + 12, ez) * 2.0 + validHeight(ex + 24, ez)) / 10.0;
            double sz = (validHeight(ex, ez - 24) + validHeight(ex, ez - 12) * 2.0 + edge * 4.0 + validHeight(ex, ez + 12) * 2.0 + validHeight(ex, ez + 24)) / 10.0;
            smoothEdge = (sx * Math.abs(nz) + sz * Math.abs(nx)) / (Math.abs(nx) + Math.abs(nz));
        }
        int ix = edgeX(ex - (int) Math.round(length == 0 ? 0 : nx / length * settings.contextDepth));
        int iz = edgeZ(ez - (int) Math.round(length == 0 ? 0 : nz / length * settings.contextDepth));
        double gradient = edgeWater ? 0 : clamp((edge - validHeight(ix, iz)) / (double) settings.contextDepth, -.65, .65);
        double base = lerp(edge, smoothEdge, smooth(d / 96)) + gradient * d * Math.exp(-d / 80);
        double warpX = x + fbm(x / 340.0, z / 340.0) * 70;
        double warpZ = z + fbm(x / 340.0 + 71, z / 340.0 - 29) * 70;
        double broad = fbm(warpX / 420, warpZ / 420);
        double ridge = 1 - Math.abs(fbm(warpX / 145 + 31, warpZ / 145 - 11));
        ridge *= ridge;
        double localWidth = width * (1 + fbm(x / 650.0 + 93, z / 650.0) * .85);
        double exponent = clamp(1 + fbm(warpX / 260 + 19, warpZ / 260 - 59) * .8, .65, 1.35);
        double progress = Math.pow(smooth(d / localWidth), exponent);
        double target = clamp(map.seaLevel() + settings.mountainOffset + broad * settings.broadRelief + ridge * settings.ridgeRelief,
                map.minY() + 8, map.minY() + map.worldHeight() - 13);
        double foothills = fbm(warpX / 65, warpZ / 65) * 20 * smooth(d / 100) * (1 - progress * .5);
        double terrain = lerp(base, target, progress) + foothills;
        if (rivers != null && distance > 0)
            return landscape(x, z, ex, ez, d, edge, edgeSurface, edgeBiome, terrain, broad);
        int waterY = Integer.MIN_VALUE;
        if (edgeWater) {
            int shore = 32;
            for (int step = 1; step <= 32; step++) {
                if (!map.surfaceAt(edgeX(ex - ax * step), edgeZ(ez - az * step)).equals("minecraft:water")
                        || !map.surfaceAt(edgeX(ex + ax * step), edgeZ(ez + az * step)).equals("minecraft:water")) {
                    shore = step;
                    break;
                }
            }
            double reach = clamp(width * settings.waterReachFraction, 48, 192) * (.45 + .55 * smooth(shore / 24.0))
                    * (1 + noise(x / 80.0 + 17, z / 80.0) * .18);
            if (d < reach) {
                int depth = 3 + (int) Math.round((GensokyoRiverbed.depthAt(x, z) - 3) * smooth(d / 24));
                terrain = lerp(edge - depth, terrain, smooth((d / reach - .55) / .45));
                if (Math.round(terrain) < edge)
                    waterY = edge;
            }
        }
        int ground = (int) clamp(Math.round(terrain), map.minY() + 1, map.minY() + map.worldHeight() - 13);
        String surface;
        if (waterY > ground) {
            surface = riverMaterial(x, z);
        } else {
            double carry = 1 - smooth(d / clamp(width * settings.surfaceBlendFraction, 48, 192));
            double patch = (noise(x / 13.0, z / 13.0) + 1) * .5;
            String inherited = substrate(edgeSurface);
            double snowLine = map.seaLevel() + (cold ? 20 : 300) + broad * 25;
            if (ground >= snowLine)
                surface = "minecraft:snow_block";
            else if (distance <= 1 || patch < carry)
                surface = inherited;
            else if (ground >= map.seaLevel() + 115 + broad * 45 || noise(x / 24.0 + 51, z / 24.0) > .55)
                surface = "minecraft:stone";
            else
                surface = "minecraft:grass_block";
        }
        String biome = biome(edgeBiome, edgeWater, cold, waterY > ground, ground, d, x, z);
        return new Column(ground, waterY, surface, biome);
    }

    private static String riverMaterial(int x, int z) {
        return switch (GensokyoRiverbed.materialAt(x, z)) {
            case 1 -> "minecraft:sand";
            case 2 -> "minecraft:clay";
            case 3 -> "minecraft:stone";
            default -> "minecraft:gravel";
        };
    }

    // Only the authored map has these landmark locations. Other maps keep the
    // generic edge rules. Cache the water spans once per immutable map view.
    private record Mouth(int first, int last, double level) {}

    private Mouth[] mouths(int x, int z, int dx, int dz, int size) {
        Mouth[] spans = new Mouth[size];
        for (int start = 0; start < size;) {
            if (!map.surfaceAt(x + dx * start, z + dz * start).equals("minecraft:water")) {
                start++;
                continue;
            }
            // Short breaks are sandbars. Keep them at the seam, then join the channel.
            int end = start, count = 0;
            double sum = 0;
            for (int i = start; i < size && i <= end + 9; i++) {
                if (map.surfaceAt(x + dx * i, z + dz * i).equals("minecraft:water")) {
                    end = i;
                    sum += validHeight(x + dx * i, z + dz * i);
                    count++;
                }
            }
            Arrays.fill(spans, start, end + 1, new Mouth(start, end, sum / count));
            start = end + 1;
        }
        // Keep the nearest span for adjacent dry columns too, so the bank
        // follows the channel instead of rising with the distant mountains.
        for (int gap = 1; gap <= 18; gap++) {
            for (int i = 0; i < size; i++) {
                if (spans[i] != null)
                    continue;
                Mouth left = i >= gap ? spans[i - gap] : null;
                Mouth right = i + gap < size ? spans[i + gap] : null;
                if (left != null && left.last == i - gap)
                    spans[i] = left;
                else if (right != null && right.first == i + gap)
                    spans[i] = right;
            }
        }
        return spans;
    }

    private record Channel(double level, int bed, double blend) {
        boolean water() {
            return bed != Integer.MIN_VALUE;
        }
    }

    private static Channel channel(int x, int z, double d, int edge, boolean wet, Mouth[] spans, int k) {
        if (d >= 212)
            return null;
        double u = k + noise(x / 54.0 + 49, z / 54.0) * Math.min(16, d * .24);
        int i = (int) Math.round(u);
        Mouth mouth = i >= 0 && i < spans.length ? spans[i] : null;
        if (mouth == null)
            return null;
        int size = mouth.last - mouth.first + 1;
        double reach = Math.min(192, 2 + size * 2.25);
        double radial = Math.hypot((2 * u - mouth.first - mouth.last) / size, d / reach);
        double shore = (1 - radial) * Math.min(size * .5, reach);
        if (shore <= -16 || d > reach + 18)
            return null;
        int level = (int) Math.round(lerp(edge, mouth.level, smooth(d / 16)));
        if (shore <= 0 || (!wet && (d < 1 || size == 1))) {
            double gap = Math.max(0, Math.max(-shore, (d - reach) * 1.5));
            return new Channel(level + .8, Integer.MIN_VALUE, smooth(1 - gap / 16));
        }
        double depth = 1 + (GensokyoRiverbed.depthAt(x, z) - 1) * smooth(shore / 8) * smooth((reach - d) / 12);
        return new Channel(level, level - (int) Math.round(lerp(3, depth, smooth(d / 12))), 0);
    }

    private static double band(int k, int start, int end, int fade) {
        return smooth(1 + Math.min(k - start, end - k) / (double) fade);
    }

    private Column landscape(int x, int z, int ex, int ez, double d, int edge, String edgeSurface,
                             String edgeBiome, double terrain, double broad) {
        int u = ex - map.originX(), v = ez - map.originZ();
        boolean north = v == 0, south = v == map.depth() - 1, west = u == 0, east = u == map.width() - 1;
        boolean wet = edgeSurface.equals("minecraft:water");
        Mouth[] spans = north ? rivers[0] : south ? rivers[1] : west ? rivers[2] : rivers[3];
        Channel stream = channel(x, z, d, edge, wet, spans, north || south ? u : v);
        if (stream != null && stream.water())
            return new Column(stream.bed, (int) stream.level, riverMaterial(x, z),
                    cold(edgeBiome) ? "minecraft:frozen_river" : "minecraft:river");

        // Use the two-dimensional fields across corners, not the dominant axis.
        double meadow = smooth((u - 8820) / 660.0) * smooth((v - 8630) / 610.0);
        double gravel = north ? band(u, 3263, 4503, 440) : 0;
        double magic = east ? band(v, 2112, 4200, 520) : 0;
        double valley = north ? band(u, 2388, 3262, 420)
                : west ? band(v, 6326, 7284, 420)
                : south ? Math.max(band(u, 3654, 3760, 440), band(u, 7504, 7740, 440)) : magic;

        // Smooth the supporting height rather than extruding every one-block
        // step. In a corner the clamped anchor is shared by both adjoining sides.
        int ax = north || south ? 1 : 0, az = 1 - ax;
        double mean = 0;
        int snow = 0, stone = 0;
        // Bend the material boundary independently from the height profile.
        int drift = (int) Math.round(noise(x / 46.0 - 11, z / 46.0 + 7) * Math.min(32, d * .52));
        for (int i = -6; i <= 6; i++) {
            int sx = edgeX(ex + ax * i), sz = edgeZ(ez + az * i);
            mean += validHeight(sx, sz);
            String cover = map.surfaceAt(edgeX(sx + ax * drift), edgeZ(sz + az * drift));
            if (cover.equals("minecraft:snow_block")) snow++;
            if (cover.equals("minecraft:stone")) stone++;
        }
        mean /= 13;
        int cornerDistance = Math.max(Math.min(u, map.width() - 1 - u), Math.min(v, map.depth() - 1 - v));
        mean = lerp(edge, mean, smooth(cornerDistance / 8.0));
        double ripple = fbm(x / 82.0, z / 82.0);
        double low = map.seaLevel() + 25 + broad * 5 + ripple * 3;
        double plain = lerp(map.seaLevel() + 23.5 + ripple * 1.8, low, smooth((d - 160) / 190));
        double hinterland = lerp(mean + ripple * 9, terrain, smooth((d - 55) / 430));
        double relief = lerp(hinterland, low, Math.max(meadow, gravel));
        relief = lerp(relief, plain, valley * (1 - smooth((d - 215) / 490)));
        double bank = lerp(edge, mean, smooth(d / 12));
        terrain = lerp(bank, relief, smooth(d / 48));

        // Higan uses the authored flower height rather than the soil height.
        int margin = Math.min(HIGAN_EAST - u, HIGAN_SOUTH - v);
        double higan = smooth(1 + margin / 540.0);
        if (higan > 0) {
            boolean red = edgeSurface.equals("minecraft:poppy") || edgeSurface.equals("minecraft:red_tulip");
            double field = map.seaLevel() + 26 + broad * 5 + fbm(x / 68.0, z / 68.0) * 2;
            double shore = smooth((160 - margin) / 160.0);
            double lip = lerp(map.seaLevel() + 26.12 + noise(x / 9.0, z / 9.0) * .65, map.seaLevel() + 22, shore);
            double soil = lerp(red ? edge - 1 : edge, lip, smooth(d / (3 + 15 * shore)));
            double fieldY = lerp(soil, field, smooth(d / (38 + 100 * shore)));
            terrain = lerp(terrain, fieldY, higan);
            if (higan >= .5) {
                // A flower is not a retaining block next to a water source.
                if (d == 0 && red && stream != null && stream.blend > .96)
                    return new Column(edge, Integer.MIN_VALUE, "minecraft:grass_block", "minecraft:plains");
                if (stream != null && d > 0)
                    terrain = lerp(terrain, stream.level, stream.blend);
                return flowerField(x, z, d, margin, (int) Math.round(terrain), edgeSurface, red);
            }
        }

        if (stream != null && d > 0)
            terrain = lerp(terrain, stream.level, stream.blend);
        int ground = (int) clamp(Math.round(terrain), map.minY() + 1, map.minY() + map.worldHeight() - 13);
        double patch = fbm(x / 28.0 + 12, z / 28.0 - 8);
        double blend = smooth(d / 5);
        double frost = lerp(edgeSurface.equals("minecraft:snow_block") ? 1 : 0, snow / 13.0, blend);
        // The authored outermost ring often carries snow or stone even
        // where the next twelve blocks are continuous woodland.
        String inner = map.biomeAt(edgeX(ex + (west ? 12 : east ? -12 : 0)),
                edgeZ(ez + (north ? 12 : south ? -12 : 0)));
        boolean taiga = inner.equals("reverie_dreams:gensokyo_taiga");
        if (taiga)
            frost *= smooth((d + 42 * patch) / 105);
        double rock = lerp(edgeSurface.equals("minecraft:stone") ? 1 : 0, stone / 13.0, blend);
        // Lowland outcrops give way to vegetation. Noise alone must never seed snow.
        rock *= 1 - smooth(d / (18 + 12 * patch)) * (1 - smooth((ground - map.seaLevel() - 35) / 55.0));
        boolean snowy = (frost > 0 && frost + patch * .68 > .5) || ground > map.seaLevel() + 300 + broad * 25;
        boolean shoal = north && u >= 3263 && u <= 4503;
        double beach = lerp(shoal ? 1 : 0, band(u, 3320, 4440, 135), smooth(d / 34));
        String surface;
        if (d == 0 && !wet && !taiga)
            surface = substrate(edgeSurface);
        else if (north && beach + patch * .55 > .53)
            surface = "minecraft:gravel";
        else if (snowy)
            surface = "minecraft:snow_block";
        else if (rock + patch * .57 > .58 || ground > map.seaLevel() + 115 + broad * 45)
            surface = "minecraft:stone";
        else
            surface = "minecraft:grass_block";

        String biome = taiga && !snowy ? inner : edgeBiome;
        if (d > 0) {
            if (meadow > .5)
                biome = edgeBiome.endsWith(":gensokyo_phantom_meadow") ? edgeBiome : "reverie_dreams:gensokyo_plains";
            else if (gravel > .6)
                biome = "minecraft:plains";
            else if (magic > .65 && d < 285)
                biome = "reverie_dreams:gensokyo_magic_forest";
            else if (d > 240 + patch * 65 || !terrestrial(edgeBiome))
                biome = biome(edgeBiome, wet, snowy, false, ground, d, x, z);
            else if (snowy && !cold(edgeBiome))
                biome = "minecraft:snowy_plains";
            else if (!snowy && cold(edgeBiome))
                biome = "reverie_dreams:gensokyo_taiga";
        }
        return new Column(ground, Integer.MIN_VALUE, surface, biome);
    }

    enum HiganPlant { ORIGINAL, GRASS, LILY }

    // The authored Y is the plant, not its supporting block. Keep the original
    // flowers on the floodable shelf instead of raising a bank to protect lilies.
    static HiganPlant higanPlantAt(int x, int z, int flowerAboveSea, double outside) {
        if (flowerAboveSea <= 23) return HiganPlant.ORIGINAL;
        if (higanGrassAt(x, z, outside)) return HiganPlant.GRASS;
        return spiderLilyAt(x, z, flowerAboveSea) ? HiganPlant.LILY : HiganPlant.ORIGINAL;
    }

    // Break up the very dense authored field with irregular grassy openings.
    // Outside the map, taper this off as the existing border thins the flowers.
    private static boolean higanGrassAt(int x, int z, double outside) {
        if (outside >= 32) return false;
        double clearing = noise((.8 * x + .6 * z) / 21 + 27, (.8 * z - .6 * x) / 14 - 11);
        double tufts = noise((x - .45 * z) / 5.5 - 7, (z + .45 * x) / 6.8 + 43);
        double cover = .07 + .88 * smooth((.60 * clearing + .40 * tufts + .05) / .42);
        return (hash(z + 809, x - 251) + 1) * .5 < cover * (1 - smooth(outside / 32));
    }

    // The same flower layer runs across both edges of Higan. The Sanzu bank
    // drops from 27–28 blocks above sea level inland to 23–25 by the water.
    // Bend the broad drifts before adding smaller clumps and a broken fringe.
    private static boolean spiderLilyAt(int x, int z, int flowerAboveSea) {
        double u = x + 10 * noise(x / 26.0 + 47, z / 26.0 - 41);
        double v = z + 10 * noise(x / 24.0 - 16, z / 24.0 - 76);
        double drift = noise((u + .55 * v) / 33 + 17, (v - .55 * u) / 56 - 21);
        double clump = noise((.8 * u - .6 * v) / 11 - 63, (.6 * u + .8 * v) / 7 + 19);
        double fringe = noise(x / 3.1 + 8, z / 3.1 - 39);
        double bank = smooth((28.5 - flowerAboveSea) / 5.5);
        return .48 * drift + .34 * clump + .18 * fringe + .13 * hash(x + 83, z - 127) > .13 - .365 * bank;
    }

    private Column flowerField(int x, int z, double d, int margin, int ground, String edgeSurface, boolean red) {
        double patches = fbm(x / 36.0 + 43, z / 36.0 - 17);
        double density = lerp(.78, clamp(.48 + patches * .85, .06, .92), smooth(d / 26));
        double bank = smooth((margin + 12 + patches * 34) / 64);
        String flower = null;
        if (d == 0 && red)
            flower = edgeSurface;
        else if (d > 0 && (hash(x, z) + 1) * .5 < density * bank)
            flower = hash(z + 71, x - 37) < -.76 ? "minecraft:red_tulip" : "minecraft:poppy";
        if (flower != null) {
            flower = switch (higanPlantAt(x, z, ground + 1 - map.seaLevel(), d)) {
                case ORIGINAL -> flower;
                case GRASS -> "minecraft:short_grass";
                case LILY -> SPIDER_LILY;
            };
        }
        return new Column(ground, Integer.MIN_VALUE, "minecraft:grass_block", "minecraft:plains", flower);
    }

    private String biome(String edge, boolean edgeWater, boolean cold, boolean water, int height, double d, int x, int z) {
        if (water)
            return cold ? "minecraft:frozen_river" : "minecraft:river";
        double jitter = noise(x / 50.0 + 143, z / 50.0 - 71) * .07;
        double progress = d / width + jitter;
        if (progress < .22 && !edgeWater && terrestrial(edge))
            return edge;
        if (height > map.seaLevel() + 300)
            return "minecraft:frozen_peaks";
        if (height > map.seaLevel() + 285 || progress > .76)
            return cold ? "minecraft:frozen_peaks" : "minecraft:stony_peaks";
        if (height > map.seaLevel() + 150 || progress > .45)
            return cold ? "minecraft:snowy_slopes" : "minecraft:meadow";
        return cold ? "minecraft:grove" : "minecraft:windswept_forest";
    }

    private static boolean terrestrial(String biome) {
        return !(biome.contains("ocean") || biome.contains("river") || biome.contains("swamp") || biome.contains("nether")
                || biome.contains("end_") || biome.endsWith(":the_end") || biome.endsWith(":the_void"));
    }

    public static boolean cold(String biome) {
        return biome.contains("snow") || biome.contains("frozen") || biome.contains("ice_spikes") || biome.endsWith(":grove");
    }

    public static String substrate(String surface) {
        return switch (surface) {
            case "minecraft:stone", "minecraft:andesite", "minecraft:granite", "minecraft:diorite", "minecraft:gravel",
                 "minecraft:sand", "minecraft:red_sand", "minecraft:podzol", "minecraft:mycelium",
                 "minecraft:coarse_dirt",
                 "minecraft:rooted_dirt", "minecraft:snow_block", "minecraft:basalt", "minecraft:calcite",
                 "minecraft:moss_block" -> surface;
            case "minecraft:snow" -> "minecraft:snow_block";
            case "minecraft:lava" -> "minecraft:basalt";
            default -> "minecraft:grass_block";
        };
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    private static double smooth(double t) {
        t = clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static double hash(int x, int z) {
        int h = x * 374761393 + z * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xFFFFFF) / 8388607.5 - 1;
    }

    private static double noise(double x, double z) {
        int x0 = (int) Math.floor(x), z0 = (int) Math.floor(z);
        return lerp(lerp(hash(x0, z0), hash(x0 + 1, z0), smooth(x - x0)),
                lerp(hash(x0, z0 + 1), hash(x0 + 1, z0 + 1), smooth(x - x0)), smooth(z - z0));
    }

    private static double fbm(double x, double z) {
        double sum = 0, amplitude = 1, frequency = 1, total = 0;
        for (int i = 0; i < 4; i++) {
            sum += noise(x * frequency, z * frequency) * amplitude;
            total += amplitude;
            amplitude *= .5;
            frequency *= 2.03;
        }
        return sum / total;
    }
}
