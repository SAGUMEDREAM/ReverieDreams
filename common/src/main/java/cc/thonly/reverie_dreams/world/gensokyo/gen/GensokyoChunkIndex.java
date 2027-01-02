package cc.thonly.reverie_dreams.world.gensokyo.gen;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Function;

/** Immutable broad phase; callers still test the complete authored bounds. */
final class GensokyoChunkIndex<T> {
    private final Long2ObjectOpenHashMap<List<T>> chunks = new Long2ObjectOpenHashMap<>();

    GensokyoChunkIndex(Collection<T> entries, Function<T, BoundingBox> bounds) {
        for (T entry : entries) {
            BoundingBox b = bounds.apply(entry);
            for (int x = b.minX() >> 4; x <= b.maxX() >> 4; x++)
                for (int z = b.minZ() >> 4; z <= b.maxZ() >> 4; z++)
                    chunks.computeIfAbsent(pack(x, z), ignored -> new ArrayList<>()).add(entry);
        }
        chunks.replaceAll((key, value) -> List.copyOf(value));
    }

    private static long pack(int x, int z) { return (x & 0xffffffffL) | ((long) z << 32); }

    List<T> at(int chunkX, int chunkZ) {
        List<T> entries = chunks.get(pack(chunkX, chunkZ));
        return entries == null ? List.of() : entries;
    }
}
