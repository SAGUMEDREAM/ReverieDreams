package cc.thonly.reverie_dreams.world.gensokyo.data;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.zip.GZIPInputStream;

/** Compiles with the production decoder; verifies files emitted by the JS author workflow. */
public final class LayerCompatibilityProbe {
    private static InputStream input(String root, String file) throws Exception {
        return new GZIPInputStream(Files.newInputStream(Path.of(root, file)));
    }
    private static String hash(short[] values) throws Exception {
        byte[] bytes = new byte[values.length * 2];
        for (int i = 0; i < values.length; i++) {
            bytes[i * 2] = (byte) values[i];
            bytes[i * 2 + 1] = (byte) (values[i] >>> 8);
        }
        return hash(bytes);
    }
    private static String hash(byte[] values) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(values));
    }
    public static void main(String[] args) throws Exception {
        int cells = Integer.parseInt(args[4]), width = Integer.parseInt(args[5]);
        try (InputStream h = input(args[0], args[1]); InputStream b = input(args[0], args[2]); InputStream s = input(args[0], args[3])) {
            System.out.println(hash(GensokyoLayerDecoder.readShorts(h, cells, width)));
            System.out.println(hash(GensokyoLayerDecoder.readBytes(b, cells, args[2].contains(".pal4"))));
            System.out.println(hash(GensokyoLayerDecoder.readSurfaces(s, cells, args[3].contains(".pal4"))));
        }
    }
}
