package cc.thonly.reverie_dreams.world.gensokyo.data;

import cc.thonly.reverie_dreams.world.gensokyo.road.GensokyoRoadNetwork;
import com.google.gson.JsonParser;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Runtime pages for the ravine and the mill. The survey area has no static lots or underground overrides. */
public final class GenbuTerrainFixture {
    private GenbuTerrainFixture() {}

    public static GensokyoMapData load() throws IOException {
        try (var header = resource("map.json"); var input = resource("map.pages")) {
            byte[] bytes = header.readAllBytes();
            var map = JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
            int width = map.get("width").getAsInt(), depth = map.get("depth").getAsInt();
            int x0 = map.getAsJsonArray("origin").get(0).getAsInt();
            int z0 = map.getAsJsonArray("origin").get(1).getAsInt();
            var pages = GensokyoPageStore.read(input, GensokyoPageCodec.checksum(bytes), width, depth).store();
            var biomes = new ArrayList<Identifier>();
            for (var entry : map.getAsJsonArray("biome_palette")) biomes.add(Identifier.parse(entry.getAsString()));

            // Common tests bootstrap vanilla only. Keep the indices of distant mod blocks and reject any
            // request for one, including through a batch cursor or a river-bend neighbour query.
            var palette = map.getAsJsonArray("surface_palette");
            var surfaces = new ArrayList<BlockState>();
            for (var entry : palette) {
                String state = entry.getAsString();
                surfaces.add(state.startsWith("minecraft:") ? GensokyoBlockStates.parse(state)
                        : Blocks.BARRIER.defaultBlockState());
            }
            var cover = new GensokyoMapLayer(pages, width, 2).overlaid((x, z, index) -> {
                if (surfaces.get(index & 65535).is(Blocks.BARRIER))
                    throw new AssertionError("Unsupported Genbu surface at " + x + "," + z + ": " + palette.get(index & 65535));
                return index;
            });
            return new GensokyoMapData(map.get("format_version").getAsInt(), map.get("map_version").getAsInt(),
                    Identifier.parse(map.get("id").getAsString()), width, depth, x0, z0, map.get("min_y").getAsInt(),
                    map.get("world_height").getAsInt(), map.get("sea_level").getAsInt(), map.get("dirt_depth").getAsInt(),
                    map.get("biome_transition").getAsInt(), null, List.copyOf(biomes), List.copyOf(surfaces),
                    new GensokyoMapLayer(pages, width, 0), new GensokyoMapLayer(pages, width, 1), cover,
                    List.of(), Map.of(), GensokyoRoadNetwork.EMPTY);
        }
    }

    private static InputStream resource(String name) {
        return Objects.requireNonNull(GenbuTerrainFixture.class.getResourceAsStream("/data/reverie_dreams/gensokyo/" + name), name);
    }
}
