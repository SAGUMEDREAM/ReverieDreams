package cc.thonly.reverie_dreams.world.dream.scene;

import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.world.dream.DreamChestLoot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;
import java.util.LinkedHashMap;
import java.util.Map;

/** A walkable two-storey hall with a visible broken upper return gallery. */
public final class DreamSanctuaryScene {
    private final Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
    private final Map<BlockPos, ResourceKey<LootTable>> chests = new LinkedHashMap<>();

    public static DreamScene create(long seed) {
        return new DreamSanctuaryScene().build(seed);
    }

    private DreamScene build(long seed) {
        var shape = DreamIslandShape.forScene("archive_ruin_memory", seed);
        var stone = RDBlocks.DREAM_STONE.block().defaultBlockState();
        var brick = RDBlocks.DREAM_STONE_BRICK.block().defaultBlockState();
        var wood = Blocks.DARK_OAK_PLANKS.defaultBlockState();
        for (int x=shape.minX();x<=shape.maxX();x++) for(int z=shape.minZ();z<=shape.maxZ();z++) {
            if(!shape.contains(x,z))continue;
            fill(x,-shape.depthAt(x,z,15),z,x,-1,z,stone);
            set(x,0,z,stone);
            fill(x,1,z,x,17,z,Blocks.AIR.defaultBlockState());
        }
        fill(-11,-2,-11,11,0,11,brick);
        fill(-9,0,-9,9,0,9,wood);
        fill(-25,-1,-2,-11,0,2,brick);
        fill(-21,-1,-11,-12,0,2,brick);
        for(int x:new int[]{-10,10}) for(int z:new int[]{-10,10})
            fill(x,1,z,x,7,z,Blocks.DARK_OAK_LOG.defaultBlockState());
        for(int x:new int[]{-10,10}) {
            fill(x,1,-9,x,4,9,Blocks.CALCITE.defaultBlockState());
            fill(x,2,-6,x,3,6,Blocks.AIR.defaultBlockState());
            fill(x,5,-10,x,5,10,wood);
            fill(x,7,-10,x,7,10,wood);
        }
        fill(-10,1,-10,10,4,-10,Blocks.CALCITE.defaultBlockState());
        fill(-8,2,-10,8,3,-10,Blocks.AIR.defaultBlockState());
        fill(-10,1,10,10,4,10,Blocks.CALCITE.defaultBlockState());
        fill(-7,2,10,7,3,10,Blocks.AIR.defaultBlockState());
        fill(-10,1,-2,-10,4,2,Blocks.AIR.defaultBlockState());
        fill(-11,5,-2,-9,5,2,wood);
        for(int z:new int[]{-3,3})set(-11,3,z,Blocks.SEA_LANTERN.defaultBlockState());

        // Ordinary stairs form the complete first-visit route; the new item is not an entry key.
        for(int step=0;step<6;step++) {
            int z=7-step, y=step+1;
            fill(7,1,z,9,y-1,z,brick);
            fill(7,y,z,9,y,z,Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.NORTH));
        }
        fill(7,6,-8,9,6,1,wood);
        fill(6,6,-4,6,6,1,wood);
        fill(-3,6,-9,9,6,-6,wood);
        fill(-3,6,-5,6,6,-5,wood);
        for(int z=-4;z<=1;z++)set(6,7,z,rail(false));
        for(int x=-3;x<=6;x++)set(x,7,-5,rail(true));
        set(-2,7,-5,Blocks.SEA_LANTERN.defaultBlockState());
        set(2,7,-5,Blocks.SEA_LANTERN.defaultBlockState());

