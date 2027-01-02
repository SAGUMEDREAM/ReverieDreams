package cc.thonly.reverie_dreams.world.gensokyo.update;

import com.google.gson.JsonObject;
import com.sun.nio.file.ExtendedOpenOption;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.nio.channels.FileChannel;
import java.nio.file.AccessDeniedException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class StructureUpdateStorageTest {
    @TempDir Path directory;

    private Path target() { return directory.resolve("ledger.json"); }
    private Path pending() { return directory.resolve("ledger.json.writing"); }

    private void prepare() throws IOException {
        Files.writeString(target(), "old ledger");
        Files.writeString(pending(), "new ledger");
    }

    private void assertRetained() throws IOException {
        assertEquals("old ledger", Files.readString(target()));
        assertEquals("new ledger", Files.readString(pending()));
    }

    @Test
    void jsonReplacementPersistsCompleteDataAndConsumesTemporaryFile() throws IOException {
        var old = new JsonObject();
        old.addProperty("version", 1);
        StructureUpdateStorage.writeJson(target(), old);
        var next = new JsonObject();
        next.addProperty("version", 2);
        next.addProperty("name", "new structure");
        StructureUpdateStorage.writeJson(target(), next);
        assertEquals(next, StructureUpdateStorage.readJson(target()));
        assertFalse(Files.exists(pending()));
    }

    @Test
    void transientDenialRetriesTheSameAtomicReplacementWithoutDeletingOldData() throws IOException {
        prepare();
        var attempts = new AtomicInteger();
        var waits = new ArrayList<Long>();
        StructureUpdateStorage.move(pending(), target(), (from, to, options) -> {
            assertRetained();
            assertEquals(List.of(StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING), List.of(options));
            if (attempts.incrementAndGet() < 3) throw new AccessDeniedException(from.toString(), to.toString(), "busy");
            Files.move(from, to, options);
        }, waits::add);
        assertEquals(3, attempts.get());
        assertEquals(List.of(5L, 10L), waits);
        assertEquals("new ledger", Files.readString(target()));
        assertFalse(Files.exists(pending()));
    }

    @Test
    void persistentDenialHasBoundedAttemptsAndRetainsBothFiles() throws IOException {
        prepare();
        var attempts = new AtomicInteger();
        var waits = new ArrayList<Long>();
        var denied = new AccessDeniedException(pending().toString(), target().toString(), "busy");
        assertSame(denied, assertThrows(AccessDeniedException.class, () ->
                StructureUpdateStorage.move(pending(), target(), (from, to, options) -> {
                    attempts.incrementAndGet();
                    assertRetained();
                    throw denied;
                }, waits::add)));
        assertEquals(3, attempts.get());
        assertEquals(List.of(5L, 10L), waits);
        assertRetained();
    }

    @Test
    void windowsReplacementSucceedsAfterAnActualDenyDeleteHandleCloses() throws IOException {
        assumeTrue(System.getProperty("os.name").startsWith("Windows"));
        prepare();
        var waits = new ArrayList<Long>();
        try (var blocker = FileChannel.open(target(), StandardOpenOption.READ, ExtendedOpenOption.NOSHARE_DELETE)) {
            StructureUpdateStorage.move(pending(), target(), Files::move, millis -> {
                waits.add(millis);
                assertDoesNotThrow(this::assertRetained);
                assertDoesNotThrow(blocker::close);
            });
        }
        assertEquals(List.of(5L), waits);
        assertEquals("new ledger", Files.readString(target()));
        assertFalse(Files.exists(pending()));
    }

    @Test
    void windowsPersistentDenyDeleteHandleLeavesOldLedgerAndCompletePendingJson() throws IOException {
        assumeTrue(System.getProperty("os.name").startsWith("Windows"));
        prepare();
        var next = new JsonObject();
        next.addProperty("version", 2);
        try (var blocker = FileChannel.open(target(), StandardOpenOption.READ, ExtendedOpenOption.NOSHARE_DELETE)) {
            assertThrows(AccessDeniedException.class, () -> StructureUpdateStorage.writeJson(target(), next));
            assertEquals("old ledger", Files.readString(target()));
            assertEquals(next, StructureUpdateStorage.readJson(pending()));
        }
    }

    @Test
    void otherIoFailuresAreNotRetriedOrSwallowed() throws IOException {
        prepare();
        var attempts = new AtomicInteger();
        var failure = new IOException("disk write failure");
        assertSame(failure, assertThrows(IOException.class, () ->
                StructureUpdateStorage.move(pending(), target(), (from, to, options) -> {
                    attempts.incrementAndGet();
                    throw failure;
                }, millis -> fail("non-access errors must not wait"))));
        assertEquals(1, attempts.get());
        assertRetained();
    }

    @Test
    void unsupportedAtomicMoveKeepsExistingFallbackAndRetriesItsAccessDenial() throws IOException {
        prepare();
        var calls = new ArrayList<List<CopyOption>>();
        var waits = new ArrayList<Long>();
        StructureUpdateStorage.move(pending(), target(), (from, to, options) -> {
            calls.add(List.of(options));
            if (List.of(options).contains(StandardCopyOption.ATOMIC_MOVE))
                throw new AtomicMoveNotSupportedException(from.toString(), to.toString(), "unsupported");
            if (calls.size() == 2) throw new AccessDeniedException(to.toString());
            assertRetained();
            Files.move(from, to, options);
        }, waits::add);
        assertEquals(List.of(
                List.of(StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING),
                List.of(StandardCopyOption.REPLACE_EXISTING),
                List.of(StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING),
                List.of(StandardCopyOption.REPLACE_EXISTING)), calls);
        assertEquals(List.of(5L), waits);
        assertEquals("new ledger", Files.readString(target()));
        assertFalse(Files.exists(pending()));
    }

    @Test
    void interruptionStopsRetriesAndPreservesInterruptStatusAndBothFiles() throws IOException {
        prepare();
        var attempts = new AtomicInteger();
        var denied = new AccessDeniedException(target().toString());
        try {
            var failure = assertThrows(InterruptedIOException.class, () ->
                    StructureUpdateStorage.move(pending(), target(), (from, to, options) -> {
                        attempts.incrementAndGet();
                        throw denied;
                    }, millis -> { throw new InterruptedException("stop"); }));
            assertTrue(Thread.currentThread().isInterrupted());
            assertInstanceOf(InterruptedException.class, failure.getCause());
            assertArrayEquals(new Throwable[]{denied}, failure.getSuppressed());
            assertEquals(1, attempts.get());
        } finally {
            Thread.interrupted();
        }
        assertRetained();
    }

    @Test
    void alreadyInterruptedThreadDoesNotStartAReplacement() throws IOException {
        prepare();
        try {
            Thread.currentThread().interrupt();
            assertThrows(InterruptedIOException.class, () ->
                    StructureUpdateStorage.move(pending(), target(),
                            (from, to, options) -> fail("cancelled operation must not move"),
                            millis -> fail("cancelled operation must not wait")));
            assertTrue(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted();
        }
        assertRetained();
    }
}
