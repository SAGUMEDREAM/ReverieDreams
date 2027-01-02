package cc.thonly.reverie_dreams.paper.ofuda;

import cc.thonly.reverie_dreams.paper.ofuda.OfudaRoute.Marker;
import com.google.gson.JsonParser;
import org.bukkit.block.BlockFace;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OfudaTest {
    private final Path pack = Path.of(System.getProperty("craftengine.packDirectory"));
    private final Path source = Path.of(System.getProperty("mod.sourceDirectory"));

    @Test void routeUsesSphericalBlockRangeAndStrictThreeBlockThreshold() {
        var marker = new Marker(0, -64, 0, 1);
        assertTrue(marker.near(48, -64, 0));
        assertTrue(marker.near(0, -16, 0));
        assertFalse(marker.near(48, -63, 0));
        assertFalse(marker.near(0, -64, -49));
        var route = List.of(marker, new Marker(10, -64, 0, 2));
        assertEquals(marker, OfudaRoute.destination(route, 3.5, -63.5, .5, false));
        assertEquals(route.getLast(), OfudaRoute.destination(route, 3.499, -63.5, .5, false));
        assertEquals(marker, OfudaRoute.destination(route, 10.5, -63.5, .5, true));
        assertNull(OfudaRoute.destination(route, .5, -63.5, .5, true));
        assertNull(OfudaRoute.destination(route, 10.5, -63.5, .5, false));
        assertNull(OfudaRoute.destination(List.of(), 0, 0, 0, true));
    }

    @Test void simultaneousMarkersUseSignedBlockPosOrder() {
        var first = new Marker(4, 8, 3, 19);
        var a = new Marker(-2, 8, 3, 20);
        var b = new Marker(0, 8, 1, 20);
        var c = new Marker(0, 8, -1, 20);
        var route = List.of(c, first, b, a);
        assertEquals(a, OfudaRoute.destination(route, 4.5, 8.5, 3.5, false));
        assertEquals(b, OfudaRoute.destination(route, -1.5, 8.5, 3.5, false));
        assertEquals(c, OfudaRoute.destination(route, .5, 8.5, 1.5, false));
        assertEquals(b, OfudaRoute.destination(route, .5, 8.5, -.5, true));
    }

    @Test void rotatedHakureiGateFollowsTemplateAndMirror() {
        assertEquals(new Torii.Anchor(11386, 768, 5020, BlockFace.NORTH),
                Torii.transform(11360, 767, 5022, "COUNTERCLOCKWISE_90", "NONE"));
        assertEquals(new Torii.Anchor(2, 1, 26, BlockFace.EAST), Torii.transform(0, 0, 0, "NONE", "NONE"));
        assertEquals(new Torii.Anchor(-26, 1, 2, BlockFace.SOUTH), Torii.transform(0, 0, 0, "CLOCKWISE_90", "NONE"));
        assertEquals(new Torii.Anchor(-2, 1, -26, BlockFace.WEST), Torii.transform(0, 0, 0, "CLOCKWISE_180", "NONE"));
        assertEquals(new Torii.Anchor(26, 1, 2, BlockFace.SOUTH), Torii.transform(0, 0, 0, "CLOCKWISE_90", "LEFT_RIGHT"));
        assertEquals(new Torii.Anchor(-2, 1, 26, BlockFace.WEST), Torii.transform(0, 0, 0, "NONE", "FRONT_BACK"));
        assertThrows(IllegalArgumentException.class, () -> Torii.transform(0, 0, 0, "UNKNOWN", "NONE"));
    }

    @Test void eachMarkerHasOriginalRotationsAndTwoPowerStates() throws Exception {
        var config = new YamlConfiguration();
        config.load(pack.resolve("configuration/ofuda.yml").toFile());
        var faces = Set.of("up", "down", "west", "east", "north", "south");
        for (var name : List.of("guidance_ofuda", "ward_ofuda", "alarm_ofuda")) {
            var key = "blocks.reverie_dreams:" + name;
            assertFalse(config.contains(key + ".loot"));
            var state = config.getConfigurationSection(key + ".state");
            assertNotNull(state);
            var variants = state.getConfigurationSection("variants");
            assertEquals(12, variants.getKeys(false).size());
            assertEquals(faces, state.getConfigurationSection("appearances").getKeys(false));
            var path = "assets/reverie_dreams/blockstates/" + name + ".json";
            var mod = source.resolve("generated/resources/" + path);
            if (!Files.exists(mod)) mod = source.resolve("main/resources/" + path);
            var original = JsonParser.parseString(Files.readString(mod)).getAsJsonObject().getAsJsonObject("variants");
            for (var face : faces) {
                var model = state.getConfigurationSection("appearances." + face + ".model");
                for (var value : List.of(false, true)) {
                    var selector = "facing=" + face + ",powered=" + value;
                    assertEquals(face, variants.getString(selector + ".appearance"));
                    var variant = original.getAsJsonObject(selector);
                    assertEquals(variant.get("model").getAsString(), model.getString("path"));
                    for (var axis : List.of("x", "y"))
                        assertEquals(variant.has(axis) ? variant.get(axis).getAsInt() : 0, model.getInt(axis));
                }
            }
        }
    }

    @Test void gapUsesOriginalSpriteAndDoubleSidedTintedPlane() throws IOException {
        var assets = pack.resolve("resourcepack/assets/reverie_dreams");
        assertEquals(-1, Files.mismatch(source.resolve("main/resources/assets/reverie_dreams/textures/entity/gap_portal.png"),
                assets.resolve("textures/item/gap_portal.png")));
        var model = JsonParser.parseString(Files.readString(assets.resolve("models/item/gap_portal.json"))).getAsJsonObject();
        var element = model.getAsJsonArray("elements").get(0).getAsJsonObject();
        assertEquals(element.getAsJsonArray("from").get(2), element.getAsJsonArray("to").get(2));
        var faces = element.getAsJsonObject("faces");
        assertEquals(Set.of("north", "south"), faces.keySet());
        for (var face : faces.keySet()) assertEquals(0, faces.getAsJsonObject(face).get("tintindex").getAsInt());
    }
}
