package cc.thonly.reverie_dreams.registry.impl;

import cc.thonly.reverie_dreams.api.registry.RegistryEntryOwnerBindable;
import cc.thonly.reverie_dreams.api.registry.RegistryExtension;
import cc.thonly.reverie_dreams.api.registry.RegistryProviderLookup;
import cc.thonly.reverie_dreams.mixin.accessor.HolderReferenceAccessor;
import cc.thonly.reverie_dreams.mixin.accessor.NamedAccessor;
import cc.thonly.reverie_dreams.proxy.PlatformProxies;
import cc.thonly.reverie_dreams.api.proxy.RegistryProviderShadowerFactory;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviderKeys;
import cc.thonly.reverie_dreams.registry.BuiltinObject;
import cc.thonly.reverie_dreams.registry.RegistryBootstrap;
import cc.thonly.reverie_dreams.registry.RegistryReloadStep;
import com.google.common.collect.HashBiMap;
import com.mojang.serialization.Codec;
import com.mojang.serialization.Lifecycle;
import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.Reference2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.ReferenceLinkedOpenHashSet;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;
import net.minecraft.core.component.DataComponentLookup;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.TagKey;
import net.minecraft.tags.TagLoader;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@SuppressWarnings({"deprecation", "NullableProblems", "unchecked"})
public abstract class RegistryProvider<T> implements WritableRegistry<T>, RegistryExtension<T>, HolderLookup.RegistryLookup<T>, RegistryProviderLookup<T> {
    private final ResourceKey<? extends Registry<T>> key;
    private final Map<Identifier, Holder.Reference<T>> idToEntry;
    private final Map<ResourceKey<T>, Holder.Reference<T>> keyToEntry;
    private final HashBiMap<Integer, Holder.Reference<T>> rawIdToEntry;
    private final Map<T, Holder.Reference<T>> valueToEntry;
    private final boolean identityValues;
    private final Map<ResourceKey<T>, RegistrationInfo> keyToEntryInfo;
    private final List<RegistryBootstrap<T>> bootstraps = new LinkedList<>();
    private final List<RegistryReloadStep<T>> reloadableSteps = new LinkedList<>();
    private final Map<Identifier, T> builtins = new Object2ObjectLinkedOpenHashMap<>();
    private final Set<Identifier> explicitBuiltinIds = new HashSet<>();
    private final Map<TagKey<T>, HolderSet.Named<T>> tags = new Object2ObjectLinkedOpenHashMap<>();
    private final Lifecycle lifecycle;
    private Identifier defaultId;
    private boolean frozen = false;
    @Getter
    private boolean reloadable = false;
    @Getter
    private Codec<T> codec;
    @Nullable
    @Getter
    private RegistryProvider<T> parent;
    @Getter
    private boolean syncToClient = false;
    private RegistrySyncer<T, ?> syncer = null;
    private Supplier<RegistrySyncer<T, ?>> syncerGetter = () -> null;

    public RegistryProvider(ResourceKey<? extends Registry<T>> key) {
        this(key, Lifecycle.stable());
    }

    public RegistryProvider(ResourceKey<? extends Registry<T>> key, Lifecycle lifecycle) {
        this.key = key;
        this.lifecycle = lifecycle;
        this.idToEntry = new Object2ObjectLinkedOpenHashMap<>();
        this.keyToEntry = new Object2ObjectLinkedOpenHashMap<>();
        this.rawIdToEntry = HashBiMap.create();
        // Equal attack timelines may be registered under different difficulty IDs.
        this.identityValues = key.equals(BuiltInRegistryProviderKeys.DANMAKU_PATTERN);
        this.valueToEntry = identityValues ? new Reference2ObjectLinkedOpenHashMap<>() : new Object2ObjectLinkedOpenHashMap<>();
        this.keyToEntryInfo = new Object2ObjectLinkedOpenHashMap<>();
    }

    public RegistryProvider(ResourceKey<? extends Registry<T>> key, @Nullable RegistryProvider<T> parent) {
        this(key, Lifecycle.stable(), parent);
    }

    public RegistryProvider(ResourceKey<? extends Registry<T>> key, Lifecycle lifecycle, @Nullable RegistryProvider<T> parent) {
        this(key, lifecycle);
        this.parent = parent;
    }

