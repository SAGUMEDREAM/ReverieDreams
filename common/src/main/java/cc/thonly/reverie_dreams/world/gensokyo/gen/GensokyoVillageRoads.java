package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.region.Polygon2D;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/** Read the authored footprint so street edges agree across chunk borders. */
final class GensokyoVillageRoads {
    private static final String MARKER = "human-village-road-patches-v1";

    // Leave alleys and junctions continuous. Only wide streets get a one-block earthen verge.
    static BlockState materialAt(GensokyoMapData map, Polygon2D village, int x, int z) {
        boolean verge = edge(map, village, x, z, 1, 0) || edge(map, village, x, z, 0, 1);
        return (verge ? Blocks.PACKED_MUD : Blocks.DIRT_PATH).defaultBlockState();
    }

    private static boolean edge(GensokyoMapData map, Polygon2D village, int x, int z, int dx, int dz) {
        boolean forward = ordinaryRoad(map, village, x + dx, z + dz);
        boolean backward = ordinaryRoad(map, village, x - dx, z - dz);
        if (forward == backward) return false;
        int direction = forward ? 1 : -1;
        for (int step = 2; step <= 4; step++) {
            if (!ordinaryRoad(map, village, x + direction * step * dx, z + direction * step * dz)) return false;
        }
        return true;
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
                chunk.setBlockState(pos, materialAt(map, village, x, z), Block.UPDATE_NONE);
            }
        GensokyoStructureChunkState.mark(chunk, MARKER);
        chunk.markUnsaved();
    }
}
