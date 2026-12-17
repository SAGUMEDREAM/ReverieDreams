package cc.thonly.reverie_dreams.fabric.datagen.generator;

import cc.thonly.reverie_dreams.data.CraftingConflict;
import cc.thonly.reverie_dreams.fabric.util.DataProviderHelper;
import java.util.LinkedHashMap;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

public abstract class AbstractCraftingConflictProvider implements DataProvider {
    public final FabricPackOutput output;
    public final CompletableFuture<HolderLookup.Provider> future;
    private final Map<Identifier, CraftingConflict> registries = new LinkedHashMap<>();

    public AbstractCraftingConflictProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> future) {
        this.output = output;
        this.future = future;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput writer) {
        return future.thenAcceptAsync(provider -> {
            this.configured();
            DataProviderHelper.writeEntries(writer, output.createPathProvider(PackOutput.Target.DATA_PACK, "crafting_conflict"),
                    this.registries, CraftingConflict.CODEC, provider);
        });
    }

    protected AbstractCraftingConflictProvider registerEntry(CraftingConflict craftingConflict) {
        var id = BuiltInRegistries.ITEM.getKey(craftingConflict.getItem());
        id = Identifier.fromNamespaceAndPath(id.getNamespace(), id.getPath().replaceAll("/", "-"));
        return this.registerEntry(id, craftingConflict);
    }

    protected AbstractCraftingConflictProvider registerEntry(Identifier key, CraftingConflict craftingConflict) {
        DataProviderHelper.putUnique(registries, key, craftingConflict, getName());
        return this;
    }

    protected abstract void configured();

}
