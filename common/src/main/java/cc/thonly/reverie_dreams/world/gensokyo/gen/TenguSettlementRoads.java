package cc.thonly.reverie_dreams.world.gensokyo.gen;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Route finding and grading for the tengu settlement. Routes run on a four-block lattice in eight
 * directions; height only changes on straight axis-aligned stretches, so every step is a clean
 * full-width stair, with landings between flights.
 */
final class TenguSettlementRoads {
    static final int PITCH = 4;
    private static final int[] DX = {1, 1, 0, -1, -1, -1, 0, 1}, DZ = {0, 1, 1, 1, 0, -1, -1, -1};
    private static final int MAX_FLIGHT = 6;

    /** One graded centre line. {@code half} is the paved half width; one more column each side is kerb. */
    record Road(Kind kind, int half, int[] x, int[] z, int[] y) {
        int size() { return x.length; }

        boolean axis(int i) {
            int a = Math.max(0, i - 1), b = Math.min(x.length - 1, i + 1);
            return x[a] == x[b] || z[a] == z[b];
        }

        boolean flat(int i, int radius) {
            for (int j = Math.max(0, i - radius); j <= Math.min(y.length - 1, i + radius); j++)
                if (y[j] != y[i]) return false;
            return true;
        }
    }

    enum Kind { MAIN, LANE, MOUNTAIN }

    private final TenguSettlementPlan.Ground ground;
    private final int minX, minZ, nx, nz;
    private final float[] mean;
    private final boolean[] wet;

    TenguSettlementRoads(TenguSettlementPlan.Ground ground, int minX, int minZ, int width, int depth) {
        this.ground = ground;
        this.minX = minX;
        this.minZ = minZ;
        nx = width / PITCH;
        nz = depth / PITCH;
        mean = new float[nx * nz];
        wet = new boolean[nx * nz];
        for (int gz = 0; gz < nz; gz++)
            for (int gx = 0; gx < nx; gx++) {
                int x = minX + gx * PITCH, z = minZ + gz * PITCH, sum = 0;
                for (int dz = -2; dz <= 2; dz++)
                    for (int dx = -2; dx <= 2; dx++) {
                        sum += ground.height(x + dx, z + dz);
                        wet[gz * nx + gx] |= ground.water(x + dx, z + dz);
                    }
                mean[gz * nx + gx] = sum / 25F;
            }
    }

    int node(int x, int z) {
        return Math.round((z - minZ) / (float) PITCH) * nx + Math.round((x - minX) / (float) PITCH);
    }

    int nodeX(int node) { return minX + node % nx * PITCH; }
    int nodeZ(int node) { return minZ + node / nx * PITCH; }
    int nodes() { return nx * nz; }

    interface Penalty {
        /** Multiplier for entering a lattice node; infinite when the node is not usable. */
        double at(int node);
    }

    private static double grade(double rise, double length, boolean diagonal) {
        double g = Math.abs(rise) / length;
        if (diagonal) return 1 + 5 * g;
        return 1 + 1.6 * g + (g > .6 ? 14 * (g - .6) : 0);
    }

