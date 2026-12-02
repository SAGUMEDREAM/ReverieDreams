package cc.thonly.reverie_dreams.world.gensokyo.gen;

import org.junit.jupiter.api.Test;
import java.util.Arrays;
import static org.junit.jupiter.api.Assertions.*;

class GensokyoFarmlandsTest {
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
}
