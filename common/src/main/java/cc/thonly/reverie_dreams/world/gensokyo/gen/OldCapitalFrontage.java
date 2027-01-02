package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.WallSide;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoOldHellTerrain.Span;

/** Pavement and shop furniture face the same way as each authored building's north entrance. */
final class OldCapitalFrontage {
    record Tile(Block paving, Block furniture, Block top) {}
    record Yard(Block paving, List<Block> stack) {
        Yard(Block paving, Block... stack) { this(paving,List.of(stack)); }
    }

    private OldCapitalFrontage() {}

    // Chunk generation writes the final state directly, without a neighbour update.
    static BlockState yardState(Map<Long,Yard> yards,int x,int z,Block block) {
        var state=block.defaultBlockState();
        if (block!=Blocks.SPRUCE_FENCE && block!=Blocks.TUFF_BRICK_WALL) return state;
        boolean n=joins(yards,x,z-1,block),s=joins(yards,x,z+1,block);
        boolean w=joins(yards,x-1,z,block),e=joins(yards,x+1,z,block);
        if (block==Blocks.SPRUCE_FENCE) return state.setValue(FenceBlock.NORTH,n).setValue(FenceBlock.SOUTH,s)
                .setValue(FenceBlock.WEST,w).setValue(FenceBlock.EAST,e);
        return state.setValue(WallBlock.NORTH,n?WallSide.LOW:WallSide.NONE)
                .setValue(WallBlock.SOUTH,s?WallSide.LOW:WallSide.NONE)
                .setValue(WallBlock.WEST,w?WallSide.LOW:WallSide.NONE)
                .setValue(WallBlock.EAST,e?WallSide.LOW:WallSide.NONE)
                .setValue(WallBlock.UP,!(n&&s&&!w&&!e || w&&e&&!n&&!s));
    }

    private static boolean joins(Map<Long,Yard> yards,int x,int z,Block block) {
        var yard=yards.get(BlockPos.asLong(x,0,z));
        return yard!=null && !yard.stack.isEmpty() && yard.stack.getFirst()==block;
    }

    static void plan(Map<Long,Tile> tiles, GensokyoMapData.Anchor anchor, BlockPos size) {
        if (anchor.scale() != 1) return;
        var rotation = Rotation.valueOf(anchor.rotation().toUpperCase(Locale.ROOT));
        var mirror = Mirror.valueOf(anchor.mirror().toUpperCase(Locale.ROOT));
        int middle = size.getX()/2;
        String kind = anchor.template().getPath();
        boolean bath = kind.endsWith("bathhouse");
        boolean freight = kind.endsWith("warehouse") || kind.endsWith("brewery") || kind.endsWith("storehouse");
        boolean shop = kind.endsWith("market") || kind.endsWith("teahouse");
        boolean reverse = (anchor.id().getPath().hashCode() & 1) == 1;
        for (int row=1; row<=7; row++) for (int u=1; u<size.getX()-1; u++) {
            var p = StructureTemplate.transform(new BlockPos(u,0,-row),mirror,rotation,BlockPos.ZERO).offset(anchor.pos());
            int x=p.getX(), z=p.getZ(), side=(reverse?-1:1)*(u-middle);
            if (GensokyoOldCapitalDistrict.walkway(x,z)) continue;
            var incoming=GensokyoOldHellTerrain.routeSample(GensokyoOldHellTerrain.ARRIVAL,x,z);
            if (incoming.distanceSquared()<=100) continue;
            Block paving = row==7 ? Blocks.POLISHED_ANDESITE : bath ? Blocks.SMOOTH_STONE
                    : freight ? Blocks.COBBLESTONE : shop ? Blocks.BRICKS : Blocks.ANDESITE;
            Block furniture=null, top=null;
            if (row==1 && side>=4 && side<=6) {
                furniture=freight ? Blocks.BARREL : bath ? Blocks.DARK_OAK_SLAB : Blocks.SPRUCE_SLAB;
                if (freight && side==5) top=Blocks.BARREL;
                if (shop && side==6) { furniture=Blocks.SPRUCE_PLANKS; top=Blocks.FLOWER_POT; }
            } else if (row==1 && side==-5) {
                furniture=Blocks.CHISELED_STONE_BRICKS;
                top=bath || shop ? Blocks.LANTERN : Blocks.POTTED_FERN;
            }
            tiles.put(BlockPos.asLong(x,0,z),new Tile(paving,furniture,top));
        }
    }

