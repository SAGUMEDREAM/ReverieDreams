package cc.thonly.reverie_dreams.fabric.datagen.generator;

import cc.thonly.reverie_dreams.fabric.util.DataProviderHelper;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;

public abstract class AbstractCodecProvider<T> implements DataProvider {
    private final Path path;
    private final Codec<T> codec;

    protected AbstractCodecProvider(FabricPackOutput output, PackOutput.Target target, String directory,
                                    Identifier id, Codec<T> codec) {
        this.path = directory.isEmpty()
                ? id.withSuffix(".json").resolveAgainst(output.getOutputFolder(target))
                : output.createPathProvider(target, directory).json(id);
        this.codec = codec;
    }

    protected abstract T createData() throws IOException;

    @Override
    public final CompletableFuture<?> run(CachedOutput cache) {
        return CompletableFuture.runAsync(() -> {
            try {
                DataProviderHelper.write(cache, path, codec, createData());
            } catch (IOException error) {
                throw new IllegalStateException("Could not generate " + getName() + " at " + path, error);
            }
        });
    }
}
