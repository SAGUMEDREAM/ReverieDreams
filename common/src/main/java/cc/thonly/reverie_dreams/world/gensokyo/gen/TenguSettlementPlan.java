package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.gen.TenguSettlementRoads.Kind;
import cc.thonly.reverie_dreams.world.gensokyo.gen.TenguSettlementRoads.Road;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.SplittableRandom;

/**
 * One seed's layout of the tengu settlement in the basin below the summit.
 *
 * <p>The gate, the great hall, the main street and the mountain road are the same in every world. Lanes,
 * lots, building types and their facing follow the world seed. The class only knows heights and template
 * sizes, so a layout can be computed and inspected without a running level.</p>
 */
public final class TenguSettlementPlan {
    interface Ground {
        int height(int x, int z);
        boolean water(int x, int z);
        /** Pavement height of a road already on the map, or {@link #NONE}. */
        int road(int x, int z);
    }

    enum Role { FIXED, PUBLIC, HOME, SHOP, CLIFF, LANDING, YARD, PART }

    /** Template measurements; all positions are template coordinates with the front facing north. */
    record Template(String name, Role role, int width, int height, int depth, int doorX, int doorY, int doorZ,
                    int bodyX0, int bodyZ0, int bodyX1, int bodyZ1, int floorY) {}

    /** Template origin and number of clockwise quarter turns. */
    record Placed(String id, Template template, int x, int y, int z, int turns) {}

    /** Dressed stone from {@code y0} to {@code y1} in one column. */
    record Wall(int x, int z, int y0, int y1) {}

    record Lamp(int x, int y, int z, int turns) {}

    static final int NONE = Short.MIN_VALUE;
    static final int MIN_X = 4436, MIN_Z = 4774, WIDTH = 1000, DEPTH = 960;
    // The basin itself. Lanes and houses stay inside; the hall and the gate sit on its west and east rims.
    private static final int WEST = 4500, EAST = 4936, NORTH = 5292, SOUTH = 5652;
    private static final int AXIS_Z = 5470, HALL_X = 4545, HALL_FLOOR = 812, HALL_FOOT_X = 4565, HALL_FOOT_Y = 799;
    static final int GATE_X = 4946, GATE_Z = 5590;

    /** The inhabited basin through the gate, excluding the mountain approach in the larger plan. */
    public static boolean inBasin(int x, int z) {
        return x >= WEST && x <= GATE_X && z >= NORTH && z <= SOUTH;
    }

    // In line with the outer wall of the guard rooms.
    private static final int FENCE_X = 4944;
    // The lake is crossed at its narrowest level shores on a plank bridge; its far end meets the Moriya road.
    private static final int SHORE_WEST = 5276, SHORE_EAST = 5376, CROSSING_Z = 4922, CROSSING_Y = 765;
    private static final int MORIYA_X = 5392, MORIYA_Z = 4870;
    // A sacred pillar stands on this 4 by 4 footing where the mountain road meets the lakeside path.
    private static final int PILLAR_X = 5393, PILLAR_Z = 4862;

    // What occupies a column.
    static final byte FREE = 0, KERB = 1, PAVED = 2, PATH = 3, BODY = 4, FRONT = 5, EAVES = 6, DECK = 7;
    // Surface of a column: 0 keeps the map's own.
    static final byte KEEP = 0, STONE = 1, LANE = 2, TRAIL = 3, RUBBLE = 4, EARTH = 5, STAIR_N = 6, STAIR_E = 7, STAIR_S = 8, STAIR_W = 9, SLAB = 10;

    private final Ground ground;
    private final Map<String, Template> templates;
    private final SplittableRandom random;
    private final TenguSettlementRoads router;

    final byte[] use = new byte[WIDTH * DEPTH], surface = new byte[WIDTH * DEPTH];
    private final short[] raw = new short[WIDTH * DEPTH], low = new short[WIDTH * DEPTH], high = new short[WIDTH * DEPTH];
    final short[] level = new short[WIDTH * DEPTH], clear = new short[WIDTH * DEPTH];
    final short[] height = new short[WIDTH * DEPTH];
    // Floor level of the lot whose roof covers a column, or NONE.
    private final short[] roof = new short[WIDTH * DEPTH];
    final List<Road> roads = new ArrayList<>();
    final List<Placed> placed = new ArrayList<>();
    final List<Wall> walls = new ArrayList<>();
    final List<Lamp> lamps = new ArrayList<>();
    private final Map<String, Integer> counters = new HashMap<>();

    TenguSettlementPlan(long seed, Ground ground, Map<String, Template> templates) {
        this.ground = ground;
        this.templates = templates;
        random = new SplittableRandom(seed ^ 0x54454e4755L);
        for (int z = 0; z < DEPTH; z++)
            for (int x = 0; x < WIDTH; x++) raw[z * WIDTH + x] = (short) ground.height(MIN_X + x, MIN_Z + z);
        Arrays.fill(low, Short.MIN_VALUE);
        Arrays.fill(high, Short.MAX_VALUE);
        Arrays.fill(level, (short) NONE);
        Arrays.fill(clear, (short) NONE);
        Arrays.fill(roof, (short) NONE);
        router = new TenguSettlementRoads(ground, MIN_X, MIN_Z, WIDTH, DEPTH);
        landmarks();
        lanes();
        buildings();
        prune();
        closes();
        furniture();
        grade();
    }

    private static int at(int x, int z) { return (z - MIN_Z) * WIDTH + x - MIN_X; }
    static boolean inside(int x, int z) { return x >= MIN_X && z >= MIN_Z && x < MIN_X + WIDTH && z < MIN_Z + DEPTH; }

    // ---------------------------------------------------------------- fixed parts

