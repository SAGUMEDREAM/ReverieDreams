package cc.thonly.reverie_dreams.world.gensokyo.gen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * The palace's stained glass glows towards the city, so its front closes the view at the end of the avenue.
 * Only empty air outside the windows changes. The authored building stays as it was built.
 */
final class PalaceWindows {
    private static final int WEST=3824, NORTH=7680, WIDTH=193, DEPTH=89, LOWEST=2, HIGHEST=103;
    /** The glass of the four fronts begins this far inside the authored selection. */
    private static final int FRONT_DEPTH=29, SIDE_DEPTH=39, SPIRE=99;
    private static final int OPEN=8, GLOW=15;
    /** The recessed entrance has no window. Its porch gets a softer light of its own. */
    private static final int PORCH_DEPTH=82, PORCH_TOP=22, PORCH_GLOW=12;

    private PalaceWindows() {}

    static void light(WorldGenLevel level,ChunkAccess chunk,int street) {
        var at=chunk.getPos();
        if (at.getMaxBlockX()<WEST || at.getMinBlockX()>=WEST+WIDTH || at.getMaxBlockZ()<NORTH || at.getMinBlockZ()>=NORTH+DEPTH) return;
        var lamp=Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL,GLOW);
        var soft=Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL,PORCH_GLOW);
        var pos=new BlockPos.MutableBlockPos();
        for (int x=at.getMinBlockX();x<=at.getMaxBlockX();x++) for (int z=at.getMinBlockZ();z<=at.getMaxBlockZ();z++) {
            int across=x-WEST,deep=z-NORTH;
            if (across<0 || across>=WIDTH || deep<0 || deep>=DEPTH) continue;
            for (int y=LOWEST;y<=HIGHEST;y++) {
                // One lamp for every third pane, mirrored about both axes of the building.
                if (!chunk.getBlockState(pos.set(x,street+y,z)).isAir()) continue;
                if (deep==PORCH_DEPTH && y<=PORCH_TOP && y%6==3 && Math.abs(across-WIDTH/2)<=20 && Math.abs(across-WIDTH/2)%8==4) {
                    chunk.setBlockState(pos,soft,Block.UPDATE_NONE);
                    continue;
                }
                for (var out:Direction.Plane.HORIZONTAL) {
                    int along=out.getAxis()==Direction.Axis.Z ? Math.abs(across-WIDTH/2) : Math.abs(deep-DEPTH/2);
                    if ((along+y)%3==0 && front(across,deep,y,out) && glass(level,x,street+y,z,out) && open(level,x,street+y,z,out)) {
                        chunk.setBlockState(pos,lamp,Block.UPDATE_NONE);
                        break;
                    }
                }
            }
        }
    }

    private static boolean front(int across,int deep,int y,Direction out) {
        if (y>=SPIRE) return true;
        return switch (out) {
            case SOUTH -> deep>=DEPTH-FRONT_DEPTH;
            case NORTH -> deep<FRONT_DEPTH;
            case WEST -> across<SIDE_DEPTH;
            default -> across>=WIDTH-SIDE_DEPTH;
        };
    }

    private static boolean glass(WorldGenLevel level,int x,int y,int z,Direction out) {
        var block=level.getBlockState(new BlockPos(x-out.getStepX(),y,z-out.getStepZ()));
        return block.is(Blocks.RED_STAINED_GLASS_PANE) || block.is(Blocks.ORANGE_STAINED_GLASS_PANE)
                || block.is(Blocks.YELLOW_STAINED_GLASS_PANE) || block.is(Blocks.PINK_STAINED_GLASS_PANE)
                || block.is(Blocks.RED_STAINED_GLASS) || block.is(Blocks.ORANGE_STAINED_GLASS)
                || block.is(Blocks.YELLOW_STAINED_GLASS) || block.is(Blocks.PINK_STAINED_GLASS);
    }

    /** Windows between two rooms stay as they are. Trees in front of the wall do not count. */
    private static boolean open(WorldGenLevel level,int x,int y,int z,Direction out) {
        var pos=new BlockPos.MutableBlockPos();
        for (int i=1;i<=OPEN;i++) {
            var state=level.getBlockState(pos.set(x+out.getStepX()*i,y,z+out.getStepZ()*i));
            if (!state.isAir() && !state.is(Blocks.LIGHT) && !(state.getBlock() instanceof LeavesBlock)) return false;
        }
        return true;
    }
}
