package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.mixin.accessor.StructureTemplateAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Associate suitable existing enclosed plots with real homes; leave other plots communal. */
public final class GensokyoVillageCourtyards {
    public enum Relation { FRONT, BACK, SIDE, SHARED }
    public record Site(Identifier yard, List<Identifier> owners, Relation relation, BlockPos origin,
                       int width, int depth, BlockPos frontDoor, Direction houseFront, Direction gateFacing,
                       List<BlockPos> entrance, List<BlockPos> access) {
        public Site { owners=List.copyOf(owners);entrance=List.copyOf(entrance);access=List.copyOf(access); }
    }
    record Planned(Site site, List<BoundingBox> homes, List<GensokyoVillageDecorations.Prop> supports,
                   List<GensokyoVillageDecorations.Prop> additions) {}
    private record Gate(Direction facing, List<BlockPos> entrance, List<BlockPos> access,
                        List<GensokyoVillageDecorations.Prop> supports, List<GensokyoVillageDecorations.Prop> additions) {}

    static List<Planned> plan(ServerLevel level, GensokyoMapData map, List<GensokyoMapData.Anchor> houses, Map<Identifier,BoundingBox> bounds,
            GensokyoVillageFrontages.Plan frontages, List<GensokyoVillageDecorations.Group> yards,
            List<GensokyoVillageDecorations.Group> groups, List<GensokyoVillageDecorations.Group> lights, long seed) {
        var residences=new HashSet<Identifier>();
        for(var house:houses)if(HumanResidenceSpawns.allowsResidence(house)){
            var palettes=((StructureTemplateAccessor)level.getStructureManager().getOrCreate(house.template())).reverie$getPalettes();
            if(!palettes.isEmpty()&&!HumanResidenceSpawns.beds(house,palettes.getFirst().blocks()).isEmpty())residences.add(house.id());
        }
        var fronts=new LinkedHashMap<Identifier,GensokyoVillageFrontages.Entrance>();
        frontages.entrances().stream().sorted(Comparator.comparingInt((GensokyoVillageFrontages.Entrance e)->roadDistance(map,e))
                .thenComparingLong(e->e.door().asLong()).thenComparing(e->e.outward().getName()))
                .forEach(e->fronts.putIfAbsent(e.house(),e));
        var physical=new HashSet<Long>();
        for(var group:groups)for(var prop:group.props())if(prop.pos().getY()>=group.origin().getY())physical.add(column(prop.pos()));
        for(var group:lights)for(var prop:group.props())physical.add(column(prop.pos()));
        for(var house:houses){var box=bounds.get(house.id());if(box!=null)for(int x=box.minX();x<=box.maxX();x++)for(int z=box.minZ();z<=box.maxZ();z++)physical.add(BlockPos.asLong(x,0,z));}
        var ordered=new ArrayList<>(yards.stream().filter(g->!g.theme().equals("yard_tree")).toList());
        ordered.sort(Comparator.comparingLong(g->RandomSupport.mixStafford13(seed^Mth.getSeed(GensokyoVillageHeight.seedPosition(map,g.origin())))));
        var used=new HashSet<Identifier>();var result=new ArrayList<Planned>();
        for(var yard:ordered){
            if(result.size()>=8)break;
            if(result.stream().anyMatch(p->p.site().origin().distSqr(yard.origin())<24*24))continue;
            var centre=yard.origin().offset(yard.width()/2,0,yard.depth()/2);
            var nearby=houses.stream().filter(h->fronts.containsKey(h.id())&&!used.contains(h.id())&&bounds.containsKey(h.id()))
                    .filter(h->distance(bounds.get(h.id()),centre)<=10*10&&!streetBetween(map,bounds.get(h.id()),centre))
                    .sorted(Comparator.<GensokyoMapData.Anchor>comparingDouble(h->distance(bounds.get(h.id()),centre)).thenComparing(h->h.id().toString())).toList();
            if(nearby.isEmpty())continue;
            var owner=nearby.getFirst();
            if(Math.floorMod(RandomSupport.mixStafford13(seed^owner.id().hashCode()),4)==0)continue;
            var gate=gate(map,yard,physical,frontages.passages());if(gate==null)continue;
            var owners=new ArrayList<Identifier>();owners.add(owner.id());
            var homeBounds=new ArrayList<BoundingBox>();homeBounds.add(bounds.get(owner.id()));
            if(nearby.size()>1){var other=nearby.get(1);var a=bounds.get(owner.id()).getCenter();var b=bounds.get(other.id()).getCenter();
                if(distance(bounds.get(other.id()),centre)<=8*8&&(a.getX()-centre.getX())*(b.getX()-centre.getX())+(a.getZ()-centre.getZ())*(b.getZ()-centre.getZ())<0){owners.add(other.id());homeBounds.add(bounds.get(other.id()));}}
            var front=fronts.get(owner.id());var box=bounds.get(owner.id());var home=box.getCenter();
            double forward=(centre.getX()-home.getX())*front.outward().getStepX()+(centre.getZ()-home.getZ())*front.outward().getStepZ();
            var right=front.outward().getClockWise();double side=Math.abs((centre.getX()-home.getX())*right.getStepX()+(centre.getZ()-home.getZ())*right.getStepZ());
            Relation relation=owners.size()>1?Relation.SHARED:Math.abs(forward)>=side?(forward>=0?Relation.FRONT:Relation.BACK):Relation.SIDE;
            result.add(new Planned(new Site(yard.house(),owners,relation,yard.origin(),yard.width(),yard.depth(),front.door(),front.outward(),gate.facing(),gate.entrance(),gate.access()),List.copyOf(homeBounds),gate.supports(),gate.additions()));
            used.addAll(owners);
        }
        // Keep the seed's small cohort; fixed facade buildings retain their public yards.
        // Do not transfer an adjacent facade's court to a more distant home just to fill a quota.
        return result.stream().filter(p->p.site().owners().stream().allMatch(residences::contains)).toList();
    }

