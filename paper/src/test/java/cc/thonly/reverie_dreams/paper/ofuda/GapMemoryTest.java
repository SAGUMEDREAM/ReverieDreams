package cc.thonly.reverie_dreams.paper.ofuda;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GapMemoryTest {
    @Test void fiveSlotsRecordWithoutStealingSelectionAndDeleteFallsBackInOrder() {
        var blank = GapMemory.empty();
        assertNull(blank.target());
        assertEquals(5, blank.points().size());
        var first = blank.save(4, "addon:tower/floor", -4, 1535, 9);
        assertEquals(4, first.selected());
        assertEquals("-4 1535 9", first.target().position());
        var next = first.save(2, "minecraft:overworld", 0, -64, 0).save(0, "addon:other", 8, 4, 2);
        assertEquals(4, next.selected());
        var selected = next.choose(2);
        assertEquals(2, selected.selected());
        assertEquals("minecraft:overworld", selected.target().world());
        assertSame(selected, selected.choose(3));
        var deleted = selected.delete(2);
        assertEquals(0, deleted.selected());
        assertFalse(deleted.points().get(2).enabled());
        assertEquals("0 -64 0", deleted.points().get(2).position());
        assertEquals(4, deleted.delete(0).selected());
        assertNull(deleted.delete(0).delete(4).target());
        assertNull(blank.target());
    }

    @Test void invalidAndMissingSlotsCannotRedirectOrEraseAnotherTarget() {
        var original = GapMemory.empty().save(3, "minecraft:overworld", 1, 64, 2);
        for (int invalid : new int[]{-1, 5, Integer.MAX_VALUE}) {
            assertSame(original, original.choose(invalid));
            assertSame(original, original.delete(invalid));
            assertSame(original, original.save(invalid, "other:world", 0, 0, 0));
            assertEquals(3, new GapMemory(original.points(), invalid).selected());
        }
        assertThrows(IllegalArgumentException.class, () -> new GapMemory(List.of(), 0));
        assertThrows(IllegalArgumentException.class, () -> original.save(1, "", 1, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> original.save(1, "other:world", Integer.MAX_VALUE, 0, 0));
        assertThrows(UnsupportedOperationException.class, () -> original.points().clear());
    }
}
