package cc.thonly.reverie_dreams.world.gensokyo.data;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReferenceArray;

import static cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoPageCodec.MAGIC;
import static cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoPageCodec.MAX_FRAME;
import static cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoPageCodec.Page;
import static cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoPageCodec.SIDE;
import static cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoPageCodec.decode;
import static cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoPageCodec.readChecked;

/**
 * One shared cache per loaded map. Hot reads touch only the page table.
 * Misses share a future and run on dedicated workers, never on a caller
 * such as the render thread or a chunk generation pool.
 */
final class GensokyoPageStore {
    static final int CAPACITY = 80; // 80 * 320 KiB = 25 MiB for all three layers
    private static final ExecutorService DECODERS = Executors.newFixedThreadPool(2,
            Thread.ofPlatform().daemon().name("Gensokyo-Page-", 0).factory());

    private static final ExecutorService BACKGROUND = Executors.newSingleThreadExecutor(
            Thread.ofPlatform().daemon().priority(Thread.MIN_PRIORITY).name("Gensokyo-Background-Page").factory());

    private static final class Entry {
        final Page page;
        volatile boolean referenced;

        Entry(Page page) { this.page = page; }
    }

    private final int width, depth, across;
    private final byte[][] frames;
    private static final class Cache {
        final AtomicReferenceArray<Entry> table;
        final ArrayDeque<Integer> clock = new ArrayDeque<>(CAPACITY);

        Cache(int size) { table = new AtomicReferenceArray<>(size); }

        // Called only under the store lock. Hits remain lock-free.
        void trim(int limit) {
            int chances = clock.size();
            while (clock.size() > limit) {
                int victim = clock.removeFirst();
                Entry entry = table.get(victim);
                if (chances-- > 0 && entry.referenced) {
                    entry.referenced = false;
                    clock.addLast(victim);
                } else table.set(victim, null);
            }
        }
    }

    private final Cache nearby, distant;
    private final Map<Integer, CompletableFuture<Page>> pending = new HashMap<>();
    private int budget = CAPACITY;
    private boolean prefetching;

    record Archive(GensokyoPageStore store, byte[] underground) {}

    static Archive read(InputStream input, int metadataCrc, int width, int depth) throws IOException {
        var in = new DataInputStream(new BufferedInputStream(input));
        if (in.readInt() != MAGIC || in.readInt() != metadataCrc
                || in.readInt() != width || in.readInt() != depth)
            throw new IOException("Paged map version, metadata or dimensions mismatch");
        byte[] underground = readChecked(in, 16 << 20);
        var store = new GensokyoPageStore(width, depth);
        for (int i = 0; i < store.frames.length; i++)
            store.frames[i] = readChecked(in, MAX_FRAME);
        if (in.read() != -1) throw new IOException("Trailing map data");
        return new Archive(store, underground);
    }

    private GensokyoPageStore(int width, int depth) {
        this.width = width;
        this.depth = depth;
        across = Math.ceilDiv(width, SIDE);
        frames = new byte[across * Math.ceilDiv(depth, SIDE)][];
        nearby = new Cache(frames.length);
        distant = new Cache(frames.length);
    }

    int length() { return width * depth; }
    synchronized int residentPages() { return nearby.clock.size() + distant.clock.size(); }
    synchronized int distantPages() { return distant.clock.size(); }

    int get(int layer, int x, int z) {
        return page(x, z).get(layer, ((z & 255) << 8) | (x & 255));
    }

    Page page(int x, int z) {
        int index = (z >>> 8) * across + (x >>> 8);
        Entry entry = nearby.table.get(index);
        if (entry == null) {
            if (!(Thread.currentThread() instanceof GensokyoLodWorker)) return request(index, nearby, false).join();
            entry = distant.table.get(index);
            if (entry == null) return request(index, distant, false).join();
        }
        if (!entry.referenced) entry.referenced = true;
        return entry.page;
    }

    // One speculative page at a time, never queue an entire flight path.
    synchronized void prefetch(int x, int z) {
        if (x < 0 || z < 0 || x >= width || z >= depth || prefetching || budget < CAPACITY) return;
        int index = (z >>> 8) * across + (x >>> 8);
        if (nearby.table.get(index) != null || pending.containsKey(index)) return;
        prefetching = true;
        request(index, nearby, true).whenComplete((page, error) -> {
            synchronized (this) { prefetching = false; }
        });
    }

    private synchronized CompletableFuture<Page> request(int index, Cache cache, boolean speculative) {
        Entry existing = nearby.table.get(index);
        if (existing == null) existing = distant.table.get(index);
        if (existing != null) {
            if (cache == nearby && nearby.table.get(index) == null) install(index, existing.page, nearby);
            return CompletableFuture.completedFuture(existing.page);
        }
        return pending.computeIfAbsent(index, key -> CompletableFuture.supplyAsync(() -> {
            try {
                Page page = decode(frames[key]);
                install(key, page, cache);
                return page;
            } catch (IOException e) {
                throw new UncheckedIOException("Cannot decode map page " + key, e);
            } finally {
                synchronized (this) { pending.remove(key); }
            }
        }, cache == distant || speculative ? BACKGROUND : DECODERS));
    }

    // Hysteresis avoids resizing on every GC. Distant reads can borrow nearby
    // hits but their own working set never grows above one fifth of the budget.
    synchronized void adjustBudget(long headroom, long maximum) {
        long low = Math.min(256L << 20, maximum / 8);
        if (headroom < low) budget = CAPACITY / 2;
        else if (headroom > 2 * low) budget = CAPACITY;
        distant.trim(budget / 5);
        nearby.trim(budget - distant.clock.size());
    }

    void refreshBudget() {
        Runtime rt = Runtime.getRuntime();
        adjustBudget(rt.maxMemory() - rt.totalMemory() + rt.freeMemory(), rt.maxMemory());
    }

    private synchronized void install(int index, Page page, Cache cache) {
        refreshBudget();
        if (cache == nearby && distant.table.get(index) != null) {
            distant.table.set(index, null);
            distant.clock.removeFirstOccurrence(index);
        }
        if (cache == distant) distant.trim(budget / 5 - 1);
        nearby.trim(budget - distant.clock.size() - 1);
        cache.table.set(index, new Entry(page));
        cache.clock.addLast(index);
    }
}
