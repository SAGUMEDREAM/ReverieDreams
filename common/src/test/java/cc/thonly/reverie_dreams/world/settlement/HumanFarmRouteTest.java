package cc.thonly.reverie_dreams.world.settlement;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;
import java.util.HashMap;
import java.util.Map;
import java.util.function.IntBinaryOperator;
import java.util.stream.IntStream;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HumanFarmRouteTest {
    private static long key(int x,int z){return BlockPos.asLong(x,0,z);}
    private static void finish(HumanFarmRoute.Search search){for(int n=0;n<1000&&!search.done();n++)search.advance(32);assertTrue(search.done());}

    @Test void commuterCanMoveAwayFromFieldToReachTheOnlyGate(){
        Map<Long,Integer> road=new HashMap<>();
        for(int z=-18;z<=0;z++){road.put(key(0,z),64);road.put(key(12,z),64);}
        for(int x=0;x<=12;x++)road.put(key(x,-18),64);
        var from=new BlockPos(0,65,0);var field=new BlockPos(12,65,0);
        var search=new HumanFarmRoute.Search((x,z)->road.getOrDefault(key(x,z),(int)Short.MIN_VALUE),from,field);
        search.advance(1);assertFalse(search.done(),"a road survey yields instead of doing unbounded work in one tick");finish(search);
        assertFalse(search.route().isEmpty());assertEquals(field,search.route().getLast());
        assertTrue(search.route().stream().anyMatch(p->p.getZ()==-18),"commuter uses the distant gate, not a straight line through the wall");
        for(int i=1;i<search.route().size();i++)assertEquals(1,search.route().get(i).distManhattan(search.route().get(i-1)));
    }
    @Test void unsupportedRoadCliffIsNotAReachableCommute(){
        var search=new HumanFarmRoute.Search((x,z)->z==0&&x>=0&&x<=8?(x<4?64:68):Short.MIN_VALUE,
                new BlockPos(0,65,0),new BlockPos(8,69,0));finish(search);assertTrue(search.route().isEmpty());
    }
    @Test void interruptedLegResumesOnTheNearSideOfTheGate() {
        var road = IntStream.rangeClosed(0, 40)
                .mapToObj(x -> new BlockPos(x, 65, 0)).toList();
        assertEquals(0, HumanFarmRoute.resumeIndex(road, 0, 24, new BlockPos(-6, 65, 0)));
        assertEquals(9, HumanFarmRoute.resumeIndex(road, 0, 24, road.get(6)));
        assertEquals(25, HumanFarmRoute.resumeIndex(road, 0, 24, road.get(24)));
        assertEquals(40, HumanFarmRoute.resumeIndex(road, 25, 40, road.get(40)));
    }

    @Test void missingRoadIsExplicitlyUnavailable(){
        var search=new HumanFarmRoute.Search((x,z)->Short.MIN_VALUE,new BlockPos(0,65,0),new BlockPos(80,65,0));
        assertTrue(search.done());assertTrue(search.route().isEmpty());
    }
    @Test void gradedRoadIsDeterministicAndConnectsFinalFieldApproach(){
        IntBinaryOperator road=(x,z)->z==0&&x>=0&&x<=60?64+x/8:Short.MIN_VALUE;
        var from=new BlockPos(0,65,0);var destination=new BlockPos(60,72,20);
        var a=new HumanFarmRoute.Search(road,from,destination);var b=new HumanFarmRoute.Search(road,from,destination);finish(a);finish(b);
        assertEquals(a.route(),b.route());assertEquals(destination,a.route().getLast());
        assertTrue(a.route().contains(new BlockPos(60,72,0)),"field approach begins after following the actual road");
    }
    @Test void upstairsHomeIsOneRealLocalApproachNotInterpolatedAirborneStops(){
        var home=new BlockPos(16,73,0);
        var search=new HumanFarmRoute.Search((x,z)->x==0&&z>=0&&z<=30?64:Short.MIN_VALUE,new BlockPos(0,65,30),home);
        finish(search);assertFalse(search.route().isEmpty());assertEquals(home,search.route().getLast());
        assertTrue(search.route().subList(0,search.route().size()-1).stream().allMatch(p->p.getX()==0&&p.getY()==65),
                "the real residence evaluator handles stairs; macro planning must not invent midair waypoints");
    }
}
