package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopKind;
import cc.thonly.reverie_dreams.mixin.accessor.StructureTemplateAccessor;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseSet2Blocks;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.region.Polygon2D;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.RandomSupport;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Whole-village uses follow actual entrances and nearby trades, rather than random street litter. */
final class GensokyoVillageFrontages {
    record Entrance(Identifier house,BlockPos door,Direction outward,String use) {}
    record Plan(List<GensokyoVillageDecorations.Group> groups,List<Entrance> entrances,Set<Long> passages,
                Map<Identifier,String> uses,Set<Long> occupied,Map<BlockPos,BlockPos> marketPosts,Map<BlockPos,BlockPos> visits) {}

    static Plan plan(ServerLevel level,GensokyoMapData map,List<GensokyoMapData.Anchor> houses,
                     Map<Identifier,BoundingBox> bounds,Polygon2D village,Set<Long> existingPassages,Set<Long> reserved, GensokyoVillageRiverStreet riverStreet) {
        var occupied=new HashSet<Long>(reserved);
        var headBlocked=new HashSet<Long>();
        var upperHeadBlocked=new HashSet<Long>();
        var authoredVolume=new HashSet<BlockPos>();
        var water=new HashSet<Long>();
        var passages=new HashSet<>(existingPassages);
        var authored=new LinkedHashMap<Identifier,GensokyoMapData.Anchor>();
        for(var a:houses)authored.put(a.id(),a);
        for(var a:map.anchors())if(a.template()!=null && bounds.containsKey(a.id()))authored.put(a.id(),a);
        var ordinary=new HashSet<>(houses.stream().map(GensokyoMapData.Anchor::id).toList());
        var doors=new ArrayList<Entrance>();
        var homes = new ArrayList<BlockPos>();
        var uses=new TreeMap<Identifier,String>();
        for(var a:authored.values()) {
            var box=bounds.get(a.id());
            if(box==null || !village.contains(box.getCenter().getX(),box.getCenter().getZ()))continue;
            if(!ordinary.contains(a.id()) && GensokyoVillageStreetPacking.isProtectedBuilding(a))
                for(int x=box.minX();x<=box.maxX();x++)for(int z=box.minZ();z<=box.maxZ();z++)occupied.add(column(x,z));
            var palettes=((StructureTemplateAccessor)level.getStructureManager().getOrCreate(a.template())).reverie$getPalettes();
            if(palettes.isEmpty())continue;
            var rotation=Rotation.valueOf(a.rotation());var mirror=Mirror.valueOf(a.mirror());
            for (var bed : HumanResidenceSpawns.beds(a, palettes.getFirst().blocks()))
                homes.add(StructureTemplate.transform(bed.head().subtract(a.pos()), mirror, rotation, BlockPos.ZERO).offset(a.pos()));
            for(var b:palettes.getFirst().blocks()) {
                var p=StructureTemplate.transform(b.pos(),mirror,rotation,BlockPos.ZERO).offset(a.pos());
                if(b.state().is(Blocks.WATER) && p.getY()>=GensokyoVillageHeight.ground(map)-5)
                    water.add(column(p.getX(),p.getZ()));
                if(!b.state().isAir() && p.getY()>=GensokyoVillageHeight.ground(map)+1 && p.getY()<=GensokyoVillageHeight.ground(map)+5)authoredVolume.add(p);
                if(!b.state().isAir() && p.getY()>GensokyoVillageHeight.ground(map) && p.getY()<=GensokyoVillageHeight.ground(map)+4)occupied.add(column(p.getX(),p.getZ()));
                if(!b.state().isAir() && !(b.state().getBlock() instanceof DoorBlock)) {
                    if(p.getY()==GensokyoVillageHeight.ground(map)+2)headBlocked.add(column(p.getX(),p.getZ()));
                    if(p.getY()==GensokyoVillageHeight.ground(map)+3)upperHeadBlocked.add(column(p.getX(),p.getZ()));
                }
                if(p.getY()==GensokyoVillageHeight.ground(map) && !b.state().isAir() && !b.state().is(Blocks.GRASS_BLOCK)
                        && !b.state().is(Blocks.DIRT))occupied.add(column(p.getX(),p.getZ()));
                if(!(b.state().getBlock() instanceof DoorBlock) || b.state().getValue(DoorBlock.HALF)!=DoubleBlockHalf.LOWER
                        || p.getY()<GensokyoVillageHeight.ground(map)+1 || p.getY()>GensokyoVillageHeight.ground(map)+2)continue;
                String use=use(a,map);
                var state=b.state().mirror(mirror).rotate(rotation);
                doors.add(new Entrance(a.id(),p,state.getValue(DoorBlock.FACING),use));uses.put(a.id(),use);
            }
        }
        var entrances=new ArrayList<Entrance>();
        for(var door:doors) {
            for(var outward:List.of(door.outward,door.outward.getOpposite())) {
                boolean road=false;
                for(int step=1;step<=14;step++) {
                    var p=door.door.relative(outward,step);
                    var box=bounds.get(door.house);
                    boolean inside=p.getX()>=box.minX()&&p.getX()<=box.maxX()&&p.getZ()>=box.minZ()&&p.getZ()<=box.maxZ();
                    if(!village.contains(p.getX(),p.getZ()) || map.heightAt(p.getX(),p.getZ())!=GensokyoVillageHeight.ground(map)
                            || !map.surfaceStateAt(p.getX(),p.getZ()).getFluidState().isEmpty()
                            || headBlocked.contains(column(p.getX(),p.getZ()))
                            || (door.door.getY()>GensokyoVillageHeight.ground(map)+1 && upperHeadBlocked.contains(column(p.getX(),p.getZ())))
                            || (!inside && occupied.contains(column(p.getX(),p.getZ()))))break;
                    if(map.roads().pavementY(p.getX(),p.getZ())==GensokyoVillageHeight.ground(map)){road=true;break;}
                }
                // Thresholds without a direct road still retain their immediate approach.
                for(int step=0;step<=(road?14:2);step++) {
                    var p=door.door.relative(outward,step);
                    for(int side=-1;side<=1;side++) {
                        var q=p.relative(outward.getClockWise(),side);passages.add(column(q.getX(),q.getZ()));
                    }
                    if(step>0 && map.roads().pavementY(p.getX(),p.getZ())==GensokyoVillageHeight.ground(map))break;
                }
                if(road)entrances.add(new Entrance(door.house,door.door,outward,door.use));
            }
        }
        occupied.addAll(passages);
        entrances.sort(Comparator.comparing((Entrance e)->e.house.toString()).thenComparingLong(e->e.door.asLong()));
        var result=new ArrayList<GensokyoVillageDecorations.Group>();
        var marketPosts = new HashMap<BlockPos,BlockPos>();
        result.addAll(GensokyoVillageStalls.plan(level,map,village,bounds,occupied,passages,authoredVolume,homes,marketPosts));
        var visits = new LinkedHashMap<BlockPos,BlockPos>();
        var scenes = VillageDailyScenes.plan(level,map,village,bounds,occupied,passages,entrances,water,authoredVolume,riverStreet,visits);
        result.addAll(scenes);
        result.addAll(GensokyoVillagePiles.plan(map,village,bounds,occupied,passages));
        var served=new HashSet<Identifier>();
        for(var scene:scenes) served.add(scene.house());
        for(var e:entrances) {
            if(served.contains(e.house))continue;
            if(furnish(e,level.getSeed(),map,village,occupied,result))served.add(e.house);
        }
        var furnished=new HashSet<>(result.stream().map(GensokyoVillageDecorations.Group::house).toList());
        for(var house:houses.stream().sorted(Comparator.comparing(a->a.id().toString())).toList()) {
            if(furnished.contains(house.id())||GensokyoVillageQuarter.house(house))continue;
            var box=bounds.get(house.id());
            if(box==null)continue;
            String use=use(house,map);uses.put(house.id(),use);
            boolean placed=false;
            // Recessed or turning entrances keep their protected path; use the open street-facing side yard.
            for(var outward:Direction.Plane.HORIZONTAL) {
                    var edge=new BlockPos(outward==Direction.WEST?box.minX():outward==Direction.EAST?box.maxX():box.getCenter().getX(),GensokyoVillageHeight.ground(map)+1,
                            outward==Direction.NORTH?box.minZ():outward==Direction.SOUTH?box.maxZ():box.getCenter().getZ());
                    boolean reachesStreet=false;
                    for(int step=1;step<=10;step++) {
                        var p=edge.relative(outward,step);
                        if(map.heightAt(p.getX(),p.getZ())!=GensokyoVillageHeight.ground(map)||!map.surfaceStateAt(p.getX(),p.getZ()).getFluidState().isEmpty())break;
                        if(map.roads().pavementY(p.getX(),p.getZ())==GensokyoVillageHeight.ground(map)){reachesStreet=true;break;}
                    }
                    if(!reachesStreet)continue;
                    var e=new Entrance(house.id(),edge,outward,use);
                    if(furnish(e,level.getSeed(),map,village,occupied,result))placed=true;
                    if(placed)break;
            }
        }
        riverStreet.arrange(map, village, occupied, result);
        return new Plan(List.copyOf(result),List.copyOf(entrances),Set.copyOf(passages),Map.copyOf(uses),occupied,Map.copyOf(marketPosts),Map.copyOf(visits));
    }

