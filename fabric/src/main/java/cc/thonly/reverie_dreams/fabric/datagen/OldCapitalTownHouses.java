package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopKind;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.List;

/**
 * Narrow town houses for the terraced streets. The eave stands on the street line, the shop front is
 * two blocks behind it, and an earthen passage runs straight through to the back door.
 */
final class OldCapitalTownHouses {
    static final List<String> KINDS=List.of("lattice","izakaya","dwelling","tavern","merchant","sweets","ryotei","corner_store");
    private static final int DEPTH=17, FRONT=2, REAR=14;

    private final OldCapitalTemplates b;
    private final String kind;
    private final int width, middle, eave;
    private final boolean corner;
    private final int west, east;
    private final Block post;

    private OldCapitalTownHouses(OldCapitalTemplates template,String kind) {
        b=template;
        this.kind=kind;
        corner=kind.equals("ryotei") || kind.equals("corner_store");
        width=switch (kind) {
            case "lattice","izakaya","dwelling" -> 7;
            case "ryotei","corner_store" -> 11;
            default -> 9;
        };
        eave=switch (kind) {
            case "lattice","dwelling","sweets" -> 7;
            case "ryotei" -> 12;
            case "corner_store" -> 9;
            default -> 8;
        };
        middle=width/2;
        west=corner ? 1 : 0;
        east=width-1-west;
        post=kind.equals("izakaya") || kind.equals("sweets") ? Blocks.STRIPPED_SPRUCE_LOG : Blocks.STRIPPED_DARK_OAK_LOG;
        b.width=width;
        b.depth=DEPTH;
        b.height=eave+7;
    }

    static OldCapitalTemplates build(String kind) {
        var template=new OldCapitalTemplates();
        var house=new OldCapitalTownHouses(template,kind);
        house.shell();
        house.interior();
        house.front();
        if (house.corner) house.cornerRoof(); else house.terraceRoof();
        return template;
    }

    private void shell() {
        for (int x=0;x<width;x++) for (int z=0;z<DEPTH;z++) {
            boolean inside=x>west && x<east && z>FRONT && z<REAR;
            b.set(x,0,z,z<FRONT ? Blocks.POLISHED_TUFF : z>REAR ? Blocks.GRAVEL : !inside ? Blocks.STONE_BRICKS
                    : Math.abs(x-middle)<=(corner ? 1 : 0) || z<=6 || z>=12 ? Blocks.POLISHED_ANDESITE : RDBlocks.TATAMI_BLOCK.asBlock());
            for (int y=1;y<b.height;y++) b.set(x,y,z,Blocks.AIR);
        }
        for (int z=FRONT;z<=REAR;z++) for (int x:new int[]{west,east}) for (int y=1;y<=eave;y++)
            b.set(x,y,z,wall(z-FRONT,y));
        for (int x=west;x<=east;x++) for (int y=1;y<=eave;y++)
            b.set(x,y,REAR,x==west || x==east || Math.abs(x-middle)==2 ? post.defaultBlockState()
                    : y==4 || y==8 && eave>8 || y==eave ? beam(Direction.Axis.X) : RDBlocks.SHIKKUI_BLOCK.asBlock().defaultBlockState());
        for (int floor=4;floor<eave-1;floor+=4) for (int x=west+1;x<east;x++) for (int z=FRONT+1;z<REAR;z++)
            b.set(x,floor,z,Blocks.SPRUCE_PLANKS);
        for (int y=1;y<=2;y++) b.set(middle,y,REAR,Blocks.AIR);
        b.set(middle,3,REAR,Blocks.DARK_OAK_PLANKS);
    }

