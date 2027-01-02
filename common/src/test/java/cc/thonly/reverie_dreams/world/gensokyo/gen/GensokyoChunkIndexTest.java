package cc.thonly.reverie_dreams.world.gensokyo.gen;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GensokyoChunkIndexTest {
    @Test void indexedProtectionExactlyMatchesFullBoundsIncludingNegativeCoordinates() {
        var random=new Random(42);
        var bounds=new ArrayList<BoundingBox>();
        for(int i=0;i<500;i++){
            int x=random.nextInt(1000)-500,z=random.nextInt(1000)-500,y=random.nextInt(1200);
            bounds.add(new BoundingBox(x,y,z,x+random.nextInt(60),y+30,z+random.nextInt(60)));
        }
        var index=new GensokyoChunkIndex<>(bounds,b->b);
        for(int i=0;i<20_000;i++){
            var pos=new BlockPos(random.nextInt(1100)-550,random.nextInt(1250),random.nextInt(1100)-550);
            assertEquals(bounds.stream().filter(b->b.isInside(pos)).toList(),
                    index.at(pos.getX()>>4,pos.getZ()>>4).stream().filter(b->b.isInside(pos)).toList());
        }
        for(var b:bounds) for(var pos:List.of(new BlockPos(b.minX(),b.minY(),b.minZ()),new BlockPos(b.maxX(),b.maxY(),b.maxZ())))
            assertTrue(index.at(pos.getX()>>4,pos.getZ()>>4).contains(b));
    }
    @Test void queryListsAreImmutableAndKeepPlacementOrder() {
        var b=new BoundingBox(-16,10,-16,16,20,16);
        var index=new GensokyoChunkIndex<>(List.of("first","second"),ignored->b);
        assertEquals(List.of("first","second"),index.at(-1,-1));
        assertTrue(index.at(-2,-1).isEmpty());
        assertThrows(UnsupportedOperationException.class,()->index.at(0,0).clear());
    }
}
