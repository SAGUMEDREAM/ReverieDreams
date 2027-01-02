package cc.thonly.reverie_dreams.util.network;

import com.google.gson.Gson;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class ModrinthAPITest {
    private final ModrinthAPI.Entry[] entries = new Gson().fromJson("""
            [
              {"version_number":"3","game_versions":["26.1.20"],"loaders":["fabric"]},
              {"version_number":"2","game_versions":["26.1.2"],"loaders":["neoforge"]},
              {"version_number":"1","game_versions":["26.1.1","26.1.2"],"loaders":["fabric"]}
            ]
            """, ModrinthAPI.Entry[].class);

    @Test
    void requiresExactGameVersionAndLoader() {
        assertSame(entries[2], ModrinthAPI.selectCompatible(entries, "26.1.2", "fabric"));
        assertSame(entries[1], ModrinthAPI.selectCompatible(entries, "26.1.2", "neoforge"));
    }

    @Test
    void doesNotOfferAnUnrelatedVersionAsFallback() {
        assertNull(ModrinthAPI.selectCompatible(entries, "26.1", "fabric"));
        assertNull(ModrinthAPI.selectCompatible(entries, "26.1.2", "forge"));
        assertNull(ModrinthAPI.selectCompatible(new ModrinthAPI.Entry[]{null, new ModrinthAPI.Entry()}, "26.1.2", "fabric"));
    }
}
