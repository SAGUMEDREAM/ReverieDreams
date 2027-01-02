package cc.thonly.reverie_dreams.entity.variant;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TenguAppearanceTest {
    @Test void newSpawnsHaveThreeFemaleOutcomesAndOneMaleOutcome() {
        int female = 0, male = 0;
        for (int roll = 0; roll < 4; roll++) {
            if (TenguAppearance.femaleSpawnRoll(roll)) female++;
            else male++;
        }
        assertEquals(3, female);
        assertEquals(1, male);
    }

    @Test void maleResidentsKeepTheirMaleSpeciesAndColourForEveryRole() {
        for (boolean crow : new boolean[]{false, true}) {
            for (int index = 0; index < 4; index++) {
                for (String role : new String[]{"", "guard", "tavern", "reporter", "shopkeeper", "resident"}) {
                    var actual = TenguAppearance.resolve(crow, false, index, role);
                    assertEquals(TenguAppearance.of(crow, false, index), actual);
                    assertFalse(actual.female());
                    assertFalse(actual.residentOutfit());
                }
            }
        }
    }

    @Test void femaleResidentsKeepUniformsAndUnmanagedFemalesKeepTheirBaseVariant() {
        for (boolean crow : new boolean[]{false, true}) {
            for (int index = 0; index < 4; index++) {
                assertEquals(TenguAppearance.of(crow, true, index), TenguAppearance.resolve(crow, true, index, ""));
                for (String role : crow ? new String[]{"tavern", "reporter", "shopkeeper", "resident"}
                        : new String[]{"guard", "resident"}) {
                    assertEquals(TenguAppearance.resident(crow, role),
                            TenguAppearance.resolve(crow, true, index, role));
                }
            }
        }
    }

    @Test void originalSixteenVariantsKeepTheirIdentityAndAnimation() {
        var ids = new HashSet<String>();
        for (boolean crow : new boolean[]{false, true}) {
            for (boolean female : new boolean[]{false, true}) {
                for (int index = 0; index < 4; index++) {
                    var appearance = TenguAppearance.of(crow, female, index);
                    String expected = (crow ? "crow_tengu_" : "white_wolf_tengu_")
                            + (female ? "female_" : "") + "0" + (index + 1);
                    assertEquals(expected, appearance.modelId().getPath());
                    assertEquals(appearance.resourceId(), appearance.animationId());
                    assertFalse(appearance.residentOutfit());
                    assertEquals(appearance, TenguAppearance.of(crow, appearance.modelId()));
                    ids.add(expected);
                }
            }
        }
        assertEquals(16, ids.size());
    }

    @Test void everySupportedResidentRoleHasAFemaleOutfitAndExistingAnimation() {
        Set<TenguAppearance> outfits = Set.of(
                TenguAppearance.resident(false, "guard"), TenguAppearance.resident(false, "resident"),
                TenguAppearance.resident(true, "tavern"), TenguAppearance.resident(true, "reporter"),
                TenguAppearance.resident(true, "shopkeeper"), TenguAppearance.resident(true, "resident"));
        assertEquals(6, outfits.size());
        for (var outfit : outfits) {
            assertTrue(outfit.female());
            assertTrue(outfit.residentOutfit());
            assertEquals(TenguAppearance.of(outfit.crow(), true, 0).resourceId(), outfit.animationId());
            assertNotEquals(outfit.resourceId(), outfit.animationId());
        }
    }

    @Test void invalidOrCrossSpeciesRolesCannotSelectAnOutfit() {
        assertNull(TenguAppearance.resident(true, ""));
        assertNull(TenguAppearance.resident(true, "../guard"));
        assertNull(TenguAppearance.resident(true, "guard"));
        assertNull(TenguAppearance.resident(false, "reporter"));
        assertNull(TenguAppearance.resident(false, "shopkeeper"));
        assertEquals(TenguAppearance.CROW_RED, TenguAppearance.of(true,
                TenguAppearance.CROW_FEMALE_REPORTER.modelId()));
    }
}
