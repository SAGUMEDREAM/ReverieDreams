package cc.thonly.reverie_dreams.world.gensokyo.gen;

import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OldCapitalTerraceTest {
    @BeforeAll static void bootstrap() throws Exception { GensokyoOreGenerationTest.bootstrap(); }

    @Test void terraceJoinsBothStreetsAcrossFiveLanesInHalfSteps() {
        var map=GensokyoOldHellTerrainTest.map(640);
        var gate=GensokyoOldHellTerrain.CITY_GATE;
        for(int x=gate.x()-6;x<=gate.x()-2;x++) {
            double previous=241;
            for(int z=gate.z()+4;z<=gate.z()+60;z++) {
                var column=GensokyoOldHellTerrain.column(map,x,z);
                double standing=Double.NaN;
                for(int y=240;y<=244;y++) {
                    var block=GensokyoOldHellTerrainTest.at(column,y);
                    if(!block.isAir())
                        standing=y+(block.is(Blocks.POLISHED_ANDESITE_SLAB)?.5:1);
                }
                assertTrue(Math.abs(standing-previous)<=.5,"step "+x+","+z);
                int head=(int)Math.ceil(standing);
                assertTrue(GensokyoOldHellTerrainTest.at(column,head).isAir());
                assertTrue(GensokyoOldHellTerrainTest.at(column,head+1).isAir());
                previous=standing;
            }
            assertEquals(241,previous);
        }
    }
    @Test void westDescentMeetsTheRiverCrossingWithoutMasonryOverTheMarket() {
        var map=GensokyoOldHellTerrainTest.map(640);
        for(var point:GensokyoOldHellTerrain.ARRIVAL) {
            if(point.y()>-400) assertTrue(point.x()<3500,"elevated flight crosses the city");
        }
        for(int x=3502;x<=3534;x++) for(int z=7923;z<=7925;z++) {
            var column=GensokyoOldHellTerrain.column(map,x,z);
            assertFalse(GensokyoOldHellTerrainTest.at(column,240).isAir());
            assertTrue(GensokyoOldHellTerrainTest.at(column,242).isAir());
        }
        // Former pillar directly above the wet market. Give the whole carriageway clear air.
        for(int x=3670;x<=3674;x++) for(int z=7925;z<=7930;z++) {
            var column=GensokyoOldHellTerrain.column(map,x,z);
            for(int y=245;y<=256;y++)assertTrue(GensokyoOldHellTerrainTest.at(column,y).isAir(),
                    "hanging masonry over market at "+x+","+y+","+z);
        }
    }}
