package cc.thonly.reverie_dreams.fabric.datagen.generator;

import cc.thonly.reverie_dreams.fabric.util.DataProviderHelper;
import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

public abstract class AbstractImportedResourcesProvider implements DataProvider {
    public static final Codec<JsonElement> AUTHORED_JSON = Codec.PASSTHROUGH.xmap(
            dynamic -> dynamic.convert(JsonOps.INSTANCE).getValue(), json -> new Dynamic<>(JsonOps.INSTANCE, json));
    protected static final Codec<Map<String, JsonElement>> MANIFEST = Codec.unboundedMap(Codec.STRING, AUTHORED_JSON);

    private final FabricPackOutput output;

    protected AbstractImportedResourcesProvider(FabricPackOutput output) {
        this.output = output;
    }

    protected abstract void importResources(BiConsumer<String, JsonElement> sink);

    @Override
    public final CompletableFuture<?> run(CachedOutput cache) {
        return CompletableFuture.runAsync(() -> {
            Map<Path, JsonElement> entries = new LinkedHashMap<>();
            importResources((relative, value) -> {
                Path target = Path.of(relative);
                if (target.isAbsolute() || !target.normalize().equals(target) || target.getNameCount() < 3
                        || !(target.startsWith("assets") || target.startsWith("data"))
                        || !target.getFileName().toString().endsWith(".json")) {
                    throw new IllegalArgumentException("Invalid resource path in " + getName() + ": " + relative);
                }
                if (entries.putIfAbsent(target, value) != null) {
                    throw new IllegalArgumentException("Duplicate resource path in " + getName() + ": " + relative);
                }
            });
            Path root = output.getOutputFolder();
            entries.forEach((path, value) -> DataProviderHelper.write(cache, root.resolve(path), AUTHORED_JSON, value));
        });
    }
}