    private void landmarks() {
        var hall = templates.get("tengu_hall");
        var gate = templates.get("tengu_gate");
        int gateY = raw[at(GATE_X, GATE_Z)];
        // Rotated a quarter turn the fronts look east.
        put("tengu_hall", hall, HALL_FOOT_X, HALL_FOOT_Y, AXIS_Z, 1);
        put("tengu_gate", gate, GATE_X + 7, gateY, GATE_Z, 1);
        // Level ground through and beside the gate passage.
        for (int x = GATE_X - 6; x <= GATE_X + 9; x++)
            for (int z = GATE_Z - 2; z <= GATE_Z + 2; z++) pave(x, z, gateY, STONE, PAVED);

        int[] first = {router.node(4564, AXIS_Z), router.node(4700, AXIS_Z)};
        int[] bend = router.route(new int[]{router.node(4700, AXIS_Z)}, 0, router.node(GATE_X - 6, GATE_Z), 0, node -> {
            int x = router.nodeX(node), z = router.nodeZ(node);
            return x < 4690 || x > GATE_X || z < 5440 || z > 5640 ? Double.POSITIVE_INFINITY : 1;
        }, Double.POSITIVE_INFINITY);
        if (bend == null) throw new IllegalStateException("No main street to the gate");
        lay(Kind.MAIN, 2, trim(router.cells(TenguSettlementRoads.join(first, Arrays.copyOfRange(bend, 1, bend.length))), HALL_FOOT_X, GATE_X - 7), HALL_FOOT_Y, gateY, 3, 5);

        int[] climb = router.route(new int[]{router.node(GATE_X + 10, GATE_Z)}, 0, router.node(SHORE_WEST - 8, CROSSING_Z), -1, node -> {
            int x = router.nodeX(node), z = router.nodeZ(node);
            return x > SHORE_WEST + 40 && z < 5000 || x <= EAST + 12 ? Double.POSITIVE_INFINITY : 1;
        }, Double.POSITIVE_INFINITY);
        int[] far = router.route(new int[]{router.node(SHORE_EAST, CROSSING_Z)}, 0, router.node(MORIYA_X, MORIYA_Z), 6, node -> 1, Double.POSITIVE_INFINITY);
        if (climb == null || far == null) throw new IllegalStateException("No mountain road from the gate");
        int[][] west = router.cells(TenguSettlementRoads.join(climb, new int[]{router.node(SHORE_WEST, CROSSING_Z)}));
        west = trim(west, GATE_X + 8, Integer.MAX_VALUE);
        lay(Kind.MOUNTAIN, 1, west, gateY, CROSSING_Y, 18, 8);
        lay(Kind.MOUNTAIN, 1, router.cells(new int[]{router.node(SHORE_WEST, CROSSING_Z), router.node(SHORE_EAST, CROSSING_Z)}), CROSSING_Y, CROSSING_Y, 99, 99);
        for (int x = PILLAR_X; x < PILLAR_X + 4; x++)
            for (int z = PILLAR_Z; z < PILLAR_Z + 4; z++) low[at(x, z)] = high[at(x, z)] = raw[at(x, z)];
        // The last stretch passes west of the pillar and runs on north until it touches the old path, ending level with it.
        var east = router.cells(far);
        int last = east[0].length - 1, north = 0;
        while (north < 24 && ground.road(PILLAR_X - 2, east[1][last] - north) == NONE) north++;
        int[] eastX = Arrays.copyOf(east[0], last + 1 + north), eastZ = Arrays.copyOf(east[1], last + 1 + north);
        for (int i = last + 1; i < eastX.length; i++) {
            eastX[i] = PILLAR_X - 2;
            eastZ[i] = east[1][last] - (i - last - 1);
        }
        lay(Kind.MOUNTAIN, 1, new int[][]{eastX, eastZ}, CROSSING_Y, ground.road(PILLAR_X - 2, east[1][last] - north), 4, 3);
        meet(roads.getLast());
        // The palisade shuts the low stretch of the rim: south into the stream, north to where the ground stands above the gate.
        var fence = templates.get("tengu_stockade");
        for (int side : new int[]{-1, 1}) {
            int y = gateY;
            boolean stream = false;
            for (int k = 0; !stream; k++) {
                int mid = GATE_Z + side * (14 + 5 * k), top = NONE;
                for (int z = mid - 2; z <= mid + 2; z++) {
                    if (ground.water(FENCE_X, z)) stream = true;
                    else top = Math.max(top, raw[at(FENCE_X, z)]);
                }
                if (top == NONE || top > gateY + 3 || Math.abs(top - y) > 4 || mid < NORTH) break;
                y = top;
                put("tengu_stockade_" + (side < 0 ? "n" : "s") + k, fence, FENCE_X + 2, y, mid, 1);
            }
        }
    }

    /** Where a new road touches an older path its last columns become half steps, and its kerb drops to the path. */
    private void meet(Road road) {
        int last = road.size() - 1;
        for (int z = road.z()[last] - 4; z <= road.z()[last] + 4; z++)
            for (int x = road.x()[last] - 4; x <= road.x()[last] + 4; x++) {
                int k = at(x, z);
                if (use[k] != PAVED && use[k] != KERB || ground.road(x, z) != NONE) continue;
                for (int side = 0; side < 4; side++) {
                    int old = ground.road(x + (side == 0 ? 1 : side == 1 ? -1 : 0), z + (side == 2 ? 1 : side == 3 ? -1 : 0));
                    if (old == NONE || old > level[k]) continue;
                    if (use[k] == PAVED) surface[k] = SLAB;
                    else if (old < level[k]) pave(x, z, old, RUBBLE, KERB);
                }
            }
    }

    /** Drops cells outside the given x range, and starts exactly on its western edge. */
    private static int[][] trim(int[][] cells, int from, int to) {
        var xs = new ArrayList<Integer>();
        var zs = new ArrayList<Integer>();
        for (int i = 0; i < cells[0].length; i++)
            if (cells[0][i] >= from && cells[0][i] <= to) {
                xs.add(cells[0][i]);
                zs.add(cells[1][i]);
            }
        return new int[][]{TenguSettlementRoads.array(xs), TenguSettlementRoads.array(zs)};
    }

    // ---------------------------------------------------------------- roads

    private boolean lay(Kind kind, int half, int[][] cells, int start, int end, int startFlat, int endFlat) {
        int[] y = router.profile(cells[0], cells[1], half, start, end, startFlat, endFlat);
        if (y == null) {
            if (kind != Kind.LANE) throw new IllegalStateException("No walkable grade for the " + kind + " road");
            return false;
        }
        var road = new Road(kind, half, cells[0], cells[1], y);
        roads.add(road);
        boolean[] deck = decks(road);
        double paved = (half + .5) * (half + .5), kerb = (half + 1.5) * (half + 1.5);
        var nearest = new HashMap<Integer, int[]>();
        for (int i = 0; i < road.size(); i++)
            for (int dz = -half - 1; dz <= half + 1; dz++)
                for (int dx = -half - 1; dx <= half + 1; dx++) {
                    int d = dx * dx + dz * dz;
                    if (d > kerb) continue;
                    int key = at(road.x()[i] + dx, road.z()[i] + dz);
                    var old = nearest.get(key);
                    if (old == null || d < old[1]) nearest.put(key, new int[]{i, d});
                }
        byte material = kind == Kind.MAIN ? STONE : kind == Kind.LANE ? LANE : TRAIL;
        nearest.forEach((key, hit) -> {
            int i = hit[0], x = key % WIDTH + MIN_X, z = key / WIDTH + MIN_Z;
            boolean carriage = hit[1] <= paved;
            if (use[key] == PAVED || use[key] == DECK || use[key] == BODY || !carriage && use[key] != FREE) return;
            // An existing path keeps its own paving, and the pillar beside it its footing.
            if (ground.road(x, z) != NONE || pillar(x, z)) return;
            if (deck[i]) {
                use[key] = DECK;
                level[key] = (short) y[i];
                clear[key] = (short) (y[i] + 5);
                // The timber deck needs air below it; its posts reach ten blocks down.
                if (!ground.water(x, z)) bounds(key, y[i] - 9, y[i] - 2);
                return;
            }
            byte cover = carriage ? material : RUBBLE;
            if (carriage) {
                int dx = i > 0 ? road.x()[i] - road.x()[i - 1] : 0, dz = i > 0 ? road.z()[i] - road.z()[i - 1] : 0;
                if (i > 0 && y[i] > y[i - 1]) cover = stair(dx, dz);
                else if (i + 1 < road.size() && y[i] > y[i + 1]) cover = stair(road.x()[i] - road.x()[i + 1], road.z()[i] - road.z()[i + 1]);
            }
            pave(x, z, y[i], cover, carriage ? PAVED : KERB);
        });
        return true;
    }

