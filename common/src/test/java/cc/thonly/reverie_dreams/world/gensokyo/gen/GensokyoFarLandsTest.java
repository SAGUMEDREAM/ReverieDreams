package cc.thonly.reverie_dreams.world.gensokyo.gen;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Random;
import java.util.concurrent.Executors;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GensokyoFarLandsTest {
    @BeforeAll static void bootstrap() throws Exception { GensokyoOreGenerationTest.bootstrap(); }

    @Test void onsetUsesTheSeededLatticeAndPreservesNegativeBoundaryColumns() {
        int n=GensokyoFarLandsNoise.CLASSIC_START;
        for(long seed:new long[]{0,42,12345}) {
            var noise=new GensokyoFarLandsNoise(seed,n);
            assertFalse(noise.affects(-n,80));
            assertFalse(noise.affects(n-4,80));
            assertTrue(noise.affects(-n-1,80));
            assertTrue(noise.affects(n+4,80));
            var custom=new GensokyoFarLandsNoise(seed,203);
            assertFalse(custom.affects(190,80));
            assertTrue(custom.affects(208,80));
        }
    }

    @Test void matchesOriginalBeta173NoiseSamples() throws Exception {
        try (var stream=getClass().getResourceAsStream("/data/reverie_dreams/gensokyo/farlands-beta173-perlin.csv")) {
            assertNotNull(stream);
            var lines=new String(stream.readAllBytes(),StandardCharsets.UTF_8).lines().filter(l->!l.startsWith("#")&&!l.isBlank()).toList();
            assertEquals(81,lines.size());
            for(var line:lines) {
                var parts=line.split(",");
                long seed=Long.parseLong(parts[0]);
                int x=Integer.parseInt(parts[1]),y=Integer.parseInt(parts[2]),z=Integer.parseInt(parts[3]);
                double expected=Double.valueOf(parts[4]);
                double actual=new GensokyoFarLandsNoise.Perlin(new Random(seed)).vertical(x/4.0*684.412,z/4.0*684.412,684.412)[y];
                assertEquals(expected,actual,Math.max(1e-12,Math.abs(expected)*1e-12),line);
            }
        }
    }

    @Test void legacyIntegerConversionActuallyExtrapolates() {
        assertEquals(Integer.MAX_VALUE, GensokyoFarLandsNoise.Perlin.floor(2147483648.5));
        assertEquals(Integer.MAX_VALUE, GensokyoFarLandsNoise.Perlin.floor(-2147483648.5));
        var noise = new GensokyoFarLandsNoise.Perlin(new Random(42));
        assertTrue(Math.abs(noise.sample(2147483904.5, .31, .43)) > 1e5);
        assertTrue(Math.abs(noise.sample(2147483000, .31, .43)) < 2);
    }

    @Test void latticeInterpolationIsConsistentAcrossChunksAndGenerationOrder() throws Exception {
        int n = GensokyoFarLandsNoise.CLASSIC_START;
        var noise = new GensokyoFarLandsNoise(42, n);
        var pool = Executors.newFixedThreadPool(3);
        try {
            for (int x : new int[]{n-1,n,n+7,-n-1,-n,-n+1}) {
                int z = n + 29;
                var column = noise.column(x,z);
                int left = Math.floorDiv(x,4)*4, near = Math.floorDiv(z,4)*4;
                for (int y=0;y<17;y++) {
                    double fx = Math.floorMod(x,4)/4.0, fz = Math.floorMod(z,4)/4.0;
                    double expected = GensokyoFarLandsNoise.lerp(fz,
                            GensokyoFarLandsNoise.lerp(fx,noise.node(left,y,near),noise.node(left+4,y,near)),
                            GensokyoFarLandsNoise.lerp(fx,noise.node(left,y,near+4),noise.node(left+4,y,near+4)));
                    assertEquals(expected,column[y]);
                }
                assertArrayEquals(column,pool.submit(()->noise.column(x,z)).get());
            }
        } finally { pool.shutdownNow(); }
    }

    @Test void cavitiesAndFloodedLayersCoverTheUndergroundAndUpperVolume() {
        int n = GensokyoFarLandsNoise.CLASSIC_START;
        for (long seed : new long[]{0,42,12345}) {
            var gen = new GensokyoFarLands(seed,n,0,1280,640);
            long[] counts = new long[4];
            for (int side = 0; side < 8; side++) for (int d = 0; d < 256; d += 8) {
                int x = switch(side) { case 0,4,5 -> n+96; case 1,6,7 -> -n-96; default -> d; };
                int z = switch(side) { case 2,4,6 -> n+96; case 3,5,7 -> -n-96; default -> d; };
                var states = column(gen,x,z);
                for(int y=0;y<1280;y++) {
                    if(y<5) {assertFalse(states[y].isAir()); continue;}
                    if(y<640) {
                        assertFalse(states[y].isAir(),"large density cavities below sea level must be water");
                        if(states[y].is(Blocks.WATER)) counts[0]++;
                        else counts[1]++;
                    } else {
                        assertFalse(states[y].is(Blocks.WATER));
                        if(states[y].isAir()) counts[2]++;
                        else counts[3]++;
                    }
                }
                var tops=gen.emit(x,z,null);
                int highest=0,floor=0;
                for(int y=0;y<1280;y++) {
                    if(!states[y].isAir())highest=y;
                    if(!states[y].isAir()&&!states[y].is(Blocks.WATER))floor=y;
                }
                assertEquals(highest,tops.surface());
                assertEquals(floor,tops.oceanFloor());
            }
            for(long count:counts)assertTrue(count>100,"seed "+seed+" "+Arrays.toString(counts));
        }
    }

    @Test void dimensionsAndSeedsAffectTheCompleteField() {
        int n=GensokyoFarLandsNoise.CLASSIC_START;
        var low=new GensokyoFarLands(42,n,-64,128,0);
        var tall=new GensokyoFarLands(42,n,0,1280,640);
        var other=new GensokyoFarLands(123,n,0,1280,640);
        int changes=0;
        for(int z=0;z<128;z+=8) {
            var a=column(low,n+96,z); var b=column(tall,n+96,z); var c=column(other,n+96,z);
            for(int y=8;y<128;y++) {
                // Compare density signs at corresponding positions, beyond the surface skin.
                assertEquals(a[y].isAir(),b[y*10].isAir());
                assertEquals(a[y].is(Blocks.WATER),b[y*10].is(Blocks.WATER));
                if(!b[y*10].equals(c[y*10]))changes++;
            }
        }
        assertTrue(changes>100);
    }

    private static BlockState[] column(GensokyoFarLands gen,int x,int z) {
        // Both layouts use the same storage indices, irrespective of the absolute minimum Y.
        var result=new ArrayList<BlockState>();
        gen.emit(x,z,(from,end,state)->{for(int y=from;y<end;y++)result.add(state);});
        return result.toArray(BlockState[]::new);
    }
}
