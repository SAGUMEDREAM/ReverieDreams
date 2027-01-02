package cc.thonly.reverie_dreams.world.gensokyo.data;

import com.google.gson.JsonParser;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoPageCodec.CELLS;
import static cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoPageCodec.MAGIC;
import static cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoPageCodec.Page;
import static cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoPageCodec.SIDE;
import static cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoPageCodec.checksum;
import static cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoPageCodec.decode;
import static cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoPageCodec.encode;
import static cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoPageCodec.writeChecked;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GensokyoPageStoreTest {
    @Test void mixedPalettesAndFullShortRange() throws IOException {
        var page = new Page();
        var random = new Random(1223);
        for (int i = 0; i < CELLS; i++) {
            page.height()[i] = (short) random.nextInt();
            page.biome()[i] = (byte) random.nextInt(7);
            page.surface()[i] = (short) random.nextInt(65536);
        }
        page.height()[0] = Short.MIN_VALUE;
        page.height()[1] = Short.MAX_VALUE;
        Page copy = decode(encode(page));
        assertArrayEquals(page.height(), copy.height());
        assertArrayEquals(page.biome(), copy.biome());
        assertArrayEquals(page.surface(), copy.surface());
        Arrays.fill(page.surface(), (short) 65535);
        assertArrayEquals(page.surface(), decode(encode(page)).surface());
    }

    private byte[] fixture() throws IOException {
        var bytes = new ByteArrayOutputStream();
        var out = new DataOutputStream(bytes);
        out.writeInt(MAGIC);
        out.writeInt(42);
        out.writeInt(257);
        out.writeInt(257);
        writeChecked(out, new byte[]{1});
        for (int i = 0; i < 4; i++) {
            var page = new Page();
            page.height()[0] = (short) (i + 1);
            page.height()[CELLS - 1] = -123;
            page.biome()[0] = (byte) 255;
            page.surface()[0] = (short) 65535;
            writeChecked(out, encode(page));
        }
        return bytes.toByteArray();
    }

    @Test void partialEdgePagesAndLegacyExports() throws IOException {
        var store = GensokyoPageStore.read(new ByteArrayInputStream(fixture()), 42, 257, 257).store();
        assertEquals(0, store.residentPages());
        var heights = new GensokyoMapLayer(store, 257, 0);
        assertEquals(-123, heights.get(255, 255));
        assertEquals(1, store.residentPages());
        assertEquals(2, heights.get(256, 0));
        assertEquals(3, heights.get(0, 256));
        assertEquals(4, heights.shorts()[257 * 257 - 1]);
        assertEquals(255, new GensokyoMapLayer(store, 257, 1).octets()[256] & 255);
        assertEquals(65535, store.get(2, 256, 256));
        assertEquals(4, store.residentPages());
        var cursor = new GensokyoMapLayer.Columns(heights, new GensokyoMapLayer(store, 257, 1),
                new GensokyoMapLayer(store, 257, 2), -40, 2, 257);
        assertEquals(new GensokyoMapLayer.Cell(4, 255, 65535), cursor.at(216, 258));
        assertEquals(1, cursor.at(-40, 2).height());
        assertEquals(-123, cursor.at(215, 257).height());
        assertEquals(Short.MIN_VALUE, cursor.at(217, 2).height());
    }

    @Test void failsClosedForStaleTruncatedOrCorruptPages() throws IOException {
        byte[] source = fixture();
        assertThrows(IOException.class, () -> GensokyoPageStore.read(new ByteArrayInputStream(source), 41, 257, 257));
        assertThrows(IOException.class, () -> GensokyoPageStore.read(new ByteArrayInputStream(source, 0, source.length - 1), 42, 257, 257));
        source[source.length - 1] ^= 1;
        assertThrows(IOException.class, () -> GensokyoPageStore.read(new ByteArrayInputStream(source), 42, 257, 257));
    }

    @Test void packagedPagesSurviveConcurrentEviction() throws Exception {
        String path = "/data/reverie_dreams/gensokyo/";
        try (var metadata = getClass().getResourceAsStream(path + "map.json");
             var input = getClass().getResourceAsStream(path + "map.pages");
             var workers = Executors.newFixedThreadPool(8)) {
            assertNotNull(input);
            var header = metadata.readAllBytes();
            var json = JsonParser.parseString(new String(header, StandardCharsets.UTF_8)).getAsJsonObject();
            int w = json.get("width").getAsInt(), h = json.get("depth").getAsInt();
            var store = GensokyoPageStore.read(input, checksum(header), w, h).store();
            assertEquals(0, store.residentPages());
            int count = GensokyoPageStore.CAPACITY + 24;
            int[] expected = new int[count];
            for (int i = 0; i < count; i++) expected[i] = sample(store, i, w);
            var jobs = new ArrayList<Future<?>>();
            for (int t = 0; t < 8; t++) jobs.add(workers.submit(() -> {
                for (int i = 0; i < count; i++) assertEquals(expected[i], sample(store, i, w));
            }));
            for (var job : jobs) job.get(60, TimeUnit.SECONDS);
            assertEquals(GensokyoPageStore.CAPACITY, store.residentPages());
        }
    }

    @Test void backgroundPagesAndMemoryPressureAreBounded() throws Exception {
        String path = "/data/reverie_dreams/gensokyo/";
        try (var metadata = getClass().getResourceAsStream(path + "map.json");
             var input = getClass().getResourceAsStream(path + "map.pages")) {
            byte[] header = metadata.readAllBytes();
            var json = JsonParser.parseString(new String(header, StandardCharsets.UTF_8)).getAsJsonObject();
            int w = json.get("width").getAsInt(), h = json.get("depth").getAsInt();
            var store = GensokyoPageStore.read(input, checksum(header), w, h).store();
            store.prefetch(-1, 0);
            assertEquals(0, store.residentPages());
            store.prefetch(0, 0);
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
            while (store.residentPages() == 0 && System.nanoTime() < deadline) Thread.sleep(5);
            assertEquals(1, store.residentPages());
            int first = sample(store, 0, w);
            try (var lod = Executors.newSingleThreadExecutor(GensokyoLodWorker::new)) {
                lod.submit(() -> {
                    for (int i = 1; i <= 32; i++) sample(store, i, w);
                }).get(30, TimeUnit.SECONDS);
            }
            assertEquals(16, store.distantPages());
            assertEquals(17, store.residentPages());
            assertEquals(first, sample(store, 0, w));
            sample(store, 32, w); // promote from distant
            assertEquals(15, store.distantPages());
            for (int i = 33; i < 120; i++) sample(store, i, w);
            assertEquals(80, store.residentPages());
            store.adjustBudget(1, 1024L << 20);
            assertEquals(40, store.residentPages());
            assertEquals(8, store.distantPages());
            store.adjustBudget(512L << 20, 1024L << 20);
            for (int i = 120; i < 170; i++) sample(store, i, w);
            assertEquals(80, store.residentPages());
        }
    }

    private int sample(GensokyoPageStore store, int i, int width) {
        int x = i * SIDE % width, z = (i * SIDE / width) * SIDE;
        return 31 * (31 * store.get(0, x, z) + store.get(1, x, z)) + store.get(2, x, z);
    }

    @Test void oldCacheRetirementRespectsLocksAndUnknownFiles(@TempDir Path root) throws IOException {
        var id = Identifier.parse("test:map");
        var dir = Files.createDirectories(GensokyoMapDiskCache.mapDirectory(root, id));
        for (String name : List.of("source.stamp", "heightmap.bin", "biomes.bin", "surfaces.bin", "keep"))
            Files.createFile(dir.resolve(name));
        try (var channel = FileChannel.open(dir.resolve("cache.lock"), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
             var lock = channel.lock()) {
            GensokyoMapDiskCache.retireShared(root, id);
            assertTrue(Files.exists(dir.resolve("heightmap.bin")));
        }
        GensokyoMapDiskCache.retireShared(root, id);
        assertTrue(Files.exists(dir.resolve("keep")));
        for (String name : List.of("source.stamp", "heightmap.bin", "biomes.bin", "surfaces.bin"))
            assertFalse(Files.exists(dir.resolve(name)));
    }
}
