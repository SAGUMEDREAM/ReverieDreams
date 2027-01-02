package cc.thonly.reverie_dreams.util;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.tags.TagKey;
import net.minecraft.tags.TagLoader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FumoCultivationTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void overlappingSourcesShareOnePulseAndNextPulseCanGrowAgain() {
        var pulse = new FumoCultivation.Pulse();
        UUID animal = UUID.randomUUID();
        pulse.begin(20);
        assertTrue(pulse.crops.add(123L));
        assertTrue(pulse.animals.add(animal));
        pulse.begin(20);
        assertFalse(pulse.crops.add(123L));
        assertFalse(pulse.animals.add(animal));
        pulse.begin(40);
        assertTrue(pulse.crops.add(123L));
        assertTrue(pulse.animals.add(animal));
    }

    @Test
    void radiusIncludesBoundaryAndExcludesCornersAndOtherFloors() {
        BlockPos origin = new BlockPos(100, 64, -100);
        assertTrue(FumoCultivation.inRange(origin, origin.offset(6, 3, 0)));
        assertFalse(FumoCultivation.inRange(origin, origin.offset(6, 0, 6)));
        assertFalse(FumoCultivation.inRange(origin, origin.offset(0, 4, 0)));
    }

    @Test
    void growthStopsAtAdulthoodAndPreservesBreedingCooldown() {
        assertEquals(-23990, FumoCultivation.acceleratedAge(-24000));
        assertEquals(0, FumoCultivation.acceleratedAge(-5));
        assertEquals(0, FumoCultivation.acceleratedAge(0));
        assertEquals(6000, FumoCultivation.acceleratedAge(6000));
    }

    @Test
    void cropSelectionExcludesMachinesTreesAndEnvironmentalRandomTicks() {
        assertTrue(FumoCultivation.isCrop(Blocks.WHEAT.defaultBlockState()));
        assertTrue(FumoCultivation.isCrop(Blocks.MELON_STEM.defaultBlockState()));
        assertTrue(FumoCultivation.isCrop(Blocks.NETHER_WART.defaultBlockState()));
        assertTrue(FumoCultivation.isCrop(Blocks.SUGAR_CANE.defaultBlockState()));
        assertFalse(FumoCultivation.isCrop(Blocks.OAK_SAPLING.defaultBlockState()));
        assertFalse(FumoCultivation.isCrop(Blocks.GRASS_BLOCK.defaultBlockState()));
        assertFalse(FumoCultivation.isCrop(Blocks.FURNACE.defaultBlockState()));
    }

    @Test
    void blockTagsRecognizeOtherGrowthTypesAndReloadWithoutStaleCache() {
        Map<TagKey<Block>, List<Holder<Block>>> previous = new HashMap<>();
        BuiltInRegistries.BLOCK.getTags().forEach(tag -> previous.put(tag.key(), tag.stream().toList()));
        try {
            for (String id : List.of("minecraft:crops", "c:crops", "c:crops/test_crop")) {
                bindCropTag(id);
                assertTrue(FumoCultivation.isCrop(Blocks.CACTUS.defaultBlockState()), id);
                assertTrue(FumoCultivation.canGrow(null, BlockPos.ZERO, Blocks.CACTUS.defaultBlockState()), id);
                assertTrue(FumoCultivation.isCrop(Blocks.STONE.defaultBlockState()), id);
                assertFalse(FumoCultivation.canGrow(null, BlockPos.ZERO, Blocks.STONE.defaultBlockState()), id);
            }
            for (String id : List.of("c:ores", "c:cropstuff", "c:crops_storage", "addon:crops/test_crop")) {
                bindCropTag(id);
                assertFalse(FumoCultivation.isCrop(Blocks.CACTUS.defaultBlockState()), id);
            }
        } finally {
            BuiltInRegistries.BLOCK.prepareTagReload(new TagLoader.LoadResult<>(Registries.BLOCK, previous)).apply();
        }
    }

    private static void bindCropTag(String id) {
        TagKey<Block> tag = TagKey.create(Registries.BLOCK, Identifier.parse(id));
        Map<TagKey<Block>, List<Holder<Block>>> tags = Map.of(tag,
                List.of(Blocks.CACTUS.builtInRegistryHolder(), Blocks.STONE.builtInRegistryHolder()));
        BuiltInRegistries.BLOCK.prepareTagReload(new TagLoader.LoadResult<>(Registries.BLOCK, tags)).apply();
    }

    @Test
    void matureCropsAreSkippedAndNaturalOnlyPlantsStillQualify() {
        var young = Blocks.WHEAT.defaultBlockState();
        assertTrue(FumoCultivation.canGrow(null, BlockPos.ZERO, young));
        assertFalse(FumoCultivation.canGrow(null, BlockPos.ZERO, young.setValue(CropBlock.AGE, 7)));
        assertTrue(FumoCultivation.canGrow(null, BlockPos.ZERO, Blocks.SUGAR_CANE.defaultBlockState()));
        assertTrue(FumoCultivation.canGrow(null, BlockPos.ZERO, Blocks.NETHER_WART.defaultBlockState()));
        assertFalse(FumoCultivation.canGrow(null, BlockPos.ZERO, Blocks.GRASS_BLOCK.defaultBlockState()));
    }

    @Test
    void samplingMatchesHalfExtraVanillaRateAndHonorsDisabledRandomTicks() {
        int selected = 0;
        int samples = 200000;
        for (long position = 0; position < samples; position++) {
            assertFalse(FumoCultivation.selected(position, 20, 0));
            assertTrue(FumoCultivation.selected(position, 20, Integer.MAX_VALUE));
            if (FumoCultivation.selected(position, 20, 3)) {
                selected++;
            }
        }
        assertEquals(30.0 / 4096, selected / (double) samples, 0.0007);
    }
}