    private static boolean pillar(int x, int z) { return x >= PILLAR_X && x < PILLAR_X + 4 && z >= PILLAR_Z && z < PILLAR_Z + 4; }

    private static byte stair(int dx, int dz) {
        return dx > 0 ? STAIR_E : dx < 0 ? STAIR_W : dz > 0 ? STAIR_S : STAIR_N;
    }

    private void pave(int x, int z, int y, byte cover, byte kind) {
        int k = at(x, z);
        use[k] = kind;
        surface[k] = cover;
        level[k] = (short) y;
        clear[k] = (short) Math.max(clear[k], y + 5);
        low[k] = high[k] = (short) y;
    }

    private void bounds(int key, int from, int to) {
        low[key] = (short) Math.max(low[key], from);
        high[key] = (short) Math.min(high[key], to);
        if (low[key] > high[key]) low[key] = high[key];
    }

    /** Replaces long fills and water crossings on straight level stretches with bridges or plank walkways. */
    private boolean[] decks(Road road) {
        boolean[] deck = new boolean[road.size()];
        if (road.half() != 1) return deck;
        int n = road.size();
        for (int i = 2; i < n; ) {
            if (!gap(road, i)) { i++; continue; }
            int j = i;
            while (j + 1 < n && (gap(road, j + 1) || j + 2 < n && gap(road, j + 2)) && road.y()[j + 1] == road.y()[i]) j++;
            int dx = Integer.signum(road.x()[j] - road.x()[i]), dz = Integer.signum(road.z()[j] - road.z()[i]);
            boolean straight = (dx == 0) != (dz == 0) && Math.abs(road.x()[j] - road.x()[i]) + Math.abs(road.z()[j] - road.z()[i]) == j - i;
            int length = j - i + 1;
            if (straight && length >= 4) {
                int[] spans = spans(length);
                int total = Arrays.stream(spans).sum(), first = i - (total - length) / 2, last = first + total - 1;
                boolean fits = first >= 1 && last < n - 1;
                for (int k = Math.max(0, first); fits && k <= last; k++)
                    fits = road.y()[k] == road.y()[i] && road.x()[k] == road.x()[i] + dx * (k - i) && road.z()[k] == road.z()[i] + dz * (k - i)
                            && (use[at(road.x()[k], road.z()[k])] == FREE || use[at(road.x()[k], road.z()[k])] == KERB);
                if (fits) {
                    int turns = dz > 0 ? 0 : dx < 0 ? 1 : dz < 0 ? 2 : 3, k = first;
                    for (int span : spans) {
                        var part = templates.get(span == BRIDGE ? "tengu_bridge" : "tengu_walkway");
                        put(part.name() + "_" + next(part.name()), part, road.x()[k] - dx, road.y()[k], road.z()[k] - dz, turns);
                        k += span;
                    }
                    for (k = first; k <= last; k++) deck[k] = true;
                    j = Math.max(j, last);
                }
            }
            i = j + 1;
        }
        return deck;
    }

    private static final int BRIDGE = 9, WALKWAY = 4;

    /** Short gaps get bridges only; a long crossing alternates plank walkway with three stone-footed bridge spans. */
    private static int[] spans(int length) {
        if (length <= 2 * BRIDGE) return length <= BRIDGE ? new int[]{BRIDGE} : new int[]{BRIDGE, BRIDGE};
        boolean piers = length > 40;
        int planks = Math.max(0, length - (piers ? 3 * BRIDGE : 0) + WALKWAY - 1) / WALKWAY;
        int[] result = new int[planks + (piers ? 3 : 0)];
        Arrays.fill(result, WALKWAY);
        if (piers) result[0] = result[result.length / 2] = result[result.length - 1] = BRIDGE;
        return result;
    }

    private boolean gap(Road road, int i) {
        int x = road.x()[i], z = road.z()[i], deepest = Integer.MAX_VALUE;
        for (int a = -1; a <= 1; a++) {
            boolean alongX = road.z()[Math.max(0, i - 1)] == road.z()[Math.min(road.size() - 1, i + 1)];
            int sx = x + (alongX ? 0 : a), sz = z + (alongX ? a : 0);
            if (ground.water(sx, sz)) return true;
            deepest = Math.min(deepest, raw[at(sx, sz)]);
        }
        return road.y()[i] - deepest >= 4;
    }

    private void lanes() {
        var nodes = new ArrayList<int[]>();
        // Evenly spread but irregular lane ends on ground that can be built on.
        for (int attempt = 0; attempt < 1500 && nodes.size() < 26; attempt++) {
            int x = WEST + 14 + random.nextInt(EAST - WEST - 40), z = NORTH + 14 + random.nextInt(SOUTH - NORTH - 28);
            if (relief(x, z, 12) > 15 || near(nodes, x, z, 52) || Math.abs(x - HALL_X) < 56 && Math.abs(z - AXIS_Z) < 44
                    || Math.abs(x - GATE_X) < 26 && Math.abs(z - GATE_Z) < 40 || wet(x, z, 10)) continue;
            nodes.add(new int[]{x, z});
        }
        var open = new ArrayList<>(nodes);
        open.sort((a, b) -> Integer.compare(toMain(a), toMain(b)));
        for (int[] node : open) connect(node[0], node[1], 420);
        // Close loops between lane ends that are neighbours on the ground but far apart on foot.
        var ends = new ArrayList<int[]>();
        for (var road : roads) if (road.kind() == Kind.LANE) ends.add(new int[]{road.x()[0], road.z()[0], roads.indexOf(road)});
        Collections.shuffle(ends, new Random(random.nextLong()));
        int loops = 0;
        for (int[] end : ends) if (loops < 6 && loop(end[0], end[1], end[2])) loops++;
    }

    private int toMain(int[] p) {
        int best = Integer.MAX_VALUE;
        var main = roads.getFirst();
        for (int i = 0; i < main.size(); i += 4) best = Math.min(best, Math.abs(main.x()[i] - p[0]) + Math.abs(main.z()[i] - p[1]));
        return best;
    }

    private static boolean near(List<int[]> points, int x, int z, int radius) {
        for (int[] p : points) if (Math.hypot(p[0] - x, p[1] - z) < radius) return true;
        return false;
    }

    private int relief(int x, int z, int radius) {
        int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
        for (int dz = -radius; dz <= radius; dz += 4)
            for (int dx = -radius; dx <= radius; dx += 4) {
                int h = raw[at(x + dx, z + dz)];
                lo = Math.min(lo, h);
                hi = Math.max(hi, h);
            }
        return hi - lo;
    }