    /**
     * Cheapest route from any source to the target, or null. {@code startDir} fixes the first heading when
     * it is not negative; {@code endDir} the last.
     */
    int[] route(int[] sources, int startDir, int target, int endDir, Penalty penalty, double limit) {
        int states = nodes() * 8;
        double[] cost = new double[states];
        int[] from = new int[states];
        Arrays.fill(cost, Double.POSITIVE_INFINITY);
        var queue = new PriorityQueue<double[]>((a, b) -> Double.compare(a[0], b[0]));
        int tx = target % nx, tz = target / nx;
        for (int source : sources)
            for (int d = 0; d < 8; d++) {
                if (startDir >= 0 && d != startDir) continue;
                int s = source * 8 + d;
                cost[s] = 0;
                from[s] = -1;
                queue.add(new double[]{estimate(source % nx - tx, source / nx - tz), s});
            }
        boolean[] done = new boolean[states];
        while (!queue.isEmpty()) {
            int s = (int) queue.poll()[1];
            if (done[s]) continue;
            done[s] = true;
            int node = s >> 3, dir = s & 7;
            if (cost[s] > limit) return null;
            if (node == target && (endDir < 0 || dir == endDir)) {
                var path = new ArrayList<Integer>();
                for (int k = s; k >= 0; k = from[k]) path.add(k >> 3);
                int[] result = new int[path.size()];
                for (int i = 0; i < result.length; i++) result[i] = path.get(result.length - 1 - i);
                return result;
            }
            int gx = node % nx, gz = node / nx;
            for (int turn = -2; turn <= 2; turn++) {
                if (from[s] < 0 && turn != 0) continue;
                int d = (dir + turn) & 7, x = gx + DX[d], z = gz + DZ[d];
                if (x < 2 || z < 2 || x >= nx - 2 || z >= nz - 2) continue;
                int next = z * nx + x;
                double weight = penalty.at(next);
                if (weight == Double.POSITIVE_INFINITY || wet[next] && next != target) continue;
                boolean diagonal = (d & 1) == 1;
                double length = diagonal ? PITCH * Math.sqrt(2) : PITCH;
                int left = (z + DZ[(d + 2) & 7]) * nx + x + DX[(d + 2) & 7], right = (z + DZ[(d + 6) & 7]) * nx + x + DX[(d + 6) & 7];
                double side = Math.abs(mean[left] - mean[right]) / (2 * PITCH);
                double value = cost[s] + weight * length * (grade(mean[next] - mean[node], length, diagonal) + .7 * side)
                        + (turn == 0 ? 0 : Math.abs(turn) == 1 ? 2.5 : 7);
                int n = next * 8 + d;
                if (value < cost[n] - 1e-9) {
                    cost[n] = value;
                    from[n] = s;
                    queue.add(new double[]{value + estimate(x - tx, z - tz), n});
                }
            }
        }
        return null;
    }

    private static double estimate(int dx, int dz) {
        int a = Math.abs(dx), b = Math.abs(dz);
        return PITCH * (Math.max(a, b) + (Math.sqrt(2) - 1) * Math.min(a, b));
    }

    /** Expands lattice nodes into an unbroken line of single columns. */
    int[][] cells(int[] nodes) {
        var xs = new ArrayList<Integer>();
        var zs = new ArrayList<Integer>();
        for (int i = 0; i < nodes.length; i++) {
            int x = nodeX(nodes[i]), z = nodeZ(nodes[i]);
            if (i == 0) {
                xs.add(x);
                zs.add(z);
                continue;
            }
            int px = xs.getLast(), pz = zs.getLast();
            while (px != x || pz != z) {
                px += Integer.signum(x - px);
                pz += Integer.signum(z - pz);
                xs.add(px);
                zs.add(pz);
            }
        }
        return new int[][]{xs.stream().mapToInt(v -> v).toArray(), zs.stream().mapToInt(v -> v).toArray()};
    }

