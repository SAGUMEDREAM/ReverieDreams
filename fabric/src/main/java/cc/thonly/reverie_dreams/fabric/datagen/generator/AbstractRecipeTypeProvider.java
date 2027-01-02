package cc.thonly.reverie_dreams.fabric.datagen.generator;

import cc.thonly.reverie_dreams.fabric.util.DataProviderHelper;
import cc.thonly.reverie_dreams.item.IngredientStack;
import cc.thonly.reverie_dreams.recipe.BaseRecipe;
import cc.thonly.reverie_dreams.recipe.BaseRecipeType;
import cc.thonly.reverie_dreams.registry.delegate.ItemDelegate;
import com.mojang.serialization.Codec;
import java.util.LinkedHashMap;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;

import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Slf4j
public abstract class AbstractRecipeTypeProvider implements DataProvider {
    public final FabricPackOutput output;
    public final CompletableFuture<HolderLookup.Provider> future;
    private final Map<Identifier, Factory<?>> registries = new LinkedHashMap<>();
    private HolderLookup.Provider provider;

    public AbstractRecipeTypeProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> future) {
        this.output = output;
        this.future = future;
    }

    public HolderLookup.Provider provider() {
        if (this.provider == null) {
            try {
                this.provider = this.future.get();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
        return this.provider;
    }

    public IngredientStack ofEmpty() {
        return IngredientStack.empty();
    }

    public IngredientStack ofItem(ItemStack item) {
        return IngredientStack.of(item.getItem());
    }

    public IngredientStack ofItem(ItemStackTemplate item) {
        return IngredientStack.of(item);
    }

    public IngredientStack ofItem(ItemLike item) {
        return IngredientStack.of(item.asItem());
    }

    public IngredientStack ofItem(ItemDelegate item) {
        return IngredientStack.of(item.asItem());
    }

    public IngredientStack ofItem(Item item) {
        return IngredientStack.of(item);
    }

    public IngredientStack ofItem(Block block) {
        return IngredientStack.of(block.asItem());
    }

    public IngredientStack ofItem(Block block, int amount) {
        return IngredientStack.of(block.asItem(), amount);
    }

    public IngredientStack ofItem(Item item, int amount) {
        return IngredientStack.of(item, amount);
    }

    public IngredientStack ofItem(ItemLike item, int amount) {
        return IngredientStack.of(item.asItem(), amount);
    }

    public IngredientStack ofItem(Item item, int amount, DataComponentPatch components) {
        return IngredientStack.of(item, amount, components);
    }

    public List<IngredientStack> ofList(Item... items) {
        LinkedList<IngredientStack> wrappers = new LinkedList<>();
        for (Item item : items) {
            wrappers.add(this.ofItem(item));
        }
        return wrappers;
    }

    public List<IngredientStack> ofList(ItemLike... items) {
        LinkedList<IngredientStack> wrappers = new LinkedList<>();
        for (ItemLike item : items) {
            wrappers.add(this.ofItem(item.asItem()));
        }
        return wrappers;
    }

    @SafeVarargs
    public final List<IngredientStack> ofList(Holder<Item>... items) {
        LinkedList<IngredientStack> wrappers = new LinkedList<>();
        for (Holder<Item> item : items) {
            wrappers.add(this.ofItem(item.value()));
        }
        return wrappers;
    }

    public List<IngredientStack> ofList(ItemDelegate... items) {
        LinkedList<IngredientStack> wrappers = new LinkedList<>();
        for (ItemDelegate item : items) {
            wrappers.add(this.ofItem(item.asItem()));
        }
        return wrappers;
    }

    public List<IngredientStack> ofList(ItemStack... items) {
        LinkedList<IngredientStack> wrappers = new LinkedList<>();
        for (ItemStack stack : items) {
            wrappers.add(this.ofItem(stack));
        }
        return wrappers;
    }

    public List<IngredientStack> ofList(IngredientStack... stackRecipeWrappers) {
        return new LinkedList<>(Arrays.asList(stackRecipeWrappers));
    }

    @SuppressWarnings("unchecked")
    public synchronized <R extends BaseRecipe> Factory<R> getOrCreateFactory(BaseRecipeType<R> recipeType, Class<R> rClass) {
        Identifier id = recipeType.getId();
        if (this.registries.containsKey(id)) {
            Factory<?> existing = this.registries.get(id);
            if (existing.recipeType != recipeType || existing.rClass != rClass) {
                throw new IllegalArgumentException("Conflicting recipe factory " + id + ": " + rClass.getName());
            }
            return (Factory<R>) existing;
        }
        Factory<R> factory = new Factory<>(recipeType, rClass);
        this.registries.put(id, factory);
        return factory;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput writer) {
        return this.future.thenAcceptAsync(provider -> {
            this.configured(provider);

            for (Factory<?> factory : this.registries.values()) {
                factory.write(writer, output, provider);
            }
        });
    }

    public abstract void configured(HolderLookup.Provider provider);


    @Getter
    public static class Factory<R extends BaseRecipe> {
        protected final Class<R> rClass;
        protected final BaseRecipeType<R> recipeType;
        protected final Codec<R> codec;
        protected final Map<Identifier, R> registries = new LinkedHashMap<>();

        protected Factory(BaseRecipeType<R> recipeType, Class<R> rClass) {
            this.recipeType = recipeType;
            this.codec = recipeType.getCodec();
            this.rClass = rClass;
        }

        public Factory<R> register(ItemLike output, R recipe) {
            return this.register(BuiltInRegistries.ITEM.getKey(output.asItem()), recipe);
        }

        public Factory<R> register(Item output, R recipe) {
            return this.register(BuiltInRegistries.ITEM.getKey(output), recipe);
        }

        public Factory<R> register(Block output, R recipe) {
            Identifier id = BuiltInRegistries.BLOCK.getKey(output);
            if (output.asItem() == Items.AIR) {
                throw new IllegalArgumentException("Unregistered BlockItem " + id + " in " + recipeType.getId());
            }
            return this.register(id, recipe);
        }

        public Factory<R> register(String name, R recipe) {
            name = name.toLowerCase(Locale.ROOT);
            Identifier identifier = Identifier.tryParse(name);
            if (identifier == null) {
                throw new IllegalArgumentException("%s is an invalid string".formatted(name));
            }
            return this.register(identifier, recipe);
        }

        public Factory<R> register(Identifier id, R recipe) {
            Identifier identifier = recipeType.normalizeRecipeId(id);
            return registerExact(identifier, recipe);
        }

        private Factory<R> registerExact(Identifier identifier, R recipe) {
            if (this.registries.putIfAbsent(identifier, recipe) != null) {
                throw new IllegalArgumentException("Duplicate " + recipeType.getId() + " recipe " + identifier
                        + " (including legacy ID normalization)");
            }
            this.recipeType.add(identifier, recipe);
            return this;
        }

        public Factory<R> register(ResourceKey<R> key, R recipe) {
            if (!key.isFor(recipeType.registryKey())) {
                throw new IllegalArgumentException("Expected a " + recipeType.getId() + " recipe key: " + key);
            }
            return registerExact(key.identifier(), recipe);
        }

        private void write(CachedOutput writer, FabricPackOutput output, HolderLookup.Provider lookup) {
            var paths = output.createPathProvider(PackOutput.Target.DATA_PACK, recipeType.getTypeId() + "_recipe");
            DataProviderHelper.writeEntries(writer, paths, registries, codec, lookup);
        }
    }

}
