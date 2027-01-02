package cc.thonly.reverie_dreams.world.moon.field;

import cc.thonly.reverie_dreams.world.moon.lunarcity.LunarCoast;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LunarFieldTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void aThreeWaySiteChoiceStillAllowsAllThreeTreeVariants() {
        var random = new WorldgenRandom(new LegacyRandomSource(0));
        var grid = LunarSpread.REMNANTS.placement;
        var variants = new HashSet<Integer>();
        for (int x = -6; x <= 6; x++) {
            for (int z = -6; z <= 6; z++) {
                ChunkPos candidate = grid.getPotentialStructureChunk(1, x * grid.spacing(), z * grid.spacing());
                random.setLargeFeatureSeed(1, candidate.x(), candidate.z());
                if (random.nextInt(3) != 0) continue;
                random.setLargeFeatureSeed(1, candidate.x(), candidate.z());
                variants.add(LunarFieldStructure.templateRandom(random, 3).nextInt(3));
            }
        }
        assertEquals(Set.of(0, 1, 2), variants);
    }

    @Test
    void stationGridKeepsTheOriginalCapitalSurvey() {
        var grid = LunarSpread.STATIONS.placement;
        assertEquals("reverie_dreams:moon_structures", LunarSpread.STATIONS.key.identifier().toString());
        assertEquals(50, grid.spacing());
        assertEquals(40, grid.separation());
        var previous = new RandomSpreadStructurePlacement(50, 40, RandomSpreadType.LINEAR, 123456789);
        for (long seed : new long[]{1, -74123, 314159}) {
            var expected = LunarCoast.select(seed, previous);
            var actual = LunarCoast.select(seed, grid);
            assertNotNull(expected);
            assertNotNull(actual);
            assertEquals(expected.x(), actual.x());
            assertEquals(expected.z(), actual.z());
            assertEquals(expected.turns(), actual.turns());
            assertArrayEquals(expected.ruinX(), actual.ruinX());
            assertArrayEquals(expected.ruinZ(), actual.ruinZ());
        }
    }

    @Test
    void overlapIncludesBoundaryAndFindsCandidatesAcrossNegativeGridLines() {
        for (var group : LunarSpread.values()) {
            var grid = group.placement;
            long seed = -108921L;
            int step = grid.spacing();
            for (int x = -3; x <= 2; x++) {
                for (int z = -3; z <= 2; z++) {
                    ChunkPos candidate = grid.getPotentialStructureChunk(seed, x * step, z * step);
                    for (int dx : new int[]{-3, 0, 3}) {
                        for (int dz : new int[]{-3, 0, 3}) {
                            ChunkPos probe = new ChunkPos(candidate.x() + dx, candidate.z() + dz);
                            assertTrue(LunarSpread.overlaps(grid, seed, probe, 3), group + " " + probe);
                            if (dx != 0 || dz != 0) {
                                assertFalse(LunarSpread.overlaps(grid, seed, probe, 2), group + " " + probe);
                            }
                        }
                    }
                }
            }
        }
    }

    @Test
    void allFieldTemplatesKeepTheSurveyAndLootContracts() throws IOException {
        var ids = new HashSet<Identifier>();
        var signals = new HashSet<String>();
        var rewards = new HashSet<String>();
        for (var site : LunarSite.values()) {
            if (site == LunarSite.PATIO || site == LunarSite.SIGNAL) continue;
            for (var id : site.templates()) {
                assertTrue(ids.add(id), id.toString());
                var cells = read(id, site.floor, rewards);
                if (site.signal != null) {
                    assertTrue(signals.add(site.signal), site.signal);
                    var station = LunarSurvey.STATIONS.stream().filter(s -> s.site() == site).findFirst().orElseThrow();
                    assertEquals(BuiltInRegistries.BLOCK.getKey(station.terminal()).toString(),
                            cells.get(station.position()), id + " at " + station.position());
                }
                if (site == LunarSite.GARRISON) {
                    for (var feet : Set.of(new BlockPos(26, 1, 8), new BlockPos(32, 1, 8),
                            new BlockPos(13, 1, 32), new BlockPos(29, 1, 46))) {
                        assertClear(cells, feet);
                    }
                }
                if (site == LunarSite.POST) assertClear(cells, new BlockPos(6, 1, 4));
                if (site == LunarSite.LOST) {
                    assertEquals(4L, cells.values().stream().filter("minecraft:trial_spawner"::equals).count());
                }
            }
        }
        assertEquals(10, signals.size());
        assertEquals(signals.size(), LunarSurvey.STATIONS.size());
        assertTrue(ids.add(LunarSite.HARBOR));
        var harbor = read(LunarSite.HARBOR, 0, rewards);
        assertEquals("minecraft:lectern", harbor.get(new BlockPos(6, 1, 5)));
        assertEquals(17, ids.size());
        assertEquals(Set.of("armory", "supply", "salvage", "excavation", "vault", "abyss", "purification",
                "containment", "research", "stores"), rewards);
    }

    private static void assertClear(Map<BlockPos, String> cells, BlockPos feet) {
        assertNotNull(cells.get(feet.below()), feet.toString());
        assertNotEquals("minecraft:air", cells.get(feet.below()), feet.toString());
        for (int dy = 0; dy < 3; dy++) {
            assertEquals("minecraft:air", cells.getOrDefault(feet.above(dy), "minecraft:air"), feet.toString());
        }
    }

    private static Map<BlockPos, String> read(Identifier id, int floor, Set<String> rewards) throws IOException {
        String resource = "/data/" + id.getNamespace() + "/structure/" + id.getPath() + ".nbt";
        CompoundTag nbt;
        try (var stream = LunarFieldTest.class.getResourceAsStream(resource)) {
            assertNotNull(stream, resource);
            nbt = NbtIo.readCompressed(stream, NbtAccounter.unlimitedHeap());
        }
        var size = nbt.getListOrEmpty("size");
        int width = size.getIntOr(0, 0), height = size.getIntOr(1, 0), depth = size.getIntOr(2, 0);
        assertTrue(floor >= 0 && floor + 2 < height, resource);
        var palette = nbt.getListOrEmpty("palette").compoundStream().map(p -> p.getStringOr("Name", "")).toList();
        var cells = new HashMap<BlockPos, String>();
        String prefix = "reverie_dreams:chest/lunar_field/";
        boolean hasCache = false;
        for (var block : nbt.getListOrEmpty("blocks").compoundStream().toList()) {
            var p = block.getListOrEmpty("pos");
            int x = p.getIntOr(0, -1), y = p.getIntOr(1, -1), z = p.getIntOr(2, -1);
            assertTrue(x >= 0 && x < width && y >= 0 && y < height && z >= 0 && z < depth, resource);
            String name = palette.get(block.getIntOr("state", -1));
            assertNull(cells.put(new BlockPos(x, y, z), name), resource);
            var data = block.getCompoundOrEmpty("nbt");
            String loot = data.getStringOr("LootTable", "");
            if (name.equals("minecraft:barrel") || name.equals("minecraft:chest") || name.equals("minecraft:trapped_chest")) {
                assertTrue(!loot.isEmpty() || !data.getListOrEmpty("Items").isEmpty(),
                        id + " empty container at " + x + ", " + y + ", " + z);
                if (!loot.isEmpty() && !loot.equals(prefix + "stores")) hasCache = true;
            }
            if (loot.isEmpty()) continue;
            var key = Identifier.parse(loot);
            String path = "/data/" + key.getNamespace() + "/loot_table/" + key.getPath() + ".json";
            assertNotNull(LunarFieldTest.class.getResource(path), id + " references missing " + path);
            if (loot.startsWith(prefix)) rewards.add(loot.substring(prefix.length()));
        }
        assertTrue(hasCache, id + " has no exploration reward");
        var threshold = new BlockPos(width / 2, floor, 0);
        assertNotNull(cells.get(threshold), resource);
        assertNotEquals("minecraft:air", cells.get(threshold), resource);
        return cells;
    }
}
