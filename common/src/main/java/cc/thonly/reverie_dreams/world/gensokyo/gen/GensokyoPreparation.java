package cc.thonly.reverie_dreams.world.gensokyo.gen;

import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.FutureTask;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

/**
 * One preparation shared by background maintenance and synchronous generation.
 * A generation worker runs queued work itself rather than waiting for a free
 * worker on the very executor it occupies. FutureTask arbitrates concurrent runs.
 */
final class GensokyoPreparation<T> {
    private final CompletableFuture<T> future = new CompletableFuture<>();
    private final AtomicBoolean scheduled = new AtomicBoolean();
    private final FutureTask<T> task;

    GensokyoPreparation(Supplier<T> supplier) {
        task = new FutureTask<>(supplier::get) {
            @Override
            protected void done() {
                try {
                    future.complete(get());
                } catch (ExecutionException failure) {
                    future.completeExceptionally(failure.getCause());
                } catch (InterruptedException failure) {
                    Thread.currentThread().interrupt();
                    future.completeExceptionally(failure);
                } catch (CancellationException failure) {
                    future.cancel(false);
                }
            }
        };
    }

    CompletableFuture<T> future() {
        return future;
    }

    CompletableFuture<T> start(Executor executor) {
        if (scheduled.compareAndSet(false, true)) {
            try {
                executor.execute(task);
            } catch (RuntimeException failure) {
                future.completeExceptionally(failure);
                task.cancel(false);
            }
        }
        return future;
    }

    T join() {
        task.run();
        return future.join();
    }
}
