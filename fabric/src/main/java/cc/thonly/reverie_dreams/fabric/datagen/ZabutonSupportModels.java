package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.block.decor.ZabutonBlock;
import cc.thonly.reverie_dreams.fabric.datagen.model.GeometryModel;
import cc.thonly.reverie_dreams.fabric.util.DataProviderHelper;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.List;
import java.util.Map;

import static net.minecraft.client.data.models.BlockModelGenerators.plainVariant;

/** Only translates existing authored geometry vertically; never changes its UVs, texture or silhouette. */
final class ZabutonSupportModels {
    private ZabutonSupportModels() {}

    private record Source(List<GeometryModel.Element> elements) {
        private static final Codec<Source> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                GeometryModel.Element.CODEC.listOf().fieldOf("elements").forGetter(Source::elements)
        ).apply(instance, Source::new));
    }

    static void generate(BlockModelGenerators generator, Block block, String color) {
        Identifier base = ModelLocationUtils.getModelLocation(block);
        String source = "/assets/reverie_dreams/models/block/" + (color == null ? "zabuton" : "zabuton_colored") + ".json";
        Source authored = DataProviderHelper.readResource(ZabutonSupportModels.class, source, Source.CODEC);
        Identifier top = ReverieDreams.id(color == null ? "block/zabuton_top" : "block/zabuton/" + color);
        Identifier side = ReverieDreams.id(color == null ? "block/zabuton_side" : "block/zabuton/" + color);
        for (var support : ZabutonBlock.Support.values()) {
            if (support == ZabutonBlock.Support.FLOOR) continue;
            double offset = -support.dropPixels();
            List<GeometryModel.Element> shifted = authored.elements.stream().map(element -> new GeometryModel.Element(
                    move(element.from(), offset), move(element.to(), offset), element.faces(),
                    element.rotation().map(rotation -> new GeometryModel.Rotation(move(rotation.origin(), offset),
                            rotation.axis(), rotation.angle(), rotation.rescale())), element.shade())).toList();
            GeometryModel model = new GeometryModel(GeometryModel.BLOCK_PARENT,
                    Map.of("top", top, "side", side, "particle", top), shifted);
            generator.modelOutput.accept(model(base, support), model::toJson);
        }
        generator.blockStateOutput.accept(MultiVariantGenerator.dispatch(block).with(
                PropertyDispatch.initial(BlockStateProperties.HORIZONTAL_FACING, ZabutonBlock.SUPPORT)
                        .generate((facing, support) -> BlockModelReferences.horizontal(plainVariant(model(base, support)), facing))));
    }

    private static Identifier model(Identifier base, ZabutonBlock.Support support) {
        return support == ZabutonBlock.Support.FLOOR ? base : base.withSuffix("_" + support.getSerializedName());
    }

    private static List<Double> move(List<Double> position, double dy) {
        return List.of(position.get(0), position.get(1) + dy, position.get(2));
    }
}
