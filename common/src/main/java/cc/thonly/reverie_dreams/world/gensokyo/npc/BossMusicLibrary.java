package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.server.nota.model.Song;
import cc.thonly.reverie_dreams.server.nota.utils.NBSDecoder;
import cc.thonly.reverie_dreams.util.nbs.NotaUtils;
import com.mojang.logging.LogUtils;
import dev.architectury.platform.Platform;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Local server files first, then tracks baked into the mod jar. Neither the network nor a saved block supplies a path. */
final class BossMusicLibrary {
    private static final long MAX_BYTES = 4L * 1024 * 1024;
    /** Jar-bundled defaults follow raw game-data assets under {@code data/<modid>/nota_nbs}. */
    private static final String BUNDLED_ROOT = "/data/reverie_dreams/nota_nbs/";
    /** Decoding hits each entry at most once; misses are cached as empty optionals so dialog scans stay cheap. */
    private static final Map<String, Optional<Song>> BUNDLED_CACHE = new ConcurrentHashMap<>();
    private final Path root;
    private final Path secondary;
    private record Cached(FileTime modified, long bytes, Song song) {}
    private final Map<Path, Cached> cache = new LinkedHashMap<>(32, .75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<Path, Cached> entry) { return size() > 32; }
    };

    BossMusicLibrary(Path root, Path secondary) {
        this.root = root;
        this.secondary = secondary;
    }

    static BossMusicLibrary local() {
        Path root = NotaUtils.PATH.toAbsolutePath().normalize();
        try {
            Files.createDirectories(root.resolve("boss"));
        } catch (IOException | SecurityException error) {
            LogUtils.getLogger().warn("Cannot create boss music directory under {}", root, error);
        }
        Path secondary = null;
        // The two IDE run directories have separate configs. Share only the named legacy tracks.
        if (Platform.isDevelopmentEnvironment()) {
            Path cwd = Path.of("").toAbsolutePath().normalize();
            if (cwd.endsWith(Path.of("fabric", "runs")) && Files.isRegularFile(cwd.resolve("../../settings.gradle")))
                secondary = cwd.resolve("../../neoforge/run").normalize().resolve(NotaUtils.PATH);
        }
        return new BossMusicLibrary(root, secondary);
    }

    boolean available(BossThemes.Theme theme) {
        try {
            Path file = resolve(theme);
            if (file == null) return bundled(theme) != null;
            var last = cache.get(file);
            return last == null || last.song != null || !last.modified.equals(Files.getLastModifiedTime(file))
                    || last.bytes != Files.size(file);
        } catch (IOException | SecurityException ex) {
            return false;
        }
    }

    private Path resolve(BossThemes.Theme theme) throws IOException {
        Path dir = root.resolve("boss");
        if (Files.isDirectory(dir, LinkOption.NOFOLLOW_LINKS) && dir.toRealPath().getParent().equals(root.toRealPath())) {
            for (String stem : List.of(theme.id(), theme.key())) {
                Path file = dir.resolve(stem + ".nbs");
                if (Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) return file;
            }
        }
        if (theme.legacyFile() != null) {
            Path file = root.resolve(theme.legacyFile());
            if (Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) return file;
            if (secondary != null) {
                file = secondary.resolve(theme.legacyFile());
                if (Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) return file;
            }
        }
        return null;
    }

    Song song(BossThemes.Theme theme) {
        try {
            Path file = resolve(theme);
            if (file == null) return bundled(theme);
            var attr = Files.readAttributes(file, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
            if (!attr.isRegularFile() || attr.size() > MAX_BYTES) return null;
            var last = cache.get(file);
            if (last != null && last.bytes == attr.size() && last.modified.equals(attr.lastModifiedTime())) return last.song;
            Song song = null;
            try (var stream = new BufferedInputStream(Files.newInputStream(file, LinkOption.NOFOLLOW_LINKS))) {
                var parsed = NBSDecoder.parse(stream);
                if (playable(parsed)) song = parsed;
            } catch (RuntimeException | IOException ex) {
                LogUtils.getLogger().warn("Cannot read battle music {}", file, ex);
            }
            if (song == null) LogUtils.getLogger().warn("Unplayable battle music for {} at {}", theme.id(), file);
            cache.put(file, new Cached(attr.lastModifiedTime(), attr.size(), song));
            return song;
        } catch (IOException | SecurityException ex) {
            LogUtils.getLogger().warn("Cannot locate battle music for {}", theme.id(), ex);
            return null;
        }
    }

    /** Reads the jar-bundled copy once per key; failures are cached too so dialog scans stay cheap. */
    private static Song bundled(BossThemes.Theme theme) {
        String resource = BUNDLED_ROOT + theme.key() + ".nbs";
        Optional<Song> hit = BUNDLED_CACHE.computeIfAbsent(resource, BossMusicLibrary::loadBundled);
        return hit.orElse(null);
    }

    private static Optional<Song> loadBundled(String resource) {
        try (InputStream in = BossMusicLibrary.class.getResourceAsStream(resource)) {
            if (in == null) return Optional.empty();
            var parsed = NBSDecoder.parse(in);
            if (!playable(parsed)) {
                LogUtils.getLogger().warn("Bundled battle music failed checks: {}", resource);
                return Optional.empty();
            }
            return Optional.of(parsed);
        } catch (IOException | RuntimeException error) {
            LogUtils.getLogger().warn("Cannot load bundled battle music {}", resource, error);
            return Optional.empty();
        }
    }

    static boolean playable(Song song) {
        if (song == null || song.getLength() <= 0 || song.getLength() == Short.MAX_VALUE
                || !(song.getSpeed() > 0 && song.getSpeed() <= 100) || song.getSongHeight() <= 0) return false;
        boolean audible = false;
        for (var layer : song.getLayerHashMap().entrySet()) {
            if (layer.getKey() < 0 || layer.getKey() >= song.getSongHeight()) return false;
            for (var event : layer.getValue().getNotesAtTicks().entrySet()) {
                var note = event.getValue();
                if (event.getKey() < 0 || event.getKey() > song.getLength() || note.getKey() < 0 || note.getKey() > 87
                        || note.getInstrument() < 0 || note.getInstrument() >= song.getFirstCustomInstrumentIndex()
                        || note.getInstrument() >= 20) return false;
                if (layer.getValue().getVolume() > 0 && note.getVelocity() > 0) audible = true;
            }
        }
        return audible;
    }
}
