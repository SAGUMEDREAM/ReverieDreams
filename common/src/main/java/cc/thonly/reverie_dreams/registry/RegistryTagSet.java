package cc.thonly.reverie_dreams.registry;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagEntry;
import net.minecraft.tags.TagKey;
import java.util.ArrayList;
import java.util.List;

/** Shared tag format; native entries preserve optional references and declaration order. */
public final class RegistryTagSet {
    public static final Codec<RegistryTagSet> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            TagEntry.CODEC.listOf().optionalFieldOf("values", List.of()).forGetter(RegistryTagSet::entries),
            Codec.BOOL.optionalFieldOf("replace", false).forGetter(RegistryTagSet::replace)
    ).apply(instance, RegistryTagSet::fromEntries));
    private final List<TagEntry> entries;
    private final boolean replace;

    private RegistryTagSet(boolean replace, List<TagEntry> entries) {
        this.entries = List.copyOf(entries);
        this.replace = replace;
    }
    public RegistryTagSet() { this(List.of()); }
    public RegistryTagSet(List<String> values) { this(values, false); }
    public RegistryTagSet(List<String> values, boolean replace) {
        this(replace, values.stream().map(value -> value.startsWith("#")
                ? TagEntry.tag(Identifier.parse(value.substring(1))) : TagEntry.element(Identifier.parse(value))).toList());
    }
    public static RegistryTagSet fromEntries(List<TagEntry> entries, boolean replace) {
        return new RegistryTagSet(replace, entries);
    }
    public List<TagEntry> entries() { return entries; }
    public boolean replace() { return replace; }
    /** Legacy text view; use entries() when optional metadata matters. */
    @Deprecated public List<String> contents() { return entries.stream().map(TagEntry::toString).toList(); }

    public <T> Result<T> result(Registry<T> registry) {
        List<TagKey<T>> keys = new ArrayList<>();
        List<ResourceKey<T>> ids = new ArrayList<>();
        var lookup = new TagEntry.Lookup<ResourceKey<T>>() {
            @Override public ResourceKey<T> element(Identifier id, boolean required) {
                ResourceKey<T> key = ResourceKey.create(registry.key(), id);
                ids.add(key);
                return key;
            }
            @Override public List<ResourceKey<T>> tag(Identifier id) {
                keys.add(TagKey.create(registry.key(), id));
                return List.of();
            }
        };
        entries.forEach(entry -> entry.build(lookup, ignored -> {}));
        return new Result<>(List.copyOf(keys), List.copyOf(ids), entries, replace);
    }
    public record Result<T>(List<TagKey<T>> keys, List<ResourceKey<T>> ids, List<TagEntry> entries, boolean replace) {
        public Result(List<TagKey<T>> keys, List<ResourceKey<T>> ids) { this(keys, ids, legacyEntries(keys, ids), false); }
        private static <T> List<TagEntry> legacyEntries(List<TagKey<T>> keys, List<ResourceKey<T>> ids) {
            List<TagEntry> entries = new ArrayList<>();
            ids.forEach(key -> entries.add(TagEntry.element(key.identifier())));
            keys.forEach(key -> entries.add(TagEntry.tag(key.location())));
            return entries;
        }
        public RegistryTagSet builder() { return RegistryTagSet.fromEntries(entries, replace); }
    }
}
