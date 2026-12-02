package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseSet2Blocks;
import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopKind;
import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopDeskBlock;
import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopCounterBlock;
import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopConnections;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;

/** TH11 stage 3's tiled street frontage; room dimensions and supplies are Minecraft adaptations. */
final class OldCapitalTemplates {
    private final Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
    private final Map<BlockPos, CompoundTag> data = new LinkedHashMap<>();
    private int width=19,depth=19,height=14,wallHeight=5;

    static Map<String, CompoundTag> create(HolderLookup.Provider registries) throws IOException {
        var home = new OldCapitalTemplates();
        home.house();
        var result=new LinkedHashMap<String,CompoundTag>();
        result.put("old_capital_house",home.export());
        for(String kind:List.of("residence","teahouse","workshop","storehouse")) {
            var building=new OldCapitalTemplates();
            building.width=kind.equals("residence")?19:23;
            building.depth=kind.equals("storehouse")?23:19;
            building.height=building.depth==23?16:14;
            building.house();building.furnish(kind,registries);
            result.put("old_capital_"+kind,building.export());
        }
        for(String kind:List.of("market","brewery","bathhouse","longhouse","warehouse")) {
            var building=new OldCapitalTemplates();
            building.width=kind.equals("bathhouse")||kind.equals("longhouse")?27:23;
            building.depth=kind.equals("bathhouse")?27:kind.equals("brewery")||kind.equals("warehouse")?23:19;
            building.wallHeight=kind.equals("warehouse")?8:5;
            building.height=building.wallHeight+(building.depth-5)/2+3;
            building.house();
            building.furnish(kind.equals("market")?"teahouse":kind.equals("brewery")||kind.equals("warehouse")?"storehouse":"residence",registries);
            building.specialize(kind);
            result.put("old_capital_"+kind,building.export());
        }
        return result;
    }

