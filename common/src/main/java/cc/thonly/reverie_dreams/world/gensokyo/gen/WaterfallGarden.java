package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.block.base.AbstractCropBlock;
import cc.thonly.reverie_dreams.registry.content.block.RDCropBlocks;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** A small kappa nursery adjoining the freight stop beneath the upper river. */
final class WaterfallGarden {
    private WaterfallGarden() {
    }

    static void build(CavePlan p) {
        vault(p);
        cistern(p);
        var cucumber = (AbstractCropBlock) RDCropBlocks.CUCUMBER.getCropBlock().asBlock();
        for (int center : new int[]{5389, 5403}) {
            growBay(p, center, cucumber);
        }
        pottingBench(p);
    }

    private static void vault(CavePlan p) {
        p.box(5380, 729, 4945, 5412, 741, 4962, Blocks.TUFF);
        p.box(5381, 731, 4946, 5411, 735, 4961, Blocks.AIR);
        p.box(5382, 736, 4947, 5410, 737, 4960, Blocks.AIR);
        p.box(5383, 738, 4949, 5409, 739, 4958, Blocks.AIR);
        p.box(5385, 740, 4951, 5407, 740, 4956, Blocks.AIR);
        p.box(5381, 730, 4946, 5411, 730, 4961, Blocks.POLISHED_TUFF);
        p.box(5381, 730, 4951, 5411, 730, 4953, Blocks.SPRUCE_PLANKS);
        p.box(5380, 730, 4957, 5410, 730, 4959, Blocks.TUFF_BRICKS);

        // Keep the three-wide unloading entrance clear to the underside of the lintel.
        p.box(5380, 731, 4957, 5380, 734, 4959, Blocks.AIR);
        for (int z : new int[]{4956, 4960}) {
            p.box(5381, 731, z, 5381, 734, z, Blocks.STRIPPED_SPRUCE_LOG);
            p.put(5381, 731, z, Blocks.CHISELED_TUFF_BRICKS);
        }
        p.box(5381, 735, 4956, 5381, 735, 4960, WaterfallCave.beam(false));
        p.put(5381, 735, 4958, Blocks.OCHRE_FROGLIGHT);

        for (int x : new int[]{5384, 5394, 5398, 5408}) {
            for (int z : new int[]{4947, 4960}) {
                p.put(x, 731, z, Blocks.CHISELED_TUFF_BRICKS);
                p.box(x, 732, z, x, 735, z, Blocks.STRIPPED_SPRUCE_LOG);
                p.put(x, 736, z, Blocks.WAXED_WEATHERED_CUT_COPPER);
            }
            p.box(x, 737, 4947, x, 737, 4960, WaterfallCave.beam(false));
        }
        for (int x : new int[]{5381, 5411}) {
            p.box(x, 731, 4946, x, 733, 4949, Blocks.TUFF_BRICKS);
            p.box(x, 734, 4946, x, 734, 4948, Blocks.MOSS_BLOCK);
            p.put(x, 734, 4949, Blocks.LANTERN);
            p.box(x, 731, 4951, x, 731, 4953, Blocks.POLISHED_TUFF);
            p.put(x, 732, 4952, Blocks.POTTED_FERN);
        }
        p.box(5411, 731, 4957, 5411, 732, 4961, Blocks.TUFF_BRICKS);
        p.box(5411, 733, 4959, 5411, 733, 4961, Blocks.MOSS_BLOCK);
        p.put(5411, 733, 4958, Blocks.LANTERN);
        p.put(5411, 734, 4960, Blocks.POTTED_AZALEA);
    }

    private static void cistern(CavePlan p) {
        // The glass and the entire tank fit in one chunk. The feed line is solid at the aisle.
        p.box(5394, 731, 4946, 5398, 735, 4946, Blocks.WAXED_WEATHERED_CUT_COPPER);
        p.box(5395, 731, 4947, 5397, 734, 4947, Blocks.GLASS);
        p.box(5395, 735, 4947, 5397, 735, 4947, Blocks.WAXED_CHISELED_COPPER);
        p.box(5395, 731, 4946, 5397, 734, 4946, Blocks.WATER);
        p.box(5395, 730, 4946, 5397, 730, 4946, Blocks.SEA_LANTERN);
        p.box(5396, 730, 4947, 5396, 730, 4952, Blocks.WAXED_WEATHERED_CUT_COPPER);
        p.box(5389, 730, 4952, 5403, 730, 4952, Blocks.WAXED_WEATHERED_CUT_COPPER);
        p.put(5396, 730, 4952, Blocks.WAXED_CHISELED_COPPER);

        // Keep each channel and its end caps within a single chunk, even at x = 5391.
        BlockState grate = Blocks.WAXED_WEATHERED_COPPER_GRATE.defaultBlockState()
                .setValue(BlockStateProperties.WATERLOGGED, true);
        p.box(5386, 730, 4952, 5390, 730, 4952, grate);
        p.box(5402, 730, 4952, 5406, 730, 4952, grate);
    }

    private static void growBay(CavePlan p, int center, AbstractCropBlock cucumber) {
        BlockState soil = Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7);
        for (int side : new int[]{-1, 1}) {
            int outer = 4952 + 3 * side;
            p.box(center - 4, 730, outer + side, center + 4, 730, outer + side, WaterfallCave.beam(true));
            for (int z : new int[]{outer, outer - side}) {
                for (int x = center - 4; x <= center + 4; x++) {
                    int stage = (x - center + 4 + (z == outer ? 0 : 1)) % 3;
                    int age = side > 0 ? cucumber.getMaxAge() - stage : stage + 1;
                    p.put(x, 730, z, soil);
                    p.put(x, 731, z, cucumber.withAge(age));
                }
            }

            // Even the inner row is at most five light steps from a lamp (15 - 5 >= 9).
            p.box(center - 5, 735, outer, center + 5, 735, outer, WaterfallCave.beam(true));
            for (int x : new int[]{center - 5, center + 5}) {
                p.put(x, 736, outer, Blocks.IRON_CHAIN);
                p.put(x, 735, outer, Blocks.WAXED_WEATHERED_CHISELED_COPPER);
            }
            for (int x = center - 3; x <= center + 3; x += 3) {
                p.put(x, 734, outer, Blocks.SEA_LANTERN);
            }
        }
    }

    private static void pottingBench(CavePlan p) {
        p.box(5387, 731, 4961, 5391, 731, 4961, WaterfallCave.beam(true));
        p.put(5386, 731, 4961, Blocks.COMPOSTER);
        p.put(5387, 732, 4961, Blocks.POTTED_FERN);
        p.put(5388, 732, 4961, Blocks.FLOWER_POT);
        p.put(5391, 732, 4961, Blocks.LANTERN);
        p.put(5392, 731, 4961, Blocks.WATER_CAULDRON.defaultBlockState()
                .setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
        p.box(5401, 731, 4961, 5405, 731, 4961, Blocks.SPRUCE_PLANKS);
        p.put(5401, 732, 4961, Blocks.LANTERN);
        p.put(5403, 731, 4961, Blocks.CRAFTING_TABLE);
        p.put(5404, 732, 4961, Blocks.POTTED_AZALEA);
        p.put(5405, 732, 4961, Blocks.POTTED_FERN);
    }
}
