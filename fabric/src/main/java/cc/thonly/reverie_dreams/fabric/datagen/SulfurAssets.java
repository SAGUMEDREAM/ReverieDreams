package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.fabric.datagen.entry.SoundDefinition;
import cc.thonly.reverie_dreams.fabric.util.DataProviderHelper;
import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Map;

import static cc.thonly.reverie_dreams.fabric.datagen.generator.AbstractImportedResourcesProvider.AUTHORED_JSON;

record SulfurAssets(Map<String, JsonElement> files, Map<String, SoundDefinition> sounds) {
    private static final String SOURCE = "/datagen/sulfur-26.2.json";
    private static final Codec<SulfurAssets> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(Codec.STRING, AUTHORED_JSON).fieldOf("files").forGetter(SulfurAssets::files),
            Codec.unboundedMap(Codec.STRING, SoundDefinition.CODEC).fieldOf("sounds").forGetter(SulfurAssets::sounds)
    ).apply(instance, SulfurAssets::new));

    static SulfurAssets read() {
        return DataProviderHelper.readResource(SulfurAssets.class, SOURCE, CODEC);
    }
}
