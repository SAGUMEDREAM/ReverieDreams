package cc.thonly.reverie_dreams.client;

import cc.thonly.reverie_dreams.data.danmaku.DanmakuResources;
import org.jetbrains.annotations.Nullable;

/** Remember the requested direction for at most three ticks before the cooldown ends. */
final class DanmakuDashBuffer {
    private static final int WINDOW = 3;
    private int remaining;
    private int forward;
    private int right;

    boolean offer(int cooldown, boolean up, boolean down, boolean left, boolean rightKey) {
        if (cooldown > WINDOW) return false;
        forward = Boolean.compare(up, down);
        right = Boolean.compare(rightKey, left);
        if (forward == 0 && right == 0) forward = -1;
        remaining = WINDOW + 1;
        return true;
    }

    record Direction(int forward, int right) {}

    @Nullable Direction poll(int cooldown, int spirit) {
        if (remaining == 0) return null;
        remaining--;
        if (cooldown > 0) return null;
        clear();
        return spirit >= DanmakuResources.DASH_COST
                ? new Direction(forward, right) : null;
    }

    void clear() {
        remaining = 0;
    }
}
