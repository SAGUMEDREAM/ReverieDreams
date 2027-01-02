package cc.thonly.reverie_dreams.paper.album;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AlbumPackTest {
    @Test void everyAlbumBindsTheOriginalSongAndExactlyOneSoundEvent() throws IOException {
        var root = Path.of(System.getProperty("craftengine.packDirectory"));
        var common = Path.of(System.getProperty("mod.sourceDirectory"));
        var pack = root.resolve("resourcepack/assets/reverie_dreams");
        var items = YamlConfiguration.loadConfiguration(root.resolve("configuration/albums.yml").toFile());
        var apple = YamlConfiguration.loadConfiguration(root.resolve("configuration/bad-apple.yml").toFile());
        var ids = new HashSet<String>();
        var events = new HashSet<String>();
        for (var album : AlbumRegistry.albums()) {
            var song = album.song().asString();
            assertTrue(ids.add(album.item()));
            assertTrue(events.add(song));
            assertNotEquals("reverie_dreams:bad_apple", album.item());
            assertEquals(song, items.getString("items." + album.item() + ".data.jukebox_playable"));
            assertNotEquals(apple.contains("sounds." + song), items.contains("sounds." + song));
            String soundPath = "sounds/" + album.song().value() + ".ogg";
            assertEquals(-1L, Files.mismatch(common.resolve("main/resources/assets/reverie_dreams").resolve(soundPath),
                    pack.resolve(soundPath)));
            var path = "data/reverie_dreams/jukebox_song/" + album.song().value() + ".json";
            try (var data = getClass().getResourceAsStream("/migration/" + path)) {
                assertNotNull(data);
                assertArrayEquals(Files.readAllBytes(common.resolve("generated/resources").resolve(path)), data.readAllBytes());
            }
        }
        assertEquals(ids, items.getConfigurationSection("items").getKeys(false));
        assertEquals(10, ids.size());
        assertFalse(Files.exists(pack.resolve("sounds/records/an_unprecedented_nightmare_world.ogg")));
    }
}
