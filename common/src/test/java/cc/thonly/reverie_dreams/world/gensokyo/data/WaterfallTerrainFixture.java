package cc.thonly.reverie_dreams.world.gensokyo.data;

import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Blocks;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.zip.GZIPInputStream;

/** Real height/stone-eligibility fixture, not a reconstructed world or biome registry. */
public final class WaterfallTerrainFixture {
    private static final String BASE = "/data/reverie_dreams/gensokyo/";

    private WaterfallTerrainFixture() {}

    public static GensokyoMapData load() throws IOException {
        try (var reader = new InputStreamReader(resource("map.json"), StandardCharsets.UTF_8)) {
            var header = JsonParser.parseReader(reader).getAsJsonObject();
            int width = header.get("width").getAsInt(), depth = header.get("depth").getAsInt();
            int originX = header.getAsJsonArray("origin").get(0).getAsInt();
            int originZ = header.getAsJsonArray("origin").get(1).getAsInt();
            var layers = header.getAsJsonObject("layers");
            String heightFile = layers.get("heightmap").getAsString();
            String surfaceFile = layers.get("surfaces").getAsString();
            short[] fullHeights, fullSurfaces;
            try (var input = layer(heightFile)) {
                fullHeights = GensokyoLayerDecoder.readShorts(input, width * depth, heightFile.contains(".delta") ? width : 0);
            }
            try (var input = layer(surfaceFile)) {
                fullSurfaces = GensokyoLayerDecoder.readSurfaces(input, width * depth, surfaceFile.contains(".pal4"));
            }
            int x0 = 5216, z0 = 4832, cropWidth = 448, cropDepth = 512;
            short[] heights = new short[cropWidth * cropDepth], surfaces = new short[heights.length];
            var palette = header.getAsJsonArray("surface_palette");
            for (int z = 0; z < cropDepth; z++) {
                for (int x = 0; x < cropWidth; x++) {
                    int source = x0 + x - originX + (z0 + z - originZ) * width;
                    int target = x + z * cropWidth;
                    heights[target] = fullHeights[source];
                    // An eligibility mask: BARRIER explicitly means "not a stone candidate".
                    surfaces[target] = (short) (palette.get(fullSurfaces[source] & 0xffff)
                            .getAsString().equals("minecraft:stone") ? 0 : 1);
                }
            }
            return new GensokyoMapData(1, header.get("map_version").getAsInt(), Identifier.parse(header.get("id").getAsString()),
                    cropWidth, cropDepth, x0, z0, header.get("min_y").getAsInt(), header.get("world_height").getAsInt(),
                    header.get("sea_level").getAsInt(), 3, 0, new GensokyoMapData.Spawn(new BlockPos(x0, 710, z0), 0, 0),
                    List.of(Identifier.withDefaultNamespace("stony_peaks")),
                    List.of(Blocks.STONE.defaultBlockState(), Blocks.BARRIER.defaultBlockState()),
                    heights, new byte[heights.length], surfaces, List.of(), Map.of());
        }
    }

    private static InputStream resource(String name) {
        return Objects.requireNonNull(WaterfallTerrainFixture.class.getResourceAsStream(BASE + name), name);
    }

    private static InputStream layer(String name) throws IOException {
        return name.endsWith(".gz") ? new GZIPInputStream(resource(name)) : resource(name);
    }
}
