package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseSet2Blocks;
import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.FrontAndTop;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.JigsawBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** Small, furnished timber townhouses, authored here so geometry and pools share datagen. */
final class HumanVillageCourtyardTemplates {
    private final int width, depth;
    private final Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
    private final Map<BlockPos, CompoundTag> tags = new HashMap<>();

    private HumanVillageCourtyardTemplates(int width, int depth) { this.width=width; this.depth=depth; }

    static Map<String, CompoundTag> create(CompoundTag source) {
        Map<String, CompoundTag> result = new LinkedHashMap<>();
        result.put("court_tea", home(source,9,8,"tea"));
        result.put("court_weaver", home(source,11,8,"weaver"));
        result.put("court_side", home(source,9,10,"side"));
        result.put("court_family", home(source,13,10,"family"));
        result.put("court_rear_9", home(source,9,7,"rear"));
        result.put("court_rear_11", home(source,11,7,"study"));
        result.put("court_pair", home(source,23,10,"pair"));
        result.put("court_corner_shop", home(source,13,10,"corner"));
        return result;
    }

    private static CompoundTag home(CompoundTag source, int width, int depth, String use) {
        var b = new HumanVillageCourtyardTemplates(width,depth);
        boolean pair=use.equals("pair"), corner=use.equals("corner");
        // Explicit interior air clears terrain; exterior air is omitted to preserve neighbours.
        for(int x=1;x<width-1;x++) for(int z=1;z<depth-1;z++) {
            if(corner && x>7 && z<4) continue;
            b.set(x,0,z,Blocks.STONE_BRICKS.defaultBlockState());
            for(int y=1;y<=4;y++) b.set(x,y,z,Blocks.AIR.defaultBlockState());
            boolean wall=x==1||x==width-2||z==1||z==depth-2||(corner&&x==7&&z<4)||(corner&&z==4&&x>7);
            b.set(x,0,z,wall ? Blocks.SPRUCE_PLANKS.defaultBlockState() : RDBlocks.TATAMI_BLOCK.asBlock().defaultBlockState());
            if(wall) for(int y=1;y<=4;y++) b.set(x,y,z,(y==1||y==4?Blocks.SPRUCE_PLANKS:Blocks.WHITE_TERRACOTTA).defaultBlockState());
            b.set(x,5,z,Blocks.SPRUCE_PLANKS.defaultBlockState());
        }
        int[] posts=pair?new int[]{1,6,11,16,21}:new int[]{1,width/2,width-2};
        for(int x:posts)for(int z:new int[]{1,depth-2})if(!(corner&&x>7&&z<4))
            for(int y=0;y<=4;y++)b.set(x,y,z,Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState());
        for(int x:new int[]{1,width-2})for(int z=3;z<depth-2;z+=3)if(!(corner&&x>7&&z<4))
            for(int y=1;y<=4;y++)b.set(x,y,z,Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState());
        // The same dark tile roof, overhanging eaves and timber gables as the source village.
        for(int z=0;z<depth;z++) {
            int rise=Math.min(z,depth-1-z), y=5+rise;
            var roof=(z*2==depth-1?Blocks.DEEPSLATE_TILE_SLAB:Blocks.DEEPSLATE_TILE_STAIRS).defaultBlockState();
            if(roof.hasProperty(BlockStateProperties.HORIZONTAL_FACING))roof=roof.setValue(BlockStateProperties.HORIZONTAL_FACING,z<depth/2?Direction.SOUTH:Direction.NORTH);
            for(int x=0;x<width;x++) {
                // Keep the roof continuous above the recessed shop entrance.
                b.set(x,y,z,roof);
                if(x==1||x==width-2)for(int yy=5;yy<y;yy++)b.set(x,yy,z,Blocks.SPRUCE_PLANKS.defaultBlockState());
            }
        }
        // Match the authored houses: backed tile verges and shallow timber relief.
        for(int x:new int[]{0,width-1}) {
            int wallX=x==0?1:width-2;
            Direction outward=x==0?Direction.WEST:Direction.EAST;
            for(int z=1;z<depth-1;z++) {
                int y=5+Math.min(z,depth-1-z);
                b.set(x,y-1,z,Blocks.DEEPSLATE_TILE_STAIRS.defaultBlockState()
                        .setValue(StairBlock.HALF,Half.TOP)
                        .setValue(StairBlock.FACING,z<depth/2?Direction.NORTH:Direction.SOUTH));
                for(int yy=5;yy<y-1;yy++) {
                    b.set(wallX,yy,z,Blocks.SPRUCE_PLANKS.defaultBlockState());
                    if((z+yy)%3!=0)b.set(x,yy,z,Blocks.SPRUCE_WALL_SIGN.defaultBlockState()
                            .setValue(WallSignBlock.FACING,outward));
                }
            }
        }
        if(pair) {
            for(int z=1;z<depth-1;z++)for(int y=1;y<=4;y++)b.set(11,y,z,Blocks.SPRUCE_PLANKS.defaultBlockState());
            b.room(2,10,depth,"family");b.room(12,20,depth,"study");
            b.door(6,1,1,Direction.NORTH);b.door(16,1,1,Direction.NORTH);
        } else {
            b.room(2,corner?6:width-3,depth,use);
            b.door(corner?4:width/2,1,1,Direction.NORTH);
            if(use.equals("side")||corner)b.door(width-2,1,depth/2,Direction.EAST);
            if(corner) {
                b.set(9,1,6,face(work(WorkshopKind.CONNECTED_COUNTER),Direction.NORTH));
                b.set(10,1,6,face(work(WorkshopKind.CONNECTED_COUNTER),Direction.NORTH));
                b.set(10,1,depth-3,face(work(WorkshopKind.MERCHANDISE_SHELF),Direction.NORTH));
                b.set(9,1,4,Blocks.AIR.defaultBlockState());b.set(9,2,4,Blocks.AIR.defaultBlockState());
                b.set(9,3,4,face(RDBlocks.NOREN_INDIGO.asBlock().defaultBlockState(),Direction.NORTH));
                b.set(10,0,3,Blocks.STONE_BRICKS.defaultBlockState());
            }
        }
        for(int x=2;x<width-2;x++)if(!contains(posts,x)) {
            if(!(corner&&x>7))b.window(x,2,1,Direction.Axis.X);
            b.window(x,2,depth-2,Direction.Axis.X);
        }
        for(int x:new int[]{1,width-2})b.window(x,2,depth-3,Direction.Axis.Z);
        // Restore entry openings after the continuous window band.
        if(pair){b.door(6,1,1,Direction.NORTH);b.door(16,1,1,Direction.NORTH);}
        else b.door(corner?4:width/2,1,1,Direction.NORTH);
        int entry=corner?4:width/2;
        b.set(entry,0,0,Blocks.STONE_BRICKS.defaultBlockState());
        var connector=source.getListOrEmpty("blocks").stream().map(t->(CompoundTag)t)
                .filter(t->source.getListOrEmpty("palette").getCompoundOrEmpty(t.getIntOr("state",-1)).getStringOr("Name","").equals("minecraft:jigsaw"))
                .findFirst().orElseThrow().getCompoundOrEmpty("nbt").copy();
        b.set(entry,1,0,Blocks.JIGSAW.defaultBlockState().setValue(JigsawBlock.ORIENTATION,FrontAndTop.NORTH_UP));
        connector.putString("final_state","minecraft:air");b.tags.put(new BlockPos(entry,1,0),connector);
        return b.export(source,corner?3:2);
    }

