package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.fabric.datagen.generator.AbstractJsonElementWriterProvider;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.core.HolderLookup;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;

/** Original Mojang JSON is provider input; models, states and items still pass through datagen. */
public final class SulfurDataProvider extends AbstractJsonElementWriterProvider {
    public SulfurDataProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> lookup) { super(output, lookup); }
    public static JsonObject source() {
        try (var stream = SulfurDataProvider.class.getResourceAsStream("/datagen/sulfur-26.2.json")) {
            if (stream == null) throw new IllegalStateException("Missing original 26.2 sulfur asset catalog");
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
    }
    @Override protected void configured(HolderLookup.Provider lookup) {
        source().getAsJsonObject("files").entrySet().forEach(entry -> path2JsonElement.put(entry.getKey(), entry.getValue()));
    }
    @Override public String getName() { return "26.2 decorative sulfur assets"; }
}
