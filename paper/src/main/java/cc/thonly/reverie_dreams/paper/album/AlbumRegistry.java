package cc.thonly.reverie_dreams.paper.album;

import cc.thonly.reverie_dreams.paper.util.Ids;
import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;
import io.papermc.paper.plugin.bootstrap.BootstrapContext;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.TypedKey;
import io.papermc.paper.registry.event.RegistryEvents;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

/** Read the Mod's jukebox definitions during bootstrap, before CE builds any item components. */
@SuppressWarnings("UnstableApiUsage")
public final class AlbumRegistry {
    public record Album(String item, Key song, String description, float seconds, int output) {}

    private record Index(Map<String, String> albums) {}
    private record Description(String translate) {}
    private record Sound(@SerializedName("sound_id") String id) {}
    private record Song(Description description, @SerializedName("sound_event") Sound sound,
                        @SerializedName("length_in_seconds") float seconds, @SerializedName("comparator_output") int output) {}

    private static final Gson JSON = new Gson();
    private static final List<Album> ALBUMS = load();

    private AlbumRegistry() {}

    public static List<Album> albums() { return ALBUMS; }

    public static void configure(BootstrapContext context) {
        context.getLifecycleManager().registerEventHandler(RegistryEvents.JUKEBOX_SONG.compose().newHandler(event -> {
            for (Album album : ALBUMS) {
                event.registry().register(TypedKey.create(RegistryKey.JUKEBOX_SONG, album.song()), builder -> builder
                        .description(Component.translatable(album.description()))
                        .lengthInSeconds(album.seconds()).comparatorOutput(album.output())
                        .soundEvent(factory -> factory.empty().location(album.song())));
            }
        }));
    }

    private static List<Album> load() {
        var index = read("albums-shared-assets.json", Index.class).albums();
        if (index.isEmpty() || new HashSet<>(index.values()).size() != index.size())
            throw new IllegalStateException("Missing or duplicate jukebox songs");
        return index.entrySet().stream().map(row -> {
            var key = Key.key(row.getValue());
            if (!Ids.MOD_ID.equals(key.namespace()) || !key.value().matches("records/[a-z0-9_-]+")
                    || !Ids.MOD_ID.equals(Key.key(row.getKey()).namespace()))
                throw new IllegalStateException("Invalid album " + row);
            var song = read("data/" + key.namespace() + "/jukebox_song/" + key.value() + ".json", Song.class);
            if (!key.asString().equals(song.sound().id()) || song.description().translate().isBlank()
                    || !Float.isFinite(song.seconds()) || song.seconds() <= 0 || song.output() < 0 || song.output() > 15)
                throw new IllegalStateException("Invalid jukebox song " + key);
            return new Album(row.getKey(), key, song.description().translate(), song.seconds(), song.output());
        }).toList();
    }

    private static <T> T read(String path, Class<T> type) {
        var input = AlbumRegistry.class.getResourceAsStream("/migration/" + path);
        if (input == null) throw new IllegalStateException("Missing album input " + path);
        try (var reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
            return JSON.fromJson(reader, type);
        } catch (IOException error) {
            throw new UncheckedIOException("Reading " + path, error);
        }
    }
}
