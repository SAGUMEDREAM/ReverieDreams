package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.block.dream.FootstepMossBlock;
import cc.thonly.reverie_dreams.block.dream.DreamResonanceBlock;
import cc.thonly.reverie_dreams.block.dream.MirrorBridgeBlock;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;

import cc.thonly.reverie_dreams.fabric.datagen.model.GeometryModel;
import cc.thonly.reverie_dreams.fabric.datagen.model.GeometryModel.Element;
import cc.thonly.reverie_dreams.fabric.datagen.model.GeometryModel.Face;
import cc.thonly.reverie_dreams.fabric.datagen.model.GeometryModel.Rotation;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.List;

import static net.minecraft.client.data.models.BlockModelGenerators.plainVariant;

final class DreamBlockModels {
    private static final List<String> TRACE_SUFFIXES = List.of("", "_dim", "_lit");

    static void generate(BlockModelGenerators generator) {
        Block knot=RDBlocks.NIGHTMARE_KNOT.asBlock();
        Identifier knotModel=ModelTemplates.CUBE_ALL.create(knot,
                new TextureMapping().put(TextureSlot.ALL,TextureMapping.getBlockTexture(Blocks.CRYING_OBSIDIAN)),generator.modelOutput);
        generator.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(knot,plainVariant(knotModel)));
        generator.registerSimpleItemModel(knot,knotModel);
        Block resonance=RDBlocks.DREAM_RESONANCE.asBlock();
        Identifier quiet=ModelTemplates.CUBE_ALL.create(resonance,
                new TextureMapping().put(TextureSlot.ALL,TextureMapping.getBlockTexture(Blocks.AMETHYST_BLOCK)),generator.modelOutput);
        Identifier lit=ModelTemplates.CUBE_ALL.createWithSuffix(resonance,"_lit",
                new TextureMapping().put(TextureSlot.ALL,TextureMapping.getBlockTexture(Blocks.BUDDING_AMETHYST)),generator.modelOutput);
        generator.blockStateOutput.accept(MultiVariantGenerator.dispatch(resonance)
                .with(PropertyDispatch.initial(DreamResonanceBlock.LIT).generate(on->plainVariant(on?lit:quiet))));
        generator.registerSimpleItemModel(resonance,quiet);
        Block moss = RDBlocks.FOOTSTEP_MOSS.asBlock();
        List<Identifier> mossModels = TRACE_SUFFIXES.stream()
                .map(suffix -> ModelTemplates.CARPET.createWithSuffix(moss, suffix,
                        new TextureMapping().put(TextureSlot.WOOL, TextureMapping.getBlockTexture(moss, suffix)),
                        generator.modelOutput))
                .toList();
        generator.blockStateOutput.accept(MultiVariantGenerator.dispatch(moss)
                .with(PropertyDispatch.initial(FootstepMossBlock.TRACE).generate(trace -> plainVariant(mossModels.get(trace)))));
        generator.registerSimpleItemModel(moss, mossModels.getFirst());

        Identifier deck = ReverieDreams.id("block/mirror_bridge");
        Identifier warning = ReverieDreams.id("block/mirror_bridge_fading");
        generator.modelOutput.accept(deck, () -> mirrorDeck(deck));
        generator.modelOutput.accept(warning, () -> mirrorDeck(warning));
        generator.blockStateOutput.accept(MultiVariantGenerator.dispatch(RDBlocks.MIRROR_BRIDGE.get())
                .with(PropertyDispatch.initial(MirrorBridgeBlock.FADING)
                        .generate(fading -> plainVariant(fading ? warning : deck))));
    }

    private static com.google.gson.JsonElement mirrorDeck(Identifier texture) {
        Map<net.minecraft.core.Direction, Face> faces = new EnumMap<>(net.minecraft.core.Direction.class);
        for (var direction : net.minecraft.core.Direction.values()) {
            faces.put(direction, new Face("#deck", direction.getAxis().isHorizontal()
                    ? Optional.of(GeometryModel.coordinates(0, 0, 16, 4)) : Optional.empty(), 0, Optional.empty()));
        }
        return new GeometryModel(Optional.empty(), Map.of("deck", texture, "particle", texture),
                List.of(new Element(GeometryModel.coordinates(0, 12, 0), GeometryModel.coordinates(16, 16, 16), faces)), false).toJson();
    }
}
