package cc.thonly.reverie_dreams.world.dream.scene;

import cc.thonly.reverie_dreams.world.dream.DreamChestLoot;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;
import java.util.LinkedHashMap;
import java.util.Map;

/** Open ruined court: readable outer resources, cover along the sides, and a raised inner seal. */
public final class DreamNightmareScene {
    private final Map<BlockPos,BlockState> blocks=new LinkedHashMap<>();
    private final Map<BlockPos,ResourceKey<LootTable>> chests=new LinkedHashMap<>();
    public static DreamScene create(long seed){return new DreamNightmareScene().build(seed);}
    private DreamScene build(long seed) {
        var shape=DreamIslandShape.forScene("nightmare_sealed_court",seed);
        var stone=Blocks.DEEPSLATE.defaultBlockState();var brick=Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        for(int x=shape.minX();x<=shape.maxX();x++)for(int z=shape.minZ();z<=shape.maxZ();z++) {
            if(!shape.contains(x,z))continue;
            fill(x,-shape.depthAt(x,z,15),z,x,0,z,stone);
            fill(x,1,z,x,12,z,Blocks.AIR.defaultBlockState());
        }
        fill(-14,-2,-14,14,0,14,brick);
        fill(-25,-1,-2,-11,0,2,brick);
        fill(-18,-1,-8,-13,0,8,stone);
        fill(-24,0,-1,0,0,1,Blocks.SMOOTH_BASALT.defaultBlockState());
        for(int z:new int[]{-12,12})fill(-12,1,z,12,3,z,brick);
        fill(12,1,-12,12,3,12,brick);
        fill(-12,1,-12,-12,3,-4,brick);fill(-12,1,4,-12,3,12,brick);
        var court = new DreamCarpentry(blocks);
        for (int z : new int[]{-10,10}) {
            court.frame(-10,10,z-2,z+2,0,6,Blocks.POLISHED_BASALT);
            court.roof(0,7,z,13,4,false);
            for (int x : new int[]{-5,0,5}) {
                court.pillar(x,z*4/5,0,6,Blocks.POLISHED_BASALT);
                court.pendant(x+1,6,z*4/5,Blocks.SEA_LANTERN);
            }
        }
        // A shattered eclipse rising behind the altar. Cut away the upper-left arc.
        for(int y=0;y<=22;y++)for(int z=-11;z<=11;z++) {
            double r=Math.hypot(y-11,z);
            if(r<8 || r>11 || y>16 && z< -4 && z> -9)continue;
            court.fill(11,y,z,13,y,z,Blocks.POLISHED_BLACKSTONE_BRICKS);
            court.put(10,y,z,r<9 ? Blocks.CRYING_OBSIDIAN : r>10 ? Blocks.BONE_BLOCK : Blocks.OBSIDIAN);
            if(r>=9 && r<=10 && (z==0 || y==11))court.put(10,y,z,Blocks.SEA_LANTERN);
        }
        for(int z:new int[]{-5,5}) {
            court.fill(7,0,z,7,8,z,Blocks.POLISHED_BASALT);
            court.fill(6,8,z,8,8,z,Blocks.CHISELED_POLISHED_BLACKSTONE);
            court.fill(7,9,z,7,10,z,Blocks.PEARLESCENT_FROGLIGHT);
            court.put(7,11,z,Blocks.POLISHED_BLACKSTONE_BRICK_SLAB);
        }
        court.frame(-14,-11,-4,4,0,6,Blocks.POLISHED_BASALT);
        court.roof(-13,7,0,4,6,false);
        for(int x:new int[]{-5,5})for(int z:new int[]{-7,5})fill(x,1,z,x,3,z+2,brick);
        fill(1,1,-2,1,1,2,Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.EAST));
        fill(2,0,-2,2,1,2,brick);
        fill(2,2,-2,2,2,2,Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.EAST));
        fill(3,0,-3,10,2,3,brick);
        for(int z:new int[]{-3,3})for(int x=3;x<=10;x++)set(x,3,z,Blocks.POLISHED_BLACKSTONE_BRICK_WALL.defaultBlockState());
        for(int z:new int[]{-4,4})set(-11,1,z,Blocks.SOUL_LANTERN.defaultBlockState());
        for(int z:new int[]{-2,2})set(9,3,z,Blocks.SEA_LANTERN.defaultBlockState());
        // The quiet side alcove has a visible two-wide gap in the low partition.
        fill(-10,1,5,-6,3,5,brick);fill(-8,1,5,-7,2,5,Blocks.AIR.defaultBlockState());
        set(-10,1,10,Blocks.SOUL_LANTERN.defaultBlockState());
        chest(-7,1,9,Direction.EAST,DreamChestLoot.NIGHTMARE_ALCOVE);
        chest(8,3,0,Direction.WEST,DreamChestLoot.NIGHTMARE);
        set(-16,1,-5,RDBlocks.NIGHTMARE_KNOT.defaultBlockState());set(-16,1,6,RDBlocks.NIGHTMARE_KNOT.defaultBlockState());
        set(4,3,-3,RDBlocks.NIGHTMARE_KNOT.defaultBlockState());set(4,3,3,RDBlocks.NIGHTMARE_KNOT.defaultBlockState());
        return new DreamScene("nightmare_sealed_court",blocks,new BlockPos(-15,1,0),Map.of(Direction.WEST,new BlockPos(-25,0,0)),chests);
    }
    private void chest(int x,int y,int z,Direction facing,ResourceKey<LootTable> table){var pos=new BlockPos(x,y,z);blocks.put(pos,Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING,facing));chests.put(pos,table);}
    private void set(int x,int y,int z,BlockState state){blocks.put(new BlockPos(x,y,z),state);}
    private void fill(int x1,int y1,int z1,int x2,int y2,int z2,BlockState state){for(int x=x1;x<=x2;x++)for(int y=y1;y<=y2;y++)for(int z=z1;z<=z2;z++)set(x,y,z,state);}
}
