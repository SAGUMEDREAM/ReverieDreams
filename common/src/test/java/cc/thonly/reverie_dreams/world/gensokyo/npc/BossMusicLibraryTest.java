package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.server.nota.model.Song;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Every bundled 异变曲簿 track must decode through the game's own reader and pass playability. */
class BossMusicLibraryTest {
    @Test
    void everyThemeKeyHasAPlayableBundledTrack() throws Exception {
        // BossThemes is package-private on purpose; reflect the same registry the runtime walks.
        var allField = BossThemes.class.getDeclaredField("ALL");
        allField.setAccessible(true);
        @SuppressWarnings("unchecked")
        var all = (Map<String, BossThemes.Theme>) allField.get(null);
        assertEquals(98, all.size(), "duel count");

        int bundledHits = 0;
        List<String> broken = new ArrayList<>();
        Set<String> servedKeys = new HashSet<>();
        for (BossThemes.Theme theme : all.values()) {
            Song song = null;
            try {
                var method = BossMusicLibrary.class.getDeclaredMethod("bundled", BossThemes.Theme.class);
                method.setAccessible(true);
                song = (Song) method.invoke(null, theme);
            } catch (ReflectiveOperationException e) {
                throw new AssertionError(e);
            }
            if (song != null) {
                bundledHits++;
                servedKeys.add(theme.key());
            } else {
                broken.add(theme.key());
            }
        }
        assertTrue(broken.isEmpty(), "keys without playable bundle: " + String.join(", ", broken));
        // Every duel resolves through the jar layer on a clean install; shared keys
        // repeat across duels, so hits count duels while distinct keys stay behind.
        assertEquals(98, bundledHits, "duels served by jar bundles");
        assertEquals(93, servedKeys.size(), "distinct keys");
    }

    @Test
    void bundledLookupIsCachedAndStable() throws Exception {
        var keyField = BossThemes.class.getDeclaredField("ALL");
        keyField.setAccessible(true);
        @SuppressWarnings("unchecked")
        var all = (Map<String, BossThemes.Theme>) keyField.get(null);
        // ALL is keyed by duel id; th07_18 belongs to the Yakumo duel.
        BossThemes.Theme first = all.get("yakumo_yukai");
        assertNotNull(first, "roster must contain the Yakumo duel");
        var method = BossMusicLibrary.class.getDeclaredMethod("bundled", BossThemes.Theme.class);
        method.setAccessible(true);
        Object a = method.invoke(null, (Object) first);
        Object b = method.invoke(null, (Object) first);
        assertNotNull(a, "jar bundle for " + first.key() + " must decode");
        assertNotNull(a);
        assertSame(a, b, "second lookup must reuse the cached song instance");
    }
}