    // Fill only leftover strips after yards, lights and market approaches have been reserved.
    static List<GensokyoVillageDecorations.Group> sideStands(Plan plan, GensokyoMapData map,
            Polygon2D village, Set<Long> occupied, long seed) {
        var served = new HashSet<Identifier>();
        for (var group : plan.groups()) served.add(group.house());
        var candidates = new ArrayList<>(plan.entrances());
        candidates.sort(Comparator.comparingLong(e -> RandomSupport.mixStafford13(
                seed ^ GensokyoVillageHeight.seedPosition(map,e.door).asLong())));
        var result = new ArrayList<GensokyoVillageDecorations.Group>();
        for (var e : candidates) {
            if (served.contains(e.house) || result.stream().anyMatch(g -> g.origin().distSqr(e.door) < 48 * 48)) continue;
            for (int side : new int[]{1,-1}) {
                if (place(e,side,true,seed,map,village,occupied,result,plan.groups())) {
                    served.add(e.house);
                    break;
                }
            }
            if (result.size() == 10) break;
        }
        return result;
    }

    private static boolean furnish(Entrance e,long seed,GensokyoMapData map,Polygon2D village,
                                   Set<Long> occupied,List<GensokyoVillageDecorations.Group> result) {
        // Neighbours retain related uses without requiring every doorway to repeat the same scene.
        String[] uses=switch(e.use) {
            case "home"->new String[]{"home","garden"};
            case "rest"->new String[]{"rest","garden"};
            case "tea"->new String[]{"tea","rest","garden"};
            case "books"->new String[]{"rest","garden"};
            case "craft","casks","food"->new String[]{e.use,"stock"};
            default->new String[]{e.use};
        };
        int side=RandomSource.create(seed^GensokyoVillageHeight.seedPosition(map,e.door).asLong()).nextBoolean()?1:-1;
        for(String use:uses)for(boolean compact:new boolean[]{false,true})for(int s:new int[]{side,-side})
            if(place(new Entrance(e.house,e.door,e.outward,use),s,compact,seed,map,village,occupied,result,List.of()))return true;
        return false;
    }

