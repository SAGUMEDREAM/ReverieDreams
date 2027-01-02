package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.block.decor.TatamiBlock;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.world.level.block.Block;
import static net.minecraft.client.data.models.BlockModelGenerators.plainVariant;

final class JapaneseExteriorModels {
    private JapaneseExteriorModels() {}

    static void generateJapaneseExteriorBlockAsset(BlockModelGenerators blockStateModelGenerator) {
        // Engawa reuses tatami's north/east/south/west connection properties;
        // the 16 connection models are authored as normal source resources.
        createJapaneseConnectionBlockState(blockStateModelGenerator, RDBlocks.ENGAWA.asBlock(), "engawa_conn_");

        // Fences use vanilla fence post/side/inventory templates with a custom
        // texture mapping, so no planks-style base block is required.
        createJapaneseFence(blockStateModelGenerator, RDBlocks.YOTSUME_GAKI.asBlock());
        createJapaneseFence(blockStateModelGenerator, RDBlocks.BAMBOO_FENCE.asBlock());

        // 木格小窗: vanilla iron-bars style pane with lattice textures.
        blockStateModelGenerator.createBarsAndItem(RDBlocks.MUSHIKO_MADO.asBlock());

        // Plaster is isotropic; roof tiles must turn with the slope.
        blockStateModelGenerator.family(RDBlocks.SHIKKUI_BLOCK.asBlock())
                .stairs(RDBlocks.SHIKKUI_STAIRS.asBlock())
                .slab(RDBlocks.SHIKKUI_SLAB.asBlock())
                .wall(RDBlocks.SHIKKUI_WALL.asBlock());
        KawaraModels.generate(blockStateModelGenerator);

        RakedGravelModels.generate(blockStateModelGenerator, RDBlocks.RAKED_GRAVEL.asBlock());
        // The basin model carries its own water plane; one variant covers the
        // waterlogged flag as well.
        blockStateModelGenerator.createNonTemplateModelBlock(RDBlocks.TSUKUBAI.asBlock());
        BlockModelReferences.horizontal(blockStateModelGenerator, RDBlocks.STONE_LANTERN.asBlock());
        BlockModelReferences.horizontal(blockStateModelGenerator, RDBlocks.STEPPING_STONE.asBlock());

        // Block items reference their block models directly, like vanilla
        // carpets and fences, instead of flat dyeItem sprites.
        blockStateModelGenerator.registerSimpleItemModel(
                RDBlocks.ENGAWA.asBlock(), ReverieDreams.id("block/engawa_conn_0"));
        blockStateModelGenerator.registerSimpleItemModel(
                RDBlocks.STONE_LANTERN.asBlock(), ModelLocationUtils.getModelLocation(RDBlocks.STONE_LANTERN.asBlock()));
        blockStateModelGenerator.registerSimpleItemModel(
                RDBlocks.STEPPING_STONE.asBlock(), ModelLocationUtils.getModelLocation(RDBlocks.STEPPING_STONE.asBlock()));
    }

    static void createJapaneseFence(BlockModelGenerators generator, Block block) {
        TextureMapping mapping = new TextureMapping()
                .put(TextureSlot.TEXTURE, TextureMapping.getBlockTexture(block));
        generator.new BlockFamilyProvider(mapping).fence(block);
    }

    static void createJapaneseConnectionBlockState(BlockModelGenerators generator, Block block, String modelPrefix) {
        generator.blockStateOutput.accept(
                MultiVariantGenerator.dispatch(block)
                        .with(PropertyDispatch.initial(
                                        TatamiBlock.NORTH,
                                        TatamiBlock.EAST,
                                        TatamiBlock.SOUTH,
                                        TatamiBlock.WEST
                                )
                                .generate((north, east, south, west) -> {
                                    int mask = (north ? 1 : 0)
                                            | (east ? 2 : 0)
                                            | (south ? 4 : 0)
                                            | (west ? 8 : 0);
                                    return plainVariant(ReverieDreams.id("block/" + modelPrefix + mask));
                                }))
        );
    }

    private static void registerDirectBlockItem(BlockModelGenerators generator, Block block, String modelPath) {
        generator.registerSimpleItemModel(block, ReverieDreams.id(modelPath));
    }
}
