package cc.thonly.reverie_dreams.paper.npc;

import cc.thonly.pak.NativePak;
import cc.thonly.pak.PakAsset;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.HexFormat;

/** One machine-sealed property per image and arm model. Never falls back to a plaintext file. */
final class SkinCache {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final Path directory;
    private final NativePak runtime;

    SkinCache(Path directory, NativePak runtime) {
        this.directory = directory;
        this.runtime = runtime;
    }

    record Key(String hash, String variant) {
        Key {
            if (!hash.matches("[0-9a-f]{64}") || !("classic".equals(variant) || "slim".equals(variant)))
                throw new IllegalArgumentException("Invalid skin cache identity");
        }

        static Key from(byte[] png, String variant) {
            try {
                return new Key(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(png)), variant);
            } catch (NoSuchAlgorithmException impossible) {
                throw new AssertionError(impossible);
            }
        }

        String fileName() { return hash + "-" + variant; }

        PakAsset asset() {
            return new PakAsset("reverie_dreams", "reverie_dreams:skin-cache/paper/v1/" + fileName() + ".json", "machine-v1");
        }
    }

    SkinTexture load(Key key) throws IOException {
        var file = directory.resolve(key.fileName() + ".pak");
        if (Files.notExists(file, LinkOption.NOFOLLOW_LINKS)) return null;
        if (!Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS)
                || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS) || Files.size(file) > 32768)
            throw new IOException("Invalid skin cache file");
        byte[] data;
        try (var input = Files.newInputStream(file, LinkOption.NOFOLLOW_LINKS)) {
            data = runtime.openCache(input, key.asset());
        }
        try {
            return SkinTexture.parse(JsonParser.parseString(new String(data, StandardCharsets.UTF_8)).getAsJsonObject(),
                    key.variant());
        } catch (RuntimeException malformed) {
            throw new IOException("Invalid sealed skin cache");
        } finally {
            Arrays.fill(data, (byte) 0);
        }
    }

    void save(Key key, SkinTexture texture) throws IOException {
        var property = new JsonObject();
        property.addProperty("value", texture.value());
        property.addProperty("signature", texture.signature());
        byte[] data = property.toString().getBytes(StandardCharsets.UTF_8);
        byte[] salt = new byte[16], nonce = new byte[12];
        RANDOM.nextBytes(salt);
        RANDOM.nextBytes(nonce);
        byte[] sealed;
        try {
            sealed = runtime.sealCache(data, key.asset(), salt, nonce);
        } finally {
            Arrays.fill(data, (byte) 0);
        }
        Files.createDirectories(directory);
        if (!Files.isDirectory(directory, LinkOption.NOFOLLOW_LINKS)) throw new IOException("Invalid skin cache directory");
        Path target = directory.resolve(key.fileName() + ".pak");
        Path temp = Files.createTempFile(directory, "pending-", ".tmp");
        try {
            Files.write(temp, sealed, LinkOption.NOFOLLOW_LINKS);
            try {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException unavailable) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