        // A pitched, partly missing roof preserves the hall silhouette and reveals its two levels.
        for(int x=-12;x<=12;x++) for(int z=-12;z<=11;z++) {
            if(x< -3 && z>=3 && z<=8)continue;
            int y=8+(12-Math.abs(x))/2;
            BlockState roof=Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS.defaultBlockState()
                    .setValue(StairBlock.FACING,x<=0?Direction.EAST:Direction.WEST);
            set(x,y,z,roof);
        }
        fill(0,15,-13,0,15,12,Blocks.POLISHED_BLACKSTONE_BRICK_SLAB.defaultBlockState());
        for(int z:new int[]{-10,10}) {
            fill(-10,6,z,10,6,z,wood);
            set(-8,3,z+Integer.signum(-z),Blocks.SEA_LANTERN.defaultBlockState());
            set(8,3,z+Integer.signum(-z),Blocks.SEA_LANTERN.defaultBlockState());
        }

        // The two-block rise makes a short return for the item; the ordinary stairs remain available.
        fill(-7,8,-9,-4,8,-5,wood);
        fill(-6,8,-10,-4,8,-8,wood);
        fill(-16,9,-11,-4,16,-8,Blocks.AIR.defaultBlockState());
        fill(-7,9,-7,-4,16,-6,Blocks.AIR.defaultBlockState());
        for(int step=0;step<9;step++) {
            int x=-15+step;
            // Cut the old eave beams before writing the rising outdoor stair.
            fill(x,step+1,-10,x,step+3,-8,Blocks.AIR.defaultBlockState());
            fill(x,0,-10,x,step-1,-8,brick);
            fill(x,step,-10,x,step,-8,Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.EAST));
            fill(x,0,-11,x,step,-11,brick);
            fill(x,0,-7,x,step,-7,brick);
            set(x,step+1,-11,rail(true));
            set(x,step+1,-7,rail(true));
        }
        fill(-6,8,-10,-6,8,-8,wood);
        set(-5,9,-5,Blocks.SEA_LANTERN.defaultBlockState());
        set(-4,9,-5,Blocks.SEA_LANTERN.defaultBlockState());

        // A visible gap behind the southern partition leads to a supported hidden side room.
        fill(-6,1,4,-6,3,9,Blocks.BOOKSHELF.defaultBlockState());
        fill(-6,1,7,-6,2,8,Blocks.AIR.defaultBlockState());
        set(-9,2,6,Blocks.SEA_LANTERN.defaultBlockState());
        chest(-9,1,8,Direction.EAST,DreamChestLoot.ARCHIVE_ALCOVE);
        chest(-15,1,1,Direction.WEST,DreamChestLoot.SUPPLY);
        chest(0,7,-8,Direction.SOUTH,DreamChestLoot.SANCTUARY);
        for(int z=-7;z<=0;z++)set(-16,0,z,Blocks.SMOOTH_QUARTZ.defaultBlockState());
        for(int x=-24;x<=-12;x++)for(int z:new int[]{-2,2})
            if(z!= -2 || x< -18 || x> -15)set(x,1,z,rail(true));
        return new DreamScene("suspended_sanctuary",blocks,new BlockPos(-15,1,0),
                Map.of(Direction.WEST,new BlockPos(-25,0,0)),chests);
    }

    private static BlockState rail(boolean alongX) {
        return Blocks.DARK_OAK_FENCE.defaultBlockState()
                .setValue(alongX?FenceBlock.EAST:FenceBlock.NORTH,true)
                .setValue(alongX?FenceBlock.WEST:FenceBlock.SOUTH,true);
    }
    private void chest(int x,int y,int z,Direction facing,ResourceKey<LootTable> table) {
        BlockPos pos=new BlockPos(x,y,z);
        blocks.put(pos,Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING,facing));chests.put(pos,table);
    }
    private void set(int x,int y,int z,BlockState state){blocks.put(new BlockPos(x,y,z),state);}
    private void fill(int x1,int y1,int z1,int x2,int y2,int z2,BlockState state){
        for(int x=x1;x<=x2;x++)for(int y=y1;y<=y2;y++)for(int z=z1;z<=z2;z++)set(x,y,z,state);
    }
}
