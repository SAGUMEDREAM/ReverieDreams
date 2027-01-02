package cc.thonly.reverie_dreams.fabric.datagen.generator;

import cc.thonly.reverie_dreams.data.FoodProperty;
import cc.thonly.reverie_dreams.fabric.util.DataProviderHelper;
import cc.thonly.reverie_dreams.registry.content.FoodProperties;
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
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

@SuppressWarnings("rawTypes")
public abstract class AbstractFoodIngredientProvider implements DataProvider {
    public final FabricPackOutput output;
    public final CompletableFuture<HolderLookup.Provider> future;
    private final Map<Identifier, Factory> registries = new LinkedHashMap<>();

    public AbstractFoodIngredientProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> future) {
        this.output = output;
        this.future = future;
    }

    public Factory createFactory(FoodProperty property) {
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

    public Factory createFactory(FoodProperty property, Item... items) {
        Factory factory = createFactory(property);
        factory.getList().addAll(Arrays.stream(items).toList());
        return factory;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput writer) {
        CompletableFuture<Void> future = this.future.thenAcceptAsync(provider -> {
            this.configured(provider);

            for (Factory factory : this.registries.values()) {
                FoodProperties.registerByPair(
                        factory.buildForProvider()
                );
            }

            var paths = output.createPathProvider(PackOutput.Target.DATA_PACK, "food_property");
            registries.forEach((id, factory) -> DataProviderHelper.write(writer, paths.json(id),
                    FoodProperty.Data.CODEC, new FoodProperty.Data(id, factory.getList()), provider));
        });

        IdCompletableFuture.register(IdCompletableFutureKeys.FOOD_PROVIDER, future);

        return future;
    }

    protected abstract void configured(HolderLookup.Provider provider);


    @Setter
    @Getter
    public static class Factory {
        private final Identifier id;
        private final FoodProperty property;
        private final List<Item> list = new LinkedList<>();

        protected Factory(Identifier id, FoodProperty property) {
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
            Set<Item> items = FoodProperties.PROPERTY_CACHE.computeIfAbsent(this.property, _ -> new LinkedHashSet<>());
            items.addAll(this.list);
            for (Item item : this.list) {
                Set<FoodProperty> foodProperties = FoodProperties.ITEM_CACHE.computeIfAbsent(item, _ -> new LinkedHashSet<>());
                foodProperties.add(this.property);
            }
        }

        public Pair<FoodProperty, Collection<Item>> buildForProvider() {
            return Pair.of(this.property, new HashSet<>(this.list));
        }
    }


}