    /** Timbered party wall. Rail heights match the floors, and the dado keeps rain off the plaster. */
    private BlockState wall(int along,int y) {
        if (y==4 || y==8 && eave>8 || y==eave) return beam(Direction.Axis.Z);
        if (along%3==0) return post.defaultBlockState();
        if (y==1) return (kind.equals("merchant") || kind.equals("corner_store") ? Blocks.DEEPSLATE_TILES : Blocks.DARK_OAK_PLANKS).defaultBlockState();
        return RDBlocks.SHIKKUI_BLOCK.asBlock().defaultBlockState();
    }

    private void interior() {
        // One straight flight per storey. The second flight returns along the opposite wall.
        flight(west+1,7,1,1);
        if (eave>=12) flight(east-1,10,-1,5);
        lamp(middle,3,5);
        lamp(middle,3,11);
        int far=east-1;
        b.workshop(far,1,4,WorkshopKind.CONNECTED_COUNTER);
        b.workshop(far,1,5,WorkshopKind.CONNECTED_COUNTER);
        b.set(far,1,8,RDBlocks.ANDON.asBlock());
        b.set(far,1,10,RDBlocks.ZABUTON.asBlock());
        b.set(far,1,13,Blocks.BARREL);
        b.set(west+1,1,13,kind.equals("sweets") || kind.equals("izakaya") || kind.equals("ryotei") ? Blocks.SMOKER : Blocks.WATER_CAULDRON);
        if (width>=9) {
            b.set(far-1,1,9,Blocks.DARK_OAK_SLAB);
            b.set(far-1,1,8,RDBlocks.ZABUTON.asBlock());
            b.set(far-1,1,10,RDBlocks.ZABUTON.asBlock());
            b.set(far-1,1,13,Blocks.BARREL);
        }
        switch (kind) {
            case "izakaya","tavern","ryotei" -> {
                b.workshop(west+1,1,4,WorkshopKind.SAKE_CASK_RACK);
                b.workshop(west+1,1,5,WorkshopKind.SAKE_CASK_RACK);
                b.set(far,2,4,RDBlocks.TEA_SET.asBlock());
            }
            case "lattice","merchant","corner_store" -> {
                b.workshop(west+1,1,4,WorkshopKind.MERCHANDISE_SHELF);
                b.workshop(west+1,1,5,WorkshopKind.MERCHANDISE_SHELF);
                b.workshop(far,2,5,WorkshopKind.BOOK_STACK);
            }
            case "sweets" -> {
                b.workshop(far,2,4,WorkshopKind.INGREDIENT_BASKET);
                b.set(west+1,1,4,Blocks.SPRUCE_SLAB);
                b.set(west+1,1,5,Blocks.SPRUCE_SLAB);
            }
            default -> b.workshop(west+1,1,4,WorkshopKind.FLOWER_VASE);
        }
        for (int floor=5;floor<eave-1;floor+=4) {
            b.set(far,floor,4,RDBlocks.ANDON.asBlock());
            b.set(west+1,floor,13,RDBlocks.ANDON.asBlock());
            if (floor==5 && eave>=12) continue;
            for (int x=far;x>=Math.max(middle,far-2);x-=2) {
                b.set(x,floor,11,Blocks.WHITE_CARPET);
                b.set(x,floor,12,Blocks.BLUE_CARPET);
            }
        }
    }

