package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.block.nature.PuffYoBushBlock;
import cc.thonly.reverie_dreams.registry.content.block.RDKitchenBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDMagicForestBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDWoodBlocks;
import cc.thonly.reverie_dreams.registry.content.item.*;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.model.*;
import static net.minecraft.client.data.models.BlockModelGenerators.*;

final class KitchenBlockModels {
    private KitchenBlockModels() {}

    static void generateKitchenBlock(BlockModelGenerators blockStateModelGenerator) {
        BlockModelReferences.horizontal(blockStateModelGenerator, RDKitchenBlocks.COOKING_POT.asBlock());
        BlockModelReferences.horizontal(blockStateModelGenerator, RDKitchenBlocks.CUTTING_BOARD.asBlock());
        BlockModelReferences.horizontal(blockStateModelGenerator, RDKitchenBlocks.FRYING_PAN.asBlock());
        BlockModelReferences.horizontal(blockStateModelGenerator, RDKitchenBlocks.GRILL.asBlock());
        BlockModelReferences.horizontal(blockStateModelGenerator, RDKitchenBlocks.STEAMER.asBlock());
        BlockModelReferences.horizontal(blockStateModelGenerator, RDKitchenBlocks.MYSTIA_COOKING_POT.asBlock());
        BlockModelReferences.horizontal(blockStateModelGenerator, RDKitchenBlocks.MYSTIA_CUTTING_BOARD.asBlock());
        BlockModelReferences.horizontal(blockStateModelGenerator, RDKitchenBlocks.MYSTIA_FRYING_PAN.asBlock());
        BlockModelReferences.horizontal(blockStateModelGenerator, RDKitchenBlocks.MYSTIA_GRILL.asBlock());
        BlockModelReferences.horizontal(blockStateModelGenerator, RDKitchenBlocks.MYSTIA_STEAMER.asBlock());
        BlockModelReferences.horizontal(blockStateModelGenerator, RDKitchenBlocks.SUPER_COOKING_POT.asBlock());
        BlockModelReferences.horizontal(blockStateModelGenerator, RDKitchenBlocks.SUPER_CUTTING_BOARD.asBlock());
        BlockModelReferences.horizontal(blockStateModelGenerator, RDKitchenBlocks.SUPER_FRYING_PAN.asBlock());
        BlockModelReferences.horizontal(blockStateModelGenerator, RDKitchenBlocks.SUPER_GRILL.asBlock());
        BlockModelReferences.horizontal(blockStateModelGenerator, RDKitchenBlocks.SUPER_STEAMER.asBlock());
        BlockModelReferences.horizontal(blockStateModelGenerator, RDKitchenBlocks.EXTREME_COOKING_POT.asBlock());
        BlockModelReferences.horizontal(blockStateModelGenerator, RDKitchenBlocks.EXTREME_CUTTING_BOARD.asBlock());
        BlockModelReferences.horizontal(blockStateModelGenerator, RDKitchenBlocks.EXTREME_FRYING_PAN.asBlock());
        BlockModelReferences.horizontal(blockStateModelGenerator, RDKitchenBlocks.EXTREME_GRILL.asBlock());
        BlockModelReferences.horizontal(blockStateModelGenerator, RDKitchenBlocks.EXTREME_STEAMER.asBlock());
        BlockModelReferences.horizontal(blockStateModelGenerator, RDKitchenBlocks.NUKE_COOKING_POT.asBlock());
        BlockModelReferences.horizontal(blockStateModelGenerator, RDKitchenBlocks.NUKE_CUTTING_BOARD.asBlock());
        BlockModelReferences.horizontal(blockStateModelGenerator, RDKitchenBlocks.NUKE_FRYING_PAN.asBlock());
        BlockModelReferences.horizontal(blockStateModelGenerator, RDKitchenBlocks.NUKE_GRILL.asBlock());
        BlockModelReferences.horizontal(blockStateModelGenerator, RDKitchenBlocks.NUKE_STEAMER.asBlock());

        blockStateModelGenerator.createNonTemplateModelBlock(RDBlocks.PLATE.asBlock());
        blockStateModelGenerator.createNonTemplateModelBlock(RDBlocks.CHAIR.asBlock());
        blockStateModelGenerator.createNonTemplateModelBlock(RDBlocks.TABLE.asBlock());
        BlockModelReferences.horizontal(blockStateModelGenerator, RDBlocks.CUPBOARD.asBlock());
        BlockModelReferences.horizontal(blockStateModelGenerator, RDBlocks.ICE_MAKING_MACHINE.asBlock());

        blockStateModelGenerator.family(RDBlocks.BLACK_SALT_BLOCK.asBlock());

        blockStateModelGenerator.createCrossBlockWithDefaultItem(RDWoodBlocks.UDUMBARA_FLOWER.asBlock(), BlockModelGenerators.PlantType.NOT_TINTED);
        blockStateModelGenerator.createCrossBlockWithDefaultItem(RDWoodBlocks.TREMELLA.asBlock(), BlockModelGenerators.PlantType.NOT_TINTED);
        blockStateModelGenerator.createMultiface(RDMagicForestBlocks.FICUS_MICROCARPA.asBlock());
        blockStateModelGenerator.createCrossBlock(RDMagicForestBlocks.PUFF_YO_BUSH.asBlock(),
                BlockModelGenerators.PlantType.NOT_TINTED, PuffYoBushBlock.AGE, 0, 1, 2, 3);
    }


}
