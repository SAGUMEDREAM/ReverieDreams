package cc.thonly.reverie_dreams.fabric.datagen.generator;

import cc.thonly.reverie_dreams.fabric.util.DataProviderHelper;
import java.util.LinkedHashMap;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.JukeboxSong;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

public abstract class AbstractJukeboxProvider implements DataProvider {
    public final FabricPackOutput output;
    public final CompletableFuture<HolderLookup.Provider> future;
    private final Map<Identifier, JukeboxSong> registries = new LinkedHashMap<>();

    public AbstractJukeboxProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> future) {
        this.output = output;
        this.future = future;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput writer) {
        return this.future.thenAcceptAsync((provider) -> {
            this.configured(provider);
            DataProviderHelper.writeEntries(writer, output.createRegistryElementsPathProvider(Registries.JUKEBOX_SONG),
                    this.registries, JukeboxSong.DIRECT_CODEC, provider);
        });
    }

    public JukeboxSong add(Identifier id, JukeboxSong song) {
        return add(ResourceKey.create(Registries.JUKEBOX_SONG, id), song);
    }

    public JukeboxSong add(ResourceKey<JukeboxSong> key, JukeboxSong song) {
        if (!key.isFor(Registries.JUKEBOX_SONG)) {
            throw new IllegalArgumentException("Expected a jukebox song key: " + key);
        }
        return DataProviderHelper.putUnique(registries, key.identifier(), song, getName());
    }

    public abstract void configured(HolderLookup.Provider provider);


    @Override
    public String getName() {
        return "Jukebox Song JSON Provider";
    }
}
