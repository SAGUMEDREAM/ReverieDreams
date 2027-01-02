package cc.thonly.reverie_dreams.registry;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.Lifecycle;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagLoader;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegistryTagSetTest {
    private RegistryTagSet parse(String json) {
        return RegistryTagSet.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow();
    }

    @Test void oldStringsAndOptionalObjectsRoundTripWithoutLosingOrderOrReplace() {
        var json = JsonParser.parseString("""
                {"replace":true,"values":["test:first","#test:group",{"id":"addon:absent","required":false},{"id":"#addon:absent","required":false}]}
                """);
        var tag = RegistryTagSet.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        assertEquals(json, RegistryTagSet.CODEC.encodeStart(JsonOps.INSTANCE, tag).getOrThrow());
        ResourceKey<Registry<String>> key = ResourceKey.createRegistryKey(Identifier.parse("test:registry"));
        var registry = new MappedRegistry<String>(key, Lifecycle.stable());
        assertEquals(json, RegistryTagSet.CODEC.encodeStart(JsonOps.INSTANCE, tag.result(registry).builder()).getOrThrow());
        assertTrue(parse("{}").entries().isEmpty());
    }

    @Test void malformedIdsAreRejectedInsteadOfSilentlyDroppingMembers() {
        assertTrue(RegistryTagSet.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{\"values\":[\"NOT VALID\"]}")).error().isPresent());
    }

    @Test void nativeResolutionHonorsRequiredOptionalOrderAndNestedReferences() {
        Map<Identifier, List<TagLoader.EntryWithSource>> input = new LinkedHashMap<>();
        input.put(Identifier.parse("test:child"), sourced(parse("{\"values\":[\"test:b\"]}")));
        input.put(Identifier.parse("test:parent"), sourced(parse("""
                {"values":["test:a","#test:child",{"id":"addon:missing","required":false},{"id":"#addon:missing","required":false},"test:a"]}
                """)));
        input.put(Identifier.parse("test:bad"), sourced(parse("{\"values\":[\"addon:missing\"]}")));
        input.put(Identifier.parse("test:bad_parent"), sourced(parse("{\"values\":[\"#test:bad\"]}")));
        var loader = new TagLoader<String>((id, required) -> id.getNamespace().equals("test") ? Optional.of(id.getPath()) : Optional.empty(), "tags/test");
        var result = loader.build(input);
        assertEquals(List.of("a", "b"), result.get(Identifier.parse("test:parent")));
        assertFalse(result.containsKey(Identifier.parse("test:bad")));
        assertFalse(result.containsKey(Identifier.parse("test:bad_parent")));
    }

    private List<TagLoader.EntryWithSource> sourced(RegistryTagSet tag) {
        return tag.entries().stream().map(entry -> new TagLoader.EntryWithSource(entry, "fixture")).toList();
    }
}
