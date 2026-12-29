package cc.thonly.reverie_dreams.world.gensokyo.data;

/**
 * One coordinate view over shared compiled pages, or legacy row-major / 16x16 data.
 */
public final class GensokyoMapLayer {
    private final GensokyoPageStore pages;
    private final int layer;
    private final int width;
    private final short[] words;
    private final byte[] bytes;
    private final int[] offsets;
    private final short[] bases;
    private final Overlay patch;

    @FunctionalInterface
    public interface Overlay {
        int over(int localX, int localZ, int original);
    }

    /** Replaced cells in one rectangle; {@link GensokyoMapData#NO_SURFACE} leaves the layer's own value. */
    private record Patch(int x, int z, int width, short[] values) implements Overlay {
        @Override
        public int over(int cellX, int cellZ, int value) {
            int column = cellX - x, row = cellZ - z;
            if (column < 0 || column >= width || row < 0 || row >= values.length / width) return value;
            short replacement = values[row * width + column];
            return replacement == GensokyoMapData.NO_SURFACE ? value : replacement;
        }
    }

    private GensokyoMapLayer(int width, short[] words, byte[] bytes, int[] offsets, short[] bases) {
        this.pages = null;
        this.layer = -1;
        this.width = width;
        this.words = words;
        this.bytes = bytes;
        this.offsets = offsets;
        this.bases = bases;
        this.patch = null;
    }

    private GensokyoMapLayer(GensokyoMapLayer source, Overlay patch) {
        this.pages = source.pages;
        this.layer = source.layer;
        this.width = source.width;
        this.words = source.words;
        this.bytes = source.bytes;
        this.offsets = source.offsets;
        this.bases = source.bases;
        this.patch = patch;
    }

    /** A view with some cells replaced. It shares this layer's data and page cache. */
    public GensokyoMapLayer patched(int x, int z, int width, short[] values) {
        if (patch != null) throw new IllegalStateException("Map layer already patched");
        return new GensokyoMapLayer(this, new Patch(x, z, width, values));
    }

    /** Derive a read-only view on top of any settlement edits, shared by point and batch reads. */
    public GensokyoMapLayer overlaid(Overlay overlay) {
        return new GensokyoMapLayer(this, patch == null ? overlay
                : (x, z, value) -> overlay.over(x, z, patch.over(x, z, value)));
    }

    private int over(int x, int z, int value) {
        return patch == null ? value : patch.over(x, z, value);
    }

    GensokyoMapLayer(GensokyoPageStore pages, int width, int layer) {
        this.pages = pages;
        this.layer = layer;
        this.width = width;
        words = bases = null;
        offsets = null;
        bytes = null;
        patch = null;
    }

    boolean paged() { return pages != null; }

    static GensokyoMapLayer raw(int width, short[] values) {
        return new GensokyoMapLayer(width, values, null, null, null);
    }

    static GensokyoMapLayer raw(int width, byte[] values) {
        return new GensokyoMapLayer(width, null, values, null, null);
    }

    // A cursor lives only for one chunk (or one synchronous batch). Never pass
    // it to another thread or retain it in a long-lived generator.
    public record Cell(int height, int biome, int surface) {}

    public static final class Columns {
        private final GensokyoMapLayer height, biome, surface;
        private final int originX, originZ, depth;
        private int pageX = -1, pageZ = -1;
        private GensokyoPageCodec.Page page;

        Columns(GensokyoMapLayer height, GensokyoMapLayer biome, GensokyoMapLayer surface,
                int originX, int originZ, int depth) {
            this.height = height;
            this.biome = biome;
            this.surface = surface;
            this.originX = originX;
            this.originZ = originZ;
            this.depth = depth;
        }

