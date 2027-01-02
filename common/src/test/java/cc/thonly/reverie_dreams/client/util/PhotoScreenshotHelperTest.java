package cc.thonly.reverie_dreams.client.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class PhotoScreenshotHelperTest {
    @Test
    void everyAngleChangesTheFramingBeforeResampling() {
        int size = 1080;
        int previous = PhotoScreenshotHelper.cropSize(size, 30);
        assertTrue(previous > 0);
        assertEquals(previous, PhotoScreenshotHelper.cropSize(size, 0));
        for (int angle = 31; angle <= 110; angle++) {
            int current = PhotoScreenshotHelper.cropSize(size, angle);
            assertTrue(current > previous, "angle " + angle);
            previous = current;
        }
        assertEquals(size, previous);
        assertEquals(size, PhotoScreenshotHelper.cropSize(size, 111));
        assertEquals(1, PhotoScreenshotHelper.cropSize(1, 30));
    }
}
