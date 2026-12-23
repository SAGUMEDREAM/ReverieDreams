package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkAccess;

import java.util.Set;

import static cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoOldHellTerrain.rockNoise;

/**
 * The Old Capital lies under snow. It gathers where nobody sweeps: gardens, verges, tree crowns and the
 * tile courses of the roofs. Paved streets, courts and doorsteps stay clear.
 */
public final class OldCapitalSnow {
    private static final int STREET=400;
    private static final int LOWEST=-5, HIGHEST=26;
    /** Snow layers melt in block light above 11, so thin snow keeps this far from lamps. */
    private static final int LAMP=3;
    /** Open earth needed around a block, out of 25 columns. A lone verge stone under snow looks like a lit floor tile. */
    private static final int OPEN=14;
    private static final Set<Block> GROUND=Set.of(Blocks.ANDESITE,Blocks.GRAVEL,Blocks.TUFF,Blocks.STONE,
            Blocks.COBBLESTONE,Blocks.MOSS_BLOCK,Blocks.ROOTED_DIRT);

    private OldCapitalSnow() {}

    /** Height of the capital's streets in a world with this sea level. */
    public static int street(int seaLevel) { return seaLevel-STREET; }

    /** 1 inside the city, falling to 0 in the caves around it. The palace grounds to the north stay clear. */
    public static double cover(double x,double z) {
        double dx=Math.max(3528-x,Math.max(0,x-GensokyoOldHellTerrain.CITY_EAST));
        double dz=Math.max(7832-z,Math.max(0,z-8052));
        return Math.clamp(1-Math.hypot(dx,dz)/24,0,1);
    }

    /**
     * Runs after the houses are placed, so it sees the finished surface of every column. The generation region
     * refuses writes to Old Hell's reserved terrain, so the snow goes straight into the chunk.
     */
    static void settle(WorldGenLevel level,ChunkAccess chunk,int seaLevel) {
        var at=chunk.getPos();
        if (cover(at.getMiddleBlockX(),at.getMiddleBlockZ())==0) return;
        int street=street(seaLevel);
        var pos=new BlockPos.MutableBlockPos();
        for (int x=at.getMinBlockX();x<=at.getMaxBlockX();x++) for (int z=at.getMinBlockZ();z<=at.getMaxBlockZ();z++) {
            double cover=cover(x,z);
            if (cover==0) continue;
            int y=street+HIGHEST;
            while (y>=street+LOWEST && level.getBlockState(pos.set(x,y,z)).isAir()) y--;
            // A column that starts inside rock is a wall of the cave, not open ground.
            if (y<street+LOWEST || y==street+HIGHEST) continue;
            var top=level.getBlockState(pos);
            if (top.getBlock() instanceof LeavesBlock) crown(level,chunk,pos,cover);
            else if (y>street+3) roof(level,chunk,pos,top,cover);
            else ground(level,chunk,pos,top,cover);
        }
    }

    private static void crown(WorldGenLevel level,ChunkAccess chunk,BlockPos.MutableBlockPos pos,double cover) {
        double depth=cover-.75+.7*rockNoise(pos.getX(),pos.getZ(),5,823);
        if (depth>0) layers(level,chunk,pos.move(Direction.UP),1);
    }

    /** Roofs alternate full tiles with bottom slabs. Snow fills the slab's half-step, or the slope would come out striped. */
    private static void roof(WorldGenLevel level,ChunkAccess chunk,BlockPos.MutableBlockPos pos,BlockState top,double cover) {
        boolean slab=(top.is(RDBlocks.KAWARA_TILES_SLAB.asBlock()) || top.is(Blocks.DEEPSLATE_TILE_SLAB))
                && top.getValue(SlabBlock.TYPE)==SlabType.BOTTOM;
        if (!slab && !top.is(RDBlocks.KAWARA_TILES.asBlock()) && !top.is(Blocks.DEEPSLATE_TILES)) return;
        double depth=cover-.75+.75*rockNoise(pos.getX(),pos.getZ(),13,827)+.35*rockNoise(pos.getX(),pos.getZ(),4,829);
        if (depth<=0) return;
        int snow=depth>.6 ? 2 : 1;
        if (!slab) {
            layers(level,chunk,pos.move(Direction.UP),snow);
            return;
        }
        // Eaves hang free, so their edge tiles stay bare.
        var below=pos.below();
        if (level.getBlockState(below).isFaceSturdy(level,below,Direction.UP)) layers(level,chunk,pos,SnowLayerBlock.MAX_HEIGHT/2+snow);
    }