        public Cell at(int worldX, int worldZ) {
            int x = worldX - originX, z = worldZ - originZ;
            if (x < 0 || z < 0 || x >= height.width || z >= depth)
                return new Cell(Short.MIN_VALUE, 0, -1);
            if (height.pages == null)
                return new Cell(height.get(x, z), biome.get(x, z) & 255, surface.get(x, z) & 65535);
            int px = x >>> 8, pz = z >>> 8;
            if (px != pageX || pz != pageZ) {
                page = height.pages.page(x, z);
                pageX = px;
                pageZ = pz;
            }
            int index = ((z & 255) << 8) | (x & 255);
            return new Cell(height.over(x, z, page.height()[index]), page.biome()[index] & 255,
                    surface.over(x, z, page.surface()[index]) & 65535);
        }
    }

    void prefetch(int x, int z) {
        if (pages != null) pages.prefetch(x, z);
    }

    void maintainBudget() {
        if (pages != null) pages.refreshBudget();
    }

    int length() {
        if (paged()) return pages.length();
        return offsets == null ? (words == null ? bytes.length : words.length) : offsets.length * 256;
    }

    private int rawValue(int index) {
        return words == null ? bytes[index] & 255 : words[index];
    }

    int get(int x, int z) {
        return over(x, z, stored(x, z));
    }

    private int stored(int x, int z) {
        if (paged()) return pages.get(layer, x, z);
        if (offsets == null) return rawValue(z * width + x);
        int tile = (z >> 4) * (width >> 4) + (x >> 4);
        int offset = offsets[tile];
        if (offset == -1) return bases[tile];
        int local = ((z & 15) << 4) | (x & 15);
        if (offset >= 0) return bases[tile] + (bytes[offset + local] & 255);
        int pos = -offset - 2 + local * 2;
        return (short) ((bytes[pos] & 255) | (bytes[pos + 1] << 8));
    }

    // Preserve the original arrays for manually constructed maps. Bulk exports
    // of packed maps are snapshots and must stay out of per-cell code.
    short[] shorts() {
        if (!paged() && offsets == null && patch == null) return words;
        short[] result = new short[length()];
        for (int i = 0; i < result.length; i++) result[i] = (short) get(i % width, i / width);
        return result;
    }

    byte[] octets() {
        if (!paged() && offsets == null && patch == null) return bytes;
        byte[] result = new byte[length()];
        for (int i = 0; i < result.length; i++) result[i] = (byte) get(i % width, i / width);
        return result;
    }

    GensokyoMapLayer compact() {
        int cells = length();
        if (paged() || offsets != null || patch != null || width % 16 != 0 || cells % (width * 16) != 0) return this;
        int[] starts = new int[cells / 256];
        short[] minima = new short[starts.length];
        int size = 0;
        for (int tile = 0; tile < starts.length; tile++) {
            int start = tileStart(tile);
            int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
            for (int row = start; row < start + 16 * width; row += width) {
                for (int i = row; i < row + 16; i++) {
                    int v = rawValue(i);
                    min = Math.min(min, v);
                    max = Math.max(max, v);
                }
            }
            minima[tile] = (short) min;
            // -1 is constant. Wide tiles (including mixed NO_SURFACE) keep
            // exact short bits and encode their byte offset as -offset - 2.
            if (min == max) {
                starts[tile] = -1;
            } else if (max - min <= 255) {
                starts[tile] = size;
                size += 256;
            } else {
                starts[tile] = -size - 2;
                size += 512;
            }
        }
        if (size + 6 * starts.length >= cells * (words == null ? 1 : 2)) return this;
        byte[] packed = new byte[size];
        int pos = 0;
        for (int tile = 0; tile < starts.length; tile++) {
            if (starts[tile] == -1) continue;
            int start = tileStart(tile);
            for (int row = start; row < start + 16 * width; row += width) {
                for (int i = row; i < row + 16; i++) {
                    int v = rawValue(i);
                    if (starts[tile] >= 0) {
                        packed[pos++] = (byte) (v - minima[tile]);
                    } else {
                        packed[pos++] = (byte) v;
                        packed[pos++] = (byte) (v >> 8);
                    }
                }
            }
        }
        return new GensokyoMapLayer(width, null, packed, starts, minima);
    }

    private int tileStart(int tile) {
        int across = width / 16;
        return (tile / across) * 16 * width + (tile % across) * 16;
    }
}
