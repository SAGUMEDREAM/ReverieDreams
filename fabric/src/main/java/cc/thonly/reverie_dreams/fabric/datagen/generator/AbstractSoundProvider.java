package cc.thonly.reverie_dreams.fabric.datagen.generator;

import cc.thonly.reverie_dreams.fabric.datagen.entry.SoundDefinition;
import cc.thonly.reverie_dreams.fabric.util.DataProviderHelper;
import cc.thonly.reverie_dreams.sound.JukeBoxEntry;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public abstract class AbstractSoundProvider implements DataProvider {
    private static final Codec<Map<String, SoundDefinition>> CODEC = Codec.unboundedMap(Codec.STRING, SoundDefinition.CODEC);
    private final FabricPackOutput output;
    private final Map<String, Map<String, SoundDefinition>> soundsByNamespace = new LinkedHashMap<>();

    protected AbstractSoundProvider(FabricPackOutput output) {
        this.output = output;
    }

    @Override
    public final CompletableFuture<?> run(CachedOutput writer) {
        return CompletableFuture.runAsync(() -> {
            configured();
            soundsByNamespace.forEach((namespace, events) -> {
                var path = Identifier.fromNamespaceAndPath(namespace, "sounds.json")
                        .resolveAgainst(output.getOutputFolder(PackOutput.Target.RESOURCE_PACK));
                DataProviderHelper.write(writer, path, CODEC, events);
            });
        });
    }

    protected void add(Identifier id, SoundDefinition entry) {
        var events = soundsByNamespace.computeIfAbsent(id.getNamespace(), ignored -> new LinkedHashMap<>());
        if (events.putIfAbsent(id.getPath(), entry) != null) {
            throw new IllegalArgumentException("Duplicate sound definition " + id);
        }
    }

    protected void addSoundEvent(SoundEvent soundEvent) {
        Identifier id = soundEvent.location();
        add(id, SoundDefinition.file(id.toLanguageKey("sound"), id.toString()));
    }

    protected void addRecord(JukeBoxEntry entry) {
        Identifier id = entry.getEntryByProvider().soundEvent().value().location();
        add(id, SoundDefinition.namedFile(id.toLanguageKey("sound"), id.toString()));
    }

    protected abstract void configured();

    @Override
    public String getName() {
        return "Sounds JSON Provider";
    }
}
