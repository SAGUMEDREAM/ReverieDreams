package cc.thonly.reverie_dreams.world.heaven;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.HashMap;
import java.util.Map;

/** Read the unchanged production site decorator into an unattached test chunk. */
public final class HeavenStationTerrainFixture {
    private HeavenStationTerrainFixture() {}

    public static Map<BlockPos, BlockState> around(ServerLevel level, Identifier anchor, BlockPos offset) {
        var home = HeavenResidentSites.origin(anchor).orElseThrow().offset(offset);
        var chunk = new LevelChunk(level, ChunkPos.containing(home));
        HeavenSites.place(chunk);
        var result = new HashMap<BlockPos, BlockState>();
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) for (int y = -3; y <= 4; y++) {
            var relative = new BlockPos(x, y, z);
            result.put(relative, chunk.getBlockState(home.offset(relative)));
        }
        return result;
    }
}
