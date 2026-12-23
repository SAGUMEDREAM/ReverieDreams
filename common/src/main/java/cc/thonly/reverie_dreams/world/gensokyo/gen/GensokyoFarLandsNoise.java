package cc.thonly.reverie_dreams.world.gensokyo.gen;

import java.util.Random;

/**
 * Legacy density noise, including saturated double-to-int conversion and
 * quintic extrapolation. No coordinate modulo or clamping is applied.
 * The 128-block Beta vertical domain maps over the dimension's full height.
 */
final class GensokyoFarLandsNoise {
    static final int CLASSIC_START = 12_550_824;
    private static final double SCALE = 684.412;
    private final Octaves low, high, selector;
    private final int start;
    private final ThreadLocal<Tile> lastTile = new ThreadLocal<>();

    GensokyoFarLandsNoise(long seed, int start) {
        Random random = new Random(seed);
        double limit = 0x1.0p31 + ((double) start - CLASSIC_START) * (SCALE / 4);
        low = new Octaves(random, 16, limit);
        high = new Octaves(random, 16, limit);
        selector = new Octaves(random, 8, limit);
        this.start = start;
    }

    private record Tile(int x, int z, double[] values) {}

    boolean affects(int x, int z) {
        int left = Math.floorDiv(x,4)*4, near = Math.floorDiv(z,4)*4;
        int nx = Math.floorMod(x,4) == 0 ? 1 : 2;
        int nz = Math.floorMod(z,4) == 0 ? 1 : 2;
        for (int ix=0; ix<nx; ix++) for (int iz=0; iz<nz; iz++) {
            double sx=(left+ix*4)*(SCALE/4), sz=(near+iz*4)*(SCALE/4);
            if(low.noises[0].overflows(sx,sz)||high.noises[0].overflows(sx,sz))return true;
        }
        return false;
    }

    double node(int x, int y, int z) { return densityColumn(x, z)[y]; }

    private double[] densityColumn(int x, int z) {
        double nx = x * (SCALE / 4), nz = z * (SCALE / 4);
        double[] lower = low.vertical(nx, nz, SCALE);
        double[] upper = high.vertical(nx, nz, SCALE);
        double[] select = selector.vertical(nx / 80, nz / 80, SCALE / 160);
        double[] result = new double[17];
        for (int y = 0; y <= 16; y++) {
            double l = lower[y] / 512, h = upper[y] / 512;
            double s = (select[y] / 10 + 1) / 2;
            double density = s < 0 ? l : s > 1 ? h : lerp(s, l, h);
            // A height bias is overwhelmed naturally by the overflowing fields.
            double gradient = (y - 8.5) * 12;
            if (gradient < 0) gradient *= 4;
            density -= gradient;
            if (y > 13) density = lerp((y - 13) / 3.0, density, -10);
            result[y] = density;
        }
        return result;
    }

    /** The chunk's 5 x 17 x 5 shared lattice, independent of generation order. */
    private Tile tile(int x, int z) {
        int cx = Math.floorDiv(x, 16), cz = Math.floorDiv(z, 16);
        Tile tile = lastTile.get();
        if (tile != null && tile.x == cx && tile.z == cz) return tile;
        double[] values = new double[5 * 17 * 5];
        for (int ix = 0; ix < 5; ix++) for (int iz = 0; iz < 5; iz++) {
            double[] column = densityColumn(cx * 16 + ix * 4, cz * 16 + iz * 4);
            System.arraycopy(column, 0, values, index(ix, 0, iz), 17);
        }
        tile = new Tile(cx, cz, values);
        lastTile.set(tile);
        return tile;
    }

    /** Horizontal interpolation at the 17 vertical nodes of a block column. */
    double[] column(int x, int z) {
        Tile tile = tile(x, z);
        int lx = Math.floorMod(x, 16), lz = Math.floorMod(z, 16);
        int ix = lx / 4, iz = lz / 4;
        double fx = (lx % 4) / 4.0, fz = (lz % 4) / 4.0;
        double[] result = new double[17];
        for (int y = 0; y <= 16; y++)
            result[y] = lerp(fz,
                    lerp(fx, tile.values[index(ix,y,iz)], tile.values[index(ix+1,y,iz)]),
                    lerp(fx, tile.values[index(ix,y,iz+1)], tile.values[index(ix+1,y,iz+1)]));
        return result;
    }

    private static int index(int x, int y, int z) { return (x * 5 + z) * 17 + y; }
    static double lerp(double t, double a, double b) { return a + t * (b - a); }

    static final class Octaves {
        private final Perlin[] noises;
        Octaves(Random random, int count, double limit) {
            noises = new Perlin[count];
            for (int i = 0; i < count; i++) noises[i] = new Perlin(random, limit);
        }
        double[] vertical(double x, double z, double step) {
            double[] sum = new double[17];
            double frequency = 1;
            for (Perlin noise : noises) {
                double[] values = noise.vertical(x * frequency, z * frequency, step * frequency);
                for (int y = 0; y <= 16; y++) sum[y] += values[y] / frequency;
                frequency *= .5;
            }
            return sum;
        }