    @SuppressWarnings("ConstantValue")
    public void validate() {
        AtomicInteger next = new AtomicInteger();
        this.keyToEntry.forEach((registryKey, reference) -> {
            if (registryKey == null) {
                log.error("Can't validate registry key, rawId: {}", next.get());
                return;
            }
            if (reference == null) {
                log.error("Can't validate registry entry reference, registryKey: {}", registryKey);
                return;
            }
            if (reference.value() == null) {
                log.error("Can't validate registry entry value, registryKey: {}", registryKey);
                return;
            }
            next.getAndIncrement();
        });
    }

    public RegistryProvider<T> syncToClient() {
        this.syncToClient = true;
        return this;
    }

    public <D> RegistryProvider<T> syncToClient(Supplier<RegistrySyncer<T, D>> syncer) {
        this.syncToClient = true;
        this.syncerGetter = (Supplier<RegistrySyncer<T, ?>>) (Object) syncer;
        return this;
    }

    public <D> RegistrySyncer<T, D> getSyncer(Class<D> dClass) {
        return this.getSyncer();
    }

    public <D> RegistrySyncer<T, D> getSyncer() {
        if (this.syncer == null) {
            this.syncer = this.syncerGetter.get();
        }
        return (RegistrySyncer<T, D>) this.syncer;
    }

    public RegistryProvider<T> shadow() {
        Optional<RegistryProviderShadowerFactory> registryProviderShadowerFactoryOptional = PlatformProxies.REGISTRY_PROVIDER_SHADOWER_FACTORY;
        if (registryProviderShadowerFactoryOptional.isPresent()) {
            RegistryProviderShadowerFactory registryProviderFactory = registryProviderShadowerFactoryOptional.get();
            return (RegistryProvider<T>) registryProviderFactory.apply(this.key, this);
        }
        return null;
    }

    public Set<Map.Entry<Identifier, T>> idEntrySet() {
        return this.entrySet().stream().collect(Collectors.toMap(entry -> entry.getKey().identifier(), Map.Entry::getValue)).entrySet();
    }

    public RegistryProvider<T> build() {
        if (this.frozen) {
            return this;
        }
        this.bootstraps.forEach(step -> step.bootstrap(this));
        this.freeze();
        return this;
    }

    @SafeVarargs
    public final RegistryProvider<T> builder(RegistryBootstrap<T>... bootstrap) {
        this.bootstraps.addAll(Arrays.asList(bootstrap));
        return this;
    }

    @SafeVarargs
    public final RegistryProvider<T> reloadBuilder(RegistryReloadStep<T>... steps) {
        this.reloadableSteps.addAll(Arrays.asList(steps));
        this.reloadable = true;
        return this;
    }

    public RegistryProvider<T> codec(Codec<T> codec) {
        this.codec = codec;
        return this;
    }

    public RegistryProvider<T> defaultId(Identifier defaultId) {
        this.defaultId = defaultId;
        return this;
    }

    public ResourceKey<T> createKey(Identifier id) {
        return ResourceKey.create(this.key, id);
    }

    private void resetToBuiltins() {
        this.idToEntry.clear();
        this.keyToEntry.clear();
        this.rawIdToEntry.clear();
        this.valueToEntry.clear();
        this.keyToEntryInfo.clear();
        for (Map.Entry<Identifier, T> ivMapEntry : this.builtins.entrySet()) {
            Identifier key = ivMapEntry.getKey();
            T value = ivMapEntry.getValue();
            this.register(ResourceKey.create(this.key, key), value, RegistrationInfo.BUILT_IN);
        }
    }

    public void clear() {
        resetToBuiltins();
    }

    public void reload(ResourceManager manager) {
        resetToBuiltins();
        for (RegistryReloadStep<T> step : this.reloadableSteps) {
            step.reload(manager);
        }
    }