    private void room(int left,int right,int d,String use) {
        int center=(left+right)/2;
        set(left,1,d-4,Blocks.WHITE_BED.defaultBlockState().setValue(BedBlock.FACING,Direction.SOUTH).setValue(BedBlock.PART,BedPart.FOOT));
        set(left,1,d-3,Blocks.WHITE_BED.defaultBlockState().setValue(BedBlock.FACING,Direction.SOUTH).setValue(BedBlock.PART,BedPart.HEAD));
        if(use.equals("family")) {
            set(left+1,1,d-4,Blocks.LIGHT_BLUE_BED.defaultBlockState().setValue(BedBlock.FACING,Direction.SOUTH).setValue(BedBlock.PART,BedPart.FOOT));
            set(left+1,1,d-3,Blocks.LIGHT_BLUE_BED.defaultBlockState().setValue(BedBlock.FACING,Direction.SOUTH).setValue(BedBlock.PART,BedPart.HEAD));
        }
        set(right,1,d-3,face(Blocks.BARREL.defaultBlockState(),Direction.NORTH));
        set(left,1,2,face(Blocks.SMOKER.defaultBlockState(),Direction.EAST));
        set(right,1,2,face(RDBlocks.ANDON.asBlock().defaultBlockState(),Direction.WEST));
        if(right-left>=5) {
            set(right-1,1,4,face(use.equals("weaver")?Blocks.LOOM.defaultBlockState():use.equals("study")?work(WorkshopKind.FUMIZUKUE):RDBlocks.CHABUDAI.asBlock().defaultBlockState(),Direction.WEST));
            set(right-1,1,3,face(RDBlocks.ZABUTON.asBlock().defaultBlockState(),Direction.SOUTH));
            set(right,1,4,face(work(use.equals("weaver")?WorkshopKind.INGREDIENT_BASKET:WorkshopKind.BOOK_BOX),Direction.WEST));
        } else {
            set(right,1,3,face(use.equals("tea")?RDBlocks.CHABUDAI.asBlock().defaultBlockState():work(WorkshopKind.BOOK_BOX),Direction.WEST));
        }
        // Two columns at the entrance remain bare wood: a genkan, not a furnished corridor.
        for(int z=1;z<=2;z++)set(center,0,z,Blocks.SPRUCE_PLANKS.defaultBlockState());
    }

