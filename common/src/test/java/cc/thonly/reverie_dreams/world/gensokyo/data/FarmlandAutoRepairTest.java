package cc.thonly.reverie_dreams.world.gensokyo.data;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import java.io.DataInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/** Pure resource contract; the real registry/terrain compilation is exercised by FarmlandRecoveryGameTest. */
class FarmlandAutoRepairTest {
    @Test void bundledCompiledPlanMatchesCurrentMapAndAuthorSurvey() throws Exception {
        try (var mapStream = getClass().getResourceAsStream("/data/reverie_dreams/gensokyo/map.json");
             var planStream = getClass().getResourceAsStream("/datagen/human-farmland-plan.json.gz");
             var compiledStream = getClass().getResourceAsStream("/data/reverie_dreams/gensokyo/human_farmland.bin.gz")) {
            assertNotNull(mapStream);
            assertNotNull(planStream);
            assertNotNull(compiledStream);
            var map = JsonParser.parseReader(new InputStreamReader(mapStream, StandardCharsets.UTF_8)).getAsJsonObject();
            FarmlandPlan plan;
            try (var reader = new InputStreamReader(new GZIPInputStream(planStream), StandardCharsets.UTF_8)) {
                plan = FarmlandPlan.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader)).getOrThrow();
            }
            try (var input = new DataInputStream(new GZIPInputStream(compiledStream))) {
                assertEquals(0x52444632, input.readInt());
                assertEquals(map.get("map_version").getAsInt(), input.readInt());
                assertEquals(plan.seaLevel(), input.readInt());
                assertEquals(plan.terrainSha256(), input.readUTF());
                assertEquals(plan.origin().first(), input.readInt());
                assertEquals(plan.origin().second(), input.readInt());
                assertEquals(plan.size().first(), input.readInt());
                assertEquals(plan.size().second(), input.readInt());
                assertEquals(plan.runs().size(), input.readInt());
            }
        }
    }
}
