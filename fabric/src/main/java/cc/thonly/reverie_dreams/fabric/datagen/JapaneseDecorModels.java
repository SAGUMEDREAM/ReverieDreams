package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseHomeBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.ConditionBuilder;
import net.minecraft.client.data.models.blockstates.MultiPartGenerator;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import java.util.List;
import java.util.Optional;
import static net.minecraft.client.data.models.BlockModelGenerators.Y_ROT_180;
import static net.minecraft.client.data.models.BlockModelGenerators.Y_ROT_270;
import static net.minecraft.client.data.models.BlockModelGenerators.Y_ROT_90;
import static net.minecraft.client.data.models.BlockModelGenerators.plainVariant;

final class JapaneseDecorModels {
    private JapaneseDecorModels() {}

    static void generateJapaneseDecorBlockAsset(BlockModelGenerators blockStateModelGenerator) {
        // Vanilla model templates: door / bars / lantern. Bars, shoji and
        // lantern are re-implemented so their dyeItem can reference the block
        // model directly instead of vanilla's flat dyeItem sprite.
        blockStateModelGenerator.createDoor(RDBlocks.FUSUMA_DOOR.asBlock());
        blockStateModelGenerator.createDoor(RDJapaneseHomeBlocks.SHOJI_DOOR.asBlock());
        createJapaneseShoji(blockStateModelGenerator, RDBlocks.SHOJI_PANE.asBlock());
        createJapaneseBars(blockStateModelGenerator, RDBlocks.RANMA.asBlock());
        createJapaneseLantern(blockStateModelGenerator, RDBlocks.CHOCHIN.asBlock());

        // Capped 2x2 connection states; models are authored as normal source resources.
        JapaneseInteriorModels.tatami(blockStateModelGenerator, RDBlocks.TATAMI.asBlock(), "tatami_auto_", 1);
        JapaneseInteriorModels.tatami(blockStateModelGenerator, RDBlocks.TATAMI_BLOCK.asBlock(), "tatami_block_auto_", 16);
        JapaneseInteriorModels.tableModels(blockStateModelGenerator);
        JapaneseInteriorModels.tableState(blockStateModelGenerator, RDBlocks.CHABUDAI.asBlock());
        JapaneseInteriorModels.teaModels(blockStateModelGenerator);
        BlockModelReferences.horizontal(blockStateModelGenerator, RDBlocks.TEA_SET.asBlock());
        registerDirectBlockItem(blockStateModelGenerator, RDBlocks.TEA_SET.asBlock(), "block/tea_set");
        for (var board : List.of(RDBlocks.XIANGQI_BOARD, RDBlocks.CHESS_BOARD, RDBlocks.GO_BOARD)) {
            BlockModelReferences.horizontal(blockStateModelGenerator, board.asBlock());
            registerDirectBlockItem(blockStateModelGenerator, board.asBlock(), "block/" + BuiltInRegistries.BLOCK.getKey(board.asBlock()).getPath());
        }

        // Horizontal-facing thin decorations.
        BlockModelReferences.horizontal(blockStateModelGenerator, RDBlocks.TATAMI_CORNER.asBlock());
        BlockModelReferences.horizontal(blockStateModelGenerator, RDBlocks.SUDARE.asBlock());
        BlockModelReferences.horizontal(blockStateModelGenerator, RDBlocks.NOREN_INDIGO.asBlock());
        BlockModelReferences.horizontal(blockStateModelGenerator, RDBlocks.NOREN_WHITE.asBlock());
        BlockModelReferences.horizontal(blockStateModelGenerator, RDBlocks.NOREN_RED.asBlock());
        BlockModelReferences.horizontal(blockStateModelGenerator, RDBlocks.NOREN_BLACK.asBlock());
        BlockModelReferences.horizontal(blockStateModelGenerator, RDBlocks.NOREN_BROWN.asBlock());
        BlockModelReferences.horizontal(blockStateModelGenerator, RDBlocks.NOREN_GREEN.asBlock());
        BlockModelReferences.horizontal(blockStateModelGenerator, RDBlocks.ANDON.asBlock());
        ZabutonSupportModels.generate(blockStateModelGenerator, RDBlocks.ZABUTON.asBlock(), null);
        RDBlocks.ZABUTONS.forEach((color, block) -> {
            Material fabric = new Material(ReverieDreams.id("block/zabuton/" + color.getName()));
            new ModelTemplate(Optional.of(ReverieDreams.id("block/zabuton_colored")), Optional.empty(),
                    TextureSlot.TOP, TextureSlot.SIDE).create(block.asBlock(), new TextureMapping()
                    .put(TextureSlot.TOP, fabric).put(TextureSlot.SIDE, fabric),
                    blockStateModelGenerator.modelOutput);
            ZabutonSupportModels.generate(blockStateModelGenerator, block.asBlock(), color.getName());
            registerDirectBlockItem(blockStateModelGenerator, block.asBlock(), "block/" + color.getName() + "_zabuton");
        });
        BlockModelReferences.horizontal(blockStateModelGenerator, RDBlocks.BYOBU.asBlock());
        BlockModelReferences.horizontal(blockStateModelGenerator, RDBlocks.KAKEJIKU.asBlock());

        // Block items reference their block models directly (like vanilla
        // carpets and fences) instead of flat dyeItem sprites. Fusuma stays a flat
        // door icon, matching vanilla doors.
        registerDirectBlockItem(blockStateModelGenerator, RDBlocks.TATAMI.asBlock(), "block/tatami_conn_0");
        registerDirectBlockItem(blockStateModelGenerator, RDBlocks.TATAMI_BLOCK.asBlock(), "block/tatami_block_conn_0");
        registerDirectBlockItem(blockStateModelGenerator, RDBlocks.TATAMI_CORNER.asBlock(), "block/tatami_corner");
        registerDirectBlockItem(blockStateModelGenerator, RDBlocks.SUDARE.asBlock(), "block/sudare");
        registerDirectBlockItem(blockStateModelGenerator, RDBlocks.NOREN_INDIGO.asBlock(), "block/noren_indigo");
        registerDirectBlockItem(blockStateModelGenerator, RDBlocks.NOREN_WHITE.asBlock(), "block/noren_white");
        registerDirectBlockItem(blockStateModelGenerator, RDBlocks.NOREN_RED.asBlock(), "block/noren_red");
        registerDirectBlockItem(blockStateModelGenerator, RDBlocks.NOREN_BLACK.asBlock(), "block/noren_black");
        registerDirectBlockItem(blockStateModelGenerator, RDBlocks.NOREN_BROWN.asBlock(), "block/noren_brown");
        registerDirectBlockItem(blockStateModelGenerator, RDBlocks.NOREN_GREEN.asBlock(), "block/noren_green");
        registerDirectBlockItem(blockStateModelGenerator, RDBlocks.ANDON.asBlock(), "block/andon");
        registerDirectBlockItem(blockStateModelGenerator, RDBlocks.ZABUTON.asBlock(), "block/zabuton");
        registerDirectBlockItem(blockStateModelGenerator, RDBlocks.CHABUDAI.asBlock(), "block/chabudai_table_0");
        registerDirectBlockItem(blockStateModelGenerator, RDBlocks.BYOBU.asBlock(), "block/byobu");
        registerDirectBlockItem(blockStateModelGenerator, RDBlocks.KAKEJIKU.asBlock(), "block/kakejiku");
    }

