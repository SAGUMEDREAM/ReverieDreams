package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GenbuTerrainFixture;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoFarmlandTerrain;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class GenbuRavineTest {
    private GensokyoMapData source, terrain;
    private GenbuRavine ravine;

    @BeforeAll
    void prepare() throws IOException {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        source = GenbuWorkplaces.resolve(GensokyoRiverBends.apply(GenbuTerrainFixture.load()));
        ravine = new GenbuRavine(source);
        terrain = ravine.terrain();
    }

    @Test
    void keepsTheFarmlandSurveyAndItsGlobalPaletteStable() throws IOException {
        assertSame(source.surfacePalette(), terrain.surfacePalette());
        // A distant sample still includes the complete palette in the farm fingerprint.
        assertEquals(GensokyoFarmlandTerrain.fingerprint(source, 10100, 2200, 16, 16),
                GensokyoFarmlandTerrain.fingerprint(terrain, 10100, 2200, 16, 16));
    }

    @Test
    void keepsTheMillItsSetbackAndTheSurroundingChunksIntact() {
        assertTrue(source.anchors().containsAll(GenbuWorkplaces.PORT));
        assertEquals(source.anchors(), terrain.anchors());
        assertSame(source.roads(), terrain.roads());
        assertSame(source.underground(), terrain.underground());
        var before = source.columns();
        var after = terrain.columns();
        for (int z = 2180; z <= 2416; z++) {
            for (int x = 10004; x <= 10296; x++) {
                if (x >= 10020 && x <= 10280 && z >= 2245 && z <= 2400) continue;
                String at = x + "," + z;
                assertEquals(before.at(x, z), after.at(x, z), at);
                assertEquals(source.surfaceStateAt(x, z), terrain.surfaceStateAt(x, z), at);
                assertNull(ravine.column(x, z), at);
                assertNull(ravine.bedAt(x, z), at);
            }
        }
    }

    @Test
    void pointQueriesAndPagedColumnsAgreeAndPreserveTheWholeWatercourse() {
        var before = source.columns();
        var after = terrain.columns();
        assertEquals(source.biomePalette(), terrain.biomePalette());
        assertTrue(source.surfaceStateAt(10160, 2304).is(Blocks.WATER));
        int basaltBed = 0;
        for (int z = 2245; z <= 2400; z++) {
            for (int x = 10020; x <= 10280; x++) {
                String at = x + "," + z;
                var original = before.at(x, z);
                var cell = after.at(x, z);
                assertEquals(original.biome(), cell.biome(), at);
                assertEquals(cell.biome(), terrain.biomeIndexAt(x, z), at);
                assertEquals(cell.height(), terrain.heightAt(x, z), at);
                assertEquals(cell.surface(), terrain.surfaceIndexAt(x, z), at);
                var cover = terrain.surfaceState(cell.surface());
                boolean water = source.surfaceState(original.surface()).is(Blocks.WATER);
                assertEquals(water, cover.is(Blocks.WATER), at);
                var rock = ravine.column(x, z);
                var bed = ravine.bedAt(x, z);
                if (water) {
                    assertNull(rock, at);
                    assertEquals(original.height(), cell.height(), at);
                    int depth = GensokyoChunkGenerator.waterDepthAt(terrain, x, z);
                    assertTrue(depth >= GensokyoRiverbed.MIN_DEPTH && depth <= GensokyoRiverbed.MAX_DEPTH, at);
                    if (bed != null && bed.is(Blocks.BASALT)) basaltBed++;
                } else {
                    assertNull(bed, at);
                    if (rock == null) assertEquals(original, cell, at);
                    else {
                        assertEquals(cell.height(), rock.top(), at);
                        var top = rock.state(rock.top());
                        if (top.is(Blocks.MOSS_BLOCK)) assertTrue(cover.is(Blocks.GRASS_BLOCK), at);
                        else if (top.is(Blocks.SMOOTH_BASALT) || top.is(Blocks.BLACKSTONE))
                            assertTrue(cover.is(Blocks.BASALT), at);
                        else if (top.is(Blocks.TUFF)) assertTrue(cover.is(Blocks.STONE), at);
                        else assertEquals(cover, top, at);
                        assertFalse(cover.isAir(), at);
                        checkSpans(rock, at);
                    }
                }
            }
        }
        assertTrue(basaltBed > 0, "No basalt on the bed");
    }

    private static void checkSpans(GenbuRavine.Column rock, String at) {
        int[] cursor = {rock.bottom()};
        rock.emit((from, to, state) -> {
            assertEquals(cursor[0], from, at);
            assertTrue(from < to && to <= rock.top() + 1, at);
            for (int y = from; y < to; y++) {
                assertSame(rock.state(y), state, at);
                assertTrue(state.getFluidState().isEmpty(), at);
            }
            cursor[0] = to;
        });
        assertEquals(rock.top() + 1, cursor[0], at);
    }

    @Test
    void bothBanksHaveTallBasaltAboveTheConfluenceRun() {
        for (int direction : new int[]{-1, 1}) {
            int highest = 0;
            for (int z = 2304; z <= 2360; z++) {
                int edge = direction < 0 ? 10020 : 10280;
                while (edge >= 10020 && edge <= 10280 && !source.surfaceStateAt(edge, z).is(Blocks.WATER))
                    edge -= direction;
                assertTrue(edge >= 10020 && edge <= 10280, "Missing river at Z=" + z);
                int waterY = source.heightAt(edge, z);
                for (int d = 1; d <= 32; d++) {
                    var rock = ravine.column(edge + direction * d, z);
                    if (rock == null) continue;
                    for (int y = rock.top(); y > waterY + highest && y >= rock.bottom(); y--) {
                        if (rock.state(y).is(Blocks.BASALT)) highest = y - waterY;
                    }
                }
            }
            assertTrue(highest > 15, (direction < 0 ? "West" : "East") + " bank basalt rise " + highest);
        }
    }

    @Test
    void isolatedRedSandDoesNotPierceTheRidgesOrGrottoRoof() {
        for (var p : new BlockPos[]{new BlockPos(10152, 672, 2353), new BlockPos(10197, 671, 2327),
                new BlockPos(10142, 676, 2337), new BlockPos(10205, 682, 2288)}) {
            var column = ravine.column(p.getX(), p.getZ());
            assertNotNull(column, p.toString());
            assertTrue(column.top() > p.getY() + 10, p.toString());
            for (int i = 0; i < 4; i++) {
                var top = p.atY(column.top() - i);
                assertTrue(column.state(top.getY()).isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, top),
                        top.toString());
            }
        }
    }

    @Test
    void downstreamEdgesOfBothGrottoesFollowTheWalkableRiverShelf() {
        // Cross each apron diagonally, including the neighbouring cells a player's body can touch.
        for (int side = -1; side <= 1; side++) {
            checkBank(10167, 2314 + side, 9);
            checkBank(10158, 2339 + side, 12);
        }
    }

    private void checkBank(int x, int z, int steps) {
        int previous = terrain.heightAt(x, z);
        for (int i = 0; i <= steps; i++) {
            int y = terrain.heightAt(x + i, z + i);
            var pos = new BlockPos(x + i, y, z + i);
            assertEquals(source.heightAt(x + i, z + i), y, pos.toString());
            assertTrue(Math.abs(y - previous) <= 1, pos.toString());
            var rock = ravine.column(x + i, z + i);
            assertNotNull(rock, pos.toString());
            assertTrue(rock.state(y).isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, pos), pos.toString());
            previous = y;
        }
    }

    @Test
    void grottoesHaveDryFloorsFourClearBlocksAndAnIntactRoof() {
        // Follow both diagonal passages from just inside the arch to the centre of each chamber.
        for (int step = 4; step <= 12; step++) {
            for (int side = -1; side <= 1; side++) {
                checkPassage(new BlockPos(10168 + step + side, 674, 2318 - step + side));
                checkPassage(new BlockPos(10166 - step + side, 671, 2344 + step + side));
            }
        }
    }

    private void checkPassage(BlockPos floor) {
        var rock = ravine.column(floor.getX(), floor.getZ());
        assertNotNull(rock, floor.toString());
        assertTrue(rock.bottom() <= floor.getY() && rock.top() > floor.getY() + 4, floor.toString());
        var level = EmptyBlockGetter.INSTANCE;
        assertTrue(rock.state(floor.getY()).isCollisionShapeFullBlock(level, floor), floor.toString());
        for (int dy = 1; dy <= 4; dy++) {
            var pos = floor.above(dy);
            var state = rock.state(pos.getY());
            assertTrue(state.getFluidState().isEmpty(), pos.toString());
            assertTrue(state.getCollisionShape(level, pos).isEmpty(), pos.toString());
        }
        var top = floor.atY(rock.top());
        assertTrue(rock.state(top.getY()).isCollisionShapeFullBlock(level, top), top.toString());
    }
}
