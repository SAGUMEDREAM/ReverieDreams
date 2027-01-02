package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.block.decor.SulfurSpikeDecorBlock;
import cc.thonly.reverie_dreams.registry.content.block.RDSulfurBlocks;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;

import java.util.List;

import static net.minecraft.client.data.models.BlockModelGenerators.plainVariant;

final class SulfurBlockStates {
    static void generate(BlockModelGenerators generator) {
        for (var entry : List.of(RDSulfurBlocks.SULFUR, RDSulfurBlocks.POTENT_SULFUR)) {
            var block = entry.asBlock();
            var model = ModelTemplates.CUBE_ALL.create(block, TextureMapping.cube(block), generator.modelOutput);
            generator.blockStateOutput.accept(MultiVariantGenerator.dispatch(block, plainVariant(model)));
            generator.registerSimpleItemModel(block, model);
        }
        var spike = RDSulfurBlocks.SULFUR_SPIKE.asBlock();
        var model = ModelLocationUtils.getModelLocation(spike);
        generator.blockStateOutput.accept(MultiVariantGenerator.dispatch(spike)
                .with(PropertyDispatch.initial(SulfurSpikeDecorBlock.THICKNESS, SulfurSpikeDecorBlock.TIP_DIRECTION)
                        .generate((thickness, direction) -> plainVariant(model.withSuffix("_" + direction.getSerializedName() + "_" + thickness.getSerializedName())))));
        generator.registerSimpleItemModel(spike, ReverieDreams.id("item/sulfur_spike"));
    }
    private SulfurBlockStates() {}
}
