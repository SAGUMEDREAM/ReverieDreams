package cc.thonly.reverie_dreams.fabric.gametest;

import cc.thonly.reverie_dreams.registry.content.DefaultBookPages;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.dream.DreamAccessLayout;
import cc.thonly.reverie_dreams.world.dream.DreamArchipelagoLayout;
import cc.thonly.reverie_dreams.world.dream.DreamGridLayout;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ScaffoldingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;

public final class DreamAccessGameTest {
    @GameTest(maxTicks = 300)
    public void starterAccessIsChunkClippedAndSurvivesUpdates(GameTestHelper h) {
        long started = System.nanoTime();
        for (long seed : new long[]{0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 42, -1, Long.MIN_VALUE, Long.MAX_VALUE}) {
            var accesses = DreamAccessLayout.accesses(seed);
            var blocks = DreamAccessLayout.blocks(seed);
            h.assertTrue(accesses.size() == 2, "only two starter connections");
            var chunks = new HashSet<BlockPos>();
            blocks.keySet().forEach(pos -> chunks.add(new BlockPos(pos.getX() >> 4, 0, pos.getZ() >> 4)));
            var collected = new HashMap<BlockPos, BlockState>();
            for (var chunk : chunks) {
                DreamAccessLayout.forEachBlockInChunk(seed, chunk.getX(), chunk.getZ(), (pos, state) -> {
                    h.assertTrue(pos.getX() >> 4 == chunk.getX() && pos.getZ() >> 4 == chunk.getZ(), "no neighbor chunk writes");
                    collected.put(pos, state);
                });
            }
            h.assertTrue(collected.equals(blocks), "chunk clipping retains every placement");
            DreamAccessLayout.forEachBlockInChunk(seed, 32, 32, (pos, state) -> h.fail("no duplicate stations in distant cells"));
            for (var access : accesses) {
                h.assertTrue(DreamGridLayout.isGridPosition(access.gridLanding()), "lower landing reaches an existing grid line");
                h.assertTrue(access.foot().distManhattan(access.gridLanding()) <= 8, "short lower connection");
                for (int y = DreamAccessLayout.GRID_Y + 1; y <= access.top().getY(); y++) {
                    BlockPos pos = new BlockPos(access.top().getX(), y, access.top().getZ());
                    h.assertTrue(blocks.get(pos).is(Blocks.SCAFFOLDING), "continuous climb column");
                    h.assertTrue(blocks.get(pos).getValue(ScaffoldingBlock.DISTANCE) == 0, "vertical scaffold remains supported");
                    var authored = DreamArchipelagoLayout.clusterBlocks(seed, 0, 0).get(pos);
                    h.assertTrue(y == access.top().getY() || authored == null || authored.isAir(), "climb avoids authored island geometry");
                }
                h.assertTrue(blocks.get(access.top().above()).isAir() && blocks.get(access.top().above(2)).isAir(), "clear standing space at upper landing");
            }
            h.assertTrue(blocks.keySet().stream().noneMatch(pos -> DreamGridLayout.isRedLayer(pos.getY())), "red grid remains untouched");
        }
        System.out.println("DREAM_ACCESS: 15-seed geometry checks in " + (System.nanoTime()-started)/1_000_000 + " ms");
        h.assertTrue(DefaultBookPages.CHAPTERS.stream().anyMatch(chapter -> chapter.id().equals(DefaultBookPages.EXPLORATION)
                && chapter.sections().contains(DefaultBookPages.DREAM_ROUTE)), "dream guide is reachable from exploration");
        var dream = h.getLevel().getServer().getLevel(RDBuiltinLevels.DREAM_WORLD);
        h.assertTrue(dream != null, "real dream dimension exists");
        var actual = DreamAccessLayout.accesses(dream.getSeed());
        for (var access : actual) {
            for (var pos : new BlockPos[]{access.foot(), access.top(), access.gridLanding()})
                dream.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
            for (int step = 0; step <= access.port().distManhattan(access.top()); step++) {
                for (int offset = -1; offset <= 1; offset++) {
                    BlockPos floor = access.port().relative(access.outward(), step).relative(access.outward().getClockWise(), offset);
                    dream.getChunk(floor.getX() >> 4, floor.getZ() >> 4);
                    if (!floor.equals(access.top())) {
                        h.assertTrue(dream.getBlockState(floor).isFaceSturdy(dream, floor, Direction.UP), "upper walkway has full-width support at " + floor);
                        h.assertTrue(dream.noCollision(new AABB(floor.getX()+.2,floor.getY()+1,floor.getZ()+.2,
                                floor.getX()+.8,floor.getY()+2.8,floor.getZ()+.8)), "upper walkway has full-width headroom at " + floor);
                    }
                }
            }
        }
        BlockPos from = actual.getFirst().gridLanding(), to = actual.getLast().gridLanding();
        int lineX = Math.round(to.getX() / 16.0f) * 16;
        var corners = List.of(from, new BlockPos(from.getX(), 64, -128),
                new BlockPos(lineX, 64, -128), new BlockPos(lineX, 64, to.getZ()), to);
        for (int i = 1; i < corners.size(); i++) {
            BlockPos start = corners.get(i - 1), end = corners.get(i);
            for (int step = 0; step <= start.distManhattan(end); step++) {
                BlockPos floor = start.offset(Integer.signum(end.getX()-start.getX()) * step, 0,
                        Integer.signum(end.getZ()-start.getZ()) * step);
                dream.getChunk(floor.getX() >> 4, floor.getZ() >> 4);
                h.assertTrue(dream.getBlockState(floor).isFaceSturdy(dream, floor, Direction.UP), "starter grid route has support at " + floor);
                if (!dream.getBlockState(floor.above()).is(Blocks.SCAFFOLDING))
                    h.assertTrue(dream.noCollision(new AABB(floor.getX()+.2,65,floor.getZ()+.2,floor.getX()+.8,66.8,floor.getZ()+.8)), "starter grid route has standing clearance at " + floor);
            }
        }
        for (int x = -38; x <= -26; x++) for (int z = -1; z <= 1; z++)
            h.assertTrue(dream.noCollision(new AABB(x+.2,129,z+.2,x+.8,130.8,z+.8)), "west bridge retains all three walking lanes at " + x + "," + z);
        h.runAfterDelay(30, () -> {
            for (var access : actual) {
                for (int y = DreamAccessLayout.GRID_Y + 1; y <= access.top().getY(); y++) {
                    BlockPos pos = new BlockPos(access.top().getX(), y, access.top().getZ());
                    h.assertTrue(dream.getBlockState(pos).is(Blocks.SCAFFOLDING), "real generated scaffolding survives neighbor ticks at " + pos);
                }
                h.assertTrue(!dream.getBlockState(access.foot()).isAir(), "real generated lower landing");
                h.assertTrue(dream.getBlockState(access.top().above()).isAir(), "actual upper entrance is open");
            }
            h.succeed();
        });
    }
}