    static void createJapaneseShoji(BlockModelGenerators generator, Block block) {
        MultiVariant half = plainVariant(ReverieDreams.id("block/shoji_pane_half"));
        MultiVariant halfEast = half.with(Y_ROT_90);
        MultiVariant halfSouth = half.with(Y_ROT_180);
        MultiVariant halfWest = half.with(Y_ROT_270);
        MultiVariant panelX = plainVariant(ReverieDreams.id("block/shoji_pane_panel_x"));
        MultiVariant panelZ = plainVariant(ReverieDreams.id("block/shoji_pane_panel_z"));

        MultiPartGenerator multipart = MultiPartGenerator.multiPart(block);
        // North/south axis: a full sheet when both sides connect, otherwise the
        // sheet only spans the connected half.
        multipart.with(shojiCondition(true, null, true, null), panelX);
        multipart.with(shojiCondition(true, null, false, null), half);
        multipart.with(shojiCondition(false, null, true, null), halfSouth);
        // East/west axis: the same halves rotated a quarter turn.
        multipart.with(shojiCondition(null, true, null, true), panelZ);
        multipart.with(shojiCondition(null, true, null, false), halfEast);
        multipart.with(shojiCondition(null, false, null, true), halfWest);
        // Unconnected screen still fills its own face.
        multipart.with(shojiCondition(false, false, false, false), panelZ);
        generator.blockStateOutput.accept(multipart);

        generator.registerSimpleItemModel(block, ReverieDreams.id("block/shoji_pane_inventory"));
    }

