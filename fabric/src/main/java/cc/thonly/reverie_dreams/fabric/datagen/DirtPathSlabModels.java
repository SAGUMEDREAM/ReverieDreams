package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.fabric.datagen.model.GeometryModel;
import cc.thonly.reverie_dreams.fabric.datagen.model.GeometryModel.Element;
import cc.thonly.reverie_dreams.fabric.datagen.model.GeometryModel.Face;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static cc.thonly.reverie_dreams.fabric.datagen.model.GeometryModel.coordinates;
import static net.minecraft.client.data.models.BlockModelGenerators.plainVariant;

final class DirtPathSlabModels {
    private DirtPathSlabModels() {}

    static void generate(BlockModelGenerators generator) {
        Block block = RDBlocks.DIRT_PATH_SLAB.asBlock();
        var models = new EnumMap<SlabType, Identifier>(SlabType.class);
        for (SlabType type : SlabType.values()) {
            var id = ModelLocationUtils.getModelLocation(block, type == SlabType.BOTTOM ? "" : "_" + type.getSerializedName());
            var model = model(block, type);
            generator.modelOutput.accept(id, model::toJson);
            models.put(type, id);
        }
        generator.blockStateOutput.accept(MultiVariantGenerator.dispatch(block)
                .with(PropertyDispatch.initial(SlabBlock.TYPE).generate(type -> plainVariant(models.get(type)))));
        generator.registerSimpleItemModel(block, models.get(SlabType.BOTTOM));
    }

    private static GeometryModel model(Block block, SlabType type) {
        var state = block.defaultBlockState().setValue(SlabBlock.TYPE, type);
        var box = state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).bounds();
        double bottom = box.minY * 16;
        double top = box.maxY * 16;
        var dirt = Identifier.withDefaultNamespace("block/dirt");
        var textures = Map.of("particle", dirt, "bottom", dirt,
                "top", Identifier.withDefaultNamespace("block/dirt_path_top"),
                "side", Identifier.withDefaultNamespace("block/dirt_path_side"));
        var faces = new EnumMap<Direction, Face>(Direction.class);
        var up = new Face("#top", coordinates(0, 0, 16, 16), 0);
        var down = new Face("#bottom", coordinates(0, 0, 16, 16), 0);
        faces.put(Direction.UP, top == 16 ? up.culled(Direction.UP) : up);
        faces.put(Direction.DOWN, bottom == 0 ? down.culled(Direction.DOWN) : down);
        // Align the path rim with the tread and crop the dirt below it.
        var side = new Face("#side", coordinates(0, 1, 16, Math.min(16, 1 + top - bottom)), 0);
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            faces.put(direction, side.culled(direction));
        }
        return new GeometryModel(GeometryModel.BLOCK_PARENT, textures,
                List.of(new Element(coordinates(0, bottom, 0), coordinates(16, top, 16), faces)));
    }
}
