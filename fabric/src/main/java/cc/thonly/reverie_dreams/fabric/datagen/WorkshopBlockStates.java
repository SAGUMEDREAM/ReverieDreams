package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopBridgeBlock;
import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopConnections;
import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopDeskBlock;
import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopKind;
import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopRackBlock;
import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseSet2Blocks;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.blockstates.ConditionBuilder;
import net.minecraft.client.data.models.blockstates.MultiPartGenerator;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import static net.minecraft.client.data.models.BlockModelGenerators.plainVariant;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.EAST;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.NORTH;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.OPEN;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.SOUTH;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.WEST;

/** Native selectors for workshop originals, using the same properties and connection mask as runtime. */
final class WorkshopBlockStates {
    static void generate(BlockModelGenerators generator) {
        RDJapaneseSet2Blocks.ENTRIES.forEach((kind, entry) -> {
            Block block = entry.asBlock();
            Identifier model = ReverieDreams.id("block/set2/" + kind.id());
            switch (kind) {
                case EMA_RACK, OFUDA_RACK -> rack(generator, block, model);
                case FUMIZUKUE -> desk(generator, block, model);
                case CONNECTED_COUNTER, SHOP_BENCH -> connected(generator, block, model, kind == WorkshopKind.CONNECTED_COUNTER);
                case VERMILION_RAILING -> railing(generator, block, model);
                case TAIKO_BRIDGE_APPROACH, TAIKO_BRIDGE_RISE, TAIKO_BRIDGE_CROWN -> bridge(generator, block, model);
                default -> {
                    if (block.getStateDefinition().getProperties().contains(OPEN)) {
                        generator.blockStateOutput.accept(MultiVariantGenerator.dispatch(block)
                                .with(PropertyDispatch.initial(HORIZONTAL_FACING, OPEN)
                                        .generate((facing, open) -> BlockModelReferences.horizontal(
                                                plainVariant(open ? model.withSuffix("_open") : model), facing))));
                    } else {
                        BlockModelReferences.horizontal(generator, block, model);
                    }
                }
            }
            if (kind != WorkshopKind.STONE_MILL) generator.registerSimpleItemModel(block, model);
        });
        // This station uses a published item display model rather than the block fallback.
        generator.registerSimpleItemModel(RDJapaneseSet2Blocks.get(WorkshopKind.STONE_MILL).asBlock(),
                ReverieDreams.id("item/decoration/stone_mill"));
    }

    private static void rack(BlockModelGenerators generator, Block block, Identifier model) {
        generator.blockStateOutput.accept(MultiVariantGenerator.dispatch(block)
                .with(PropertyDispatch.initial(HORIZONTAL_FACING, WorkshopRackBlock.HALF, WorkshopRackBlock.WIDTH, WorkshopRackBlock.INDEX)
                        .generate((facing, half, width, index) -> {
                            String row = half == DoubleBlockHalf.LOWER ? "_lower_" : "_upper_";
                            String column = width == 1 ? "single" : index == 0 ? "left" : width == 2 || index == 2 ? "right" : "middle";
                            return BlockModelReferences.horizontal(plainVariant(model.withSuffix(row + column)), facing);
                        })));
    }

    private static void desk(BlockModelGenerators generator, Block block, Identifier model) {
        generator.blockStateOutput.accept(MultiVariantGenerator.dispatch(block)
                .with(PropertyDispatch.initial(HORIZONTAL_FACING, OPEN, WorkshopDeskBlock.ACCESSORY)
                        .generate((facing, open, accessory) -> BlockModelReferences.horizontal(
                                plainVariant(model.withSuffix("_" + accessory.getSerializedName() + (open ? "_open" : ""))), facing))));
    }

    private static void connected(BlockModelGenerators generator, Block block, Identifier model, boolean hasLid) {
        MultiVariantGenerator variants = MultiVariantGenerator.dispatch(block)
                .with(PropertyDispatch.initial(HORIZONTAL_FACING, NORTH, EAST, SOUTH, WEST)
                        .generate((facing, north, east, south, west) -> {
                            var state = block.defaultBlockState().setValue(HORIZONTAL_FACING, facing)
                                    .setValue(NORTH, north).setValue(EAST, east).setValue(SOUTH, south).setValue(WEST, west);
                            return BlockModelReferences.horizontal(plainVariant(model.withSuffix("_" + WorkshopConnections.localMask(state))), facing);
                        }));
        if (hasLid) {
            variants = variants.with(PropertyDispatch.modify(OPEN).generate(open ->
                    variant -> open ? variant.withModel(variant.modelLocation().withSuffix("_open")) : variant));
        }
        generator.blockStateOutput.accept(variants);
    }

    private static void bridge(BlockModelGenerators generator, Block block, Identifier model) {
        MultiPartGenerator parts = MultiPartGenerator.multiPart(block);
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            parts.with(new ConditionBuilder().term(HORIZONTAL_FACING, facing),
                    BlockModelReferences.horizontal(plainVariant(model.withSuffix("_deck")), facing));
            parts.with(new ConditionBuilder().term(HORIZONTAL_FACING, facing).term(WorkshopBridgeBlock.LEFT_JOINED, false),
                    BlockModelReferences.horizontal(plainVariant(model.withSuffix("_left")), facing));
            parts.with(new ConditionBuilder().term(HORIZONTAL_FACING, facing).term(WorkshopBridgeBlock.RIGHT_JOINED, false),
                    BlockModelReferences.horizontal(plainVariant(model.withSuffix("_right")), facing));
        }
        generator.blockStateOutput.accept(parts);
    }

    private static void railing(BlockModelGenerators generator, Block block, Identifier model) {
        MultiPartGenerator parts = MultiPartGenerator.multiPart(block).with(plainVariant(model.withSuffix("_post")));
        for (int i = 0; i < WorkshopConnections.PROPERTIES.length; i++) {
            parts.with(new ConditionBuilder().term(WorkshopConnections.PROPERTIES[i], true),
                    BlockModelReferences.horizontal(plainVariant(model.withSuffix("_side")), WorkshopConnections.DIRECTIONS[i]));
        }
        generator.blockStateOutput.accept(parts);
    }

    private WorkshopBlockStates() {}
}
