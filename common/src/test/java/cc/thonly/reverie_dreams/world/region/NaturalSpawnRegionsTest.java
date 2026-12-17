package cc.thonly.reverie_dreams.world.region;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.Identifier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntitySpawnReason;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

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
