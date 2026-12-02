package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.region.Polygon2D;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/** World-coordinate patches keep the authored village roads coherent across chunk borders. */
final class GensokyoVillageRoads {
    private static final String MARKER = "human-village-road-patches-v1";
    private static final SimplexNoise NOISE = new SimplexNoise(RandomSource.create(0x68756d616e726f61L));

    static BlockState materialAt(int x, int z) {
        double patch = .75 * NOISE.getValue(x / 11.0, z / 11.0)
                + .25 * NOISE.getValue(x / 4.0, z / 4.0);
        return (patch > .32 ? Blocks.COBBLESTONE : patch < -.12 ? Blocks.COARSE_DIRT : Blocks.DIRT_PATH)
                .defaultBlockState();
    }

    static boolean ordinaryRoad(GensokyoMapData map, Polygon2D village, int x, int z) {
        if (!village.contains(x, z) || map.heightAt(x, z) != GensokyoVillageHeight.ground(map) || map.roads().pavementY(x, z) != GensokyoVillageHeight.ground(map))
            return false;
        var source = map.surfaceStateAt(x, z);
        return source.is(Blocks.COARSE_DIRT) || source.is(Blocks.DIRT_PATH);
    }

    static void generate(GensokyoMapData map, Polygon2D village, ChunkAccess chunk) {
        if (GensokyoStructureChunkState.has(chunk, MARKER)) return;
        var pos = new BlockPos.MutableBlockPos();
        for (int x = chunk.getPos().getMinBlockX(); x <= chunk.getPos().getMaxBlockX(); x++)
            for (int z = chunk.getPos().getMinBlockZ(); z <= chunk.getPos().getMaxBlockZ(); z++) {
                if (!ordinaryRoad(map, village, x, z)) continue;
                pos.set(x, GensokyoVillageHeight.ground(map), z);
                // Authored floors and covered thresholds take precedence over the outdoor road.
                if (!chunk.getBlockState(pos).equals(map.surfaceStateAt(x, z))
                        || !chunk.getBlockState(pos.above()).isAir() || !chunk.getBlockState(pos.above(2)).isAir())
                    continue;
                chunk.setBlockState(pos, materialAt(x, z), Block.UPDATE_NONE);
            }
        GensokyoStructureChunkState.mark(chunk, MARKER);
        chunk.markUnsaved();
    }
}
