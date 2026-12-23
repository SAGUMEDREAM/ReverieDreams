package cc.thonly.reverie_dreams.world.gensokyo.gen;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Full-volume legacy Far Lands with a dimension-relative sea level and vertical scale. */
final class GensokyoFarLands {
    private final GensokyoFarLandsNoise noise;
    private final int bottom, height, seaLevel;

    GensokyoFarLands(long seed, int start, int bottom, int height, int seaLevel) {
        noise = new GensokyoFarLandsNoise(seed, start);
        this.bottom = bottom;
        this.height = height;
        this.seaLevel = seaLevel;
    }

    static boolean contains(int start, int x, int z) {
        // Coarse rejection only. The actual decision uses the seeded density nodes.
        return start > 0 && (Math.abs((long) x) >= Math.max(1, start - 8L)
                || Math.abs((long) z) >= Math.max(1, start - 8L));
    }

    boolean affects(int x, int z) { return noise.affects(x, z); }

    record Tops(int surface, int oceanFloor) {}

    /**
     * Interpolate the complete volume before surface replacement. Large density
     * cavities below sea level are water, distinct from later carved caves.
     * All intervals are half-open, including the final air interval.
     */
    Tops emit(int x, int z, GensokyoChunkGenerator.ColumnSpanSink sink) {
        double[] nodes = noise.column(x, z);
        byte[] blocks = new byte[height];
        int surface = bottom, floor = bottom;
        for (int iy = 0; iy < height; iy++) {
            double gridY = iy * 16.0 / height;
            int cell = (int) gridY;
            double density = GensokyoFarLandsNoise.lerp(gridY - cell, nodes[cell], nodes[cell + 1]);
            int y = iy + bottom;
            byte state = density > 0 ? (byte) 1 : y < seaLevel ? (byte) 2 : 0;
            // A deterministic bedrock foundation, without filling the remaining underground.
            if (iy <= Math.floorMod(mix(x, z), 5)) state = 3;
            blocks[iy] = state;
        }
        // Replace only the outer skin of each exposed stone run.
        int depth = 0;
        for (int iy = height - 1; iy >= 0; iy--) {
            byte state = blocks[iy];
            if (state == 0 || state == 2) { depth = 0; continue; }
            if (state == 3) continue;
            int y = iy + bottom;
            if (depth == 0) {
                if (y >= seaLevel) blocks[iy] = 4;
                else if (y >= seaLevel - 4) blocks[iy] = 6;
            } else if (depth < 4 && y >= seaLevel - 4) {
                blocks[iy] = 5;
            }
            depth++;
        }
        int from = 0;
        for (int iy = 0; iy < height; iy++) {
            byte state = blocks[iy];
            if (state != 0) surface = iy + bottom;
            if (state != 0 && state != 2) floor = iy + bottom;
            if (sink != null && iy > from && blocks[from] != state) {
                sink.span(from + bottom, iy + bottom, block(blocks[from]));
                from = iy;
            }
        }
        if (sink != null) sink.span(from + bottom, height + bottom, block(blocks[from]));
        return new Tops(surface, floor);
    }

    private static int mix(int x, int z) {
        int h = x * 73428767 ^ z * 912931;
        h ^= h >>> 16;
        return h;
    }

    private static BlockState block(byte state) {
        return switch (state) {
            case 1 -> Blocks.STONE.defaultBlockState();
            case 2 -> Blocks.WATER.defaultBlockState();
            case 3 -> Blocks.BEDROCK.defaultBlockState();
            case 4 -> Blocks.GRASS_BLOCK.defaultBlockState();
            case 5 -> Blocks.DIRT.defaultBlockState();
            case 6 -> Blocks.SAND.defaultBlockState();
            default -> Blocks.AIR.defaultBlockState();
        };
    }
}
