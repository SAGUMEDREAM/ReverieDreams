package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.block.decor.living.HangingOrnamentBlock;
import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseLivingBlocks;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import static net.minecraft.client.data.models.BlockModelGenerators.plainVariant;

/** State references for the authored living models; geometry and UVs stay in assets. */
final class JapaneseLivingModels {
    static void generate(BlockModelGenerators generator) {
        for (var block : RDJapaneseLivingBlocks.ALL) {
            var value = block.asBlock();
            var model = ModelLocationUtils.getModelLocation(value);
            if (block == RDJapaneseLivingBlocks.BELL_ROPE || block == RDJapaneseLivingBlocks.JIZAIKAGI) {
                generator.blockStateOutput.accept(MultiVariantGenerator.dispatch(value)
                        .with(PropertyDispatch.initial(BlockStateProperties.HORIZONTAL_FACING, HangingOrnamentBlock.END)
                                .generate((facing, end) -> BlockModelReferences.horizontal(
                                        plainVariant(end ? model : model.withSuffix("_middle")), facing))));
            } else if (block == RDJapaneseLivingBlocks.OSHIIRE || block == RDJapaneseLivingBlocks.TANSU) {
                generator.blockStateOutput.accept(MultiVariantGenerator.dispatch(value)
                        .with(PropertyDispatch.initial(BlockStateProperties.HORIZONTAL_FACING, BlockStateProperties.OPEN)
                                .generate((facing, open) -> BlockModelReferences.horizontal(
                                        plainVariant(open ? model.withSuffix("_open") : model), facing))));
            } else if (block == RDJapaneseLivingBlocks.FUTON) {
                generator.blockStateOutput.accept(MultiVariantGenerator.dispatch(value)
                        .with(PropertyDispatch.initial(BlockStateProperties.HORIZONTAL_FACING, BlockStateProperties.BED_PART)
                                .generate((facing, part) -> BlockModelReferences.horizontal(
                                        plainVariant(model.withSuffix(part == BedPart.HEAD ? "_head" : "_foot")), facing))));
            } else if (block == RDJapaneseLivingBlocks.IRORI) {
                generator.blockStateOutput.accept(MultiVariantGenerator.dispatch(value)
                        .with(PropertyDispatch.initial(BlockStateProperties.LIT)
                                .generate(lit -> plainVariant(lit ? model.withSuffix("_lit") : model))));
            } else {
                BlockModelReferences.horizontal(generator, value, model);
            }
            generator.registerSimpleItemModel(value, model);
        }
    }

    private JapaneseLivingModels() {}
}