    private boolean wet(int x, int z, int radius) {
        for (int dz = -radius; dz <= radius; dz += 2)
            for (int dx = -radius; dx <= radius; dx += 2) if (ground.water(x + dx, z + dz)) return true;
        return false;
    }

    /** Lattice nodes on level straight road where a three-wide lane can leave cleanly. */
    private Map<Integer, Integer> junctions(int except) {
        var result = new HashMap<Integer, Integer>();
        for (int r = 0; r < roads.size(); r++) {
            var road = roads.get(r);
            if (road.kind() == Kind.MOUNTAIN || r == except) continue;
            for (int i = road.kind() == Kind.MAIN ? 12 : 0; i < road.size() - (road.kind() == Kind.MAIN ? 12 : 0); i++) {
                if (Math.floorMod(road.x()[i] - MIN_X, 4) != 0 || Math.floorMod(road.z()[i] - MIN_Z, 4) != 0
                        || !road.flat(i, 3) || !road.axis(i) || use[at(road.x()[i], road.z()[i])] != PAVED) continue;
                result.put(router.node(road.x()[i], road.z()[i]), road.y()[i]);
            }
        }
        return result;
    }

    private double lanePenalty(int node, int except) {
        int x = router.nodeX(node), z = router.nodeZ(node);
        if (x < WEST || x > EAST - 8 || z < NORTH || z > SOUTH) return Double.POSITIVE_INFINITY;
        double weight = 1;
        for (int dz = -20; dz <= 20; dz += 4)
            for (int dx = -20; dx <= 20; dx += 4) {
                byte u = use[at(x + dx, z + dz)];
                if (u == FREE || u == KERB) continue;
                int d = Math.max(Math.abs(dx), Math.abs(dz));
                if (u == BODY || u == EAVES || u == FRONT) {
                    if (d <= 4) return Double.POSITIVE_INFINITY;
                } else if (d == 0) return Double.POSITIVE_INFINITY;
                else weight = Math.max(weight, d <= 4 ? 4 : d <= 8 ? 3 : d <= 16 ? 1.9 : 1.3);
            }
        return weight;
    }

    private void connect(int x, int z, double limit) {
        if (use[at(x, z)] != FREE) return;
        var from = junctions(-1);
        double[] cache = new double[router.nodes()];
        int[] path = router.route(from.keySet().stream().sorted().mapToInt(v -> v).toArray(), -1, router.node(x, z), -1, node -> {
            if (cache[node] == 0) cache[node] = lanePenalty(node, -1);
            return cache[node];
        }, limit);
        if (path == null || path.length < 5) return;
        lay(Kind.LANE, 1, router.cells(path), from.get(path[0]), Integer.MIN_VALUE, roads.getFirst().kind() == Kind.MAIN ? 5 : 3, 3);
    }

    private boolean loop(int x, int z, int own) {
        var road = roads.get(own);
        int last = road.size() - 1, ex = road.x()[last], ez = road.z()[last];
        var targets = junctions(own);
        int best = -1;
        double distance = 90;
        for (int node : targets.keySet().stream().sorted().toList()) {
            double d = Math.hypot(router.nodeX(node) - ex, router.nodeZ(node) - ez);
            if (d > 28 && d < distance && Math.hypot(router.nodeX(node) - x, router.nodeZ(node) - z) > 40) {
                distance = d;
                best = node;
            }
        }
        if (best < 0) return false;
        int target = best, start = router.node(ex, ez);
        int[] path = router.route(new int[]{start}, -1, target, -1, node -> node == target ? 1 : lanePenalty(node, own), 260);
        if (path == null || path.length < 6) return false;
        return lay(Kind.LANE, 1, router.cells(path), road.y()[last], targets.get(target), 3, 5);
    }

    // ---------------------------------------------------------------- buildings

    private record Slot(int road, int index, int turns, int x, int y, int z) {}

    /** Every place where a front door can meet a road: {@code x,y,z} is the first column off the carriageway. */
    private List<Slot> slots(boolean mountain) {
        var result = new ArrayList<Slot>();
        for (int r = 0; r < roads.size(); r++) {
            var road = roads.get(r);
            if (road.kind() == Kind.MOUNTAIN != mountain) continue;
            for (int i = 3; i < road.size() - 1; i++) {
                if (!road.flat(i, 2)) continue;
                boolean axis = road.axis(i), alongX = axis && road.z()[Math.max(0, i - 1)] == road.z()[Math.min(road.size() - 1, i + 1)];
                for (int turns = 0; turns < 4; turns++) {
                    // The front looks back at the road, so the lot lies on the other side of the door.
                    int dx = turns == 1 ? -1 : turns == 3 ? 1 : 0, dz = turns == 0 ? 1 : turns == 2 ? -1 : 0;
                    if (axis && alongX != (dx == 0)) continue;
                    int off = 1;
                    while (off < 9 && inside(road.x()[i] + dx * off, road.z()[i] + dz * off)
                            && !(clearOf(road.x()[i] + dx * off - dz, road.z()[i] + dz * off - dx) && clearOf(road.x()[i] + dx * off, road.z()[i] + dz * off)
                            && clearOf(road.x()[i] + dx * off + dz, road.z()[i] + dz * off + dx))) off++;
                    if (off >= 9) continue;
                    result.add(new Slot(r, i, turns, road.x()[i] + dx * off, road.y()[i], road.z()[i] + dz * off));
                }
            }
        }
        return result;
    }

    private boolean clearOf(int x, int z) {
        byte u = use[at(x, z)];
        return u == FREE || u == KERB;
    }

    /** {@code wall}: how high the stone base shows over the lowest ground under the building. */
    private record Fit(Slot slot, Template template, int setback, double earthwork, double cut, int wall) {}

    private static int rx(int x, int z, int turns) { return turns == 0 ? x : turns == 1 ? -z : turns == 2 ? -x : z; }
    private static int rz(int x, int z, int turns) { return turns == 0 ? z : turns == 1 ? x : turns == 2 ? -z : -x; }

