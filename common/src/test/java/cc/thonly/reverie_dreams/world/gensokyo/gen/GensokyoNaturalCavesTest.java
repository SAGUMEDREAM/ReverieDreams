package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.ticks.ProtoChunkTicks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class GensokyoNaturalCavesTest {
    @BeforeAll static void bootstrap() throws Exception { GensokyoOreGenerationTest.bootstrap(); }

    static GensokyoMapData map(int top, int surface, List<GensokyoMapData.Anchor> anchors,
                               Map<Long, List<GensokyoMapData.UndergroundBlock>> underground) {
        short[] heights = new short[256 * 256], surfaces = new short[256 * 256];
        Arrays.fill(heights, (short) top); Arrays.fill(surfaces, (short) surface);
        return new GensokyoMapData(1, 50, Identifier.parse("test:caves"), 256, 256, 0, 0,
                0, 256, 128, 3, 0, new GensokyoMapData.Spawn(new BlockPos(128, top + 1, 128), 0, 0),
                List.of(Biomes.PLAINS.identifier()), List.of(Blocks.GRASS_BLOCK.defaultBlockState(),
                Blocks.WATER.defaultBlockState(), Blocks.LAVA.defaultBlockState()), heights, new byte[256 * 256],
                surfaces, anchors, underground);
    }

    @Test void optimizedPredicateMatchesOriginalNoiseAcrossBothFadeBands() {
        var caves = new GensokyoNaturalCaves(map(200, 0, List.of(), Map.of()));
        var a = new ImprovedNoise(RandomSource.create(0x47454e534f4b594fL));
        var b = new ImprovedNoise(RandomSource.create(0x434156455f425f31L));
        var rooms = new ImprovedNoise(RandomSource.create(0x434156455f435f32L));
        for (int x = -32; x < 32; x++) for (int z = -32; z < 32; z++) {
            int roof = 33 + Math.floorMod(31 * x + z, 160);
            for (int y = 31; y <= roof + 1; y++) {
                double fade = Math.min(1, Math.min(y - 32, roof - y) / 16.0);
                double first = Math.abs(a.noise(x / 48.0, y / 32.0, z / 48.0));
                double second = Math.abs(b.noise(x / 48.0, y / 32.0, z / 48.0));
                boolean expected = first < .075 * fade && second < .075 * fade
                        || first < .24 * fade && rooms.noise(x / 80.0, y / 48.0, z / 80.0) > .58 + (1 - fade) * .3;
                if (caves.cave(x, y, z, roof) != expected) fail("Mismatch at " + x + "," + y + "," + z);
            }
        }
    }

    @Test void buriedCavesExistHaveStandingSpaceAndAreDeterministic() {
        var a = new GensokyoNaturalCaves(map(200, 0, List.of(), Map.of()));
        var b = new GensokyoNaturalCaves(map(200, 0, List.of(), Map.of()));
        int air = 0, standing = 0;
        for (int x = 64; x < 144; x++) for (int z = 64; z < 144; z++) {
            int roof = a.ceiling(x, z), run = 0;
            assertEquals(152, roof);
            for (int y = 0; y <= 200; y++) {
                boolean cave = a.cave(x, y, z, roof);
                assertEquals(cave, b.cave(x, y, z, b.ceiling(x, z)));
                if (cave) {
                    air++; run++;
                    assertTrue(y > 32 && y < 152, "bedrock and 48-block surface shell");
                    if (run == 3) standing++;
                } else run = 0;
            }
        }
        assertTrue(air > 2000 && standing > 100, "air=" + air + " standing=" + standing);
        System.out.println("CAVE_VOLUME air=" + air + " standing-columns=" + standing);
    }

    @Test void nearbyCliffsVoidAndMapEdgesKeepTheirSideShell() {
        var flat = map(200, 0, List.of(), Map.of());
        for (int z = 0; z < 256; z++) for (int x = 0; x <= 96; x++) flat.heights()[flat.index(x, z)] = 80;
        var caves = new GensokyoNaturalCaves(flat);
        assertEquals(32, caves.ceiling(128, 128), "cliff 32 blocks away constrains the whole chunk");
        assertEquals(152, caves.ceiling(160, 128), "far terrain can still contain caves");
        assertTrue(caves.ceiling(16, 128) < 33, "map boundary never gets an opening");
        flat.heights()[flat.index(192, 128)] = (short) GensokyoMapData.NO_SURFACE;
        assertTrue(new GensokyoNaturalCaves(flat).ceiling(176, 128) < 33, "authored void is an exposed side");
    }

    @Test void coverIsMeasuredFromTheWaterAndLavaBedInsteadOfTheirSurface() {
        var water = map(200, 1, List.of(), Map.of());
        int bed = 200 - GensokyoChunkGenerator.waterDepthAt(water, 128, 128) - 1;
        assertTrue(new GensokyoNaturalCaves(water).ceiling(128, 128) <= bed - 48);
        var lava = new GensokyoNaturalCaves(map(200, 2, List.of(), Map.of()));
        assertEquals(200 - GensokyoChunkGenerator.LAVA_DEPTH - 48, lava.ceiling(128, 128));
    }

    @Test void sparseUndergroundWallsReserveTheirWholeHeightAndABuffer() {
        var map = map(200, 0, List.of(), Map.of(ChunkPos.pack(8, 8), List.of(
                new GensokyoMapData.UndergroundBlock(128, 70, 128, Blocks.STONE_BRICKS.defaultBlockState()))));
        var caves = new GensokyoNaturalCaves(map);
        for (int x = 112; x < 160; x++) for (int z = 112; z < 160; z++)
            assertEquals(0, caves.ceiling(x, z), "whole footprint + 16 blocks; no sideways breach");
        assertEquals(152, caves.ceiling(80, 128));
    }

    @Test void allTemplateRotationsMirrorsAndScalesFitInsideReservedBounds() {
        var size = new BlockPos(13, 80, 9);
        for (var rotation : Rotation.values()) for (var mirror : Mirror.values()) for (float scale : new float[]{.25F, 1, 2.5F, 4}) {
            var anchor = new GensokyoMapData.Anchor(Identifier.parse("test:anchor"), "template", Identifier.parse("test:building"),
                    null, new BlockPos(100, 150, 120), rotation.name(), mirror.name(), 1, scale);
            var box = GensokyoNaturalCaves.templateBounds(anchor, size);
            for (int x = 0; x < Math.round(size.getX() * scale); x++)
                for (int z = 0; z < Math.round(size.getZ() * scale); z++) {
                    var actual = StructureTemplate.transform(new BlockPos(x, 0, z), mirror, rotation, BlockPos.ZERO).offset(anchor.pos());
                    assertTrue(box.isInside(actual), anchor.toString());
                }
        }
    }

    @Test void oldHellAndItsSurroundingBufferAreReservedAtEveryDepth() {
        var base = map(200, 0, List.of(), Map.of());
        var oldHell = new GensokyoMapData(1, 50, Identifier.parse("reverie_dreams:gensokyo"), 256, 256,
                3152, 7488, 0, 256, 128, 3, 0, base.spawn(), base.biomePalette(), base.surfacePalette(),
                base.heights(), base.biomes(), base.surfaces(), List.of(), Map.of());
        var caves = new GensokyoNaturalCaves(oldHell);
        assertEquals(0, caves.ceiling(3280 - 32, 7570));
        assertEquals(0, caves.ceiling(3280, 7570));
        assertEquals(0, caves.ceiling(3340, 7640));
    }

    @Test void realChunksColumnQueriesAndHeightmapsAgreeAcrossAChunkSeam() throws Exception {
        var map = map(200, 0, List.of(), Map.of());
        var generator = GensokyoBorderGenerationTest.generator(map);
        var accessor = LevelHeightAccessor.create(0, 256);
        var factory = PalettedContainerFactory.create(GensokyoOreGenerationTest.registries);
        int air = 0;
        for (var cp : List.of(new ChunkPos(7, 8), new ChunkPos(8, 8))) {
            var sections = new LevelChunkSection[16];
            for (int i = 0; i < sections.length; i++) sections[i] = new LevelChunkSection(
                    new PalettedContainer<>(Blocks.AIR.defaultBlockState(), factory.blockStatesStrategy()), factory.createForBiomes());
            var chunk = new ProtoChunk(cp, UpgradeData.EMPTY, sections, new ProtoChunkTicks<>(), new ProtoChunkTicks<>(), accessor, factory, null);
            generator.fillFromNoise(null, null, null, chunk).join();
            for (int x = cp.getMinBlockX(); x <= cp.getMaxBlockX(); x++) for (int z = cp.getMinBlockZ(); z <= cp.getMaxBlockZ(); z++) {
                var column = generator.getBaseColumn(x, z, accessor, null);
                for (int y = 0; y < 256; y++) {
                    var state = chunk.getBlockState(new BlockPos(x, y, z));
                    assertEquals(state, column.getBlock(y), "chunk/column mismatch at " + x + "," + y + "," + z);
                    if (y > 32 && y < 152 && state.isAir()) air++;
                    if (y == 0) assertTrue(state.is(Blocks.BEDROCK));
                    if (y >= 152 && y < 197) assertTrue(state.is(Blocks.STONE));
                }
                for (var type : List.of(Heightmap.Types.WORLD_SURFACE_WG, Heightmap.Types.OCEAN_FLOOR_WG))
                    assertEquals(201, chunk.getOrCreateHeightmapUnprimed(type).getFirstAvailable(x & 15, z & 15));
            }
        }
        assertTrue(air > 100, "native chunk path really contains caves");
    }
}
