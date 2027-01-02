package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopKind;
import cc.thonly.reverie_dreams.mixin.accessor.StructureTemplateAccessor;
import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseSet2Blocks;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.region.Polygon2D;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

/** Compact staffed pitches face an existing street, leaving a service gap along the inner wall. */
public final class GensokyoVillageWallMarkets {
    public enum Trade { SCRIBE, HERBS, MENDING, MILLING }
    public record Site(BlockPos origin,Direction facing,Trade trade,Identifier home,BlockPos bed,
                       BlockPos wall,BlockPos workstation,BlockPos operator,List<BlockPos> access) {
        public Site { access=List.copyOf(access); }
    }
    record Planned(Site site,GensokyoVillageDecorations.Group group) {}
    private record Home(Identifier id,BlockPos bed) {}
    private record Candidate(BlockPos origin,Direction facing,BlockPos wall,List<BlockPos> access,Home home,long order) {}

    static List<Planned> plan(ServerLevel level,GensokyoMapData map,Polygon2D village,List<GensokyoMapData.Anchor> houses,
            Map<Identifier,BoundingBox> bounds,Set<Long> occupied,Set<Long> passages,long seed) {
        var wall=new HashMap<Long,Integer>();var homes=new ArrayList<Home>();
        int y=GensokyoVillageHeight.ground(map)+1;
        for(var anchor:map.anchors())if(anchor.template()!=null&&anchor.id().getPath().equals("human_village_wall")){
            var palettes=((StructureTemplateAccessor)level.getStructureManager().getOrCreate(anchor.template())).reverie$getPalettes();
            if(palettes.isEmpty())continue;
            for(var b:palettes.getFirst().blocks())if(!b.state().isAir()){
                var p=StructureTemplate.transform(b.pos(),Mirror.valueOf(anchor.mirror()),Rotation.valueOf(anchor.rotation()),BlockPos.ZERO).offset(anchor.pos());
                if(p.getY()>=y&&p.getY()<=y+2)wall.merge(column(p),1,Integer::sum);
            }
        }
        for(var house:houses){
            var palettes=((StructureTemplateAccessor)level.getStructureManager().getOrCreate(house.template())).reverie$getPalettes();if(palettes.isEmpty())continue;
            for(var bed:HumanResidenceSpawns.beds(house,palettes.getFirst().blocks()))homes.add(new Home(house.id(),StructureTemplate.transform(bed.head().subtract(house.pos()),Mirror.valueOf(house.mirror()),Rotation.valueOf(house.rotation()),BlockPos.ZERO).offset(house.pos())));
        }
        var blocked=new HashSet<>(occupied);
        for(var house:houses){var b=bounds.get(house.id());if(b!=null)for(int x=b.minX()-1;x<=b.maxX()+1;x++)for(int z=b.minZ()-1;z<=b.maxZ()+1;z++)blocked.add(BlockPos.asLong(x,0,z));}
        var gates=map.anchors().stream().filter(a->a.template()!=null&&a.template().getPath().endsWith("human_village_gate")).map(a->bounds.get(a.id())).filter(Objects::nonNull).toList();
        var candidates=new ArrayList<Candidate>();var seen=new HashSet<String>();
        for(var entry:new TreeMap<>(wall).entrySet())if(entry.getValue()>=2){
            var face=BlockPos.of(entry.getKey()).atY(y);
            for(var facing:Direction.Plane.HORIZONTAL)for(int gap=2;gap<=4;gap++){
                var back=face.relative(facing,gap);var offset=point(BlockPos.ZERO,facing,1,3);var origin=back.subtract(offset);

                if((origin.getX()&15)<1||(origin.getZ()&15)<1||(origin.getX()&15)+(facing.getAxis()==Direction.Axis.X?4:3)>15||(origin.getZ()&15)+(facing.getAxis()==Direction.Axis.X?3:4)>15)continue;
                if(gates.stream().anyMatch(b->distance(b,origin)<18*18))continue;
                boolean clear=true;
                for(int x=0;x<3&&clear;x++)for(int z=0;z<4;z++){
                    var p=point(origin,facing,x,z);
                    if(!village.contains(p.getX(),p.getZ())||blocked.contains(column(p))||map.heightAt(p.getX(),p.getZ())!=y-1||!map.surfaceStateAt(p.getX(),p.getZ()).is(Blocks.GRASS_BLOCK)||map.roads().pavementY(p.getX(),p.getZ())!=GensokyoMapData.NO_SURFACE){clear=false;break;}
                }
                if(!clear)continue;
                // Keep the complete wall-facing back edge and its service gap free.
                for(int x=0;x<3&&clear;x++)for(int step=1;step<gap;step++){
                    var p=point(origin,facing,x,3).relative(facing.getOpposite(),step);
                    if(blocked.contains(column(p))||wall.containsKey(column(p))||map.heightAt(p.getX(),p.getZ())!=y-1){clear=false;break;}
                }
                if(!clear)continue;
                var access=access(map,village,blocked,passages,origin,facing);if(access.isEmpty())continue;
                var station=point(origin,facing,1,1);
                var home=homes.stream().filter(h->Math.abs(h.bed().getX()-station.getX())<=16&&Math.abs(h.bed().getZ()-station.getZ())<=16&&station.getY()>=h.bed().getY()-16&&station.getY()<=h.bed().getY()+3)
                        .min(Comparator.<Home>comparingDouble(h->h.bed().distSqr(station)).thenComparing(h->h.id().toString())).orElse(null);
                if(home==null)continue;
                long order=RandomSupport.mixStafford13(seed^Mth.getSeed(GensokyoVillageHeight.seedPosition(map,origin))^facing.ordinal());
                if(seen.add(origin.asLong()+":"+facing.getName()))candidates.add(new Candidate(origin,facing,face,access,home,order));
            }
        }
        candidates.sort(Comparator.comparingLong(Candidate::order).thenComparingLong(c->c.origin().asLong()));
        var result=new ArrayList<Planned>();var uses=new EnumMap<Trade,Integer>(Trade.class);
        for(var c:candidates){if(result.size()>=6)break;if(result.stream().anyMatch(p->p.site().origin().distSqr(c.origin())<12*12))continue;
            Trade trade=Trade.values()[Math.floorMod((int)c.order(),Trade.values().length)];if(uses.getOrDefault(trade,0)>=2)continue;
            if(c.access().stream().anyMatch(p->blocked.contains(column(p))&&!passages.contains(column(p))&&map.roads().pavementY(p.getX(),p.getZ())==GensokyoMapData.NO_SURFACE))continue;
            var planned=build(c.origin(),c.facing(),trade,c.home().id(),c.home().bed(),c.wall(),c.access());result.add(planned);uses.merge(trade,1,Integer::sum);
            GensokyoVillageFrontages.reserve(blocked,planned.group());for(var p:c.access())blocked.add(column(p));
        }
        return List.copyOf(result);
    }
    private static List<BlockPos> access(GensokyoMapData map,Polygon2D village,Set<Long> blocked,Set<Long> passages,BlockPos origin,Direction facing){
        var result=new ArrayList<BlockPos>();for(int step=1;step<=8;step++){
            boolean reached=true;for(int x=0;x<3;x++){
                var p=point(origin,facing,x,0).relative(facing,step);boolean connection=passages.contains(column(p))||GensokyoVillageRoads.ordinaryRoad(map,village,p.getX(),p.getZ());
                if(!village.contains(p.getX(),p.getZ())||map.heightAt(p.getX(),p.getZ())!=origin.getY()-1||!map.surfaceStateAt(p.getX(),p.getZ()).getFluidState().isEmpty()||blocked.contains(column(p))&&!passages.contains(column(p)))return List.of();
                reached&=connection;result.add(p);
            }if(reached)return List.copyOf(result);
        }return List.of();
    }
    static Planned build(BlockPos origin,Direction facing,Trade trade,Identifier home,BlockPos bed,BlockPos wall,List<BlockPos> access){
        var b=new LinkedHashMap<BlockPos,BlockState>();for(int x=0;x<3;x++)for(int z=0;z<4;z++)b.put(new BlockPos(x,-1,z),Blocks.GRAVEL.defaultBlockState());
        b.put(new BlockPos(0,0,1),work(WorkshopKind.CONNECTED_COUNTER));
        BlockState station=switch(trade){case SCRIBE->Blocks.LECTERN.defaultBlockState();case HERBS->Blocks.BREWING_STAND.defaultBlockState();case MENDING->Blocks.LOOM.defaultBlockState();case MILLING->work(WorkshopKind.STONE_MILL);};
        int stationY=trade==Trade.HERBS||trade==Trade.MILLING?1:0;
        if(stationY==1)b.put(new BlockPos(1,0,1),work(WorkshopKind.CONNECTED_COUNTER));b.put(new BlockPos(1,stationY,1),station);
        b.put(new BlockPos(0,1,1),work(switch(trade){case SCRIBE->WorkshopKind.BOOK_BOX;case HERBS->WorkshopKind.INGREDIENT_BASKET;case MENDING->WorkshopKind.INGREDIENT_BASKET;case MILLING->WorkshopKind.INGREDIENT_BASKET;}));
        for(int x:new int[]{0,2}){b.put(new BlockPos(x,0,3),Blocks.BARREL.defaultBlockState());for(int y=1;y<3;y++)b.put(new BlockPos(x,y,3),Blocks.SPRUCE_FENCE.defaultBlockState());}
        for(int x=0;x<3;x++)for(int z=1;z<4;z++)b.put(new BlockPos(x,3,z),Blocks.SPRUCE_SLAB.defaultBlockState());
        var props=b.entrySet().stream().map(e->new GensokyoVillageDecorations.Prop(origin.offset(e.getKey()),e.getValue())).toList();
        var group=GensokyoVillageDecorations.orient(home,"market/wall_"+trade.name().toLowerCase(Locale.ROOT),origin,props,3,4,facing,false);
        return new Planned(new Site(origin,facing,trade,home,bed,wall,point(origin,facing,1,1).above(stationY),point(origin,facing,1,2),access),group);
    }
    static BlockPos point(BlockPos o,Direction d,int x,int z){return o.offset(switch(d){case EAST->3-z;case SOUTH->2-x;case WEST->z;default->x;},0,switch(d){case EAST->x;case SOUTH->3-z;case WEST->2-x;default->z;});}
    private static BlockState work(WorkshopKind kind){return RDJapaneseSet2Blocks.get(kind).asBlock().defaultBlockState();}
    private static long column(BlockPos p){return BlockPos.asLong(p.getX(),0,p.getZ());}
    private static double distance(BoundingBox b,BlockPos p){int x=Math.max(0,Math.max(b.minX()-p.getX(),p.getX()-b.maxX())),z=Math.max(0,Math.max(b.minZ()-p.getZ(),p.getZ()-b.maxZ()));return x*x+z*z;}
    private GensokyoVillageWallMarkets() {}
}