    private void flight(int x,int start,int step,int bottom) {
        var stair=Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING,step>0 ? Direction.SOUTH : Direction.NORTH);
        for (int i=0;i<4;i++) {
            int z=start+i*step;
            for (int y=bottom;y<bottom+i;y++) b.set(x,y,z,Blocks.SPRUCE_PLANKS);
            b.set(x,bottom+i,z,stair);
            if (i<3) b.set(x,bottom+3,z,Blocks.AIR);
        }
        // The rail leaves the landing at the head of the stairs open.
        int side=x<middle ? 1 : -1;
        for (int i=0;i<3;i++) rail(x+side,bottom+4,start+i*step,Blocks.SPRUCE_FENCE,false,i>0,i<2,step);
    }

    private void rail(int x,int y,int z,Block fence,boolean alongX,boolean before,boolean after,int step) {
        var state=fence.defaultBlockState();
        b.set(x,y,z,alongX ? state.setValue(BlockStateProperties.WEST,before).setValue(BlockStateProperties.EAST,after)
                : state.setValue(step>0 ? BlockStateProperties.NORTH : BlockStateProperties.SOUTH,before)
                        .setValue(step>0 ? BlockStateProperties.SOUTH : BlockStateProperties.NORTH,after));
    }

    private void front() {
        for (int x=west;x<=east;x++) {
            for (int y=1;y<=eave;y++) b.set(x,y,FRONT,x==west || x==east ? post.defaultBlockState()
                    : y==4 || y==8 && eave>8 || y==eave ? beam(Direction.Axis.X) : Blocks.AIR.defaultBlockState());
        }
        switch (kind) {
            case "lattice" -> {
                for (int x:new int[]{1,2,4,5}) lattice(x,1,3);
                curtain(middle,middle,RDBlocks.NOREN_INDIGO.asBlock());
                tiledCanopy();
                insectWindow(5,6);
                lamp(5,3,1);
            }
            case "dwelling" -> {
                for (int x:new int[]{1,2}) {
                    b.set(x,1,FRONT,Blocks.DARK_OAK_PLANKS);
                    b.window(x,FRONT,true);
                }
                for (int x:new int[]{4,5}) for (int y=1;y<=3;y++)
                    b.set(x,y,FRONT,y==3 ? Blocks.STRIPPED_DARK_OAK_WOOD : Blocks.SPRUCE_PLANKS);
                b.set(middle,3,FRONT,Blocks.STRIPPED_DARK_OAK_WOOD);
                boardCanopy();
                shutters(5,6);
                b.set(5,1,1,Blocks.POTTED_FERN);
                lamp(1,3,1);
            }
            case "izakaya" -> {
                curtain(2,4,RDBlocks.NOREN_RED.asBlock());
                for (int x:new int[]{1,5}) for (int y=1;y<=3;y++) b.set(x,y,FRONT,y==2 ? Blocks.OCHRE_FROGLIGHT : Blocks.SPRUCE_PLANKS);
                gallery(Blocks.SPRUCE_FENCE);
                paperScreens(5);
                b.workshop(1,1,1,WorkshopKind.SAKE_CASK_RACK);
                for (int x=1;x<width;x+=2) lamp(x,3,1);
            }
            case "tavern" -> {
                curtain(3,5,RDBlocks.NOREN_RED.asBlock());
                for (int x:new int[]{1,2,6,7}) lattice(x,1,3);
                gallery(Blocks.DARK_OAK_FENCE);
                paperScreens(5);
                for (int x:new int[]{2,6}) for (int y=1;y<eave;y++)
                    b.set(x,y,1,y==4 ? Blocks.DARK_OAK_PLANKS : Blocks.STRIPPED_MANGROVE_LOG);
                for (int x:new int[]{1,3,5,7}) lamp(x,3,1);
                for (int x:new int[]{1,7}) b.workshop(x,1,1,WorkshopKind.SHOP_BENCH);
            }
            case "merchant" -> {
                curtain(3,5,RDBlocks.NOREN_INDIGO.asBlock());
                for (int x:new int[]{1,2}) b.workshop(x,1,FRONT,WorkshopKind.CONNECTED_COUNTER);
                b.workshop(1,2,FRONT,WorkshopKind.INGREDIENT_BASKET);
                for (int x:new int[]{6,7}) lattice(x,1,3);
                tiledCanopy();
                plasterFront(5,7);
                // Fire walls close both ends of a merchant's upper storey, up to the eave.
                for (int x:new int[]{0,width-1}) for (int y=5;y<eave;y++) b.set(x,y,1,RDBlocks.SHIKKUI_BLOCK.asBlock());
                for (int x:new int[]{2,6}) lamp(x,3,1);
            }
            case "sweets" -> {
                curtain(3,5,RDBlocks.NOREN_INDIGO.asBlock());
                for (int x:new int[]{1,2,6,7}) {
                    b.set(x,1,FRONT,Blocks.SPRUCE_PLANKS);
                    b.set(x,3,FRONT,Blocks.STRIPPED_SPRUCE_WOOD);
                }
                b.set(1,2,FRONT,Blocks.POTTED_RED_MUSHROOM);
                b.set(7,2,FRONT,RDBlocks.TEA_SET.asBlock());
                tiledCanopy();
                shutters(5,6);
                for (int x:new int[]{1,7}) b.workshop(x,1,1,WorkshopKind.SHOP_BENCH);
                for (int x:new int[]{2,6}) lamp(x,3,1);
            }
            case "ryotei" -> ryotei();
            default -> cornerStore();
        }
    }

    private void ryotei() {
        curtain(4,6,RDBlocks.NOREN_RED.asBlock());
        for (int x:new int[]{2,3,7,8}) lattice(x,1,3);
        for (int x:new int[]{west,east}) for (int z=FRONT+1;z<REAR;z++) if ((z-FRONT)%3!=0) {
            for (int y=5;y<eave;y++) if (y!=8) b.set(x,y,z,y==7 || y==11 ? Blocks.STRIPPED_DARK_OAK_WOOD
                    : y%4==1 ? Blocks.DARK_OAK_PLANKS : Blocks.OCHRE_FROGLIGHT);
            if (z!=7 && z!=10) b.window(x,z,false);
        }
        for (int floor:new int[]{5,9}) for (int x=west+1;x<east;x++) {
            boolean stud=Math.abs(x-middle)==2;
            b.set(x,floor,FRONT,stud ? post : Blocks.DARK_OAK_PLANKS);
            b.set(x,floor+1,FRONT,stud ? post : x==middle || floor==5 ? Blocks.OCHRE_FROGLIGHT : Blocks.BIRCH_PLANKS);
            b.set(x,floor+2,FRONT,Blocks.STRIPPED_DARK_OAK_WOOD);
        }
        // The first gallery wraps the street corner. The roof over it is tiled on all four sides.
        for (int x=0;x<width;x++) for (int z=1;z<=REAR+1;z++) {
            boolean ring=x==0 || x==width-1 || z==1 || z==REAR+1;
            if (!ring) continue;
            boolean cornerPost=(x==0 || x==width-1) && (z==1 || z==REAR+1 || (z-FRONT)%6==0) || z==1 && Math.abs(x-middle)==2;
            b.set(x,4,z,Blocks.DARK_OAK_PLANKS);
            boolean alongX=z==1 || z==REAR+1;
            if (cornerPost) for (int y=1;y<8;y++) if (y!=4) b.set(x,y,z,Blocks.STRIPPED_MANGROVE_LOG);
            if (!cornerPost) rail(x,5,z,Blocks.DARK_OAK_FENCE,alongX,true,true,1);
            b.set(x,8,z,OldCapitalRoofs.uphill(Blocks.DEEPSLATE_TILES.defaultBlockState(),
                    z==1 ? Direction.SOUTH : z==REAR+1 ? Direction.NORTH : x==0 ? Direction.EAST : Direction.WEST));
        }
        lip(7);
        for (int x:new int[]{2,4,6,8}) lamp(x,3,1);
        for (int x:new int[]{1,5,9}) lamp(x,7,1);
    }

    private void cornerStore() {
        curtain(4,6,RDBlocks.NOREN_INDIGO.asBlock());
        for (int x:new int[]{2,3,7,8}) lattice(x,1,3);
        plasterFront(5,7);
        for (int x:new int[]{west,east}) for (int z=FRONT+1;z<REAR;z++) if ((z-FRONT)%3!=0) {
            b.set(x,5,z,Blocks.DEEPSLATE_TILES);
            if (z%3==0) b.set(x,6,z,RDBlocks.SHOJI_PANE.asBlock().defaultBlockState()
                    .setValue(BlockStateProperties.NORTH,true).setValue(BlockStateProperties.SOUTH,true));
        }
        for (int x=0;x<width;x++) for (int z=1;z<=REAR+1;z++) if (x==0 || x==width-1 || z==1 || z==REAR+1)
            b.set(x,4,z,OldCapitalRoofs.uphill(Blocks.DEEPSLATE_TILES.defaultBlockState(),
                    z==1 ? Direction.SOUTH : z==REAR+1 ? Direction.NORTH : x==0 ? Direction.EAST : Direction.WEST));
        lip(3);
        for (int x:new int[]{3,7}) lamp(x,3,1);
        b.workshop(2,1,1,WorkshopKind.SAKE_CASK_RACK);
        b.workshop(8,1,1,WorkshopKind.SHOP_BENCH);
    }

    private void lip(int y) {
        for (int x=0;x<width;x++) b.set(x,y,0,OldCapitalRoofs.uphill(Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState()
                .setValue(SlabBlock.TYPE,SlabType.TOP),Direction.SOUTH));
    }

    private void lattice(int x,int from,int to) {
        for (int y=from;y<=to;y++) rail(x,y,FRONT,Blocks.DARK_OAK_FENCE,true,true,true,1);
    }

    private void curtain(int from,int to,Block cloth) {
        for (int x=from;x<=to;x++) b.set(x,3,FRONT,cloth.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING,Direction.NORTH));
    }

    private void lamp(int x,int y,int z) {
        b.set(x,y,z,RDBlocks.CHOCHIN.asBlock().defaultBlockState().setValue(LanternBlock.HANGING,true));
    }

    private void tiledCanopy() {
        for (int x=0;x<width;x++) b.set(x,4,1,Blocks.DEEPSLATE_TILE_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.SOUTH));
        for (int x=0;x<width;x++) b.set(x,4,0,OldCapitalRoofs.uphill(Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState(),Direction.SOUTH));
    }

    private void boardCanopy() {
        for (int x=0;x<width;x++) {
            b.set(x,4,1,Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.SOUTH));
            b.set(x,4,0,Blocks.DARK_OAK_SLAB);
        }
    }

    private void gallery(Block fence) {
        for (int x=0;x<width;x++) {
            b.set(x,4,1,Blocks.DARK_OAK_PLANKS);
            rail(x,5,1,fence,true,x>0,x<width-1,1);
        }
    }

    private void paperScreens(int from) {
        for (int x=1;x<width-1;x++) for (int y=from;y<eave;y++) {
            boolean stud=Math.abs(x-middle)==2;
            b.set(x,y,FRONT,stud ? post : y==from ? Blocks.DARK_OAK_PLANKS : y==from+1 ? Blocks.OCHRE_FROGLIGHT : Blocks.BIRCH_PLANKS);
        }
    }

    private void insectWindow(int from,int to) {
        for (int x=1;x<width-1;x++) for (int y=from;y<=to;y++) {
            if (Math.abs(x-middle)<=1) rail(x,y,FRONT,Blocks.DARK_OAK_FENCE,true,true,true,1);
            else b.set(x,y,FRONT,RDBlocks.SHIKKUI_BLOCK.asBlock());
        }
    }

    private void shutters(int from,int to) {
        for (int x=1;x<width-1;x++) for (int y=from;y<=to;y++) {
            boolean stud=x==middle;
            b.set(x,y,FRONT,stud ? post : y==from ? Blocks.SPRUCE_PLANKS : (x&1)==1 ? Blocks.OCHRE_FROGLIGHT : Blocks.BIRCH_PLANKS);
            if (!stud && y==to) b.set(x,y,1,Blocks.DARK_OAK_TRAPDOOR.defaultBlockState()
                    .setValue(TrapDoorBlock.OPEN,true).setValue(TrapDoorBlock.FACING,Direction.NORTH));
        }
    }

    private void plasterFront(int from,int to) {
        for (int x=west+1;x<east;x++) for (int y=from;y<eave;y++) {
            if (y==8 && eave>8) continue;
            boolean opening=y==from+1 && Math.abs(x-middle)%2==0 && x!=west+1 && x!=east-1;
            if (opening) rail(x,y,FRONT,Blocks.IRON_BARS,true,true,true,1);
            else b.set(x,y,FRONT,y==from ? Blocks.DEEPSLATE_TILES : RDBlocks.SHIKKUI_BLOCK.asBlock());
        }
    }

    /** Ridge parallel to the street. The tiles run edge to edge, so equal eaves join into one roof. */
    private void terraceRoof() {
        int half=DEPTH/2;
        for (int x=0;x<width;x++) for (int z=0;z<DEPTH;z++) {
            int run=Math.min(z,DEPTH-1-z), y=eave+run/2;
            var up=z<=half ? Direction.SOUTH : Direction.NORTH;
            boolean crown=run==half, verge=x==0 || x==width-1;
            tile(x,y,z,crown || run%2==1,up);
            if (run==1) soffit(x,y-1,z);
            else if (run>1) {
                b.set(x,y-1,z,verge || run%4==0 ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS);
                if (verge) for (int h=eave+1;h<y-1;h++) b.set(x,h,z,RDBlocks.SHIKKUI_BLOCK.asBlock());
            }
            if (crown) b.set(x,y+1,z,verge ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.POLISHED_BLACKSTONE_BRICK_SLAB);
        }
    }

    /** Gable towards the street above a skirt roof on all four sides, so the corner is finished from both streets. */
    private void cornerRoof() {
        int half=width/2, hip=3;
        for (int x=0;x<width;x++) for (int z=0;z<DEPTH;z++) {
            int dx=Math.min(x,width-1-x), dz=Math.min(z,DEPTH-1-z);
            boolean skirt=dz<hip && dz<dx;
            int run=skirt ? dz : dx, y=eave+run/2;
            var up=skirt ? (z<DEPTH/2 ? Direction.SOUTH : Direction.NORTH) : x<half ? Direction.EAST : Direction.WEST;
            tile(x,y,z,run==half || run%2==1,up);
            if (run==1) soffit(x,y-1,z);
            else if (run>1) b.set(x,y-1,z,Blocks.DARK_OAK_PLANKS);
            if (dz==hip && dx>=hip) for (int h=eave+1;h<eave+dx/2;h++)
                b.set(x,h,z,dx==half ? Blocks.OCHRE_FROGLIGHT : RDBlocks.SHIKKUI_BLOCK.asBlock());
            if (dz==hip-1 && dx>=hip-1) tile(x,eave+dx/2,z,dx==half || dx%2==1,x<half ? Direction.EAST : Direction.WEST);
            if (dx==half && dz>=hip-1) {
                b.set(x,eave+half/2+1,z,dz==hip-1 ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.POLISHED_BLACKSTONE_BRICK_SLAB);
                if (dz==hip-1) b.set(x,eave+half/2+2,z,Blocks.POLISHED_BLACKSTONE_BRICK_SLAB);
            }
        }
    }

    /** Boards the open eave only; a wall that already reaches the roof stays whole. */
    private void soffit(int x,int y,int z) {
        if (b.blocks.get(new BlockPos(x,y,z)).isAir())
            b.set(x,y,z,Blocks.DARK_OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE,SlabType.TOP));
    }

    private void tile(int x,int y,int z,boolean full,Direction up) {
        b.set(x,y,z,OldCapitalRoofs.uphill((full ? Blocks.DEEPSLATE_TILES : Blocks.DEEPSLATE_TILE_SLAB).defaultBlockState(),up));
    }

    private static BlockState beam(Direction.Axis axis) {
        return Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,axis);
    }
}
