package cc.thonly.reverie_dreams.world.region;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.Identifier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.BitSet;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NaturalSpawnRegionsTest {
    @Test
    void regionCodecRoundTripsLegacyDefaultsAndRejectsDuplicateIds() {
        var source = JsonParser.parseString("""
                {"regions":[{"id":"garden","dimension":"test:one",
                  "vertices":[[0.5,0],[10,0],[10,10.25]]}]}
                """).getAsJsonObject();
        var config = SpawnRegionConfig.CODEC.parse(JsonOps.INSTANCE, source).getOrThrow();
        assertEquals(1024, config.gensokyoSeaLevel());
        assertEquals(Integer.MIN_VALUE, config.regions().getFirst().minY());
        assertEquals(new SpawnRegionConfig.Vertex(10.0, 10.25), config.regions().getFirst().vertices().getLast());
        var encoded = SpawnRegionConfig.CODEC.encodeStart(JsonOps.INSTANCE, config).getOrThrow();
        assertEquals(source, encoded);
        assertEquals(config, SpawnRegionConfig.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow());
        var entries = source.getAsJsonArray("regions");
        entries.add(entries.get(0).deepCopy());
        var duplicate = SpawnRegionConfig.CODEC.parse(JsonOps.INSTANCE, source);
        assertTrue(duplicate.error().orElseThrow().message().contains("Duplicate region id: garden"));
    }

    @Test void castleShadowOnlyCoversGroundUnderOccupiedCastleColumns() {
        var castle = new BoundingBox(9949, 844, 7124, 10274, 1079, 7467);
        assertTrue(NaturalSpawnRegions.castleShadowSurface(castle, 708, 709, 1000));
        assertTrue(NaturalSpawnRegions.castleShadowSurface(castle, 708, 711, 844));
        assertTrue(NaturalSpawnRegions.castleShadowSurface(castle, 708, 709, 1079));
        // A gap in the castle, a tree, or an unrelated roof above the castle.
        for (int top : new int[]{708, 720, 843, 1080})
            assertFalse(NaturalSpawnRegions.castleShadowSurface(castle, 708, 709, top));
        // Underground, ground block, raised platforms and the castle itself.
        for (int feet : new int[]{690, 708, 712, 844, 957, 1001})
            assertFalse(NaturalSpawnRegions.castleShadowSurface(castle, 708, feet, 1020));
        assertFalse(NaturalSpawnRegions.castleShadowSurface(castle, 843, 844, 1020));
    }

    @Test void undergroundDensityTargetsOnlyVanillaNaturalMonstersInGensokyo() {
        var gensokyo=Identifier.parse("reverie_dreams:gensokyo");
        var zombie=Identifier.parse("minecraft:zombie");
        assertTrue(NaturalSpawnRegions.undergroundCandidate(gensokyo,zombie,MobCategory.MONSTER,EntitySpawnReason.NATURAL));
        assertTrue(NaturalSpawnRegions.undergroundCandidate(gensokyo,zombie,MobCategory.MONSTER,EntitySpawnReason.CHUNK_GENERATION));
        assertFalse(NaturalSpawnRegions.undergroundCandidate(gensokyo,Identifier.parse("reverie_dreams:unique_creature"),MobCategory.MONSTER,EntitySpawnReason.NATURAL));
        assertFalse(NaturalSpawnRegions.undergroundCandidate(gensokyo,Identifier.parse("minecraft:cow"),MobCategory.CREATURE,EntitySpawnReason.NATURAL));
        assertFalse(NaturalSpawnRegions.undergroundCandidate(Identifier.parse("minecraft:overworld"),zombie,MobCategory.MONSTER,EntitySpawnReason.NATURAL));
        for(var reason:EntitySpawnReason.values())
            if(reason!=EntitySpawnReason.NATURAL&&reason!=EntitySpawnReason.CHUNK_GENERATION)
                assertFalse(NaturalSpawnRegions.undergroundCandidate(gensokyo,zombie,MobCategory.MONSTER,reason),reason.toString());
    }

    @Test void loweringTranslatesFiniteGensokyoBandsWithoutRewritingCustomSource() {
        var source=JsonParser.parseString("{\"default_revision\":1,\"regions\":[{\"id\":\"custom\",\"dimension\":\"reverie_dreams:gensokyo\",\"vertices\":[[0,0],[10,0],[10,10]],\"min_y\":1030,\"max_y\":1100},{\"id\":\"other\",\"dimension\":\"minecraft:overworld\",\"vertices\":[[0,0],[10,0],[10,10]],\"min_y\":20,\"max_y\":40}]}").getAsJsonObject();
        var original=source.deepCopy();var adjusted=NaturalSpawnRegions.heightsIn(source,640);
        assertEquals(646,adjusted.getAsJsonArray("regions").get(0).getAsJsonObject().get("min_y").getAsInt());
        assertEquals(716,adjusted.getAsJsonArray("regions").get(0).getAsJsonObject().get("max_y").getAsInt());
        assertEquals(original,source);
        assertEquals(source.getAsJsonArray("regions").get(1),adjusted.getAsJsonArray("regions").get(1));
        assertEquals(adjusted,NaturalSpawnRegions.heightsIn(adjusted,640));
        assertEquals(original.getAsJsonArray("regions"),NaturalSpawnRegions.heightsIn(adjusted,1024).getAsJsonArray("regions"));
    }
    private static final String TREEHOUSE = """
        {"regions":[{"id":"three_fairies_new_house","dimension":"test:one",
          "vertices":[[0,0],[10,0],[10,10],[0,10]],"buffer":2,
          "min_y":100,"max_y":120,"vanilla_monsters_only":true}]}
        """;

    @Test void treehouseFiltersTypeHeightDimensionAndBufferedBoundary() {
        var region = NaturalSpawnRegions.parse(JsonParser.parseString(TREEHOUSE).getAsJsonObject()).getFirst();
        var dimension = Identifier.parse("test:one");
        assertFalse(region.matches(dimension, new BlockPos(5,110,5), Identifier.parse("minecraft:cow"), MobCategory.CREATURE));
        assertTrue(region.matches(dimension, new BlockPos(12,100,5), Identifier.parse("minecraft:creeper"), MobCategory.MONSTER));
        assertTrue(region.matches(dimension, new BlockPos(5,120,5), Identifier.parse("minecraft:creeper"), MobCategory.MONSTER));
        assertFalse(region.matches(dimension, new BlockPos(13,110,5), Identifier.parse("minecraft:creeper"), MobCategory.MONSTER));
        assertFalse(region.matches(dimension, new BlockPos(5,99,5), Identifier.parse("minecraft:creeper"), MobCategory.MONSTER));
        assertFalse(region.matches(dimension, new BlockPos(5,121,5), Identifier.parse("minecraft:creeper"), MobCategory.MONSTER));
        assertFalse(region.matches(dimension, new BlockPos(5,110,5), Identifier.parse("reverie_dreams:ghost"), MobCategory.MONSTER));
        assertFalse(region.matches(Identifier.parse("test:two"), new BlockPos(5,110,5), Identifier.parse("minecraft:creeper"), MobCategory.MONSTER));
    }

    @Test void oldConfigurationReceivesOnlyMissingTreehouseOnce() {
        var config = JsonParser.parseString("""
            {"custom":42,"regions":[{"id":"custom","dimension":"test:one",
              "vertices":[[0,0],[1,0],[1,1],[0,1]]}]}
            """).getAsJsonObject();
        var original = config.getAsJsonArray("regions").get(0).deepCopy();
        var defaults = JsonParser.parseString(TREEHOUSE).getAsJsonObject();
        assertTrue(NaturalSpawnRegions.upgradeDefaults(config, defaults));
        assertEquals(original, config.getAsJsonArray("regions").get(0));
        assertEquals(42, config.get("custom").getAsInt());
        assertEquals(2, config.getAsJsonArray("regions").size());
        assertEquals(2, NaturalSpawnRegions.parse(config).size());
        assertFalse(NaturalSpawnRegions.upgradeDefaults(config, defaults));
        // A user can subsequently remove the default region; migrations do not recreate it.
        config.getAsJsonArray("regions").remove(1);
        assertFalse(NaturalSpawnRegions.upgradeDefaults(config, defaults));
        var override = defaults.deepCopy();
        override.getAsJsonArray("regions").get(0).getAsJsonObject().addProperty("buffer", 50);
        assertTrue(NaturalSpawnRegions.upgradeDefaults(override, defaults));
        assertEquals(1, override.getAsJsonArray("regions").size());
        assertEquals(50, override.getAsJsonArray("regions").get(0).getAsJsonObject().get("buffer").getAsInt());
    }

    @Test void revisionOneRetainsOverridesAndRemovalsAndTranslatesNewBuildingHeight() {
        var config = JsonParser.parseString("""
                {"default_revision":1,"regions":[{"id":"aki_sisters_residence","dimension":"test:one",
                  "vertices":[[0,0],[1,0],[1,1]],"buffer":8}]}
                """).getAsJsonObject();
        var original = config.deepCopy();
        var defaults = JsonParser.parseString("""
                {"default_revision":2,"gensokyo_sea_level":640,"regions":[
                  {"id":"human_village","dimension":"test:one","vertices":[[0,0],[1,0],[1,1]]},
                  {"id":"three_fairies_new_house","dimension":"test:one","vertices":[[0,0],[1,0],[1,1]]},
                  {"id":"aki_sisters_residence","dimension":"test:one","vertices":[[0,0],[1,0],[1,1]]},
                  {"id":"myouren_temple","dimension":"reverie_dreams:gensokyo",
                   "vertices":[[0,0],[1,0],[1,1]],"min_y":663,"max_y":736}]}
                """).getAsJsonObject();
        assertTrue(NaturalSpawnRegions.upgradeDefaults(config, defaults));
        assertFalse(NaturalSpawnRegions.upgradeDefaults(config, defaults));
        var regions = config.getAsJsonArray("regions");
        assertEquals(2, regions.size());
        assertEquals(original.getAsJsonArray("regions").get(0), regions.get(0));
        assertEquals(1047, regions.get(1).getAsJsonObject().get("min_y").getAsInt());
        var temple = NaturalSpawnRegions.parse(NaturalSpawnRegions.heightsIn(config, 640)).getLast();
        assertEquals(663, temple.minY());
        assertEquals(736, temple.maxY());
    }

    @Test void interiorMaskSurvivesCodecAndHeightTranslationWithoutProtectingAdjacentCells() {
        var bits = new BitSet();
        bits.set(2 * 12 + 4 + 3);
        var volume = new SpawnVolume(-5, 10, 4, 3, bits);
        bits.clear();
        var encoded = SpawnVolume.CODEC.encodeStart(JsonOps.INSTANCE, volume).getOrThrow();
        var decoded = SpawnVolume.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow();
        assertTrue(decoded.contains(new BlockPos(-2, 102, 11), 100));
        assertTrue(decoded.contains(new BlockPos(-2, 62, 11), 60));
        assertFalse(decoded.contains(new BlockPos(-2, 61, 11), 60));
        assertFalse(decoded.contains(new BlockPos(-3, 62, 11), 60));
        assertFalse(decoded.contains(new BlockPos(-6, 62, 12), 60));
        encoded.getAsJsonObject().addProperty("gzip_bits", "malformed");
        assertTrue(SpawnVolume.CODEC.parse(JsonOps.INSTANCE, encoded).error().isPresent());
    }

    @Test void generatedHomesIncludeAtticButDoNotChangeTheMansion() throws IOException {
        try (var input = getClass().getResourceAsStream("/data/reverie_dreams/regions.json")) {
            assertNotNull(input);
            var defaults = JsonParser.parseString(new String(input.readAllBytes(), StandardCharsets.UTF_8));
            var regions = NaturalSpawnRegions.parse(defaults.getAsJsonObject());
            var home = regions.stream().filter(r -> r.id().equals("aki_sisters_residence")).findFirst().orElseThrow();
            var level = Identifier.parse("reverie_dreams:gensokyo");
            var zombie = Identifier.parse("minecraft:zombie");
            int x = 5879, z = 5630; // Covered air above a solid floor in the upper roof.
            assertTrue(home.matches(level, new BlockPos(x, 735, z), zombie, MobCategory.MONSTER));
            assertTrue(home.matches(level, new BlockPos(x, 742, z), Identifier.parse("test:hostile"), MobCategory.MONSTER));
            assertFalse(home.matches(level, new BlockPos(x, 743, z), zombie, MobCategory.MONSTER));
            assertFalse(home.matches(level, new BlockPos(x, 711, z), zombie, MobCategory.MONSTER));
            assertFalse(home.matches(level, new BlockPos(5863, 735, z), zombie, MobCategory.MONSTER));
            assertFalse(regions.stream().anyMatch(r -> r.id().equals("scarlet_devil_mansion")));
            assertFalse(NaturalSpawnRegions.contains(regions, level, 4540, 7398));
        }
    }

    @Test void jsonRegionsOverlapAndMatchTheirDimension() {
        var regions=NaturalSpawnRegions.parse(JsonParser.parseString("""
            {"regions":[
              {"id":"a","dimension":"test:one","vertices":[[-10,-10],[5,-10],[5,5],[-10,5]]},
              {"id":"b","dimension":"test:one","vertices":[[0,0],[10,0],[10,10],[0,10]]},
              {"id":"c","dimension":"test:two","vertices":[[20,20],[30,20],[30,30],[20,30]]}
            ]}
            """).getAsJsonObject());
        assertTrue(NaturalSpawnRegions.contains(regions,Identifier.parse("test:one"),2,2));
        assertTrue(NaturalSpawnRegions.contains(regions,Identifier.parse("test:one"),-8,-8));
        assertTrue(NaturalSpawnRegions.contains(regions,Identifier.parse("test:one"),10,10));
        assertFalse(NaturalSpawnRegions.contains(regions,Identifier.parse("test:two"),2,2));
        assertTrue(NaturalSpawnRegions.contains(regions,Identifier.parse("test:two"),25,25));
    }
}
