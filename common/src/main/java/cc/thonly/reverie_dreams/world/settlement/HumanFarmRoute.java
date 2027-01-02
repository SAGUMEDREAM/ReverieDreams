package cc.thonly.reverie_dreams.world.settlement;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.IntBinaryOperator;

/** Incremental planning over authored road metadata. Never loads or changes a world chunk. */
final class HumanFarmRoute {
    private static final int NONE = Short.MIN_VALUE;
    private static final int MAX_VISITED = 65_536;
    private static final Map<ServerLevel, Budget> BUDGETS = new WeakHashMap<>();
    private static final class Budget {
        long tick = Long.MIN_VALUE;
        final LinkedHashMap<UUID,Long> waiting = new LinkedHashMap<>();
    }
    static boolean takeBudget(ServerLevel level, UUID resident) {
        var budget=BUDGETS.computeIfAbsent(level,ignored->new Budget());
        long now=level.getGameTime();budget.waiting.values().removeIf(seen->now-seen>40);
        budget.waiting.put(resident,now);
        if(budget.tick==now||!budget.waiting.firstEntry().getKey().equals(resident))return false;
        budget.waiting.remove(resident);budget.waiting.put(resident,now);budget.tick=now;return true;
    }
    static void withdraw(ServerLevel level,UUID resident){var b=BUDGETS.get(level);if(b!=null)b.waiting.remove(resident);}

    private record Node(BlockPos pos,int cost,int estimate) {}
    static final class Search {
        private final IntBinaryOperator roads;
        private final BlockPos destination,goal;
        private final PriorityQueue<Node> open=new PriorityQueue<>(Comparator.comparingInt(Node::estimate)
                .thenComparingInt(Node::cost).thenComparingLong(n->n.pos().asLong()));
        private final Map<BlockPos,Integer> cost=new HashMap<>();
        private final Map<BlockPos,BlockPos> previous=new HashMap<>();
        private List<BlockPos> route=List.of();
        private boolean done;

        Search(IntBinaryOperator roads,BlockPos from,BlockPos destination){
            this.roads=roads;this.destination=destination.immutable();
            var start=nearest(roads,from,24);this.goal=nearest(roads,destination,96);
            if(start==null||goal==null){done=true;return;}
            cost.put(start,0);previous.put(start,start);open.add(new Node(start,0,distance(start,goal)));
        }
        boolean done(){return done;}
        List<BlockPos> route(){return route;}
        void advance(int limit){
            for(int n=0;n<limit&&!done;n++){
                if(open.isEmpty()||cost.size()>MAX_VISITED){done=true;return;}
                var node=open.remove();if(node.cost()!=cost.getOrDefault(node.pos(),Integer.MAX_VALUE))continue;
                var p=node.pos();
                if(p.equals(goal)){
                    var points=new ArrayList<BlockPos>();for(var at=p;;at=previous.get(at)){points.add(at);if(previous.get(at).equals(at))break;}
                    Collections.reverse(points);
                    // The final field/home approach remains subject to real, loaded local pathfinding.
                    int steps=Math.max(Math.abs(destination.getX()-p.getX()),Math.abs(destination.getZ()-p.getZ()));
                    for(int step=8;steps>32&&step<steps;step+=8)points.add(new BlockPos(p.getX()+(destination.getX()-p.getX())*step/steps,
                            p.getY()+(destination.getY()-p.getY())*step/steps,p.getZ()+(destination.getZ()-p.getZ())*step/steps));
                    if(!points.getLast().equals(destination))points.add(destination);
                    route=List.copyOf(points);done=true;return;
                }
                for(var side:Direction.Plane.HORIZONTAL){int x=p.getX()+side.getStepX(),z=p.getZ()+side.getStepZ(),y=roads.applyAsInt(x,z);
                    if(y==NONE||Math.abs(y+1-p.getY())>1)continue;
                    var next=new BlockPos(x,y+1,z);int nextCost=node.cost()+1+Math.abs(next.getY()-p.getY());
                    if(nextCost>=cost.getOrDefault(next,Integer.MAX_VALUE))continue;
                    cost.put(next,nextCost);previous.put(next,p);open.add(new Node(next,nextCost,nextCost+distance(next,goal)));
                }
            }
        }
    }
    // A scheduled leg may be interrupted by a crowd, a closing door or a chunk boundary.
    // Only consume waypoints the resident physically reached, up to the scheduled endpoint.
    static int resumeIndex(List<BlockPos> route, int first, int scheduled, BlockPos feet) {
        int last = route.size() - 1;
        for (int i = Math.min(last, scheduled); i >= first; i--) {
            if (feet.distSqr(route.get(i)) <= 4) return Math.min(last, i + 1);
        }
        return first;
    }

    private static int distance(BlockPos a,BlockPos b){return Math.abs(a.getX()-b.getX())+Math.abs(a.getZ()-b.getZ());}
    private static BlockPos nearest(IntBinaryOperator roads,BlockPos from,int radius){
        BlockPos best=null;double bestDistance=Double.POSITIVE_INFINITY;
        for(int r=0;r<=radius;r++){
            for(int dx=-r;dx<=r;dx++)for(int dz=-r;dz<=r;dz++){
                if(Math.abs(dx)!=r&&Math.abs(dz)!=r)continue;
                int x=from.getX()+dx,z=from.getZ()+dz,y=roads.applyAsInt(x,z);if(y==NONE)continue;
                var p=new BlockPos(x,y+1,z);double distance=p.distSqr(from);
                if(distance<bestDistance){best=p;bestDistance=distance;}
            }
            if(best!=null&&r*r>bestDistance)return best;
        }return best;
    }
    private HumanFarmRoute(){}
}