    private void house() {
        // Explicit air removes underground fill inside the room and beneath the overhanging roof.
        int center=width/2,rear=depth-5,ridge=depth/2,peak=wallHeight+(depth-5)/2;
        for (int x=0; x<width; x++) for (int z=0; z<depth; z++) {
            set(x,0,z,Blocks.STONE_BRICKS);
            for (int y=1; y<height; y++) set(x,y,z,Blocks.AIR);
        }
        for (int x=2; x<=width-3; x++) for (int z=4; z<=rear; z++) {
            boolean wall=x==2||x==width-3||z==4||z==rear;
            set(x,0,z,RDBlocks.TATAMI_BLOCK.asBlock());
            if (wall) for(int y=1;y<=wallHeight;y++) set(x,y,z,RDBlocks.SHIKKUI_BLOCK.asBlock());
        }
        for (int x:new int[]{2,center-2,center+2,width-3}) for(int z:new int[]{4,rear})
            for(int y=1;y<=wallHeight;y++) set(x,y,z,Blocks.STRIPPED_DARK_OAK_LOG);
        for(int z:new int[]{4,ridge,rear}) for(int x:new int[]{2,width-3})
            for(int y=1;y<=wallHeight;y++) set(x,y,z,Blocks.STRIPPED_DARK_OAK_LOG);
        for(int x=2;x<=width-3;x++) for(int z:new int[]{4,rear})
            set(x,wallHeight,z,Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.X));
        for(int z=4;z<=rear;z++) for(int x:new int[]{2,width-3})
            set(x,wallHeight,z,Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.Z));
        for(int x:new int[]{4,5,6,width-7,width-6,width-5}) for(int z:new int[]{4,rear}) window(x,z,true);
        for(int z:new int[]{6,7,rear-3,rear-2}) for(int x:new int[]{2,width-3}) window(x,z,false);
        for(int x=center-1;x<=center+1;x++) for(int y=1;y<=3;y++) set(x,y,4,Blocks.AIR);
        for(int x=center-1;x<=center+1;x++) for(int z=0;z<=3;z++) set(x,0,z,Blocks.SPRUCE_PLANKS);
        for(int x=0;x<width;x++) for(int z=2;z<=depth-3;z++) {
            int rise=Math.min(z-2,depth-3-z),y=wallHeight+rise;
            var roof=rise==(depth-5)/2?RDBlocks.KAWARA_TILES_SLAB.asBlock().defaultBlockState()
                    :RDBlocks.KAWARA_TILES_STAIRS.asBlock().defaultBlockState()
                    .setValue(StairBlock.FACING,z<ridge?Direction.SOUTH:Direction.NORTH);
            set(x,y,z,roof);
            // Solid gables and inverted verge stairs keep the roof edge attached to the wall.
            if(x==2||x==width-3) for(int yy=wallHeight;yy<y;yy++) set(x,yy,z,Blocks.SPRUCE_PLANKS);
            if((x==0||x==width-1)&&rise>0) set(x,y-1,z,RDBlocks.KAWARA_TILES_STAIRS.asBlock().defaultBlockState()
                    .setValue(StairBlock.FACING,z<ridge?Direction.NORTH:Direction.SOUTH)
                    .setValue(StairBlock.HALF,net.minecraft.world.level.block.state.properties.Half.TOP));
        }
        // Minecraft lighting aid: supported ridge lamps reveal the blue-grey tiles underground.
        for(int x:new int[]{5,width-6}) {
            set(x,peak,ridge,RDBlocks.KAWARA_TILES.asBlock());set(x,peak+1,ridge,Blocks.LANTERN);
        }
        // Supported warm lights and a clear three-block entrance keep the room useful in survival.
        for(int x:new int[]{center-3,center+3}) {
            set(x,1,3,Blocks.STRIPPED_DARK_OAK_LOG);set(x,2,3,Blocks.LANTERN);
        }
        set(5,1,10,RDBlocks.ANDON.asBlock());set(13,1,10,RDBlocks.ANDON.asBlock());
        for(int x=7;x<=11;x++) set(x,1,11,Blocks.SPRUCE_SLAB);
        set(4,1,12,Blocks.CRAFTING_TABLE);set(14,1,12,Blocks.BARREL);
        set(4,1,7,Blocks.BARREL);
        for(int z=7;z<=9;z++) set(14,1,z,Blocks.WHITE_CARPET);
    }

    private void furnish(String kind,HolderLookup.Provider registries) {
        int c=width/2,rear=depth-5;
        for(int x=3;x<width-3;x++)for(int z=5;z<rear;z++)for(int y=1;y<=2;y++)set(x,y,z,Blocks.AIR);
        set(4,1,7,Blocks.BARREL);
        var barrel=new CompoundTag();barrel.putString("id","minecraft:barrel");
        barrel.putString("LootTable","reverie_dreams:chest/gensokyo/old_capital_"+(kind.equals("residence")?"rest":kind));
        data.put(new BlockPos(4,1,7),barrel);
        set(width-5,1,rear-2,RDBlocks.ANDON.asBlock());
        switch(kind) {
            case "residence" -> {
                for(int z=8;z<=10;z++)set(width-5,1,z,Blocks.WHITE_CARPET);
                workshop(5,1,rear-2,WorkshopKind.FUMIZUKUE);
                set(5,1,rear-2,RDJapaneseSet2Blocks.get(WorkshopKind.FUMIZUKUE).asBlock().defaultBlockState()
                        .setValue(WorkshopDeskBlock.ACCESSORY,WorkshopDeskBlock.Accessory.INKSTONE));
                workshop(7,1,rear-2,WorkshopKind.BOOK_BOX);
                workshop(c,1,10,WorkshopKind.SHOP_BENCH);
                for(int x=c-1;x<=c+1;x++)set(x,1,8,Blocks.SPRUCE_SLAB);
            }
            case "teahouse" -> {
                // A wider open serving frontage and actual sitting furniture distinguish this lot.
                for(int x=c-3;x<=c+3;x++)for(int y=1;y<=3;y++)set(x,y,4,Blocks.AIR);
                for(int x=5;x<=8;x++)workshop(x,1,6,WorkshopKind.CONNECTED_COUNTER);
                set(6,2,6,RDBlocks.TEA_SET.asBlock());
                workshop(4,1,rear-1,WorkshopKind.SAKE_CASK_RACK);
                for(int x:new int[]{c-2,c+4}) {
                    for(int z=9;z<=11;z++)workshop(x,1,z,WorkshopKind.FUMIZUKUE);
                    workshop(x-2,1,10,WorkshopKind.SHOP_BENCH);
                    workshop(x+2,1,10,WorkshopKind.SHOP_BENCH);
                }
                for(int x=4;x<=width-5;x++)set(x,4,3,Blocks.RED_WALL_BANNER.defaultBlockState().setValue(WallBannerBlock.FACING,Direction.NORTH));
                // The wall behind each banner is solid; the opening below remains three blocks high.
                for(int x=3;x<=width-4;x++)set(x,5,3,Blocks.STRIPPED_DARK_OAK_LOG);
            }
            case "workshop" -> {
                workshop(5,1,10,WorkshopKind.STONE_MILL);
                workshop(7,1,12,WorkshopKind.CONNECTED_COUNTER);workshop(7,2,12,WorkshopKind.YAGEN);
                workshop(width-6,1,12,WorkshopKind.MEDICINE_CABINET);
                workshop(width-6,1,8,WorkshopKind.INGREDIENT_BASKET);
                set(5,1,rear-1,Blocks.CRAFTING_TABLE);
                set(c,1,12,Blocks.SPRUCE_SLAB);workshop(c,1,10,WorkshopKind.SHOP_BENCH);
            }
            case "storehouse" -> {
                for(int z:new int[]{9,13,16})for(int x:new int[]{4,5,width-6,width-5}) {
                    set(x,1,z,Blocks.BARREL);set(x,2,z,Blocks.BARREL);
                }
                workshop(c,1,15,WorkshopKind.MERCHANDISE_SHELF);
                for(int z=7;z<=rear-1;z++)set(c,0,z,Blocks.SPRUCE_PLANKS);
                for(int z:new int[]{7,15}) {
                    for(int x=2;x<=width-3;x++)set(x,4,z,Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.X));
                    set(c,3,z,Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING,true));
                }
            }
        }
        var content=new WrittenBookContent(Filterable.passThrough("地下行路"),"路线记录",0,List.of(
                Filterable.passThrough(Component.literal("旧都\n\n主街与南街相通，东侧的石路通往地灵殿。茶间有食物，作业间可磨粉；储物间有行路物资。")),
                Filterable.passThrough(Component.literal("继续下行\n\n从地灵殿大厅的下行口进入地下，经过灼热地狱遗址，沿有护栏的路抵达炉区。炉区外接步道通向原炉体的下层平台。")),
                Filterable.passThrough(Component.literal("此处街屋用途、物资与步道为 Minecraft 游玩适配；并非原作中具名的店铺或剧情。"))),true);
        set(width-5,1,6,Blocks.LECTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LecternBlock.HAS_BOOK,true));
        var lectern=new CompoundTag();lectern.putString("id","minecraft:lectern");
        // Datagen runs before item component binding, so encode the component without constructing an ItemStack.
        var book=new CompoundTag();book.putString("id","minecraft:written_book");book.putInt("count",1);
        var components=new CompoundTag();components.put("minecraft:written_book_content",
                WrittenBookContent.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE),content).getOrThrow());
        book.put("components",components);lectern.put("Book",book);
        data.put(new BlockPos(width-5,1,6),lectern);
    }

    private void specialize(String kind) {
        int c=width/2,rear=depth-5;
        if(kind.equals("market")) {
            for(int x=c-6;x<=c+6;x++)for(int y=1;y<=3;y++)set(x,y,4,Blocks.AIR);
            for(int x=c-7;x<=c+7;x++)for(int z=1;z<=4;z++)set(x,4,z,(x%3==0?Blocks.WHITE_WOOL:Blocks.RED_WOOL));
            for(int x:new int[]{c-7,c+7})for(int y=1;y<=3;y++)set(x,y,1,Blocks.STRIPPED_DARK_OAK_LOG);
            for(int x:new int[]{c-5,c+4}) {workshop(x,1,5,WorkshopKind.MERCHANDISE_SHELF);set(x,2,5,Blocks.LANTERN);}
        } else if(kind.equals("brewery")) {
            for(int x:new int[]{5,width-6})for(int z:new int[]{8,12,rear-1})workshop(x,1,z,WorkshopKind.SAKE_CASK_RACK);
            for(int z=6;z<=rear-1;z++)set(c,0,z,Blocks.POLISHED_ANDESITE);
            for(int x=3;x<width-3;x++)set(x,4,3,Blocks.PURPLE_WOOL);
        } else if(kind.equals("bathhouse")) {
            for(int x=3;x<width-3;x++)for(int z=6;z<rear;z++)for(int y=1;y<=2;y++){set(x,y,z,Blocks.AIR);data.remove(new BlockPos(x,y,z));}
            for(int x=6;x<=width-7;x++)for(int z=9;z<=rear-3;z++) {
                boolean rim=x==6||x==width-7||z==9||z==rear-3;
                set(x,0,z,Blocks.STONE_BRICKS);set(x,1,z,rim?Blocks.SMOOTH_STONE:Blocks.WATER);
            }
            for(int z=8;z<=rear-2;z+=3)for(int x:new int[]{4,width-5})workshop(x,1,z,WorkshopKind.SHOP_BENCH);
            for(int x=4;x<width-4;x+=6){set(x,1,6,Blocks.STRIPPED_DARK_OAK_LOG);set(x,2,6,Blocks.LANTERN);}
        } else if(kind.equals("longhouse")) {
            for(int x:new int[]{6,12,20}) {
                for(int z=rear-4;z<rear;z++)set(x,1,z,Blocks.WHITE_CARPET);
                workshop(x,1,rear-5,WorkshopKind.BOOK_BOX);
            }
            for(int x:new int[]{9,17})for(int z=9;z<rear;z++)for(int y=1;y<=3;y++)set(x,y,z,RDBlocks.SHOJI_PANE.asBlock().defaultBlockState()
                    .setValue(BlockStateProperties.NORTH,true).setValue(BlockStateProperties.SOUTH,true)
                    .setValue(BlockStateProperties.EAST,false).setValue(BlockStateProperties.WEST,false));
        } else if(kind.equals("warehouse")) {
            for(int x:new int[]{4,width-5})for(int z=7;z<=rear-1;z+=3)for(int y=1;y<=3;y++)set(x,y,z,Blocks.BARREL);
            for(int z:new int[]{7,13,rear-1})for(int x=2;x<=width-3;x++)set(x,6,z,Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.X));
        }
    }

    private void workshop(int x,int y,int z,WorkshopKind kind) {set(x,y,z,RDJapaneseSet2Blocks.get(kind).asBlock());}

    private void window(int x,int z,boolean alongX) {
        var screen=RDBlocks.SHOJI_PANE.asBlock().defaultBlockState()
                .setValue(BlockStateProperties.EAST,alongX).setValue(BlockStateProperties.WEST,alongX)
                .setValue(BlockStateProperties.NORTH,!alongX).setValue(BlockStateProperties.SOUTH,!alongX);
        for(int y=2;y<=3;y++) set(x,y,z,screen);
    }
    private void set(int x,int y,int z,Block block){set(x,y,z,block.defaultBlockState());}
    private void set(int x,int y,int z,BlockState state){blocks.put(new BlockPos(x,y,z),state);}
    private static ListTag pos(int x,int y,int z){var p=new ListTag();p.add(IntTag.valueOf(x));p.add(IntTag.valueOf(y));p.add(IntTag.valueOf(z));return p;}
    private CompoundTag export() throws IOException {
        // Templates bypass placement updates: resolve adjoining counters before exporting
        // so isolated worktops and the ends of serving rows retain their visible supports.
        for(var entry:blocks.entrySet())if(entry.getValue().getBlock() instanceof WorkshopCounterBlock) {
            var state=entry.getValue();
            for(int side=0;side<WorkshopConnections.DIRECTIONS.length;side++) {
                var neighbor=blocks.get(entry.getKey().relative(WorkshopConnections.DIRECTIONS[side]));
                state=state.setValue(WorkshopConnections.PROPERTIES[side],neighbor!=null&&neighbor.getBlock() instanceof WorkshopCounterBlock);
            }
            entry.setValue(state);
        }
        var root=new CompoundTag();var palette=new ListTag();var entries=new ListTag();
        var indices=new LinkedHashMap<BlockState,Integer>();
        blocks.forEach((p,state)->{
            int i=indices.computeIfAbsent(state,s->{palette.add(NbtUtils.writeBlockState(s));return indices.size();});
            var entry=new CompoundTag();entry.put("pos",pos(p.getX(),p.getY(),p.getZ()));entry.putInt("state",i);
            if(p.equals(new BlockPos(4,1,7))&&state.is(Blocks.BARREL)) {
                var data=new CompoundTag();data.putString("id","minecraft:barrel");
                data.putString("LootTable","reverie_dreams:chest/gensokyo/old_hell_supplies");entry.put("nbt",data);
            }
            if(data.containsKey(p))entry.put("nbt",data.get(p).copy());
            entries.add(entry);
        });
        root.putInt("DataVersion",SharedConstants.getCurrentVersion().dataVersion().version());
        root.put("size",pos(width,height,depth));root.put("palette",palette);root.put("blocks",entries);root.put("entities",new ListTag());
        String sourceHash=GensokyoStructureTemplateProvider.fingerprint(root);
        var metadata=new CompoundTag();metadata.putInt("version",1);metadata.putInt("content_version",4);metadata.putInt("actors_version",1);
        metadata.putString("source_sha256",sourceHash);metadata.putString("content_sha256",sourceHash);metadata.put("size",pos(width,height,depth));
        root.put("reverie_structure_metadata",metadata);
        return root;
    }
}
