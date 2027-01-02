package cc.thonly.reverie_dreams.fabric.datagen;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BuildingInteriorsTest {
    @Test void roofedColumnsExcludeYardsAndExteriorAtBothHeightBounds() {
        var building = new BuildingInteriors(5, 8, 3);
        building.occupy(2, 1, 1);
        building.occupy(2, 6, 1);
        building.occupy(3, 1, 1);
        var roofed = building.roofed();
        assertEquals(4, roofed.cardinality());
        assertTrue(roofed.get(5 * 15 + 7));
        assertFalse(roofed.get(5 * 15 + 8));
        assertFalse(roofed.get(7));
        assertFalse(roofed.get(6 * 15 + 7));
    }

    @Test void onlySealedSmallCompartmentsProtectFloorSpawnSites() {
        var closed = room(6, false).sealedPockets();
        assertEquals(16, closed.cardinality());
        assertTrue(closed.get(36 + 7));
        assertFalse(closed.get(72 + 7));
        assertTrue(room(6, true).sealedPockets().isEmpty());
        assertTrue(room(16, false).sealedPockets().isEmpty());
    }

    private static BuildingInteriors room(int size, boolean opening) {
        var volume = new BuildingInteriors(size, size, size);
        for (int x = 0; x < size; x++) for (int y = 0; y < size; y++) for (int z = 0; z < size; z++) {
            if (opening && x == 0 && y == 1 && z == 1) continue;
            if (x == 0 || y == 0 || z == 0 || x == size - 1 || y == size - 1 || z == size - 1)
                volume.occupy(x, y, z);
        }
        return volume;
    }
}
