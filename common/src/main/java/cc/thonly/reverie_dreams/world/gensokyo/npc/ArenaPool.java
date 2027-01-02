package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** Server-thread only. A recovery record never grants the right to clear a cell. */
final class ArenaPool {
    static final int SIZE = 8;
    static final int SPACING = 2048;
    private static final int TICKET_RADIUS = 2;
    private static final TicketType ACTIVE = new TicketType(0L,
            TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION | TicketType.FLAG_KEEP_DIMENSION_ACTIVE);
    private static final Codec<List<Integer>> FOOTPRINTS = Codec.intRange(0, 128).listOf(SIZE, SIZE);

    // Template identity changes on structure reload. The revision stays pinned during a round.
    record Scene(ChallengeArenaMap map, StructureTemplate template, BossSite site) {
        Scene(ChallengeArenaMap map, StructureTemplate template) {
            this(map, template, null);
        }

        Scene {
            if ((site == null) == (template == null)) throw new IllegalArgumentException("Ambiguous arena source");
        }

        boolean matches(Scene other) {
            return site == null && other != null && other.site == null && template == other.template && map.center().equals(other.map.center())
                    && map.radius() == other.map.radius() && map.height() == other.map.height();
        }
    }

    record Lease(int slot, UUID session, Scene scene, BossStageCopy field) {
        Lease(int slot, UUID session, Scene scene) {
            this(slot, session, scene, scene != null && scene.site() != null ? new BossStageCopy(scene.site()) : null);
        }

        ResourceKey<Level> dimension() {
            return field == null ? RDBuiltinLevels.NPC_PROTOTYPE_ARENA
                    : ArenaProtection.field(slot, scene.site().terrain());
        }

        BlockPos center() {
            if (field != null) return field.center();
            return new BlockPos(24 + slot * SPACING, 80, scene == null ? 24 : 24 + SPACING);
        }

        BlockPos spawn() {
            if (field != null) return field.spawn();
            return scene == null ? center().offset(0, 0, 3) : center().offset(scene.map.playerSpawn());
        }

        BlockPos target() {
            if (field != null) return field.target();
            return scene == null ? center().offset(0, 0, -3) : center().offset(scene.map.targetSpawn());
        }

        int ticketRadius() { return field == null ? TICKET_RADIUS : field.chunkRadius(); }

        AABB bounds() {
            if (field != null) return field.bounds();
            return scene == null ? AABB.encapsulatingFullBlocks(center().offset(-7, -1, -7), center().offset(7, 4, 7))
                    : scene.map.bounds(center());
        }
    }

    private final ArenaConstruction[] builds = new ArenaConstruction[SIZE];
    private final Lease[] owners = new Lease[SIZE];
    private final Scene[] cache = new Scene[SIZE];
    // Prefer the last world used by this role. Native chunks and spawn safety are rechecked on every entry.
    private final long[] builtAt = new long[SIZE];
    static final long LIFETIME = 90_000_000_000L;

    boolean reusable(int slot, Scene requested, long now) {
        return requested != null && requested.site != null && cache[slot] != null
                && requested.site.equals(cache[slot].site) && requested.map.equals(cache[slot].map)
                && now - builtAt[slot] >= 0 && now - builtAt[slot] < LIFETIME;
    }

    private List<Integer> footprints;

    int occupied() {
        int count = 0;
        for (var owner : owners) if (owner != null) count++;
        return count;
    }

    Lease acquire(UUID session, Scene scene) {
        int candidate = -1;
        for (int i = 0; i < SIZE; i++) {
            if (owners[i] != null) continue;
            if (scene == null || scene.matches(cache[i]) || reusable(i, scene, System.nanoTime())) {
                candidate = i;
                break;
            }
            if (candidate < 0 || (scene.site() == null && cache[candidate] != null && cache[i] == null)) candidate = i;
        }
        if (candidate < 0) return null;
        return owners[candidate] = new Lease(candidate, session, scene);
    }

    ArenaConstruction prepare(ServerLevel level, Lease lease) throws IOException {
        if (level == null || !level.dimension().equals(lease.dimension())) throw new IOException("Missing arena dimension");
        if (lease.field != null) {
            lease.field.prepare(level);
            if (!reusable(lease.slot, lease.scene, System.nanoTime())) cache[lease.slot] = null;
        }
        BlockPos center = lease.center();
        level.getChunkSource().addTicketWithRadius(ACTIVE, ChunkPos.containing(center), lease.ticketRadius());
        if (lease.field != null) return builds[lease.slot] = new ArenaConstruction(lease, 0);
        level.getChunkAt(center);
        cleanEntities(level, lease);
        if (lease.scene == null) {
            platform(level, center, true);
            return null;
        }
        if (lease.scene.matches(cache[lease.slot])) return null;
        cache[lease.slot] = null;
        // Persist a high-water mark before the first write. A cancelled build or an unclean
        // shutdown must not leave the edges of a larger template around a smaller replacement.
        var path = ResidentFiles.recovery(level.getServer()).resolveSibling("arena-footprints.json");
        if (footprints == null) {
            footprints = ResidentFiles.read(path, FOOTPRINTS).orElse(Collections.nCopies(SIZE, 0));
        }
        int old = footprints.get(lease.slot);
        int radius = ArenaConstruction.extent(lease.scene);
        if (radius > old) {
            var updated = new ArrayList<>(footprints);
            updated.set(lease.slot, radius);
            ResidentFiles.write(path, FOOTPRINTS, updated);
            footprints = updated;
        }
        return builds[lease.slot] = new ArenaConstruction(lease, old);
    }

    private void finishBuild(int slot) {
        builds[slot] = null;
    }

    void ready(Lease lease) {
        if (owners[lease.slot] != lease) throw new IllegalStateException("Expired arena lease");
        finishBuild(lease.slot);
        if (cache[lease.slot] == null) builtAt[lease.slot] = System.nanoTime();
        cache[lease.slot] = lease.scene;
    }

    void release(ServerLevel level, Lease lease) {
        if (owners[lease.slot] != lease) return;
        finishBuild(lease.slot);
        owners[lease.slot] = null;
        if (level == null || lease.center() == null || !lease.dimension().equals(level.dimension())) return;
        try {
            cleanEntities(level, lease);
            if (lease.scene == null) platform(level, lease.center(), false);
        } finally {
            level.getChunkSource().removeTicketWithRadius(ACTIVE, ChunkPos.containing(lease.center()), lease.ticketRadius());
        }
    }

    static void cleanEntities(ServerLevel level, Lease lease) {
        var area = lease.field == null ? new AABB(lease.center()).inflate(128) : lease.bounds().inflate(64, 0, 64);
        for (var entity : level.getEntitiesOfClass(Entity.class, area, entity ->
                entity.getType() == RDEntityTypes.NPC_PROTOTYPE_TARGET.get()
                        || entity instanceof Projectile)) entity.discard();
    }

    private static void platform(ServerLevel level, BlockPos center, boolean build) {
        for (var pos : BlockPos.betweenClosed(center.offset(-7, -1, -7), center.offset(7, 4, 7))) {
            boolean shell = Math.abs(pos.getX() - center.getX()) == 7 || Math.abs(pos.getZ() - center.getZ()) == 7
                    || pos.getY() == center.getY() + 4;
            var block = !build ? Blocks.AIR : pos.getY() < center.getY() ? Blocks.SMOOTH_STONE : shell ? Blocks.BARRIER : Blocks.AIR;
            ArenaProtection.place(level, pos, block.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }
}
