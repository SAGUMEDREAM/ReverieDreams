package cc.thonly.reverie_dreams.server.dialog.video;

import java.io.IOException;
import java.util.List;

/** Expose the Common decoder's lazy, random-access frames without depending on a Mod loader. */
public final class BundledBadApple {
    private BundledBadApple() {}

    public static List<? extends List<String>> load() throws IOException {
        return BadAppleVideo.load();
    }
}
