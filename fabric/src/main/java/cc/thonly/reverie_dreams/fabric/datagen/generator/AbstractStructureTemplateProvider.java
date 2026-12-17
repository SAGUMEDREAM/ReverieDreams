package cc.thonly.reverie_dreams.fabric.datagen.generator;

import cc.thonly.reverie_dreams.data.gensokyo.GensokyoAdventure;
import cc.thonly.reverie_dreams.data.gensokyo.GensokyoStructureMetadata;
import cc.thonly.reverie_dreams.fabric.datagen.GensokyoTemplateSources;
import cc.thonly.reverie_dreams.fabric.util.DataProviderHelper;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.Identifier;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public abstract class AbstractStructureTemplateProvider implements DataProvider {
    private static final String ADVENTURE_TAG = "reverie_adventure";
    private final PackOutput.PathProvider structures;
    private final PackOutput.PathProvider metadata;
    private final PackOutput.PathProvider adventures;
    private final CompletableFuture<HolderLookup.Provider> registries;

    protected AbstractStructureTemplateProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        this.structures = output.createPathProvider(PackOutput.Target.DATA_PACK, "structure");
        this.metadata = output.createPathProvider(PackOutput.Target.DATA_PACK, "gensokyo_structure_metadata");
        this.adventures = output.createPathProvider(PackOutput.Target.DATA_PACK, "gensokyo_adventure");
        this.registries = registries;
    }

    protected abstract void collectTemplates(Templates templates, HolderLookup.Provider registries) throws IOException;

    @Override
    public final CompletableFuture<?> run(CachedOutput cache) {
        return registries.thenAcceptAsync(lookup -> {
            var templates = new Templates();
            try {
                collectTemplates(templates, lookup);
                for (var entry : templates.entries.entrySet()) {
                    writeTemplate(cache, entry.getKey(), entry.getValue());
                }
            } catch (IOException error) {
                throw new IllegalStateException("Could not generate " + getName(), error);
            }
        });
    }

    private void writeTemplate(CachedOutput cache, Identifier id, Template source) {
        try {
            CompoundTag template = source.reader.read();
            String fingerprint = GensokyoTemplateSources.fingerprint(template);
            var metadataTag = template.getCompoundOrEmpty(GensokyoTemplateSources.METADATA_TAG);
            if (source.kind != Kind.AUTHORED) {
                metadataTag.putString("content_sha256", fingerprint);
                if (source.kind == Kind.IMPORTED) {
                    metadataTag.putString("template_sha256", fingerprint);
                }
            }
            var structureMetadata = GensokyoStructureMetadata.CODEC.parse(NbtOps.INSTANCE, metadataTag).getOrThrow()
                    .withFingerprint(fingerprint);
            if (source.kind != Kind.AUTHORED) {
                var bytes = new ByteArrayOutputStream();
                NbtIo.writeCompressed(template, bytes);
                DataProviderHelper.write(cache, structures.file(id, "nbt"), bytes.toByteArray());
            }
            DataProviderHelper.write(cache, metadata.json(id), GensokyoStructureMetadata.CODEC, structureMetadata);
            if (source.adventureId != null && template.contains(ADVENTURE_TAG)) {
                var adventure = GensokyoAdventure.CODEC.parse(NbtOps.INSTANCE,
                        template.getCompoundOrEmpty(ADVENTURE_TAG)).getOrThrow();
                DataProviderHelper.write(cache, adventures.json(source.adventureId), GensokyoAdventure.CODEC, adventure);
            }
        } catch (IOException | RuntimeException error) {
            throw new IllegalStateException("Could not export " + source.kind + " structure " + id, error);
        }
    }

    public static final class Templates {
        private final Map<Identifier, Template> entries = new LinkedHashMap<>();

        public void authored(Identifier id, Identifier adventureId, Path file) {
            add(id, new Template(() -> GensokyoTemplateSources.read(file), Kind.AUTHORED, adventureId));
        }

        public void generated(Identifier id, CompoundTag template) {
            add(id, new Template(() -> template, Kind.GENERATED, null));
        }

        public void imported(Identifier id, TemplateReader reader) {
            add(id, new Template(reader, Kind.IMPORTED, null));
        }

        private void add(Identifier id, Template template) {
            if (entries.putIfAbsent(id, template) != null) {
                throw new IllegalArgumentException("Duplicate Gensokyo structure output id: " + id);
            }
        }
    }

    @FunctionalInterface
    public interface TemplateReader {
        CompoundTag read() throws IOException;
    }

    private enum Kind { AUTHORED, GENERATED, IMPORTED }

    private record Template(TemplateReader reader, Kind kind, Identifier adventureId) {}
}