    static ConditionBuilder shojiCondition(Boolean north, Boolean east, Boolean south, Boolean west) {
        ConditionBuilder condition = new ConditionBuilder();
        if (north != null) {
            condition.term(BlockStateProperties.NORTH, north);
        }
        if (east != null) {
            condition.term(BlockStateProperties.EAST, east);
        }
        if (south != null) {
            condition.term(BlockStateProperties.SOUTH, south);
        }
        if (west != null) {
            condition.term(BlockStateProperties.WEST, west);
        }
        return condition;
    }

    static void createJapaneseBars(BlockModelGenerators generator, Block block) {
        TextureMapping mapping = TextureMapping.bars(block);
        Identifier postEnds = ModelTemplates.BARS_POST_ENDS.create(block, mapping, generator.modelOutput);
        Identifier post = ModelTemplates.BARS_POST.create(block, mapping, generator.modelOutput);
        Identifier cap = ModelTemplates.BARS_CAP.create(block, mapping, generator.modelOutput);
        Identifier capAlt = ModelTemplates.BARS_CAP_ALT.create(block, mapping, generator.modelOutput);
        Identifier side = ModelTemplates.BARS_POST_SIDE.create(block, mapping, generator.modelOutput);
        Identifier sideAlt = ModelTemplates.BARS_POST_SIDE_ALT.create(block, mapping, generator.modelOutput);

        MultiPartGenerator multipart = MultiPartGenerator.multiPart(block);
        multipart.with(plainVariant(postEnds));
        multipart.with(barsCondition(true, true, true, true), plainVariant(post));
        multipart.with(barsCondition(true, false, false, false), plainVariant(cap));
        multipart.with(barsCondition(false, true, false, false), plainVariant(cap).with(Y_ROT_90));
        multipart.with(barsCondition(false, false, true, false), plainVariant(capAlt));
        multipart.with(barsCondition(false, false, false, true), plainVariant(capAlt).with(Y_ROT_90));
        multipart.with(new ConditionBuilder().term(BlockStateProperties.NORTH, true), plainVariant(side));
        multipart.with(new ConditionBuilder().term(BlockStateProperties.EAST, true), plainVariant(side).with(Y_ROT_90));
        multipart.with(new ConditionBuilder().term(BlockStateProperties.SOUTH, true), plainVariant(sideAlt));
        multipart.with(new ConditionBuilder().term(BlockStateProperties.WEST, true), plainVariant(sideAlt).with(Y_ROT_90));
        generator.blockStateOutput.accept(multipart);

        // Direct 3D block-model dyeItem icon (standalone bars post), like vanilla
        // fence/carpet dyeItem models.
        generator.registerSimpleItemModel(block, ModelLocationUtils.getModelLocation(block).withPath(
                p -> p + "_inventory"));
    }

    static ConditionBuilder barsCondition(boolean north, boolean east, boolean south, boolean west) {
        return new ConditionBuilder()
                .term(BlockStateProperties.NORTH, north)
                .term(BlockStateProperties.EAST, east)
                .term(BlockStateProperties.SOUTH, south)
                .term(BlockStateProperties.WEST, west);
    }

    static void createJapaneseLantern(BlockModelGenerators generator, Block block) {
        // The chochin models are authored source resources: vanilla's lantern
        // template only samples a 6x7 corner of the texture, which shreds a
        // full face sprite like ours.
        MultiVariant standing = plainVariant(ReverieDreams.id("block/chochin"));
        MultiVariant hanging = plainVariant(ReverieDreams.id("block/chochin_hanging"));
        generator.blockStateOutput.accept(
                MultiVariantGenerator.dispatch(block)
                        .with(PropertyDispatch.initial(BlockStateProperties.HANGING)
                                .select(false, standing)
                                .select(true, hanging)));
        // Direct block-model dyeItem icon (standing lantern), matching how the
        // block renders, instead of vanilla's flat dyeItem sprite.
        generator.registerSimpleItemModel(block, ModelLocationUtils.getModelLocation(block));
    }

    static void registerDirectBlockItem(BlockModelGenerators generator, Block block, String modelPath) {
        generator.registerSimpleItemModel(block, ReverieDreams.id(modelPath));
    }
}
