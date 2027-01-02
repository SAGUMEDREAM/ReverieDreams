package cc.thonly.reverie_dreams.compat.distanthorizons;

import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoGenerationPriority;
import org.junit.jupiter.api.Test;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GensokyoLodSchedulerTest {
    @Test void foregroundLoadingDefersLodWithoutOccupyingItsExecutor() throws Exception {
        var priority=new GensokyoGenerationPriority();priority.begin();
        try(var scheduler=new GensokyoLodScheduler(priority)){
            var started=new AtomicInteger();
            var result=scheduler.submit(()->{started.incrementAndGet();return CompletableFuture.completedFuture(null);});
            // Even while LOD waits for foreground, the executor can still process other callbacks.
            scheduler.executor().submit(()->{}).get(2,TimeUnit.SECONDS);
            assertEquals(0,started.get());assertFalse(result.isDone());
            priority.end();result.get(3,TimeUnit.SECONDS);assertEquals(1,started.get());
        }
    }
    @Test void onlyOneRegionRunsAndFailureDoesNotStarveLaterRegions() throws Exception {
        try(var scheduler=new GensokyoLodScheduler(new GensokyoGenerationPriority())){
            var gate=new CompletableFuture<Void>();var firstStarted=new CountDownLatch(1);var started=new AtomicInteger();
            var first=scheduler.submit(()->{firstStarted.countDown();return gate;});
            assertTrue(firstStarted.await(2,TimeUnit.SECONDS));
            var second=scheduler.submit(()->{started.incrementAndGet();return CompletableFuture.completedFuture(null);});
            scheduler.executor().submit(()->{}).get(2,TimeUnit.SECONDS);assertEquals(0,started.get());
            gate.completeExceptionally(new IllegalStateException("expected"));
            assertThrows(ExecutionException.class,()->first.get(2,TimeUnit.SECONDS));
            second.get(2,TimeUnit.SECONDS);assertEquals(1,started.get());
        }
    }
    @Test void closeCompletesQueuedRequestsAndNearbyChecksRespectChunkDistance() throws Exception {
        var priority=new GensokyoGenerationPriority();priority.players(new long[]{0x00000002ffffffffL},2);
        assertFalse(priority.beginNearby(2,2));assertTrue(priority.beginNearby(-3,4));
        var scheduler=new GensokyoLodScheduler(priority);
        var pending=scheduler.submit(()->CompletableFuture.completedFuture(null));
        scheduler.close();assertTrue(pending.isCompletedExceptionally());
        assertTrue(scheduler.submit(()->CompletableFuture.completedFuture(null)).isCompletedExceptionally());priority.end();
    }
    @Test void callerCancellationDoesNotOverlapAnActiveRegion() throws Exception {
        try(var scheduler=new GensokyoLodScheduler(new GensokyoGenerationPriority())){
            var gate=new CompletableFuture<Void>();var active=new CountDownLatch(1);var started=new AtomicInteger();
            var first=scheduler.submit(()->{active.countDown();return gate;});
            assertTrue(active.await(2,TimeUnit.SECONDS));
            var second=scheduler.submit(()->{started.incrementAndGet();return CompletableFuture.completedFuture(null);});
            first.cancel(false);
            scheduler.executor().submit(()->{}).get(2,TimeUnit.SECONDS);assertEquals(0,started.get());
            gate.complete(null);second.get(2,TimeUnit.SECONDS);assertEquals(1,started.get());
        }
    }
}
