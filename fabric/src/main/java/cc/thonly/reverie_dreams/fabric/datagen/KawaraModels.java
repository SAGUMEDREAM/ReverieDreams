package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.fabric.datagen.model.GeometryModel;
import cc.thonly.reverie_dreams.fabric.datagen.model.GeometryModel.Element;
import cc.thonly.reverie_dreams.fabric.datagen.model.GeometryModel.Face;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static cc.thonly.reverie_dreams.fabric.datagen.BlockModelReferences.horizontal;
import static cc.thonly.reverie_dreams.fabric.datagen.model.GeometryModel.coordinates;
import static net.minecraft.client.data.models.BlockModelGenerators.plainVariant;
import static net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING;

/** North is uphill. Both corner models join north to east; rotate the entire roof, including UVs. */
final class KawaraModels {
    private KawaraModels() {}

    static void generate(BlockModelGenerators generator) {
        Block tile = RDBlocks.KAWARA_TILES.asBlock();
        Block slab = RDBlocks.KAWARA_TILES_SLAB.asBlock();
        Block stairs = RDBlocks.KAWARA_TILES_STAIRS.asBlock();
        var top = TextureMapping.getBlockTexture(tile);
        var eave = TextureMapping.getBlockTexture(tile, "_side");
        var verge = TextureMapping.getBlockTexture(tile, "_verge");
        Identifier full = ModelTemplates.CUBE.create(tile, new TextureMapping()
                .put(TextureSlot.PARTICLE, top).put(TextureSlot.UP, top)
                .put(TextureSlot.DOWN, TextureMapping.getBlockTexture(tile, "_bottom"))
                .put(TextureSlot.NORTH, eave).put(TextureSlot.SOUTH, eave)
                .put(TextureSlot.EAST, verge).put(TextureSlot.WEST, verge), generator.modelOutput);
        horizontal(generator, tile, full);

        Identifier lower = emit(generator, slab.defaultBlockState(), "", StairsShape.STRAIGHT);
        Identifier upper = emit(generator, slab.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP), "_top", StairsShape.STRAIGHT);
        generator.blockStateOutput.accept(MultiVariantGenerator.dispatch(slab)
                .with(PropertyDispatch.initial(FACING, SlabBlock.TYPE).generate((facing, type) ->
                        horizontal(plainVariant(switch (type) {
                            case BOTTOM -> lower;
                            case TOP -> upper;
                            case DOUBLE -> full;
                        }), facing))));

        // Do not rotate a bottom stair upside down: the exposed upper face is still glazed tile.
        var models = new EnumMap<Half, Map<StairsShape, Identifier>>(Half.class);
        for (Half half : Half.values()) {
            BlockState base = stairs.defaultBlockState().setValue(StairBlock.HALF, half);
            String suffix = half == Half.TOP ? "_top" : "";
            var variants = new EnumMap<StairsShape, Identifier>(StairsShape.class);
            for (StairsShape shape : List.of(StairsShape.STRAIGHT, StairsShape.INNER_RIGHT, StairsShape.OUTER_RIGHT)) {
                String corner = switch (shape) {
                    case INNER_RIGHT -> "_inner";
                    case OUTER_RIGHT -> "_outer";
                    default -> "";
                };
                variants.put(shape, emit(generator, base.setValue(StairBlock.SHAPE, shape), corner + suffix, shape));
            }
            models.put(half, variants);
        }
        generator.blockStateOutput.accept(MultiVariantGenerator.dispatch(stairs)
                .with(PropertyDispatch.initial(FACING, StairBlock.HALF, StairBlock.SHAPE).generate((facing, half, shape) -> {
                    StairsShape canonical = switch (shape) {
                        case INNER_LEFT -> StairsShape.INNER_RIGHT;
                        case OUTER_LEFT -> StairsShape.OUTER_RIGHT;
                        default -> shape;
                    };
                    return horizontal(plainVariant(models.get(half).get(canonical)),
                            shape == canonical ? facing : facing.getCounterClockWise());
                })));
        for (Block block : List.of(tile, slab, stairs)) {
            generator.registerSimpleItemModel(block, ModelLocationUtils.getModelLocation(block));
        }
    }

    private static Identifier emit(BlockModelGenerators generator, BlockState state, String suffix, StairsShape shape) {
        Identifier id = ModelLocationUtils.getModelLocation(state.getBlock(), suffix);
        Identifier tile = TextureMapping.getBlockTexture(RDBlocks.KAWARA_TILES.asBlock()).sprite();
        String joint = switch (shape) {
            case INNER_RIGHT -> "_valley";
            case OUTER_RIGHT -> "_hip";
            default -> "";
        };
        var textures = Map.of("particle", tile, "top", tile.withSuffix(joint),
                "bottom", tile.withSuffix("_bottom" + joint), "eave", tile.withSuffix("_side"),
                "verge", tile.withSuffix("_verge"));
        var elements = new ArrayList<Element>();
        var boxes = state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).toAabbs();
        // Split only along actual shape boundaries. A straight stair spans the entire X axis.
        int width = shape == StairsShape.STRAIGHT ? 16 : 8;
        int depth = state.getBlock() instanceof SlabBlock ? 16 : 8;
        for (int x = 0; x < 16; x += width) {
            for (int z = 0; z < 16; z += depth) {
                for (int y = 0; y < 16; y += 8) {
                    int cx = x + width / 2, cy = y + 4, cz = z + depth / 2;
                    if (!occupied(boxes, cx, cy, cz)) continue;
                    var faces = new EnumMap<Direction, Face>(Direction.class);
                    for (Direction d : Direction.values()) {
                        int nx = cx + d.getStepX() * width, ny = cy + d.getStepY() * 8, nz = cz + d.getStepZ() * depth;
                        if (occupied(boxes, nx, ny, nz)) continue;
                        boolean edge = nx < 0 || nx >= 16 || ny < 0 || ny >= 16 || nz < 0 || nz >= 16;
                        // Vanilla's implicit box projection preserves one texel per unit across adjacent faces.
                        Face face = new Face(material(d, shape, edge), Optional.empty(), 0, Optional.empty());
                        faces.put(d, edge ? face.culled(d) : face);
                    }
                    elements.add(new Element(coordinates(x, y, z), coordinates(x + width, y + 8, z + depth), faces));
                }
            }
        }
        GeometryModel model = new GeometryModel(GeometryModel.BLOCK_PARENT, textures, elements);
        generator.modelOutput.accept(id, model::toJson);
        return id;
    }

    private static boolean occupied(List<AABB> boxes, int x, int y, int z) {
        return boxes.stream().anyMatch(box -> box.contains(x / 16.0, y / 16.0, z / 16.0));
    }

    private static String material(Direction face, StairsShape shape, boolean edge) {
        if (face == Direction.UP) return "#top";
        if (face == Direction.DOWN) return "#bottom";
        if (!edge) return "#eave";
        boolean downhill = face == Direction.SOUTH || face == Direction.WEST;
        boolean end = switch (shape) {
            case OUTER_RIGHT -> downhill;
            case INNER_RIGHT -> !downhill;
            default -> face.getAxis() == Direction.Axis.Z;
        };
        return end ? "#eave" : "#verge";
    }
}
