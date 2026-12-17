package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.fabric.datagen.generator.AbstractImportedResourcesProvider;
import com.google.gson.JsonElement;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;

import java.util.function.BiConsumer;

/** Original Mojang spike geometry and its authored item display; standard resources use native builders. */
public final class SulfurDataProvider extends AbstractImportedResourcesProvider {
    public SulfurDataProvider(FabricPackOutput output) {
        super(output);
    }

    @Override
    protected void importResources(BiConsumer<String, JsonElement> sink) {
        SulfurAssets.read().files().forEach((path, model) -> {
            if (!path.matches("assets/reverie_dreams/models/(block/sulfur_spike_[a-z_]+|item/sulfur_spike)[.]json")) {
                throw new IllegalArgumentException("Unexpected Sulfur asset path " + path);
            }
            sink.accept(path, model);
        });
    }

    @Override
    public String getName() {
        return "26.2 decorative sulfur assets";
    }
}
