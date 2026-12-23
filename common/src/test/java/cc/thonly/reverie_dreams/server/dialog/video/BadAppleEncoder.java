package cc.thonly.reverie_dreams.server.dialog.video;

import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.CRC32;

/** Run with the common test classpath and arguments badapple.json badapple.bav. */
public final class BadAppleEncoder {
    public static void main(String[] args) throws IOException {
        if (args.length != 2) throw new IllegalArgumentException("Expected input.json output.bav");
        var packed = new ByteArrayOutputStream();
        try (var json = new JsonReader(Files.newBufferedReader(Path.of(args[0])))) {
            json.beginArray();
            while (json.hasNext()) {
                json.beginArray();
                for (int y = 0; y < 32; y++) {
                    String row = json.nextString();
                    if (row.length() != 96) throw new IOException("Expected 32 pixels per row");
                    int value = 0;
                    for (int x = 0; x < 32; x++) {
                        int i = x * 3;
                        int color = BadAppleVideo.COLORS.indexOf(row.charAt(i + 1));
                        if (row.charAt(i) != '§' || color < 0 || row.charAt(i + 2) != '■')
                            throw new IOException("Unexpected Bad Apple pixel");
                        value |= color << ((x & 3) * 2);
                        if ((x & 3) == 3) {
                            packed.write(value);
                            value = 0;
                        }
                    }
                }
                json.endArray();
                if (packed.size() / 256 > 65535) throw new IOException("Too many frames");
            }
            json.endArray();
            if (packed.size() == 0 || json.peek() != JsonToken.END_DOCUMENT)
                throw new IOException("Expected one nonempty video");
        }
        Files.write(Path.of(args[1]), encode(packed.toByteArray()));
    }

    private static byte[] encode(byte[] pixels) throws IOException {
        var crc = new CRC32();
        crc.update(pixels);
        var bytes = new ByteArrayOutputStream();
        var out = new DataOutputStream(bytes);
        out.writeInt(BadAppleVideo.MAGIC);
        out.writeInt(pixels.length / 256);
        out.writeInt((int) crc.getValue());
        int[] counts = new int[65536 * 6];
        long low = 0, high = 0xffff_ffffL;
        for (int i = 0; i < pixels.length * 4; i++) {
            int base = BadAppleVideo.context(pixels, i) * 6;
            int value = BadAppleVideo.pixel(pixels, i);
            for (int shift = 1; shift >= 0; shift--) {
                int index = base + (shift == 1 ? 0 : 2 + (value & 2));
                long split = BadAppleVideo.split(low, high, counts, index);
                int bit = (value >>> shift) & 1;
                if (bit == 0) high = split;
                else low = split + 1;
                BadAppleVideo.observe(counts, index, bit);
                while ((low >>> 24) == (high >>> 24)) {
                    out.writeByte((int) (low >>> 24));
                    low = (low << 8) & 0xffff_ffffL;
                    high = ((high << 8) & 0xffff_ffffL) | 255;
                }
            }
        }
        out.writeInt((int) low);
        return bytes.toByteArray();
    }
}
