package cc.thonly.reverie_dreams.fabric.datagen.generator;

import cc.thonly.reverie_dreams.fabric.util.DataProviderHelper;
import cc.thonly.reverie_dreams.registry.RegistryTagSet;
import cc.thonly.reverie_dreams.registry.impl.RegistryProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagEntry;
import net.minecraft.tags.TagKey;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

public abstract class AbstractCustomRegistryTagProvider<E> implements DataProvider {
    public final FabricPackOutput output;
    public final CompletableFuture<HolderLookup.Provider> future;
    private final RegistryProvider<E> registryProvider;
    private final Map<TagKey<E>, TagAppender<E>> tags = new LinkedHashMap<>();

    protected AbstractCustomRegistryTagProvider(RegistryProvider<E> registryProvider, FabricPackOutput output, CompletableFuture<HolderLookup.Provider> future) {
        this.registryProvider = registryProvider;
        this.output = output;
        this.future = future;
    }
    public abstract void addTags(HolderLookup.Provider provider);
    protected TagAppender<E> valueLookupBuilder(TagKey<E> tag) {
        if (!tag.isFor(registryProvider.key())) throw new IllegalArgumentException("Wrong registry for tag " + tag);
        return tags.computeIfAbsent(tag, key -> new TagAppender<>(registryProvider, key));
    }
    @Override public CompletableFuture<?> run(CachedOutput cache) {
        return future.thenAcceptAsync(provider -> {
            tags.clear();
            addTags(provider);
            var paths = output.createPathProvider(PackOutput.Target.DATA_PACK, "tags/" + registryProvider.key().identifier().getPath());
            tags.forEach((key, appender) -> DataProviderHelper.write(cache, paths.json(key.location()),
                    RegistryTagSet.CODEC, RegistryTagSet.fromEntries(appender.entries, appender.replace)));
        });
    }
    @Override public String getName() { return "Custom Registry Tag Provider"; }
    public static final class TagAppender<E> {
        private final RegistryProvider<E> registry;
        private final TagKey<E> tag;
        private final List<TagEntry> entries = new ArrayList<>();
        private boolean replace;
        private TagAppender(RegistryProvider<E> registry, TagKey<E> tag) { this.registry = registry; this.tag = tag; }
        public TagAppender<E> replace(boolean replace) { this.replace = replace; return this; }
        public TagAppender<E> add(E value) {
            return add(registry.getResourceKey(value).orElseThrow(() -> new IllegalArgumentException("Unregistered required member of " + tag + ": " + value)));
        }
        public TagAppender<E> add(ResourceKey<E> key) { check(key); entries.add(TagEntry.element(key.identifier())); return this; }
        public TagAppender<E> addOptional(ResourceKey<E> key) { check(key); entries.add(TagEntry.optionalElement(key.identifier())); return this; }
        public TagAppender<E> addOptional(E value) { registry.getResourceKey(value).ifPresent(this::addOptional); return this; }
        public TagAppender<E> addTag(TagKey<E> key) { check(key); entries.add(TagEntry.tag(key.location())); return this; }
        public TagAppender<E> addOptionalTag(TagKey<E> key) { check(key); entries.add(TagEntry.optionalTag(key.location())); return this; }
        @SafeVarargs public final TagAppender<E> add(E... values) { return addAll(Arrays.stream(values)); }
        public TagAppender<E> addAll(Collection<E> values) { return addAll(values.stream()); }
        public TagAppender<E> addAll(Stream<E> values) { values.forEachOrdered(this::add); return this; }
        private void check(ResourceKey<E> key) {
            if (!key.isFor(registry.key())) throw new IllegalArgumentException("Wrong registry for " + tag + ": " + key);
        }
        private void check(TagKey<E> key) {
            if (!key.isFor(registry.key())) throw new IllegalArgumentException("Wrong registry for " + tag + ": " + key);
        }
    }
}
