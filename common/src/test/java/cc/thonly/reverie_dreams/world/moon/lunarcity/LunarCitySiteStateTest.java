package cc.thonly.reverie_dreams.world.moon.lunarcity;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import cc.thonly.reverie_dreams.world.moon.compat.MoonSaveUpgrade;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

class LunarCitySiteStateTest {
    @TempDir Path world;
    private final LunarCoast site = new LunarCoast(91827, -1296, 560, 1, new int[0], new int[0]);

    private final LunarCoast alternate = new LunarCoast(site.seed(), 8000, 8000, 0, new int[0], new int[0]);

    private LunarCoast reserve(LunarCoast... sites) throws IOException {
        return LunarCitySiteState.reserve(world, site.seed(), Arrays.stream(sites));
    }

    @Test
    void existingChunksMoveTheReservationWithoutChangingExistingTerrain() throws IOException {
        Path region = addExistingChunk(site.x(), site.z());
        byte[] before = Files.readAllBytes(region);
        assertSame(alternate, reserve(site, alternate));
        assertArrayEquals(before, Files.readAllBytes(region));
        Files.delete(region);
        addExistingChunk(alternate.x(), alternate.z());
        assertSame(alternate, reserve(site, alternate));
    }

    @Test
    void savedBlockedDecisionCanMoveButCannotEnableThePreviouslyBlockedSite() throws IOException {
        Path file = world.resolve("data/reverie_dreams/lunar_city_v1.site");
        Files.createDirectories(file.getParent());
        Files.writeString(file, "91827 -1296 560 1 blocked-existing-chunks");
        assertNull(reserve(site));
        assertSame(alternate, reserve(site, alternate));
        assertEquals("91827 8000 8000 0 v5 enabled", Files.readString(file));
        assertSame(alternate, reserve(site, alternate));
    }

    @ParameterizedTest
    @ValueSource(ints = {3, 4})
    void existingCitiesKeepTheirOriginalLayouts(int layout) throws IOException {
        Path file = world.resolve("data/reverie_dreams/lunar_city_v1.site");
        Files.createDirectories(file.getParent());
        String original = "91827 -1296 560 1 v" + layout + " enabled";
        Files.writeString(file, original);
        addExistingChunk(site.x(), site.z());
        var reserved = reserve(alternate, site);
        assertEquals(layout, reserved.layoutVersion());
        assertEquals(site.x(), reserved.x());
        assertEquals(original, Files.readString(file));
    }

    @Test
    void existingCityKeepsItsLayoutAcrossRestartAndExpansion() throws IOException {
        Path file = world.resolve("data/reverie_dreams/lunar_city_v1.site");
        Files.createDirectories(file.getParent());
        String original = "91827 -1296 560 1 enabled";
        Files.writeString(file, original);
        Path region = addExistingChunk(site.x(), site.z());
        byte[] before = Files.readAllBytes(region);
        var reserved = reserve(alternate, site);
        assertEquals(2, reserved.layoutVersion());
        assertEquals(site.x(), reserved.x());
        assertEquals(site.z(), reserved.z());
        assertEquals(original, Files.readString(file));
        assertArrayEquals(before, Files.readAllBytes(region));
    }

    @Test
    void enabledSiteSurvivesItsOwnChunksAndDoesNotMoveIfMissingFromCandidates() throws IOException {
        assertSame(site, reserve(site, alternate));
        addExistingChunk(site.x(), site.z());
        assertSame(site, reserve(site, alternate));
        assertNull(reserve(alternate));
    }

    private Path addExistingChunk(int x, int z) throws IOException {
        Path dir =
                Files.createDirectories(world.resolve(MoonSaveUpgrade.DIMENSION).resolve("region"));
        int cx = x >> 4, cz = z >> 4;
        Path file = dir.resolve("r." + (cx >> 5) + "." + (cz >> 5) + ".mca");
        ByteBuffer header = ByteBuffer.allocate(12288);
        header.putInt(4 * ((cx & 31) + (cz & 31) * 32), 513);
        Files.write(file, header.array());
        return file;
    }
}