    private Fit fit(Slot s, Template t, int setback, double limit) {
        int dx = s.turns == 1 ? -1 : s.turns == 3 ? 1 : 0, dz = s.turns == 0 ? 1 : s.turns == 2 ? -1 : 0;
        int doorX = s.x + dx * setback, doorZ = s.z + dz * setback;
        int ox = doorX - rx(t.doorX, t.doorZ, s.turns), oz = doorZ - rz(t.doorX, t.doorZ, s.turns), oy = s.y - t.doorY;
        int floor = oy + t.floorY, bottom = oy;
        // Doorstep path: three columns straight to the carriageway at one level.
        for (int a = -1; a <= 1; a++)
            for (int d = setback; ; d--) {
                int x = s.x + dx * d + dz * a, z = s.z + dz * d + dx * a, k = at(x, z);
                if (use[k] == PAVED) {
                    if (level[k] != s.y || surface[k] >= STAIR_N) return null;
                    break;
                }
                if (use[k] != FREE && use[k] != KERB || d < setback - 9 || ground.water(x, z) || underEaves(x, z, s.y)) return null;
            }
        if (!apart(ox, oz, t, s.turns, floor)) return null;
        double cut = 0, fill = 0;
        int cells = 0, back = 0, backCells = 0, wall = 0;
        for (int lz = Math.min(0, t.doorZ); lz < t.depth; lz++)
            for (int lx = 0; lx < t.width; lx++) {
                int x = ox + rx(lx, lz, s.turns), z = oz + rz(lx, lz, s.turns);
                if (!inside(x, z) || x < WEST - 6 || x > EAST - 4 || z < NORTH - 6 || z > SOUTH + 6) return null;
                int k = at(x, z);
                boolean body = lx >= t.bodyX0 && lx <= t.bodyX1 && lz >= t.bodyZ0 && lz <= t.bodyZ1;
                if (use[k] == PAVED || use[k] == BODY || use[k] == EAVES || use[k] == FRONT || use[k] == PATH || use[k] == DECK) return null;
                if (!body) continue;
                if (use[k] == KERB || ground.water(x, z)) return null;
                int h = raw[k];
                wall = Math.max(wall, floor - 1 - h);
                if (h > floor - 1) { cut += h - floor + 1; if (h > floor + 8) return null; }
                if (h < bottom) { fill += bottom - h; if (h < bottom - 5) return null; }
                cells++;
                if (lz == t.bodyZ1) { back += h; backCells++; }
            }
        double drop = s.y - back / (double) backCells;
        if (t.role == Role.CLIFF && drop < 5 || t.role == Role.LANDING && !t.name.endsWith("_b") && drop < 3) return null;
        double earthwork = (cut + 1.4 * fill) / cells;
        return earthwork > limit ? null : new Fit(s, t, setback, earthwork, cut / cells, wall);
    }

    private static final int GAP = 2;

    /** Whether a lot's eaves keep clear of every other roof, and lie well above each road that runs past them. */
    private boolean apart(int ox, int oz, Template t, int turns, int floor) {
        for (int lz = -GAP; lz < t.depth + GAP; lz++)
            for (int lx = -GAP; lx < t.width + GAP; lx++) {
                int x = ox + rx(lx, lz, turns), z = oz + rz(lx, lz, turns);
                if (!inside(x, z)) return false;
                int k = at(x, z);
                if (roof[k] != NONE || use[k] == DECK || (use[k] == PAVED || use[k] == PATH || use[k] == KERB) && level[k] > floor) return false;
            }
        return true;
    }

    /** Whether a path at this level would run beside the eaves of a lower house. */
    private boolean underEaves(int cx, int cz, int y) {
        for (int z = cz - GAP; z <= cz + GAP; z++)
            for (int x = cx - GAP; x <= cx + GAP; x++) if (roof[at(x, z)] != NONE && y > roof[at(x, z)]) return true;
        return false;
    }

    private void take(Fit f) {
        var s = f.slot;
        var t = f.template;
        int dx = s.turns == 1 ? -1 : s.turns == 3 ? 1 : 0, dz = s.turns == 0 ? 1 : s.turns == 2 ? -1 : 0;
        for (int a = -1; a <= 1; a++)
            for (int d = f.setback; ; d--) {
                int x = s.x + dx * d + dz * a, z = s.z + dz * d + dx * a;
                if (use[at(x, z)] == PAVED) break;
                pave(x, z, s.y, roads.get(s.road).kind() == Kind.MAIN ? STONE : LANE, PATH);
            }
        put(t.name + "_" + next(t.name), t, s.x + dx * f.setback, s.y, s.z + dz * f.setback, s.turns);
    }

    private int next(String name) { return counters.merge(name, 1, Integer::sum); }

    /** Places a template by its door column and reserves its ground. */
    private void put(String id, Template t, int doorX, int doorY, int doorZ, int turns) {
        int ox = doorX - rx(t.doorX, t.doorZ, turns), oz = doorZ - rz(t.doorX, t.doorZ, turns), oy = doorY - t.doorY;
        placed.add(new Placed(id, t, ox, oy, oz, turns));
        if (t.role == Role.PART) return;
        int floor = oy + t.floorY;
        for (int lz = Math.min(0, t.doorZ); lz < t.depth; lz++)
            for (int lx = 0; lx < t.width; lx++) {
                int x = ox + rx(lx, lz, turns), z = oz + rz(lx, lz, turns), k = at(x, z);
                boolean body = lx >= t.bodyX0 && lx <= t.bodyX1 && lz >= t.bodyZ0 && lz <= t.bodyZ1;
                clear[k] = (short) Math.max(clear[k], oy + t.height);
                roof[k] = (short) floor;
                if (body) {
                    use[k] = BODY;
                    surface[k] = EARTH;
                    bounds(k, oy, floor - 1);
                    level[k] = (short) (floor - 1);
                } else if (use[k] == FREE || use[k] == KERB) {
                    boolean front = lz < t.bodyZ0 && lz >= 0;
                    if (use[k] == FREE) use[k] = front ? FRONT : EAVES;
                    if (level[k] == NONE) level[k] = (short) doorY;
                    // Steps and porches stand on ground no higher than the street; eaves need headroom.
                    if (low[k] != high[k]) bounds(k, front && Math.abs(lx - t.doorX) <= 1 ? doorY : low[k], front ? doorY : floor + 1);
                }
            }
    }

    private static final Set<String> RARE = Set.of("tengu_papermill", "tengu_teahouse", "tengu_kura");

