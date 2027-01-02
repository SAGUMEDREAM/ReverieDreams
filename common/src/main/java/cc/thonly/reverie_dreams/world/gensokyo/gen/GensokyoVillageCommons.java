package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopKind;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseSet2Blocks;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.region.Polygon2D;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Small shared outdoor uses, connected to existing streets through protected grass approaches. */
public final class GensokyoVillageCommons {
    static final int SIZE = 5;
    public enum Use { REST, LAUNDRY, GARDEN, WOODWORK, STORE, TEA }
    public record Site(BlockPos origin, Direction facing, Identifier owner, String neighbouringUse, Use use, List<BlockPos> visitors, List<BlockPos> access) {
        public Site { visitors = List.copyOf(visitors); access = List.copyOf(access); }
    }
    record Planned(Site site, GensokyoVillageDecorations.Group group, Map<BlockPos, BlockPos> visits) {}
    private record Candidate(BlockPos origin, Direction facing, List<BlockPos> access, long order) {}

    static List<Planned> plan(GensokyoMapData map, Polygon2D village, List<GensokyoMapData.Anchor> houses,
            Map<Identifier, BoundingBox> bounds, Set<Long> occupied, Set<Long> passages,
            List<GensokyoVillageDecorations.Group> lights, long seed) {
        var boxes = houses.stream().map(a -> bounds.get(a.id())).filter(Objects::nonNull).toList();
        if (boxes.isEmpty()) return List.of();
        var blocked = new HashSet<>(occupied);
        var neighbours = new LinkedHashMap<Identifier,GensokyoMapData.Anchor>();
        houses.forEach(a -> neighbours.put(a.id(),a));
        for(var a:map.anchors())if(bounds.containsKey(a.id())&&GensokyoVillageStreetPacking.isProtectedBuilding(a))neighbours.put(a.id(),a);
        for (var box : boxes) for (int x=box.minX()-1;x<=box.maxX()+1;x++)
            for (int z=box.minZ()-1;z<=box.maxZ()+1;z++) blocked.add(column(x,z));
        for (var light : lights) for (var prop : light.props()) for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++)
            blocked.add(column(prop.pos().getX()+dx,prop.pos().getZ()+dz));
        int minX=boxes.stream().mapToInt(BoundingBox::minX).min().orElseThrow()-16;
        int maxX=boxes.stream().mapToInt(BoundingBox::maxX).max().orElseThrow()+16;
        int minZ=boxes.stream().mapToInt(BoundingBox::minZ).min().orElseThrow()-16;
        int maxZ=boxes.stream().mapToInt(BoundingBox::maxZ).max().orElseThrow()+16;
        int y=GensokyoVillageHeight.ground(map)+1;
        var candidates=new ArrayList<Candidate>();
        for(int x=minX;x<=maxX;x++)for(int z=minZ;z<=maxZ;z++) {
            var origin=new BlockPos(x,y,z);
            if(!clear(map,village,blocked,origin))continue;
            long order=RandomSupport.mixStafford13(seed^Mth.getSeed(GensokyoVillageHeight.seedPosition(map,origin)));
            Direction[] directions={Direction.NORTH,Direction.EAST,Direction.SOUTH,Direction.WEST};
            int first=Math.floorMod((int)(order>>>32),4);
            for(int n=0;n<4;n++) {
                var facing=directions[(first+n)%4];
                var access=access(map,village,blocked,passages,origin,facing);
                if(access.isEmpty())continue;
                candidates.add(new Candidate(origin,facing,access,order));
                break;
            }
        }
        candidates.sort(Comparator.comparingLong(Candidate::order).thenComparingLong(c->c.origin().asLong()));
        var result=new ArrayList<Planned>();var counts=new EnumMap<Use,Integer>(Use.class);
        for(var candidate:candidates) {
            if(result.size()>=36)break;
            if(result.stream().anyMatch(p->p.site().origin().distSqr(candidate.origin())<28*28)
                    ||!clear(map,village,blocked,candidate.origin()))continue;
            var access=access(map,village,blocked,passages,candidate.origin(),candidate.facing());
            if(access.isEmpty())continue;
            var owner=neighbours.values().stream().min(Comparator.<GensokyoMapData.Anchor>comparingDouble(a->distance(bounds.get(a.id()),candidate.origin().offset(2,0,2)))
                    .thenComparing(a->a.id().toString())).orElseThrow();
            String context=GensokyoVillageFrontages.use(owner,map);
            Use[] preferences=switch(context) {
                case "craft" -> new Use[]{Use.WOODWORK,Use.STORE,Use.REST,Use.GARDEN};
                case "stock","casks" -> new Use[]{Use.STORE,Use.WOODWORK,Use.LAUNDRY,Use.REST};
                case "books","tea" -> new Use[]{Use.TEA,Use.REST,Use.GARDEN,Use.LAUNDRY};
                default -> Use.values();
            };
            Use chosen=null;int start=Math.floorMod((int)candidate.order(),preferences.length);
            for(int n=0;n<preferences.length;n++)if(counts.getOrDefault(preferences[(start+n)%preferences.length],0)<6){chosen=preferences[(start+n)%preferences.length];break;}
            if(chosen==null)continue;
            var planned=build(candidate.origin(),candidate.facing(),chosen,access,owner.id(),context);
            result.add(planned);counts.merge(chosen,1,Integer::sum);
            for(int dx=-1;dx<=SIZE;dx++)for(int dz=-1;dz<=SIZE;dz++)blocked.add(column(candidate.origin().getX()+dx,candidate.origin().getZ()+dz));
            for(var p:access)blocked.add(column(p.getX(),p.getZ()));
        }
        return List.copyOf(result);
    }

    private static boolean clear(GensokyoMapData map,Polygon2D village,Set<Long> blocked,BlockPos origin) {
        if((origin.getX()&15)<1||(origin.getZ()&15)<1||(origin.getX()&15)+SIZE>15||(origin.getZ()&15)+SIZE>15)return false;
        for(int dx=-1;dx<=SIZE;dx++)for(int dz=-1;dz<=SIZE;dz++) {
            int x=origin.getX()+dx,z=origin.getZ()+dz;
            if(!village.contains(x,z)||blocked.contains(column(x,z))||map.heightAt(x,z)!=origin.getY()-1
                    ||map.roads().pavementY(x,z)!=GensokyoMapData.NO_SURFACE||!map.surfaceStateAt(x,z).is(Blocks.GRASS_BLOCK))return false;
        }
        return true;
    }

    private static List<BlockPos> access(GensokyoMapData map,Polygon2D village,Set<Long> blocked,Set<Long> passages,BlockPos origin,Direction facing) {
        var result=new ArrayList<BlockPos>();
        for(int step=0;step<=12;step++) {
            var a=point(origin,facing,2,0).relative(facing,step);
            var b=point(origin,facing,3,0).relative(facing,step);
            boolean reached=true;
            for(var p:List.of(a,b)) {
                if(!village.contains(p.getX(),p.getZ())||map.heightAt(p.getX(),p.getZ())!=origin.getY()-1)return List.of();
                boolean connection=passages.contains(column(p.getX(),p.getZ()))||GensokyoVillageRoads.ordinaryRoad(map,village,p.getX(),p.getZ());
                if(connection&&blocked.contains(column(p.getX(),p.getZ()))&&!passages.contains(column(p.getX(),p.getZ())))return List.of();
                if(!connection && (blocked.contains(column(p.getX(),p.getZ()))||!map.surfaceStateAt(p.getX(),p.getZ()).is(Blocks.GRASS_BLOCK)))return List.of();
                reached&=connection;result.add(p);
            }
            if(reached)return List.copyOf(result);
        }
        return List.of();
    }

    static Planned build(BlockPos origin,Direction facing,Use use,List<BlockPos> access,Identifier owner,String context) {
        var blocks=new LinkedHashMap<BlockPos,BlockState>();
        // Compact household corners leave room for the street and the original larger yards.
        for(int x=2;x<=3;x++)for(int z=0;z<=2;z++)put(blocks,x,-1,z,Blocks.GRAVEL.defaultBlockState());
        var stops=new LinkedHashMap<BlockPos,BlockPos>();
        switch(use) {
            case REST -> {
                for(int z=1;z<=2;z++){put(blocks,0,0,z,bench(Direction.EAST));put(blocks,4,0,z,bench(Direction.WEST));}
                put(blocks,0,0,0,Blocks.FLOWERING_AZALEA.defaultBlockState());put(blocks,4,0,0,Blocks.AZALEA.defaultBlockState());
                for(int y=0;y<3;y++)put(blocks,2,y,4,Blocks.OAK_LOG.defaultBlockState());
                var leaves=Blocks.OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT,true).setValue(BlockStateProperties.DISTANCE,1);
                for(int x=0;x<=4;x++)for(int z=2;z<=4;z++)
                    if(!((x==0||x==4)&&(z==2||z==4)))put(blocks,x,3,z,leaves);
                for(int x=1;x<=3;x++)for(int z=2;z<=4;z++)put(blocks,x,4,z,leaves);
                put(blocks,2,5,3,leaves);
                stops.put(new BlockPos(1,0,2),new BlockPos(0,0,2));stops.put(new BlockPos(3,0,2),new BlockPos(4,0,2));
            }
            case LAUNDRY -> {
                for(int x=0;x<=4;x++)put(blocks,x,2,4,Blocks.BAMBOO_SLAB.defaultBlockState());
                for(int x:new int[]{0,4})for(int y=0;y<2;y++)put(blocks,x,y,4,Blocks.BAMBOO_FENCE.defaultBlockState());
                put(blocks,1,1,4,RDBlocks.NOREN_WHITE.asBlock().defaultBlockState());put(blocks,3,1,4,RDBlocks.NOREN_INDIGO.asBlock().defaultBlockState());
                put(blocks,0,0,1,Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON,3));put(blocks,4,0,2,Blocks.BARREL.defaultBlockState());put(blocks,0,0,3,bench(Direction.EAST));
                stops.put(new BlockPos(1,0,1),new BlockPos(0,0,1));stops.put(new BlockPos(3,0,2),new BlockPos(4,0,2));
            }
            case GARDEN -> {
                for(int x=0;x<=1;x++)for(int z=1;z<=3;z++){put(blocks,x,-1,z,Blocks.FARMLAND.defaultBlockState().setValue(BlockStateProperties.MOISTURE,7));put(blocks,x,0,z,Blocks.CARROTS.defaultBlockState().setValue(BlockStateProperties.AGE_7,7));}
                put(blocks,0,-1,3,Blocks.OAK_SLAB.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE,SlabType.TOP).setValue(BlockStateProperties.WATERLOGGED,true));blocks.remove(new BlockPos(0,0,3));
                put(blocks,4,0,1,Blocks.COMPOSTER.defaultBlockState());put(blocks,4,0,4,Blocks.BARREL.defaultBlockState());
                stops.put(new BlockPos(3,0,1),new BlockPos(4,0,1));stops.put(new BlockPos(2,0,2),new BlockPos(1,0,2));
            }
            case WOODWORK -> {
                for(int x=0;x<=1;x++)for(int z=3;z<=4;z++)for(int y=0;y<2;y++)put(blocks,x,y,z,Blocks.SPRUCE_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS,Direction.Axis.Z));
                put(blocks,0,0,1,Blocks.CRAFTING_TABLE.defaultBlockState());put(blocks,4,0,1,Blocks.STONECUTTER.defaultBlockState());put(blocks,4,0,3,Blocks.STRIPPED_OAK_LOG.defaultBlockState());put(blocks,4,0,4,Blocks.BARREL.defaultBlockState());
                stops.put(new BlockPos(1,0,1),new BlockPos(0,0,1));stops.put(new BlockPos(3,0,3),new BlockPos(4,0,3));
            }
            case STORE -> {
                for(int x:new int[]{0,4})for(int z=3;z<=4;z++)put(blocks,x,0,z,Blocks.BARREL.defaultBlockState());
                for(int x:new int[]{0,4})for(int y=1;y<3;y++)put(blocks,x,y,4,Blocks.SPRUCE_FENCE.defaultBlockState());
                for(int x=0;x<=4;x++)for(int z=3;z<=4;z++)put(blocks,x,3,z,Blocks.SPRUCE_SLAB.defaultBlockState());
                put(blocks,0,0,1,work(WorkshopKind.MERCHANDISE_SHELF));put(blocks,4,0,1,work(WorkshopKind.INGREDIENT_BASKET));
                stops.put(new BlockPos(1,0,1),new BlockPos(0,0,1));stops.put(new BlockPos(3,0,2),new BlockPos(4,0,3));
            }
            case TEA -> {
                put(blocks,0,0,1,work(WorkshopKind.CONNECTED_COUNTER));put(blocks,1,0,1,work(WorkshopKind.CONNECTED_COUNTER));put(blocks,1,1,1,RDBlocks.TEA_SET.asBlock().defaultBlockState());put(blocks,0,1,1,RDBlocks.ANDON.asBlock().defaultBlockState());
                put(blocks,4,0,2,bench(Direction.WEST));put(blocks,4,0,3,bench(Direction.WEST));put(blocks,0,0,4,Blocks.FLOWERING_AZALEA.defaultBlockState());put(blocks,4,0,0,Blocks.AZALEA.defaultBlockState());
                stops.put(new BlockPos(2,0,1),new BlockPos(1,0,1));stops.put(new BlockPos(3,0,2),new BlockPos(4,0,2));
            }
        }
        var local=blocks.entrySet().stream().map(e->new GensokyoVillageDecorations.Prop(origin.offset(e.getKey()),e.getValue())).toList();
        var group=GensokyoVillageDecorations.orient(Identifier.parse("reverie_dreams:commons_"+origin.getX()+"_"+origin.getZ()),"commons_"+use.name().toLowerCase(Locale.ROOT),origin,local,SIZE,SIZE,facing,false);
        var visits=new LinkedHashMap<BlockPos,BlockPos>();
        stops.forEach((stop,fixture)->visits.put(point(origin,facing,stop.getX(),stop.getZ()),point(origin,facing,fixture.getX(),fixture.getZ())));
        return new Planned(new Site(origin,facing,owner,context,use,List.copyOf(visits.keySet()),access),group,Map.copyOf(visits));
    }

    static BlockPos point(BlockPos origin,Direction facing,int x,int z) {
        return origin.offset(switch(facing){case EAST->SIZE-1-z;case SOUTH->SIZE-1-x;case WEST->z;default->x;},0,
                switch(facing){case EAST->x;case SOUTH->SIZE-1-z;case WEST->SIZE-1-x;default->z;});
    }
    private static void put(Map<BlockPos,BlockState> blocks,int x,int y,int z,BlockState state){blocks.put(new BlockPos(x,y,z),state);}
    private static BlockState work(WorkshopKind kind){return RDJapaneseSet2Blocks.get(kind).asBlock().defaultBlockState();}
    private static BlockState bench(Direction facing){return work(WorkshopKind.SHOP_BENCH).setValue(BlockStateProperties.HORIZONTAL_FACING,facing);}
    private static long column(int x,int z){return BlockPos.asLong(x,0,z);}
    private static double distance(BoundingBox box,BlockPos p) {
        int dx=Math.max(0,Math.max(box.minX()-p.getX(),p.getX()-box.maxX()));
        int dz=Math.max(0,Math.max(box.minZ()-p.getZ(),p.getZ()-box.maxZ()));
        return (double)dx*dx+(double)dz*dz;
    }
    private GensokyoVillageCommons() {}
}
