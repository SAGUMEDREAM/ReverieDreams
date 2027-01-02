package cc.thonly.reverie_dreams.world.gensokyo.tenjo;

import cc.thonly.reverie_dreams.world.gensokyo.tenjo.TenjoDice.Guess;
import cc.thonly.reverie_dreams.world.gensokyo.tenjo.TenjoDice.Roll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TenjoDiceTest {
    @Test
    void eachOfThe216HandsMatchesAllThreeWaysToHideADie() {
        int even = 0;
        for (int a = 1; a <= 6; a++) {
            for (int b = 1; b <= 6; b++) {
                for (int c = 1; c <= 6; c++) {
                    var roll = new Roll(a, b, c);
                    int oddSums = (a + b) % 2 + (a + c) % 2 + (b + c) % 2;
                    var expected = switch (oddSums) {
                        case 0 -> Guess.EVEN;
                        case 3 -> Guess.ODD;
                        default -> Guess.UNKNOWN;
                    };
                    assertEquals(expected, roll.solution(), roll::toString);
                    if (roll.solution() == Guess.EVEN) even++;
                }
            }
        }
        assertEquals(54, even);
    }

    @Test
    void eachFaceShowsItsActualValueWithinNineCells() {
        for (int face = 1; face <= 6; face++) {
            int mask = Roll.pips(face);
            assertEquals(0, mask >>> 9);
            assertEquals(face, Integer.bitCount(mask));
            assertEquals(face % 2, (mask >> 4) & 1);
        }
        assertThrows(IllegalArgumentException.class, () -> Roll.pips(0));
        assertThrows(IllegalArgumentException.class, () -> Roll.pips(7));
    }
}
