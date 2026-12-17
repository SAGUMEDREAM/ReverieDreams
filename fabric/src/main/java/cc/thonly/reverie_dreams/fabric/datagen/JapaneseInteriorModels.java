package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.fabric.datagen.model.GeometryModel;
import cc.thonly.reverie_dreams.fabric.datagen.model.GeometryModel.Element;
import cc.thonly.reverie_dreams.fabric.datagen.model.GeometryModel.Face;
import cc.thonly.reverie_dreams.fabric.datagen.model.GeometryModel.Rotation;


import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.block.decor.ChabudaiBlock;
import cc.thonly.reverie_dreams.block.decor.TatamiBlock;
import cc.thonly.reverie_dreams.block.decor.TeaSetBlock;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.blockstates.ConditionBuilder;
import net.minecraft.client.data.models.blockstates.MultiPartGenerator;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static net.minecraft.client.data.models.BlockModelGenerators.Y_ROT_180;
import static net.minecraft.client.data.models.BlockModelGenerators.Y_ROT_270;
import static net.minecraft.client.data.models.BlockModelGenerators.Y_ROT_90;
import static net.minecraft.client.data.models.BlockModelGenerators.plainVariant;

/** Static models for the connected mats, low tables and their tea sets. */
final class JapaneseInteriorModels {
    private static final Identifier BLOCK_PARENT = Identifier.withDefaultNamespace("block/block");
    private static final Identifier TATAMI_SURFACE = ReverieDreams.id("block/tatami_top_15");
    private static final Map<String, Identifier> TATAMI_TEXTURES = Map.of(
            "particle", TATAMI_SURFACE, "grass", TATAMI_SURFACE,
            "frame", ReverieDreams.id("block/tatami_top_0"),
            "seam", ReverieDreams.id("block/tatami_seam"),
            "side", ReverieDreams.id("block/tatami_side"));
    private static final Identifier TABLE_SURFACE = ReverieDreams.id("block/chabudai_top_15");
    private static final Map<String, Identifier> TABLE_TEXTURES = Map.of(
            "particle", TABLE_SURFACE, "top", TABLE_SURFACE,
            "side", ReverieDreams.id("block/chabudai_side"),
            "trim", Identifier.withDefaultNamespace("block/dark_oak_planks"));
    private static final Identifier TEA_TRAY = ReverieDreams.id("block/tea_tray");
    private static final Map<String, Identifier> TEA_TEXTURES = Map.of(
            "particle", TEA_TRAY, "tray", TEA_TRAY,
            "porcelain", ReverieDreams.id("block/tea_ceramic"),
            "rim", ReverieDreams.id("block/tea_ceramic_edge"),
            "tea", Identifier.withDefaultNamespace("block/brown_terracotta"));

    private JapaneseInteriorModels() {}

    static void tatami(BlockModelGenerators generator, Block block, String prefix, int height) {
        MultiPartGenerator state = MultiPartGenerator.multiPart(block);
        for (Direction.Axis axis : new Direction.Axis[]{Direction.Axis.X, Direction.Axis.Z}) {
            for (int mask = 0; mask < 16; mask++) {
                String name = prefix + axis.getName() + "_" + mask;
                registerModel(generator, name, TATAMI_TEXTURES, tatamiElements(mask, height, axis));
                ConditionBuilder condition = new ConditionBuilder().term(TatamiBlock.AXIS, axis)
                        .term(TatamiBlock.NORTH, (mask & 1) != 0).term(TatamiBlock.EAST, (mask & 2) != 0)
                        .term(TatamiBlock.SOUTH, (mask & 4) != 0).term(TatamiBlock.WEST, (mask & 8) != 0);
                state.with(condition, plainVariant(ReverieDreams.id("block/" + name)));
            }
        }
        for (TatamiBlock.Corner corner : TatamiBlock.Corner.values()) {
            boolean east = corner.first == Direction.EAST || corner.second == Direction.EAST;
            boolean south = corner.first == Direction.SOUTH || corner.second == Direction.SOUTH;
            int x = east ? 15 : 0, z = south ? 15 : 0;
            String name = prefix + "inner_" + corner.name().toLowerCase(Locale.ROOT);
            registerModel(generator, name, TATAMI_TEXTURES,
                    List.of(plane(x, z, x + 1, z + 1, height + .003, "frame", 0)));
            state.with(new ConditionBuilder().term(TatamiBlock.property(corner.first), true)
                            .term(TatamiBlock.property(corner.second), true).term(corner.property, false),
                    plainVariant(ReverieDreams.id("block/" + name)));
        }
        generator.blockStateOutput.accept(state);
    }

