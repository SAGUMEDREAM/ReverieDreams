package cc.thonly.reverie_dreams.polymer;

import com.google.gson.JsonParser;
import eu.pb4.polymer.resourcepack.api.PackResource;
import eu.pb4.polymer.resourcepack.api.ResourcePackBuilder;
import eu.pb4.polymer.resourcepack.api.WritableAsset;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class ResourcePackGeneratorTest {
    @Test void blockMipLevelsPreserveEveryTexelAndAspectRatio() throws Exception {
        for (var name : new String[]{"flanny_wings", "bnuuy_ears"}) {
            String path = "assets/reverie_dreams/textures/block/fumo/" + name + ".png";
            var source = PackResource.of(Files.readAllBytes(Path.of("../common/src/main/resources", path)));
            var original = source.asImage();
            var result = VanillaPackResources.convert(path, source);
            var actual = result.asImage();
            assertEquals(0, (actual.getWidth() | actual.getHeight()) % 16);
            int scale = actual.getWidth() / original.getWidth();
            assertEquals(original.getHeight() * scale, actual.getHeight());
            for (int y = 0; y < actual.getHeight(); y++) {
                for (int x = 0; x < actual.getWidth(); x++) {
                    assertEquals(original.getRGB(x / scale, y / scale), actual.getRGB(x, y));
                }
            }
            assertSame(result, VanillaPackResources.convert(path, result));
            assertThrows(UncheckedIOException.class, () -> VanillaPackResources.convert(path, PackResource.of(new byte[0])));
        }
    }

    @Test void onlyInvisibleBilAnchorsReceiveDefaultParticles() {
        var path = "assets/bil/models/item/example/hand.json";
        var anchor = PackResource.fromString("{\"elements\":[]}");
        var repaired = VanillaPackResources.convert(path, anchor);
        assertEquals("minecraft:block/glass", repaired.asJson().getAsJsonObject()
                .getAsJsonObject("textures").get("particle").getAsString());
        assertSame(repaired, VanillaPackResources.convert(path, repaired));
        for (String model : new String[]{"{\"parent\":\"example:hand\"}", "{\"elements\":[{}]}"}) {
            var original = PackResource.fromString(model);
            assertSame(original, VanillaPackResources.convert(path, original));
        }
        var unrelated = new UnreadableResource();
        assertSame(unrelated, VanillaPackResources.convert("assets/other/models/item/example/hand.json", unrelated));
    }

    @Test void bilMissingFrameTimeUsesVanillaDefaultWithoutChangingOtherMetadata() {
        var path = "assets/bil/textures/item/kappa_guard_02/kappa_guard_02.png.mcmeta";
        var broken = PackResource.fromString("""
                {"animation":{"frametime":0,"frames":[0,1]},"texture":{"blur":true}}
                """);
        var fixed = ResourcePackGenerator.fixBilFrameTime(path, broken);
        assertEquals(JsonParser.parseString("""
                {"animation":{"frames":[0,1]},"texture":{"blur":true}}
                """), JsonParser.parseString(fixed.asString()));
        assertSame(fixed, ResourcePackGenerator.fixBilFrameTime(path, fixed));
        var animated = PackResource.fromString("{\"animation\":{\"frametime\":4}}");
        assertSame(animated, ResourcePackGenerator.fixBilFrameTime(path, animated));
        assertSame(broken, ResourcePackGenerator.fixBilFrameTime(path.replace("/bil/", "/other/"), broken));
        var png = new UnreadableResource();
        assertSame(png, ResourcePackGenerator.fixBilFrameTime(path.replace(".mcmeta", ""), png));
    }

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
        var element = JsonParser.parseString(new String(written.get(path), StandardCharsets.UTF_8))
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
