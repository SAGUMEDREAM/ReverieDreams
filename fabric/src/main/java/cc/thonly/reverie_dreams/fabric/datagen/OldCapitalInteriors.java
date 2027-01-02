package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseSet2Blocks;
import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopKind;
import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopDeskBlock;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BrewingStandBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallBannerBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.List;

final class OldCapitalInteriors {
    static void guestLoft(OldCapitalTemplates building, boolean storage) {
        int rear=building.depth-5;
        // A two-wide flight in the west aisle climbs towards the back. The stairwell remains open.
        for(int z=6;z<=rear-2;z++)for(int x=5;x<building.width-4;x++) {
            if(x<=6 && z<11)continue;
            building.set(x,4,z,Blocks.SPRUCE_PLANKS);
        }
        for(int step=0;step<4;step++)for(int x=5;x<=6;x++){
            int z=7+step;
            for(int y=1;y<=step;y++)building.set(x,y,z,Blocks.SPRUCE_PLANKS);
            building.set(x,step+1,z,Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.SOUTH));
            for(int y=step+2;y<=step+3;y++)building.set(x,y,z,Blocks.AIR);
        }
        for(int x=8;x<=building.width-6;x++)building.set(x,5,6,Blocks.SPRUCE_FENCE.defaultBlockState()
                .setValue(BlockStateProperties.EAST,x<building.width-6).setValue(BlockStateProperties.WEST,x>8));
        for(int x:new int[]{8,building.width-6}) {
            building.set(x,5,rear-3,storage?Blocks.BARREL:Blocks.BLUE_CARPET);
            building.set(x,5,rear-4,storage?Blocks.BARREL:Blocks.WHITE_CARPET);
        }
        building.set(building.width-6,5,8,RDBlocks.ANDON.asBlock());
        }

    static void bathDetails(OldCapitalTemplates building) {
        int c=building.width/2;
        // Offset dressing screens frame the dry entrance, leaving two side aisles beside the stone bath.
        for(int x:new int[]{5,6,7,building.width-8,building.width-7,building.width-6}) {
            building.set(x,1,7,Blocks.SPRUCE_PLANKS);
            building.set(x,2,7,Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.OPEN,true));
        }
        for(int x:new int[]{c-4,c+4}) {
            building.set(x,1,5,Blocks.BARREL);building.set(x,2,5,Blocks.WHITE_CARPET);
            building.set(x,1,8,Blocks.SMOOTH_STONE_SLAB);
        }
        for(int x=c-2;x<=c+2;x++) {
            building.set(x,1,8,Blocks.SMOOTH_STONE_SLAB);
            building.set(x,1,10,Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.NORTH).setValue(StairBlock.WATERLOGGED,true));

        }
        for(int x:new int[]{8,building.width-9}) {
            building.set(x,2,building.depth-8,Blocks.POLISHED_ANDESITE);
            building.set(x,3,building.depth-8,Blocks.LANTERN);
        }
        }

    static void furnish(OldCapitalTemplates building, String kind,HolderLookup.Provider registries) {
        int c=building.width/2,rear=building.depth-5;
        for(int x=3;x<building.width-3;x++)for(int z=5;z<rear;z++)for(int y=1;y<=2;y++)building.set(x,y,z,Blocks.AIR);
        building.set(4,1,7,Blocks.BARREL);
        var barrel=new CompoundTag();barrel.putString("id","minecraft:barrel");
        String provisions=switch(kind) {
            case "residence" -> "rest";
            case "market" -> "teahouse";
            case "brewery" -> "storehouse";
            default -> kind;
        };
        barrel.putString("LootTable","reverie_dreams:chest/gensokyo/old_capital_"+provisions);
        building.data.put(new BlockPos(4,1,7),barrel);
        building.set(building.width-5,1,rear-2,RDBlocks.ANDON.asBlock());
        switch(kind) {
            case "residence" -> {
                for(int z=8;z<=10;z++)building.set(building.width-5,1,z,Blocks.WHITE_CARPET);
                building.workshop(5,1,rear-2,WorkshopKind.FUMIZUKUE);
                building.set(5,1,rear-2,RDJapaneseSet2Blocks.get(WorkshopKind.FUMIZUKUE).asBlock().defaultBlockState()
                        .setValue(WorkshopDeskBlock.ACCESSORY,WorkshopDeskBlock.Accessory.INKSTONE));
                building.workshop(7,1,rear-2,WorkshopKind.BOOK_BOX);
                building.workshop(c,1,10,WorkshopKind.SHOP_BENCH);
                for(int x=c-1;x<=c+1;x++)building.set(x,1,8,Blocks.SPRUCE_SLAB);
            }
            case "teahouse" -> {
                // A wider open serving frontage and actual sitting furniture distinguish this lot.
                for(int x=c-3;x<=c+3;x++)for(int y=1;y<=3;y++)building.set(x,y,4,Blocks.AIR);
                for(int x=c+2;x<=c+5;x++)building.workshop(x,1,6,WorkshopKind.CONNECTED_COUNTER);
                building.set(c+3,2,6,RDBlocks.TEA_SET.asBlock());
                building.workshop(4,1,rear-1,WorkshopKind.SAKE_CASK_RACK);
                for(int x:new int[]{c-2,c+4}) {
                    for(int z=9;z<=11;z++)building.workshop(x,1,z,WorkshopKind.FUMIZUKUE);
                    building.workshop(x-2,1,10,WorkshopKind.SHOP_BENCH);
                    building.workshop(x+2,1,10,WorkshopKind.SHOP_BENCH);
                }
                for(int x=4;x<=building.width-5;x++)building.set(x,4,3,Blocks.RED_WALL_BANNER.defaultBlockState().setValue(WallBannerBlock.FACING,Direction.NORTH));
                // The wall behind each banner is solid; the opening below remains three blocks high.
                for(int x=3;x<=building.width-4;x++)building.set(x,5,3,Blocks.STRIPPED_DARK_OAK_LOG);
            }
            case "workshop" -> {
                building.workshop(5,1,10,WorkshopKind.STONE_MILL);
                building.workshop(7,1,12,WorkshopKind.CONNECTED_COUNTER);building.workshop(7,2,12,WorkshopKind.YAGEN);
                building.workshop(building.width-6,1,12,WorkshopKind.MEDICINE_CABINET);
                building.workshop(building.width-6,1,8,WorkshopKind.INGREDIENT_BASKET);
                building.set(5,1,rear-1,Blocks.CRAFTING_TABLE);
                building.set(c,1,12,Blocks.SPRUCE_SLAB);building.workshop(c,1,10,WorkshopKind.SHOP_BENCH);
            }
            case "storehouse" -> {
                for(int z:new int[]{9,13,16})for(int x:new int[]{4,5,building.width-6,building.width-5}) {
                    building.set(x,1,z,Blocks.BARREL);building.set(x,2,z,Blocks.BARREL);
                }
                building.workshop(c,1,15,WorkshopKind.MERCHANDISE_SHELF);
                for(int z=7;z<=rear-1;z++)building.set(c,0,z,Blocks.SPRUCE_PLANKS);
                // Keep the beam and its lantern on the approach side of the first riser.
                for(int z:new int[]{6,15}) {
                    for(int x=2;x<=building.width-3;x++)building.set(x,4,z,Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.X));
                    building.set(c,3,z,Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING,true));
                }
            }
        }
        var content=new WrittenBookContent(Filterable.passThrough("地下行路"),"路线记录",0,List.of(
                Filterable.passThrough(Component.literal("旧都\n\n主街与南街相通，东侧的石路通往地灵殿。茶间有食物，作业间可磨粉；储物间有行路物资。")),
                Filterable.passThrough(Component.literal("继续下行\n\n从地灵殿大厅的下行口进入地下，经过灼热地狱遗址，沿有护栏的路抵达炉区。炉区外接步道通向原炉体的下层平台。")),
                Filterable.passThrough(Component.literal("此处街屋用途、物资与步道为 Minecraft 游玩适配；并非原作中具名的店铺或剧情。"))),true);
        building.set(building.width-5,1,6,Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.HAS_BOOK,true));
        var lectern=new CompoundTag();lectern.putString("id","minecraft:lectern");
        // Datagen runs before item component binding, so encode the component without constructing an ItemStack.
        var book=new CompoundTag();book.putString("id","minecraft:written_book");book.putInt("count",1);
        var components=new CompoundTag();components.put("minecraft:written_book_content",
                WrittenBookContent.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE),content).getOrThrow());
        book.put("components",components);lectern.put("Book",book);
        building.data.put(new BlockPos(building.width-5,1,6),lectern);
        }

    static void specialize(OldCapitalTemplates building, String kind) {
        int c=building.width/2,rear=building.depth-5;
        if(kind.equals("market")) {
            for(int x=c-6;x<=c+6;x++)for(int y=1;y<=3;y++)building.set(x,y,4,Blocks.AIR);
            for(int x=c-7;x<=c+7;x++)for(int z=1;z<=4;z++)building.set(x,4,z,(x%3==0?Blocks.YELLOW_WOOL:Blocks.GREEN_WOOL));
            for(int x:new int[]{c-7,c+7})for(int y=1;y<=3;y++)building.set(x,y,1,Blocks.STRIPPED_DARK_OAK_LOG);
            // Left: a produce bar with visible stock, room to serve behind it, and high hanging light.
            for(int z=7;z<=11;z++)building.workshop(8,1,z,WorkshopKind.CONNECTED_COUNTER);
            building.set(8,2,7,Blocks.PUMPKIN);building.workshop(8,2,9,WorkshopKind.INGREDIENT_BASKET);building.set(8,2,11,Blocks.MELON);
            for(int x=4;x<=6;x++)building.workshop(x,1,12,WorkshopKind.MERCHANDISE_SHELF);
            building.set(5,2,12,Blocks.HAY_BLOCK);
            // Right: cloth bolts hang above an indigo mat; the third stall sells paper and books.
            for(int z=8;z<=12;z++) {
                building.set(18,1,z,(z%2==0?Blocks.BLUE_WOOL:Blocks.CYAN_WOOL));
                building.set(18,2,z,(z%2==0?Blocks.WHITE_WOOL:Blocks.BLUE_WOOL));
            }
            for(int x=14;x<=16;x++)building.workshop(x,1,8,WorkshopKind.CONNECTED_COUNTER);
            building.workshop(14,2,8,WorkshopKind.BOOK_BOX);building.workshop(16,2,8,WorkshopKind.BOOK_STACK);
            for(int x=13;x<=16;x++)building.set(x,1,11,Blocks.BLUE_CARPET);
            for(int x:new int[]{8,17}) {
                for(int y=1;y<=4;y++)building.set(x,y,13,Blocks.STRIPPED_SPRUCE_LOG);
                building.set(x,4,12,Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.Z));
                building.set(x,3,12,Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING,true));
            }
        } else if(kind.equals("brewery")) {
            // Deliveries enter at the front, passing a bottling bench and two broad timber vats.
            for(int x=13;x<=17;x++)building.workshop(x,1,8,WorkshopKind.CONNECTED_COUNTER);
            building.bottleStand(14,8);building.bottleStand(16,8);
            for(int[] vat:List.of(new int[]{6,11},new int[]{14,14})) {
                int vx=vat[0],vz=vat[1];
                for(int x=vx-1;x<=vx+1;x++)for(int z=vz-1;z<=vz+1;z++) {
                    building.set(x,0,z,Blocks.POLISHED_ANDESITE);
                    building.set(x,1,z,x==vx&&z==vz ? Blocks.WATER : Blocks.STRIPPED_SPRUCE_LOG);
                }
                building.set(vx,2,vz-1,Blocks.SPRUCE_SLAB);
            }
            for(int x=4;x<=8;x+=2)building.workshop(x,1,rear-2,WorkshopKind.SAKE_CASK_RACK);
            building.workshop(5,1,8,WorkshopKind.STONE_MILL);
            for(int z=6;z<=rear-1;z++)building.set(c,0,z,Blocks.POLISHED_ANDESITE);
            for(int x=3;x<building.width-3;x++)building.set(x,4,3,Blocks.PURPLE_WOOL);
        } else if(kind.equals("bathhouse")) {
            for(int x=3;x<building.width-3;x++)for(int z=6;z<rear;z++)for(int y=1;y<=2;y++){building.set(x,y,z,Blocks.AIR);building.data.remove(new BlockPos(x,y,z));}
            for(int x=6;x<=building.width-7;x++)for(int z=9;z<=rear-3;z++) {
                boolean rim=x==6||x==building.width-7||z==9||z==rear-3;
                building.set(x,0,z,Blocks.STONE_BRICKS);building.set(x,1,z,rim?Blocks.SMOOTH_STONE:Blocks.WATER);
            }
            for(int z=8;z<=rear-2;z+=3)for(int x:new int[]{4,building.width-5})building.workshop(x,1,z,WorkshopKind.SHOP_BENCH);
            for(int x=4;x<building.width-4;x+=6){building.set(x,1,6,Blocks.STRIPPED_DARK_OAK_LOG);building.set(x,2,6,Blocks.LANTERN);}
        } else if(kind.equals("longhouse")) {
            for(int x:new int[]{6,12,20}) {
                for(int z=rear-4;z<rear;z++)building.set(x,1,z,Blocks.WHITE_CARPET);
                building.workshop(x,1,rear-5,WorkshopKind.BOOK_BOX);
            }
            for(int x:new int[]{9,17})for(int z=9;z<rear;z++)for(int y=1;y<=3;y++)building.set(x,y,z,RDBlocks.SHOJI_PANE.asBlock().defaultBlockState()
                    .setValue(BlockStateProperties.NORTH,true).setValue(BlockStateProperties.SOUTH,true)
                    .setValue(BlockStateProperties.EAST,false).setValue(BlockStateProperties.WEST,false));
        } else if(kind.equals("warehouse")) {
            for(int x:new int[]{4,building.width-5})for(int z=7;z<=rear-1;z+=3)for(int y=1;y<=3;y++)building.set(x,y,z,Blocks.BARREL);
            for(int z:new int[]{7,13,rear-1})for(int x=2;x<=building.width-3;x++)building.set(x,7,z,Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.X));
        }
        }

    static void bottleStand(OldCapitalTemplates building, int x,int z) {
        var state=Blocks.BREWING_STAND.defaultBlockState();
        var items=new ListTag();
        for(int slot=0;slot<3;slot++) {
            state=state.setValue(BrewingStandBlock.HAS_BOTTLE[slot],true);
            // Populate the actual inventory so the stand retains its visible bottles on a server tick.
            var bottle=new CompoundTag();
            bottle.putByte("Slot",(byte)slot);bottle.putString("id","minecraft:potion");bottle.putInt("count",1);
            var potion=new CompoundTag();potion.putString("potion","minecraft:water");
            var components=new CompoundTag();components.put("minecraft:potion_contents",potion);
            bottle.put("components",components);items.add(bottle);
        }
        building.set(x,2,z,state);
        var stand=new CompoundTag();stand.putString("id","minecraft:brewing_stand");stand.put("Items",items);
        building.data.put(new BlockPos(x,2,z),stand);
        }
    private OldCapitalInteriors() {}
}
