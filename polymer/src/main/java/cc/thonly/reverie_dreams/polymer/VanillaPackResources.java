package cc.thonly.reverie_dreams.polymer;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import eu.pb4.polymer.resourcepack.api.PackResource;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

/** Compatibility at the server pack boundary, without rewriting artist or library assets. */
final class VanillaPackResources {
    private VanillaPackResources() {}

    static PackResource convert(String path, PackResource source) {
        return switch (path) {
            case "assets/reverie_dreams/textures/block/fumo/flanny_wings.png",
                 "assets/reverie_dreams/textures/block/fumo/bnuuy_ears.png" -> alignMipLevels(path, source);
            case "assets/trinkets-patch/models/sgui/button_32.json",
                 "assets/trinkets-patch/models/sgui/button_32_right.json",
                 "assets/trinkets-patch/models/sgui/elements/filler.json" -> particle(source, false);
            default -> path.startsWith("assets/bil/models/item/") && path.endsWith(".json")
                    ? particle(source, true) : source;
        };
    }

    private static PackResource particle(PackResource source, boolean locator) {
        String json = source.asString();
        if (json == null || json.contains("\"particle\"")) return source;
        JsonObject model = JsonParser.parseString(json).getAsJsonObject();
        // BIL emits empty models for left/right hand attachment points. Never
        // substitute a texture for real faces or an inherited BIL model.
        if (locator && (model.has("parent") || model.has("elements") && !model.getAsJsonArray("elements").isEmpty())) {
            return source;
        }
        var textures = model.has("textures") ? model.getAsJsonObject("textures") : new JsonObject();
        if (textures.has("particle")) return source;
        textures.addProperty("particle", textures.has("layer0") ? "#layer0" : "minecraft:block/glass");
        model.add("textures", textures);
        return PackResource.fromJson(model);
    }

    // A single odd-sized sprite disables mipmapping for the entire block atlas.
    // Replicate whole texels at the smallest integer scale preserving the aspect ratio.
    private static PackResource alignMipLevels(String path, PackResource source) {
        try (var in = source.getStream(); var out = new ByteArrayOutputStream()) {
            var sprite = ImageIO.read(in);
            if (sprite == null) throw new IOException("Invalid PNG");
            int factor = 16 / Math.min(16, Integer.lowestOneBit(sprite.getWidth() | sprite.getHeight()));
            if (factor == 1) return source;
            var aligned = new BufferedImage(sprite.getWidth() * factor, sprite.getHeight() * factor, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < aligned.getHeight(); y++) {
                for (int x = 0; x < aligned.getWidth(); x++) {
                    aligned.setRGB(x, y, sprite.getRGB(x / factor, y / factor));
                }
            }
            if (!ImageIO.write(aligned, "png", out)) throw new IOException("No PNG writer");
            return PackResource.of(out.toByteArray());
        } catch (IOException error) {
            throw new UncheckedIOException("Cannot prepare block sprite " + path, error);
        }
    }
}
