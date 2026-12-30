package cc.thonly.reverie_dreams.paper.npc;

import com.destroystokyo.paper.profile.ProfileProperty;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/** A bounded textures property. New properties must also pass Paper's Mojang signature validation. */
record SkinTexture(String value, String signature) {
    static SkinTexture parse(JsonObject data, String variant) throws IOException {
        try {
            var value = data.get("value").getAsString();
            var signature = data.get("signature").getAsString();
            if (value.length() > 16384 || signature.length() > 4096
                    || Base64.getDecoder().decode(signature).length == 0) throw new IOException("Missing skin signature");
            byte[] bytes = Base64.getDecoder().decode(value);
            var textures = JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8))
                    .getAsJsonObject().getAsJsonObject("textures");
            var skin = textures.getAsJsonObject("SKIN");
            if (!skin.get("url").getAsString().matches("https?://textures\\.minecraft\\.net/texture/[a-f0-9]{32,64}"))
                throw new IOException("Invalid skin origin");
            var metadata = skin.getAsJsonObject("metadata");
            String actual = metadata != null && metadata.has("model") ? metadata.get("model").getAsString() : "classic";
            if (!variant.equals(actual)) throw new IOException("Mismatched skin variant");
            return new SkinTexture(value, signature);
        } catch (RuntimeException invalid) {
            throw new IOException("Malformed texture property");
        }
    }

    ProfileProperty property() { return new ProfileProperty("textures", value, signature); }
    @Override public String toString() { return "SkinTexture[redacted]"; }
}
