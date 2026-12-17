package cc.thonly.reverie_dreams.fabric.datagen.generator;

import cc.thonly.reverie_dreams.fabric.util.DataProviderHelper;
import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.client.renderer.item.ClientItem;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/** Keeps standalone item definitions in the same lifecycle as registered models. */
public abstract class AbstractModelProvider extends FabricModelProvider {
    private final PackOutput.PathProvider itemPaths;

    protected AbstractModelProvider(FabricPackOutput output) {
        super(output);
        itemPaths = output.createPathProvider(PackOutput.Target.RESOURCE_PACK, "items");
    }

    protected abstract void standaloneModels(Map<Identifier, ClientItem> models);

    protected static void addStandaloneModel(Map<Identifier, ClientItem> models, Identifier id, ClientItem model) {
        DataProviderHelper.putUnique(models, id, model, "Standalone item definitions");
    }

    protected static void addStandaloneModels(Map<Identifier, ClientItem> target, Map<Identifier, ClientItem> models) {
        models.forEach((id, model) -> addStandaloneModel(target, id, model));
    }

    @Override
    public final CompletableFuture<?> run(CachedOutput cache) {
        Map<Identifier, ClientItem> models = new LinkedHashMap<>();
        standaloneModels(models);
        return CompletableFuture.allOf(super.run(cache), CompletableFuture.runAsync(() ->
                DataProviderHelper.writeEntries(cache, itemPaths, models, ClientItem.CODEC)));
    }
}
