package cc.thonly.reverie_dreams.server.dialog.video;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.AbstractList;
import java.util.LinkedList;
import java.util.Objects;
import java.util.RandomAccess;
import java.util.zip.CRC32;

/** BAV1: 32x32 frames, four legacy text colors. Decode once, share two bits per pixel.
 * Only the requested frame is expanded into the original double-width dialog lines. */
final class BadAppleVideo extends AbstractList<LinkedList<String>> implements RandomAccess {
    static final String NAME = "badapple.json";
    static final String RESOURCE = "/other/reverie_dreams/badapple.bav";
    static final int MAGIC = 0x42415631;
    static final String COLORS = "087f";
    private static final int SIDE = 32, PIXELS = SIDE * SIDE;
    private final byte[] packed;

    private BadAppleVideo(byte[] packed) { this.packed = packed; }

    static BadAppleVideo load() throws IOException {
        try (InputStream in = BadAppleVideo.class.getResourceAsStream(RESOURCE)) {
            if (in == null) throw new FileNotFoundException(RESOURCE);
            return read(in);
        }
    }

    static BadAppleVideo read(InputStream input) throws IOException {
        var in = new DataInputStream(new BufferedInputStream(input));
        if (in.readInt() != MAGIC) throw new IOException("Invalid Bad Apple header");
        int frames = in.readInt();
        if (frames <= 0 || frames > 65535) throw new IOException("Invalid frame count");
        int checksum = in.readInt();
        byte[] packed = new byte[frames * (PIXELS / 4)];
        int[] counts = new int[65536 * 6];
        long low = 0, high = 0xffff_ffffL, code = Integer.toUnsignedLong(in.readInt());
        for (int i = 0; i < frames * PIXELS; i++) {
            int base = context(packed, i) * 6;
            int value = 0;
            // Two binary decisions: one for the high bit, then one conditioned on it.
            for (int shift = 1; shift >= 0; shift--) {
                int index = base + (shift == 1 ? 0 : 2 + value);
                long split = split(low, high, counts, index);
                int bit = code <= split ? 0 : 1;
                if (bit == 0) high = split;
                else low = split + 1;
                value |= bit << shift;
                observe(counts, index, bit);
                while ((low >>> 24) == (high >>> 24)) {
                    low = (low << 8) & 0xffff_ffffL;
                    high = ((high << 8) & 0xffff_ffffL) | 255;
                    code = ((code << 8) & 0xffff_ffffL) | in.readUnsignedByte();
                }
            }
            packed[i >>> 2] |= (byte) (value << ((i & 3) * 2));
        }
        var crc = new CRC32();
        crc.update(packed);
        if (in.read() != -1 || code != low || (int) crc.getValue() != checksum)
            throw new IOException("Bad Apple data is corrupt");
        return new BadAppleVideo(packed);
    }

    static int pixel(byte[] pixels, int i) {
        return (pixels[i >>> 2] >>> ((i & 3) * 2)) & 3;
    }

    // Three decoded neighbors and the five-pixel cross in the preceding frame.
    static int context(byte[] pixels, int i) {
        int x = i % SIDE, y = (i / SIDE) % SIDE;
        int key = x == 0 ? 0 : pixel(pixels, i - 1);
        if (y != 0) {
            key |= pixel(pixels, i - SIDE) << 2;
            if (x != 0) key |= pixel(pixels, i - SIDE - 1) << 4;
        }
        int prev = i - PIXELS;
        if (prev < 0) return key;
        key |= pixel(pixels, prev) << 6;
        if (x != 0) key |= pixel(pixels, prev - 1) << 8;
        if (y != 0) key |= pixel(pixels, prev - SIDE) << 10;
        if (x != SIDE - 1) key |= pixel(pixels, prev + 1) << 12;
        if (y != SIDE - 1) key |= pixel(pixels, prev + SIDE) << 14;
        return key;
    }

    static long split(long low, long high, int[] counts, int index) {
        int zeros = counts[index], ones = counts[index + 1];
        int probability = Math.clamp((2 * zeros + 1) * 2048 / (zeros + ones + 1), 1, 4095);
        return low + (((high - low) * probability) >>> 12);
    }

    static void observe(int[] counts, int index, int bit) {
        if (counts[index] + counts[index + 1] >= 4095) {
            counts[index] >>>= 1;
            counts[index + 1] >>>= 1;
        }
        counts[index + bit]++;
    }

    @Override public int size() { return packed.length / (PIXELS / 4); }

    @Override public LinkedList<String> get(int frame) {
        Objects.checkIndex(frame, size());
        var lines = new LinkedList<String>();
        int offset = frame * PIXELS;
        for (int y = 0; y < SIDE; y++) {
            var line = new StringBuilder(SIDE * 4);
            for (int x = 0; x < SIDE; x++)
                line.append('§').append(COLORS.charAt(pixel(packed, offset++))).append("■■");
            lines.add(line.toString());
        }
        return lines;
    }
}
