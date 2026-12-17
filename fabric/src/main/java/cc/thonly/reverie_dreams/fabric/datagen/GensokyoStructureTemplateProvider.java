package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.fabric.datagen.generator.AbstractStructureTemplateProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.nio.file.Files;
import java.util.concurrent.CompletableFuture;

/** Exports registry configuration from authored NBT and generates derived structures. */
public final class GensokyoStructureTemplateProvider extends AbstractStructureTemplateProvider {
    public GensokyoStructureTemplateProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void collectTemplates(Templates templates, HolderLookup.Provider registries) throws IOException {
        var directory = GensokyoTemplateSources.directory();
        try (var files = Files.list(directory)) {
            for (var file : files.filter(path -> path.getFileName().toString().endsWith(".nbt")).sorted().toList()) {
                String filename = file.getFileName().toString();
                String name = filename.substring(0, filename.length() - ".nbt".length());
                templates.authored(structureId(name), ReverieDreams.id(name), file);
            }
        }

        HumanVillageVariantTemplates.create(directory).forEach((name, template) ->
                templates.generated(structureId("human_village_" + name), template));
        OldCapitalTemplates.create(registries).forEach((name, template) -> templates.generated(structureId(name), template));
        templates.generated(structureId("furnace_access"), FurnaceAccessTemplate.create());
        templates.generated(structureId("chireiden_service_passage"), ChireidenHallTemplate.servicePassage());
        templates.imported(structureId("chireiden"), OldHellStructureTemplates::chireiden);
        templates.imported(structureId("nuclear_fusion_furnace"), OldHellStructureTemplates::furnace);
    }

    private static Identifier structureId(String name) {
        return ReverieDreams.id("gensokyo/" + name);
    }

    @Override
    public String getName() {
        return "Gensokyo structure registry configuration";
    }
}
