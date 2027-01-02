package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.gensokyo.ropeway.RopewayPath;
import cc.thonly.reverie_dreams.world.gensokyo.ropeway.RopewayStations;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.GrindstoneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The fixed plan can be inspected before choosing a seed or starting a client. */
class RopewayWorksTest {
    private static CavePlan plan;

    @BeforeAll static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        plan = RopewayWorks.plan();
    }

    @Test void boardingPointsAndCounterHaveSolidLandings() {
        for (boolean upper : new boolean[]{true, false}) {
            assertTrue(at(RopewayStations.button(upper)).is(Blocks.WAXED_CHISELED_COPPER));
            for (int lane = 0; lane <= 1; lane++) {
                BlockPos feet = RopewayStations.exit(upper, lane);
                for (int x = -1; x <= 1; x++) {
                    for (int z = -1; z <= 1; z++) stand(feet.offset(x, 0, z));
                }
            }
        }
        assertTrue(at(RopewayStations.STALL).is(Blocks.WAXED_CUT_COPPER));
        stand(RopewayStations.STALL.south());
        stand(RopewayStations.STALL.north());
        stand(new BlockPos(5608, 818, 4850));
    }

    @Test void engineHouseFittingOnlyAppliesAtTheOriginalUpperStation() {
        var map = GensokyoChunkGenerator.DEFAULT_MAP;
        var id = Identifier.parse("reverie_dreams:moriya_cable_station");
        var template = Identifier.parse("reverie_dreams:gensokyo/moriya_cable_station");
        var origin = new BlockPos(5620, 817, 4845);
        var original = new GensokyoMapData.Anchor(id, "template", template, null, origin, "CLOCKWISE_180", "NONE", 1, 1);
        assertTrue(RopewayEngineHouse.applies(map, original));
        assertFalse(RopewayEngineHouse.applies(Identifier.parse("test:other"), original));
        assertFalse(RopewayEngineHouse.applies(map, new GensokyoMapData.Anchor(
                id, "template", template, null, origin.east(), "CLOCKWISE_180", "NONE", 1, 1)));
        assertFalse(RopewayEngineHouse.applies(map, new GensokyoMapData.Anchor(
                id, "template", template, null, origin, "NONE", "NONE", 1, 1)));
    }

    @Test void oldCabinIsRemovedWithoutCuttingTheDriveShaftOrFloor() {
        var wheel = Blocks.GRINDSTONE.defaultBlockState().setValue(GrindstoneBlock.FACE, AttachFace.FLOOR)
                .setValue(GrindstoneBlock.FACING, Direction.WEST);
        var fence = Blocks.SPRUCE_FENCE.defaultBlockState();
        var trapdoor = Blocks.SPRUCE_TRAPDOOR.defaultBlockState();
        var stone = Blocks.STONE_BRICKS.defaultBlockState();
        for (int x = 5612; x <= 5614; x++) {
            assertTrue(RopewayEngineHouse.fit(new BlockPos(x, 819, 4833), trapdoor).isAir());
            for (int z = 4834; z <= 4836; z++) {
                assertEquals(stone, RopewayEngineHouse.fit(new BlockPos(x, 817, z), stone));
                assertTrue(RopewayEngineHouse.fit(new BlockPos(x, 818, z), trapdoor).isAir());
                var roof = z == 4835 ? Blocks.SPRUCE_SLAB : Blocks.SPRUCE_STAIRS;
                assertTrue(RopewayEngineHouse.fit(new BlockPos(x, 822, z), roof.defaultBlockState()).isAir());
                assertEquals(stone, RopewayEngineHouse.fit(new BlockPos(x, 822, z), stone));
                assertEquals(fence, RopewayEngineHouse.fit(new BlockPos(x, 823, z), fence));
                if (x == 5613 || z == 4835) continue;
                for (int y = 820; y <= 821; y++)
                    assertTrue(RopewayEngineHouse.fit(new BlockPos(x, y, z), fence).isAir());
                var fitted = RopewayEngineHouse.fit(new BlockPos(x, 823, z), wheel);
                assertEquals(z == 4834 ? wheel.setValue(GrindstoneBlock.FACE, AttachFace.CEILING)
                        : Blocks.AIR.defaultBlockState(), fitted);
            }
        }
    }

    @Test void refitRechecksAllCellsBeforeWritingAndRollsBackFailedWrites() {
        var first = new BlockPos(5612, 822, 4834);
        var last = new BlockPos(5612, 821, 4834);
        var roof = Blocks.SPRUCE_STAIRS.defaultBlockState();
        var post = Blocks.SPRUCE_FENCE.defaultBlockState();
        var air = Blocks.AIR.defaultBlockState();
        var original = Map.of(first, roof, last, post);
        var cells = new HashMap<>(original);
        var refit = new RopewayRefit(List.of(new RopewayRefit.Edit(first, roof, air),
                new RopewayRefit.Edit(last, post, air)), null);
        cells.put(last, Blocks.CHEST.defaultBlockState());
        assertThrows(RopewayRefit.WriteFailure.class, () -> refit.apply(cells::get, (pos, state) -> {
            throw new AssertionError("modified station must not be touched");
        }));
        cells.put(last, post);
        assertThrows(RopewayRefit.WriteFailure.class, () -> refit.apply(cells::get, (pos, state) -> {
            cells.put(pos, state);
            return !pos.equals(last) || !state.isAir();
        }));
        assertEquals(original, cells);
        var failure = assertThrows(RopewayRefit.WriteFailure.class, () -> refit.apply(cells::get, (pos, state) -> {
            if (pos.equals(last)) throw new IllegalStateException("blocked write");
            if (!state.isAir()) return false;
            cells.put(pos, state);
            return true;
        }));
        assertEquals(1, failure.getCause().getSuppressed().length);
        assertTrue(failure.getMessage().contains("未能恢复"));
    }

    @Test void noConstructionInsideTheFourAuthoredBuildings() {
        untouched(5573, 813, 4793, 5629, 840, 4823);
        untouched(5605, 817, 4831, 5620, 833, 4845);
        untouched(6776, 664, 5142, 6786, 688, 5168);
        untouched(6490, 616, 5150, 6796, 673, 5160);
        assertNull(plan.at(6419, 680, 5101));
        assertNull(plan.at(5625, 822, 4864));
        assertNull(plan.at(5571, 813, 4809));
    }

    @Test void risersHaveThreeMatchingStairsAndHeadroom() {
        for (int offset = -1; offset <= 1; offset++) {
            for (int i = 0; i < 3; i++) {
                int stairX = 6412 + 2 * i;
                step(stairX, 683 - i, 5101 + offset, Direction.WEST);
                stand(new BlockPos(stairX + 1, 683 - i, 5101 + offset));
                stand(new BlockPos(stairX - 1, 684 - i, 5101 + offset));
            }
            step(5622 + offset, 818, 4839, Direction.SOUTH);
            for (int i = 0; i < 4; i++) step(5622 + offset, 819 + i, 4852 + i * 3, Direction.SOUTH);
            step(5597, 814, 4827 + offset, Direction.EAST);
            step(5601, 815, 4827 + offset, Direction.EAST);
            step(5605, 816, 4828 + offset, Direction.EAST);
            step(5610, 817, 4829 + offset, Direction.EAST);
        }
    }

    @Test void allFiveMarkersBelongToOverheadSupports() {
        assertEquals(5, RopewayWorks.checkpoints().size());
        for (BlockPos marker : RopewayWorks.checkpoints()) {
            assertTrue(RopewayWorks.reserves(marker));
            assertTrue(at(marker).is(Blocks.WAXED_CHISELED_COPPER));
            var cap = at(marker.above());
            assertTrue(cap.is(Blocks.DEEPSLATE_TILE_SLAB) || cap.is(Blocks.WAXED_CUT_COPPER_SLAB));
            assertNull(plan.at(marker.getX(), marker.getY() - 1, marker.getZ()));
        }
        assertFalse(RopewayWorks.reserves(new BlockPos(5319, 763, 4780)));
    }

    @Test void bothCabinsClearTheFixedStructuresIncludingTheUphillTurn() {
        for (int lane = 0; lane <= 1; lane++) {
            RopewayPath path = RopewayPath.of(lane);
            for (double s = 0; s <= path.length() + .2; s += .2) {
                // Exercise the same conservative envelope used by a full-speed server tick.
                AABB box = path.sweep(s, s + path.speed(s));
                for (int x = (int) box.minX; x <= (int) box.maxX; x++) {
                    for (int z = (int) box.minZ; z <= (int) box.maxZ; z++) {
                        for (int y = (int) box.minY - 1; y <= (int) box.maxY; y++) {
                            BlockState state = plan.at(x, y, z);
                            if (state == null || state.isAir()) continue;
                            var pos = new BlockPos(x, y, z);
                            for (var shape : state.getCollisionShape(EmptyBlockGetter.INSTANCE, pos).toAabbs()) {
                                assertFalse(box.intersects(shape.move(x, y, z)), () -> pos + " inside " + box);
                            }
                        }
                    }
                }
            }
        }
    }

    private static void untouched(int x0, int y0, int z0, int x1, int y1, int z1) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                for (int y = y0; y <= y1; y++) assertNull(plan.at(x, y, z));
            }
        }
    }

    private static void step(int x, int y, int z, Direction direction) {
        BlockPos pos = new BlockPos(x, y, z);
        assertTrue(at(pos).is(Blocks.POLISHED_ANDESITE_STAIRS));
        assertEquals(direction, at(pos).getValue(BlockStateProperties.HORIZONTAL_FACING));
        assertTrue(at(pos.below()).is(Blocks.STONE_BRICKS));
        assertTrue(at(pos.above()).isAir());
        assertTrue(at(pos.above(2)).isAir());
    }

    private static void stand(BlockPos feet) {
        assertTrue(at(feet.below()).isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, feet.below()), feet.toString());
        assertTrue(at(feet).isAir(), feet.toString());
        assertTrue(at(feet.above()).isAir(), feet.toString());
    }

    private static BlockState at(BlockPos pos) {
        BlockState state = plan.at(pos.getX(), pos.getY(), pos.getZ());
        assertNotNull(state, pos.toString());
        return state;
    }
}