    private void buildings() {
        var main = new ArrayList<Slot>();
        var all = slots(false);
        for (var s : all) if (roads.get(s.road).kind() == Kind.MAIN) main.add(s);
        one("tengu_guardhouse", main, s -> -Math.abs(Math.hypot(s.x - GATE_X, s.z - GATE_Z) - 42) * .1);
        one("tengu_office", main, s -> -Math.abs(s.x - 4720) * .012);
        one("tengu_press", main, s -> -Math.abs(s.x - 4800) * .008);
        one("tengu_tavern", main, s -> -Math.abs(s.x - 4770) * .008);
        one("tengu_watchtower", all, s -> raw[at(s.x, s.z)] * .06);
        one("tengu_sutra", all, s -> toMain(new int[]{s.x, s.z}) * .03);
        // The patrol drills and has its blades forged by the gate; the drum, sake, dancing and pictures belong to the middle of town.
        one("tengu_dojo", all, s -> -Math.abs(Math.hypot(s.x - GATE_X, s.z - GATE_Z) - 75) * .03);
        one("tengu_smithy", all, s -> -Math.abs(Math.hypot(s.x - GATE_X, s.z - GATE_Z) - 60) * .03);
        one("tengu_stage", main, s -> -Math.abs(s.x - 4760) * .012);
        one("tengu_drum", main, s -> -Math.abs(s.x - 4710) * .012);
        one("tengu_brewery", main, s -> -Math.abs(s.x - 4840) * .012);
        one("tengu_studio", main, s -> -Math.abs(s.x - 4800) * .012);
        // Stars are read from high ground; the bath, the fox shrine and the old cedar keep away from the street.
        one("tengu_observatory", all, s -> raw[at(s.x, s.z)] * .06 - repeats(templates.get("tengu_watchtower"), s) * 2);
        one("tengu_cedar", all, s -> Math.min(toMain(new int[]{s.x, s.z}), 90) * .03);
        one("tengu_iizuna", all, s -> Math.min(toMain(new int[]{s.x, s.z}), 90) * .03);
        one("tengu_bath", all, s -> Math.min(toMain(new int[]{s.x, s.z}), 60) * .03);

        var homes = new ArrayList<Template>();
        for (var t : templates.values()) if (t.role == Role.HOME || t.role == Role.SHOP || t.role == Role.CLIFF) homes.add(t);
        homes.sort((a, b) -> a.name.compareTo(b.name));
        var random = new Random(this.random.nextLong());
        int target = 50 + random.nextInt(7), built = 0;
        // Fill the street fronts first, then the lanes; each pass accepts more earthwork than the last.
        for (double limit : new double[]{1.2, 2.2, 3.2, 4.2}) {
            var slots = new ArrayList<>(slots(false));
            Collections.shuffle(slots, random);
            slots.sort((a, b) -> Boolean.compare(roads.get(a.road).kind() != Kind.MAIN, roads.get(b.road).kind() != Kind.MAIN));
            for (var slot : slots) {
                if (built >= target) break;
                var choices = new ArrayList<>(homes);
                Collections.shuffle(choices, random);
                choices.sort((a, b) -> Integer.compare(repeats(a, slot), repeats(b, slot)));
                for (var t : choices) {
                    if (repeats(t, slot) > 1) break;
                    if (counters.getOrDefault(t.name, 0) >= (RARE.contains(t.name) ? 2 : t.role == Role.SHOP ? 4 : Integer.MAX_VALUE)) continue;
                    var f = fit(slot, t, random.nextInt(3), limit);
                    if (f == null) continue;
                    take(f);
                    built++;
                    break;
                }
            }
        }
        for (var name : new String[]{"tengu_landing_a", "tengu_landing_a", "tengu_landing_a", "tengu_landing_b", "tengu_landing_b", "tengu_terrace", "tengu_terrace", "tengu_terrace"})
            one(name, slots(false), s -> repeats(templates.get(name), s) * -3);
    }

    private interface Score { double of(Slot slot); }

    /** The best scoring lot, with enough seeded noise that several good lots can win. */
    private void one(String name, List<Slot> slots, Score score) {
        one(name, slots, score, Integer.MAX_VALUE);
    }

    private void one(String name, List<Slot> slots, Score score, int wall) {
        var t = templates.get(name);
        Fit best = null;
        double value = Double.NEGATIVE_INFINITY;
        for (var s : slots) {
            double noise = random.nextDouble() * 1.6;
            var f = fit(s, t, 0, 5.5);
            if (f == null || f.wall > wall) continue;
            double v = score.of(s) + noise - f.earthwork * .8;
            if (v > value) {
                value = v;
                best = f;
            }
        }
        if (best != null) take(best);
    }

    /** How often the same template already stands close by. */
    private int repeats(Template t, Slot slot) {
        int count = 0;
        for (var p : placed)
            if (p.template == t) {
                double d = Math.hypot(p.x - slot.x, p.z - slot.z);
                count += d < 34 ? 2 : d < 60 ? 1 : 0;
            }
        return count;
    }

    // ---------------------------------------------------------------- lane ends

    /** Takes back the end of every lane that runs on past its last door and last junction to nowhere. */
    private void prune() {
        int[] kept = new int[roads.size()];
        for (int r = 0; r < kept.length; r++) kept[r] = roads.get(r).size();
        for (boolean changed = true; changed; ) {
            changed = false;
            for (int r = 0; r < kept.length; r++) {
                var road = roads.get(r);
                if (road.kind() != Kind.LANE || kept[r] == 0) continue;
                int last = kept[r] - 1, size = 0;
                while (last >= 0 && use[at(road.x()[last], road.z()[last])] != DECK && !doorstep(road, last) && !joined(kept, r, last)) last--;
                if (last >= 0) {
                    // End on a level stretch.
                    int end = Math.min(road.size() - 1, last + 1);
                    while (end < road.size() - 1 && !road.flat(end, 1)) end++;
                    size = end + 1;
                }
                if (size < kept[r]) {
                    kept[r] = size;
                    changed = true;
                }
            }
        }
        var left = new ArrayList<Road>();
        var cut = new HashSet<Integer>();
        for (int r = 0; r < kept.length; r++) {
            var road = roads.get(r);
            for (int i = kept[r]; i < road.size(); i++)
                for (int dz = -road.half() - 1; dz <= road.half() + 1; dz++)
                    for (int dx = -road.half() - 1; dx <= road.half() + 1; dx++) cut.add(at(road.x()[i] + dx, road.z()[i] + dz));
            if (kept[r] == road.size()) left.add(road);
            else if (kept[r] > 0) left.add(new Road(road.kind(), road.half(), Arrays.copyOf(road.x(), kept[r]), Arrays.copyOf(road.z(), kept[r]), Arrays.copyOf(road.y(), kept[r])));
        }
        // What the remaining roads still cover stays paved, or becomes the kerb round a lane's new end.
        for (boolean carriage : new boolean[]{true, false})
            for (var road : left) {
                double reach = (road.half() + (carriage ? .5 : 1.5)) * (road.half() + (carriage ? .5 : 1.5));
                for (int i = 0; i < road.size(); i++)
                    for (int dz = -road.half() - 1; dz <= road.half() + 1; dz++)
                        for (int dx = -road.half() - 1; dx <= road.half() + 1; dx++) {
                            int k = at(road.x()[i] + dx, road.z()[i] + dz);
                            if (dx * dx + dz * dz > reach || use[k] != PAVED && use[k] != KERB || !cut.remove(k) || carriage) continue;
                            use[k] = KERB;
                            surface[k] = RUBBLE;
                        }
            }
        for (int k : cut) {
            if (use[k] != PAVED && use[k] != KERB) continue;
            surface[k] = KEEP;
            if (clear[k] == level[k] + 5) {
                use[k] = FREE;
                level[k] = clear[k] = (short) NONE;
                low[k] = Short.MIN_VALUE;
                high[k] = Short.MAX_VALUE;
            } else use[k] = EAVES;
        }
        roads.clear();
        roads.addAll(left);
    }

    /** Whether a doorstep path meets the carriageway at cell {@code i}. */
    private boolean doorstep(Road road, int i) {
        for (int dz = -2; dz <= 2; dz++)
            for (int dx = -2; dx <= 2; dx++)
                if (Math.abs(dx) + Math.abs(dz) <= 3 && use[at(road.x()[i] + dx, road.z()[i] + dz)] == PATH) return true;
        return false;
    }

