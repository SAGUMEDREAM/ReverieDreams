package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.block.redstone.RemoteClientBlock;
import cc.thonly.reverie_dreams.mixin.accessor.BlockModelGeneratorsAccessor;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.data.models.model.TexturedModel;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import static net.minecraft.client.data.models.BlockModelGenerators.Y_ROT_180;
import static net.minecraft.client.data.models.BlockModelGenerators.Y_ROT_270;
import static net.minecraft.client.data.models.BlockModelGenerators.Y_ROT_90;
import static net.minecraft.client.data.models.BlockModelGenerators.plainVariant;

final class RedstoneBlockStates {
    private RedstoneBlockStates() {}

    static void registerSmithingTable(BlockModelGenerators blockStateModelGenerator, Block block) {
        TextureMapping textureMap = new TextureMapping()
                .put(TextureSlot.PARTICLE, TextureMapping.getBlockTexture(block, "_front"))
                .put(TextureSlot.DOWN, TextureMapping.getBlockTexture(block, "_bottom"))
                .put(TextureSlot.UP, TextureMapping.getBlockTexture(block, "_top"))
                .put(TextureSlot.NORTH, TextureMapping.getBlockTexture(block, "_front"))
                .put(TextureSlot.SOUTH, TextureMapping.getBlockTexture(block, "_front"))
                .put(TextureSlot.EAST, TextureMapping.getBlockTexture(block, "_side"))
                .put(TextureSlot.WEST, TextureMapping.getBlockTexture(block, "_side"));
        blockStateModelGenerator.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(block, BlockModelGenerators.plainVariant(ModelTemplates.CUBE.create(block, textureMap, blockStateModelGenerator.modelOutput))));

    }

    static MultiVariant railVariant(BlockModelGenerators generators, Block block, boolean powered, int slope) {
        Identifier base = ModelLocationUtils.getModelLocation(block);
        String name = base.getPath().substring("block/".length());
        String suffix = (powered ? "_on" : "") + (slope == 0 ? "" : slope > 0 ? "_raised_ne" : "_raised_sw");
        Identifier id = base.withPath(base.getPath() + suffix);
        generators.modelOutput.accept(id, () -> RedstoneDeviceModels.rail(name, powered, slope).toJson());
        return plainVariant(id);
    }

    static void createSignalCS(BlockModelGenerators generators, Block block) {
        Identifier base = ModelLocationUtils.getModelLocation(block);
        String name = base.getPath().substring("block/".length());
        generators.modelOutput.accept(base, () -> RedstoneDeviceModels.model(name, false).toJson());
        Identifier lit = base.withPath(base.getPath() + "_on");
        generators.modelOutput.accept(lit, () -> RedstoneDeviceModels.model(name, true).toJson());
        MultiVariant off = plainVariant(base), on = plainVariant(lit);
        var power = block instanceof RemoteClientBlock ? BlockStateProperties.POWERED : BlockStateProperties.OCCUPIED;
        generators.blockStateOutput.accept(MultiVariantGenerator.dispatch(block).with(
                PropertyDispatch.initial(BlockStateProperties.HORIZONTAL_FACING, power).generate((facing, powered) -> {
                    MultiVariant variant = powered ? on : off;
                    return switch (facing) {
                        case EAST -> variant.with(Y_ROT_90);
                        case SOUTH -> variant.with(Y_ROT_180);
                        case WEST -> variant.with(Y_ROT_270);
                        default -> variant;
                    };
                })));
    }

    static void createSignalDelayer(BlockModelGenerators generators, Block block, TexturedModel.Provider provider) {
        Identifier base = ModelLocationUtils.getModelLocation(block);
        generators.modelOutput.accept(base, () -> RedstoneDeviceModels.model("signal_delayer", false).toJson());
        Identifier lit = base.withPath(base.getPath() + "_on");
        generators.modelOutput.accept(lit, () -> RedstoneDeviceModels.model("signal_delayer", true).toJson());
        MultiVariant normal = plainVariant(base), powered = plainVariant(lit);

        generators.blockStateOutput.accept(
                MultiVariantGenerator.dispatch(block)
                        .with(PropertyDispatch.initial(BlockStateProperties.POWERED, BlockStateProperties.OCCUPIED).generate((hasPowered, hasOccupied) -> {
                            if (hasPowered) {
                                return powered;
                            } else {
                                return normal;
                            }
                        }))
                        .with(BlockModelGeneratorsAccessor.getRotationFacing())
        );
    }

    static void createSignalRails(BlockModelGenerators generators, Block block) {
        MultiVariant multiVariant = railVariant(generators, block, false, 0);
        MultiVariant multiVariant2 = railVariant(generators, block, false, 1);
        MultiVariant multiVariant3 = railVariant(generators, block, false, -1);
        MultiVariant multiVariant4 = railVariant(generators, block, true, 0);
        MultiVariant multiVariant5 = railVariant(generators, block, true, 1);
        MultiVariant multiVariant6 = railVariant(generators, block, true, -1);
        generators.registerSimpleFlatItemModel(block);
        generators.blockStateOutput
                .accept(
                        MultiVariantGenerator.dispatch(block)
                                .with(PropertyDispatch.initial(BlockStateProperties.POWERED, BlockStateProperties.RAIL_SHAPE_STRAIGHT)
                                        .generate((powered, railShape) -> {
                                            return switch (railShape) {
                                                case NORTH_SOUTH -> powered ? multiVariant4 : multiVariant;
                                                case EAST_WEST ->
                                                        (powered ? multiVariant4 : multiVariant).with(Y_ROT_90);
                                                case ASCENDING_EAST ->
                                                        (powered ? multiVariant5 : multiVariant2).with(Y_ROT_90);
                                                case ASCENDING_WEST ->
                                                        (powered ? multiVariant6 : multiVariant3).with(Y_ROT_90);
                                                case ASCENDING_NORTH -> powered ? multiVariant5 : multiVariant2;
                                                case ASCENDING_SOUTH -> powered ? multiVariant6 : multiVariant3;
                                                default ->
                                                        throw new UnsupportedOperationException("Fix you generator!");
                                            };
                                        }))
                );
    }

    static void createControllerRails(BlockModelGenerators generators, Block block) {
        MultiVariant multiVariant = railVariant(generators, block, false, 0);
        MultiVariant multiVariant2 = railVariant(generators, block, false, 1);
        MultiVariant multiVariant3 = railVariant(generators, block, false, -1);
        MultiVariant multiVariant4 = railVariant(generators, block, true, 0);
        MultiVariant multiVariant5 = railVariant(generators, block, true, 1);
        MultiVariant multiVariant6 = railVariant(generators, block, true, -1);
        generators.registerSimpleFlatItemModel(block);
        generators.blockStateOutput
                .accept(
                        MultiVariantGenerator.dispatch(block)
                                .with(PropertyDispatch.initial(BlockStateProperties.POWERED, BlockStateProperties.OCCUPIED, BlockStateProperties.RAIL_SHAPE_STRAIGHT)
                                        .generate((powered, occupied, railShape) -> {
                                            return switch (railShape) {
                                                case NORTH_SOUTH -> occupied ? multiVariant4 : multiVariant;
                                                case EAST_WEST ->
                                                        (occupied ? multiVariant4 : multiVariant).with(Y_ROT_90);
                                                case ASCENDING_EAST ->
                                                        (occupied ? multiVariant5 : multiVariant2).with(Y_ROT_90);
                                                case ASCENDING_WEST ->
                                                        (occupied ? multiVariant6 : multiVariant3).with(Y_ROT_90);
                                                case ASCENDING_NORTH -> occupied ? multiVariant5 : multiVariant2;
                                                case ASCENDING_SOUTH -> occupied ? multiVariant6 : multiVariant3;
                                                default ->
                                                        throw new UnsupportedOperationException("Fix you generator!");
                                            };
                                        }))
                );
    }
}
