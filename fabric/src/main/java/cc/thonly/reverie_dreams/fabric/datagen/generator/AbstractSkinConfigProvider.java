package cc.thonly.reverie_dreams.fabric.datagen.generator;

import cc.thonly.reverie_dreams.data.skin.SkinConfig;
import cc.thonly.reverie_dreams.data.skin.SkinType;
import cc.thonly.reverie_dreams.fabric.util.DataProviderHelper;
import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviderKeys;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

public abstract class AbstractSkinConfigProvider implements DataProvider {
    public final FabricPackOutput output;
    public final CompletableFuture<HolderLookup.Provider> future;
    private final Map<Identifier, SkinConfig> configList = new Object2ObjectLinkedOpenHashMap<>();

    public AbstractSkinConfigProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> future) {
        this.output = output;
        this.future = future;
    }

    public abstract void configured(HolderLookup.Provider provider);

    protected void addConfig(Identifier id, SkinConfig config) {
        DataProviderHelper.putUnique(configList, id, config, getName());
    }

    protected void addConfig(ResourceKey<SkinConfig> key, SkinConfig config) {
        if (!key.isFor(BuiltInRegistryProviderKeys.SKIN_CONFIG)) {
            throw new IllegalArgumentException("Expected a skin config key: " + key);
        }
        addConfig(key.identifier(), config);
    }

    protected void addConfig(SkinType skin, SkinConfig config) {
        addConfig(skin.getId(), config);
    }

    @Override
    public CompletableFuture<?> run(CachedOutput writer) {
        return this.future.thenAcceptAsync(provider->{
            this.configured(provider);
            var paths = output.createPathProvider(PackOutput.Target.DATA_PACK, "skin_config");
            configList.forEach((id, config) -> {
                config.bindRegistryKey(id);
                DataProviderHelper.write(writer, paths.json(id), SkinConfig.CODEC, config, provider);
            });
        });
    }


    @Override
    public String getName() {
        return "Skin config";
    }
}
