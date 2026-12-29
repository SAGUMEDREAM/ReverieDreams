package cc.thonly.reverie_dreams.world.moon.lunarcity;

import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.world.moon.MoonTerrain;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Builds the planned Lunar Capital of layout five, one chunk at a time. */
public final class LunarCapital {
    public record Site(Identifier template, BlockPos origin, Rotation rotation) {}

    /** Resolve only authored, unique buildings of the planned city, without touching any chunks. */
    public static Optional<Site> landmark(LunarCoast coast, Identifier template) {
        if (coast == null || coast.layoutVersion() != 5) return Optional.empty();
        return LunarPlan.get().landmark(template).map(lot -> site(coast, lot));
    }

    private static Site site(LunarCoast coast, LunarPlan.Lot lot) {
        return new Site(lot.template(),
                new BlockPos(coast.worldX(lot.u(), lot.v()), lot.y(), coast.worldZ(lot.u(), lot.v())),
                Rotation.values()[(coast.turns() + lot.turns()) & 3]);
    }

    private final LunarCoast coast;
    private final LunarPlan plan = LunarPlan.get();
    /** The plan's palette, turned to face the way this city faces. */
    private final BlockState[] states;
    private final BlockState masonry = RDBlocks.MOON_STONE_BRICK.block().asBlock().defaultBlockState();
    private final Long2ObjectOpenHashMap<IntArrayList> loose, piles;
    private final Long2ObjectOpenHashMap<List<Site>> sites = new Long2ObjectOpenHashMap<>();
    private final Long2ObjectOpenHashMap<List<LunarPlan.Resident>> residents = new Long2ObjectOpenHashMap<>();

    public LunarCapital(LunarCoast coast) {
        this.coast = coast;
        var facing = Rotation.values()[coast.turns()];
        var palette = plan.palette();
        states = new BlockState[palette.length];
        for (int i = 0; i < palette.length; i++) states[i] = palette[i].rotate(facing);
        loose = byChunk(plan.loose());
        piles = byChunk(plan.piles());
        for (var lot : plan.lots()) {
            boolean quarter = (lot.turns() & 1) != 0;
            // The far corner of a template turned about its own origin.
            int du = (quarter ? lot.depth() : lot.width()) - 1, dv = (quarter ? lot.width() : lot.depth()) - 1;
            if (lot.turns() == 1 || lot.turns() == 2) du = -du;
            if (lot.turns() >= 2) dv = -dv;
            var site = site(coast, lot);
            int x = coast.worldX(lot.u() + du, lot.v() + dv), z = coast.worldZ(lot.u() + du, lot.v() + dv);
            for (int cx = Math.min(x, site.origin.getX()) >> 4; cx <= Math.max(x, site.origin.getX()) >> 4; cx++)
                for (int cz = Math.min(z, site.origin.getZ()) >> 4; cz <= Math.max(z, site.origin.getZ()) >> 4; cz++)
                    sites.computeIfAbsent(ChunkPos.pack(cx, cz), key -> new ArrayList<>()).add(site);
        }
        for (var resident : plan.residents()) {
            int x = coast.worldX(resident.u(), resident.v()), z = coast.worldZ(resident.u(), resident.v());
            residents.computeIfAbsent(ChunkPos.pack(x >> 4, z >> 4), key -> new ArrayList<>()).add(resident);
        }
    }

    private Long2ObjectOpenHashMap<IntArrayList> byChunk(int[] entries) {
        var chunks = new Long2ObjectOpenHashMap<IntArrayList>();
        for (int i = 0; i < entries.length; i += 2) {
            int u = plan.unpackU(entries[i]), v = plan.unpackV(entries[i]);
            var list = chunks.computeIfAbsent(
                    ChunkPos.pack(coast.worldX(u, v) >> 4, coast.worldZ(u, v) >> 4), key -> new IntArrayList());
            list.add(entries[i]);
            list.add(entries[i + 1]);
        }
        return chunks;
    }

