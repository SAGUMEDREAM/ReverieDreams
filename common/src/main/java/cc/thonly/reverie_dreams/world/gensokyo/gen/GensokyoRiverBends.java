package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import net.minecraft.world.level.block.Blocks;

import java.util.concurrent.atomic.AtomicReferenceArray;

/**
 * Break long straight reaches in the fixed map. Bed depth, caves, decorations
 * and height queries all read the same bank, independent of chunk order.
 */
final class GensokyoRiverBends {
    private static final int TILE = 64;
    private static final int REACH = 3;
    private static final int MIN_WATER = 12;
    private static final int[] EMPTY = new int[0];
    private final GensokyoMapData source;
    private final int water, gravel, grass;
    private final int stride;
    private final AtomicReferenceArray<int[]> tiles;

    private GensokyoRiverBends(GensokyoMapData source, int water, int gravel, int grass) {
        this.source = source;
        this.water = water;
        this.gravel = gravel;
        this.grass = grass;
        stride = Math.ceilDiv(source.width(), TILE);
        tiles = new AtomicReferenceArray<>(stride * Math.ceilDiv(source.depth(), TILE));
    }

    static GensokyoMapData apply(GensokyoMapData map) {
        var palette = map.surfacePalette();
        int water = palette.indexOf(Blocks.WATER.defaultBlockState());
        int gravel = palette.indexOf(Blocks.GRAVEL.defaultBlockState());
        int grass = palette.indexOf(Blocks.GRASS_BLOCK.defaultBlockState());
        if (water < 0 || gravel < 0 || grass < 0) return map;
        var bends = new GensokyoRiverBends(map, water, gravel, grass);
        return new GensokyoMapData(map.formatVersion(), map.mapVersion(), map.id(), map.width(), map.depth(),
                map.originX(), map.originZ(), map.minY(), map.worldHeight(), map.seaLevel(), map.dirtDepth(),
                map.biomeTransition(), map.spawn(), map.biomePalette(), palette,
                map.heightLayer().overlaid(bends::height), map.biomeLayer(), map.surfaceLayer().overlaid(bends::surface),
                map.anchors(), map.underground(), map.roads());
    }

    private int height(int x, int z, int original) {
        int change = changeAt(x, z);
        return change == 0 ? original : (short) (change >> 16);
    }

    private int surface(int x, int z, int original) {
        if (original != gravel && original != water) return original;
        int change = changeAt(x, z);
        return change == 0 ? original : (change & 0xffff) - 1;
    }

    // Tiles are private to one resolved level. Never call back into the derived view.
    private int changeAt(int x, int z) {
        int index = x / TILE + z / TILE * stride;
        int[] data = tiles.get(index);
        if (data == null) {
            data = build(source.originX() + x / TILE * TILE, source.originZ() + z / TILE * TILE);
            if (!tiles.compareAndSet(index, null, data)) data = tiles.get(index);
        }
        return data == EMPTY ? 0 : data[x % TILE + z % TILE * TILE];
    }

    private int[] build(int left, int top) {
        int[] out = EMPTY;
        var columns = source.columns();
        // A front just outside this tile can shift across its edge.
        for (int z = top - REACH; z < top + TILE + REACH; z++) {
            for (int x = left - REACH; x < left + TILE + REACH; x++) {
                var cell = columns.at(x, z);
                if (cell.surface() != gravel || cell.height() < source.seaLevel()) continue;
                for (var n : NORMALS) {
                    int dx = n.dx, dz = n.dz;
                    if (source.surfaceIndexAt(x - dx, z - dz) != water) continue;
                    int y = cell.height();
                    int width = profile(x, z, dx, dz, y);
                    if (width == 0) continue;
                    int shift = displacement(x, z, y, n, width);
                    if (shift == 0) continue;
                    // Median of three eligible profiles removes both isolated points and narrow notches.
                    int a = displacement(x - dz, z + dx, y, n, profile(x - dz, z + dx, dx, dz, y));
                    int b = displacement(x + dz, z - dx, y, n, profile(x + dz, z - dx, dx, dz, y));
                    shift = Math.min(width - 1, Math.clamp(shift, Math.min(a, b), Math.max(a, b)));
                    if (shift == 0) continue;
                    if (out == EMPTY) out = new int[TILE * TILE];
                    moveBank(out, left, top, x, z, y, n, width, shift);
                }
            }
        }
        return out;
    }

