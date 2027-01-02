package cc.thonly.reverie_dreams.world.gensokyo.data;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

class GensokyoMapLayerTest {
    @Test void mixedWidthsAndSignedExtremesRoundTrip() {
        short[] values = new short[64 * 32];
        values[0] = Short.MIN_VALUE;
        values[1] = Short.MAX_VALUE;
        values[16] = -125;
        values[17] = 130;
        values[32] = 256;
        values[63] = -1;
        values[values.length - 1] = -1;
        var raw = GensokyoMapLayer.raw(64, values);
        var packed = raw.compact();
        assertNotSame(raw, packed);
        assertSame(packed, packed.compact());
        assertArrayEquals(values, packed.shorts());
        values[0] = 0;
        assertEquals(Short.MIN_VALUE, packed.get(0, 0));
    }

    @Test void unsignedBiomesAndUniformTiles() {
        byte[] values = new byte[32 * 32];
        values[31] = (byte) 255;
        var packed = GensokyoMapLayer.raw(32, values).compact();
        assertEquals(255, packed.get(31, 0));
        assertEquals(0, packed.get(31, 16));
        assertArrayEquals(values, packed.octets());
        assertNotSame(values, packed.octets());
    }

    @Test void skipPartialTilesAndUnprofitableLayers() {
        var partial = GensokyoMapLayer.raw(17, new short[17 * 16]);
        assertSame(partial, partial.compact());
        var partialDepth = GensokyoMapLayer.raw(16, new short[16 * 17]);
        assertSame(partialDepth, partialDepth.compact());
        byte[] values = new byte[256];
        values[5] = 3;
        var dense = GensokyoMapLayer.raw(16, values);
        assertSame(dense, dense.compact());
    }
}
