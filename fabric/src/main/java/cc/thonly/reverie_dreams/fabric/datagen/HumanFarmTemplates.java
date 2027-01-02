package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseLivingBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDWoodBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.StairsShape;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Native block versions of the four Japanese farmhouses and two static timber windmills. */
final class HumanFarmTemplates {
    private final int width,depth;
    private boolean farmhouse;
    private final Map<BlockPos,BlockState> blocks=new LinkedHashMap<>();
    private final List<Roof> roofs=new ArrayList<>();
    private record Roof(int x,int z,int width,int depth,int y,boolean warm,boolean hip) {}
    private HumanFarmTemplates(int width,int depth){this.width=width;this.depth=depth;}

    static Map<String,CompoundTag> create(Path directory) throws IOException {
        var source=NbtIo.readCompressed(directory.resolve("human_village_house_b.nbt"),NbtAccounter.unlimitedHeap());
        var result=new LinkedHashMap<String,CompoundTag>();
        for(String id:List.of("F1","F2","F3","F4","W1","W2")) {
            int[] size=switch(id){case "F1"->new int[]{25,23};case "F2"->new int[]{29,22};case "F3"->new int[]{29,29};case "F4"->new int[]{31,27};case "W1"->new int[]{37,33};default->new int[]{31,29};};
            var b=new HumanFarmTemplates(size[0],size[1]);
            b.farmhouse=id.startsWith("F");
            switch(id) {
                case "F1"->{b.house(4,6,15,11,11,true,true,1);b.shed(19,12,4,6);b.dryingRack(7,19);}
                case "F2"->{b.house(3,6,21,9,13,false,false,1);b.shed(3,15,7,4);b.store(21,16);}
                case "F3"->{b.house(4,13,20,10,15,true,true,1);b.house(4,5,9,9,8,true,false,1);b.door(8,2,13);b.dryingRack(18,7);}
                case "F4"->{b.house(3,8,13,11,9,false,true,1);b.house(21,13,7,8,24,false,false,2);b.store(23,3,16);b.steps(24,12,2);b.dryingRack(5,23);}
                case "W1"->{b.house(8,13,19,11,23,false,true,1);b.tower(14,9,6,6,16,false);b.rotor(17,15,6,7,4,14);b.store(10,2,19);}
                case "W2"->{b.tower(11,10,8,8,17,true);b.rotor(15,16,7,6,8,16);b.shed(20,18,6,6);b.store(22,21);}
            }
            result.put("farm_"+id.toLowerCase(Locale.ROOT),b.export(source));
        }
        return result;
    }