    private void window(int x,int y,int z,Direction.Axis axis) {
        var state=RDBlocks.SHOJI_PANE.asBlock().defaultBlockState();
        state=state.setValue(BlockStateProperties.EAST,axis==Direction.Axis.X).setValue(BlockStateProperties.WEST,axis==Direction.Axis.X)
                .setValue(BlockStateProperties.NORTH,axis==Direction.Axis.Z).setValue(BlockStateProperties.SOUTH,axis==Direction.Axis.Z);
        set(x,y,z,state);set(x,y+1,z,state);
    }

    private void door(int x,int y,int z,Direction facing) {
        // Paper panes do not connect to doors; solid jambs close their half-block end gaps.
        for(int side:new int[]{-1,1})for(int dy=0;dy<3;dy++)
            set(x+(facing.getAxis()==Direction.Axis.Z?side:0),y+dy,z+(facing.getAxis()==Direction.Axis.X?side:0),Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState());
        var state=RDBlocks.FUSUMA_DOOR.asBlock().defaultBlockState().setValue(DoorBlock.FACING,facing);
        set(x,y,z,state.setValue(DoorBlock.HALF,DoubleBlockHalf.LOWER));set(x,y+1,z,state.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER));
        set(x,y+2,z,Blocks.SPRUCE_PLANKS.defaultBlockState());
    }

    private static BlockState face(BlockState state,Direction facing) {
        if(state.hasProperty(BlockStateProperties.HORIZONTAL_FACING))return state.setValue(BlockStateProperties.HORIZONTAL_FACING,facing);
        if(state.hasProperty(BlockStateProperties.FACING))return state.setValue(BlockStateProperties.FACING,facing);
        return state;
    }
    private static BlockState work(WorkshopKind kind){return RDJapaneseSet2Blocks.get(kind).asBlock().defaultBlockState();}
    private static boolean contains(int[] values,int value){for(int v:values)if(v==value)return true;return false;}
    private void set(int x,int y,int z,BlockState state) {var p=new BlockPos(x,y,z);blocks.put(p,state);tags.remove(p);}
    private static ListTag pos(int x,int y,int z){var tag=new ListTag();tag.add(IntTag.valueOf(x));tag.add(IntTag.valueOf(y));tag.add(IntTag.valueOf(z));return tag;}

    private CompoundTag export(CompoundTag source,int contentVersion) {
        var result=new CompoundTag();var palette=new ListTag();var entries=new ListTag();var indices=new LinkedHashMap<BlockState,Integer>();
        blocks.forEach((p,state)->{
            int index=indices.computeIfAbsent(state,s->{palette.add(NbtUtils.writeBlockState(s));return indices.size();});
            var entry=new CompoundTag();entry.put("pos",pos(p.getX(),p.getY(),p.getZ()));entry.putInt("state",index);
            CompoundTag tag=tags.get(p);
            if(tag==null&&state.getBlock() instanceof EntityBlock block) {
                var entity=block.newBlockEntity(p,state);
                if(entity!=null){tag=new CompoundTag();tag.putString("id",BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(entity.getType()).toString());}
            }
            if(tag!=null)entry.put("nbt",tag.copy());entries.add(entry);
        });
        int height=blocks.keySet().stream().mapToInt(BlockPos::getY).max().orElseThrow()+1;
        result.putInt("DataVersion",source.getIntOr("DataVersion",0));result.put("size",pos(width,height,depth));
        result.put("palette",palette);result.put("blocks",entries);result.put("entities",new ListTag());
        var metadata=source.getCompoundOrEmpty("reverie_structure_metadata").copy();metadata.put("size",pos(width,height,depth));
        metadata.putInt("content_version",contentVersion);metadata.remove("content_sha256");metadata.remove("template_sha256");
        result.put("reverie_structure_metadata",metadata);return result;
    }
}
