package cc.thonly.reverie_dreams.fabric.datagen.generator;

import com.google.common.hash.Hashing;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProviderOutputsTest {
    @TempDir Path root;

    private DataProvider writes(String owner, Path path, boolean swallowsFailure) {
        return new DataProvider() {
            @Override public CompletableFuture<?> run(CachedOutput cache) {
                return CompletableFuture.runAsync(() -> {
                    try { cache.writeIfNeeded(path, new byte[]{1}, Hashing.sha1().hashBytes(new byte[]{1})); }
                    catch (Exception failure) { if (!swallowsFailure) throw new CompletionException(failure); }
                });
            }
            @Override public String getName() { return owner; }
        };
    }

    @Test void differentProvidersCannotOwnTheSameFinalPathEvenWithEqualContent() {
        var guard = new ProviderOutputs();
        var output = new PackOutput(root);
        Path path = root.resolve("data/addon/recipe/nested/soup.json");
        guard.wrap(writes("first", path, false), output).run(CachedOutput.NO_CACHE).join();
        var error = assertThrows(CompletionException.class, () -> guard.wrap(writes("second", path, false), output).run(CachedOutput.NO_CACHE).join());
        assertTrue(error.getCause().getMessage().contains("second"));
    }

    @Test void swallowedWriteFailuresStillFailTheReturnedFuture() {
        var guard = new ProviderOutputs();
        var provider = guard.wrap(writes("broken", root.resolve("data/addon/value.json"), true), new PackOutput(root));
        CachedOutput brokenDisk = (path, bytes, hash) -> { throw new IOException("fixture disk failure"); };
        var failure = assertThrows(CompletionException.class, () -> provider.run(brokenDisk).join());
        assertTrue(failure.getCause().getMessage().contains("broken"));
    }

    @Test void pathEscapeAndReusingAProviderInstanceAreRejected() {
        var guard = new ProviderOutputs();
        var output = new PackOutput(root);
        assertThrows(CompletionException.class, () -> guard.wrap(writes("escape", root.resolve("../escape.json"), true), output).run(CachedOutput.NO_CACHE).join());
        var provider = guard.wrap(writes("once", root.resolve("data/addon/value.json"), false), output);
        provider.run(CachedOutput.NO_CACHE).join();
        assertThrows(CompletionException.class, () -> provider.run(CachedOutput.NO_CACHE).join());
    }
}