        double sample(double x, double y, double z) {
            double sum = 0, frequency = 1;
            for (Perlin noise : noises) {
                sum += noise.sample(x * frequency, y * frequency, z * frequency) / frequency;
                frequency *= .5;
            }
            return sum;
        }
    }

    static final class Perlin {
        private final int[] permutation = new int[512];
        private final double ox, oy, oz, limit;
        Perlin(Random random) { this(random, 0x1.0p31); }
        Perlin(Random random, double limit) {
            this.limit = limit;
            ox = random.nextDouble() * 256;
            oy = random.nextDouble() * 256;
            oz = random.nextDouble() * 256;
            for (int i = 0; i < 256; i++) permutation[i] = i;
            for (int i = 0; i < 256; i++) {
                int j = i + random.nextInt(256 - i);
                int value = permutation[i];
                permutation[i] = permutation[j];
                permutation[j] = value;
                permutation[i + 256] = permutation[i];
            }
        }
        static int floor(double v) {
            int integer = (int) v;
            // Preserve legacy negative overflow as well.
            return v < integer ? integer - 1 : integer;
        }
        boolean overflows(double x, double z) {
            return x+ox >= limit || x+ox < -limit || z+oz >= limit || z+oz < -limit;
        }
        private long lattice(double value) {
            // At the default limit this is the legacy Java cast plus floor, including
            // negative integer underflow. A custom limit relocates that same failure.
            if(value >= limit || value < -limit)return (long)Math.ceil(limit)-1;
            return (long)Math.floor(value);
        }
        double sample(double x, double y, double z) {
            x += ox; y += oy; z += oz;
            long bx = lattice(x), bz = lattice(z);
            int by = floor(y);
            x -= bx; y -= by; z -= bz;
            int ix = (int)(bx & 255), iy = by & 255, iz = (int)(bz & 255);
            int a = permutation[ix] + iy, b = permutation[ix + 1] + iy;
            int aa = permutation[a] + iz, ab = permutation[a + 1] + iz;
            int ba = permutation[b] + iz, bb = permutation[b + 1] + iz;
            return lerp(fade(z),
                    lerp(fade(y),
                            lerp(fade(x), grad(permutation[aa], x,y,z), grad(permutation[ba], x-1,y,z)),
                            lerp(fade(x), grad(permutation[ab], x,y-1,z), grad(permutation[bb], x-1,y-1,z))),
                    lerp(fade(y),
                            lerp(fade(x), grad(permutation[aa+1], x,y,z-1), grad(permutation[ba+1], x-1,y,z-1)),
                            lerp(fade(x), grad(permutation[ab+1], x,y-1,z-1), grad(permutation[bb+1], x-1,y-1,z-1))));
        }
        /** The legacy bulk sampler reuses the four X-interpolated gradients
         * while the low byte of the Y lattice coordinate stays unchanged.
         * This intentionally retains the fractional Y from the previous refresh. */
        double[] vertical(double x, double z, double step) {
            x += ox; z += oz;
            long bx = lattice(x), bz = lattice(z);
            x -= bx; z -= bz;
            int ix = (int)(bx & 255), iz = (int)(bz & 255);
            double fx = fade(x), fz = fade(z);
            double[] result = new double[17];
            double[] edges = new double[4];
            int previous = -1;
            for (int y = 0; y <= 16; y++) {
                double py = y * step + oy;
                int by = floor(py), iy = by & 255;
                py -= by;
                if (y == 0 || previous != iy) {
                    previous = iy;
                    int a = permutation[ix] + iy, b = permutation[ix+1] + iy;
                    int aa = permutation[a] + iz, ab = permutation[a+1] + iz;
                    int ba = permutation[b] + iz, bb = permutation[b+1] + iz;
                    edges[0] = lerp(fx, grad(permutation[aa],x,py,z), grad(permutation[ba],x-1,py,z));
                    edges[1] = lerp(fx, grad(permutation[ab],x,py-1,z), grad(permutation[bb],x-1,py-1,z));
                    edges[2] = lerp(fx, grad(permutation[aa+1],x,py,z-1), grad(permutation[ba+1],x-1,py,z-1));
                    edges[3] = lerp(fx, grad(permutation[ab+1],x,py-1,z-1), grad(permutation[bb+1],x-1,py-1,z-1));
                }
                double fy = fade(py);
                result[y] = lerp(fz, lerp(fy,edges[0],edges[1]), lerp(fy,edges[2],edges[3]));
            }
            return result;
        }

        private static double fade(double v) { return v*v*v*(v*(v*6-15)+10); }
        private static double grad(int hash, double x, double y, double z) {
            int h = hash & 15;
            double u = h < 8 ? x : y;
            double v = h < 4 ? y : (h == 12 || h == 14 ? x : z);
            return ((h & 1) == 0 ? u : -u) + ((h & 2) == 0 ? v : -v);
        }
    }
}