    private static boolean place(Entrance e,int side,boolean compact,long seed,GensokyoMapData map,Polygon2D village,
                                 Set<Long> occupied,List<GensokyoVillageDecorations.Group> result,
                                 List<GensokyoVillageDecorations.Group> existing) {
        for(int forward=1;forward<=4;forward++)for(int lateral=2;lateral<=6;lateral++) {
            var center=e.door.relative(e.outward,forward);
            boolean pastRoad=false;
            for(int f=1;f<=forward;f++) {
                var p=e.door.relative(e.outward,f);
                if(map.roads().pavementY(p.getX(),p.getZ())!=GensokyoMapData.NO_SURFACE){pastRoad=true;break;}
            }
            if(pastRoad)continue;
            var origin=center.relative(e.outward.getClockWise(),side*lateral).atY(GensokyoVillageHeight.ground(map)+1);
            var group=scene(e.house,e.use,origin,e.outward,compact,seed^GensokyoVillageHeight.seedPosition(map,e.door).asLong());
            if(result.stream().anyMatch(g->g.theme().startsWith("front_")
                    && family(g.theme()).equals(family(group.theme())) && distance(g,group)<24))continue;
            if(!clear(map,village,occupied,group))continue;
            if(existing.stream().anyMatch(g -> g.theme().startsWith("front_")
                    && family(g.theme()).equals(family(group.theme())) && distance(g,group)<16))continue;
            result.add(group);reserve(occupied,group);return true;
        }
        return false;
    }

