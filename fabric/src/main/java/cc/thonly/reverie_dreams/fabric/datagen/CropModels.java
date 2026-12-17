package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.block.base.AbstractCropBlock;
import cc.thonly.reverie_dreams.block.bundle.CropBlockBundle;
import cc.thonly.reverie_dreams.registry.content.item.*;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.model.*;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import java.util.Map;
import java.util.Set;
import static net.minecraft.client.data.models.BlockModelGenerators.*;

final class CropModels {
    private CropModels() {}

    static void generateCropBlockModel(BlockModelGenerators blockStateModelGenerator) {
        Set<Map.Entry<Identifier, CropBlockBundle.Entry>> views = CropBlockBundle.getViews();
        for (Map.Entry<Identifier, CropBlockBundle.Entry> view : views) {
            Identifier id = null;
            try {
                CropBlockBundle.Entry entry = view.getValue();
                id = entry.getIdentifier();
                AbstractCropBlock cropBlock = (AbstractCropBlock) entry.getCropBlock().asBlock();
                CropBlockBundle.ModelType modelType = entry.getModelType();
                IntegerProperty ageProperty = cropBlock.getAgeProperty();
                int[] arr = ageProperty.getPossibleValues()
                        .stream()
                        .mapToInt(Integer::intValue)
                        .toArray();

                if (modelType == CropBlockBundle.ModelType.CROSS) {
                    blockStateModelGenerator.createCrossBlock(cropBlock, BlockModelGenerators.PlantType.NOT_TINTED, ageProperty, arr);
                } else if (modelType == CropBlockBundle.ModelType.CROP) {
                    blockStateModelGenerator.createCropBlock(cropBlock, ageProperty, arr);
                }
            } catch (Exception e) {
                throw new IllegalStateException("Cannot generate crop model " + id, e);
            }
        }
    }
}
