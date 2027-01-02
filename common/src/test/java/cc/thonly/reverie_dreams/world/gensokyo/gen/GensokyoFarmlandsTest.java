package cc.thonly.reverie_dreams.world.gensokyo.gen;

import org.junit.jupiter.api.Test;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GensokyoFarmlandsTest {
    @Test void fallowProvenancePreservesSeededAllocationButOrdinaryGrassDoesNotCount() {
        int[] before = new int[101], after = new int[101];
        for (int p = 1; p < before.length; p++) {
            before[p] = 20 + p;
            int kind = switch (p % 3) {
                case 0 -> 5;
                case 1 -> 6;
                default -> 1;
            };
            if (GensokyoFarmlands.allocationColumn(kind, p)) after[p] += 20 + p;
        }
        assertFalse(GensokyoFarmlands.allocationColumn(5, 0));
        assertFalse(GensokyoFarmlands.allocationColumn(6, 0));
        assertFalse(GensokyoFarmlands.allocationColumn(4, 12));
        assertFalse(GensokyoFarmlands.allocationColumn(2, 0));
        assertFalse(GensokyoFarmlands.allocationColumn(3, 0));
        assertArrayEquals(before, after);
        for (long seed : new long[]{0,1,42,12345,Long.MIN_VALUE,Long.MAX_VALUE})
            assertArrayEquals(GensokyoFarmlands.categories(seed, before), GensokyoFarmlands.categories(seed, after));
    }

    @Test void workAreaIndexCoversEveryCropIncludingThinEdgesWithoutCopyingEveryBlock() {
        var index = new GensokyoFarmlands.WorkAreas(-20, 37, 41);
        var crops = new ArrayList<BlockPos>();
        for (int z = 37; z < 86; z++) for (int x = -20; x < 21; x++) {
            // Irregular parcel with a one-block-wide extension.
            if (x > 4 && z > 45) continue;
            crops.add(new BlockPos(x, 64, z));
            index.add(4095, x, 64, z);
        }
        index.add(1, -20, 65, 37); // same tile, different parcel must not be collapsed.
        var built = index.build();
        var areas = built.get(4095);
        assertTrue(areas.size() < crops.size() / 8);
        assertTrue(crops.containsAll(areas), "each patrol target must be a real crop position");
        for (var crop : crops) assertTrue(areas.stream().anyMatch(area ->
                Math.abs(area.getX() - crop.getX()) <= 7 && Math.abs(area.getZ() - crop.getZ()) <= 7));
        assertEquals(List.of(new BlockPos(-20, 65, 37)), built.get(1));
        assertThrows(UnsupportedOperationException.class, () -> areas.add(BlockPos.ZERO));
        assertThrows(UnsupportedOperationException.class, () -> built.clear());
    }

    @Test void areaTargetsUseWholeFieldsAndWorldSeed() {
        int[] areas=new int[101];Arrays.fill(areas,1,101,100);
        int[] a=GensokyoFarmlands.categories(1,areas),b=GensokyoFarmlands.categories(42,areas);
        assertArrayEquals(a,GensokyoFarmlands.categories(1,areas));
        assertFalse(Arrays.equals(a,b));
        assertEquals(70,Arrays.stream(a).filter(v->v==0).count());
        assertEquals(25,Arrays.stream(a).filter(v->v==1).count());
        assertEquals(5,Arrays.stream(a).filter(v->v==2).count());
        assertEquals(-1,a[0]);
    }

    @Test void unequalFieldAreasStayWithinOneFieldOfEachAreaBoundary() {
        int[] areas=new int[1089];for(int i=1;i<areas.length;i++)areas[i]=600+i%1400;
        long total=Arrays.stream(areas).asLongStream().sum();int maximum=Arrays.stream(areas).max().orElseThrow();
        for(long seed:new long[]{0,1,42,12345,Long.MIN_VALUE,Long.MAX_VALUE}) {
            int[] category=GensokyoFarmlands.categories(seed,areas);long rice=0,other=0;
            for(int i=1;i<areas.length;i++){if(category[i]==0)rice+=areas[i];if(category[i]==1)other+=areas[i];}
            assertTrue(Math.abs(rice-total*.70)<=maximum/2.0);
            assertTrue(Math.abs(rice+other-total*.95)<=maximum/2.0);
        }
    }

    @Test void splitFieldChoosesRealPlantingEvenAcrossAWideMeadow() {
        byte[] k = new byte[48]; short[] ids = new short[48];
        k[0] = k[45] = 1;
        k[22] = 5;
        ids[0] = ids[45] = ids[22] = 1;
        var centers = GensokyoFarmlands.plantedCenters(k, ids, 48, new int[]{0, 2},
                new long[]{0, 245}, new long[]{0, 400}, 100, 200);
        assertArrayEquals(new int[]{-1, 0}, centers);
    }

    @Test void aLaneKeepsItsCentreAndItsBridgeLanding() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        byte[] k = new byte[81];
        Arrays.fill(k, (byte) 5);
        k[39] = k[40] = k[41] = 3;
        var m = new GensokyoFarmMargins(9, k, new short[81]);
        assertNotEquals(Blocks.GRASS_BLOCK, m.ground(40, 4, 4));
        k[30] = 4;
        assertNotEquals(Blocks.GRASS_BLOCK, m.ground(39, 3, 4));
    }
}
