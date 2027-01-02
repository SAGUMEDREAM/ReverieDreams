package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopKind;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.WallBannerBlock;


final class OldCapitalPublicBuildings {
    static void laneShop(OldCapitalTemplates building, boolean kitchen) {
        building.width=kitchen ? 15 : 13;
        building.depth=kitchen ? 11 : 10;
        building.height=kitchen ? 12 : 10;
        int c=building.width/2;
        int rear=building.depth-2;
        for(int x=0;x<building.width;x++) for(int z=0;z<building.depth;z++) {
            building.set(x,0,z,z<3 ? Blocks.STRIPPED_SPRUCE_WOOD : Blocks.SPRUCE_PLANKS);
            for(int y=1;y<building.height;y++)building.set(x,y,z,Blocks.AIR);
            boolean end=x==1 || x==building.width-2;
            boolean back=z==rear;
            if((end && z>=2 && z<=rear) || (back && x>=1 && x<building.width-1)) {
                for(int y=1;y<=4;y++) building.set(x,y,z,(z==2 || end && back) ? Blocks.STRIPPED_DARK_OAK_LOG :
                        y==1 || kitchen ? Blocks.SPRUCE_PLANKS : RDBlocks.SHIKKUI_BLOCK.asBlock());
            }
        }
        for(int x=1;x<=building.width-2;x++) building.set(x,4,1,Blocks.DARK_OAK_WOOD);
        for(int x:new int[]{1,building.width-2}) for(int y=1;y<4;y++) building.set(x,y,1,Blocks.STRIPPED_SPRUCE_LOG);
        for(int x=2;x<building.width-2;x++) {
            if(Math.abs(x-c)<=1) continue;
            building.workshop(x,1,2,WorkshopKind.CONNECTED_COUNTER);
            if(x%3==0) building.set(x,3,1,(kitchen?Blocks.RED_WALL_BANNER:Blocks.CYAN_WALL_BANNER).defaultBlockState().setValue(WallBannerBlock.FACING,Direction.NORTH));
            if(x%3==0)building.set(x,3,2,Blocks.STRIPPED_DARK_OAK_LOG);
        }
        for(int x:new int[]{c-2,c+2})building.set(x,3,1,Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING,true));
        if(kitchen) {
            for(int z=4;z<=rear-1;z++) {
                building.set(2,1,z,z==5?Blocks.SMOKER:Blocks.POLISHED_BLACKSTONE_BRICKS);
                building.set(building.width-3,1,z,Blocks.SPRUCE_SLAB);
            }
            for(int y=2;y<building.height-2;y++) building.set(2,y,5,Blocks.BRICKS);
            building.set(2,building.height-2,5,Blocks.BRICK_WALL);
            building.workshop(4,2,2,WorkshopKind.INGREDIENT_BASKET);
            building.set(c+3,2,2,RDBlocks.TEA_SET.asBlock());
        } else {
            for(int x=2;x<=4;x++)building.set(x,1,rear-1,Blocks.WATER_CAULDRON);
            building.set(building.width-3,1,rear-1,Blocks.LOOM);
            for(int x=3;x<building.width-3;x++){
                building.set(x,4,6,Blocks.STRIPPED_SPRUCE_WOOD);
                if(x<c-1 || x>c+1)building.set(x,3,6,(x%2==0 ? Blocks.BLUE_WALL_BANNER : Blocks.LIGHT_BLUE_WALL_BANNER).defaultBlockState()
                        .setValue(WallBannerBlock.FACING,Direction.NORTH));
                if(x<c-1 || x>c+1)building.set(x,3,7,Blocks.SPRUCE_PLANKS);
            }
            building.workshop(3,2,2,WorkshopKind.MERCHANDISE_SHELF);
        }
        building.set(c,1,rear,Blocks.AIR);building.set(c,2,rear,Blocks.AIR);
        }

    static void springPavilion(OldCapitalTemplates building) {
        for(int x=0;x<building.width;x++) for(int z=0;z<building.depth;z++) {
            int edge=Math.min(Math.min(x,building.width-1-x),Math.min(z,building.depth-1-z));
            for(int y=1;y<building.height;y++) building.set(x,y,z,Blocks.AIR);
            building.set(x,0,z,edge<=1 ? Blocks.POLISHED_TUFF : Blocks.TUFF_BRICKS);
            if(edge>=6) building.set(x,0,z,Blocks.PRISMARINE_BRICKS);
            if(edge==6) building.set(x,1,z,Blocks.POLISHED_ANDESITE);
            if(edge>6) building.set(x,1,z,Blocks.WATER);
        }
        for(int x:new int[]{3,15}) for(int z:new int[]{3,15}) {
            building.set(x,1,z,Blocks.CHISELED_TUFF_BRICKS);
            for(int y=2;y<=6;y++) building.set(x,y,z,Blocks.POLISHED_BASALT);
            building.set(x,7,z,Blocks.DARK_OAK_PLANKS);
        }
        for(int t=3;t<=15;t++) for(int side:new int[]{3,15}) {
            building.set(t,6,side,Blocks.DARK_OAK_WOOD);building.set(side,6,t,Blocks.DARK_OAK_WOOD);
        }
        for(int z:new int[]{3,15}) for(int x:new int[]{6,12})
            building.set(x,5,z,Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING,true));
        for(int z=6;z<13;z++) for(int x:new int[]{2,16}) building.set(x,1,z,Blocks.POLISHED_TUFF_SLAB);
        }

    static void fireproofStore(OldCapitalTemplates building) {
        int rear=building.depth-5;
        for(int x=2;x<building.width-2;x++) for(int z=4;z<=rear;z++) {
            if(x!=2 && x!=building.width-3 && z!=4 && z!=rear) continue;
            // Retain both delivery openings and their existing approach width.
            if(z==4 && Math.abs(x-building.width/2)<2 || z==rear && x==building.width-7) continue;
            for(int y=1;y<building.wallHeight;y++) {
                Block block=y<3 ? Blocks.TUFF_BRICKS : RDBlocks.SHIKKUI_BLOCK.asBlock();
                if((x==2 || x==building.width-3) && z%6==1 && y==building.wallHeight-1) block=Blocks.IRON_BARS;
                building.set(x,y,z,block);
            }
        }
        for(int xx:new int[]{building.width/2-2,building.width/2+2}) for(int y=1;y<=4;y++) building.set(xx,y,4,Blocks.DARK_OAK_PLANKS);
        for(int x=building.width/2-3;x<=building.width/2+3;x++) building.set(x,4,4,Blocks.POLISHED_TUFF);
        }

    private OldCapitalPublicBuildings() {}
}
