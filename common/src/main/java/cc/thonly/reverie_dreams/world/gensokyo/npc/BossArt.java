package cc.thonly.reverie_dreams.world.gensokyo.npc;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/** One non-spell performance per encounter. The callback stores all mutable state on its frame. */
record BossArt(String role, String title, String hint, Consumer<BossArtFrame> timeline) {
    private static final Map<String, BossArt> ARTS = catalog();

    BossArt {
        Objects.requireNonNull(timeline);
        if (role.isBlank() || title.isBlank() || hint.isBlank()) throw new IllegalArgumentException(role);
    }

    private static Map<String, BossArt> catalog() {
        Map<String, BossArt> entries = new LinkedHashMap<>();
        Consumer<BossArt> register = art -> {
            if (entries.putIfAbsent(art.role, art) != null)
                throw new IllegalStateException("Duplicate boss art " + art.role);
        };
        ScarletArts.register(register);
        MountainArts.register(register);
        RainbowArts.register(register);
        return Map.copyOf(entries);
    }

    static BossArt forRole(String id) {
        var art = ARTS.get(id);
        if (art == null) throw new IllegalArgumentException("Missing boss art " + id);
        return art;
    }

    static Map<String, BossArt> entries() { return ARTS; }
}