    private static List<Element> tatamiElements(int mask, int height, Direction.Axis axis) {
        List<Element> elements = new ArrayList<>();
        Element body = box(0, 0, 0, 16, height, 16, "side");
        body.faces().remove(Direction.UP);
        elements.add(body);
        int rotation = axis == Direction.Axis.X ? 90 : 0;
        elements.add(plane(1, 1, 15, 15, height, "grass", rotation));
        boolean n = (mask & 1) != 0, e = (mask & 2) != 0, s = (mask & 4) != 0, w = (mask & 8) != 0;
        elements.add(plane(1, 0, 15, 1, height, n ? "grass" : "frame", n ? rotation : 0));
        elements.add(plane(15, 1, 16, 15, height, e ? "grass" : "frame", e ? rotation : 0));
        elements.add(plane(1, 15, 15, 16, height, s ? "grass" : "frame", s ? rotation : 0));
        elements.add(plane(0, 1, 1, 15, height, w ? "grass" : "frame", w ? rotation : 0));
        elements.add(plane(0, 0, 1, 1, height, n && w ? "grass" : "frame", n && w ? rotation : 0));
        elements.add(plane(15, 0, 16, 1, height, n && e ? "grass" : "frame", n && e ? rotation : 0));
        elements.add(plane(15, 15, 16, 16, height, s && e ? "grass" : "frame", s && e ? rotation : 0));
        elements.add(plane(0, 15, 1, 16, height, s && w ? "grass" : "frame", s && w ? rotation : 0));
        elements.add(seam(0, 0, 16, .125, height));
        elements.add(seam(0, 15.875, 16, 16, height));
        elements.add(seam(0, .125, .125, 15.875, height));
        elements.add(seam(15.875, .125, 16, 15.875, height));
        return elements;
    }

    private static Element seam(double x1, double z1, double x2, double z2, int height) {
        double y = height + .001;
        return new Element(List.of(x1, y, z1), List.of(x2, y, z2),
                Map.of(Direction.UP, new Face("#seam", List.of(0.0, 0.0, 1.0, 1.0), 0)));
    }

    static void tableModels(BlockModelGenerators generator) {
        for (int mask = 0; mask < 16; mask++) {
            List<Element> elements = ChabudaiBlock.parts(mask).stream()
                    .map(part -> box(part.x1(), part.y1(), part.z1(), part.x2(), part.y2(), part.z2(), part.texture()))
                    .toList();
            registerModel(generator, "chabudai_table_" + mask, TABLE_TEXTURES, elements);
        }
    }

    static void tableState(BlockModelGenerators generator, Block block) {
        MultiPartGenerator state = MultiPartGenerator.multiPart(block);
        for (int mask = 0; mask < 16; mask++) {
            state.with(new ConditionBuilder().term(TatamiBlock.NORTH, (mask & 1) != 0)
                            .term(TatamiBlock.EAST, (mask & 2) != 0)
                            .term(TatamiBlock.SOUTH, (mask & 4) != 0)
                            .term(TatamiBlock.WEST, (mask & 8) != 0),
                    plainVariant(ReverieDreams.id("block/chabudai_table_" + mask)));
        }
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            var model = plainVariant(ReverieDreams.id("block/tea_set_on_table"));
            model = switch (direction) {
                case EAST -> model.with(Y_ROT_90);
                case SOUTH -> model.with(Y_ROT_180);
                case WEST -> model.with(Y_ROT_270);
                default -> model;
            };
            state.with(new ConditionBuilder().term(ChabudaiBlock.HAS_TEA_SET, true)
                    .term(ChabudaiBlock.TEA_FACING, direction), model);
        }
        generator.blockStateOutput.accept(state);
    }

    static void teaModels(BlockModelGenerators generator) {
        for (boolean onTable : new boolean[]{false, true}) {
            double height = onTable ? ChabudaiBlock.TOP_SURFACE * 16 : 0;
            List<Element> elements = TeaSetBlock.parts().stream()
                    .map(part -> box(part.x1(), part.y1() + height, part.z1(), part.x2(), part.y2() + height,
                            part.z2(), part.texture()))
                    .toList();
            registerModel(generator, onTable ? "tea_set_on_table" : "tea_set", TEA_TEXTURES, elements);
        }
    }

    private static Element plane(double x1, double z1, double x2, double z2, double y, String texture, int rotation) {
        List<Double> uv = rotation == 90 ? List.of(z1, 16 - x2, z2, 16 - x1) : List.of(x1, z1, x2, z2);
        return new Element(List.of(x1, y, z1), List.of(x2, y, z2),
                Map.of(Direction.UP, new Face("#" + texture, uv, rotation)));
    }

    private static Element box(double x1, double y1, double z1, double x2, double y2, double z2, String texture) {
        Map<Direction, Face> faces = new EnumMap<>(Direction.class);
        for (Direction direction : Direction.values()) {
            List<Double> uv = switch (direction.getAxis()) {
                case X -> List.of(0.0, 0.0, z2 - z1, y2 - y1);
                case Y -> List.of(x1, z1, x2, z2);
                case Z -> List.of(0.0, 0.0, x2 - x1, y2 - y1);
            };
            faces.put(direction, new Face("#" + texture, uv, 0));
        }
        return new Element(List.of(x1, y1, z1), List.of(x2, y2, z2), faces);
    }

    private static void registerModel(BlockModelGenerators generator, String name, Map<String, Identifier> textures,
                                      List<Element> elements) {
        Identifier id = ReverieDreams.id("block/" + name);
        GeometryModel model = new GeometryModel(BLOCK_PARENT, textures, elements);
        generator.modelOutput.accept(id, () -> GeometryModel.CODEC.encodeStart(JsonOps.INSTANCE, model)
                .getOrThrow(error -> new IllegalStateException(id + ": " + error)));
    }

}
