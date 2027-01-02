package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.block.props.PlacedOfudaBlock;
import cc.thonly.reverie_dreams.registry.content.item.RDOfudaItems;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import static net.minecraft.client.data.models.BlockModelGenerators.X_ROT_180;
import static net.minecraft.client.data.models.BlockModelGenerators.X_ROT_90;
import static net.minecraft.client.data.models.BlockModelGenerators.Y_ROT_180;
import static net.minecraft.client.data.models.BlockModelGenerators.Y_ROT_270;
import static net.minecraft.client.data.models.BlockModelGenerators.Y_ROT_90;
import static net.minecraft.client.data.models.BlockModelGenerators.plainVariant;

/** Reuses vanilla's thin pressure-plate geometry; orientation is derived from the support face. */
final class OfudaModels {
    static void generate(BlockModelGenerators generator) {
        for (var entry : RDOfudaItems.PLACED) {
            var block = entry.asBlock();
            Identifier model = ModelLocationUtils.getModelLocation(block);
            Material texture = TextureMapping.getBlockTexture(block);
            ModelTemplates.PRESSURE_PLATE_UP.create(model, new TextureMapping().put(TextureSlot.TEXTURE, texture), generator.modelOutput);
            generator.blockStateOutput.accept(MultiVariantGenerator.dispatch(block).with(
                    PropertyDispatch.initial(PlacedOfudaBlock.FACING, PlacedOfudaBlock.POWERED).generate((facing, powered) -> {
                        MultiVariant variant = plainVariant(model);
                        return switch (facing) {
                            case DOWN -> variant.with(X_ROT_180);
                            case NORTH -> variant.with(X_ROT_90);
                            case SOUTH -> variant.with(X_ROT_90).with(Y_ROT_180);
                            case WEST -> variant.with(X_ROT_90).with(Y_ROT_270);
                            case EAST -> variant.with(X_ROT_90).with(Y_ROT_90);
                            default -> variant;
                        };
                    })));
        }
    }
    private OfudaModels() {}
}
