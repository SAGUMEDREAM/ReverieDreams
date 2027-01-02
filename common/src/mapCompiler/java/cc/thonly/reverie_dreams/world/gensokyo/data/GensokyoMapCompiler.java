package cc.thonly.reverie_dreams.world.gensokyo.data;

import com.github.luben.zstd.Zstd;
import com.google.gson.Gson;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.zip.GZIPInputStream;

import static cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoPageCodec.MAGIC;
import static cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoPageCodec.Page;
import static cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoPageCodec.SIDE;
import static cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoPageCodec.checksum;
import static cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoPageCodec.decode;
import static cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoPageCodec.encode;
import static cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoPageCodec.writeChecked;

/** Build-only transform of the editor's authored inputs. Never shipped in the mod. */
public final class GensokyoMapCompiler {
    private record Layers(String heightmap, String biomes, String surfaces) {}
    private record Header(int width, int depth, int min_y, int world_height, int[] origin, Layers layers,
                          String underground, String[] biome_palette, String[] surface_palette) {}
    private record Block(int[] pos, String block) {}
    private record Underground(int format_version, List<Block> blocks) {}

    public static void main(String[] args) throws IOException {
        Path dir = Path.of(args[0]), output = Path.of(args[1]);
        Gson gson = new Gson();
        byte[] metadata = Files.readAllBytes(dir.resolve("map.json"));
        Header h = gson.fromJson(new String(metadata, StandardCharsets.UTF_8), Header.class);
        if (!new Layers("heightmap.delta.gz", "biomes.bin.gz", "surfaces.bin.gz").equals(h.layers)
                || !"underground.json".equals(h.underground))
            throw new IOException("Unexpected editor layer names. Update packaging inputs together.");
        int cells = Math.multiplyExact(h.width, h.depth);
        if (h.width <= 0 || h.depth <= 0 || cells > 134217728 || h.world_height < 1 || h.world_height > 4096)
            throw new IOException("Invalid authored map dimensions");
        short[] height, surface;
        byte[] biome;
        try (var in = open(dir.resolve(h.layers.heightmap))) {
            height = GensokyoLayerDecoder.readShorts(in, cells, h.width);
        }
        try (var in = open(dir.resolve(h.layers.biomes))) {
            biome = GensokyoLayerDecoder.readBytes(in, cells, false);
        }
        try (var in = open(dir.resolve(h.layers.surfaces))) {
            surface = GensokyoLayerDecoder.readSurfaces(in, cells, false);
        }
        byte[] underground;
        try (var reader = Files.newBufferedReader(dir.resolve(h.underground))) {
            underground = underground(h, gson.fromJson(reader, Underground.class));
        }
        Files.createDirectories(output.getParent());
        Path temp = Files.createTempFile(output.getParent(), "world", ".tmp");
        try {
            try (var out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(temp)))) {
                out.writeInt(MAGIC);
                out.writeInt(checksum(metadata));
                out.writeInt(h.width);
                out.writeInt(h.depth);
                writeChecked(out, underground);
                for (int z = 0; z < h.depth; z += SIDE) for (int x = 0; x < h.width; x += SIDE) {
                    var page = new Page();
                    for (int j = 0; j < SIDE && z + j < h.depth; j++) {
                        int src = (z + j) * h.width + x, dst = j * SIDE;
                        int length = Math.min(SIDE, h.width - x);
                        System.arraycopy(height, src, page.height(), dst, length);
                        System.arraycopy(biome, src, page.biome(), dst, length);
                        System.arraycopy(surface, src, page.surface(), dst, length);
                        for (int i = src; i < src + length; i++) {
                            int y = height[i];
                            if ((y != Short.MIN_VALUE && (y < h.min_y || y >= h.min_y + h.world_height))
                                    || (biome[i] & 255) >= h.biome_palette.length
                                    || (surface[i] & 65535) >= h.surface_palette.length)
                                throw new IOException("Invalid map cell " + i);
                        }
                    }
                    byte[] encoded = encode(page);
                    Page decoded = decode(encoded);
                    if (!Arrays.equals(page.height(), decoded.height()) || !Arrays.equals(page.biome(), decoded.biome())
                            || !Arrays.equals(page.surface(), decoded.surface()))
                        throw new IOException("Lossy page at " + x + "," + z);
                    writeChecked(out, encoded);
                }
            }
            Files.move(temp, output, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
        System.out.println("Verified " + cells * 3L + " values. Map bytes " + Files.size(output)
                + " including underground " + underground.length);
    }

    private static InputStream open(Path path) throws IOException {
        return new GZIPInputStream(new BufferedInputStream(Files.newInputStream(path)), 65536);
    }

    private static byte[] underground(Header h, Underground source) throws IOException {
        if (source.format_version != 1) throw new IOException("Unknown underground format");
        var palette = new LinkedHashMap<String, Integer>();
        var chunks = new LinkedHashMap<Long, List<Integer>>();
        for (Block block : source.blocks) {
            int[] p = block.pos;
            if (p.length != 3 || p[0] < 0 || p[0] >= h.width || p[2] < 0 || p[2] >= h.depth
                    || p[1] < h.min_y || p[1] >= h.min_y + h.world_height)
                throw new IOException("Underground position outside map " + Arrays.toString(p));
            int x = Math.addExact(h.origin[0], p[0]), z = Math.addExact(h.origin[1], p[2]);
            int state = palette.computeIfAbsent(block.block, ignored -> palette.size());
            if (state >= 4096) throw new IOException("Underground palette exceeds 12 bits");
            long key = ((x >> 4) & 0xffffffffL) | ((long) (z >> 4) << 32);
            int packed = (x & 15) | ((z & 15) << 4) | ((p[1] - h.min_y) << 8) | (state << 20);
            chunks.computeIfAbsent(key, ignored -> new ArrayList<>()).add(packed);
        }
        var bytes = new ByteArrayOutputStream();
        try (var out = new DataOutputStream(bytes)) {
            out.writeInt(palette.size());
            for (String state : palette.keySet()) out.writeUTF(state);
            out.writeInt(chunks.size());
            for (var entry : chunks.entrySet()) {
                out.writeLong(entry.getKey());
                out.writeInt(entry.getValue().size());
                for (int value : entry.getValue()) out.writeInt(value);
            }
        }
        byte[] plain = bytes.toByteArray();
        byte[] compressed = Zstd.compress(plain, 12);
        if (!Arrays.equals(plain, Zstd.decompress(compressed, plain.length)))
            throw new IOException("Underground round trip failed");
        System.out.println("Underground blocks " + source.blocks.size() + ", chunks " + chunks.size());
        return compressed;
    }
}
