package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoOldHellTerrainTest.at;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

    @Test void straightPromenadesHaveFullWidthAndNoClippedCorners() {
        var map=GensokyoOldHellTerrainTest.map(640);
        for (int u=-58;u<=58;u++) for (int v=-13;v<=23;v++) {
            int x=3920+u,z=7795+v;
            boolean edge=Math.abs(u)>=54 || v<=-9 || v>=19;
            boolean branch=u<=0 && Math.abs(v-7)<=1 || u>=0 && Math.abs(v+2)<=1
                    || Math.abs(u+35)<=1 && v>=2 && v<=7;
            String point=x+","+z;
            assertEquals(edge || branch || GensokyoPalaceGardens.southApproach(x,z),
                    GensokyoPalaceGardens.walkway(x,z),point);
            if (!edge && !branch) continue;
            var spans=GensokyoOldHellTerrain.column(map,x,z);
            for (int y=237;y<=240;y++) assertTrue(at(spans,y).isSolidRender(),point);
            for (int y=241;y<=243;y++) assertTrue(at(spans,y).isAir(),point);
        }
        for (int x : new int[]{3885,3955}) {
            for (int dx=-12;dx<=12;dx++) for (int dz=-2;dz<=2;dz++) {
                var spans=column(map,x+dx,7810+dz);
                assertEquals(Math.abs(dx)<12 && Math.abs(dz)<2,at(spans,240).is(Blocks.WATER));
                assertTrue(at(spans,239).is(Blocks.SMOOTH_QUARTZ));
            }
        }
        for (int u=-12;u<=12;u++) for (int v=-9;v<=9;v++)
            assertEquals(Math.abs(u)>9 || Math.abs(v)>6,GensokyoPalaceGardens.walkway(3920+u,7648+v));
    }

    private static List<GensokyoOldHellTerrain.Span> column(GensokyoMapData map,int x,int z) {
        var spans = new ArrayList<GensokyoOldHellTerrain.Span>();
        GensokyoPalaceGardens.column(spans,map,x,z);
        return spans;
    }
}
