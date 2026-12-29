package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.block.decor.shrine.IncenseBurnerBlock;
import cc.thonly.reverie_dreams.fabric.datagen.model.AuthoredModels;
import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseShrineBlocks;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import java.util.List;
import static net.minecraft.client.data.models.BlockModelGenerators.plainVariant;

/** Shrine state rules reference editor-authored models with fixed UVs. */
final class JapaneseShrineModels {
    private JapaneseShrineModels() {}

    static void generate(BlockModelGenerators generator) {
        for (var entry : List.of(RDJapaneseShrineBlocks.SHIMENAWA,
                RDJapaneseShrineBlocks.GOHEI,
                RDJapaneseShrineBlocks.SAISEN_BAKO,
                RDJapaneseShrineBlocks.OMIKUJI_RACK,
                RDJapaneseShrineBlocks.JIZO_STATUE,
                RDJapaneseShrineBlocks.BOUNDARY_STATUE,
                RDJapaneseShrineBlocks.YUKIMI_LANTERN,
                RDJapaneseShrineBlocks.HOKORA)) {
            var block = entry.asBlock();
            BlockModelReferences.horizontal(generator, block, AuthoredModels.block(generator, block, ""));
            AuthoredModels.item(generator, block);
        }
        var incense = RDJapaneseShrineBlocks.INCENSE_BURNER.asBlock();
        Identifier unlit = AuthoredModels.block(generator, incense, "");
        Identifier lit = AuthoredModels.block(generator, incense, "_lit");
        generator.blockStateOutput.accept(MultiVariantGenerator.dispatch(incense)
                .with(PropertyDispatch.initial(BlockStateProperties.HORIZONTAL_FACING, IncenseBurnerBlock.LIT)
                        .generate((facing, on) -> BlockModelReferences.horizontal(plainVariant(on ? lit : unlit), facing))));
        AuthoredModels.item(generator, incense);
    }
}