    /** A lane that still ends in the open leads up to a small shrine, a well or a wood store. */
    private void closes() {
        int[] sizes = roads.stream().mapToInt(Road::size).toArray();
        for (int r = 0; r < sizes.length; r++) {
            var road = roads.get(r);
            int last = road.size() - 1;
            if (road.kind() != Kind.LANE || last < 8 || joined(sizes, r, last)) continue;
            boolean open = true;
            for (int i = last - 2; i <= last && open; i++) open = !doorstep(road, i) && use[at(road.x()[i], road.z()[i])] != DECK;
            if (!open) continue;
            int ahead = road.x()[last] - road.x()[last - 2], across = road.z()[last] - road.z()[last - 2];
            Fit best = null;
            double value = Double.NEGATIVE_INFINITY;
            for (int turns = 0; turns < 4; turns++) {
                int dx = turns == 1 ? -1 : turns == 3 ? 1 : 0, dz = turns == 0 ? 1 : turns == 2 ? -1 : 0, off = 1;
                // Straight on, or to either side of the last landing, but never back the way the lane came.
                int facing = dx * ahead + dz * across;
                if (facing < 0) continue;
                while (off < 5 && !clearOf(road.x()[last] + dx * off, road.z()[last] + dz * off)) off++;
                var slot = new Slot(r, last, turns, road.x()[last] + dx * off, road.y()[last], road.z()[last] + dz * off);
                for (var name : new String[]{"tengu_hokora", "tengu_well", "tengu_woodpile"})
                    for (int setback = 0; setback < 3; setback++) {
                        var t = templates.get(name);
                        double noise = random.nextDouble() * 1.6;
                        var f = fit(slot, t, setback, 5.5);
                        if (f == null) continue;
                        double v = noise + (facing > 0 ? 3 : 0) + (name.equals("tengu_hokora") ? 1.5 : 0) - repeats(t, slot) * 3 - f.earthwork * .8;
                        if (v > value) {
                            value = v;
                            best = f;
                        }
                    }
            }
            if (best != null) take(best);
        }
    }

    /** Whether another lane, or a road this lane runs into, meets it at cell {@code i}. */
    private boolean joined(int[] kept, int own, int i) {
        int x = roads.get(own).x()[i], z = roads.get(own).z()[i];
        boolean end = i == roads.get(own).size() - 1;
        for (int r = 0; r < kept.length; r++) {
            var road = roads.get(r);
            if (r == own || kept[r] == 0) continue;
            if (road.kind() == Kind.LANE && road.x()[0] == x && road.z()[0] == z) return true;
            int last = road.size() - 1;
            if (road.kind() == Kind.LANE && kept[r] == road.size() && road.x()[last] == x && road.z()[last] == z) return true;
            if (end) for (int j = 0; j < kept[r]; j++) if (road.x()[j] == x && road.z()[j] == z) return true;
        }
        return false;
    }

    // ---------------------------------------------------------------- small things

    private void furniture() {
        // Gardens take what is left of the larger gaps where they need no high wall, a small market stands on the middle of the main street.
        for (var name : new String[]{"tengu_pond", "tengu_garden", "tengu_maple", "tengu_maple", "tengu_maple"})
            one(name, slots(false), s -> repeats(templates.get(name), s) * -4, 2);
        for (var name : new String[]{"tengu_stall_a", "tengu_stall_b", "tengu_stall_a"})
            one(name, slots(false), s -> (roads.get(s.road).kind() == Kind.MAIN ? 4 : 0) - Math.abs(s.x - 4790) * .02);
        for (var name : new String[]{"tengu_shogi", "tengu_roost", "tengu_roost"})
            one(name, slots(false), s -> repeats(templates.get(name), s) * -4);
        for (var name : new String[]{"tengu_board", "tengu_board", "tengu_well", "tengu_well", "tengu_well", "tengu_hokora", "tengu_hokora", "tengu_newsrack",
                "tengu_newsrack", "tengu_woodpile", "tengu_woodpile", "tengu_woodpile", "tengu_woodpile", "tengu_woodpile"}) {
            var t = templates.get(name);
            boolean street = name.equals("tengu_board");
            one(name, slots(false), s -> repeats(t, s) * -4 + (street == (roads.get(s.road).kind() == Kind.MAIN) ? 2 : 0));
        }
        var lights = new ArrayList<int[]>();
        for (var road : roads) {
            int spacing = road.kind() == Kind.MAIN ? 13 : road.kind() == Kind.LANE ? 21 : 38, since = spacing / 2, side = 1;
            for (int i = 4; i < road.size() - 3; i++) {
                since++;
                if (since < spacing || !road.axis(i) || !road.flat(i, 1)) continue;
                boolean alongX = road.z()[i - 1] == road.z()[i + 1];
                for (int tries = 0; tries < 2 && since >= spacing; tries++, side = -side) {
                    int off = road.half() + 2, x = road.x()[i] + (alongX ? 0 : side * off), z = road.z()[i] + (alongX ? side * off : 0);
                    if (use[at(x, z)] != FREE || ground.water(x, z) || Math.abs(raw[at(x, z)] - road.y()[i]) > 4) continue;
                    // Roads that run close together share their lights.
                    if (near(lights, x, z, 7) || road.kind() == Kind.LANE && crowded(x, z)) continue;
                    int k = at(x, z);
                    use[k] = KERB;
                    surface[k] = RUBBLE;
                    level[k] = low[k] = high[k] = (short) road.y()[i];
                    clear[k] = (short) (road.y()[i] + 5);
                    int turns = alongX ? side > 0 ? 0 : 2 : side > 0 ? 3 : 1;
                    if (road.kind() == Kind.LANE) put("tengu_lantern_" + next("tengu_lantern"), templates.get("tengu_lantern"),
                            x - (alongX ? 0 : 2 * side), road.y()[i], z - (alongX ? 2 * side : 0), turns);
                    else lamps.add(new Lamp(x, road.y()[i] + 1, z, turns));
                    lights.add(new int[]{x, z});
                    since = 0;
                }
            }
        }
    }

    /** Whether a bracket lamp centred here would run into a building or its eaves. */
    private boolean crowded(int cx, int cz) {
        for (int z = cz - 2; z <= cz + 2; z++)
            for (int x = cx - 2; x <= cx + 2; x++) if (roof[at(x, z)] != NONE || use[at(x, z)] == DECK) return true;
        return false;
    }

    // ---------------------------------------------------------------- terrain

    private static final int[] CUT = {1, 1, 2, 1, 2, 1, 2, 2, 3, 3, 4, 5, 6, 8}, FILL = {1, 1, 1, 1, 1, 1, 1, 2, 2, 3, 4, 5, 6, 8};

