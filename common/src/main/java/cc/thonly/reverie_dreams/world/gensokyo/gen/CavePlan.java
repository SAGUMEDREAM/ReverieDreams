package cc.thonly.reverie_dreams.world.gensokyo.gen;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/** Last detail wins before chunk placement, so no temporary void or unsupported rail is written. */
final class CavePlan {
    private final Map<Long, Map<BlockPos, BlockState>> byChunk = new HashMap<>();

    void put(int x, int y, int z, BlockState state) {
        BlockPos pos = new BlockPos(x, y, z);
        byChunk.computeIfAbsent(ChunkPos.pack(pos), key -> new LinkedHashMap<>()).put(pos, state);
    }

    void put(int x, int y, int z, Block block) {
        put(x, y, z, block.defaultBlockState());
    }

    void box(int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
        box(x0, y0, z0, x1, y1, z1, block.defaultBlockState());
    }

    void box(int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
        for (int z = z0; z <= z1; z++)
            for (int x = x0; x <= x1; x++)
                for (int y = y0; y <= y1; y++) put(x, y, z, state);
    }

    BlockState at(int x, int y, int z) {
        var pos = new BlockPos(x, y, z);
        return byChunk.getOrDefault(ChunkPos.pack(pos), Map.of()).get(pos);
    }

    void place(ChunkAccess chunk, Consumer<BlockEntity> stock) {
        var blocks = byChunk.get(chunk.getPos().pack());
        if (blocks == null) return;
        for (var entry : blocks.entrySet()) {
            BlockPos pos = entry.getKey();
            BlockState state = entry.getValue();
            if (chunk.getBlockState(pos).hasBlockEntity()) chunk.removeBlockEntity(pos);
            chunk.setBlockState(pos, state, Block.UPDATE_NONE);
            if (state.getBlock() instanceof EntityBlock block) {
                var entity = block.newBlockEntity(pos, state);
                if (entity != null) {
                    stock.accept(entity);
                    chunk.setBlockEntity(entity);
                }
            }
        }
    }
}
