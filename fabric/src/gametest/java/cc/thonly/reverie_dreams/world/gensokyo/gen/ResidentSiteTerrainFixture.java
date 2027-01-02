package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapLoader;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Reads the production column generator; only the resulting local stencil is copied to a test world. */
public final class ResidentSiteTerrainFixture {
    private ResidentSiteTerrainFixture() {}

    public static Map<BlockPos, BlockState> surfaceAround(Identifier anchor, Holder<Biome> biome) {
        var map = GensokyoMapLoader.get(GensokyoChunkGenerator.DEFAULT_MAP);
        var home = GensokyoResidentSites.origin(map, anchor).orElseThrow();
        var generator = new GensokyoChunkGenerator(new FixedBiomeSource(biome), GensokyoChunkGenerator.DEFAULT_MAP);
        var result = new HashMap<BlockPos, BlockState>();
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            final int dx = x, dz = z;
            generator.emitColumn(home.getX() + x, home.getZ() + z, (bottom, top, state) -> {
                for (int y = -3; y <= 4; y++) if (home.getY() + y >= bottom && home.getY() + y < top)
                    result.put(new BlockPos(dx, y, dz), state);
            });
        }
        return result;
    }

    public static Map<BlockPos, BlockState> around(Identifier anchor, BlockPos offset) {
        int width = 1024, depth = 1216, sea = 640;
        short[] heights = new short[width * depth];
        Arrays.fill(heights, (short) (sea + 112));
        var marker = Identifier.parse("reverie_dreams:test_authored_map");
        var map = new GensokyoMapData(1, 75, GensokyoChunkGenerator.DEFAULT_MAP, width, depth, 3264, 7552,
                0, 1280, sea, 3, 0, new GensokyoMapData.Spawn(new BlockPos(3424, sea + 44, 8656), 0, 0),
                List.of(), List.of(Blocks.GRASS_BLOCK.defaultBlockState()), heights, new byte[heights.length],
                new short[heights.length], List.of(new GensokyoMapData.Anchor(marker, "marker", null, null,
                BlockPos.ZERO, "NONE", "NONE", 1, 1)), Map.of());
        var home = GensokyoResidentSites.origin(map, anchor).orElseThrow().offset(offset);
        var result = new HashMap<BlockPos, BlockState>();
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            var spans = GensokyoOldHellTerrain.column(map, home.getX() + x, home.getZ() + z);
            for (int y = -3; y <= 4; y++) {
                int height = home.getY() + y;
                BlockState state = Blocks.STONE.defaultBlockState();
                for (var span : spans) if (height >= span.bottom() && height < span.top()) state = span.state();
                result.put(new BlockPos(x, y, z), state);
            }
        }
        return result;
    }
}
