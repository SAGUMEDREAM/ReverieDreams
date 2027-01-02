package cc.thonly.reverie_dreams.server.dialog.video;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;

class BadAppleVideoTest {
    @Test
    void matchesEveryOriginalPixelAndDialogGlyph() throws Exception {
        var video = BadAppleVideo.load();
        assertEquals(4381, video.size());
        var digest = MessageDigest.getInstance("SHA-256");
        for (var frame : video) {
            assertEquals(32, frame.size());
            for (String row : frame) {
                assertEquals(128, row.length());
                for (int i = 0; i < row.length(); i += 4) {
                    if (row.charAt(i) != '§' || !row.startsWith("■■", i + 2)) fail("Invalid dialog glyph");
                    digest.update((byte) "087f".indexOf(row.charAt(i + 1)));
                }
            }
        }
        // Original JSON in frame/row/column order, one byte per palette index.
        assertEquals("958b41f8b2267ae7c239dc01a55e6ade0a369a6905dae25f4283ad79f212123f",
                HexFormat.of().formatHex(digest.digest()));
        var cursor = video.listIterator(video.size());
        assertEquals(video.getLast(), cursor.previous());
        assertEquals(video.getLast(), cursor.next());
        assertThrows(IndexOutOfBoundsException.class, () -> video.get(video.size()));
    }

    @Test
    void rejectsTruncationAndCorruption() throws Exception {
        try (var stream = BadAppleVideo.class.getResourceAsStream(BadAppleVideo.RESOURCE)) {
            assertNotNull(stream);
            byte[] bytes = stream.readAllBytes();
            assertThrows(IOException.class, () -> BadAppleVideo.read(new ByteArrayInputStream(bytes, 0, bytes.length - 1)));
            bytes[8] ^= 1;
            assertThrows(IOException.class, () -> BadAppleVideo.read(new ByteArrayInputStream(bytes)));
        }
    }
}
