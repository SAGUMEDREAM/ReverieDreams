package cc.thonly.reverie_dreams.world.settlement;

import net.minecraft.core.BlockPos;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Per-worker bounded task lifetime; field ownership is never a permanent work lock. */
final class HumanFarmTasks {
    static final int TARGET_TIMEOUT = 200;
    static final int PICKUP_WINDOW = 240;
    record Stand(BlockPos pos) {}
    private final Map<UUID, Long> rejectedItems = new HashMap<>();
    private long pickupUntil;
    private int areaCursor;

    void harvested(long now) { this.pickupUntil = now + PICKUP_WINDOW; }
    boolean canPickUp(UUID item, long now) {
        return now < this.pickupUntil && this.rejectedItems.getOrDefault(item, 0L) <= now;
    }
    void rejectItem(UUID item, long now) {
        this.rejectedItems.values().removeIf(until -> until <= now);
        this.rejectedItems.put(item, now + 1200);
    }
    void reset() { this.pickupUntil = 0; this.areaCursor = 0; }

    BlockPos nextArea(List<BlockPos> areas, int slot, int workers) {
        if (areas.isEmpty()) return null;
        int first = (int) ((long) Math.floorMod(slot, Math.max(1, workers)) * areas.size() / Math.max(1, workers));
        BlockPos next = areas.get(Math.floorMod(first + this.areaCursor, areas.size()));
        this.areaCursor = (this.areaCursor + 1) % areas.size();
        return next;
    }

    static boolean validCrop(boolean loaded, boolean matching, boolean mature, long selectedAt, long now) {
        return loaded && matching && mature && now - selectedAt < TARGET_TIMEOUT;
    }

    static boolean inWorkArea(BlockPos feet, BlockPos area) {
        return area != null && feet.distSqr(area) <= 8 * 8;
    }
}