    private static String family(String theme){return theme.equals("front_garden")?"front_flowers":theme;}
    private static double distance(GensokyoVillageDecorations.Group a,GensokyoVillageDecorations.Group b) {
        return Math.hypot(a.origin().getX()+a.width()/2.0-b.origin().getX()-b.width()/2.0,
                a.origin().getZ()+a.depth()/2.0-b.origin().getZ()-b.depth()/2.0);
    }

    static boolean clear(GensokyoMapData map,Polygon2D village,Set<Long> occupied,GensokyoVillageDecorations.Group g) {
        for(int x=0;x<g.width();x++)for(int z=0;z<g.depth();z++) {
            int xx=g.origin().getX()+x,zz=g.origin().getZ()+z;
            if(!village.contains(xx,zz)||occupied.contains(column(xx,zz))||map.heightAt(xx,zz)!=GensokyoVillageHeight.ground(map)
                    ||!map.surfaceStateAt(xx,zz).is(Blocks.GRASS_BLOCK)
                    ||map.roads().pavementY(xx,zz)!=GensokyoMapData.NO_SURFACE
                    ||!ChunkPos.containing(g.origin()).equals(new ChunkPos(xx>>4,zz>>4)))return false;
        }
        return true;
    }

    static void reserve(Set<Long> occupied,GensokyoVillageDecorations.Group g) {
        for(int x=-1;x<=g.width();x++)for(int z=-1;z<=g.depth();z++)occupied.add(column(g.origin().getX()+x,g.origin().getZ()+z));
    }

    static String use(GensokyoMapData.Anchor house,GensokyoMapData map) {
        String own=trade(house.template().getPath());
        if(own!=null)return own;
        GensokyoMapData.Anchor nearest=null;double distance=72*72;
        for(var a:map.anchors()) {
            if(a.template()==null || !a.id().getPath().startsWith("human_village_"))continue;
            String role=trade(a.template().getPath());if(role==null || role.equals("home"))continue;
            double d=house.pos().distSqr(a.pos());if(d<distance){distance=d;nearest=a;}
        }
        // A trade neighborhood mixes related household support with its primary storefronts.
        int choice=Math.floorMod(house.id().hashCode(),4);
        if(nearest!=null && choice<2)return trade(nearest.template().getPath());
        return switch(choice){case 0->"food";case 1->"flowers";default->"home";};
    }

