package cc.thonly.reverie_dreams.polymer;

import com.google.gson.JsonParser;
import eu.pb4.polymer.resourcepack.api.PackResource;
import eu.pb4.polymer.resourcepack.api.ResourcePackBuilder;
import eu.pb4.polymer.resourcepack.api.WritableAsset;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.lang.reflect.Proxy;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;

import static org.junit.jupiter.api.Assertions.*;

class ResourcePackGeneratorTest {
    @Test void skipsUnrelatedPayloadsAndExpandsMultiKeywordModelExactlyOnce() throws Exception {
        var resources = new LinkedHashMap<String, PackResource>();
        for (var path : new String[]{"assets/reverie_dreams/textures/block/wall.png",
                "assets/reverie_dreams/sounds/table.ogg", "assets/reverie_dreams/models/block/cuisine/table.json",
                "assets/other/models/block/wall.json"}) {
            resources.put(path, new UnreadableResource());
        }
        var path = "assets/reverie_dreams/models/block/wall_lantern.json";
        resources.put(path, PackResource.fromString("{\"elements\":[{\"from\":[0,0,0],\"to\":[16,16,16],\"faces\":{}}]}"));
        var written = new LinkedHashMap<String, byte[]>();
        var builder = builder(resources, written);
        var method = ResourcePackGenerator.class.getDeclaredMethod("buildVanillaLike", ResourcePackBuilder.class);
        method.setAccessible(true);
        method.invoke(null, builder);
        assertTrue(written.containsKey(path));
        var element = JsonParser.parseString(new String(written.get(path), java.nio.charset.StandardCharsets.UTF_8))
                .getAsJsonObject().getAsJsonArray("elements").get(0).getAsJsonObject();
        assertEquals(-0.08, element.getAsJsonArray("from").get(0).getAsDouble(), 0.000001);
        assertEquals(16.08, element.getAsJsonArray("to").get(0).getAsDouble(), 0.000001);
        assertEquals(2, written.size()); // model and the existing block atlas
    }

    @Test void emptyHolderSetDoesNotEnumerateThePack() throws Exception {
        assertTrue(ResourcePackGenerator.HOLDER_RESOURCES_SET.isEmpty());
        var method = ResourcePackGenerator.class.getDeclaredMethod("buildCustomHolder", ResourcePackBuilder.class);
        method.setAccessible(true);
        var builder = (ResourcePackBuilder) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{ResourcePackBuilder.class}, (proxy, called, args) -> {
                    fail("Empty holder pass called " + called.getName());
                    return null;
                });
        method.invoke(null, builder);
    }

    @SuppressWarnings("unchecked")
    private ResourcePackBuilder builder(Map<String, PackResource> resources, Map<String, byte[]> written) {
        return (ResourcePackBuilder) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{ResourcePackBuilder.class},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "forEachResource" -> resources.forEach((BiConsumer<String, PackResource>) args[0]);
                        case "addData" -> {
                            byte[] bytes = switch (args[1]) {
                                case byte[] value -> value;
                                case PackResource value -> value.readAllBytes();
                                case WritableAsset value -> value.toBytes();
                                default -> throw new AssertionError("Unexpected pack data " + args[1]);
                            };
                            assertNull(written.put((String) args[0], bytes), "Duplicate transform write");
                            return true;
                        }
                        case "addResourceConverter" -> { }
                        default -> throw new AssertionError("Unexpected builder method " + method.getName());
                    }
                    return null;
                });
    }

    private static final class UnreadableResource implements PackResource {
        @Override public byte[] readAllBytes() { throw new AssertionError("Unrelated payload was read"); }
        @Override public InputStream getStream() { throw new AssertionError("Unrelated payload was opened"); }
    }
}
