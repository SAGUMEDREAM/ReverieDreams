package cc.thonly.reverie_dreams.fabric.datagen.generator;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.tags.TagAppender;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.ai.village.poi.PoiType;

import java.util.concurrent.CompletableFuture;

public abstract class AbstractPointOfInterestTypeTagProvider extends FabricTagsProvider<PoiType> {
    protected AbstractPointOfInterestTypeTagProvider(FabricPackOutput output,
                                                      CompletableFuture<HolderLookup.Provider> registriesFuture) {
        super(output, Registries.POINT_OF_INTEREST_TYPE, registriesFuture);
    }

    protected TagAppender<PoiType, PoiType> valueLookupBuilder(TagKey<PoiType> tag) {
        return TagAppender.<PoiType>forBuilder(getOrCreateRawBuilder(tag))
                .map(value -> BuiltInRegistries.POINT_OF_INTEREST_TYPE.getResourceKey(value)
                        .orElseThrow(() -> new IllegalArgumentException("Unregistered POI in " + tag + ": " + value)));
    }
}
