package cc.thonly.reverie_dreams.world.gensokyo.landmark;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.registry.content.block.RDLandmarkBlocks;
import cc.thonly.reverie_dreams.world.gen.RDBuiltinBiomes;
import cc.thonly.reverie_dreams.world.gensokyo.understory.GensokyoUnderstoryFeature;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.storage.loot.LootTable;

/** Small pockets of lost belongings in the moss, separate from the burial mounds. */
public final class MuenzukaFindFeature extends Feature<NoneFeatureConfiguration> {
    public static final String PATH = "gensokyo/landmarks/muenzuka/outside_find";
    public static final String OUTSIDE_FIND = "reverie_dreams:muenzuka_find";
    public static final ResourceKey<LootTable> LOOT = ResourceKey.create(Registries.LOOT_TABLE,
            ReverieDreams.id("archaeology/muenzuka/outside_find"));

    public MuenzukaFindFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        var origin = context.origin();
        var random = context.random();
        if (!(level instanceof WorldGenRegion))
            return placeAt(level, origin.getX(), origin.getZ(), random);

        // Rarity is rolled once per chunk. Keep the entire clearing inside its owning chunk.
        int startX = origin.getX() & ~15;
        int startZ = origin.getZ() & ~15;
        for (int attempt = 0; attempt < 8; attempt++) {
            if (placeAt(level, startX + 3 + random.nextInt(10), startZ + 3 + random.nextInt(10), random))
                return true;
        }
        return false;
    }

    private record Pocket(BlockPos gravelA, BlockPos gravelB, BlockPos dirtA, BlockPos dirtB) {}

    static boolean placeAt(WorldGenLevel level, int x, int z, RandomSource random) {
        var heightmap = level instanceof WorldGenRegion ? Heightmap.Types.OCEAN_FLOOR_WG : Heightmap.Types.OCEAN_FLOOR;
        BlockPos center = new BlockPos(x, level.getHeight(heightmap, x, z) - 1, z);
        if (level.isOutsideBuildHeight(center.below()) || level.isOutsideBuildHeight(center.above(2))
                || GensokyoUnderstoryFeature.isNearProtectedGround(level, center.above()))
            return false;

        // Check the whole surface and its margin before writing. Never clear a tree, flower or grave.
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                BlockPos floor = center.offset(dx, 0, dz);
                if (!level.ensureCanWrite(floor) || !level.getBiome(floor).is(RDBuiltinBiomes.GENSOKYO_MUENZUKA)
                        || !level.getBlockState(floor).is(Blocks.PALE_MOSS_BLOCK))
                    return false;
                var cover = level.getBlockState(floor.above());
                if (!cover.isAir() && !cover.is(RDLandmarkBlocks.RED_SPIDER_LILY.asBlock())
                        && !cover.is(RDLandmarkBlocks.PURPLE_CHERRY_PETALS.asBlock()))
                    return false;
                if (!level.getBlockState(floor.above(2)).isAir())
                    return false;
            }
        }

        Direction along = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        Direction side = random.nextBoolean() ? along.getClockWise() : along.getCounterClockWise();
        BlockPos tail = center.relative(along.getOpposite());
        BlockPos edge = center.relative(side);
        BlockPos tip = center.relative(along);
        // Vary the outline independently of orientation and loot, even in adjacent chunks.
        BlockPos opposite = center.relative(side.getOpposite());
        int shape = (int) (4 * LandmarkDistribution.field(level.getSeed(), x, z, 1));
        Pocket pocket = switch (shape) {
            case 0 -> new Pocket(tip, tail, edge, tip.relative(along));
            case 1 -> new Pocket(tip, edge, tail.relative(side), opposite);
            case 2 -> new Pocket(tail, tail.relative(side), tip, opposite);
            default -> new Pocket(edge, tail, tail.relative(side), tip);
        };
        BlockPos petals = tail.relative(side.getOpposite()).above();
        BlockPos lily = (shape == 1 ? tip.relative(along) : tip.relative(side)).above();
        var blossom = RDLandmarkBlocks.RED_SPIDER_LILY.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, along);
        var fallen = RDLandmarkBlocks.PURPLE_CHERRY_PETALS.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, side)
                .setValue(BlockStateProperties.FLOWER_AMOUNT, shape == 2 ? 2 : 3);
        for (var p : new BlockPos[]{center, pocket.gravelA(), pocket.gravelB(), pocket.dirtA(), pocket.dirtB()}) {
            var below = p.below();
            if (!level.getBlockState(p.above()).isAir() || !level.getFluidState(below).isEmpty()
                    || !level.getBlockState(below).isFaceSturdy(level, below, Direction.UP))
                return false;
        }
        if (!level.getBlockState(petals).isAir() || !level.getBlockState(lily).isAir()
                || !fallen.canSurvive(level, petals) || !blossom.canSurvive(level, lily))
            return false;

        level.setBlock(center, Blocks.SUSPICIOUS_GRAVEL.defaultBlockState(), Block.UPDATE_CLIENTS);
        if (!(level.getBlockEntity(center) instanceof BrushableBlockEntity find))
            throw new IllegalStateException("Missing brushable block at " + center);
        find.setLootTable(LOOT, random.nextLong());
        level.setBlock(pocket.gravelA(), Blocks.GRAVEL.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(pocket.gravelB(), Blocks.GRAVEL.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(pocket.dirtA(), Blocks.COARSE_DIRT.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(pocket.dirtB(), Blocks.COARSE_DIRT.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(petals, fallen, Block.UPDATE_CLIENTS);
        level.setBlock(lily, blossom, Block.UPDATE_CLIENTS);
        return true;
    }
}