    private void house(int x,int z,int w,int d,int door,boolean warm,boolean hip,int floor) {
        for(int a=x;a<x+w;a++)for(int c=z;c<z+d;c++) {
            boolean wall=a==x||a==x+w-1||c==z||c==z+d-1;
            for(int y=0;y<floor;y++)set(a,y,c,wall?Blocks.STONE_BRICKS:Blocks.AIR);
            set(a,floor,c,wall?Blocks.SPRUCE_PLANKS:RDBlocks.TATAMI_BLOCK.asBlock());
            for(int y=floor+1;y<=floor+4;y++)set(a,y,c,wall?(y==floor+4?Blocks.SPRUCE_PLANKS:Blocks.WHITE_TERRACOTTA):Blocks.AIR);
            if(wall&&((a-x)%5==0||(c-z)%4==0))for(int y=floor;y<=floor+4;y++)set(a,y,c,Blocks.STRIPPED_DARK_OAK_LOG);
        }
        roof(x-1,z-1,w+2,d+2,floor+4,warm,hip);
        for(int a=x+2;a<x+w-2;a+=4)for(int zz:new int[]{z,z+d-1})window(a,floor+2,zz,true);
        for(int zz=z+2;zz<z+d-2;zz+=4)for(int a:new int[]{x,x+w-1})window(a,floor+2,zz,false);
        door(door,floor+1,z);steps(door,z-1,floor);
        set(x+2,floor+1,z+d-3,Blocks.BARREL);set(x+3,floor+1,z+d-3,Blocks.CRAFTING_TABLE);
        set(x+w-3,floor+1,z+d-3,Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING,Direction.NORTH));
        set(x+w-3,floor+2,z+d-3,Blocks.STONE_BRICKS);
        set(x+w-3,floor+3,z+d-3,Blocks.STONE_BRICKS);
        set(x+2,floor+1,z+2,RDBlocks.ANDON.asBlock());
        // Turn the authored sleeping-mat corner into real two-part futons, preserving the genkan.
        for(int a=x+2;a<Math.min(x+5,x+w-2);a++) {
            if (farmhouse && w >= 9) {
                var futon=RDJapaneseLivingBlocks.FUTON.asBlock().defaultBlockState().setValue(BedBlock.FACING,Direction.SOUTH);
                set(a,floor+1,z+3,futon.setValue(BedBlock.PART,BedPart.FOOT));
                set(a,floor+1,z+4,futon.setValue(BedBlock.PART,BedPart.HEAD));
            } else set(a,floor+1,z+3,Blocks.WHITE_CARPET);
        }
    }

    private void roof(int x,int z,int w,int d,int y,boolean warm,boolean hip) {
        roofs.add(new Roof(x,z,w,d,y,warm,hip));
    }

    private void roofBlocks(int x,int z,int w,int d,int y,boolean warm,boolean hip) {
        var stair=warm?RDWoodBlocks.GINKGO_BUNDLE.stairs().asBlock():Blocks.DEEPSLATE_TILE_STAIRS;
        var slab=warm?RDWoodBlocks.GINKGO_BUNDLE.slab().asBlock():Blocks.DEEPSLATE_TILE_SLAB;
        var fill=warm?RDWoodBlocks.GINKGO_BUNDLE.planks().asBlock():Blocks.DEEPSLATE_TILES;
        for(int a=0;a<w;a++)for(int c=0;c<d;c++) {
            int rise=Math.min(c,d-1-c);if(hip)rise=Math.min(rise,Math.min(a,w-1-a));
            Direction facing=c<d/2?Direction.SOUTH:Direction.NORTH;
            if(hip&&Math.min(a,w-1-a)<Math.min(c,d-1-c))facing=a<w/2?Direction.EAST:Direction.WEST;
            boolean ridge=rise==Math.min((d-1)/2,hip?(w-1)/2:1000);
            for(int yy=y;yy<y+rise;yy++)set(x+a,yy,z+c,fill);
            set(x+a,y+rise,z+c,ridge?slab.defaultBlockState().setValue(SlabBlock.TYPE,SlabType.BOTTOM):stair.defaultBlockState().setValue(StairBlock.FACING,facing));
            if(!hip&&(a==1||a==w-2))for(int yy=y;yy<y+rise;yy++)set(x+a,yy,z+c,Blocks.SPRUCE_PLANKS);
        }
    }

    // Resolve the exposed courses after the shed and crossing gables have overwritten their overlaps.
    private BlockState joinRoof(BlockPos pos, BlockState tile) {
        if (!(tile.is(Blocks.DEEPSLATE_TILE_STAIRS) || tile.is(RDWoodBlocks.GINKGO_BUNDLE.stairs().asBlock()))
                || blocks.containsKey(pos.above())) return tile;
        Direction facing = tile.getValue(StairBlock.FACING);
        Direction front = roofFacing(pos.relative(facing), tile);
        if (front != null && front.getAxis() != facing.getAxis()) {
            return tile.setValue(StairBlock.SHAPE, front == facing.getCounterClockWise()
                    ? StairsShape.OUTER_LEFT : StairsShape.OUTER_RIGHT);
        }
        Direction back = roofFacing(pos.relative(facing.getOpposite()), tile);
        if (back != null && back.getAxis() != facing.getAxis() && roofFacing(pos.relative(back), tile) != facing) {
            return tile.setValue(StairBlock.SHAPE, back == facing.getCounterClockWise()
                    ? StairsShape.INNER_LEFT : StairsShape.INNER_RIGHT);
        }
        return tile;
    }

    private Direction roofFacing(BlockPos pos, BlockState tile) {
        BlockState neighbor = blocks.get(pos);
        return neighbor != null && neighbor.is(tile.getBlock()) && !blocks.containsKey(pos.above())
                ? neighbor.getValue(StairBlock.FACING) : null;
    }

    private void shed(int x,int z,int w,int d) {
        for(int a=x;a<x+w;a++)for(int c=z;c<z+d;c++)set(a,0,c,Blocks.COBBLESTONE);
        for(int a:new int[]{x,x+w-1})for(int c:new int[]{z,z+d-1})for(int y=1;y<4;y++)set(a,y,c,Blocks.SPRUCE_LOG);
        roof(x,z,w,d,4,false,false);
        store(x+1,z+d-2);
    }
    private void store(int x,int z) {
        store(x,1,z);
    }
    private void store(int x,int y,int z) {
        set(x,y,z,Blocks.HAY_BLOCK);set(x+1,y,z,Blocks.BARREL);set(x,y+1,z,Blocks.HAY_BLOCK);
    }
    private void dryingRack(int x,int z) {
        for(int a:new int[]{x,x+5})for(int y=1;y<=3;y++)set(a,y,z,Blocks.SPRUCE_FENCE.defaultBlockState().setValue(FenceBlock.EAST,a==x).setValue(FenceBlock.WEST,a!=x));
        for(int a=x;a<=x+5;a++)set(a,4,z,Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.X));
        for(int a=x+1;a<x+5;a++)set(a,3,z,Blocks.HAY_BLOCK);
    }
    private void tower(int x,int z,int w,int d,int h,boolean open) {
        for(int a=x;a<x+w;a++)for(int c=z;c<z+d;c++) {
            set(a,0,c,Blocks.STONE_BRICKS);
            for(int y=1;y<=h;y++)set(a,y,c,Blocks.AIR);
            set(a,1,c,Blocks.SPRUCE_PLANKS);
            if(!open&&(a==x||a==x+w-1||c==z||c==z+d-1))for(int y=1;y<6;y++)set(a,y,c,Blocks.SPRUCE_PLANKS);
        }
        for(int a:new int[]{x,x+w-1})for(int c:new int[]{z,z+d-1})for(int y=1;y<=h;y++)set(a,y,c,Blocks.STRIPPED_SPRUCE_LOG);
        for(int y:new int[]{6,11,h}) {
            for(int a=x;a<x+w;a++)for(int c:new int[]{z,z+d-1})set(a,y,c,Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.X));
            for(int c=z;c<z+d;c++)for(int a:new int[]{x,x+w-1})set(a,y,c,Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.Z));
        }
        // Filled orthogonal stair steps give every diagonal brace a face-connected load path.
        for(int start:new int[]{1,6,11})for(int step=0;step<w-1&&start+step<h;step++)for(int zz:new int[]{z,z+d-1}) {
            set(x+step,start+step,zz,Blocks.SPRUCE_PLANKS);set(x+step+1,start+step,zz,Blocks.SPRUCE_PLANKS);
            set(x+step+1,start+step+1,zz,Blocks.SPRUCE_PLANKS);
        }
        roof(x-1,z-1,w+2,d+2,h,false,true);
        if(!open)door(x+w/2,2,z);
        steps(x+w/2,z-1,1);
    }
    private void rotor(int cx,int cy,int z,int radius,int count,int back) {
        for(int zz=z;zz<=back;zz++)set(cx,cy,zz,Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.Z));
        for(int blade=0;blade<count;blade++) {
            double angle=blade*Math.PI*2/count;int px=0,py=0;
            for(int step=1;step<=radius;step++) {
                int nx=(int)Math.round(Math.cos(angle)*step),ny=(int)Math.round(Math.sin(angle)*step);
                // Connect each digital diagonal through its shared face before advancing vertically.
                for(int a=Math.min(px,nx);a<=Math.max(px,nx);a++)set(cx+a,cy+py,z,Blocks.SPRUCE_PLANKS);
                for(int y=Math.min(py,ny);y<=Math.max(py,ny);y++)set(cx+nx,cy+y,z,Blocks.SPRUCE_PLANKS);
                if(step>=3) {
                    int sx=Math.abs(Math.cos(angle))>.5?0:1,sy=sx==0?1:0;
                    set(cx+nx+sx,cy+ny+sy,z,Blocks.WHITE_WOOL);
                    set(cx+nx+sx,cy+py+sy,z,Blocks.WHITE_WOOL);
                }
                px=nx;py=ny;
            }
        }
    }
    private void window(int x,int y,int z,boolean alongX) {
        var state=RDBlocks.SHOJI_PANE.asBlock().defaultBlockState().setValue(BlockStateProperties.EAST,alongX).setValue(BlockStateProperties.WEST,alongX)
                .setValue(BlockStateProperties.NORTH,!alongX).setValue(BlockStateProperties.SOUTH,!alongX);
        set(x,y,z,state);set(x,y+1,z,state);
    }
    private void door(int x,int y,int z) {
        for(int xx=x-1;xx<=x+2;xx++)for(int yy=y;yy<y+3;yy++)set(xx,yy,z,Blocks.STRIPPED_DARK_OAK_LOG);
        for(int a=0;a<2;a++) {
            var state=RDBlocks.FUSUMA_DOOR.asBlock().defaultBlockState().setValue(DoorBlock.FACING,Direction.NORTH)
                    .setValue(DoorBlock.HINGE,a==0?DoorHingeSide.LEFT:DoorHingeSide.RIGHT);
            set(x+a,y,z,state.setValue(DoorBlock.HALF,DoubleBlockHalf.LOWER));set(x+a,y+1,z,state.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER));
        }
    }
    private void steps(int x,int z,int floor) {
        for(int i=0;i<floor;i++)for(int a=x;a<x+2;a++)set(a,floor-i,z-i,Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.SOUTH));
    }
    private void set(int x,int y,int z,Block block){set(x,y,z,block.defaultBlockState());}
    private void set(int x,int y,int z,BlockState state){
        if(x<0||z<0||x>=width||z>=depth||y<0)throw new IllegalArgumentException("Farm geometry outside lot: "+x+","+y+","+z);
        blocks.put(new BlockPos(x,y,z),state);
    }
    private static ListTag pos(int x,int y,int z){var p=new ListTag();p.add(IntTag.valueOf(x));p.add(IntTag.valueOf(y));p.add(IntTag.valueOf(z));return p;}
    private CompoundTag export(CompoundTag source) {
        // Finish intersecting walls first, then close the roof volumes over their shared seams.
        for(var roof:roofs)roofBlocks(roof.x(),roof.z(),roof.width(),roof.depth(),roof.y(),roof.warm(),roof.hip());
        blocks.replaceAll(this::joinRoof);
        var result=new CompoundTag();var palette=new ListTag();var entries=new ListTag();var indices=new LinkedHashMap<BlockState,Integer>();
        blocks.forEach((p,state)->{
            int index=indices.computeIfAbsent(state,s->{palette.add(NbtUtils.writeBlockState(s));return indices.size();});
            var entry=new CompoundTag();entry.put("pos",pos(p.getX(),p.getY(),p.getZ()));entry.putInt("state",index);
            if(state.getBlock() instanceof EntityBlock block) {
                var entity=block.newBlockEntity(p,state);
                if(entity!=null){var tag=new CompoundTag();tag.putString("id",BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(entity.getType()).toString());entry.put("nbt",tag);}
            }
            entries.add(entry);
        });
        int h=blocks.keySet().stream().mapToInt(BlockPos::getY).max().orElseThrow()+1;
        result.putInt("DataVersion",source.getIntOr("DataVersion",0));result.put("size",pos(width,h,depth));result.put("palette",palette);result.put("blocks",entries);result.put("entities",new ListTag());
        var metadata=source.getCompoundOrEmpty("reverie_structure_metadata").copy();metadata.put("size",pos(width,h,depth));
        int version = farmhouse ? 3 : 2;
        metadata.putInt("content_version", roofs.stream().anyMatch(Roof::hip) ? version + 1 : version);
        metadata.remove("content_sha256");metadata.remove("template_sha256");metadata.remove("function_points");metadata.remove("exterior_ground_columns");metadata.remove("cherry_roots");
        result.put("reverie_structure_metadata",metadata);return result;
    }
}
