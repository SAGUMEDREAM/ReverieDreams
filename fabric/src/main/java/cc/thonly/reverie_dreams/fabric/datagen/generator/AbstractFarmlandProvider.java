package cc.thonly.reverie_dreams.fabric.datagen.generator;

import cc.thonly.reverie_dreams.fabric.util.DataProviderHelper;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapLoader;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.zip.GZIPInputStream;
import cc.thonly.reverie_dreams.world.gensokyo.data.FarmlandPlan;
import cc.thonly.reverie_dreams.world.gensokyo.data.FarmlandCompiler;
import net.minecraft.resources.Identifier;

public abstract class AbstractFarmlandProvider implements DataProvider {
    private final Path output;
    private final String inputResource;

    protected AbstractFarmlandProvider(FabricPackOutput output, Identifier id, String inputResource) {
        this.output=output.createPathProvider(PackOutput.Target.DATA_PACK,"gensokyo").file(id,"bin.gz");
        this.inputResource=inputResource;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        return CompletableFuture.runAsync(() -> {
            try {
                var plan = readPlan();
                var map = GensokyoMapLoader.get(GensokyoChunkGenerator.DEFAULT_MAP);
                DataProviderHelper.write(cache, output, FarmlandCompiler.compile(plan, map));
            } catch (IOException error) {
                throw new IllegalStateException("Cannot compile human farmland from " + inputResource, error);
            }
        });
    }

    private FarmlandPlan readPlan() throws IOException {
        try (var resource = AbstractFarmlandProvider.class.getResourceAsStream(inputResource)) {
            if (resource == null) {
                throw new IOException("Missing farmland authoring source");
            }
            try (var reader = new InputStreamReader(new GZIPInputStream(resource), StandardCharsets.UTF_8)) {
                return FarmlandPlan.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader)).getOrThrow(IOException::new);
            }
        }
    }
}
