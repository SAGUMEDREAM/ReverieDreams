package cc.thonly.reverie_dreams.world.gensokyo.ropeway;

import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkLoads;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/** A single bounded batch. The travel ticket loads terrain only, never simulates a vehicle. */
final class RopewayLoads implements AutoCloseable {
    enum State { PENDING, READY, FAILED }
    private static final Logger LOG = LoggerFactory.getLogger(RopewayLoads.class);
    private final ServerLevel level;
    private final Set<ChunkPos> chunks;
    private final GensokyoChunkLoads tickets;
    private final CompletableFuture<Void> ready;
    private final long deadline;

    private RopewayLoads(ServerLevel level, Set<ChunkPos> chunks) {
        this.level = level;
        this.chunks = chunks;
        deadline = level.getGameTime() + 600;
        tickets = new GensokyoChunkLoads(level);
        try {
            ready = CompletableFuture.allOf(chunks.stream().map(tickets::load).toArray(CompletableFuture<?>[]::new));
        } catch (RuntimeException failure) {
            tickets.close();
            throw failure;
        }
    }

    static RopewayLoads inspect(ServerLevel level, List<BlockPos> checkpoints) {
        var chunks = new LinkedHashSet<ChunkPos>();
        for (BlockPos point : checkpoints) chunks.add(ChunkPos.containing(point));
        return new RopewayLoads(level, chunks);
    }

    /** A builder at the last station may no longer be tracking the first few spans. */
    static Set<ChunkPos> surveyChunks(RopewayLine line, RopewayPath path) {
        var chunks = new LinkedHashSet<ChunkPos>();
        for (var point : line.checkpoints()) chunks.add(ChunkPos.containing(point));
        // A sample is at most 2 blocks along the curve, plus 2.1 for the rotated hull,
        // one neighbour for collision shapes and the short movement lookahead.
        for (double s = 0; s < path.length(); s += 4) {
            var middle = path.floor(Math.min(s + 2, path.length()));
            include(chunks, new AABB(middle, middle).inflate(6));
        }
        return chunks;
    }

    static RopewayLoads loadSurvey(ServerLevel level, Set<ChunkPos> missing) {
        return new RopewayLoads(level, missing);
    }

    static RopewayLoads rescue(ServerLevel level, BlockPos exit) {
        var chunks = new LinkedHashSet<ChunkPos>();
        include(chunks, new AABB(exit).inflate(5));
        return new RopewayLoads(level, chunks);
    }

    static RopewayLoads ahead(ServerLevel level, RopewayPath path, RopewayMotion motion) {
        var chunks = new LinkedHashSet<ChunkPos>();
        double reach = Math.min(motion.remaining(), 48 + motion.brakingDistance());
        for (double offset = 0; offset < reach; offset += 8) {
            var a = path.floor(motion.ahead(offset));
            var b = path.floor(motion.ahead(Math.min(reach, offset + 8)));
            include(chunks, new AABB(a, b).inflate(2.1));
        }
        chunks.removeIf(pos -> level.getChunkSource().getChunkNow(pos.x(), pos.z()) != null);
        return chunks.isEmpty() ? null : new RopewayLoads(level, chunks);
    }

    private static void include(Set<ChunkPos> target, AABB bounds) {
        for (int x = (int) Math.floor(bounds.minX) >> 4; x <= (int) Math.floor(bounds.maxX) >> 4; x++)
            for (int z = (int) Math.floor(bounds.minZ) >> 4; z <= (int) Math.floor(bounds.maxZ) >> 4; z++)
                target.add(new ChunkPos(x, z));
    }

    State state() {
        if (!ready.isDone()) {
            if (level.getGameTime() < deadline) return State.PENDING;
            LOG.warn("Ropeway timed out loading {}", chunks);
            return State.FAILED;
        }
        try {
            ready.join();
        } catch (CompletionException failure) {
            LOG.warn("Could not load ropeway chunks {}", chunks, failure);
            return State.FAILED;
        }
        for (ChunkPos pos : chunks) {
            if (level.getChunkSource().getChunkNow(pos.x(), pos.z()) == null) {
                LOG.warn("Missing ropeway chunk {} after loading", pos);
                return State.FAILED;
            }
        }
        return State.READY;
    }

    @Override public void close() { tickets.close(); }
}
