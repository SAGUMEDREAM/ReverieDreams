package cc.thonly.reverie_dreams.world.gensokyo.understory;

import cc.thonly.reverie_dreams.world.gensokyo.road.GensokyoRoadProtection;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.HugeMushroomFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;

/** Ground-level fungi share the existing road reservation and soil search rules. */
public final class MagicForestFungiFeature extends Feature<SimpleBlockConfiguration> {
    public MagicForestFungiFeature(Codec<SimpleBlockConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<SimpleBlockConfiguration> context) {
        var level = context.level();
        var random = context.random();
        BlockState state = context.config().toPlace().getState(level, random, context.origin());
        boolean giant = state.is(Blocks.RED_MUSHROOM_BLOCK) || state.is(Blocks.BROWN_MUSHROOM_BLOCK);
        int placed = 0;
        // Four species each run twice per chunk; keep each ground patch small.
        for (int attempt = 0; attempt < (giant ? 1 : 4); attempt++) {
            int x = context.origin().getX() + (giant ? 0 : random.nextInt(6) - random.nextInt(6));
            int z = context.origin().getZ() + (giant ? 0 : random.nextInt(6) - random.nextInt(6));
            BlockPos root = soilSurface(level, x, z);
            if (root == null || GensokyoUnderstoryFeature.isNearProtectedGround(level, root)) continue;
            if (giant) {
                // Check the whole native mushroom envelope before its first block is written.
                for (int dx = -4; dx <= 4; dx++)
                    for (int dz = -4; dz <= 4; dz++)
                        for (int dy = 0; dy <= 12; dy++) {
                            BlockPos p = root.offset(dx, dy, dz);
                            if (!level.ensureCanWrite(p) || GensokyoRoadProtection.reserved(level, p)
                                    || !level.getFluidState(p).isEmpty()) return false;
                            BlockState current = level.getBlockState(p);
                            if (!current.isAir() && !current.canBeReplaced() && !current.is(BlockTags.LEAVES)) return false;
                        }
                var config = new HugeMushroomFeatureConfiguration(BlockStateProvider.simple(state),
                        BlockStateProvider.simple(Blocks.MUSHROOM_STEM), state.is(Blocks.RED_MUSHROOM_BLOCK) ? 2 : 3,
                        BlockPredicate.matchesTag(BlockTags.SUBSTRATE_OVERWORLD));
                return (state.is(Blocks.RED_MUSHROOM_BLOCK) ? Feature.HUGE_RED_MUSHROOM : Feature.HUGE_BROWN_MUSHROOM)
                        .place(config, level, context.chunkGenerator(), random, root);
            }
            if (!level.getBlockState(root).canBeReplaced() || !state.canSurvive(level, root)) continue;
            level.setBlock(root, state, Block.UPDATE_CLIENTS);
            placed++;
        }
        return placed > 0;
    }

    private static BlockPos soilSurface(WorldGenLevel level, int x, int z) {
        int top = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
        for (int y = top; y >= Math.max(level.getMinY() + 1, top - 48); y--) {
            BlockPos p = new BlockPos(x, y, z);
            if (!level.ensureCanWrite(p) || !level.getFluidState(p).isEmpty()) return null;
            BlockState below = level.getBlockState(p.below());
            if (below.is(BlockTags.SUBSTRATE_OVERWORLD) && !below.is(Blocks.DIRT_PATH) && !below.is(Blocks.FARMLAND)) return p;
            if (!below.isAir() && !below.canBeReplaced() && !below.is(BlockTags.LEAVES) && !below.is(BlockTags.LOGS)) return null;
        }
        return null;
    }
}
