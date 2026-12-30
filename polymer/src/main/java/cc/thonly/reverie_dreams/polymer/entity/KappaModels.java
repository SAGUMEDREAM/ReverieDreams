package cc.thonly.reverie_dreams.polymer.entity;

import cc.thonly.reverie_dreams.entity.KappaProfession;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.tomalbrc.bil.core.model.Model;
import de.tomalbrc.bil.file.loader.BbModelLoader;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The authored Kappa projects share one external GeckoLib animation file. Bind by bone name before BIL bakes them. */
public final class KappaModels {
    private KappaModels() {}

    public static Map<String, Model> load() {
        var clips = read("/assets/reverie_dreams/geckolib/animations/entity/kappa.animation.json").getAsJsonObject("animations");
        var models = new HashMap<String, Model>();
        var gson = new Gson();
        for (var job : KappaProfession.values()) {
            for (int style = 0; style < 4; style++) {
                String name = job.model(style);
                var project = read("/model/reverie_dreams/" + name + ".bbmodel");
                var bones = new HashMap<String, String>();
                for (var entry : project.getAsJsonArray("groups")) {
                    var group = entry.getAsJsonObject();
                    bones.put(group.get("name").getAsString(), group.get("uuid").getAsString());
                    if (!group.has("scale")) group.addProperty("scale", 1);
                }
                var animations = project.getAsJsonArray("animations");
                clips.entrySet().forEach(clip -> animations.add(gson.toJsonTree(
                        bind(clip.getKey(), clip.getValue().getAsJsonObject(), bones))));
                var bytes = project.toString().getBytes(StandardCharsets.UTF_8);
                models.put(name, new BbModelLoader().load(new ByteArrayInputStream(bytes), name));
            }
        }
        return Map.copyOf(models);
    }

    private static Clip bind(String name, JsonObject source, Map<String, String> bones) {
        var animators = new LinkedHashMap<String, Animator>();
        source.getAsJsonObject("bones").entrySet().forEach(bone -> {
            String id = bones.get(bone.getKey());
            if (id == null) throw new IllegalArgumentException(name + " references missing bone " + bone.getKey());
            var frames = new ArrayList<Frame>();
            bone.getValue().getAsJsonObject().entrySet().forEach(entry -> {
                String channel = entry.getKey();
                var values = entry.getValue();
                if (values.isJsonArray()) {
                    frames.add(frame(channel, 0, values.getAsJsonArray()));
                } else {
                    values.getAsJsonObject().entrySet().forEach(key -> frames.add(frame(channel,
                            Float.parseFloat(key.getKey()), key.getValue().getAsJsonObject().getAsJsonArray("vector"))));
                }
            });
            animators.put(id, new Animator(bone.getKey(), "bone", frames));
        });
        return new Clip(name, UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)),
                source.get("loop").getAsBoolean() ? "loop" : "once", source.get("animation_length").getAsFloat(), animators);
    }

    private static Frame frame(String channel, float time, JsonArray value) {
        float x = value.get(0).getAsFloat(), y = value.get(1).getAsFloat(), z = value.get(2).getAsFloat();
        // Undo the Bedrock axis conversion used by the Blockbench exporter.
        var point = switch (channel) {
            case "rotation" -> new Point(-x, -y, z);
            case "position" -> new Point(-x, y, z);
            case "scale" -> new Point(x, y, z);
            default -> throw new IllegalArgumentException("Unknown kappa animation channel " + channel);
        };
        return new Frame(channel, time, "linear", List.of(point));
    }

    private static JsonObject read(String path) {
        try (var input = KappaModels.class.getResourceAsStream(path)) {
            if (input == null) throw new IOException("Missing resource " + path);
            return JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException(path, e);
        }
    }

    private record Clip(String name, UUID uuid, String loop, float length, Map<String, Animator> animators) {}
    private record Animator(String name, String type, List<Frame> keyframes) {}
    private record Frame(String channel, float time, String interpolation, List<Point> data_points) {}
    private record Point(float x, float y, float z) {}
}
