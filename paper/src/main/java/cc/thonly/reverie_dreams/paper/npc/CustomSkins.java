package cc.thonly.reverie_dreams.paper.npc;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Operator-provided Mod data/assets tree. Never a player-provided path, remote URL or CE pack.
 * Startup indexes declarations only. The signing worker opens PNGs on demand.
 */
final class CustomSkins {
    static final String RECOVERY = "reverie_dreams:recovery";
    static final CustomSkins EMPTY = new CustomSkins(Map.of());
    private static final int MAX_CONFIG = 16384, MAX_IMAGE = 1024 * 1024;
    record Entry(NPCOutfit outfit, String icon, Path root, Path image) {
        byte[] read() throws IOException {
            return PackedSkins.checkImage(readFile(root, image, MAX_IMAGE));
        }
    }

    private final List<Entry> choices;
    private final Map<String, Entry> entries;

    private CustomSkins(Map<String, Entry> declared) {
        choices = List.copyOf(declared.values());
        entries = Map.copyOf(declared);
    }

    List<Entry> choices() { return choices; }
    Entry find(String id) { return id == null ? null : entries.get(id); }

    static CustomSkins load(Path directory, Set<String> reserved, Consumer<String> warning) {
        var root = directory.toAbsolutePath().normalize();
        if (Files.notExists(root, LinkOption.NOFOLLOW_LINKS)) return EMPTY;
        var data = root.resolve("data");
        var entries = new LinkedHashMap<String, Entry>();
        try {
            checkDirectory(root);
            checkDirectory(data);
            try (var files = Files.walk(data, 32)) {
                for (var path : files.filter(path -> {
                    var relative = data.relativize(path);
                    return relative.getNameCount() >= 3 && relative.getName(1).toString().equals("custom_skin_config")
                            && path.getFileName().toString().endsWith(".json");
                }).sorted().toList()) {
                    try {
                        var json = JsonParser.parseString(new String(readFile(root, path, MAX_CONFIG),
                                StandardCharsets.UTF_8)).getAsJsonObject();
                        String id = identifier(field(json, "id", ""));
                        String model = field(json, "model_type", "wide");
                        String icon = identifier(field(json, "icon", "minecraft:villager_spawn_egg"));
                        if (id.equals(RECOVERY) || reserved.contains(id) || entries.containsKey(id))
                            throw new IllegalArgumentException("Reserved or duplicate skin");
                        String[] parts = id.split(":", 2);
                        String key = "entity." + parts[0] + "." + parts[1].replace('/', '.');
                        var outfit = new NPCOutfit(id, model, key, parts[1]);
                        Path image = root.resolve("assets").resolve(parts[0]).resolve("textures/entity/player/skin")
                                .resolve(parts[1] + ".png");
                        checkFile(root, image, MAX_IMAGE);
                        entries.put(id, new Entry(outfit, icon, root, image));
                        if (json.has("cape_texture") || json.has("elytra_texture"))
                            warning.accept("Custom capes and elytra are unavailable for signed skins: " + id);
                    } catch (RuntimeException | IOException invalid) {
                        warning.accept("Skipping invalid, duplicate or unavailable NPC skin: " + data.relativize(path));
                    }
                }
            }
        } catch (IOException | UncheckedIOException invalid) {
            warning.accept("Cannot index custom-skins/data, custom NPC skins disabled");
            return EMPTY;
        }
        return new CustomSkins(entries);
    }

    private static String field(JsonObject json, String key, String fallback) {
        if (!json.has(key)) return fallback;
        var value = json.getAsJsonPrimitive(key);
        if (!value.isString()) throw new IllegalArgumentException("Expected string");
        return value.getAsString();
    }

    private static String identifier(String value) {
        String id = value.contains(":") ? value : "minecraft:" + value;
        if (!NPCOutfit.validId(id)) throw new IllegalArgumentException("Invalid resource ID");
        return id;
    }

    private static void checkDirectory(Path path) throws IOException {
        if (!Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS) || !path.toRealPath().equals(path))
            throw new IOException("Unexpected skin directory");
    }

    private static void checkFile(Path root, Path path, int limit) throws IOException {
        if (!path.normalize().equals(path) || !path.startsWith(root)
                || !Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS) || !path.toRealPath().equals(path)
                || Files.size(path) > limit) throw new IOException("Invalid skin resource");
    }

    private static byte[] readFile(Path root, Path path, int limit) throws IOException {
        checkFile(root, path, limit);
        try (var stream = Files.newInputStream(path, LinkOption.NOFOLLOW_LINKS)) {
            var bytes = stream.readNBytes(limit + 1);
            if (bytes.length <= limit) return bytes;
            Arrays.fill(bytes, (byte) 0);
            throw new IOException("Oversized skin resource");
        }
    }
}