    private static Gate gate(GensokyoMapData map,GensokyoVillageDecorations.Group yard,Set<Long> physical,Set<Long> passages){
        var states=new HashMap<BlockPos,GensokyoVillageDecorations.Prop>();for(var p:yard.props())states.put(p.pos(),p);
        var o=yard.origin();
        for(var facing:Direction.Plane.HORIZONTAL){
            var right=facing.getClockWise();int length=facing.getAxis()==Direction.Axis.Z?yard.width():yard.depth();
            var start=o.offset(facing==Direction.EAST||facing==Direction.SOUTH?yard.width()-1:0,0,facing==Direction.SOUTH||facing==Direction.WEST?yard.depth()-1:0);
            for(int t=1;t<length-2;t++){
                var a=start.relative(right,t);var b=a.relative(right);var left=a.relative(right.getOpposite());var end=b.relative(right);
                var lp=states.get(left);var rp=states.get(end);
                if(states.containsKey(a)||states.containsKey(b)||lp==null||rp==null||!(lp.state().getBlock() instanceof FenceBlock)||!(rp.state().getBlock() instanceof FenceBlock))continue;
                boolean aisle=true;
                for(var entry:List.of(a,b))for(int depth=0;depth<=2;depth++){
                    var p=entry.relative(facing.getOpposite(),depth);var floor=states.get(p.below());
                    if(states.containsKey(p)||states.containsKey(p.above())||floor!=null&&!floor.state().getFluidState().isEmpty())aisle=false;
                }
                if(!aisle)continue;
                var added=new ArrayList<GensokyoVillageDecorations.Prop>();
                added.add(new GensokyoVillageDecorations.Prop(left.above(),Blocks.OAK_FENCE.defaultBlockState()));added.add(new GensokyoVillageDecorations.Prop(end.above(),Blocks.OAK_FENCE.defaultBlockState()));
                for(int n=0;n<4;n++)added.add(new GensokyoVillageDecorations.Prop(left.relative(right,n).above(2),Blocks.OAK_SLAB.defaultBlockState()));
                if(added.stream().anyMatch(p->states.containsKey(p.pos())))continue;
                var access=new ArrayList<BlockPos>();boolean connected=false;
                for(int step=1;step<=6;step++){
                    var p=a.relative(facing,step);var q=b.relative(facing,step);
                    boolean safe=true,reached=true;
                    for(var v:List.of(p,q)){
                        boolean connection=passages.contains(column(v))||map.roads().pavementY(v.getX(),v.getZ())==o.getY()-1;
                        if(map.heightAt(v.getX(),v.getZ())!=o.getY()-1||!map.surfaceStateAt(v.getX(),v.getZ()).getFluidState().isEmpty()||physical.contains(column(v)))safe=false;
                        reached&=connection;
                    }
                    if(!safe)break;access.add(p);access.add(q);if(reached){connected=true;break;}
                }
                if(connected)return new Gate(facing,List.of(a,b),List.copyOf(access),List.of(lp,rp),List.copyOf(added));
            }
        }
        return null;
    }
    private static boolean streetBetween(GensokyoMapData map,BoundingBox box,BlockPos centre){
        int x=Math.max(box.minX(),Math.min(box.maxX(),centre.getX())),z=Math.max(box.minZ(),Math.min(box.maxZ(),centre.getZ()));
        int length=Math.max(Math.abs(centre.getX()-x),Math.abs(centre.getZ()-z));
        for(int n=1;n<=length;n++){int px=x+(int)Math.round((centre.getX()-x)*(double)n/length),pz=z+(int)Math.round((centre.getZ()-z)*(double)n/length);
            if(map.roads().pavementY(px,pz)!=GensokyoMapData.NO_SURFACE)return true;
        }return false;
    }
    private static int roadDistance(GensokyoMapData map,GensokyoVillageFrontages.Entrance e){for(int n=1;n<=14;n++){var p=e.door().relative(e.outward(),n);if(map.roads().pavementY(p.getX(),p.getZ())==GensokyoVillageHeight.ground(map))return n;}return 15;}
    private static long column(BlockPos p){return BlockPos.asLong(p.getX(),0,p.getZ());}
    private static double distance(BoundingBox box,BlockPos p){int x=Math.max(0,Math.max(box.minX()-p.getX(),p.getX()-box.maxX())),z=Math.max(0,Math.max(box.minZ()-p.getZ(),p.getZ()-box.maxZ()));return x*x+z*z;}
    private GensokyoVillageCourtyards() {}
}