    // Southern storage and lodging streets have a much shorter setback. Extend a continuous
    // shoulder through gaps between plots and furnish the first two rows facing each tenant.
    static void planSouthernYards(Map<Long,Yard> yards, GensokyoMapData.Anchor anchor, BlockPos size) {
        int z=anchor.pos().getZ();
        var gate=GensokyoOldHellTerrain.CITY_GATE;
        if (anchor.scale()!=1) return;
        var rotation=Rotation.valueOf(anchor.rotation().toUpperCase(Locale.ROOT));
        var mirror=Mirror.valueOf(anchor.mirror().toUpperCase(Locale.ROOT));
        String kind=anchor.template().getPath();
        boolean goods=kind.endsWith("warehouse")||kind.endsWith("brewery")||kind.endsWith("storehouse")||kind.endsWith("workshop");
        boolean bath=kind.endsWith("bathhouse");
        boolean lodging=kind.contains("residence") || kind.endsWith("house") && !bath && !goods;
        int courtyard=lodging || OldCapitalRows.terraced(anchor) ? Math.floorMod(anchor.id().getPath().hashCode(),4)
                : bath || kind.endsWith("spring_pavilion") ? 1 : kind.endsWith("market") ? 2 : 3;
        int middle=size.getX()/2;
        boolean terraced=OldCapitalRows.terraced(anchor);
        if (terraced) alleys(yards,anchor,size,rotation,mirror);
        // A lane directly behind the house takes the place of its rear garden.
        var threshold=StructureTemplate.transform(new BlockPos(middle,0,size.getZ()),mirror,rotation,BlockPos.ZERO).offset(anchor.pos());
        boolean rearLane=GensokyoOldCapitalDistrict.walkway(threshold.getX(),threshold.getZ());
        for(int localZ=-8;localZ<=size.getZ()+(terraced?9:8);localZ++) {
            boolean rear=localZ>=size.getZ();
            if(localZ>=0 && !rear || rear && rearLane) continue;
            if (!rear && z<gate.z()+78) continue;
            int row=rear?localZ-size.getZ()+1:-localZ;
            for(int u=-3;u<=size.getX()+2;u++) {
                var pos=StructureTemplate.transform(new BlockPos(u,0,localZ),mirror,rotation,BlockPos.ZERO).offset(anchor.pos());
                int x=pos.getX(), worldZ=pos.getZ();
                int nearestStreet=Math.min(Math.abs(worldZ-gate.z()),Math.min(Math.abs(worldZ-(gate.z()+64)),Math.abs(worldZ-(gate.z()+140))));
                boolean junction=Math.abs(x-(gate.x()-224))<=4 || Math.abs(x-(gate.x()-128))<=4
                        || Math.abs(x-(gate.x()-20))<=4 || Math.abs(x-(gate.x()+92))<=(worldZ>gate.z()+145 ? 3 : 5)
                        || Math.abs(x-(gate.x()+134))<=4 && worldZ>gate.z()+3 && worldZ<gate.z()+141
                        || Math.abs(x-GensokyoPalaceGardens.PALACE_AXIS_X)<=GensokyoOldCapitalDistrict.AVENUE_RADIUS+1
                        || Math.abs(x-GensokyoOldCapitalDistrict.EAST_STREET)<=3;
                if(nearestStreet<=3 || junction || GensokyoOldCapitalDistrict.terrace(x,worldZ)
                        || GensokyoOldCapitalDistrict.walkway(x,worldZ) && nearestStreet>5) continue;
                if(GensokyoOldHellTerrain.routeSample(GensokyoOldHellTerrain.ARRIVAL,x,worldZ).distanceSquared()<=100) continue;
                Block paving=rear ? Blocks.GRAVEL : row==1 || row==6 ? Blocks.POLISHED_ANDESITE :
                        goods ? Blocks.COBBLESTONE : bath ? Blocks.SMOOTH_STONE : Blocks.MUD_BRICKS;
                if (rear && row>=3) {
                    if (u<0 || u>=size.getX()) continue;
                    int door=terraced ? middle : size.getX()-7;
                    boolean passage=Math.abs(u-door)<=1;
                    if (!passage && row==8 && (terraced || u>1 && u<size.getX()-2)) {
                        yards.put(BlockPos.asLong(x,0,worldZ),new Yard(Blocks.TUFF_BRICKS,
                                goods || terraced ? Blocks.SPRUCE_FENCE : Blocks.TUFF_BRICK_WALL));
                        continue;
                    }
                    if(!passage && !goods && row>=4 && row<=6 && (terraced || u>=2 && u<=middle-2))
                        paving=Blocks.MOSS_BLOCK;
                    else paving=passage ? Blocks.COBBLESTONE : goods ? Blocks.PACKED_MUD : Blocks.GRAVEL;
                }
                Yard tile=new Yard(paving);
                int side=u-middle;
                if (rear && row==4 && OldCapitalRows.yardLantern(anchor) && u==(rotation==Rotation.NONE ? 1 : size.getX()-2))
                    tile=new Yard(Blocks.TUFF_BRICKS,Blocks.CHISELED_TUFF,Blocks.LANTERN);
                if (terraced && rear && row==1 && side==(courtyard<2 ? 2 : -2))
                    tile=new Yard(paving,courtyard%2==0 ? Blocks.WATER_CAULDRON : Blocks.BARREL);
                if(Math.abs(side)>=4 && row<=3 && u>=1 && u<size.getX()-1)
                    tile=yardFurniture(paving,side,row,rear,goods,bath,courtyard);
                long key=BlockPos.asLong(x,0,worldZ);
                if(tile.stack.isEmpty()) yards.putIfAbsent(key,tile);
                else yards.put(key,tile);
            }
        }
    }