    public void place(WorldGenLevel level, ChunkAccess chunk) {
        var cp = chunk.getPos();
        var pos = new BlockPos.MutableBlockPos();
        for (int x = cp.getMinBlockX(); x <= cp.getMaxBlockX(); x++)
            for (int z = cp.getMinBlockZ(); z <= cp.getMaxBlockZ(); z++) {
                int u = coast.localX(x, z), v = coast.localZ(x, z), ground = plan.height(u, v);
                if (ground == LunarPlan.OPEN) continue;
                for (int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15); y > ground; y--)
                    chunk.setBlockState(pos.set(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_NONE);
                chunk.setBlockState(pos.set(x, ground, z), states[plan.surface(u, v)], Block.UPDATE_NONE);
                sink(chunk, pos.move(0, -1, 0), masonry);
            }
        var fixtures = loose.get(cp.pack());
        if (fixtures != null)
            for (int i = 0; i < fixtures.size(); i += 2)
                chunk.setBlockState(locate(pos, fixtures.getInt(i)), states[fixtures.getInt(i + 1)], Block.UPDATE_NONE);
        var posts = piles.get(cp.pack());
        if (posts != null)
            for (int i = 0; i < posts.size(); i += 2)
                sink(chunk, locate(pos, posts.getInt(i)), states[posts.getInt(i + 1)]);
        var buildings = sites.get(cp.pack());
        if (buildings == null) return;
        var clip = new BoundingBox(
                cp.getMinBlockX(), MoonTerrain.MIN_Y, cp.getMinBlockZ(),
                cp.getMaxBlockX(), MoonTerrain.MAX_Y - 1, cp.getMaxBlockZ());
        var manager = level.getLevel().getStructureManager();
        for (var site : buildings) {
            var template = manager.get(site.template()).orElseThrow(
                    () -> new IllegalStateException("Missing lunar template " + site.template()));
            // Stair corners and wall links are baked into the templates.
            var settings = new StructurePlaceSettings()
                    .setRotation(site.rotation)
                    .setBoundingBox(clip)
                    .setKnownShape(true)
                    .setIgnoreEntities(true);
            template.placeInWorld(level, site.origin, site.origin, settings,
                    RandomSource.create(coast.seed() ^ site.origin.asLong()), Block.UPDATE_KNOWN_SHAPE);
        }
    }

    /** The rabbits move in once, when their chunk is generated, and are never replaced. */
    public void populate(WorldGenRegion region) {
        var posts = residents.get(region.getCenter().pack());
        if (posts == null) return;
        for (var post : posts) {
            var rabbit = RDEntityTypes.LUNAR_RABBIT.value().create(region.getLevel(), EntitySpawnReason.CHUNK_GENERATION);
            if (rabbit == null) continue;
            var facing = Rotation.values()[coast.turns() + post.turns() & 3].rotate(Direction.SOUTH);
            rabbit.station(post.duty(),
                    new BlockPos(coast.worldX(post.u(), post.v()), post.y(), coast.worldZ(post.u(), post.v())), facing.toYRot());
            region.addFreshEntity(rabbit);
        }
    }

    private BlockPos.MutableBlockPos locate(BlockPos.MutableBlockPos pos, int packed) {
        int u = plan.unpackU(packed), v = plan.unpackV(packed);
        return pos.set(coast.worldX(u, v), LunarPlan.unpackY(packed), coast.worldZ(u, v));
    }

    /** Fill from here down through air and water until something solid carries the load. */
    private static void sink(ChunkAccess chunk, BlockPos.MutableBlockPos pos, BlockState state) {
        for (; pos.getY() > MoonTerrain.MIN_Y && !chunk.getBlockState(pos).isSolid(); pos.move(0, -1, 0))
            chunk.setBlockState(pos, state, Block.UPDATE_NONE);
    }
}
