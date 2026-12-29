package cc.thonly.reverie_dreams.polymer.entity;

import cc.thonly.reverie_dreams.entity.LunarRabbit;
import com.google.gson.JsonParser;
import de.tomalbrc.bil.core.model.Model;
import de.tomalbrc.bil.file.loader.BbModelLoader;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/** Bind the native civilian textures before BIL builds its pack. All three soldiers share UVs. */
public final class LunarRabbitModels {
    private LunarRabbitModels() {}

    public static List<Model> load() {
        try (var input = resource("/model/reverie_dreams/rabbit_unit_0.bbmodel")) {
            var model = JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
            var texture = model.getAsJsonArray("textures").get(0).getAsJsonObject();
            var models = new ArrayList<Model>();
            for (var duty : LunarRabbit.Duty.values()) {
                if (duty.armed()) continue;
                for (int style = 0; style < 4; style++) {
                    String outfit = duty.key() + "_" + style;
                    String name = "lunar_rabbit_" + outfit;
                    try (var png = resource("/assets/reverie_dreams/textures/entity/lunar_rabbit/" + outfit + ".png")) {
                        texture.addProperty("source", "data:image/png;base64," + Base64.getEncoder().encodeToString(png.readAllBytes()));
                    }
                    texture.addProperty("name", name + ".png");
                    model.addProperty("name", name);
                    model.addProperty("model_identifier", name);
                    var bytes = model.toString().getBytes(StandardCharsets.UTF_8);
                    models.add(new BbModelLoader().load(new ByteArrayInputStream(bytes), name));
                }
            }
            return List.copyOf(models);
        } catch (IOException e) {
            throw new UncheckedIOException("Loading lunar rabbit outfits", e);
        }
    }

    private static InputStream resource(String path) throws IOException {
        var input = LunarRabbitModels.class.getResourceAsStream(path);
        if (input == null) throw new IOException("Missing lunar rabbit resource " + path);
        return input;
    }
}
