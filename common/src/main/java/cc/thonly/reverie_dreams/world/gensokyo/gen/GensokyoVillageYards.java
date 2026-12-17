package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.region.Polygon2D;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import java.util.*;

/** Complete small plots share the same reservations and atomic chunk writes as house furnishings. */
final class GensokyoVillageYards {
    private record Site(int x,int z,int width,int depth,Direction entrance,long order) {}

    static List<GensokyoVillageDecorations.Group> plan(GensokyoMapData map, Polygon2D village,
            List<GensokyoMapData.Anchor> houses, Map<Identifier,BoundingBox> bounds,
            Set<Long> occupied,Set<Long> passages,long seed) {
        if(houses.isEmpty())return List.of();
        int minX=houses.stream().map(a->bounds.get(a.id())).filter(Objects::nonNull).mapToInt(BoundingBox::minX).min().orElse(0);
        int maxX=houses.stream().map(a->bounds.get(a.id())).filter(Objects::nonNull).mapToInt(BoundingBox::maxX).max().orElse(-1);
        int minZ=houses.stream().map(a->bounds.get(a.id())).filter(Objects::nonNull).mapToInt(BoundingBox::minZ).min().orElse(0);
        int maxZ=houses.stream().map(a->bounds.get(a.id())).filter(Objects::nonNull).mapToInt(BoundingBox::maxZ).max().orElse(-1);
        var candidates=new ArrayList<Site>();
        for(int x=minX;x<=maxX;x++) for(int z=minZ;z<=maxZ;z++) {
            if(occupied.contains(column(x,z)) || !village.contains(x,z))continue;
            for(int[] size:List.of(new int[]{8,9},new int[]{7,8},new int[]{6,7},new int[]{5,6},new int[]{5,5})) {
                int w=size[0],d=size[1];
                // The entire yard, including its boundary, stays within one chunk.
                if((x&15)<1 || (z&15)<1 || (x&15)+w>15 || (z&15)+d>15)continue;
                if(!clear(map,village,occupied,x,z,w,d))continue;
                Direction entrance=entrance(map,occupied,passages,x,z,w,d);
                if(entrance==null)continue;
                candidates.add(new Site(x,z,w,d,entrance,Mth.getSeed(GensokyoVillageHeight.seedPosition(map,new BlockPos(x,GensokyoVillageHeight.ground(map),z)))^seed));break;
            }
        }
        candidates.sort(Comparator.<Site>comparingInt(s->-s.width*s.depth).thenComparingLong(Site::order));
        var result=new ArrayList<GensokyoVillageDecorations.Group>();
        for(var s:candidates) {
            if(result.stream().anyMatch(g->Math.abs(g.origin().getX()-s.x)+Math.abs(g.origin().getZ()-s.z)<14))continue;
            if(!clear(map,village,occupied,s.x,s.z,s.width,s.depth))continue;
            if(entrance(map,occupied,passages,s.x,s.z,s.width,s.depth)!=s.entrance)continue;
            var owner=houses.stream().min(Comparator.comparingDouble(a->a.pos().distSqr(new BlockPos(s.x,GensokyoVillageHeight.ground(map),s.z)))).orElseThrow();
            String use=GensokyoVillageFrontages.use(owner,map);
            String[] themes=switch(use) {
                case "craft"->new String[]{"yard_woodshed","yard_work"};
                case "stock","casks"->new String[]{"yard_store","yard_woodshed","yard_rest"};
                case "books"->new String[]{"yard_reading","yard_flower"};
                case "tea"->new String[]{"yard_tea","yard_rest","yard_flower"};
                case "flowers","garden"->new String[]{"yard_flower","yard_garden"};
                case "rest"->new String[]{"yard_rest","yard_flower"};
                default->new String[]{"yard_garden","yard_wash","yard_woodshed"};
            };
            int first=Math.floorMod((int)s.order,themes.length);String theme=null;
            for(int i=0;i<themes.length;i++) {
                String next=themes[(first+i)%themes.length];
                if(result.stream().noneMatch(g->g.theme().equals(next) && Math.abs(g.origin().getX()-s.x)+Math.abs(g.origin().getZ()-s.z)<32)){theme=next;break;}
            }
            if(theme==null)theme=themes[first];
            var group=build(s,theme,map);result.add(group);
            for(int dx=-1;dx<=s.width;dx++)for(int dz=-1;dz<=s.depth;dz++)occupied.add(column(s.x+dx,s.z+dz));
            // Keep the short entrance strip clear for both existing and later furnishings.
            BlockPos gate=gate(s,map);for(int step=0;step<=6;step++) {
                var p=gate.relative(s.entrance,step);long key=column(p.getX(),p.getZ());occupied.add(key);
                if(passages.contains(key)||map.roads().pavementY(p.getX(),p.getZ())==GensokyoVillageHeight.ground(map))break;
            }
        }
        var gardens=new ArrayList<Site>();
        for(int x=minX;x<=maxX;x+=2)for(int z=minZ;z<=maxZ;z+=2)for(int[] size:List.of(new int[]{3,4},new int[]{4,3})) {
            int w=size[0],d=size[1];
            if((x&15)<1||(z&15)<1||(x&15)+w>15||(z&15)+d>15)continue;
            if(!clear(map,village,occupied,x,z,w,d))continue;
            var direction=entrance(map,occupied,passages,x,z,w,d);
            if(direction!=null && (direction.getAxis()==Direction.Axis.X)==(w==4))
                gardens.add(new Site(x,z,w,d,direction,Mth.getSeed(GensokyoVillageHeight.seedPosition(map,new BlockPos(x,GensokyoVillageHeight.ground(map),z)))^seed));
        }
        gardens.sort(Comparator.comparingLong(Site::order));
        var treeOrigins=new ArrayList<BlockPos>();
        for(var site:gardens) {
            if(treeOrigins.stream().anyMatch(p->Math.abs(p.getX()-site.x)+Math.abs(p.getZ()-site.z)<18))continue;
            if(!clear(map,village,occupied,site.x,site.z,site.width,site.depth)
                    ||entrance(map,occupied,passages,site.x,site.z,site.width,site.depth)!=site.entrance)continue;
            var origin=new BlockPos(site.x,GensokyoVillageHeight.ground(map)+1,site.z);
            var owner=houses.stream().min(Comparator.comparingDouble(a->a.pos().distSqr(origin))).orElseThrow();
            if(!Set.of("home","books","flowers","rest").contains(GensokyoVillageFrontages.use(owner,map)))continue;
            boolean gateView=map.anchors().stream().filter(a->a.template()!=null&&a.template().getPath().endsWith("human_village_gate"))
                    .map(a->bounds.get(a.id())).filter(Objects::nonNull)
                    .anyMatch(b->Math.max(Math.max(b.minX()-site.x,site.x-b.maxX()),0)
                            +Math.max(Math.max(b.minZ()-site.z,site.z-b.maxZ()),0)<18);
            if(gateView)continue;
            var group=pocket(owner.id(),origin,site.entrance,seed);result.add(group);
            GensokyoVillageFrontages.reserve(occupied,group);treeOrigins.add(origin);
            var gate=gate(site,map);
            for(int step=0;step<=6;step++) {
                var p=gate.relative(site.entrance,step);long key=column(p.getX(),p.getZ());occupied.add(key);
                if(passages.contains(key)||map.roads().pavementY(p.getX(),p.getZ())==GensokyoVillageHeight.ground(map))break;
            }
        }
        return List.copyOf(result);
    }

