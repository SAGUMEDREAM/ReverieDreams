package cc.thonly.reverie_dreams.world.gensokyo.gen;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GensokyoPreparationTest {
    @Test
    void generationRunsUnscheduledPreparationAndCachesItsResult() {
        var calls = new AtomicInteger();
        var result = new Object();
        var preparation = new GensokyoPreparation<>(() -> {
            calls.incrementAndGet();
            return result;
        });
        assertFalse(preparation.future().isDone());
        assertSame(result, preparation.join());
        assertSame(result, preparation.join());
        assertSame(result, preparation.future().join());
        assertEquals(1, calls.get());
    }

    @Test
    void generationCanClaimQueuedWorkWithoutWaitingForItsExecutor() {
        var queue = new ArrayList<Runnable>();
        var calls = new AtomicInteger();
        var preparation = new GensokyoPreparation<>(calls::incrementAndGet);
        var future = preparation.start(queue::add);
        assertSame(future, preparation.start(queue::add));
        assertFalse(future.isDone());
        assertEquals(1, queue.size());
        assertEquals(1, preparation.join());
        queue.forEach(Runnable::run);
        assertEquals(1, future.join());
        assertEquals(1, calls.get(), "The queued copy must not compile again");
    }

    @Test
    void singleOccupiedWorkerCanFinishPreparationQueuedBehindIt() throws Exception {
        var executor = Executors.newSingleThreadExecutor(Thread.ofPlatform().daemon().factory());
        try {
            var preparation = new GensokyoPreparation<>(() -> "ready");
            var generation = executor.submit(() -> {
                preparation.start(executor);
                return preparation.join();
            });
            assertEquals("ready", generation.get(5, TimeUnit.SECONDS));
        } finally {
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));
        }
    }

    @Test
    void saturatedWorkersShareOnePreparation() throws Exception {
        int workers = 4;
        var executor = Executors.newFixedThreadPool(workers, Thread.ofPlatform().daemon().factory());
        var entered = new CountDownLatch(workers);
        var calls = new AtomicInteger();
        var result = new Object();
        var preparation = new GensokyoPreparation<>(() -> {
            calls.incrementAndGet();
            return result;
        });
        try {
            var generations = new ArrayList<Future<Object>>();
            for (int i = 0; i < workers; i++) {
                generations.add(executor.submit(() -> {
                    entered.countDown();
                    if (!entered.await(5, TimeUnit.SECONDS))
                        throw new IllegalStateException("Workers did not enter generation");
                    preparation.start(executor);
                    return preparation.join();
                }));
            }
            for (var generation : generations)
                assertSame(result, generation.get(5, TimeUnit.SECONDS));
            assertEquals(1, calls.get());
        } finally {
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));
        }
    }

    @Test
    void generationWaitsForAlreadyRunningPreparationWithoutDuplicatingIt() throws Exception {
        var executor = Executors.newFixedThreadPool(2, Thread.ofPlatform().daemon().factory());
        var entered = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var calls = new AtomicInteger();
        var preparation = new GensokyoPreparation<>(() -> {
            calls.incrementAndGet();
            entered.countDown();
            try {
                if (!release.await(5, TimeUnit.SECONDS))
                    throw new IllegalStateException("Preparation was not released");
            } catch (InterruptedException failure) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(failure);
            }
            return "ready";
        });
        try {
            var future = preparation.start(executor);
            assertTrue(entered.await(5, TimeUnit.SECONDS));
            var generation = executor.submit(preparation::join);
            release.countDown();
            assertEquals("ready", generation.get(5, TimeUnit.SECONDS));
            assertEquals("ready", future.join());
            assertEquals(1, calls.get());
        } finally {
            release.countDown();
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));
        }
    }

    @Test
    void backgroundPreparationStillRunsWithoutGeneration() {
        var queue = new ArrayList<Runnable>();
        var preparation = new GensokyoPreparation<>(() -> "blueprint");
        var future = preparation.start(queue::add);
        assertFalse(future.isDone());
        queue.getFirst().run();
        assertEquals("blueprint", future.join());
    }

    @Test
    void failedPreparationPropagatesToBothCallersAndIsNotRetried() {
        var calls = new AtomicInteger();
        var failure = new IllegalStateException("Invalid template");
        var preparation = new GensokyoPreparation<>(() -> {
            calls.incrementAndGet();
            throw failure;
        });
        var queue = new ArrayList<Runnable>();
        var future = preparation.start(queue::add);
        assertSame(failure, assertThrows(CompletionException.class, preparation::join).getCause());
        assertSame(failure, assertThrows(CompletionException.class, future::join).getCause());
        queue.getFirst().run();
        assertSame(failure, assertThrows(CompletionException.class, preparation::join).getCause());
        assertEquals(1, calls.get());
    }

    @Test
    void rejectedPreparationFailsInsteadOfLeavingAnUnfinishedFuture() {
        var calls = new AtomicInteger();
        var failure = new RejectedExecutionException("Executor stopped");
        var preparation = new GensokyoPreparation<>(calls::incrementAndGet);
        var future = preparation.start(task -> { throw failure; });
        assertTrue(future.isDone());
        assertSame(failure, assertThrows(CompletionException.class, future::join).getCause());
        assertSame(failure, assertThrows(CompletionException.class, preparation::join).getCause());
        assertEquals(0, calls.get());
    }
}
