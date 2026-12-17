package cc.thonly.reverie_dreams.fabric.datagen.generator;

import cc.thonly.reverie_dreams.data.gensokyo.GensokyoLandmark;
import cc.thonly.reverie_dreams.data.gensokyo.LandmarkKind;
import cc.thonly.reverie_dreams.fabric.util.DataProviderHelper;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviderKeys;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public abstract class AbstractGensokyoLandmarkProvider implements DataProvider {
    private final PackOutput.PathProvider paths;
    private final CompletableFuture<HolderLookup.Provider> registries;
    private final Map<Identifier, GensokyoLandmark> landmarks = new LinkedHashMap<>();

    protected AbstractGensokyoLandmarkProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        paths=output.createPathProvider(PackOutput.Target.DATA_PACK,"gensokyo_landmark");
        this.registries=registries;
    }

    protected abstract void configured();

    protected final void add(ResourceKey<GensokyoLandmark> key, LandmarkKind kind, int x, int z) {
        add(key,kind,x,z,Optional.empty());
    }

    protected final void add(ResourceKey<GensokyoLandmark> key, LandmarkKind kind, int x, int z, Optional<Integer> seaLevelOffset) {
        if(!key.isFor(BuiltInRegistryProviderKeys.GENSOKYO_LANDMARK))throw new IllegalArgumentException("Expected a landmark key: "+key);
        Identifier id=key.identifier();
        String translation="landmark."+id.getNamespace()+"."+id.getPath();
        GensokyoLandmark landmark=new GensokyoLandmark(landmarks.size()+1,kind,x,z,translation,Optional.of(translation+".note"),seaLevelOffset);
        DataProviderHelper.putUnique(landmarks,id,landmark,getName());
        BuiltInRegistryProviders.register(BuiltInRegistryProviders.GENSOKYO_LANDMARK,id,landmark);
    }

    @Override
    public final CompletableFuture<?> run(CachedOutput cache) {
        return registries.thenAcceptAsync(lookup->{configured();DataProviderHelper.writeEntries(cache,paths,landmarks,GensokyoLandmark.CODEC,lookup);});
    }

    @Override
    public String getName() { return "Gensokyo Landmark Provider"; }
}
