package cc.thonly.reverie_dreams.fabric.datagen.generator;

import cc.thonly.reverie_dreams.data.BeverageProperty;
import cc.thonly.reverie_dreams.fabric.util.DataProviderHelper;
import cc.thonly.reverie_dreams.registry.content.BeverageProperties;
import cc.thonly.reverie_dreams.util.IdCompletableFuture;
import cc.thonly.reverie_dreams.util.IdCompletableFutureKeys;
import it.unimi.dsi.fastutil.Pair;
import java.util.LinkedHashMap;
import lombok.Getter;
import lombok.Setter;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@SuppressWarnings("rawTypes")
public abstract class AbstractBeverageProvider implements DataProvider {
    public final FabricPackOutput output;
    public final CompletableFuture<HolderLookup.Provider> future;
    private final Map<Identifier, Factory> registries = new LinkedHashMap<>();

    public AbstractBeverageProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> future) {
        this.output = output;
        this.future = future;
    }

    public Factory createFactory(BeverageProperty property) {
        Identifier id = property.getId();
        if (this.registries.containsKey(id)) {
            Factory existing = this.registries.get(id);
            if (existing.property != property) throw new IllegalArgumentException("Conflicting property factory " + id);
            return existing;
        }
        Factory factory = new Factory(id, property);
        this.registries.put(id, factory);
        return factory;
    }

    public Factory createFactory(BeverageProperty property, Item... items) {
        Factory factory = createFactory(property);
        factory.getList().addAll(Arrays.stream(items).toList());
        return factory;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput writer) {
        CompletableFuture<Void> future = this.future.thenAcceptAsync(provider -> {
            this.configured(provider);

            for (Factory factory : this.registries.values()) {
                BeverageProperties.registerByPair(
                        factory.buildForProvider()
                );
            }

            var paths = output.createPathProvider(PackOutput.Target.DATA_PACK, "beverage_property");
            registries.forEach((id, factory) -> DataProviderHelper.write(writer, paths.json(id),
                    BeverageProperty.Data.CODEC, new BeverageProperty.Data(id, factory.getList()), provider));
        });

        IdCompletableFuture.register(IdCompletableFutureKeys.BEVERAGE_PROVIDER, future);
        return future;
    }

    protected abstract void configured(HolderLookup.Provider provider);


    @Setter
    @Getter
    public static class Factory {
        private final Identifier id;
        private final BeverageProperty property;
        private final List<Item> list = new LinkedList<>();

        protected Factory(Identifier id, BeverageProperty property) {
            this.id = id;
            this.property = property;
        }

        public Factory add(ItemLike item) {
            this.list.add(item.asItem());
            return this;
        }

        public Factory add(Item item) {
            this.list.add(item);
            return this;
        }

        public Factory add(Item... item) {
            this.list.addAll(Arrays.stream(item).toList());
            return this;
        }

        public void build() {
        }

        public Pair<BeverageProperty, Collection<Item>> buildForProvider() {
            return Pair.of(this.property, new HashSet<>(this.list));
        }

    }


}
