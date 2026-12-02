package cc.thonly.reverie_dreams.world.gensokyo.gen;

import java.util.concurrent.atomic.AtomicInteger;

/** Shared foreground leases: LOD dispatch yields, without blocking generation workers. */
public final class GensokyoGenerationPriority {
    private final AtomicInteger foreground = new AtomicInteger();
    private volatile long quietUntil;
    private volatile long[] players = new long[0];
    private volatile int radius = 14;

    public void players(long[] positions, int radius) {
        this.players = positions.clone();
        this.radius = radius;
    }

    public boolean beginNearby(int chunkX, int chunkZ) {
        for (long player : players) {
            if (Math.abs((long) chunkX - (int) player) <= radius
                    && Math.abs((long) chunkZ - (int) (player >> 32)) <= radius) {
                begin();
                return true;
            }
        }
        return false;
    }

    public void begin() { foreground.incrementAndGet(); }
    public void end() {
        quietUntil = System.nanoTime() + 200_000_000L;
        if (foreground.decrementAndGet() < 0) throw new IllegalStateException("Unbalanced foreground lease");
    }
    public boolean busy() { return foreground.get() > 0 || System.nanoTime() < quietUntil; }
}
