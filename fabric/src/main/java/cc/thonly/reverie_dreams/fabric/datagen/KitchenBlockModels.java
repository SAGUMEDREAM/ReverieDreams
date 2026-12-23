package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.block.nature.PuffYoBushBlock;
import cc.thonly.reverie_dreams.registry.content.block.RDKitchenBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDMagicForestBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDWoodBlocks;
import cc.thonly.reverie_dreams.registry.content.item.*;
import cc.thonly.reverie_dreams.block.kitchen.PlateBlock;
import cc.thonly.reverie_dreams.fabric.datagen.model.GeometryModel;
import cc.thonly.reverie_dreams.fabric.util.DataProviderHelper;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.world.level.block.Block;
import java.util.List;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.model.*;
import static net.minecraft.client.data.models.BlockModelGenerators.*;

final class KitchenBlockModels {
    private KitchenBlockModels() {}

    private static void plate(BlockModelGenerators output, Block block) {
        var base = ModelLocationUtils.getModelLocation(block);
        var original = DataProviderHelper.readResource(KitchenBlockModels.class,
                "/assets/reverie_dreams/models/block/plate.json", GeometryModel.CODEC);
        output.registerSimpleItemModel(block, base);
        for (var support : PlateBlock.Support.values()) {
            for (boolean paired : List.of(false, true)) {
                if (!paired && support == PlateBlock.Support.FLOOR) continue;
                var elements = original.elements().stream().map(element -> new GeometryModel.Element(
                        place(element.from(), support, paired), place(element.to(), support, paired), element.faces(),
                        element.rotation().map(r -> new GeometryModel.Rotation(place(r.origin(), support, paired),
                                r.axis(), r.angle(), r.rescale())), element.shade())).toList();
                var model = new GeometryModel(original.parent(), original.textures(), elements, original.ambientOcclusion());
                output.modelOutput.accept(base.withSuffix(suffix(support, paired)), model::toJson);
            }
        }
        output.blockStateOutput.accept(MultiVariantGenerator.dispatch(block).with(
                PropertyDispatch.initial(PlateBlock.SUPPORT, PlateBlock.HAS_DRINK, PlateBlock.FACING)
                        .generate((support, paired, front) -> BlockModelReferences.horizontal(
                                plainVariant(base.withSuffix(suffix(support, paired))), front.getOpposite()))));
    }

    private static String suffix(PlateBlock.Support support, boolean paired) {
        return (paired ? "_side" : "") + (support == PlateBlock.Support.FLOOR ? "" : "_" + support.getSerializedName());
    }

    private static List<Double> place(List<Double> point, PlateBlock.Support support, boolean paired) {
        double x = point.get(0), z = point.get(2);
        if (paired) {
            x = PlateBlock.DISH_X + (x - 8) * PlateBlock.SIDE_SCALE;
            z = 8 + (z - 8) * PlateBlock.SIDE_SCALE;
        }
        return List.of(x, point.get(1) - support.dropPixels, z);
    }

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

        plate(blockStateModelGenerator, RDBlocks.PLATE.asBlock());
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
