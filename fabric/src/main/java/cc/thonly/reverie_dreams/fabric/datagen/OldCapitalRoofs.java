package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;

/** A single section controls the exposed tiles, fascia, gable infill and ridge ends. */
final class OldCapitalRoofs {
    private OldCapitalRoofs() {}

    static void cover(OldCapitalTemplates b, String kind) {
        boolean stall = kind.equals("grill") || kind.equals("dyers");
        boolean pavilion = kind.equals("spring");
        boolean across = switch (kind) {
            case "workshop", "storehouse", "market", "residence_courtyard", "bathhouse" -> true;
            default -> false;
        };
        boolean hip = switch (kind) {
            case "house", "residence_inn", "teahouse", "bathhouse", "spring", "longhouse" -> true;
            default -> false;
        };
        boolean slate = kind.equals("warehouse") || kind.equals("storehouse") || pavilion || kind.equals("grill");
        var slab = slate ? Blocks.DEEPSLATE_TILE_SLAB : RDBlocks.KAWARA_TILES_SLAB.asBlock();
        var tile = slate ? Blocks.DEEPSLATE_TILES : RDBlocks.KAWARA_TILES.asBlock();
        int z0 = stall ? 0 : pavilion ? 1 : 2;
        int z1 = b.depth-1-z0;
        int eave = pavilion ? 7 : stall ? 5 : b.wallHeight;
        int half = across ? b.width/2 : (z1-z0)/2;
        int hipLength = pavilion ? half : hip ? 3 : 0;
        int apron = stall || pavilion ? 0 : 1;
        int ridgeEnd = pavilion ? hipLength : hip ? hipLength-1 : across ? -apron : 0;
        for (int x=0; x<b.width; x++) for (int z=z0-apron; z<=z1+apron; z++) {
            int dx=Math.min(x,b.width-1-x), dz=Math.min(z-z0,z1-z);
            int end=across ? dz : dx;
            int run=across ? dx : dz;
            Direction inwardX=x<b.width/2 ? Direction.EAST : Direction.WEST;
            Direction inwardZ=z<b.depth/2 ? Direction.SOUTH : Direction.NORTH;
            // Continue the pitch beyond the fascia, leaving the existing low shop awning intact.
            if (dz<0 && (!across || hip)) {
                if (z!=1 || eave!=5 || dx<2)
                    b.set(x,eave-1,z,uphill(slab.defaultBlockState().setValue(SlabBlock.TYPE,SlabType.TOP),inwardZ));
                continue;
            }
            boolean returnSlope=hip && end<hipLength && end<run;
            Direction uphill=(across ^ returnSlope) ? inwardX : inwardZ;
            if (returnSlope) run=end;
            int y=eave+run/2;
            boolean crown=run==half;
            boolean verge=end==hipLength && run>=hipLength;
            boolean lip=dx==0 || dz==-apron;
            boolean wall=stall ? (dx==1 && z>=2 && z<=z1-1 || z==z1-1 && dx>=1)
                    : dx>=2 && dz>=2 && (dx==2 || dz==2);
            if (!pavilion && (wall || hip && verge)) {
                int offset=across ? x-b.width/2 : z-b.depth/2;
                for (int h=stall ? 5 : eave+1; h<y; h++) {
                    var panel=offset==0 || h==eave+2 ? Blocks.STRIPPED_DARK_OAK_WOOD
                            : Math.abs(offset)==2 && h==eave+1 ? Blocks.OCHRE_FROGLIGHT
                            : RDBlocks.SHIKKUI_BLOCK.asBlock();
                    b.set(x,h,z,panel);
                }
            }
            // The exposed verge is a thin tile course. Recess the continuous fascia one bay.
            boolean fascia=dx==1 || dz==1-apron;
            if (lip) {
                if (run>0 && run%2==0)
                    b.set(x,y-1,z,Blocks.DARK_OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE,SlabType.TOP));
            } else if (y>eave || fascia || pavilion || stall) {
                b.set(x,y-1,z,verge || fascia || run%2==0 ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS);
            }
            b.set(x,y,z,uphill((crown || run%2==1 ? tile : slab).defaultBlockState(),uphill));
            // Project the high gable over the lower hip without moving the infill or its windows.
            if (hip && !pavilion && end==ridgeEnd && (across ? dx : dz)>=hipLength) {
                run=across ? dx : dz;
                y=eave+run/2;
                crown=run==half;
                b.set(x,y,z,uphill((crown || run%2==1 ? tile : slab).defaultBlockState(),across ? inwardX : inwardZ));
            }
            if (crown) {
                b.set(x,y+1,z,end==ridgeEnd ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.POLISHED_BLACKSTONE_BRICK_SLAB);
                if (end==ridgeEnd && !pavilion)
                    b.set(x,y+2,z,Blocks.POLISHED_BLACKSTONE_BRICK_SLAB);
            }
        }
        // Keep a continuous tie beam beneath each overhang and place rafters on actual posts.
        if (!stall && !pavilion) {
            for (int x=2;x<b.width-2;x++) for (int z : new int[]{4,b.depth-5})
                b.set(x,eave,z,Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.X));
            for (int x : new int[]{2,b.width-3}) for (int z=4;z<=b.depth-5;z++)
                b.set(x,eave,z,Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.Z));
        }
        if (kind.equals("brewery")) {
            // Low, fully capped ventilator above the sake vats. Its curbs meet both roof slopes.
            int mid=b.depth/2;
            int base=eave+half/2;
            for (int x=5;x<b.width-5;x++) for (int dz=-2;dz<=2;dz++) {
                int z=mid+dz;
                boolean gable=x==5 || x==b.width-6;
                if (Math.abs(dz)<=1) {
                    Direction slope=dz<0 ? Direction.SOUTH : Direction.NORTH;
                    b.set(x,base,z,uphill(tile.defaultBlockState(),slope));
                    b.set(x,base+1,z,gable || x%4==1 ? Blocks.STRIPPED_SPRUCE_LOG : Blocks.DARK_OAK_PLANKS);
                    b.set(x,base+2,z,uphill(tile.defaultBlockState(),slope));
                    if (dz==0) b.set(x,base+3,z,slab);
                } else b.set(x,base+2,z,uphill(slab.defaultBlockState(),dz<0 ? Direction.SOUTH : Direction.NORTH));
            }
        }
        if (kind.equals("grill")) {
            for (int y=2;y<=9;y++) b.set(2,y,5,Blocks.BRICKS);
            b.set(2,10,5,Blocks.BRICK_WALL);
        }
    }

    private static BlockState uphill(BlockState state, Direction facing) {
        return state.trySetValue(BlockStateProperties.HORIZONTAL_FACING, facing);
    }
}
