package cc.thonly.reverie_dreams.world.gensokyo.gen;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class GensokyoVillageHeightTest {
    @BeforeAll static void bootstrap() throws Exception { GensokyoOreGenerationTest.bootstrap(); }

    @Test void originalSeedStreamsRemainExactAndLoweredPositionsSelectTheSameVariants() {
        var original=GensokyoOldHellTerrainTest.map(1024);
        var lowered=GensokyoOldHellTerrainTest.map(640);
        for(int x=6776;x<=7235;x+=17) for(int z=4935;z<=5355;z+=19) for(int y:new int[]{1048,1049,1052}) {
            var oldPos=new BlockPos(x,y,z);var newPos=oldPos.below(384);
            assertEquals(oldPos,GensokyoVillageHeight.seedPosition(original,oldPos));
            var restored=GensokyoVillageHeight.seedPosition(lowered,newPos);
            assertEquals(oldPos,restored);
            assertEquals(Mth.getSeed(oldPos),Mth.getSeed(restored));
            for(long seed:new long[]{0,1,-7,Long.MAX_VALUE}) {
                assertEquals(RandomSource.create(seed^oldPos.asLong()).nextLong(),RandomSource.create(seed^restored.asLong()).nextLong());
                assertEquals(RandomSource.create(seed^Mth.getSeed(oldPos)).nextLong(),RandomSource.create(seed^Mth.getSeed(restored)).nextLong());
            }
        }
    }
}