    private static GensokyoVillageDecorations.Group pocket(net.minecraft.resources.Identifier owner,BlockPos origin,Direction facing,long seed) {
        var blocks=new LinkedHashMap<BlockPos,BlockState>();
        for(int x=0;x<3;x++)for(int z=0;z<4;z++)put(blocks,x,-1,z,Blocks.GRASS_BLOCK.defaultBlockState());
        for(int y=0;y<3;y++)put(blocks,1,y,1,Blocks.OAK_LOG.defaultBlockState());
        var leaves=Blocks.OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT,true).setValue(BlockStateProperties.DISTANCE,1);
        for(int x=0;x<3;x++)for(int z=0;z<3;z++)put(blocks,x,3,z,leaves);
        for(int x=0;x<3;x++)for(int z=0;z<3;z++)if(x==1||z==1)put(blocks,x,4,z,leaves);
        put(blocks,0,-1,3,Blocks.GRAVEL.defaultBlockState());put(blocks,1,-1,3,Blocks.GRAVEL.defaultBlockState());
        put(blocks,0,0,3,work(cc.thonly.reverie_dreams.block.decor.workshop.WorkshopKind.SHOP_BENCH));
        put(blocks,2,0,3,cc.thonly.reverie_dreams.registry.content.block.RDBlocks.ANDON.asBlock().defaultBlockState());
        var props=blocks.entrySet().stream().map(e->new GensokyoVillageDecorations.Prop(origin.offset(e.getKey()),e.getValue())).toList();
        return GensokyoVillageDecorations.orient(owner,"yard_tree",origin,props,3,4,facing,(seed^origin.asLong())%2==0);
    }

    private static boolean clear(GensokyoMapData map,Polygon2D village,Set<Long> occupied,int x,int z,int w,int d) {
        for(int dx=-1;dx<=w;dx++)for(int dz=-1;dz<=d;dz++) {
            int xx=x+dx,zz=z+dz;
            if(!village.contains(xx,zz)||occupied.contains(column(xx,zz))||map.heightAt(xx,zz)!=GensokyoVillageHeight.ground(map)
                    ||map.roads().pavementY(xx,zz)!=GensokyoMapData.NO_SURFACE
                    ||!map.surfaceStateAt(xx,zz).is(Blocks.GRASS_BLOCK))return false;
        }
        return true;
    }

    private static Direction entrance(GensokyoMapData map,Set<Long> occupied,Set<Long> passages,int x,int z,int w,int d) {
        for(var side:Direction.Plane.HORIZONTAL) {
            var s=new Site(x,z,w,d,side,0);var gate=gate(s,map);
            for(int step=1;step<=6;step++) {
                var p=gate.relative(side,step);long key=column(p.getX(),p.getZ());
                if(passages.contains(key)||map.roads().pavementY(p.getX(),p.getZ())==GensokyoVillageHeight.ground(map))return side;
                if(occupied.contains(key)||map.heightAt(p.getX(),p.getZ())!=GensokyoVillageHeight.ground(map)||!map.surfaceStateAt(p.getX(),p.getZ()).getFluidState().isEmpty()){break;}
            }
        }
        return null;
    }

    private static BlockPos gate(Site s,GensokyoMapData map) {
        return new BlockPos(s.x+(s.entrance==Direction.WEST?0:s.entrance==Direction.EAST?s.width-1:s.width/2),GensokyoVillageHeight.ground(map)+1,
                s.z+(s.entrance==Direction.NORTH?0:s.entrance==Direction.SOUTH?s.depth-1:s.depth/2));
    }

    private static GensokyoVillageDecorations.Group build(Site s,String theme,GensokyoMapData map) {
        // Author north-facing, then rotate into the selected open entrance.
        boolean turn=s.entrance.getAxis()==Direction.Axis.X;
        int w=turn?s.depth:s.width,d=turn?s.width:s.depth;
        var blocks=new LinkedHashMap<BlockPos,BlockState>();
        for(int x=0;x<w;x++)for(int z=0;z<d;z++)put(blocks,x,-1,z,Blocks.GRAVEL.defaultBlockState());
        for(int x=0;x<w;x++)for(int z=0;z<d;z++)if(x==0||z==0||x==w-1||z==d-1) {
            if(z==0 && (x==w/2||x==w/2-1))continue;
            put(blocks,x,0,z,Blocks.OAK_FENCE.defaultBlockState());
        }
        switch(theme) {
            case "yard_garden" -> {
                // Two planted beds flank a walkable gravel aisle; one source irrigates both.
                for(int x=1;x<w-1;x++)for(int z=2;z<d-1;z++) {
                    if(x==w/2 || x==w/2-1)continue;
                    put(blocks,x,-1,z,Blocks.FARMLAND.defaultBlockState().setValue(BlockStateProperties.MOISTURE,7));
                    put(blocks,x,0,z,Blocks.CARROTS.defaultBlockState().setValue(CropBlock.AGE,7));
                }
                put(blocks,1,-1,d/2,Blocks.WATER.defaultBlockState());blocks.remove(new BlockPos(1,0,d/2));
                put(blocks,w-2,-1,d/2,Blocks.WATER.defaultBlockState());blocks.remove(new BlockPos(w-2,0,d/2));
                put(blocks,1,0,1,Blocks.COMPOSTER.defaultBlockState());
            }
            case "yard_woodshed" -> {
                for(int x:new int[]{1,w-2})for(int z:new int[]{d-4,d-2})for(int y=0;y<=2;y++)put(blocks,x,y,z,Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState());
                for(int x=1;x<w-1;x++)for(int z=d-4;z<=d-2;z++)put(blocks,x,3,z,Blocks.SPRUCE_SLAB.defaultBlockState());
                for(int x=2;x<w-2;x++)for(int z=d-3;z<=d-2;z++)for(int y=0;y<=1;y++)put(blocks,x,y,z,Blocks.SPRUCE_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS,Direction.Axis.Z));
            }
            case "yard_wash" -> {
                for(int x=1;x<w-1;x++) {
                    put(blocks,x,3,d-1,Blocks.BAMBOO_SLAB.defaultBlockState());
                    if(x==1 || x==w-2) {
                        for(int y=1;y<=2;y++)put(blocks,x,y,d-1,Blocks.BAMBOO_FENCE.defaultBlockState());
                    } else if(x==2 || x==w-3) {
                        put(blocks,x,2,d-1,(x==2?RDBlocks.NOREN_WHITE:RDBlocks.NOREN_INDIGO).asBlock().defaultBlockState());
                    }
                }
                put(blocks,1,0,d-2,Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON,3));
                put(blocks,w-2,0,d-2,Blocks.COMPOSTER.defaultBlockState());
                put(blocks,1,0,2,work(cc.thonly.reverie_dreams.block.decor.workshop.WorkshopKind.SHOP_BENCH));
                put(blocks,w-2,0,2,work(cc.thonly.reverie_dreams.block.decor.workshop.WorkshopKind.INGREDIENT_BASKET));
            }
            case "yard_work","yard_store" -> {
                for(int x=1;x<w-1;x++)put(blocks,x,0,d-2,theme.equals("yard_work")?Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS,Direction.Axis.X):Blocks.BARREL.defaultBlockState());
                put(blocks,1,0,2,theme.equals("yard_work")?Blocks.CRAFTING_TABLE.defaultBlockState():work(cc.thonly.reverie_dreams.block.decor.workshop.WorkshopKind.MERCHANDISE_SHELF));
                put(blocks,w-2,0,2,work(cc.thonly.reverie_dreams.block.decor.workshop.WorkshopKind.INGREDIENT_BASKET));
            }
            case "yard_reading","yard_tea","yard_rest","yard_flower" -> {
                if(theme.equals("yard_tea"))put(blocks,1,1,1,RDBlocks.TEA_SET.asBlock().defaultBlockState());
                var bench=work(cc.thonly.reverie_dreams.block.decor.workshop.WorkshopKind.SHOP_BENCH);
                for(int x=1;x<w-1;x++)put(blocks,x,0,d-2,bench);
                put(blocks,1,0,1,theme.equals("yard_reading")?work(cc.thonly.reverie_dreams.block.decor.workshop.WorkshopKind.BOOK_BOX):theme.equals("yard_tea")?work(cc.thonly.reverie_dreams.block.decor.workshop.WorkshopKind.CONNECTED_COUNTER):Blocks.FLOWERING_AZALEA.defaultBlockState());
                put(blocks,w-2,0,1,cc.thonly.reverie_dreams.registry.content.block.RDBlocks.ANDON.asBlock().defaultBlockState());
                if(theme.equals("yard_flower")) {
                    // Side beds leave the whole bench approach clear, including its end seats.
                    for(int x:new int[]{1,w-2})for(int z=1;z<=d-4;z++) {
                        put(blocks,x,-1,z,Blocks.GRASS_BLOCK.defaultBlockState());
                        put(blocks,x,0,z,(z%2==0?Blocks.AZALEA:Blocks.FLOWERING_AZALEA).defaultBlockState());
                    }
                }
            }
            default -> throw new IllegalArgumentException(theme);
        }
        for(var e:List.copyOf(blocks.entrySet()))if(e.getValue().is(Blocks.AZALEA)||e.getValue().is(Blocks.FLOWERING_AZALEA))
            blocks.put(e.getKey().below(),Blocks.GRASS_BLOCK.defaultBlockState());
        // Worldgen does not run neighbor updates: author the boundary fence's connections now.
        for(var entry:blocks.entrySet())if(entry.getValue().getBlock() instanceof FenceBlock) {
            var p=entry.getKey();var state=entry.getValue();
            for(var direction:Direction.Plane.HORIZONTAL) {
                var neighbor=blocks.get(p.relative(direction));boolean connected=neighbor!=null && (neighbor.getBlock() instanceof FenceBlock || neighbor.getBlock() instanceof RotatedPillarBlock);
                state=state.setValue(switch(direction){case NORTH->FenceBlock.NORTH;case SOUTH->FenceBlock.SOUTH;case EAST->FenceBlock.EAST;case WEST->FenceBlock.WEST;default->throw new IllegalStateException();},connected);
            }
            entry.setValue(state);
        }
        Rotation rotation=switch(s.entrance){case EAST->Rotation.CLOCKWISE_90;case SOUTH->Rotation.CLOCKWISE_180;case WEST->Rotation.COUNTERCLOCKWISE_90;default->Rotation.NONE;};
        var props=new ArrayList<GensokyoVillageDecorations.Prop>();
        for(var entry:blocks.entrySet()) {
            var p=entry.getKey();int x=p.getX(),z=p.getZ();
            int xx=switch(s.entrance){case EAST->d-1-z;case SOUTH->w-1-x;case WEST->z;default->x;};
            int zz=switch(s.entrance){case EAST->x;case SOUTH->d-1-z;case WEST->w-1-x;default->z;};
            props.add(new GensokyoVillageDecorations.Prop(new BlockPos(s.x+xx,GensokyoVillageHeight.ground(map)+1+p.getY(),s.z+zz),entry.getValue().rotate(rotation)));
        }
        var origin=new BlockPos(s.x,GensokyoVillageHeight.ground(map)+1,s.z);
        return new GensokyoVillageDecorations.Group(Identifier.parse("reverie_dreams:human_village_yard_"+s.x+"_"+s.z),theme,origin,s.width,s.depth,List.copyOf(props));
    }
    private static void put(Map<BlockPos,BlockState> blocks,int x,int y,int z,BlockState state){blocks.put(new BlockPos(x,y,z),state);}
    private static BlockState work(cc.thonly.reverie_dreams.block.decor.workshop.WorkshopKind kind){return cc.thonly.reverie_dreams.registry.content.block.RDJapaneseSet2Blocks.get(kind).asBlock().defaultBlockState();}
    private static long column(int x,int z){return BlockPos.asLong(x,0,z);}
}
