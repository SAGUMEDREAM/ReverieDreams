package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.update.StructureUpdateTickets;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;

/** Main-thread, reference-counted loading tickets shared by travel and bounded pre-generation. */
public final class GensokyoChunkLoads implements AutoCloseable {
    private static final Map<ServerLevel, Map<Long, Integer>> REFERENCES = new WeakHashMap<>();
    private final ServerLevel level;
    private final Set<Long> chunks = new HashSet<>();
    private final GensokyoGenerationPriority priority;
    private boolean closed;

    public GensokyoChunkLoads(ServerLevel level) {
        this.level = level;
        priority = ((GensokyoChunkGenerator) level.getChunkSource().getGenerator()).generationPriority();
        priority.begin();
    }

    public CompletableFuture<?> load(ChunkPos chunk) {
        if (closed) throw new IllegalStateException("Closed chunk request");
        if (chunks.add(chunk.pack())) {
            var refs = REFERENCES.computeIfAbsent(level, ignored -> new HashMap<>());
            refs.merge(chunk.pack(), 1, Integer::sum);
        }
        return level.getChunkSource().addTicketAndLoadWithRadius(StructureUpdateTickets.TRAVEL, chunk, 0);
    }

    @Override public void close() {
        if (closed) return;
        closed = true;
        var refs = REFERENCES.get(level);
        if (refs != null) {
            for (long chunk : chunks) {
                int count = refs.get(chunk) - 1;
                if (count == 0) {
                    refs.remove(chunk);
                    level.getChunkSource().removeTicketWithRadius(StructureUpdateTickets.TRAVEL, ChunkPos.unpack(chunk), 0);
                } else refs.put(chunk, count);
            }
            if (refs.isEmpty()) REFERENCES.remove(level);
        }
        priority.end();
    }

    public static void stopped(MinecraftServer server) {
        REFERENCES.keySet().removeIf(level -> level.getServer() == server);
    }
}
