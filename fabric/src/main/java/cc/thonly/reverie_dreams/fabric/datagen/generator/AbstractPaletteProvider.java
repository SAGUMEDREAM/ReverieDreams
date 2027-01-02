package cc.thonly.reverie_dreams.fabric.datagen.generator;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.fabric.util.DataProviderHelper;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

public abstract class AbstractPaletteProvider implements DataProvider {
    private final PackOutput.PathProvider paths;
    private final CompletableFuture<HolderLookup.Provider> registries;

    protected AbstractPaletteProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        this.paths = output.createPathProvider(PackOutput.Target.DATA_PACK, "gensokyo");
        this.registries = registries;
    }

    protected abstract void generate(HolderLookup.Provider lookup, PaletteOutput output);

    @Override
    public final CompletableFuture<?> run(CachedOutput cache) {
        return registries.thenAcceptAsync(lookup -> generate(lookup, new PaletteOutput(cache)));
    }

    protected final class PaletteOutput {
        private final CachedOutput cache;
        private final Set<Identifier> written = new HashSet<>();

        private PaletteOutput(CachedOutput cache) {
            this.cache = cache;
        }

        public <T> void write(String name, Codec<T> codec, T palette) {
            Identifier id = ReverieDreams.id(name);
            if (!written.add(id)) {
                throw new IllegalArgumentException(getName() + " already owns palette " + id);
            }
            DataProviderHelper.write(cache, paths.json(id), codec, palette);
        }
    }

    public record ColorEntry(Identifier id, String color) {
        public static final Codec<ColorEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Identifier.CODEC.fieldOf("id").forGetter(ColorEntry::id),
                Codec.STRING.fieldOf("color").forGetter(ColorEntry::color)
        ).apply(instance, ColorEntry::new));
    }
}