    private static String trade(String p) {
        if(p.contains("suzunaan")||p.contains("terakoya")||p.contains("curio"))return "books";
        if(p.contains("carpenter")||p.contains("smithy")||p.contains("work_live")||p.contains("workshop"))return "craft";
        if(p.contains("brewery")||p.contains("miso")||p.contains("tavern")||p.contains("geidontei"))return "casks";
        if(p.contains("tea_house")||p.contains("restaurant")||p.contains("cart")||p.contains("seiran"))return "tea";
        if(p.contains("florist"))return "flowers";
        if(p.contains("warehouse")||p.contains("granary")||p.contains("boat_house")||p.contains("docks"))return "stock";
        if(p.contains("shop")||p.contains("corner_goods"))return "stock";
        if(p.contains("bathhouse")||p.contains("dojo")||p.contains("hieda"))return "rest";
        return null;
    }

    static GensokyoVillageDecorations.Group scene(Identifier owner,String use,BlockPos origin,Direction facing,boolean compact,long seed) {
        int width=compact?3:5,depth=compact?1:3;
        int variant=RandomSource.create(seed^owner.hashCode()).nextInt(3);
        var blocks=new LinkedHashMap<BlockPos,BlockState>();
        for(int x=0;x<width;x++)for(int z=0;z<depth;z++)
            if(z==0 || x==1 || x==2)put(blocks,x,-1,z,(z==0?Blocks.ANDESITE:Blocks.PACKED_MUD).defaultBlockState());
        switch(use) {
            case "food" -> {
                put(blocks,0,0,0,Blocks.MELON.defaultBlockState());
                put(blocks,1,0,0,work(WorkshopKind.INGREDIENT_BASKET));
                put(blocks,2,0,0,Blocks.PUMPKIN.defaultBlockState());
                if(!compact){put(blocks,3,0,0,work(WorkshopKind.MERCHANDISE_SHELF));put(blocks,4,0,0,Blocks.COMPOSTER.defaultBlockState());put(blocks,1,0,2,work(WorkshopKind.CONNECTED_COUNTER));put(blocks,2,0,2,work(WorkshopKind.CONNECTED_COUNTER));}
            }
            case "stock" -> {
                put(blocks,0,0,0,work(WorkshopKind.MERCHANDISE_SHELF));put(blocks,1,0,0,RDBlocks.WOODEN_BOX.chestBlock().asBlock().defaultBlockState());put(blocks,2,0,0,work(WorkshopKind.INGREDIENT_BASKET));
                if(!compact){put(blocks,3,0,0,Blocks.BARREL.defaultBlockState());put(blocks,4,0,0,work(WorkshopKind.MERCHANDISE_SHELF));put(blocks,0,0,2,work(WorkshopKind.CONNECTED_COUNTER));put(blocks,1,0,2,work(WorkshopKind.CONNECTED_COUNTER));}
            }
            case "craft" -> {
                put(blocks,0,0,0,Blocks.CRAFTING_TABLE.defaultBlockState());put(blocks,1,0,0,Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS,Direction.Axis.X));put(blocks,2,0,0,Blocks.BARREL.defaultBlockState());
                if(!compact){put(blocks,3,0,0,Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS,Direction.Axis.X));put(blocks,4,0,0,work(WorkshopKind.INGREDIENT_BASKET));put(blocks,0,0,2,Blocks.CRAFTING_TABLE.defaultBlockState());put(blocks,4,0,2,Blocks.COMPOSTER.defaultBlockState());}
            }
            case "casks" -> {
                put(blocks,0,0,0,work(WorkshopKind.SAKE_CASK_RACK));put(blocks,1,0,0,Blocks.BARREL.defaultBlockState());put(blocks,2,0,0,work(WorkshopKind.INGREDIENT_BASKET));
                if(!compact){put(blocks,3,0,0,work(WorkshopKind.SAKE_CASK_RACK));put(blocks,4,0,0,Blocks.BARREL.defaultBlockState());put(blocks,1,0,2,work(WorkshopKind.CONNECTED_COUNTER));}
            }
            case "tea" -> {
                put(blocks,0,1,0,RDBlocks.TEA_SET.asBlock().defaultBlockState());
                put(blocks,0,0,0,work(WorkshopKind.CONNECTED_COUNTER));put(blocks,1,0,0,work(WorkshopKind.SHOP_BENCH));put(blocks,2,0,0,RDBlocks.ANDON.asBlock().defaultBlockState());
                if(!compact){put(blocks,3,0,0,work(WorkshopKind.INGREDIENT_BASKET));put(blocks,4,0,0,work(WorkshopKind.SAKE_CASK_RACK));put(blocks,0,0,2,work(WorkshopKind.SHOP_BENCH));put(blocks,1,0,2,work(WorkshopKind.SHOP_BENCH));}
            }
            case "rest" -> {
                int seats=variant==1?1:2;
                for(int x=0;x<seats;x++)put(blocks,x,0,0,work(WorkshopKind.SHOP_BENCH));
                put(blocks,2,0,0,switch(variant){case 0->RDBlocks.ANDON.asBlock().defaultBlockState();case 1->work(WorkshopKind.FLOWER_VASE);default->Blocks.POTTED_FERN.defaultBlockState();});
                if(!compact){
                    put(blocks,4,0,0,variant==0?Blocks.FLOWERING_AZALEA.defaultBlockState():Blocks.AZALEA.defaultBlockState());
                    if(variant==2)put(blocks,0,0,2,work(WorkshopKind.FUMIZUKUE));
                }
            }
            case "flowers","garden" -> {
                put(blocks,0,0,0,Blocks.AZALEA.defaultBlockState());put(blocks,1,0,0,Blocks.FLOWERING_AZALEA.defaultBlockState());put(blocks,2,0,0,Blocks.POTTED_FERN.defaultBlockState());
                if(!compact){put(blocks,3,0,0,work(WorkshopKind.FLOWER_VASE));put(blocks,4,0,0,Blocks.FLOWERING_AZALEA.defaultBlockState());put(blocks,0,0,2,work(WorkshopKind.SHOP_BENCH));}
            }
            default -> {
                if(variant==0) {
                    put(blocks,0,0,0,Blocks.SPRUCE_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS,Direction.Axis.X));
                    put(blocks,1,0,0,Blocks.SPRUCE_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS,Direction.Axis.X));put(blocks,2,0,0,Blocks.COMPOSTER.defaultBlockState());
                } else if(variant==1) {
                    put(blocks,0,0,0,Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON,3));
                    put(blocks,2,0,0,work(WorkshopKind.INGREDIENT_BASKET));
                } else {
                    put(blocks,0,0,0,Blocks.STRIPPED_BIRCH_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS,Direction.Axis.X));
                    put(blocks,1,0,0,Blocks.BARREL.defaultBlockState());put(blocks,2,0,0,Blocks.POTTED_FERN.defaultBlockState());
                }
                if(!compact){put(blocks,4,0,0,work(WorkshopKind.INGREDIENT_BASKET));put(blocks,4,0,2,Blocks.AZALEA.defaultBlockState());}
            }
        }
        for(var e:List.copyOf(blocks.entrySet()))if(e.getValue().is(Blocks.AZALEA)||e.getValue().is(Blocks.FLOWERING_AZALEA))
            blocks.put(e.getKey().below(),Blocks.GRASS_BLOCK.defaultBlockState());
        var props=blocks.entrySet().stream().map(e->new GensokyoVillageDecorations.Prop(origin.offset(e.getKey()),e.getValue())).toList();
        return GensokyoVillageDecorations.orient(owner,"front_"+use,origin,props,width,depth,facing,RandomSource.create(seed).nextBoolean());
    }

    private static BlockState work(WorkshopKind kind){return RDJapaneseSet2Blocks.get(kind).asBlock().defaultBlockState();}
    private static void put(Map<BlockPos,BlockState> b,int x,int y,int z,BlockState s){b.put(new BlockPos(x,y,z),s);}
    private static long column(int x,int z){return BlockPos.asLong(x,0,z);}
}
