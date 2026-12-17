package cc.thonly.reverie_dreams.fabric.datagen.generator;

import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/** One pack owns each final path once, including writes made by native providers. */
public final class ProviderOutputs {
    private final Map<Path, String> owners = new ConcurrentHashMap<>();

    public void add(FabricDataGenerator.Pack pack, FabricDataGenerator.Pack.Factory<?> factory) {
        pack.addProvider((FabricPackOutput output) -> wrap(factory.create(output), output));
    }

    public void add(FabricDataGenerator.Pack pack, FabricDataGenerator.Pack.RegistryDependentFactory<?> factory) {
        pack.addProvider((output, lookup) -> wrap(factory.create(output, lookup), output));
    }

    DataProvider wrap(DataProvider delegate, PackOutput output) {
        Path root = output.getOutputFolder().toAbsolutePath().normalize();
        return new DataProvider() {
            private final AtomicBoolean started = new AtomicBoolean();

            @Override public CompletableFuture<?> run(CachedOutput cache) {
                if (!started.compareAndSet(false, true)) {
                    return CompletableFuture.failedFuture(new IllegalStateException("Create a fresh pack to rerun " + getName()));
                }
                AtomicReference<RuntimeException> failure = new AtomicReference<>();
                CachedOutput checked = (path, bytes, hash) -> {
                    Path target = path.toAbsolutePath().normalize();
                    try {
                        if (!target.startsWith(root)) throw new IllegalStateException(getName() + " writes outside " + root + ": " + target);
                        String previous = owners.putIfAbsent(target, getName());
                        if (previous != null) throw new IllegalStateException("Duplicate generated path " + target + " owned by " + previous + " and " + getName());
                        cache.writeIfNeeded(path, bytes, hash);
                    } catch (IOException | RuntimeException error) {
                        RuntimeException contextual = new IllegalStateException(getName() + " failed to write " + target, error);
                        failure.compareAndSet(null, contextual);
                        throw contextual;
                    }
                };
                return delegate.run(checked).thenRun(() -> {
                    // Native writers may log an I/O exception; it must still fail the root task.
                    if (failure.get() != null) throw failure.get();
                });
            }

            @Override public String getName() { return delegate.getName(); }
        };
    }
}
