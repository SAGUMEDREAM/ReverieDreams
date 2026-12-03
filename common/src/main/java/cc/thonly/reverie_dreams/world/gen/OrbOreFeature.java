package cc.thonly.reverie_dreams.world.gen;

import cc.thonly.reverie_dreams.block.nature.OrbOreBlock;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.OreFeature;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;

public final class OrbOreFeature extends OreFeature {
    public OrbOreFeature(Codec<OreConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<OreConfiguration> context) {
        var config = context.config();
        DyeColor color = colorAt(context.level().getSeed(), context.origin());
        var targets = config.targetStates.stream()
                .map(target -> target.state.hasProperty(OrbOreBlock.COLOR)
                        ? OreConfiguration.target(target.target, target.state.setValue(OrbOreBlock.COLOR, color))
                        : target)
                .toList();
        var coloredVein = new OreConfiguration(targets, config.size, config.discardChanceOnAirExposure);
        return super.place(new FeaturePlaceContext<>(context.topFeature(), context.level(), context.chunkGenerator(),
                context.random(), context.origin(), coloredVein));
    }

    static DyeColor colorAt(long seed, BlockPos origin) {
        // Keep the placement stream intact so coloring does not change vein density or shape.
        var colors = OrbOreBlock.COLOR.getPossibleValues();
        return colors.get(RandomSource.create(seed ^ origin.asLong()).nextInt(colors.size()));
    }
}
