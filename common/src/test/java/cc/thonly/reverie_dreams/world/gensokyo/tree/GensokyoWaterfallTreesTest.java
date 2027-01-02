package cc.thonly.reverie_dreams.world.gensokyo.tree;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.gensokyo.data.WaterfallTerrainFixture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class GensokyoWaterfallTreesTest {
    private static final BlockPos ORIGIN = new BlockPos(5480, 710, 5100);

    @BeforeAll
    static void bootstrap() {
        GensokyoForestPreviewExporter.registries();
        VanillaTreeTags.bind();
    }

    @Test
    void rockyRootingIsOptInAndLeavesNaturalRockUntouched() {
        var world = world();
        var config = GensokyoForestBootstrap.configuration(GensokyoTreeProfile.YOUNG_IROHA_MAPLE);
        assertFalse(GensokyoTreeFeature.placeTree(world.level, ORIGIN, config, 42));
        assertEquals(0, world.writes);
        assertTrue(GensokyoTreeFeature.placeOnRock(world.level, ORIGIN, config, 42));
        assertEquals(Blocks.STONE.defaultBlockState(), world.state(ORIGIN.below()));
        assertTrue(world.states.keySet().stream().allMatch(p -> p.getY() >= ORIGIN.getY()));
    }

    @Test
    void treesGrowOnShelvesAtSeveralCliffElevations() {
        var config = GensokyoForestBootstrap.configuration(GensokyoTreeProfile.YOUNG_IROHA_MAPLE);
        for (int y : new int[]{682, 710, 750, 805, 850}) {
            var world = world();
            // A twelve-block shelf between a lower slope and a tall cliff face.
            world.terrain = (x, z) -> x < 5474 ? y - 30 : x >= 5487 ? y + 35 : y - 1;
            assertTrue(GensokyoTreeFeature.placeOnRock(world.level, new BlockPos(5480, y, 5100), config, 42),
                    "Rejected a clear rock shelf at elevation " + y);
        }
    }

    @Test
    void cliffTreesKeepTheirRootsAndOverhangingBranchesOffTheCaveRoof() {
        var config = GensokyoForestBootstrap.configuration(GensokyoTreeProfile.YOUNG_IROHA_MAPLE);
        var roof = world();
        roof.terrain = (x, z) -> 737;
        assertFalse(GensokyoTreeFeature.placeOnRock(roof.level, new BlockPos(5319, 738, 5019), config, 42));
        assertEquals(0, roof.writes);
        var ledge = world();
        ledge.terrain = (x, z) -> x >= 5323 ? 733 : 722;
        assertFalse(GensokyoTreeFeature.placeCliff(ledge.level, new BlockPos(5323, 734, 5019), config, 12, -1, 0, 11));
        assertEquals(0, ledge.writes);
        assertTrue(GensokyoTreeFeature.placeCliff(ledge.level, new BlockPos(5323, 734, 5040), config, 12, -1, 0, 11));
    }

    @Test
    void cliffWaterAndUnwritableChunksRejectWithoutPartialTrees() {
        var config = GensokyoForestBootstrap.configuration(GensokyoTreeProfile.YOUNG_IROHA_MAPLE);
        var shape = GensokyoTreeShape.create(config.settings(), new Random(42));
        for (boolean log : new boolean[]{true, false}) {
            var world = world();
            var point = shape.voxels().stream().filter(v -> v.log() == log).findFirst().orElseThrow().point();
            world.states.put(ORIGIN.offset(point.x(), point.y(), point.z()), Blocks.STONE.defaultBlockState());
            assertFalse(GensokyoTreeFeature.placeOnRock(world.level, ORIGIN, config, 42));
            assertEquals(0, world.writes);
        }
        var wet = world();
        wet.states.put(ORIGIN, Blocks.WATER.defaultBlockState());
        assertFalse(GensokyoTreeFeature.placeOnRock(wet.level, ORIGIN, config, 42));
        assertEquals(0, wet.writes);
        var boundary = world();
        boundary.writable = p -> p.getX() >= ORIGIN.getX();
        assertFalse(GensokyoTreeFeature.placeOnRock(boundary.level, ORIGIN, config, 42));
        assertEquals(0, boundary.writes);
    }

    @Test
    void decoratorProducesRepeatableTreesAcrossStoneShelvesEvenInStonyPeaks() {
        var map = map(5440, 5056, Blocks.STONE.defaultBlockState(), "gensokyo");
        var first = world();
        var second = world();
        int count = 0;
        for (int x = 340; x < 344; x++) {
            for (int z = 316; z < 320; z++) {
                var chunk = new ChunkPos(x, z);
                int actual = GensokyoWaterfallTrees.place(first.level, chunk, map);
                assertEquals(actual, GensokyoWaterfallTrees.place(second.level, chunk, map));
                count += actual;
            }
        }
        assertTrue(count >= 6, "Missing cliff trees: " + count);
        assertEquals(first.states, second.states);
    }

    @Test
    void authoredWaterfallTerrainHasPlantableShelvesAtDifferentHeights() throws Exception {
        var map = WaterfallTerrainFixture.load();
        var world = world();
        // Real authored heights and stone-surface eligibility; no fluid ticks, roads,
        // structures or other biome vegetation are simulated by this terrain fixture.
        world.terrain = map::heightAt;
        int count = 0;
        for (int x = 328; x < 352; x++) {
            for (int z = 304; z < 332; z++) {
                count += GensokyoWaterfallTrees.place(world.level, new ChunkPos(x, z), map);
            }
        }
        var roots = world.states.entrySet().stream()
                .filter(e -> e.getValue().hasProperty(RotatedPillarBlock.AXIS)
                        && e.getKey().getY() == WaterfallRocks.cliffY(map, e.getKey().getX(), e.getKey().getZ()) + 1
                        && world.state(e.getKey().below()).is(Blocks.STONE))
                .map(Map.Entry::getKey).toList();
        assertTrue(count >= 10, "Insufficient plantable authored shelves: " + count);
        assertTrue(roots.stream().anyMatch(root -> root.getY() > map.heightAt(root.getX(), root.getZ()) + 1),
                "No trees rooted on new ledges");
        assertTrue(roots.stream().map(BlockPos::getY).distinct().count() >= 5,
                "Trees should occupy multiple heights on the real gorge terrain");
        System.out.println("AUTHORED_WATERFALL_TREES=" + count + "; elevations="
                + roots.stream().map(BlockPos::getY).distinct().sorted().toList());
        checkShoulders(map);
        compareCliffGroves(map, 1L);
        compareCliffGroves(map, 20261105L);
    }

    private static void checkShoulders(GensokyoMapData map) {
        var rock = world();
        rock.terrain = map::heightAt;
        for (int cx = 332; cx < 342; cx++) {
            for (int cz = 310; cz < 316; cz++) {
                var chunk = new ChunkPos(cx, cz);
                rock.writable = p -> chunk.equals(ChunkPos.containing(p));
                WaterfallRocks.placeShoulders(rock.level, chunk, map);
            }
        }
        for (var cap : List.of(new BlockPos(5332, 742, 5005), new BlockPos(5329, 722, 5037),
                new BlockPos(5441, 744, 4969), new BlockPos(5448, 705, 4996))) {
            assertEquals(Blocks.STONE.defaultBlockState(), rock.states.get(cap), "Missing cap at " + cap);
            assertTrue(rock.state(cap.above()).isAir());
        }
        for (var p : rock.states.keySet()) {
            int x = p.getX(), z = p.getZ();
            assertTrue(x < 5346 || x > 5420, "Inside the water curtain at " + p);
            assertTrue(map.surfaceStateAt(x, z).is(Blocks.STONE));
            assertTrue(p.getY() > map.heightAt(x, z) && p.getY() <= WaterfallRocks.cliffY(map, x, z));
            assertFalse(rock.state(p.below()).isAir(), "Unsupported rock at " + p);
        }
    }

    @Test
    void rockShouldersOnlyUseClearDryWritableColumns() {
        var map = map(5312, 4992, Blocks.STONE.defaultBlockState(), "gensokyo", 731);
        var world = world();
        world.terrain = map::heightAt;
        var trunk = new BlockPos(5332, 736, 5005);
        var water = trunk.east();
        var blocked = trunk.west();
        world.states.put(trunk, Blocks.OAK_LOG.defaultBlockState());
        world.states.put(water, Blocks.WATER.defaultBlockState());
        world.writable = p -> !p.equals(blocked);
        WaterfallRocks.placeShoulders(world.level, ChunkPos.containing(trunk), map);
        assertTrue(world.state(trunk).is(Blocks.OAK_LOG));
        assertTrue(world.state(water).is(Blocks.WATER));
        for (var pos : List.of(trunk, water, blocked)) {
            assertTrue(world.state(pos.below()).isAir());
            assertTrue(world.state(pos.above()).isAir());
        }
        assertTrue(world.writes > 0);
    }

    private static void compareCliffGroves(GensokyoMapData map, long seed) {
        var before = world();
        var after = world();
        before.terrain = after.terrain = map::heightAt;
        before.seed = after.seed = seed;
        int[] original = new int[2], revised = new int[2];
        for (int x = 331; x <= 344; x++) {
            for (int z = 312; z <= 319; z++) {
                var chunk = new ChunkPos(x, z);
                int side = chunk.getMiddleBlockX() < 5400 ? 0 : 1;
                WaterfallRocks.placeShoulders(before.level, chunk, map);
                original[side] += Integer.bitCount(GensokyoWaterfallTrees.plantShelves(before.level, chunk, map));
                revised[side] += GensokyoWaterfallTrees.place(after.level, chunk, map);
            }
        }
        System.out.printf("WATERFALL_GROVES seed=%d west=%d->%d east=%d->%d%n",
                seed, original[0], revised[0], original[1], revised[1]);
        for (int side = 0; side < 2; side++)
            assertTrue(revised[side] > original[side], "No additional cliff trees on bank " + side);
    }

    @Test
    void supplementalGrovesLeavePlungePoolAndOpenRockBetweenGroups() {
        assertTrue(GensokyoWaterfallTrees.inGrove(5323, 5012));
        assertTrue(GensokyoWaterfallTrees.inGrove(5481, 5053));
        assertFalse(GensokyoWaterfallTrees.inGrove(5328, 5030));
        assertFalse(GensokyoWaterfallTrees.inGrove(5488, 5077));
        assertFalse(GensokyoWaterfallTrees.inGrove(5394, 5055));
        for (int x = 5340; x <= 5420; x++)
            for (int z = 4965; z <= 4995; z++) assertFalse(GensokyoWaterfallTrees.inGrove(x, z));
    }

    @Test
    void scopeAndSurfaceChecksLeaveOtherMapsWaterAndExistingGrassForestsAlone() {
        for (var map : List.of(
                map(5440, 5056, Blocks.STONE.defaultBlockState(), "other_map"),
                map(1000, 1000, Blocks.STONE.defaultBlockState(), "gensokyo"),
                map(5440, 5056, Blocks.WATER.defaultBlockState(), "gensokyo"),
                map(5440, 5056, Blocks.GRASS_BLOCK.defaultBlockState(), "gensokyo"))) {
            var world = world();
            assertEquals(0, GensokyoWaterfallTrees.place(world.level,
                    new ChunkPos(map.originX() >> 4, map.originZ() >> 4), map));
            assertEquals(0, world.writes);
        }
    }

    @Test
    void cliffCrownsFollowDescentAndStayConnected() {
        var config = GensokyoForestBootstrap.configuration(GensokyoTreeProfile.YOUNG_IROHA_MAPLE);
        var shelf = map(5440, 5056, Blocks.STONE.defaultBlockState(), "gensokyo");
        assertNull(GensokyoWaterfallTrees.downhill(shelf, ORIGIN.below()));
        boolean dips = false;
        for (var dir : Direction.Plane.HORIZONTAL) {
            int dx = dir.getStepX(), dz = dir.getStepZ();
            for (int seed = 0; seed < 40; seed++) {
                var tree = GensokyoTreeShape.cliff(config.settings(), new Random(seed), dx, dz, 6);
                var connected = new HashSet<GensokyoTreeShape.Point>();
                connected.add(new GensokyoTreeShape.Point(0, 0, 0));
                int farthest = 0;
                for (var voxel : tree.voxels()) {
                    var p = voxel.point();
                    assertTrue(Arrays.stream(Direction.values()).anyMatch(d ->
                            connected.contains(p.offset(d.getStepX(), d.getStepY(), d.getStepZ())))
                            || connected.contains(p));
                    connected.add(p);
                    if (voxel.log()) {
                        farthest = Math.max(farthest, p.x() * dx + p.z() * dz);
                        dips |= p.y() <= -2;
                    } else assertTrue(voxel.leafDistance() >= 1 && voxel.leafDistance() <= 6);
                }
                assertTrue(farthest >= 3);
            }
        }
        assertTrue(dips);
        var blocked = world();
        blocked.writable = p -> p.getX() < ORIGIN.getX() + 2;
        assertFalse(GensokyoTreeFeature.placeCliff(blocked.level, ORIGIN, config, 12, 1, 0, 5));
        assertEquals(0, blocked.writes);
    }

    @Test
    void poolRocksReachBedAndAvoidObstacles() {
        var pool = map(5360, 5024, Blocks.WATER.defaultBlockState(), "gensokyo", 683);
        var world = world();
        world.terrain = (x, z) -> 671;
        for (int x = 5376; x < 5408; x++)
            for (int z = 5040; z < 5072; z++)
                for (int y = 672; y <= 683; y++)
                    world.states.put(new BlockPos(x, y, z), Blocks.WATER.defaultBlockState());
        var obstacle = new BlockPos(5395, 684, 5055);
        world.states.put(obstacle, Blocks.BRICKS.defaultBlockState());
        for (int x = 336; x < 338; x++)
            for (int z = 315; z < 317; z++)
                GensokyoWaterfallTrees.placeRocks(world.level, new ChunkPos(x, z), pool);
        assertTrue(world.state(obstacle).is(Blocks.BRICKS));
        assertTrue(world.state(obstacle.below()).is(Blocks.WATER));
        for (int y = 672; y <= 687; y++) {
            var state = world.state(new BlockPos(5394, y, 5055));
            assertFalse(state.isAir() || state.is(Blocks.WATER));
        }
        assertTrue(world.state(new BlockPos(5394, 688, 5055)).hasProperty(RotatedPillarBlock.AXIS));
        assertTrue(world.state(new BlockPos(5380, 683, 5050)).is(Blocks.WATER));
    }

    private static GensokyoTreeFeatureTest.MemoryWorld world() {
        var world = new GensokyoTreeFeatureTest.MemoryWorld();
        world.soil = Blocks.STONE.defaultBlockState();
        world.maxY = 1280;
        world.terrain = (x, z) -> 709;
        return world;
    }

    private static GensokyoMapData map(int x, int z, BlockState surface, String id) {
        return map(x, z, surface, id, 709);
    }

    private static GensokyoMapData map(int x, int z, BlockState surface, String id, int height) {
        short[] heights = new short[64 * 64];
        Arrays.fill(heights, (short) height);
        return new GensokyoMapData(1, 61, Identifier.fromNamespaceAndPath("reverie_dreams", id),
                64, 64, x, z, 0, 1280, 640, 3, 0,
                new GensokyoMapData.Spawn(ORIGIN, 0, 0),
                List.of(Identifier.withDefaultNamespace("stony_peaks")), List.of(surface),
                heights, new byte[64 * 64], new short[64 * 64], List.of(), Map.of());
    }
}
