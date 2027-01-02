package cc.thonly.reverie_dreams.fabric.util;

import com.google.common.hash.Hashing;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.stream.JsonWriter;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.PackOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.util.GsonHelper;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Map;

public final class DataProviderHelper {
    private DataProviderHelper() {}

    public static <T> T readResource(Class<?> owner, String path, Codec<T> codec) {
        var stream = owner.getResourceAsStream(path);
        if (stream == null) {
            throw new IllegalStateException("Missing datagen input " + path);
        }
        try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return codec.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader))
                    .mapError(error -> "Could not decode " + path + ": " + error)
                    .getOrThrow();
        } catch (IOException | JsonParseException error) {
            throw new IllegalStateException("Could not read datagen input " + path, error);
        }
    }

    public static <T> void writeEntries(CachedOutput cache, PackOutput.PathProvider paths,
                                        Map<Identifier, T> entries, Codec<T> codec) {
        entries.forEach((id, value) -> write(cache, paths.json(id), codec, value));
    }

    public static <T> void writeEntries(CachedOutput cache, PackOutput.PathProvider paths,
                                        Map<Identifier, T> entries, Codec<T> codec, HolderLookup.Provider lookup) {
        entries.forEach((id, value) -> write(cache, paths.json(id), codec, value, lookup));
    }

    public static <K, V> V putUnique(Map<K, V> entries, K key, V value, String owner) {
        if (key == null || value == null) {
            throw new IllegalArgumentException(owner + " has a null key or value: " + key);
        }
        if (entries.putIfAbsent(key, value) != null) {
            throw new IllegalArgumentException(owner + " already owns resource " + key);
        }
        return value;
    }

    public static <T> void write(CachedOutput cache, Path path, Codec<T> codec, T value,
                                 HolderLookup.Provider lookup) {
        JsonElement json = codec.encodeStart(lookup.createSerializationContext(JsonOps.INSTANCE), value)
                .mapError(error -> "Could not encode " + path + ": " + error)
                .getOrThrow();
        write(cache, path, json);
    }

    public static <T> void write(CachedOutput cache, Path path, Codec<T> codec, T value) {
        JsonElement json = codec.encodeStart(JsonOps.INSTANCE, value)
                .mapError(error -> "Could not encode " + path + ": " + error)
                .getOrThrow();
        write(cache, path, json);
    }

    public static void write(CachedOutput cache, Path path, JsonElement json) {
        try {
            StringWriter text = new StringWriter();
            try (JsonWriter writer = new JsonWriter(text)) {
                writer.setSerializeNulls(false);
                writer.setIndent("  ");
                GsonHelper.writeValue(writer, json, DataProvider.KEY_COMPARATOR);
            }
            write(cache, path, text.toString().getBytes(StandardCharsets.UTF_8));
        } catch (IOException error) {
            throw new IllegalStateException("Could not encode generated resource " + path, error);
        }
    }

    public static void write(CachedOutput cache, Path path, byte[] content) {
        try {
            cache.writeIfNeeded(path, content, Hashing.sha1().hashBytes(content));
        } catch (IOException error) {
            throw new IllegalStateException("Could not write generated resource " + path, error);
        }
    }
}
