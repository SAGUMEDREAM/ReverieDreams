package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoOldHellTerrainTest.at;
import static org.junit.jupiter.api.Assertions.*;

class GensokyoPalaceGardensTest {
    @BeforeAll static void bootstrap() throws Exception { GensokyoOreGenerationTest.bootstrap(); }

    @Test void newBedsPoolAndPetLoggiaHaveDistinctWalkableGeometry() {
        var map = GensokyoOldHellTerrainTest.map(640);
        assertTrue(at(column(map,3920,7648),242).is(Blocks.SEA_LANTERN));
        assertTrue(at(column(map,3921,7648),240).is(Blocks.WATER));
        for (int x : new int[]{3885,3955}) {
            for (int z : new int[]{7640,7656}) {
                var bed = column(map,x,z);
                assertTrue(at(bed,240).is(Blocks.DIRT));
                assertTrue(at(bed,241).is(Blocks.ROSE_BUSH) && at(bed,242).is(Blocks.ROSE_BUSH));
            }
        }
        var shelter = column(map,3885,7793);
        assertTrue(at(shelter,240).is(Blocks.POLISHED_DIORITE));
        assertTrue(at(shelter,241).isAir() && at(shelter,242).isAir());
        assertTrue(at(shelter,243).is(Blocks.LANTERN) && at(shelter,244).is(Blocks.DEEPSLATE_TILES));
        assertTrue(at(column(map,3881,7791),243).is(Blocks.QUARTZ_PILLAR));
        for (int z=7793;z<=7802;z++) {
            var approach=column(map,3885,z);
            assertFalse(approach.isEmpty());
            assertTrue(at(approach,241).isAir() && at(approach,242).isAir());
        }
        for (int x : new int[]{3852,3860})
            assertTrue(at(column(map,x,7664),243).is(Blocks.LANTERN));
    }

    private static List<GensokyoOldHellTerrain.Span> column(GensokyoMapData map,int x,int z) {
        var spans = new ArrayList<GensokyoOldHellTerrain.Span>();
        GensokyoPalaceGardens.column(spans,map,x,z);
        return spans;
    }
}
