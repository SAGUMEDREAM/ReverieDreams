package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.block.decor.GroupedDecorBlock;
import cc.thonly.reverie_dreams.block.decor.living.HibachiBlock;
import cc.thonly.reverie_dreams.fabric.datagen.model.AuthoredModels;
import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseHomeBlocks;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import static net.minecraft.client.data.models.BlockModelGenerators.plainVariant;

/** Model selection rules; geometry, UVs and item display are authored in tools/model-authoring/home. */
final class JapaneseHomeModels {
    private JapaneseHomeModels() {}

    static void generate(BlockModelGenerators generator) {
        var kotatsu = RDJapaneseHomeBlocks.KOTATSU.asBlock();
        Identifier[] connected = new Identifier[16];
        for (int mask = 0; mask < connected.length; mask++) connected[mask] = AuthoredModels.block(generator, kotatsu, "_" + mask);
        generator.blockStateOutput.accept(MultiVariantGenerator.dispatch(kotatsu)
                .with(PropertyDispatch.initial(GroupedDecorBlock.NORTH, GroupedDecorBlock.EAST,
                                GroupedDecorBlock.SOUTH, GroupedDecorBlock.WEST)
                        .generate((n, e, s, w) -> plainVariant(connected[(n ? 1 : 0) | (e ? 2 : 0) | (s ? 4 : 0) | (w ? 8 : 0)]))));
        var hibachi = RDJapaneseHomeBlocks.HIBACHI.asBlock();
        Identifier unlit = AuthoredModels.block(generator, hibachi, "");
        Identifier lit = AuthoredModels.block(generator, hibachi, "_lit");
        generator.blockStateOutput.accept(MultiVariantGenerator.dispatch(hibachi)
                .with(PropertyDispatch.initial(HibachiBlock.LIT).generate(on -> plainVariant(on ? lit : unlit))));
        var kamidana = RDJapaneseHomeBlocks.KAMIDANA.asBlock();
        BlockModelReferences.horizontal(generator, kamidana, AuthoredModels.block(generator, kamidana, ""));
        var butsudan = RDJapaneseHomeBlocks.BUTSUDAN.asBlock();
        Identifier closed = AuthoredModels.block(generator, butsudan, "_closed");
        Identifier open = AuthoredModels.block(generator, butsudan, "_open");
        generator.blockStateOutput.accept(MultiVariantGenerator.dispatch(butsudan)
                .with(PropertyDispatch.initial(BlockStateProperties.HORIZONTAL_FACING, BlockStateProperties.OPEN)
                        .generate((facing, opened) -> BlockModelReferences.horizontal(plainVariant(opened ? open : closed), facing))));
        AuthoredModels.item(generator, kotatsu);
        AuthoredModels.item(generator, hibachi);
        AuthoredModels.item(generator, kamidana);
        AuthoredModels.item(generator, butsudan);
    }
}