    /** Party walls touch, so the ground between two houses is either a gutter or a paved alley. */
    private static void alleys(Map<Long,Yard> yards,GensokyoMapData.Anchor anchor,BlockPos size,Rotation rotation,Mirror mirror) {
        for (int u:new int[]{-2,-1,size.getX(),size.getX()+1}) for (int z=0;z<size.getZ()+8;z++) {
            var pos=StructureTemplate.transform(new BlockPos(u,0,z),mirror,rotation,BlockPos.ZERO).offset(anchor.pos());
            // The alley ends at the lane behind the house.
            if (GensokyoOldCapitalDistrict.walkway(pos.getX(),pos.getZ())) {
                if (z>=size.getZ()) break;
            } else yards.putIfAbsent(BlockPos.asLong(pos.getX(),0,pos.getZ()),new Yard(z%4==0 ? Blocks.POLISHED_TUFF : Blocks.TUFF_BRICKS));
        }
    }

    private static Yard yardFurniture(Block floor,int side,int row,boolean rear,boolean goods,boolean bath,int courtyard) {
        if(goods) {
            if(side>=4 && side<=8 && row<=2) {
                if(side==4||side==8) return new Yard(floor,Blocks.STRIPPED_SPRUCE_LOG,Blocks.SPRUCE_SLAB);
                if(row==1) return new Yard(floor,Blocks.SPRUCE_PLANKS,side==6?Blocks.HAY_BLOCK:Blocks.BARREL);
                return new Yard(floor,Blocks.SPRUCE_SLAB);
            }
            if(side==-5 && row==2) return new Yard(floor,Blocks.CHISELED_TUFF,Blocks.LANTERN);
        } else if(rear) {
            if (courtyard==1 && row==2) {
                if (side>=4 && side<=6) return new Yard(floor,Blocks.DARK_OAK_SLAB);
                if (side==7) return new Yard(floor,Blocks.POLISHED_TUFF,Blocks.POTTED_FERN);
            }
            if (courtyard==2 && row==1 && side<=-4 && side>=-6)
                return new Yard(floor,Blocks.MOSS_BLOCK,side==-5 ? Blocks.FLOWERING_AZALEA : Blocks.FERN);
            if (courtyard!=0) return new Yard(floor);
            if(row==2 && side>=4 && side<=8) {
                if(side==4||side==8) return new Yard(floor,Blocks.SPRUCE_FENCE,Blocks.SPRUCE_FENCE,Blocks.DARK_OAK_SLAB);
                return new Yard(floor,Blocks.AIR,side==6?Blocks.LIGHT_GRAY_WOOL:Blocks.BLUE_WOOL,Blocks.DARK_OAK_SLAB);
            }
            if(side==-4 && row==1) return new Yard(floor,Blocks.WATER_CAULDRON);
        } else {
            if(side>=4 && side<=8 && row==2) {
                if(side==4||side==8) return new Yard(floor,Blocks.POLISHED_TUFF,Blocks.LANTERN);
                return new Yard(floor,Blocks.DARK_OAK_SLAB);
            }
            if(side<=-4 && side>=-7 && row==2)
                return new Yard(floor,Blocks.MOSS_BLOCK,side==-6 ? Blocks.AZALEA : bath ? Blocks.FERN : Blocks.POPPY);
        }
        return new Yard(floor);
    }

    static void column(List<Span> spans, Tile tile, int y) {
        spans.add(new Span(y-3,y,Blocks.STONE.defaultBlockState()));
        spans.add(new Span(y,y+1,tile.paving.defaultBlockState()));
        spans.add(new Span(y+1,y+6,Blocks.AIR.defaultBlockState()));
        if (tile.furniture!=null) spans.add(new Span(y+1,y+2,tile.furniture.defaultBlockState()));
        if (tile.top!=null) spans.add(new Span(y+2,y+3,tile.top.defaultBlockState()));
    }
}
