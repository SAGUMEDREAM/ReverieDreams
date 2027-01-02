package cc.thonly.reverie_dreams.world.gensokyo.ropeway;

import cc.thonly.reverie_dreams.world.gensokyo.ropeway.RopewayNetwork.Installation;
import com.mojang.serialization.JsonOps;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class RopewayNetworkTest {
    private static final UUID OWNER = new UUID(4, 2);

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static RopewayLine line(int id, int z, int length) {
        var start = new BlockPos(-150, 75, z);
        var end = start.east(length);
        return new RopewayLine(id, OWNER, List.of(start, end), start.south(4).below(), end.south(4).below());
    }

    private static RopewayLine withSupport(int id, int z, BlockPos support) {
        var route = line(id, z, 32);
        var start = route.nodes().getFirst();
        return new RopewayLine(id, OWNER, List.of(start, start.east(16), start.east(32)),
                route.start(), route.end(), List.of(support));
    }

    @Test
    void naturalOxidationAndWaxingDoNotDisconnectAPlatform() {
        for (var block : List.of(Blocks.CHISELED_COPPER, Blocks.WAXED_EXPOSED_CHISELED_COPPER,
                Blocks.WEATHERED_CHISELED_COPPER, Blocks.OXIDIZED_CHISELED_COPPER)) {
            assertTrue(RopewaySurvey.isPlatform(block.defaultBlockState()));
        }
        assertFalse(RopewaySurvey.isPlatform(Blocks.COPPER_BLOCK.defaultBlockState()));
    }

    @Test
    void removalStopsDepartureAndReplacingTheGrindstoneRestoresIt() {
        var support = new BlockPos(-134, 74, 4);
        var line = withSupport(2, 0, support);
        var blocks = new HashMap<BlockPos, BlockState>();
        blocks.put(line.start(), Blocks.CHISELED_COPPER.defaultBlockState());
        blocks.put(line.end(), Blocks.OXIDIZED_CHISELED_COPPER.defaultBlockState());
        Predicate<BlockPos> station = pos -> blocks.containsKey(pos) && RopewaySurvey.isPlatform(blocks.get(pos));
        Predicate<BlockPos> installed = pos -> blocks.containsKey(pos) && RopewaySurvey.isSupport(blocks.get(pos));
        assertFalse(line.readyForDeparture(station, installed));
        blocks.put(support, Blocks.GRINDSTONE.defaultBlockState());
        assertTrue(line.readyForDeparture(station, installed));
        blocks.put(support, Blocks.AIR.defaultBlockState());
        assertFalse(line.readyForDeparture(station, installed));
        blocks.put(support, Blocks.CHISELED_COPPER.defaultBlockState());
        assertFalse(line.readyForDeparture(station, installed));
        blocks.put(support, Blocks.GRINDSTONE.defaultBlockState());
        assertTrue(line.readyForDeparture(station, installed));
        blocks.remove(line.end());
        assertFalse(line.readyForDeparture(station, installed));
    }

    @Test
    void physicalAnchorsAreExclusiveAcrossConstructionAndSavedLines() {
        var support = new BlockPos(-134, 74, 4);
        var first = withSupport(2, 0, support);
        var network = new RopewayNetwork(2, List.of());
        network.install(new Installation(first, 6, true, false));
        var conflict = new Installation(withSupport(3, 8, support), 6, true, false);
        assertThrows(IllegalArgumentException.class, () -> network.install(conflict));
        var start = first.nodes().get(1);
        var station = new RopewayLine(3, OWNER, List.of(start, start.east(32)), support, support.east(32));
        assertThrows(IllegalArgumentException.class, () -> network.install(new Installation(station, 4, true, false)));
        assertEquals(3, network.next());
        network.install(new Installation(withSupport(3, 8, support.south(8)), 6, true, false));
        network.dock(2, true);
        var data = RopewayNetwork.CODEC.encodeStart(JsonOps.INSTANCE, network).getOrThrow();
        var read = RopewayNetwork.CODEC.parse(JsonOps.INSTANCE, data).getOrThrow();
        assertEquals(List.copyOf(network.all()), List.copyOf(read.all()));
        var lines = data.getAsJsonObject().getAsJsonArray("lines");
        lines.set(1, Installation.CODEC.encodeStart(JsonOps.INSTANCE, conflict).getOrThrow());
        assertTrue(RopewayNetwork.CODEC.parse(JsonOps.INSTANCE, data).error().isPresent());
        network.remove(2);
        network.install(conflict);
        assertEquals(conflict, network.get(3));
    }

    @Test
    void savedLinesRetainPaidStockAndDirectionAndNeverRecycleAnId() {
        var network = new RopewayNetwork(2, List.of());
        network.install(new Installation(line(2, 0, 24), 3, true, false));
        network.install(new Installation(line(3, 32, 48), 0, false, false));
        network.dock(2, true);
        assertTrue(network.isDirty());
        assertThrows(UnsupportedOperationException.class, () -> network.all().clear());
        var data = RopewayNetwork.CODEC.encodeStart(JsonOps.INSTANCE, network).getOrThrow();
        var read = RopewayNetwork.CODEC.parse(JsonOps.INSTANCE, data).getOrThrow();
        assertEquals(List.copyOf(network.all()), List.copyOf(read.all()));
        assertTrue(read.get(2).atEnd());
        assertFalse(read.get(3).atEnd());
        read.remove(3);
        assertEquals(4, read.next());
        assertNull(read.get(3));
        assertThrows(IllegalStateException.class, () -> read.install(network.get(3)));
        read.install(new Installation(line(4, 32, 48), 6, true, false));
        assertEquals(5, read.next());
    }

    @Test
    void malformedSnapshotsReturnCodecErrorsWithoutOverwritingAnotherLine() {
        var entry = new Installation(line(2, 12, 16), 2, true, false);
        var original = new RopewayNetwork(4, List.of(entry));
        var data = RopewayNetwork.CODEC.encodeStart(JsonOps.INSTANCE, original).getOrThrow().getAsJsonObject();
        var duplicate = data.deepCopy();
        var lines = duplicate.getAsJsonArray("lines");
        lines.add(lines.get(0).deepCopy());
        assertTrue(RopewayNetwork.CODEC.parse(JsonOps.INSTANCE, duplicate).error().isPresent());
        lines.get(1).getAsJsonObject().getAsJsonObject("line").addProperty("id", 3);
        assertTrue(RopewayNetwork.CODEC.parse(JsonOps.INSTANCE, duplicate).error().isPresent());
        var stale = data.deepCopy();
        stale.addProperty("next", 2);
        assertTrue(RopewayNetwork.CODEC.parse(JsonOps.INSTANCE, stale).error().isPresent());
        var inflated = data.deepCopy();
        inflated.getAsJsonArray("lines").get(0).getAsJsonObject().addProperty("chains", 3);
        assertTrue(RopewayNetwork.CODEC.parse(JsonOps.INSTANCE, inflated).error().isPresent());
        assertEquals(entry, original.get(2));
    }

    @Test
    void costRoundsTheSumOfSlopingSpansOnceAndChargesForEachSupport() {
        assertEquals(1, RopewayMaterials.chains(line(2, 0, 8)));
        assertEquals(2, RopewayMaterials.chains(line(2, 0, 9)));
        var start = new BlockPos(0, 64, 0);
        var end = start.east(16).above(2);
        var slope = new RopewayLine(2, OWNER, List.of(start, start.east(8).above(), end),
                start.south(4).below(), end.south(4).below());
        assertEquals(5, RopewayMaterials.chains(slope));
    }

    @Test
    void onlyPaidMaterialsAreRecoverableWhenChangingGameModes() {
        var shortLine = line(2, 0, 16);
        var longLine = line(2, 0, 64);
        var free = new RopewayMaterials(OWNER, true, null, longLine).result();
        assertEquals(new Installation(longLine, 0, false, false), free);
        var dismantle = new RopewayMaterials(OWNER, false, free, null);
        assertNull(dismantle.result());
        assertEquals("无需补交或退还材料", dismantle.summary());
        var paid = new RopewayMaterials(OWNER, false, free, shortLine).result();
        assertEquals(new Installation(shortLine, 2, true, false), paid);
        var enlarged = new RopewayMaterials(OWNER, true, paid, longLine).result();
        assertEquals(new Installation(longLine, 2, true, false), enlarged);
        var refund = new RopewayMaterials(OWNER, false, enlarged, null);
        assertTrue(refund.summary().contains("退还 2 条铁链"));
        assertTrue(refund.summary().contains("退还 1 辆矿车"));
    }

    @Test
    void anEditChangesOnlyThePriceDifferenceAndResetsTheCarAtTheFirstStation() {
        var old = new Installation(line(2, 0, 48), 6, true, true);
        var shorter = new RopewayMaterials(OWNER, false, old, line(2, 0, 32));
        assertEquals(4, shorter.result().paidChains());
        assertFalse(shorter.result().atEnd());
        assertEquals("退还 2 条铁链", shorter.summary());
        var longer = new RopewayMaterials(OWNER, false, old, line(2, 0, 56));
        assertEquals("消耗 1 条铁链", longer.summary());
        assertThrows(IllegalArgumentException.class, () -> new RopewayMaterials(new UUID(5, 8), false, old, null));
        assertThrows(IllegalArgumentException.class, () -> new RopewayMaterials(OWNER, false, old, line(3, 0, 48)));
    }
}