    public Stream<Map.Entry<Identifier, T>> streamIdToValue() {
        return this.idToEntry.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue().value())).entrySet().stream();
    }

    public Map<Integer, Holder.Reference<T>> getIdToEntryMap() {
        return Map.copyOf(this.rawIdToEntry);
    }

    public Set<Identifier> keys() {
        return new LinkedHashSet<>(this.idToEntry.keySet());
    }

    public Set<T> values() {
        if (identityValues) return new ReferenceLinkedOpenHashSet<>(this.valueToEntry.keySet());
        return new LinkedHashSet<>(this.valueToEntry.keySet());
    }

    /** Returns whether the ID was explicitly registered as built-in, independently of BuiltinObject retention. */
    public boolean isExplicitBuiltin(Identifier id) {
        return this.explicitBuiltinIds.contains(id);
    }

    public void setBuiltin(Identifier id, T value) {
        if (!this.builtins.containsKey(id) && !this.builtins.containsValue(value)) {
            this.builtins.put(id, value);
        }
        if (this.builtins.containsKey(id)) {
            this.explicitBuiltinIds.add(id);
        }
    }

    public ResourceKey<? extends Registry<T>> getRegistryKey() {
        return this.key;
    }

    @SuppressWarnings("unchecked")
    @Override
    public Holder.Reference<T> register(ResourceKey<T> key, T value, RegistrationInfo info) {
        if (identityValues && this.keyToEntry.containsKey(key)) return set(key, value, info);
        Identifier id = key.identifier();
        Holder.Reference<T> entry = createIntrusiveHolder(value);
        entry.bindKey(key);
        this.idToEntry.put(id, entry);
        this.keyToEntry.put(key, entry);
        this.rawIdToEntry.put(this.idToEntry.size() - 1, entry);
        this.valueToEntry.put(value, entry);
        this.keyToEntryInfo.put(key, info);
        if (value instanceof BuiltinObject) {
            this.builtins.put(id, value);
        }
        if (value instanceof RegistryEntryOwnerBindable<?>) {
            RegistryEntryOwnerBindable<T> ownerBinding = (RegistryEntryOwnerBindable<T>) value;
            ownerBinding.setOwner(this);
        }
        return entry;
    }

    public Holder.Reference<T> set(ResourceKey<T> key, T value, RegistrationInfo info) {
        if (!this.keyToEntry.containsKey(key)) {
            return this.register(key, value, info);
        }
        Identifier id = key.identifier();
        Optional<Holder.Reference<T>> oldEntry = this.get(id);
        if (oldEntry.isEmpty()) {
            log.error("Can't find prev value in registry {}", this.key);
            Optional<Holder.Reference<T>> defaultEntry = this.getAny();
            return defaultEntry.orElse(null);
        }

        this.builtins.remove(id);
        this.explicitBuiltinIds.remove(id);
        int oldRawId = this.rawIdToEntry.inverse().get(oldEntry.get());
        this.rawIdToEntry.remove(oldRawId);
        if (identityValues) this.valueToEntry.remove(oldEntry.get().value());

        Holder.Reference<T> entry = createIntrusiveHolder(value);
        entry.bindKey(key);
        this.idToEntry.put(id, entry);
        this.keyToEntry.put(key, entry);
        this.rawIdToEntry.put(oldRawId, entry);
        this.valueToEntry.put(value, entry);
        this.keyToEntryInfo.put(key, info);
        if (value instanceof BuiltinObject) {
            this.builtins.put(id, value);
        }
        return entry;
    }

    public void unregister(ResourceKey<T> key) {
        Identifier id = key.identifier();

        Holder.Reference<T> entry = this.keyToEntry.remove(key);
        if (entry == null) {
//            log.warn("Attempted to unregister non-existing key {}", key);
            return;
        }

        // 1. id map
        this.idToEntry.remove(id);

        // 2. value map
        T value = entry.value();
        this.valueToEntry.remove(value);

        // 3. raw id map
        Integer rawId = this.rawIdToEntry.inverse().get(entry);
        if (rawId != null) {
            this.rawIdToEntry.remove(rawId);
        }

        // 4. info map
        this.keyToEntryInfo.remove(key);

        // 5. builtins
        this.builtins.remove(id);
        this.explicitBuiltinIds.remove(id);

        log.debug("Unregistered registry entry {}", id);
    }

    @Override
    public DataComponentLookup<T> componentLookup() {
        return new DataComponentLookup<>(this.valueToEntry.values());
    }

    @Override
    public void unboundTag() {
        this.tags.clear();
        this.keyToEntry.forEach((key, reference) -> {
            reference.tags = new HashSet<>();
        });
    }

    public TagKey<T> createTagKey(Identifier location) {
        return TagKey.create(this.key, location);
    }

    @Override
    public void bindTags(Map<TagKey<T>, List<Holder<T>>> pendingTags) {
        pendingTags.forEach((tag, registryEntries) -> {
            HolderSet.Named<T> entryListNamed = NamedAccessor.callNew(this, tag);
            this.tags.put(tag, entryListNamed);
            entryListNamed.contents = new ArrayList<>(registryEntries);
        });
        Map<Holder.Reference<T>, Set<TagKey<T>>> map = new Object2ObjectLinkedOpenHashMap<>();
        this.tags.forEach((tagKey, holders) -> {
            for (Holder<T> holder : holders) {
                if (holder instanceof Holder.Reference<T> reference) {
                    Set<TagKey<T>> tagKeys = map.computeIfAbsent(reference, _ -> new HashSet<>());
                    tagKeys.add(tagKey);
                }
            }
        });
        map.forEach((reference, tagKeys) -> {
            HolderReferenceAccessor<T> accessor = (HolderReferenceAccessor<T>) reference;
            accessor.reverie_dreams$bindTags(tagKeys);
        });
    }

    @Override
    public boolean isEmpty() {
        return this.keyToEntry.isEmpty();
    }

    @Override
    public HolderGetter<T> createRegistrationLookup() {
        return new HolderGetter<>() {
            public Optional<Holder.Reference<T>> get(ResourceKey<T> key) {
                return Optional.of(this.getOrThrow(key));
            }

            public Holder.Reference<T> getOrThrow(ResourceKey<T> key) {
                return RegistryProvider.this.getOrCreateEntry(key);
            }

            public Optional<HolderSet.Named<T>> get(TagKey<T> tag) {
                return Optional.of(this.getOrThrow(tag));
            }

            public HolderSet.Named<T> getOrThrow(TagKey<T> tag) {
                return RegistryProvider.this.getTag(tag);
            }
        };
    }

    @Override
    public ResourceKey<? extends Registry<T>> key() {
        return this.key;
    }

    @Override
    public Lifecycle registryLifecycle() {
        return this.lifecycle;
    }

    @Override
    public @Nullable Identifier getKey(T value) {
        if (identityValues) return getResourceKey(value).map(ResourceKey::identifier).orElse(null);
        for (Map.Entry<Identifier, Holder.Reference<T>> mapEntry : this.idToEntry.entrySet()) {
            if (mapEntry.getValue().value().equals(value)) {
                return mapEntry.getKey();
            }
        }
        return null;
    }

    @Override
    public Optional<ResourceKey<T>> getResourceKey(T value) {
        Holder.Reference<T> ref = this.valueToEntry.get(value);
        return ref != null && ref.isBound() ? Optional.of(ref.key()) : Optional.empty();
    }

    @SuppressWarnings("DataFlowIssue")
    @Override
    public int getId(@Nullable T value) {
        if (identityValues) {
            var ref = this.valueToEntry.get(value);
            return ref == null ? -1 : this.rawIdToEntry.inverse().getOrDefault(ref, -1);
        }
        Optional<Holder.Reference<T>> entry = this.get(this.getKey(value));
        if (entry.isEmpty()) {
            return -1;
        }
        return this.rawIdToEntry.inverse().get(entry.get());
    }

    @Override
    public @Nullable T byId(int index) {
        Holder.Reference<T> tReference = this.rawIdToEntry.get(index);
        if (tReference == null) {
            return null;
        }
        return tReference.value();
    }

    @Override
    public int size() {
        return this.keyToEntry.size();
    }

    @Override
    public @Nullable T getValue(@Nullable ResourceKey<T> key) {
        Holder.Reference<T> entry = this.keyToEntry.get(this.resolveKey(key));
        if (entry == null) {
            Holder.Reference<T> tReference = this.getAny().orElse(null);
            if (tReference == null) {
                return null;
            }
            return tReference.value();
        }
        return entry.value();
    }

    /** Vanilla-compatible lookup; a miss can resolve to the registry's configured default. */
    @Override
    public @Nullable T getValue(@Nullable Identifier id) {
        if (id == null) {
            return this.getAny().map(Holder::value).orElse(null);
        }
        Holder.Reference<T> ref = this.idToEntry.get(this.resolveId(id));
        if (ref != null) {
            return ref.value();
        }
        return this.getAny().map(Holder::value).orElse(null);
    }

    /** Returns the requested value or the configured default, if either is registered. */
    public @Nullable T getValueOrDefault(@Nullable Identifier id) {
        return this.getValue(id);
    }

    @Override
    public Optional<RegistrationInfo> registrationInfo(ResourceKey<T> key) {
        return Optional.ofNullable(this.keyToEntryInfo.get(this.resolveKey(key)));
    }

    @Override
    public Optional<Holder.Reference<T>> getAny() {
        return this.get(this.defaultId);
    }

    @Override
    public Set<Identifier> keySet() {
        return Set.copyOf(this.idToEntry.keySet());
    }

    @Override
    public Set<Map.Entry<ResourceKey<T>, T>> entrySet() {
        return Collections.unmodifiableSet(Util.mapValuesLazy(this.keyToEntry, Holder::value).entrySet());
    }

    @Override
    public Set<ResourceKey<T>> registryKeySet() {
        return Set.copyOf(this.keyToEntry.keySet());
    }

    @Override
    public Optional<Holder.Reference<T>> getRandom(RandomSource random) {
        return Util.getRandomSafe(this.idToEntry.values().stream().toList(), random);
    }

    @Override
    public boolean containsKey(Identifier id) {
        return this.idToEntry.containsKey(id);
    }

    @Override
    public boolean containsKey(ResourceKey<T> key) {
        return this.keyToEntry.containsKey(key);
    }

    @Override
    public Registry<T> freeze() {
        this.frozen = true;
        return this;
    }

    @Override
    public Registry<T> unfreeze() {
        this.frozen = false;
        return this;
    }

    @Override
    public Holder.Reference<T> createIntrusiveHolder(T value) {
        return Holder.Reference.createIntrusive(this, value);
    }

    Holder.Reference<T> getOrCreateEntry(ResourceKey<T> key) {
        return this.keyToEntry.computeIfAbsent(this.resolveKey(key), (key2) -> Holder.Reference.createStandAlone(this, key2));
    }

    HolderSet.Named<T> getTag(TagKey<T> key) {
        return this.tags.computeIfAbsent(key, this::createNamedEntryList);
    }

    private HolderSet.Named<T> createNamedEntryList(TagKey<T> tag) {
        return NamedAccessor.callNew(this, tag);
    }

    @Override
    public Optional<Holder.Reference<T>> get(int rawId) {
        return Optional.ofNullable(this.rawIdToEntry.get(rawId));
    }

    @Override
    public Optional<Holder.Reference<T>> get(Identifier id) {
        return Optional.ofNullable(this.idToEntry.get(this.resolveId(id)));
    }

    @Override
    public Holder<T> wrapAsHolder(T value) {
        Holder.Reference<T> reference = this.valueToEntry.get(value);
        return (reference != null ? reference : Holder.direct(value));
    }

    @Override
    public Stream<HolderSet.Named<T>> getTags() {
        return this.tags.values().stream();
    }

    @Override
    public PendingTags<T> prepareTagReload(TagLoader.LoadResult<T> tags) {
        return new PendingTags<T>() {
            @Override
            public ResourceKey<? extends Registry<? extends T>> key() {
                return RegistryProvider.this.key();
            }

            @Override
            public RegistryLookup<T> lookup() {
                return RegistryProvider.this;
            }

            @Override
            public void apply() {

            }

            @Override
            public int size() {
                return RegistryProvider.this.size();
            }

            public Map<TagKey<T>, List<Holder<T>>> contents() {
                Map<TagKey<T>, HolderSet.Named<T>> tags = RegistryProvider.this.tags;
                Map<TagKey<T>, List<Holder<T>>> map = new Object2ObjectLinkedOpenHashMap<>();
                for (Map.Entry<TagKey<T>, HolderSet.Named<T>> mapEntry : tags.entrySet()) {
                    TagKey<T> tagKey = mapEntry.getKey();
                    HolderSet.Named<T> named = mapEntry.getValue();
                    if (named.contents != null) {
                        map.put(tagKey, List.copyOf(named.contents));
                    }
                }
                return map;
            }
        };
    }

    @Override
    public @NotNull Iterator<T> iterator() {
        return this.keyToEntry.values().stream().map(Holder::value).iterator();
    }

    @Override
    public Stream<Holder.Reference<T>> listElements() {
        return this.keyToEntry.values().stream();
    }

    @Override
    public Stream<HolderSet.Named<T>> listTags() {
        return this.tags.values().stream();
    }

    @Override
    public Optional<Holder.Reference<T>> get(ResourceKey<T> key) {
        return this.get(key.identifier());
    }

    @Override
    public Optional<HolderSet.Named<T>> get(TagKey<T> tag) {
        return Optional.ofNullable(this.tags.get(tag));
    }

    @Override
    public String toString() {
        return "RegistryProvider{" +
                "key=" + this.key +
                ", lifecycle=" + this.lifecycle +
                ", reloadable=" + this.reloadable +
                ", size=" + this.keys().size() +
                ", codec=" + this.codec +
                '}';
    }

}
