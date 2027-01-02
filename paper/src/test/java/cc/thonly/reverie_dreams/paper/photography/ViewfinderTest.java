package cc.thonly.reverie_dreams.paper.photography;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class ViewfinderTest {
    private static final int CENTER = 64 * 128 + 64;
    private static Viewfinder lens(float yaw, float pitch, int fov) {
        return new Viewfinder(-1.5, -9.5, -2.5, yaw, pitch, fov, List.of(), (byte) 42);
    }

    @Test void mainClientIntegerCropAndLimit() {
        assertEquals(128, Viewfinder.cropSize(30));
        assertEquals(128, Viewfinder.cropSize(75));
        assertEquals(68, Viewfinder.cropSize(110));
        assertEquals(68, Viewfinder.cropSize(170));
        Viewfinder.Scene pole = (x, y, z, axis, step) -> z == 4 && x == -2 ? 226 : 0;
        int wide = 0, narrow = 0;
        var normal = lens(0, 0, 75);
        var zoom = lens(0, 0, 110);
        for (int col = 0; col < 128; col++) {
            if (normal.pixel(pole, 128 * 64 + col) == (byte) 226) wide++;
            if (zoom.pixel(pole, 128 * 64 + col) == (byte) 226) narrow++;
        }
        assertTrue(wide > 0 && narrow > wide * 1.5);
    }

    @Test void playerDirectionsAndNegativeCoordinates() {
        Viewfinder.Scene face = (x, y, z, axis, step) -> 10 * (axis + 1) + step;
        assertEquals(31, lens(0, 0, 75).pixel(face, CENTER));
        assertEquals(9, lens(90, 0, 75).pixel(face, CENTER));
        assertEquals(29, lens(180, 0, 75).pixel(face, CENTER));
        assertEquals(11, lens(-90, 0, 75).pixel(face, CENTER));
        assertEquals(19, lens(0, 90, 75).pixel(face, CENTER));
        assertEquals(21, lens(0, -90, 75).pixel(face, CENTER));
        assertEquals(176, Byte.toUnsignedInt(lens(0, 0, 75).pixel((x, y, z, a, d) -> {
            assertEquals(-2, x);
            assertEquals(-10, y);
            assertEquals(-2, z);
            return 176;
        }, CENTER)));
    }

    @Test void pictureHasCorrectHandednessAndOcclusion() {
        var body = new Viewfinder.Subject(-.5, -.5, 5, .5, .5, 6, (byte) 37);
        var lens = new Viewfinder(0.5, 1.5, .5, 0, 0, 75, List.of(body), (byte) 42);
        Viewfinder.Scene wall = (x, y, z, axis, step) -> z == 3 ? x > 0 ? 1 : x < 0 ? 2 : 3 : 0;
        assertEquals(1, lens.pixel(wall, CENTER - 60));
        assertEquals(2, lens.pixel(wall, CENTER + 60));
        assertEquals(3, lens.pixel(wall, CENTER));
        assertEquals(37, lens.pixel((x, y, z, a, d) -> z == 10 ? 31 : 0, CENTER));
        assertEquals(42, lens.pixel((x, y, z, a, d) -> -1, CENTER));
        assertEquals(42, lens.pixel((x, y, z, a, d) -> z > 64 ? 12 : 0, 0));
    }
}
