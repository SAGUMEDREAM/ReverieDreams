package cc.thonly.reverie_dreams.fabric.datagen.generator;

import cc.thonly.reverie_dreams.fabric.util.DataProviderHelper;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.equipment.EquipmentAsset;

import java.util.HashMap;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

@Environment(value = EnvType.CLIENT)
public abstract class AbstractEquipmentAssetProvider implements DataProvider {
    public final FabricPackOutput output;
    public final CompletableFuture<HolderLookup.Provider> future;

    public AbstractEquipmentAssetProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> future) {
        this.output = output;
        this.future = future;
    }

    protected abstract void bootstrap(BiConsumer<ResourceKey<EquipmentAsset>, EquipmentClientInfo> consumer);

    protected EquipmentClientInfo createHumanoidOnlyModel(String id) {
        return EquipmentClientInfo.builder().addHumanoidLayers(Identifier.withDefaultNamespace(id)).build();
    }

    protected EquipmentClientInfo createHumanoidAndHorseModel(String id) {
        return EquipmentClientInfo.builder().addHumanoidLayers(Identifier.withDefaultNamespace(id)).addLayers(EquipmentClientInfo.LayerType.HORSE_BODY, EquipmentClientInfo.Layer.leatherDyeable(Identifier.withDefaultNamespace(id), false)).build();
    }

    protected EquipmentClientInfo createHumanoidOnlyModel(Identifier id) {
        return EquipmentClientInfo.builder().addHumanoidLayers(id).build();
    }

    protected EquipmentClientInfo createHumanoidAndHorseModel(Identifier id) {
        return EquipmentClientInfo.builder().addHumanoidLayers(id).addLayers(EquipmentClientInfo.LayerType.HORSE_BODY, EquipmentClientInfo.Layer.leatherDyeable(id, false)).build();
    }

    @Override
    public CompletableFuture<?> run(CachedOutput writer) {
        return CompletableFuture.runAsync(() -> {
            var models = new HashMap<Identifier, EquipmentClientInfo>();
            bootstrap((key, model) -> {
                if (models.putIfAbsent(key.identifier(), model) != null) {
                    throw new IllegalStateException("Duplicate equipment asset " + key.identifier());
                }
            });
            DataProviderHelper.writeEntries(writer, output.createPathProvider(PackOutput.Target.RESOURCE_PACK, "equipment"),
                    models, EquipmentClientInfo.CODEC);
        });
    }


    @Override
    public String getName() {
        return "Equipment Asset Definitions";
    }
}
