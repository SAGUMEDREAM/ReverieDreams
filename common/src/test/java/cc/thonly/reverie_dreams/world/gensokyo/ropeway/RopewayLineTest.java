package cc.thonly.reverie_dreams.world.gensokyo.ropeway;

import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class RopewayLineTest {
    private static final UUID OWNER = new UUID(12, 34);
    private static final BlockPos FIRST = new BlockPos(0, 70, 0);
    private static final BlockPos LAST = new BlockPos(48, 70, 0);
    private static final BlockPos START = FIRST.south(4).below();
    private static final BlockPos END = LAST.north(4).below();

    @Test
    void copperBlocksMayBeOnEitherSideButNeverInFrontOfTheCar() {
        var nodes = List.of(FIRST, LAST);
        assertEquals(FIRST, RopewayLine.dock(START, Direction.NORTH));
        assertEquals(LAST, RopewayLine.dock(END, Direction.SOUTH));
        assertThrows(IllegalArgumentException.class, () -> RopewayLine.dock(START, Direction.UP));
        assertNull(RopewaySurvey.stations(nodes, START, END));
        assertNull(RopewaySurvey.stations(nodes, START, LAST.south(4).below()));
        assertNotNull(RopewaySurvey.stations(nodes, START, LAST.west(4).below()));
        assertNotNull(RopewaySurvey.stations(nodes, START.above(), END));
        assertNotNull(RopewaySurvey.stations(nodes, START.north(), END));
        assertNotNull(RopewaySurvey.stations(nodes, START.east(), END));
    }

    @Test
    void codecValidatesIdentityGeometryAndCopperAnchorsWithoutAliasingMutablePositions() {
        var mutable = new BlockPos.MutableBlockPos(0, 70, 0);
        var nodes = new ArrayList<BlockPos>(List.of(mutable, LAST));
        var line = new RopewayLine(2, OWNER, nodes, START, END);
        mutable.set(2, 3, 4);
        nodes.clear();
        assertEquals(List.of(FIRST, LAST), line.nodes());
        assertThrows(UnsupportedOperationException.class, () -> line.nodes().clear());
        assertEquals(START, line.button(false));
        assertEquals(END, line.button(true));
        var data = RopewayLine.CODEC.encodeStart(JsonOps.INSTANCE, line).getOrThrow().getAsJsonObject();
        assertEquals(line, RopewayLine.CODEC.parse(JsonOps.INSTANCE, data).getOrThrow());
        var invalid = data.deepCopy();
        invalid.addProperty("id", 1);
        assertTrue(RopewayLine.CODEC.parse(JsonOps.INSTANCE, invalid).error().isPresent());
        invalid = data.deepCopy();
        invalid.add("start", data.get("end"));
        assertTrue(RopewayLine.CODEC.parse(JsonOps.INSTANCE, invalid).error().isPresent());
        invalid = data.deepCopy();
        invalid.getAsJsonArray("nodes").set(0, BlockPos.CODEC.encodeStart(JsonOps.INSTANCE, LAST).getOrThrow());
        assertTrue(RopewayLine.CODEC.parse(JsonOps.INSTANCE, invalid).error().isPresent());
    }

    @Test
    void supportsFollowIntermediateNodesAndRemainOptionalForOlderSaves() {
        var nodes = List.of(FIRST, FIRST.east(16), FIRST.east(32), LAST);
        var first = nodes.get(1).south(4).below();
        var second = nodes.get(2).north(4).below();
        var mutable = first.mutable();
        var supports = new ArrayList<BlockPos>(List.of(mutable, second));
        var line = new RopewayLine(2, OWNER, nodes, START, END, supports);
        mutable.set(0, 0, 0);
        supports.clear();
        assertEquals(List.of(first, second), line.supports());
        assertThrows(UnsupportedOperationException.class, () -> line.supports().clear());
        assertEquals(List.of(START, first, second, END), line.checkpoints());
        var data = RopewayLine.CODEC.encodeStart(JsonOps.INSTANCE, line).getOrThrow().getAsJsonObject();
        assertEquals(line, RopewayLine.CODEC.parse(JsonOps.INSTANCE, data).getOrThrow());
        var partial = data.deepCopy();
        partial.getAsJsonArray("supports").remove(1);
        assertTrue(RopewayLine.CODEC.parse(JsonOps.INSTANCE, partial).error().isPresent());
        var invalid = data.deepCopy();
        invalid.addProperty("supports", "bad data");
        assertTrue(RopewayLine.CODEC.parse(JsonOps.INSTANCE, invalid).error().isPresent());

        data.remove("supports");
        var legacy = RopewayLine.CODEC.parse(JsonOps.INSTANCE, data).getOrThrow();
        assertEquals(new RopewayLine(2, OWNER, nodes, START, END), legacy);
        assertEquals(List.of(START, END), legacy.checkpoints());
        assertTrue(legacy.readyForDeparture(p -> true, p -> false));
        assertFalse(RopewayLine.CODEC.encodeStart(JsonOps.INSTANCE, legacy).getOrThrow().getAsJsonObject().has("supports"));
    }

    @Test
    void eachTurnRequiresItsOwnCorrectlyPositionedAnchor() {
        var nodes = List.of(FIRST, FIRST.east(16), FIRST.east(24), LAST);
        var first = nodes.get(1).north(4).below();
        var second = nodes.get(2).south(4).below();
        assertNull(RopewaySurvey.stations(nodes, START, END, List.of(first, second)));
        assertNotNull(RopewaySurvey.stations(nodes, START, END, List.of(second, first)));
        assertNotNull(RopewaySurvey.stations(nodes, START, END, List.of(first.above(), second)));
        assertNotNull(RopewaySurvey.stations(nodes, START, END, List.of(first.east(), second)));
        assertNotNull(RopewaySurvey.stations(nodes, START, END, List.of(first, END)));
        // Both turns are exactly four blocks from the middle, facing in opposite directions.
        var shared = FIRST.east(20).below();
        assertNotNull(RopewaySurvey.stations(nodes, START, END, List.of(shared, shared)));
        assertNull(RopewaySurvey.stations(nodes, START, END, List.of(first, shared)));
    }

    @Test
    void rawLimitsRejectInvalidSpansBeforeAnySampling() {
        assertNull(RopewaySurvey.geometry(List.of(FIRST, FIRST.east(8).above(4))));
        assertNull(RopewaySurvey.geometry(List.of(FIRST, FIRST.east(96), FIRST.east(192), FIRST.east(256))));
        assertNotNull(RopewaySurvey.geometry(List.of(FIRST, FIRST.east(96), FIRST.east(192), FIRST.east(257))));
        assertNotNull(RopewaySurvey.geometry(List.of(FIRST, FIRST.east(96).above())));
        assertNotNull(RopewaySurvey.geometry(List.of(FIRST, FIRST.east(8).above(5))));
        assertNotNull(RopewaySurvey.geometry(List.of(FIRST, FIRST.east(7))));
        assertNotNull(RopewaySurvey.geometry(List.of(FIRST, LAST, LAST.north(20))));
        assertNotNull(RopewaySurvey.geometry(List.of(FIRST, LAST, FIRST)));
        assertNotNull(RopewaySurvey.geometry(List.of(FIRST, new BlockPos(Integer.MIN_VALUE, 70, 0))));
        assertNotNull(RopewaySurvey.geometry(List.of(FIRST)));
        var max = new ArrayList<BlockPos>();
        for (int i = 0; i < 10; i++) max.add(FIRST.east(i * 8));
        assertNull(RopewaySurvey.geometry(max));
        max.add(FIRST.east(80));
        assertNotNull(RopewaySurvey.geometry(max));
        assertThrows(IllegalArgumentException.class, () -> RopewayPath.custom(max));
    }

    @Test
    void curvesPassThroughTheSelectedAnchorsAndSlowDownOnBothApproaches() {
        var nodes = List.of(FIRST, FIRST.east(32).above(4), LAST.south(16).above(6), LAST.south(48).above(4));
        var path = RopewayPath.custom(nodes);
        assertEquals(2, path.towerCount());
        assertEquals(4, RopewayPath.of(0).towerCount());
        assertEquals(Vec3.atBottomCenterOf(FIRST), path.floor(0));
        assertEquals(Vec3.atBottomCenterOf(nodes.getLast()), path.floor(path.length()));
        for (int i = 0; i < path.towerCount(); i++) {
            double s = path.towerDistance(i);
            assertEquals(Vec3.atBottomCenterOf(nodes.get(i + 1)), path.floor(s));
            assertTrue(path.speed(s) < path.speed(s - 8));
            assertTrue(path.speed(s) < path.speed(s + 8));
        }
        for (double s = 0; s < path.length(); s += .25) {
            assertTrue(Math.abs(Mth.wrapDegrees(path.yaw(s + .25) - path.yaw(s))) < 6);
            assertTrue(path.floor(s).distanceTo(path.floor(s + .25)) <= .25001);
        }
        for (boolean reverse : new boolean[]{false, true}) {
            var motion = new RopewayMotion(path, reverse);
            int ticks = 0;
            while (motion.remaining() > 0 && ticks++ < 1200) {
                double travel = motion.step(motion.remaining());
                assertTrue(travel > 0 && travel <= path.speed(motion.distance()));
                motion.advance(travel);
                assertTrue(travel <= path.speed(motion.distance()) + .0001);
            }
            assertEquals(0, motion.remaining(), 0);
        }
    }

    @Test
    void fullCabinEnvelopeDetectsCrossingsAndAllowsHighOverpasses() {
        var line = new RopewayLine(2, OWNER, List.of(FIRST, LAST), START, END);
        var path = line.path();
        assertEquals(0, path.towerCount());
        assertTrue(path.floor(path.length() / 2).y < FIRST.getY() - .5);
        var cells = RopewaySurvey.sweep(path, 0, path.length());
        var a = FIRST.east(24).north(24);
        var b = a.south(48);
        assertNull(RopewaySurvey.crossing(cells, line, List.of(RopewayPath.of(0), RopewayPath.of(1))));
        assertNotNull(RopewaySurvey.crossing(cells, line, List.of(RopewayPath.custom(List.of(a, b)))));
        assertNotNull(RopewaySurvey.crossing(cells, line, List.of(RopewayPath.custom(List.of(a.above(5), b.above(5))))));
        assertNull(RopewaySurvey.crossing(cells, line, List.of(RopewayPath.custom(List.of(a.above(6), b.above(6))))));
        assertNotNull(RopewaySurvey.crossing(cells, line, List.of(RopewayPath.custom(List.of(FIRST.south(4), LAST.south(4))))));
    }

    @Test
    void aClearTrackMustStillLeaveHeadroomOnOtherPlatforms() {
        var crossing = RopewayPath.custom(List.of(FIRST.above(2), LAST.above(2)));
        var boxes = RopewaySurvey.sweep(crossing, 0, crossing.length());
        assertTrue(RopewaySurvey.intrudes(boxes, FIRST.east(24).above()));
        assertFalse(RopewaySurvey.intrudes(boxes, FIRST.east(24).below()));
    }

    @Test
    void parallelTracksMustAlsoClearTheOtherLanesPhysicalSupports() {
        var first = FIRST.south(4).above();
        var last = LAST.south(4).above();
        var nodes = List.of(first, first.east(24), last);
        var start = first.south(4).below();
        var end = last.south(4).below();
        var blocked = new RopewayLine(3, OWNER, nodes, start, end, List.of(FIRST.east(24)));
        var clear = new RopewayLine(3, OWNER, nodes, start, end, List.of(start.east(24)));
        assertNull(blocked.anchorError());
        assertNull(clear.anchorError());
        var path = blocked.path();
        var cells = RopewaySurvey.sweep(path, 0, path.length());
        var existing = List.of(RopewayPath.custom(List.of(FIRST, LAST)));
        assertNotNull(RopewaySurvey.crossing(cells, blocked, existing));
        assertNull(RopewaySurvey.crossing(cells, clear, existing));
    }

    @Test
    void supportsAndStationsLeaveBothBlocksOfAnExistingExitClear() {
        var support = FIRST.east(24).north(4).below();
        var line = new RopewayLine(3, OWNER, List.of(FIRST, FIRST.east(24), LAST), START, END, List.of(support));
        var path = line.path();
        var cells = RopewaySurvey.sweep(path, 0, path.length());
        for (var exit : List.of(support, support.below(), START, END.above(2))) {
            assertFalse(RopewaySurvey.intrudes(cells, exit));
            assertNotNull(RopewaySurvey.crossing(cells, line, List.of(), List.of(exit)));
        }
        assertNull(RopewaySurvey.crossing(cells, line, List.of(), List.of(support.below(2), START.above(3))));
    }

    @Test
    void diagonalApproachesMustClearBothStandingAreas() {
        var last = FIRST.east(24).south(24);
        var nodes = List.of(FIRST, last);
        var path = RopewayPath.custom(nodes);
        var boxes = RopewaySurvey.sweep(path, 0, path.length());
        var clear = new RopewayLine(2, OWNER, nodes, FIRST.north(4).below(), last.south(4).below());
        var blocked = new RopewayLine(2, OWNER, nodes, FIRST.south(4).below(), last.north(4).below());
        assertNull(RopewaySurvey.stations(nodes, clear.start(), clear.end()));
        assertNull(RopewaySurvey.crossing(boxes, clear, List.of()));
        assertNotNull(RopewaySurvey.crossing(boxes, blocked, List.of()));
    }

    @Test
    void returningToAnEarlierSpanIsRejectedEvenWithIndividuallyGentleBends() {
        var nodes = List.of(FIRST, LAST, LAST.south(16).east(16), LAST.south(32).east(16),
                LAST.south(48), FIRST.south(48), FIRST.south(32).west(16),
                FIRST.south(16).west(16), FIRST.east(8).north(8));
        var line = new RopewayLine(3, OWNER, nodes, START, nodes.getLast().east(4).below());
        assertNull(RopewaySurvey.stations(nodes, line.start(), line.end()));
        var path = line.path();
        assertNotNull(RopewaySurvey.crossing(RopewaySurvey.sweep(path, 0, path.length()), line, List.of()));
    }
}
