package cc.thonly.reverie_dreams.compat.distanthorizons;

import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoGenerationPriority;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoLodWorker;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/** One in-flight LOD region, low priority, and no new dispatch during foreground loading. */
final class GensokyoLodScheduler implements AutoCloseable {
    private final GensokyoGenerationPriority priority;
    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(GensokyoLodWorker::new);
    private final Set<CompletableFuture<Void>> pending = new HashSet<>();
    private CompletableFuture<Void> tail = CompletableFuture.completedFuture(null);
    private boolean closed;

    GensokyoLodScheduler(GensokyoGenerationPriority priority) { this.priority = priority; }
    ExecutorService executor() { return executor; }

    synchronized CompletableFuture<Void> submit(Supplier<CompletableFuture<Void>> work) {
        if (closed) return CompletableFuture.failedFuture(new CancellationException("LOD scheduler closed"));
        var result = new CompletableFuture<Void>();
        // Cancelling the caller's result must not let another region overlap work still running.
        var finished = new CompletableFuture<Void>();
        pending.add(result);
        tail.handle((ignored, failure) -> null).thenRun(() -> dispatch(work, result, finished));
        tail = finished;
        result.whenComplete((ignored, failure) -> { synchronized (this) { pending.remove(result); } });
        return result;
    }

    private synchronized void dispatch(Supplier<CompletableFuture<Void>> work, CompletableFuture<Void> result, CompletableFuture<Void> finished) {
        if (closed || result.isDone()) { finished.complete(null); return; }
        executor.schedule(() -> {
            if (priority.busy()) { dispatch(work, result, finished); return; }
            synchronized (this) { if (closed || result.isDone()) { finished.complete(null); return; } }
            try {
                work.get().whenComplete((ignored, failure) -> {
                    if (failure == null) result.complete(null); else result.completeExceptionally(failure);
                    finished.complete(null);
                });
            } catch (Throwable failure) { result.completeExceptionally(failure); finished.complete(null); }
        }, priority.busy() ? 50 : 0, TimeUnit.MILLISECONDS);
    }

    @Override public synchronized void close() {
        closed = true;
        for (var future : Set.copyOf(pending)) future.completeExceptionally(new CancellationException("LOD scheduler closed"));
        executor.shutdownNow();
    }
}
