package cc.thonly.reverie_dreams.data.danmaku.stg.runtime;

import cc.thonly.reverie_dreams.networking.payload.SpellcardCuePacket;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.List;

/** Main thread only. Paper already advances ordinary player trajectories in DanmakuService. */
public final class DanmakuDirector {
    private static final List<DanmakuPatternRuntime> ACTIVE = new ArrayList<>();

    private DanmakuDirector() {}

    public static void add(DanmakuPatternRuntime runtime) { ACTIVE.add(runtime); }
    public static List<DanmakuPatternRuntime> view() { return List.copyOf(ACTIVE); }
    public static int activeCount() { return ACTIVE.size(); }

    public static void tick() {
        SpellcardCuePacket.tick();
        // Children installed by a familiar start on the following tick.
        int scheduled = ACTIVE.size();
        for (int i = 0; i < scheduled; i++) ACTIVE.get(i).tick();
        ACTIVE.removeIf(DanmakuPatternRuntime::isDone);
    }

    public static void unload(ServerLevel world) {
        for (var runtime : List.copyOf(ACTIVE)) {
            if (runtime.getWorld() == world) runtime.stopAndClear();
        }
        ACTIVE.removeIf(DanmakuPatternRuntime::isDone);
    }

    public static void cancelAll() {
        for (var runtime : List.copyOf(ACTIVE)) runtime.stopAndClear();
        ACTIVE.clear();
    }
}
