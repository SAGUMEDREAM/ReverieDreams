package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.mixin.accessor.BlockModelGeneratorsAccessor;
import cc.thonly.reverie_dreams.registry.content.block.RDTenguBlocks;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;

import static net.minecraft.client.data.models.BlockModelGenerators.plainVariant;

final class TenguBlockModels {
    static void generate(BlockModelGenerators generator) {
        for (var entry : RDTenguBlocks.ALL) {
            var block = entry.asBlock();
            var model = ModelTemplates.CUBE_ORIENTABLE.create(block, TextureMapping.orientableCubeOnlyTop(block), generator.modelOutput);
            if (entry == RDTenguBlocks.VENT) {
                generator.blockStateOutput.accept(MultiVariantGenerator.dispatch(block, plainVariant(model))
                        .with(BlockModelGeneratorsAccessor.getRotationFacing()));
            } else if (entry == RDTenguBlocks.BELL) {
                generator.blockStateOutput.accept(MultiVariantGenerator.dispatch(block, plainVariant(model)));
            } else {
                BlockModelReferences.horizontal(generator, block, model);
            }
            generator.registerSimpleItemModel(block, model);
        }
    }
    private TenguBlockModels() {}
}
