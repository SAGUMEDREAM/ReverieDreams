package cc.thonly.reverie_dreams.paper.npc;

import cc.thonly.pak.ClassResourceSource;
import cc.thonly.pak.NativePak;
import cc.thonly.pak.PakAsset;
import cc.thonly.pak.PakException;
import cc.thonly.pak.PngHeader;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** The Mod's PAK2 runtime, with a catalog adapter for Paper (no client or NMS classes). */
final class PackedSkins {
    private static final String OWNER = "reverie_dreams";
    private static final String ROOT = "META-INF/runtime/";
    private static final String PREFIX = OWNER + ":textures/entity/player/skin/";
    private static final PakAsset CATALOG = new PakAsset(OWNER, OWNER + ":pak/catalog.json", "catalog-v2");
    private final ClassResourceSource source;
    private final NativePak runtime;
    private final Map<String, Entry> entries;

    private record Entry(PakAsset asset, String file) {}

    PackedSkins() throws IOException {
        source = ClassResourceSource.of(PackedSkins.class);
        runtime = new NativePak(source);
        byte[] catalog;
        try (var in = open("catalog.pak")) {
            catalog = runtime.decrypt(in, CATALOG);
        }
        try {
            entries = readCatalog(catalog);
        } finally {
            Arrays.fill(catalog, (byte) 0);
        }
    }

    private static Map<String, Entry> readCatalog(byte[] bytes) throws IOException {
        if (bytes.length > 1024 * 1024) throw new PakException("Oversized skin catalog");
        var catalog = JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
        var rows = catalog.getAsJsonArray("entries");
        if (!catalog.keySet().equals(Set.of("owner", "version", "entries"))
                || !OWNER.equals(catalog.get("owner").getAsString()) || !"2".equals(catalog.get("version").toString())
                || rows == null || rows.isEmpty() || rows.size() > 4096)
            throw new PakException("Invalid skin catalog");
        var result = new HashMap<String, Entry>();
        var files = new HashSet<String>();
        for (var row : rows) {
            var object = row.getAsJsonObject();
            if (!object.keySet().equals(Set.of("path", "file", "slot"))) throw new PakException("Invalid skin entry");
            var asset = new PakAsset(OWNER, object.get("path").getAsString(), object.get("slot").getAsString());
            String path = asset.resource(), file = object.get("file").getAsString();
            if (!path.startsWith(PREFIX) || !path.endsWith(".png") || !file.matches("[0-9a-f]{32}\\.pak")
                    || !files.add(file)) throw new PakException("Invalid skin location");
            String id = OWNER + ":" + path.substring(PREFIX.length(), path.length() - 4);
            if (result.putIfAbsent(id, new Entry(asset, file)) != null) throw new PakException("Duplicate skin");
        }
        return Map.copyOf(result);
    }

    private InputStream open(String file) throws IOException {
        var stream = source.open(ROOT + file);
        if (stream == null) throw new PakException("Missing packed skin");
        return stream;
    }

    Set<String> ids() { return entries.keySet(); }
    NativePak runtime() { return runtime; }

    /** The caller owns the short-lived array and must clear it in a finally block. */
    byte[] read(NPCOutfit outfit) throws IOException {
        var entry = entries.get(outfit.id());
        if (entry == null) throw new PakException("No packed skin for " + outfit.id());
        byte[] png;
        try (var in = open(entry.file())) {
            png = runtime.decrypt(in, entry.asset());
        }
        return checkImage(png);
    }

    static byte[] checkImage(byte[] png) throws IOException {
        try {
            var header = PngHeader.check(png);
            if (header.width() != 64 || (header.height() != 64 && header.height() != 32))
                throw new PakException("Unsupported NPC skin dimensions");
            return png;
        } catch (IOException | RuntimeException failure) {
            Arrays.fill(png, (byte) 0);
            throw failure;
        }
    }
}
