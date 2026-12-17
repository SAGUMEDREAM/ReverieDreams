package cc.thonly.reverie_dreams.fabric.datagen;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.DigestOutputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public final class GensokyoTemplateSources {
    public static final String METADATA_TAG = "reverie_structure_metadata";

    private GensokyoTemplateSources() {}

    static Path directory() {
        String override = System.getProperty("reverie_dreams.structure-directory");
        if (override != null) {
            return Path.of(override).toAbsolutePath().normalize();
        }
        for (Path parent = Path.of("").toAbsolutePath(); parent != null; parent = parent.getParent()) {
            Path directory = parent.resolve("common/src/main/resources/data/reverie_dreams/structure/gensokyo");
            if (Files.isDirectory(directory)) {
                return directory;
            }
        }
        throw new IllegalStateException("Final Gensokyo structure directory was not found");
    }

    public static CompoundTag read(Path file) throws IOException {
        return NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
    }

    public static String fingerprint(CompoundTag template) throws IOException {
        var metadata = template.getCompoundOrEmpty(METADATA_TAG);
        var baseline = metadata.get("template_sha256");
        var content = metadata.get("content_sha256");
        metadata.remove("template_sha256");
        metadata.remove("content_sha256");
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (var stream = new DigestOutputStream(OutputStream.nullOutputStream(), digest)) {
                NbtIo.writeCompressed(template, stream);
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException(error);
        } finally {
            if (baseline != null) {
                metadata.put("template_sha256", baseline);
            }
            if (content != null) {
                metadata.put("content_sha256", content);
            }
        }
    }
}