    /**
     * Fits a walkable profile to the ground: at most one block per column, flights of at most six steps,
     * three level columns between flights, no steps in bends or within the given distance of the ends.
     */
    int[] profile(int[] x, int[] z, int half, int start, int end, int startFlat, int endFlat) {
        int n = x.length;
        double[] want = new double[n];
        for (int i = 0; i < n; i++) {
            double sum = 0;
            int count = 0;
            for (int j = Math.max(0, i - 3); j <= Math.min(n - 1, i + 3); j++)
                for (int a = -half; a <= half; a += Math.max(1, half)) {
                    boolean alongX = z[Math.max(0, j - 1)] == z[Math.min(n - 1, j + 1)];
                    int sx = x[j] + (alongX ? 0 : a), sz = z[j] + (alongX ? a : 0);
                    sum += ground.height(sx, sz) + (ground.water(sx, sz) ? 2 : 0);
                    count++;
                }
            want[i] = sum / count;
        }
        int low = start, high = start;
        for (double v : want) {
            low = Math.min(low, (int) v - 6);
            high = Math.max(high, (int) v + 6);
        }
        int levels = high - low + 1;
        // 0 level ground, 1..6 rising, 7..12 falling, 13 and 14 first columns of a landing.
        final int phases = 15;
        double[] cost = new double[levels * phases];
        Arrays.fill(cost, Double.POSITIVE_INFINITY);
        cost[(start - low) * phases] = 0;
        byte[][] came = new byte[n][levels * phases];
        for (int i = 1; i < n; i++) {
            double[] next = new double[cost.length];
            Arrays.fill(next, Double.POSITIVE_INFINITY);
            boolean step = i > startFlat && i < n - endFlat && straight(x, z, i);
            for (int level = 0; level < levels; level++)
                for (int phase = 0; phase < phases; phase++) {
                    double c = cost[level * phases + phase];
                    if (c == Double.POSITIVE_INFINITY) continue;
                    int rest = phase == 0 ? 0 : phase <= 12 ? 13 : phase == 13 ? 14 : 0;
                    relax(next, came[i], levels, phases, level, rest, c, want[i] - low, 0, phase);
                    if (!step) continue;
                    int up = phase == 0 ? 1 : phase < MAX_FLIGHT ? phase + 1 : -1;
                    int down = phase == 0 ? 7 : phase >= 7 && phase < 6 + MAX_FLIGHT ? phase + 1 : -1;
                    if (up > 0) relax(next, came[i], levels, phases, level + 1, up, c, want[i] - low, .5, phase);
                    if (down > 0) relax(next, came[i], levels, phases, level - 1, down, c, want[i] - low, .5, phase);
                }
            cost = next;
        }
        int best = -1;
        for (int s = 0; s < cost.length; s++) {
            int phase = s % phases;
            if (end != Integer.MIN_VALUE && s / phases + low != end || phase != 0 && endFlat > 2) continue;
            if (cost[s] < Double.POSITIVE_INFINITY && (best < 0 || cost[s] < cost[best])) best = s;
        }
        if (best < 0) return null;
        int[] y = new int[n];
        int level = best / phases, phase = best % phases;
        for (int i = n - 1; i >= 0; i--) {
            y[i] = level + low;
            if (i == 0) break;
            int previous = came[i][level * phases + phase];
            if (phase >= 1 && phase <= 6) level--;
            else if (phase >= 7 && phase <= 12) level++;
            phase = previous;
        }
        return y;
    }

    private static void relax(double[] next, byte[] came, int levels, int phases, int level, int phase,
                              double cost, double want, double extra, int from) {
        if (level < 0 || level >= levels) return;
        double off = level - want, value = cost + off * off * .12 + Math.abs(off) * .1 + extra;
        int s = level * phases + phase;
        if (value < next[s]) {
            next[s] = value;
            came[s] = (byte) from;
        }
    }

    /** The columns on both sides of a step must continue in the same axis direction. */
    private static boolean straight(int[] x, int[] z, int i) {
        if (i < 2 || i + 2 >= x.length) return false;
        int dx = x[i] - x[i - 1], dz = z[i] - z[i - 1];
        if (dx != 0 && dz != 0) return false;
        for (int j = i - 1; j <= i + 2; j++)
            if (x[j] - x[j - 1] != dx || z[j] - z[j - 1] != dz) return false;
        return true;
    }

    static int[] join(int[] a, int[] b) {
        int[] r = Arrays.copyOf(a, a.length + b.length);
        System.arraycopy(b, 0, r, a.length, b.length);
        return r;
    }

    static int[] array(List<Integer> values) { return values.stream().mapToInt(v -> v).toArray(); }
}
