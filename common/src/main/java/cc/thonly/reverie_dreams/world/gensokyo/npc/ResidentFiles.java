package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.ReverieDreams;
import com.google.gson.JsonParser;
import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Optional;
import java.util.UUID;

final class ResidentFiles {
    private ResidentFiles() {
    }

    static Path progress(MinecraftServer server, UUID player) {
        return directory(server).resolve("prototype").resolve(player + ".json");
    }

    static Path challengeHistory(MinecraftServer server, UUID player) {
        return directory(server).resolve("challenge_history").resolve(player + ".json");
    }

    static Path fieldJournal(MinecraftServer server, UUID player) {
        return directory(server).resolve("boss_field_test").resolve(player + ".json");
    }

    static Path bossJournal(MinecraftServer server, UUID player) {
        return directory(server).resolve("boss_journal").resolve(player + ".json");
    }

    static Path shared(MinecraftServer server) { return directory(server).resolve("shared.json"); }

    static Path activities(MinecraftServer server) { return directory(server).resolve("activities.json"); }

    static Path recovery(MinecraftServer server) {
        return directory(server).resolve("prototype-arena.json");
    }

    private static Path directory(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve(ReverieDreams.MOD_ID).resolve("npc_progress");
    }

    static <T> Optional<T> read(Path path, Codec<T> codec) throws IOException {
        return read(path, codec, JsonOps.INSTANCE);
    }

    static <T> Optional<T> read(Path path, Codec<T> codec, DynamicOps<JsonElement> ops) throws IOException {
        try (var reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            return Optional.of(codec.parse(ops, JsonParser.parseReader(reader)).getOrThrow());
        } catch (NoSuchFileException missing) {
            return Optional.empty();
        } catch (RuntimeException error) {
            throw new IOException("Invalid NPC data " + path, error);
        }
    }

    static <T> void write(Path path, Codec<T> codec, T value) throws IOException {
        write(path, codec, value, JsonOps.INSTANCE);
    }

    static <T> void write(Path path, Codec<T> codec, T value, DynamicOps<JsonElement> ops) throws IOException {
        String json = codec.encodeStart(ops, value).getOrThrow().toString();
        Files.createDirectories(path.getParent());
        Path temporary = Files.createTempFile(path.getParent(), "npc-", ".tmp");
        try {
            Files.writeString(temporary, json, StandardCharsets.UTF_8);
            Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
