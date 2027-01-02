package cc.thonly.reverie_dreams.world.gensokyo.tenjo;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class TenjoHouseTest {
    @BeforeAll static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test void threeDaysBetweenOpeningsAndNoOverlap() {
        var order = new TenjoHouse[]{TenjoHouse.SOUTH, TenjoHouse.WEST, TenjoHouse.NORTH};
        for (int i = -3; i < 6; i++) {
            long start = i * 72000L + 12000;
            var current = order[Math.floorMod(i, 3)];
            assertNull(TenjoHouse.activeAt(start - 1));
            assertEquals(1, TenjoHouse.waitAt(start - 1));
            assertSame(current, TenjoHouse.nextAt(start - 1));
            assertSame(current, TenjoHouse.activeAt(start));
            assertSame(current, TenjoHouse.activeAt(start + 5999));
            assertEquals(0, TenjoHouse.waitAt(start + 4000));
            assertNull(TenjoHouse.activeAt(start + 6000));
            assertEquals(66000, TenjoHouse.waitAt(start + 6000));
            assertSame(order[Math.floorMod(i + 1, 3)], TenjoHouse.nextAt(start + 6000));
            assertNull(TenjoHouse.activeAt(start + 24000));
            assertNull(TenjoHouse.activeAt(start + 48000));
        }
    }
}
