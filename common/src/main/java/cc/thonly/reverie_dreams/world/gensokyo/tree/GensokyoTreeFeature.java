package cc.thonly.reverie_dreams.world.gensokyo.tree;

import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import cc.thonly.reverie_dreams.world.gensokyo.gen.RainbowMine;
import cc.thonly.reverie_dreams.world.gensokyo.gen.TenjoPlateau;
import cc.thonly.reverie_dreams.world.gensokyo.gen.WaterfallCave;
import cc.thonly.reverie_dreams.world.gensokyo.ropeway.RopewayClearance;
import cc.thonly.reverie_dreams.world.gensokyo.road.GensokyoRoadProtection;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.TreeFeature;

import java.util.Random;

/**
 * Checks the complete footprint before writing: rejected trees leave no partial trunks.
 */
public final class GensokyoTreeFeature extends Feature<GensokyoTreeConfiguration> {
    public GensokyoTreeFeature(Codec<GensokyoTreeConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<GensokyoTreeConfiguration> context) {
        long seed = context.random().nextLong();
        if (context.level() instanceof WorldGenRegion region && context.chunkGenerator() instanceof GensokyoChunkGenerator generator) {
            var base = context.config().settings();
            var grown = GensokyoForestGrowth.select(generator.mapData(), context.origin(), base, region.getSeed(), seed);
            if (!grown.equals(base)) {
                var structures = generator.authoredStructures(region.getLevel());
                if (GensokyoForestGrowth.clearOfBuildings(context.origin(), structures::reserved)
                        && placeNatural(region, context.origin(), context.config(), grown, seed))
                    return true;
            }
        }
        // A wider crown or an exposed root may not fit. Retry the original specimen at the same site.
        return placeTree(context.level(), context.origin(), context.config(), seed);
    }

    static boolean placeNatural(WorldGenLevel level, BlockPos origin, GensokyoTreeConfiguration config,
                                GensokyoTreeShape.Settings settings, long seed) {
        return placeTree(level, origin, config, settings, seed, false, 0, 0, 0);
    }

    public static boolean placeTree(WorldGenLevel level, BlockPos origin, GensokyoTreeConfiguration config, long seed) {
        return placeNatural(level, origin, config, config.settings(), seed);
    }

    // Only the geographically scoped waterfall decorator opts into rocky rooting.
    static boolean placeOnRock(WorldGenLevel level, BlockPos origin, GensokyoTreeConfiguration config, long seed) {
        return placeTree(level, origin, config, config.settings(), seed, true, 0, 0, 0);
    }

    static boolean placeCliff(WorldGenLevel level, BlockPos origin, GensokyoTreeConfiguration config,
                              long seed, int dx, int dz, int drop) {
        return placeTree(level, origin, config, config.settings(), seed, true, dx, dz, drop);
    }

    private static boolean placeTree(WorldGenLevel level, BlockPos origin, GensokyoTreeConfiguration config,
                                     GensokyoTreeShape.Settings settings, long seed,
                                     boolean allowRock, int downhillX, int downhillZ, int drop) {
        for (int dx = 0; dx < settings.trunkWidth(); dx++) {
            for (int dz = 0; dz < settings.trunkWidth(); dz++) {
                BlockPos soil = origin.offset(dx, -1, dz);
                if (TenjoPlateau.reserves(level, soil) || RainbowMine.reserves(level, soil)
                        || allowRock && WaterfallCave.reservesEntrance(soil)) return false;
                // In 26.1, dirt excludes grass_block, podzol and mycelium.
                if (level.isOutsideBuildHeight(soil) || !level.ensureCanWrite(soil) || GensokyoRoadProtection.reserved(level, soil)
                        || !(level.getBlockState(soil).is(BlockTags.SUBSTRATE_OVERWORLD)
                        || allowRock && level.getBlockState(soil).is(Blocks.STONE)))
                    return false;
            }
        }
        boolean grown = !settings.equals(config.settings());
        var random = new Random(seed);
        GensokyoTreeShape.Tree tree;
        if (drop > 0)
            tree = GensokyoTreeShape.cliff(settings, random, downhillX, downhillZ, drop);
        else if (grown)
            tree = GensokyoTreeShape.natural(settings, random);
        else
            tree = GensokyoTreeShape.create(settings, random);
        boolean checkRoots = grown || settings.crownStyle() == GensokyoTreeShape.CrownStyle.JUNGLE_CANOPY;
        for (GensokyoTreeShape.Voxel voxel : tree.voxels()) {
            BlockPos pos = position(origin, voxel.point());
            if (TenjoPlateau.reserves(level, pos) || RainbowMine.reserves(level, pos)
                    || RopewayClearance.reserves(level, pos)
                    || allowRock && WaterfallCave.reservesEntrance(pos)) return false;
            if (checkRoots && voxel.log() && voxel.point().y() == 0
                    && (!level.ensureCanWrite(pos.below())
                    || !level.getBlockState(pos.below()).is(BlockTags.SUBSTRATE_OVERWORLD)))
                return false;
            if (level.isOutsideBuildHeight(pos) || !level.ensureCanWrite(pos) || GensokyoRoadProtection.reserved(level, pos)
                    || !TreeFeature.validTreePos(level, pos) || !level.getFluidState(pos).isEmpty()
                    || level.getBlockEntity(pos) != null)
                return false;
        }
        // Distances are computed by the same planner used for the preview. Leaves are not persistent.
        for (GensokyoTreeShape.Voxel voxel : tree.voxels()) {
            BlockState state = voxel.log()
                    ? config.log().setValue(RotatedPillarBlock.AXIS, Direction.Axis.valueOf(voxel.axis().name()))
                    : config.leaves().setValue(LeavesBlock.DISTANCE, voxel.leafDistance()).setValue(LeavesBlock.PERSISTENT, false);
            level.setBlock(position(origin, voxel.point()), state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        return true;
    }

    private static BlockPos position(BlockPos origin, GensokyoTreeShape.Point point) {
        return origin.offset(point.x(), point.y(), point.z());
    }
}
