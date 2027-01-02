package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseSet2Blocks;
import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopDeskBlock;
import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopKind;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallBannerBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;


final class OldCapitalStreetHouses {
    static void house(OldCapitalTemplates building, String kind) {
        // Explicit air removes underground fill inside the room and beneath the overhanging roof.
        int center=building.width/2,rear=building.depth-5,ridge=building.depth/2;
        for (int x=0; x<building.width; x++) for (int z=0; z<building.depth; z++) {
            building.set(x,0,z,Blocks.STONE_BRICKS);
            for (int y=1; y<building.height; y++) building.set(x,y,z,Blocks.AIR);
        }
        for (int x=2; x<=building.width-3; x++) for (int z=4; z<=rear; z++) {
            boolean wall=x==2||x==building.width-3||z==4||z==rear;
            building.set(x,0,z,RDBlocks.TATAMI_BLOCK.asBlock());
            if (wall) for(int y=1;y<=building.wallHeight;y++) building.set(x,y,z,RDBlocks.SHIKKUI_BLOCK.asBlock());
        }
        for (int x:new int[]{2,center-2,center+2,building.width-3}) for(int z:new int[]{4,rear})
            for(int y=1;y<=building.wallHeight;y++) building.set(x,y,z,Blocks.STRIPPED_DARK_OAK_LOG);
        for(int z:new int[]{4,ridge,rear}) for(int x:new int[]{2,building.width-3})
            for(int y=1;y<=building.wallHeight;y++) building.set(x,y,z,Blocks.STRIPPED_DARK_OAK_LOG);
        for(int x=2;x<=building.width-3;x++) for(int z:new int[]{4,rear})
            building.set(x,building.wallHeight,z,Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.X));
        for(int z=4;z<=rear;z++) for(int x:new int[]{2,building.width-3})
            building.set(x,building.wallHeight,z,Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.Z));
        for(int x:new int[]{4,5,6,building.width-7,building.width-6,building.width-5}) for(int z:new int[]{4,rear}) building.window(x,z,true);
        for(int z:new int[]{6,7,rear-3,rear-2}) for(int x:new int[]{2,building.width-3}) building.window(x,z,false);
        for(int x=center-1;x<=center+1;x++) for(int y=1;y<=3;y++) building.set(x,y,4,Blocks.AIR);
        for(int x=center-1;x<=center+1;x++) for(int z=0;z<=3;z++) building.set(x,0,z,Blocks.SPRUCE_PLANKS);

        // Supported warm lights and a clear three-block entrance keep the room useful in survival.
        for(int x:new int[]{center-3,center+3}) {
            building.set(x,1,3,Blocks.STRIPPED_DARK_OAK_LOG);building.set(x,2,3,Blocks.LANTERN);
        }
        building.set(5,1,10,RDBlocks.ANDON.asBlock());building.set(13,1,10,RDBlocks.ANDON.asBlock());
        for(int x=7;x<=11;x++) building.set(x,1,11,Blocks.SPRUCE_SLAB);
        building.set(4,1,12,Blocks.CRAFTING_TABLE);building.set(14,1,12,Blocks.BARREL);
        building.set(4,1,7,Blocks.BARREL);
        for(int z=7;z<=9;z++) building.set(14,1,z,Blocks.WHITE_CARPET);
        }

    static void frontage(OldCapitalTemplates building, String kind) {
        int c=building.width/2,rear=building.depth-5;
        for(int x=2;x<building.width-2;x++)for(int z=2;z<=3;z++)building.set(x,0,z,Blocks.SPRUCE_PLANKS);
        for(int z=rear+1;z<building.depth;z++)
            for(int x=2;x<building.width-2;x++)building.set(x,0,z,z==building.depth-2?Blocks.TUFF_BRICKS:Blocks.GRAVEL);
        // Rear delivery threshold is intentionally offset from the main door.
        int service=building.width-7;
        for(int y=1;y<=2;y++)building.set(service,y,rear,Blocks.AIR);
        building.set(service,0,rear,Blocks.STRIPPED_SPRUCE_WOOD);
        for(int x:new int[]{3,building.width-4}) {
            for(int y=1;y<=4;y++)building.set(x,y,2,Blocks.STRIPPED_SPRUCE_LOG);
        }
        for(int x=2;x<=building.width-3;x++) {
            building.set(x,4,2,Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.X));
            building.set(x,4,1,Blocks.DEEPSLATE_TILE_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.SOUTH));
            building.set(x,4,3,Blocks.DEEPSLATE_TILES);
        }
        for(int x:new int[]{c-3,c+3}) {
            building.set(x,1,3,Blocks.AIR);building.set(x,2,3,Blocks.AIR);
            building.set(x,3,2,Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING,true));
        }
        switch(kind) {
            case "house" -> {
                building.workshop(4,1,3,WorkshopKind.SHOP_BENCH);
                building.set(building.width-5,1,3,Blocks.POTTED_FERN);
                building.set(4,1,9,RDJapaneseSet2Blocks.get(WorkshopKind.FUMIZUKUE).asBlock().defaultBlockState()
                        .setValue(WorkshopDeskBlock.ACCESSORY, WorkshopDeskBlock.Accessory.INKSTONE));
            }
            case "residence" -> {
                building.workshop(4,1,3,WorkshopKind.FLOWER_VASE);
                building.guestLoft(false);
            }
            case "workshop" -> {
                for(int x=4;x<=7;x++) building.workshop(x,1,3,WorkshopKind.CONNECTED_COUNTER);
                building.workshop(5,2,3,WorkshopKind.HERB_DRYING_TRAY);
                building.workshop(7,2,3,WorkshopKind.INGREDIENT_BASKET);
                building.workshop(building.width-6,1,rear-1,WorkshopKind.MEDICINE_JAR_RACK);
            }
            case "storehouse","warehouse" -> {
                for(int x=4;x<=6;x++)building.set(x,1,2,Blocks.BARREL);
                building.set(5,2,2,Blocks.BARREL);
                building.guestLoft(true);
            }
            case "teahouse" -> {
                building.noren(Blocks.RED_WALL_BANNER);
                building.workshop(4,1,2,WorkshopKind.SHOP_BENCH);
                building.set(building.width-6,1,3,Blocks.SMOOTH_STONE);
                building.set(building.width-6,2,3,RDBlocks.TEA_SET.asBlock());
            }
            case "brewery" -> {
                for(int x=4;x<=6;x++)building.workshop(x,1,2,WorkshopKind.SAKE_CASK_RACK);
                for(int x=c-2;x<=c+2;x++)building.set(x,3,4,Blocks.PURPLE_WALL_BANNER.defaultBlockState()
                        .setValue(WallBannerBlock.FACING,Direction.NORTH));
                for(int x=c-2;x<=c+2;x++)building.set(x,3,5,Blocks.DARK_OAK_LOG.defaultBlockState()
                        .setValue(RotatedPillarBlock.AXIS,Direction.Axis.X));
                building.set(building.width-8,1,10,Blocks.WATER_CAULDRON);
                building.set(building.width-8,1,11,Blocks.CAULDRON);
            }
            case "market" -> {
                for (int x : new int[]{3,building.width-4}) {
                    for (int y=1;y<=4;y++) building.set(x,y,1,Blocks.STRIPPED_DARK_OAK_LOG);
                    building.set(x,3,0,Blocks.YELLOW_WALL_BANNER.defaultBlockState().setValue(WallBannerBlock.FACING,Direction.NORTH));
                }
                building.noren(Blocks.GREEN_WALL_BANNER);
                for(int x=4;x<=7;x++)building.workshop(x,1,2,WorkshopKind.CONNECTED_COUNTER);
                building.workshop(4,2,2,WorkshopKind.INGREDIENT_BASKET);
                building.workshop(7,2,2,WorkshopKind.BOOK_STACK);
                // Keep all four north-facing shelves clear of the banner post at width - 5.
                for(int x=building.width-9;x<=building.width-6;x++)building.workshop(x,1,2,WorkshopKind.MERCHANDISE_SHELF);
            }
            case "longhouse" -> {
                // Two additional room doors open onto the common gallery.
                for(int door:new int[]{6,building.width-7})for(int y=1;y<=3;y++)building.set(door,y,4,Blocks.AIR);
                for(int x:new int[]{11,building.width-12})building.workshop(x,1,3,WorkshopKind.SHOP_BENCH);
                for(int x:new int[]{6,12,20})building.set(x,1,rear-1,Blocks.RED_CARPET);
            }
            case "bathhouse" -> {building.noren(Blocks.CYAN_WALL_BANNER);building.bathDetails();}
        }
        }

    static void upperFloor(OldCapitalTemplates b,String kind) {
        int c=b.width/2, back=b.depth-5;
        boolean inn=kind.equals("residence_inn"), tea=kind.equals("teahouse");
        if (inn || tea) {
            b.guestLoft(false);
            for (int x=3;x<b.width-3;x++) for (int z=5;z<back;z++)
                if (x<5 || x>6 || z==5 || z>=11) b.set(x,4,z,Blocks.SPRUCE_PLANKS);
            for (int x : new int[]{c-4,c+4}) {
                b.set(x,5,5,Blocks.RED_CARPET);
                b.set(x,5,back-2,Blocks.SPRUCE_SLAB);
            }
            if (inn) {
                b.noren(Blocks.BLUE_WALL_BANNER);
                for (int x : new int[]{11,12}) b.workshop(x,1,7,WorkshopKind.CONNECTED_COUNTER);
                b.workshop(12,2,7,WorkshopKind.BOOK_STACK);
            }
        }
        if (kind.equals("residence_courtyard")) {
            // Open garden beyond the rear gallery, completely outside the main ridge.
            for (int x=3;x<=10;x++) for (int z=back+1;z<b.depth;z++) {
                boolean border=x==3 || x==10 || z==b.depth-1;
                b.set(x,0,z,border ? Blocks.POLISHED_TUFF : Blocks.MOSS_BLOCK);
                if (border) b.set(x,1,z,Blocks.TUFF_BRICK_SLAB);
            }
            b.set(5,1,back+2,Blocks.FLOWERING_AZALEA);
            b.set(6,1,back+2,Blocks.AZALEA);
            b.set(8,1,back+2,Blocks.WATER_CAULDRON);
            b.set(4,1,back+3,Blocks.POLISHED_TUFF);
            b.set(4,2,back+3,Blocks.LANTERN);
            for (int x=5;x<=9;x++) b.window(x,back,true);
        }
        if (tea || inn) {
            // A narrow gallery, supported at the same bays as the shop below.
            for (int x=3;x<b.width-3;x++) {
                b.set(x,4,2,Blocks.SPRUCE_PLANKS);
                b.set(x,5,2,Blocks.DARK_OAK_FENCE.defaultBlockState()
                        .setValue(BlockStateProperties.WEST,x>3).setValue(BlockStateProperties.EAST,x<b.width-4));
                if (x==3 || x==b.width-4 || Math.abs(x-c)==3) {
                    for (int y=5;y<8;y++) b.set(x,y,2,Blocks.STRIPPED_SPRUCE_LOG);
                }
            }
        }
        if (kind.equals("brewery")) {
            for (int x : new int[]{4,b.width-5}) {
                for (int y=1;y<5;y++) b.set(x,y,3,Blocks.STRIPPED_MANGROVE_LOG);
                b.set(x,3,2,Blocks.PURPLE_WALL_BANNER.defaultBlockState().setValue(WallBannerBlock.FACING,Direction.NORTH));
            }
        }
        // Dark rails frame translucent paper panels. Keep the central entrance three wide.
        for (int x=2;x<b.width-2;x++) {
            int a=Math.abs(x-c);
            boolean post=x==2 || x==b.width-3 || a==2 || a==6;
            for (int z : new int[]{4,back}) {
                if (b.wallHeight>=7) {
                    b.set(x,5,z,Blocks.DARK_OAK_WOOD);
                    if (!post && a>0 && !kind.equals("warehouse") && !kind.equals("storehouse")) {
                        b.set(x,6,z,a%3==0 ? Blocks.OCHRE_FROGLIGHT : Blocks.BIRCH_PLANKS);
                        b.set(x,6,z==4 ? 3 : back+1,Blocks.DARK_OAK_TRAPDOOR.defaultBlockState()
                                .setValue(TrapDoorBlock.OPEN,true).setValue(TrapDoorBlock.FACING,z==4 ? Direction.NORTH : Direction.SOUTH));
                    }
                    if (post) for(int y=5;y<b.wallHeight;y++) b.set(x,y,z,Blocks.STRIPPED_DARK_OAK_LOG);
                }
            }
            if (a>=2 && a<=c-2) {
                b.set(x,4,2,Blocks.DARK_OAK_WOOD);
                if (a==2 || a==c-3 && !kind.equals("brewery")) b.set(x,3,2,Blocks.STRIPPED_DARK_OAK_LOG);
            }
        }
        if (kind.equals("brewery") || tea || inn || kind.equals("bathhouse")) {
            for (int x : new int[]{3,b.width-4}) for (int y=1;y<4;y++)
                b.set(x,y,2,kind.equals("brewery") ? Blocks.STRIPPED_MANGROVE_LOG : Blocks.STRIPPED_SPRUCE_LOG);
        }
    }
    private OldCapitalStreetHouses() {}
}
