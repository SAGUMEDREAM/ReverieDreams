package cc.thonly.reverie_dreams.paper.wardrobe;

import cc.thonly.reverie_dreams.paper.wardrobe.WearableCatalog.Kind;
import cc.thonly.reverie_dreams.paper.wardrobe.WearableCatalog.Slot;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WearableTest {
    private final WearableCatalog catalog = new WearableCatalog();
    private final Path source = Path.of(System.getProperty("mod.sourceDirectory"), "main/resources/assets/reverie_dreams");
    private final Path pack = Path.of(System.getProperty("craftengine.packDirectory"), "resourcepack/assets/reverie_dreams");

    @Test void exclusiveCapeSlotHasNoDisplayAndKeepsExistingOrder() {
        assertEquals(Slot.CAPE, catalog.slot("reverie_dreams:hakurei_ribbon"));
        assertEquals(Slot.CAPE, catalog.slot("reverie_dreams:tengu_charm"));
        assertEquals(Slot.CAPE, catalog.slot("reverie_dreams:graze_bell"));
        assertNull(catalog.find("reverie_dreams:graze_bell"));
        assertNull(catalog.slot("other:graze_bell"));
        assertEquals(3, Slot.CAPE.ordinal());
        assertNull(Slot.at(0));
        assertNull(Slot.at(8));
        for (var slot : Slot.values()) assertSame(slot, Slot.at(slot.menuIndex()));
    }

    @Test void threeDistinctVanitySlotsAndTwelveRituals() {
        assertEquals(24, catalog.all().size());
        assertEquals(4, catalog.all().stream().filter(p -> p.slot() == Slot.HORNS).count());
        assertEquals(8, catalog.all().stream().filter(p -> p.slot() == Slot.TAILS).count());
        var ids = new HashSet<Integer>();
        for (var piece : catalog.all()) {
            if (piece.slot() == Slot.WINGS) assertTrue(ids.add(piece.ritual()));
            else assertEquals(-1, piece.ritual());
        }
        assertEquals(Set.of(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11), ids);
        assertEquals(Kind.NINE, catalog.find("reverie_dreams:nine_fox_tails").kind());
        assertNull(catalog.find("reverie_dreams:wing_blank"));
    }

    @Test void boxGeometrySkinAndUvMatchEveryOriginalBone() throws IOException {
        int bones = 0, boxes = 0;
        var models = new HashSet<String>();
        for (var piece : catalog.all()) {
            String name = piece.id().split(":")[1];
            String kind = piece.slot() == Slot.WINGS ? "wing" : "adornment";
            var original = source.resolve(kind + "_models/" + name + ".geo.json");
            var shape = json(original).getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
            int width = shape.getAsJsonObject("description").get("texture_width").getAsInt();
            int height = shape.getAsJsonObject("description").get("texture_height").getAsInt();
            assertEquals(-1, Files.mismatch(source.resolve("textures/entity/" + kind + "/" + name + ".png"),
                    pack.resolve("textures/item/worn/" + name + ".png")), name);
            assertEquals(piece.bones().size(), shape.getAsJsonArray("bones").size());
            for (int i = 0; i < piece.bones().size(); i++) {
                var joint = piece.bones().get(i);
                var bone = shape.getAsJsonArray("bones").get(i).getAsJsonObject();
                assertEquals(joint.name(), bone.get("name").getAsString());
                assertTrue(models.add(joint.model()));
                var definition = json(pack.resolve("items/" + joint.model() + ".json")).getAsJsonObject("model");
                assertEquals("minecraft:model", definition.get("type").getAsString());
                assertEquals("reverie_dreams:item/" + joint.model(), definition.get("model").getAsString());
                var model = json(pack.resolve("models/item/" + joint.model() + ".json"));
                assertEquals("reverie_dreams:item/worn/" + name, model.getAsJsonObject("textures").get("body").getAsString());
                var elements = model.getAsJsonArray("elements");
                var cubes = bone.getAsJsonArray("cubes");
                assertEquals(cubes.size(), elements.size());
                bones++;
                for (int j = 0; j < elements.size(); j++) {
                    var box = cubes.get(j).getAsJsonObject();
                    var element = elements.get(j).getAsJsonObject();
                    var pivot = bone.getAsJsonArray("pivot");
                    var size = box.getAsJsonArray("size");
                    for (int axis = 0; axis < 3; axis++) {
                        double offset = value(box.getAsJsonArray("origin"), axis) - value(pivot, axis);
                        double length = value(size, axis);
                        double start = axis == 1 ? -offset - length : offset;
                        assertEquals(start, value(element.getAsJsonArray("from"), axis) - 8, 1e-5);
                        assertEquals(start + length, value(element.getAsJsonArray("to"), axis) - 8, 1e-5);
                        if (!box.has("rotation")) assertFalse(element.has("rotation"));
                        else {
                            var rotation = element.getAsJsonObject("rotation");
                            String active = rotation.get("axis").getAsString();
                            assertEquals(value(box.getAsJsonArray("rotation"), axis),
                                    "xyz".indexOf(active) == axis ? rotation.get("angle").getAsDouble() : 0, 1e-5);
                            double p = value(box.getAsJsonArray("pivot"), axis) - value(pivot, axis);
                            assertEquals(axis == 1 ? -p : p, value(rotation.getAsJsonArray("origin"), axis) - 8, 1e-5);
                        }
                    }
                    verifyFaces(element.getAsJsonObject("faces"), box.getAsJsonArray("uv"), size, width, height);
                    boxes++;
                }
            }
        }
        assertEquals(148, bones);
        assertEquals(960, boxes);
    }

    private static void verifyFaces(JsonObject faces, JsonArray origin, JsonArray size, int width, int height) {
        double u = value(origin, 0), v = value(origin, 1);
        double x = value(size, 0), y = value(size, 1), z = value(size, 2);
        // ModelPart.Cube unrolls four side faces west-to-south, starting below the two caps.
        double cursor = u;
        for (String face : List.of("west", "north", "east", "south")) {
            double length = face.equals("west") || face.equals("east") ? z : x;
            checkUv(faces, face, width, height, cursor + length, v + z + y, cursor, v + z);
            cursor += length;
        }
        checkUv(faces, "down", width, height, u + z, v, u + z + x, v + z);
        checkUv(faces, "up", width, height, u + z + x, v + z, u + z + 2 * x, v);
    }

    private static void checkUv(JsonObject faces, String face, int width, int height, double... expected) {
        var data = faces.getAsJsonObject(face);
        assertEquals("#body", data.get("texture").getAsString());
        var uv = data.getAsJsonArray("uv");
        for (int i = 0; i < 4; i++) {
            assertTrue(value(uv, i) >= 0 && value(uv, i) <= 16);
            assertEquals(expected[i], value(uv, i) * (i % 2 == 0 ? width : height) / 16, 1e-5);
        }
    }

    @Test void animationsKeepEachJointAttachedAndResetBetweenPoses() {
        for (var piece : catalog.all()) {
            var rig = new WearablePose(piece);
            var body = new Matrix4f().rotateY(.32f).rotateX(WearablePose.PI);
            var idle = WearablePose.Frame.ritual(17, 0);
            rig.sample(body, idle);
            var first = new Matrix4f(rig.bone(0));
            for (int tick = 0; tick < 80; tick += 2) {
                float alpha = tick / 80f;
                var frame = new WearablePose.Frame(tick, tick * .7f, alpha, 1 - 2 * alpha, alpha, alpha, 1 - alpha,
                        alpha, 1 - alpha, alpha, 1 - alpha, -1, alpha * 2 - 1);
                rig.sample(body, frame);
                for (int i = 0; i < piece.bones().size(); i++) {
                    var pose = rig.bone(i);
                    assertTrue(pose.isFinite(), piece.id());
                    assertEquals(1, pose.determinant(), 1e-4);
                    var b = piece.bones().get(i);
                    if (b.parent() >= 0) {
                        var expected = rig.bone(b.parent()).transformPosition(new Vector3f(b.x(), b.y(), b.z()));
                        assertTrue(expected.distance(pose.getTranslation(new Vector3f())) < .00001f, b.name());
                    }
                    if (piece.slot() == Slot.WINGS) {
                        var spark = WingEffects.point(piece.kind(), tick, alpha, i % 2 == 0 ? 1 : -1, i % 4);
                        assertTrue(Float.isFinite(spark.x() + spark.y() + spark.z()));
                    }
                }
            }
            rig.sample(body, idle);
            assertTrue(first.equals(rig.bone(0), .00001f));
        }
    }

    @Test void tailFoodResponsesUseExactCuisineIds() {
        String tofu = "reverie_dreams:cuisine/fried_tofu";
        assertTrue(WearableMotion.favorite(Kind.NINE, tofu));
        assertTrue(WearableMotion.favorite(Kind.FOX, tofu));
        assertTrue(WearableMotion.favorite(Kind.CAT, "reverie_dreams:cuisine/secret_dried_fish"));
        assertTrue(WearableMotion.favorite(Kind.RABBIT, "reverie_dreams:cuisine/mochi"));
        assertTrue(WearableMotion.favorite(Kind.WOLF, "reverie_dreams:cuisine/bamboo_shoots_fried_meat"));
        assertTrue(WearableMotion.favorite(Kind.TANUKI, "reverie_dreams:cuisine/rice_ball"));
        assertFalse(WearableMotion.favorite(Kind.CAT, tofu));
        assertFalse(WearableMotion.favorite(Kind.FOX, "example:cuisine/fried_tofu"));
    }

    private static JsonObject json(Path path) throws IOException {
        return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
    }

    private static double value(JsonArray array, int index) { return array.get(index).getAsDouble(); }
}