    private int displacement(int x, int z, int y, Normal normal, int width) {
        if (width == 0) return 0;
        int dx = normal.dx, dz = normal.dz;
        int shift = Math.clamp(offset(x, z, dx, dz), -REACH, Math.min(REACH, width - 1));
        if (shift == 0 || nearStructure(x, y, z)) return 0;
        // Stop short of junctions, road approaches and changes in water level.
        for (int d = 1; d <= REACH + Math.abs(shift); d++) {
            if (profile(x + dz * d, z - dx * d, dx, dz, y) == 0
                    || profile(x - dz * d, z + dx * d, dx, dz, y) == 0)
                return Integer.signum(shift) * Math.max(0, d - REACH - 1);
        }
        return shift;
    }

    private void moveBank(int[] out, int left, int top, int x, int z, int y, Normal normal, int width, int shift) {
        int dx = normal.dx, dz = normal.dz;
        for (int k = Math.min(0, shift); k <= REACH && k < width; k++) {
            int u = x + dx * k, v = z + dz * k;
            if (u < left || u >= left + TILE || v < top || v >= top + TILE) continue;
            int oldY = source.heightAt(u, v);
            int newY = y;
            int cover = water;
            if (k >= shift) {
                // Carry the low terrace with the waterline, without widening the gravel belt.
                int back = Math.min(k - shift, width - 1);
                newY = source.heightAt(x + dx * back, z + dz * back);
                if (newY < oldY && k == width - 1 && source.heightAt(u + dx, v + dz) > oldY)
                    newY = oldY;
                cover = k - shift >= width ? grass : gravel;
            }
            if (oldY == newY && cover == source.surfaceIndexAt(u, v)) continue;
            // Reserve zero for an unchanged column, even for water at Y=0.
            out[u - left + (v - top) * TILE] = (newY << 16) | (cover + 1);
        }
    }

    /** From the first dry block, look inland along the normal and upstream/downstream on adjacent profiles. */
    private int profile(int x, int z, int dx, int dz, int y) {
        // human-farmland-plan surveys every column in its rectangle, including unplanted land.
        // Leave room for the moving terrace and taper back to the surveyed edge.
        if (x >= 6400 - REACH && x < 9400 + REACH && z >= 3896 - REACH && z < 7360 + REACH) return 0;
        if (!source.contains(x - dx * MIN_WATER, z - dz * MIN_WATER)
                || !source.contains(x + dx * 7, z + dz * 7)) return 0;
        for (int k = -1; k >= -MIN_WATER; k--) {
            int u = x + dx * k, v = z + dz * k;
            if (source.surfaceIndexAt(u, v) != water || source.heightAt(u, v) != y
                    || source.roads().pavementY(u, v) != Short.MIN_VALUE) return 0;
        }
        int last = y;
        for (int k = 0; k <= 7; k++) {
            int u = x + dx * k, v = z + dz * k;
            if (source.roads().pavementY(u, v) != Short.MIN_VALUE) return 0;
            int h = source.heightAt(u, v);
            if (h < last || h > last + 1 || (k == 0 && h != y)) return 0;
            if (source.surfaceIndexAt(u, v) != gravel) {
                var state = source.surfaceStateAt(u, v);
                if (k < 2 || !(state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT))) return 0;
                for (int d = 1; d <= 2; d++)
                    if (source.roads().pavementY(u + dx * d, v + dz * d) != Short.MIN_VALUE) return 0;
                return k;
            }
            if (h > y + 1) return 0;
            last = h;
        }
        return 0;
    }

    private boolean nearStructure(int x, int y, int z) {
        for (var anchor : source.anchors()) {
            var pos = anchor.pos();
            if (Math.abs(x - pos.getX()) <= 64 && Math.abs(z - pos.getZ()) <= 64
                    && Math.abs(y - pos.getY()) <= 96) return true;
        }
        return false;
    }

    // The broad component moves opposite banks in the same world direction.
    // The shorter component changes the local width rather than mirroring the bend.
    private static int offset(int x, int z, int dx, int dz) {
        int along = dx == 0 ? x : z;
        int across = dx == 0 ? z : x;
        double bend = GensokyoRiverbed.noise(along * 4, across, 84, 0x2c37f1baba85d901L);
        double bay = GensokyoRiverbed.noise(x + z, z - x, 14, 0x477a64ed8bd1c023L);
        return (int) Math.round((dx + dz) * 4.0 * bend + 2.4 * bay);
    }

    private static final Normal[] NORMALS = Normal.values();

    private enum Normal {
        EAST(1, 0), SOUTH(0, 1), WEST(-1, 0), NORTH(0, -1);
        private final int dx, dz;
        Normal(int dx, int dz) { this.dx = dx; this.dz = dz; }
    }
}
