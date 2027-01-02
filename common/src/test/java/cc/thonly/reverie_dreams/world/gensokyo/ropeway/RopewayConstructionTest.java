package cc.thonly.reverie_dreams.world.gensokyo.ropeway;

import cc.thonly.reverie_dreams.world.gensokyo.ropeway.RopewayConstruction.Cut;
import cc.thonly.reverie_dreams.world.gensokyo.ropeway.RopewayConstruction.Mark;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.ChunkPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class RopewayConstructionTest {
    private static final UUID OWNER = new UUID(7, 6);
    private static final BlockPos START = new BlockPos(-32, 90, -4);
    private static final BlockPos END = START.east(32);
    private static final BlockPos WHEEL = START.east(16).above(3);

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static Mark south(BlockPos block) {
        return new Mark(block, Direction.SOUTH);
    }

    @Test
    void clickUsesTheAnchorAndFreezesMutablePositions() {
        var cursor = START.mutable();
        var draft = new RopewayConstruction(0, south(cursor));
        assertThrows(IllegalStateException.class, () -> draft.line(2, OWNER));
        cursor.set(END);
        draft.station(south(cursor));
        cursor.set(WHEEL);
        var line = draft.line(2, OWNER);
        assertEquals(List.of(START, END), line.checkpoints());
        assertEquals(List.of(new BlockPos(-32, 91, 0), new BlockPos(0, 91, 0)), line.nodes());
        assertNull(line.anchorError());
        assertFalse(draft.editing());
    }

    @Test
    void requoteAfterMovingTurningOrUnhookingAndWhenChangingGameMode() {
        var draft = new RopewayConstruction(0, south(START));
        draft.station(south(END));
        assertFalse(draft.canConfirm(END, false));
        draft.quoted(false);
        assertFalse(draft.canConfirm(START, false));
        assertFalse(draft.canConfirm(END, true));
        draft.station(south(END));
        assertTrue(draft.canConfirm(END, false));
        draft.station(new Mark(START, Direction.NORTH));
        assertFalse(draft.canConfirm(END, false));
        draft.quoted(true);
        draft.station(south(END.east()));
        assertFalse(draft.canConfirm(END.east(), true));
        draft.quoted(true);
        assertTrue(draft.wheel(south(WHEEL)));
        assertFalse(draft.canConfirm(END.east(), true));
        draft.quoted(true);
        assertTrue(draft.unhook(WHEEL));
        assertFalse(draft.canConfirm(END.east(), true));
        assertFalse(draft.unhook(WHEEL));
        assertTrue(draft.unhook(END.east()));
        assertFalse(draft.complete());
    }

    @Test
    void repeatedWheelClicksKeepOrderAndRespectCapacity() {
        var draft = new RopewayConstruction(2, south(START));
        for (int i = 1; i <= 8; i++) assertTrue(draft.wheel(south(START.east(i * 12))));
        assertFalse(draft.wheel(south(START.east(108))));
        draft.station(south(START.east(120)));
        draft.quoted(false);
        assertTrue(draft.wheel(south(START.east(24))));
        assertTrue(draft.canConfirm(START.east(120), false));
        assertTrue(draft.wheel(new Mark(START.east(24), Direction.NORTH)));
        assertFalse(draft.canConfirm(START.east(120), false));
        assertEquals(8, draft.wheelCount());
        var line = draft.line(3, OWNER);
        assertEquals(START.east(24), line.supports().get(1));
        assertEquals(START.east(24).north(4).above(), line.nodes().get(2));
        assertEquals(START.east(36), line.supports().get(2));
    }

    @Test
    void refittingPreservesIdAndChargesOnlyThreeMoreChains() {
        var draft = new RopewayConstruction(0, south(START));
        draft.station(south(END));
        var original = new RopewayMaterials(OWNER, false, null, draft.line(2, OWNER)).result();
        assertEquals(4, original.paidChains());
        var edit = new RopewayConstruction(2, south(END));
        assertTrue(edit.editing());
        assertTrue(edit.wheel(south(WHEEL)));
        edit.station(south(START));
        var replacement = edit.line(3, OWNER);
        assertEquals(2, replacement.id());
        assertNull(replacement.anchorError());
        var cost = new RopewayMaterials(OWNER, false, original, replacement);
        assertEquals("消耗 3 条铁链", cost.summary());
        assertEquals(7, cost.result().paidChains());
        assertTrue(cost.result().paidCar());
        assertTrue(original.line().supports().isEmpty());
    }

    @Test
    void cutExpiresAndIsBoundToOneEndAndTheQuotedLine() {
        var draft = new RopewayConstruction(2, south(START));
        draft.station(south(END));
        var line = draft.line(3, OWNER);
        var cut = new Cut(line, END, 1200);
        assertTrue(cut.matches(line, END, 1200));
        assertFalse(cut.matches(line, END, 1201));
        assertFalse(cut.matches(line, START, 1100));
        draft.wheel(south(WHEEL));
        assertFalse(cut.matches(draft.line(3, OWNER), END, 1100));
    }

    @Test
    void surveyTicketsCoverAnchorsAndAdjacentCollisionShapesOnLongDiagonals() {
        var draft = new RopewayConstruction(0, south(START));
        draft.wheel(south(START.offset(64, 12, 56)));
        draft.wheel(south(START.offset(128, 8, 40)));
        draft.station(south(START.offset(208, 0, 0)));
        var line = draft.line(2, OWNER);
        assertNull(line.anchorError());
        var path = line.path();
        var chunks = RopewayLoads.surveyChunks(line, path);
        assertTrue(chunks.size() <= 64);
        for (var anchor : line.checkpoints()) assertTrue(chunks.contains(ChunkPos.containing(anchor)));
        for (var cell : RopewaySurvey.sweep(path, 0, path.length())) {
            var box = cell.inflate(1);
            for (int x = (int) Math.floor(box.minX) >> 4; x <= (int) Math.floor(box.maxX) >> 4; x++) {
                for (int z = (int) Math.floor(box.minZ) >> 4; z <= (int) Math.floor(box.maxZ) >> 4; z++)
                    assertTrue(chunks.contains(new ChunkPos(x, z)));
            }
        }
    }
}
