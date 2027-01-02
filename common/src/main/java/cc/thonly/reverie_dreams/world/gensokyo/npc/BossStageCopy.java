package cc.thonly.reverie_dreams.world.gensokyo.npc;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossSite.CHUNK_RADIUS;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossSite.Terrain;

/** One world per occupied slot. Resolve the arena and find two facing start positions. */
final class BossStageCopy {
    private static final int RINGS = 24;
    private static final int[] SPANS = {6, 5, 4, 3, 2};
    private final BossSite site;
    private BlockPos center, player, opponent;
    private int loaded, inspected, ring;
    private int best = Integer.MAX_VALUE;
    private int minY, maxY;

    BossStageCopy(BossSite site) {
        this.site = site;
    }

    int chunkRadius() { return CHUNK_RADIUS; }

    void prepare(ServerLevel level) {
        if (!ArenaProtection.isField(level)) throw new IllegalStateException("Boss instance unavailable");
        center = site.resolve(level);
        minY = site.terrain() == Terrain.NETHERWORLD ? center.getY() : level.getMinY();
        maxY = level.getMaxY();
        var border = level.getWorldBorder();
        border.setCenter(center.getX(), center.getZ());
        border.setSize(site.width());
        border.setWarningBlocks(4);
    }

    BlockPos center() { return center; }
    BlockPos spawn() { return player; }
    BlockPos target() { return opponent; }
    AABB bounds() { return bounds(center, minY, maxY, site.radius()); }

    static AABB bounds(BlockPos center, int minY, int maxY, int radius) {
        return new AABB(center.getX() - radius, minY, center.getZ() - radius,
                center.getX() + radius, maxY + 1, center.getZ() + radius);
    }

    int progress() {
        int chunks = 2 * chunkRadius() + 1;
        int progress = 75 * loaded / (chunks * chunks);
        return progress + (site.terrain() == Terrain.NETHERWORLD
                ? 25 * inspected / (site.width() * site.width()) : ring);
    }

    boolean step(ServerLevel level, long deadline) {
        int radius = chunkRadius();
        int chunks = 2 * radius + 1;
        while (loaded < chunks * chunks) {
            int x = (center.getX() >> 4) + loaded % chunks - radius;
            int z = (center.getZ() >> 4) + loaded / chunks - radius;
            if (level.getChunkSource().getChunkNow(x, z) == null) return false;
            loaded++;
        }
        if (site.terrain() == Terrain.NETHERWORLD) {
            // Reject a changed garden before teleporting anyone. Never patch the map or search outside the court.
            int width = site.width();
            while (inspected < width * width) {
                var feet = center.offset(inspected % width - site.radius(), 0, inspected / width - site.radius());
                var floor = feet.below();
                var state = level.getBlockState(floor);
                if (!state.isCollisionShapeFullBlock(level, floor) || !state.getFluidState().isEmpty()
                        || !safe(level, feet) || !open(level, feet.above(2)) || !open(level, feet.above(3)))
                    throw new IllegalStateException("Unsafe " + site.role() + " court at " + feet);
                inspected++;
                if ((inspected & 31) == 0 && System.nanoTime() >= deadline) return false;
            }
            player = center.relative(site.facing().getOpposite(), 6);
            opponent = center.relative(site.facing(), 6);
            return true;
        }
        // Search nearest dry ground first, with a penalty for other orientations and shorter sightlines.
        // At most 24 + 6 blocks from the anchor, within the preloaded chunks.
        do {
            for (int i = -ring; i <= ring; i++) {
                search(level, i, -ring);
                if (ring != 0) search(level, i, ring);
                if (Math.abs(i) != ring) {
                    search(level, -ring, i);
                    search(level, ring, i);
                }
            }
            if (++ring > RINGS || best <= ring * 3) {
                if (player == null) throw new IllegalStateException("No safe start at " + site.role() + " " + center);
                return true;
            }
        } while (System.nanoTime() < deadline);
        return false;
    }

    private void search(ServerLevel level, int x, int z) {
        int cost = (Math.abs(x) + Math.abs(z)) * 3;
        if (cost >= best) return;
        var axis = site.facing();
        for (int offset = 0; offset <= 40 && cost + offset * 4 < best; offset++) {
            tryFloor(level, center.offset(x, offset, z), axis, cost + offset * 4);
            if (offset != 0 && offset <= 24)
                tryFloor(level, center.offset(x, -offset, z), axis, cost + offset * 4);
        }
    }

    private void tryFloor(ServerLevel level, BlockPos middle, Direction axis, int cost) {
        if (!open(level, middle) || !open(level, middle.above())) return;
        for (int rotation = 0; rotation < 4; rotation++, axis = axis.getClockWise()) {
            int side = rotation == 0 ? 0 : rotation == 2 ? 65 : 48;
            if (cost + side >= best) continue;
            for (int span : SPANS) {
                int score = cost + side + (6 - span) * 9;
                if (score >= best) break;
                var a = middle.relative(axis.getOpposite(), span);
                var b = middle.relative(axis, span);
                if (!safe(level, a) || !safe(level, b)) continue;
                if (level.getBlockState(a.below()).is(Blocks.WATER)) score += 90;
                if (level.getBlockState(b.below()).is(Blocks.WATER)) score += 40;
                if (score >= best) continue;
                boolean clear = true;
                for (int n = 1; n < span * 2; n++) {
                    var p = a.relative(axis, n);
                    if (!open(level, p) || !open(level, p.above())) { clear = false; break; }
                }
                if (clear) {
                    best = score;
                    player = a;
                    opponent = b;
                }
            }
        }
    }

    private static boolean open(ServerLevel level, BlockPos pos) {
        var state = level.getBlockState(pos);
        return state.getFluidState().isEmpty() && !hazard(state) && state.getCollisionShape(level, pos).isEmpty();
    }

    private static boolean hazard(BlockState state) {
        return state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.CACTUS) || state.is(Blocks.CAMPFIRE)
                || state.is(Blocks.SOUL_CAMPFIRE) || state.is(Blocks.WITHER_ROSE) || state.is(Blocks.FIRE)
                || state.is(Blocks.POWDER_SNOW) || state.is(Blocks.SWEET_BERRY_BUSH) || state.is(Blocks.SOUL_FIRE)
                || state.is(Blocks.NETHER_PORTAL) || state.is(Blocks.END_PORTAL);
    }

    static boolean safe(ServerLevel level, BlockPos pos) {
        var floor = pos.below();
        var state = level.getBlockState(floor);
        return !hazard(state) && !state.hasBlockEntity() && (state.is(Blocks.WATER)
                || state.is(Blocks.DIRT_PATH) || state.is(Blocks.FARMLAND)
                || state.isFaceSturdy(level, floor, Direction.UP))
                && open(level, pos) && open(level, pos.above());
    }
}