    private static void ground(WorldGenLevel level,ChunkAccess chunk,BlockPos.MutableBlockPos pos,BlockState top,double cover) {
        boolean carpet=top.is(Blocks.MOSS_CARPET);
        if (carpet) top=level.getBlockState(pos.move(Direction.DOWN));
        if (!GROUND.contains(top.getBlock()) || !open(level,pos)) return;
        int x=pos.getX(),z=pos.getZ();
        double depth=cover-.8+.75*rockNoise(x,z,10,811)+.35*rockNoise(x,z,4,821);
        // Gravel marks the paths to the back doors, where people keep walking.
        if (top.is(Blocks.GRAVEL)) depth-=.3;
        // Nothing grows on the bare earth of the beds, so the snow lies there first.
        if (top.is(Blocks.ROOTED_DIRT)) depth+=.6;
        if (depth<=0) return;
        // Steps and planter edges keep their stone and only carry a thin layer. A snow block there reads as a white cube.
        boolean flush=true;
        for (var side:Direction.Plane.HORIZONTAL) if (!level.getBlockState(pos.relative(side)).blocksMotion()) flush=false;
        if (flush) chunk.setBlockState(pos,Blocks.SNOW_BLOCK.defaultBlockState(),Block.UPDATE_NONE);
        pos.move(Direction.UP);
        int drift=flush ? 0 : 1;
        for (var side:Direction.Plane.HORIZONTAL) if (level.getBlockState(pos.relative(side)).blocksMotion()) drift=1;
        int depthLayers=(depth>.75 ? 2 : depth>.35 ? 1 : 0)+drift;
        if (depthLayers>0) layers(level,chunk,pos,depthLayers);
        else if (carpet) chunk.setBlockState(pos,Blocks.AIR.defaultBlockState(),Block.UPDATE_NONE);
    }

    /** Counts steps up and down as well, so terraced beds stay one area. Snow from a neighbouring chunk counts as earth. */
    private static boolean open(WorldGenLevel level,BlockPos pos) {
        int earth=0;
        for (var near:BlockPos.betweenClosed(pos.offset(-2,0,-2),pos.offset(2,0,2)))
            if (earth(level,near) || earth(level,near.above()) || !level.getBlockState(near).blocksMotion() && earth(level,near.below())) earth++;
        return earth>=OPEN;
    }

    private static boolean earth(WorldGenLevel level,BlockPos pos) {
        var state=level.getBlockState(pos);
        return state.is(Blocks.SNOW_BLOCK) || GROUND.contains(state.getBlock());
    }

    private static void layers(WorldGenLevel level,ChunkAccess chunk,BlockPos pos,int layers) {
        if (lit(level,pos)) {
            if (level.getBlockState(pos).is(Blocks.MOSS_CARPET)) chunk.setBlockState(pos,Blocks.AIR.defaultBlockState(),Block.UPDATE_NONE);
            return;
        }
        chunk.setBlockState(pos,Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS,layers),Block.UPDATE_NONE);
    }

    private static boolean lit(WorldGenLevel level,BlockPos pos) {
        for (var near:BlockPos.betweenClosed(pos.offset(-LAMP,-LAMP,-LAMP),pos.offset(LAMP,LAMP,LAMP))) {
            int distance=near.distManhattan(pos);
            if (distance<=LAMP && level.getBlockState(near).getLightEmission()-distance>11) return true;
        }
        return false;
    }
}