    /** Eases every cut and fill back into the hillside, then faces the exposed drops with dressed stone. */
    private void grade() {
        int n = WIDTH * DEPTH;
        short[] lo = new short[n], hi = new short[n];
        for (int k = 0; k < n; k++) {
            lo[k] = low[k];
            hi[k] = high[k];
        }
        for (int ring = 0; ring < CUT.length; ring++) {
            short[] a = lo.clone(), b = hi.clone();
            boolean corners = ring % 2 == 1;
            for (int z = 1; z < DEPTH - 1; z++)
                for (int x = 1; x < WIDTH - 1; x++) {
                    int k = z * WIDTH + x;
                    if (low[k] == high[k] && low[k] != Short.MIN_VALUE) continue;
                    int l = max(lo[k - 1], lo[k + 1], lo[k - WIDTH], lo[k + WIDTH]), h = min(hi[k - 1], hi[k + 1], hi[k - WIDTH], hi[k + WIDTH]);
                    if (corners) {
                        l = Math.max(l, max(lo[k - WIDTH - 1], lo[k - WIDTH + 1], lo[k + WIDTH - 1], lo[k + WIDTH + 1]));
                        h = Math.min(h, min(hi[k - WIDTH - 1], hi[k - WIDTH + 1], hi[k + WIDTH - 1], hi[k + WIDTH + 1]));
                    }
                    if (l != Short.MIN_VALUE) a[k] = (short) Math.max(a[k], l - FILL[ring]);
                    if (h != Short.MAX_VALUE) b[k] = (short) Math.min(b[k], h + CUT[ring]);
                }
            lo = a;
            hi = b;
        }
        for (int k = 0; k < n; k++) {
            int l = Math.max(lo[k], low[k]), h = Math.min(hi[k], high[k]);
            if (low[k] != Short.MIN_VALUE && l > high[k]) l = high[k];
            if (high[k] != Short.MAX_VALUE && h < low[k]) h = low[k];
            height[k] = (short) (l > h ? high[k] != Short.MAX_VALUE ? h : (l + h) / 2 : Math.clamp(raw[k], l, h));
        }
        tidy();
        shores();
        for (int z = 1; z < DEPTH - 1; z++)
            for (int x = 1; x < WIDTH - 1; x++) {
                int k = z * WIDTH + x, bottom = min(height[k - 1], height[k + 1], height[k - WIDTH], height[k + WIDTH]);
                if (height[k] - bottom < 2) continue;
                boolean made = use[k] != FREE && use[k] != EAVES || use[k - 1] != FREE || use[k + 1] != FREE || use[k - WIDTH] != FREE || use[k + WIDTH] != FREE;
                if (!made) continue;
                // Keep the turf on top of a bank, but stand it on stone.
                walls.add(new Wall(x + MIN_X, z + MIN_Z, bottom + 1, height[k] - 1));
            }
    }

    /** Levels the banks and pits, too narrow to be a terrace, that are left over between roads, doorsteps and houses. */
    private void tidy() {
        boolean[] near = new boolean[WIDTH * DEPTH];
        for (int z = 5; z < DEPTH - 5; z++)
            for (int x = 5; x < WIDTH - 5; x++) {
                byte u = use[z * WIDTH + x];
                if (u == FREE || u == EAVES || u == DECK) continue;
                for (int dz = -5; dz <= 5; dz++) for (int dx = -5; dx <= 5; dx++) near[(z + dz) * WIDTH + x + dx] = true;
            }
        for (int sign : new int[]{1, -1}) {
            // A house counts as solid up to its floor. With sign 1 this cuts narrow banks, with -1 it fills narrow pits.
            int[] h = new int[WIDTH * DEPTH];
            for (int k = 0; k < h.length; k++) h[k] = sign * (use[k] == BODY ? level[k] : height[k]);
            int[] smooth = spread(spread(h, -1), 1);
            for (int k = 0; k < h.length; k++) {
                if (!near[k] || use[k] == BODY || use[k] == DECK || surface[k] != KEEP || low[k] == high[k]) continue;
                int y = sign * smooth[k];
                if (low[k] != Short.MIN_VALUE) y = Math.max(y, low[k]);
                if (high[k] != Short.MAX_VALUE) y = Math.min(y, high[k]);
                height[k] = (short) y;
            }
        }
        for (int depth = 0; depth < 3; depth++) hollows(near);
    }

    private static final int HOLLOW = 70;

    /** Fills by one block every small patch of ground beside roads and houses that is lower than everything round it. */
    private void hollows(boolean[] near) {
        int[] seen = new int[WIDTH * DEPTH];
        int[] patch = new int[HOLLOW + 1];
        for (int start = 0; start < near.length; start++) {
            if (!near[start] || seen[start] != 0 || !turf(start)) continue;
            int y = height[start], size = 1, mark = start + 1;
            boolean closed = true;
            patch[0] = start;
            seen[start] = mark;
            for (int i = 0; i < size && closed; i++) {
                closed = high[patch[i]] > y;
                for (int step : new int[]{1, -1, WIDTH, -WIDTH}) {
                    int k = patch[i] + step, other = use[k] == BODY || use[k] == DECK ? level[k] : height[k];
                    // Level ground that is already part of a larger patch leads out of this one.
                    if (other < y || other == y && (!turf(k) || seen[k] != 0 && seen[k] != mark)) closed = false;
                    if (other != y || !turf(k) || seen[k] != 0) continue;
                    seen[k] = mark;
                    if (size < HOLLOW) patch[size++] = k;
                    else closed = false;
                }
            }
            if (closed) for (int i = 0; i < size; i++) height[patch[i]]++;
        }
    }

    /** Ground that still shows the map's own surface and may be levelled. */
    private boolean turf(int k) {
        int x = k % WIDTH, z = k / WIDTH;
        return x > 0 && z > 0 && x < WIDTH - 1 && z < DEPTH - 1 && surface[k] == KEEP && use[k] != BODY && use[k] != DECK && low[k] != high[k] && !ground.water(x + MIN_X, z + MIN_Z);
    }

    /** The highest ({@code sign} 1) or lowest (-1) value among each column and its eight neighbours. */
    private static int[] spread(int[] h, int sign) {
        int[] result = h.clone();
        for (int z = 1; z < DEPTH - 1; z++)
            for (int x = 1; x < WIDTH - 1; x++) {
                int k = z * WIDTH + x, best = h[k];
                for (int dz = -WIDTH; dz <= WIDTH; dz += WIDTH)
                    for (int dx = -1; dx <= 1; dx++) best = sign > 0 ? Math.max(best, h[k + dz + dx]) : Math.min(best, h[k + dz + dx]);
                result[k] = best;
            }
        return result;
    }

    /** Water keeps its bed and level; ground beside it is never dug below the water line. */
    private void shores() {
        for (int z = 1; z < DEPTH - 1; z++)
            for (int x = 1; x < WIDTH - 1; x++) {
                if (!ground.water(x + MIN_X, z + MIN_Z)) continue;
                int k = z * WIDTH + x;
                if (surface[k] == KEEP) height[k] = raw[k];
                for (int dz = -1; dz <= 1; dz++)
                    for (int dx = -1; dx <= 1; dx++) {
                        int s = k + dz * WIDTH + dx;
                        if (height[s] < raw[k] && raw[s] > height[s]) height[s] = (short) Math.min(raw[k], raw[s]);
                    }
            }
    }

    private static int max(int a, int b, int c, int d) { return Math.max(Math.max(a, b), Math.max(c, d)); }
    private static int min(int a, int b, int c, int d) { return Math.min(Math.min(a, b), Math.min(c, d)); }

    boolean changed(int key) { return height[key] != raw[key] || surface[key] != KEEP; }
    int raw(int key) { return raw[key]; }
}
