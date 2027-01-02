package cc.thonly.reverie_dreams.server.dialog.video;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.Objects;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BundledBadAppleTest {
    @Test
    void allFramesArePresentAndIndependent() throws IOException {
        var movie = BundledBadApple.load();
        assertEquals(4381, movie.size());
        var row = Pattern.compile("(?:§[087f]■■){32}");
        for (var frame : movie) {
            assertEquals(32, frame.size());
            for (var line : frame) assertTrue(row.matcher(line).matches());
        }
        var frame = movie.getFirst();
        frame.clear();
        assertEquals(32, movie.getFirst().size());
        assertThrows(IndexOutOfBoundsException.class, () -> movie.get(movie.size()));
    }

    @Test
    void damagedOrTruncatedDataIsRejected() throws IOException {
        try (var in = Objects.requireNonNull(getClass().getResourceAsStream(BadAppleVideo.RESOURCE))) {
            var bytes = in.readAllBytes();
            var shortFile = Arrays.copyOf(bytes, 64);
            assertThrows(IOException.class, () -> BadAppleVideo.read(new ByteArrayInputStream(shortFile)));
            bytes[8] ^= 1;
            assertThrows(IOException.class, () -> BadAppleVideo.read(new ByteArrayInputStream(bytes)));
        }
    }
}
