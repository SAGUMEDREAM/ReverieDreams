package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.mixin.accessor.BlockModelGeneratorsAccessor;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import static net.minecraft.client.data.models.BlockModelGenerators.Y_ROT_180;
import static net.minecraft.client.data.models.BlockModelGenerators.Y_ROT_270;
import static net.minecraft.client.data.models.BlockModelGenerators.Y_ROT_90;
import static net.minecraft.client.data.models.BlockModelGenerators.plainVariant;

final class BlockModelReferences {
    private BlockModelReferences() {}

    static MultiVariant horizontal(MultiVariant model, Direction facing) {
        return switch (facing) {
            case EAST -> model.with(Y_ROT_90);
            case SOUTH -> model.with(Y_ROT_180);
            case WEST -> model.with(Y_ROT_270);
            default -> model;
        };
    }

    static void horizontal(BlockModelGenerators generator, Block block) {
        generator.blockStateOutput.accept(MultiVariantGenerator.dispatch(block,
                        plainVariant(ModelLocationUtils.getModelLocation(block)))
                .with(BlockModelGeneratorsAccessor.getRotationHorizontalFacing()));
    }

    static void horizontal(BlockModelGenerators generator, Block block, Identifier model) {
        generator.blockStateOutput.accept(MultiVariantGenerator.dispatch(block)
                .with(PropertyDispatch.initial(BlockStateProperties.HORIZONTAL_FACING)
                        .generate(facing -> horizontal(plainVariant(model), facing))));
    }
}
