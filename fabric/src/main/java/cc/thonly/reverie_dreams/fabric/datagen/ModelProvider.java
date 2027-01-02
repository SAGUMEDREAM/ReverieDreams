package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.block.nature.OrbOreBlock;
import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.board.BoardKind;
import cc.thonly.reverie_dreams.block.kitchen.PlatedFoods;
import cc.thonly.reverie_dreams.block.kitchen.PlatedDrinks;
import cc.thonly.reverie_dreams.block.decor.RecordPlayerBlock;
import cc.thonly.reverie_dreams.board.BoardPosition;
import cc.thonly.reverie_dreams.advancement.AdvancementIcons;
import cc.thonly.reverie_dreams.mixin.accessor.BlockModelGeneratorsAccessor;
import cc.thonly.reverie_dreams.registry.content.FumoTypes;
import cc.thonly.reverie_dreams.registry.content.block.RDBlockStateTemplates;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDGensokyoSaplings;
import cc.thonly.reverie_dreams.registry.content.block.RDWoodBlocks;
import cc.thonly.reverie_dreams.registry.content.item.*;
import lombok.extern.slf4j.Slf4j;
import cc.thonly.reverie_dreams.fabric.datagen.generator.AbstractModelProvider;
import cc.thonly.reverie_dreams.fabric.datagen.model.AuthoredModels;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.*;
import net.minecraft.client.renderer.item.ClientItem;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jspecify.annotations.NonNull;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.LinkedHashMap;
import java.util.TreeSet;
import cc.thonly.reverie_dreams.api.registry.block.CuisineBlockBindings;
import cc.thonly.reverie_dreams.world.sapling.GensokyoSaplings;
import java.util.Locale;

import static net.minecraft.client.data.models.BlockModelGenerators.*;
import static net.minecraft.client.data.models.BlockModelGenerators.Y_ROT_90;
import static net.minecraft.client.data.models.BlockModelGenerators.plainVariant;

@Slf4j
public class ModelProvider extends AbstractModelProvider {
    private static void registerOrbOre(BlockModelGenerators generator, Block ore) {
        Identifier base = ModelLocationUtils.getModelLocation(ore);
        generator.blockStateOutput.accept(MultiVariantGenerator.dispatch(ore)
                .with(PropertyDispatch.initial(OrbOreBlock.COLOR).generate(color -> {
                    Identifier colored = base.withSuffix("_" + color.getSerializedName());
                    Identifier model = color == OrbOreBlock.DEFAULT_COLOR ? base : colored;
                    ModelTemplates.CUBE_ALL.create(model, TextureMapping.cube(new Material(colored)), generator.modelOutput);
                    return plainVariant(model);
                })));
        generator.registerSimpleItemModel(ore, base);
    }

    private final FabricPackOutput packOutput;

    public ModelProvider(FabricPackOutput output) {
        super(output);
        packOutput = output;
    }

    @Override
    protected void standaloneModels(Map<Identifier, ClientItem> standaloneModels) {
        PlatedDrinks.MODELS.values().forEach(id -> addStandaloneModel(standaloneModels, id,
                new ClientItem(ItemModelUtils.plainModel(id.withPrefix("block/")), ClientItem.Properties.DEFAULT)));
        PlatedFoods.MODELS.values().forEach(id -> addStandaloneModel(standaloneModels, id,
                new ClientItem(ItemModelUtils.plainModel(id.withPrefix("block/")), ClientItem.Properties.DEFAULT)));
        addStandaloneModels(standaloneModels, boardDisplayModels());
        addStandaloneModels(standaloneModels, SpellcardItemModels.standaloneModels());
        var defaults = ClientItem.Properties.DEFAULT;
        var oversized = new ClientItem.Properties(defaults.handAnimationOnSwap(), true, defaults.swapAnimationScale());
        AdvancementIcons.getIcons().keySet().forEach(id -> addStandaloneModel(standaloneModels, id,
                new ClientItem(ItemModelUtils.plainModel(id.withPrefix("item/")), oversized)));
    }

    private static Map<Identifier, ClientItem> boardDisplayModels() {
        Map<Identifier, ClientItem> models = new LinkedHashMap<>();
        for (BoardKind kind : BoardKind.values()) {
            models.put(ReverieDreams.id("board/" + kind.id), new ClientItem(
                    ItemModelUtils.plainModel(ReverieDreams.id("block/" + kind.id)), ClientItem.Properties.DEFAULT));
            // Read piece identities from the rules' initial position; Go starts empty
            // and uses the shared PAWN identity for its single kind of stone.
            BoardPosition position = new BoardPosition(kind);
            Set<Integer> types = new TreeSet<>(Set.of(BoardPosition.PAWN));
            for (int square = 0; square < position.size(); square++) {
                if (position.at(square) != 0) types.add(Math.abs(position.at(square)));
            }
            for (String side : List.of("first", "second")) for (int type : types) {
                Identifier id = ReverieDreams.id("board/piece/" + kind.name().toLowerCase(Locale.ROOT)
                        + "_" + side + "_" + type);
                models.put(id, new ClientItem(ItemModelUtils.plainModel(id), ClientItem.Properties.DEFAULT));
            }
        }
        return models;
    }

    @Override
    public void generateBlockStateModels(BlockModelGenerators output) {
        OfudaModels.generate(output);
        BlockModelGenerators blockStateModelGenerator = new BlockModelGenerators(output.blockStateOutput,
                DecorationItemDisplays.wrap(output.itemModelOutput), output.modelOutput);
        var beacon = RDBlocks.REACTOR_BEACON.asBlock();
        blockStateModelGenerator.blockStateOutput.accept(MultiVariantGenerator.dispatch(beacon,
                plainVariant(ModelLocationUtils.getModelLocation(Blocks.BEACON))));
        blockStateModelGenerator.registerSimpleItemModel(beacon, ModelLocationUtils.getModelLocation(Blocks.BEACON));
        WoodFamilyModels.registerWoolFamilies(blockStateModelGenerator);
        MagicMushroomModels.generate(blockStateModelGenerator);
        for (var entry : GensokyoSaplings.entries()) {
            var sapling = RDGensokyoSaplings.SAPLINGS.get(entry.forest()).asBlock();
            // Both stages use the vanilla block model and its resource-pack-aware textures.
            blockStateModelGenerator.blockStateOutput.accept(MultiVariantGenerator.dispatch(sapling,
                    plainVariant(ModelLocationUtils.getModelLocation(entry.appearance()))));
            blockStateModelGenerator.registerSimpleItemModel(sapling,
                    ModelLocationUtils.getModelLocation(entry.appearance().asItem()));
        }
        DeadwoodModels.generate(blockStateModelGenerator);
        LandmarkModels.generate(blockStateModelGenerator);
        LargeBambooData.models(blockStateModelGenerator);
        BambooForestData.models(blockStateModelGenerator);
        for (var binding : CuisineBlockBindings.bindings()) {
            var id = binding.block().unwrapKey().orElseThrow().identifier();
            blockStateModelGenerator.blockStateOutput.accept(
                    MultiVariantGenerator.dispatch(binding.block().value(),
                            plainVariant(ReverieDreams.id("block/" + id.getPath()))));
        }
        blockStateModelGenerator.createCraftingTableLike(RDBlocks.DANMAKU_CRAFTING_TABLE.asBlock(), Blocks.OAK_PLANKS, TextureMapping::craftingTable);
        RedstoneBlockStates.registerSmithingTable(blockStateModelGenerator, RDBlocks.STRENGTH_TABLE.asBlock());
        blockStateModelGenerator.createNonTemplateModelBlock(RDBlocks.GENSOKYO_ALTAR.asBlock());
        blockStateModelGenerator.family(RDBlocks.MUSIC_BLOCK.asBlock());

        WoodFamilyModels.registerWoodBundle(blockStateModelGenerator, RDWoodBlocks.SPIRITUAL_BUNDLE);
        WoodFamilyModels.registerBlessedSpiritualLog(blockStateModelGenerator);
        WoodFamilyModels.registerDecorativeBlockCreator(blockStateModelGenerator, RDBlocks.ICE_SCALES);
        WoodFamilyModels.registerDecorativeBlockCreator(blockStateModelGenerator, RDBlocks.DREAM_STONE);
        WoodFamilyModels.registerDecorativeBlockCreator(blockStateModelGenerator, RDBlocks.DREAM_STONE_BRICK);
        WoodFamilyModels.registerDecorativeBlockCreator(blockStateModelGenerator, RDBlocks.MOON_STONE);
        WoodFamilyModels.registerDecorativeBlockCreator(blockStateModelGenerator, RDBlocks.MOON_STONE_BRICK);

        WoodFamilyModels.registerWoodBundle(blockStateModelGenerator, RDWoodBlocks.LEMON_BUNDLE);
        WoodFamilyModels.registerFruitLeaves(blockStateModelGenerator, RDWoodBlocks.LEMON_FRUIT_LEAVES.asBlock(), RDWoodBlocks.LEMON_BUNDLE.leaves().asBlock());
        WoodFamilyModels.registerWoodBundle(blockStateModelGenerator, RDWoodBlocks.GINKGO_BUNDLE);
        WoodFamilyModels.registerFruitLeaves(blockStateModelGenerator, RDWoodBlocks.GINKGO_FRUIT_LEAVES.asBlock(), RDWoodBlocks.GINKGO_BUNDLE.leaves().asBlock());
        WoodFamilyModels.registerWoodBundle(blockStateModelGenerator, RDWoodBlocks.PEACH_BUNDLE);
        WoodFamilyModels.registerFruitLeaves(blockStateModelGenerator, RDWoodBlocks.PEACH_FRUIT_LEAVES.asBlock(), RDWoodBlocks.PEACH_BUNDLE.leaves().asBlock());
        WoodFamilyModels.registerFruitLeaves(blockStateModelGenerator, RDWoodBlocks.PLUM_FRUIT_LEAVES.asBlock(), Blocks.CHERRY_LEAVES);
        blockStateModelGenerator.createCrossBlockWithDefaultItem(RDWoodBlocks.PLUM_SAPLING.asBlock(), BlockModelGenerators.PlantType.NOT_TINTED);
        WoodFamilyModels.registerFruitLeaves(blockStateModelGenerator, RDWoodBlocks.PINE_FRUIT_LEAVES.asBlock(), Blocks.SPRUCE_LEAVES);
        blockStateModelGenerator.createCrossBlockWithDefaultItem(RDWoodBlocks.PINE_SAPLING.asBlock(), BlockModelGenerators.PlantType.NOT_TINTED);
        WoodFamilyModels.registerFruitLeaves(blockStateModelGenerator, RDWoodBlocks.CHESTNUT_FRUIT_LEAVES.asBlock(), Blocks.DARK_OAK_LEAVES);
        blockStateModelGenerator.createCrossBlockWithDefaultItem(RDWoodBlocks.CHESTNUT_SAPLING.asBlock(), BlockModelGenerators.PlantType.NOT_TINTED);
        WoodFamilyModels.registerWoodBundle(blockStateModelGenerator, RDWoodBlocks.IROHA_MAPLE_BUNDLE);
        WoodFamilyModels.registerWoodBundle(blockStateModelGenerator, RDWoodBlocks.ITAYA_MAPLE_BUNDLE);
        WoodFamilyModels.registerWoodBundle(blockStateModelGenerator, RDWoodBlocks.HAUCHIWA_MAPLE_BUNDLE);
        FumoTypes.getView().forEach(type -> registerSixteenDirectionBlock(blockStateModelGenerator, type.block()));
        registerSixteenDirectionBlock(blockStateModelGenerator, RDBlocks.MARISA_HAT_BLOCK.asBlock());

        blockStateModelGenerator.family(RDBlocks.MAGIC_ICE_BLOCK.asBlock());
        Block cloud = RDBlocks.CLOUD_BLOCK.asBlock();
        Identifier cloudModel = ModelTemplates.CUBE_ALL.create(cloud, TextureMapping.cube(Blocks.POWDER_SNOW),
                blockStateModelGenerator.modelOutput);
        blockStateModelGenerator.blockStateOutput.accept(createSimpleBlock(cloud, plainVariant(cloudModel)));
        blockStateModelGenerator.registerSimpleItemModel(cloud, cloudModel);
        blockStateModelGenerator.family(RDBlocks.CLOUDSTONE.asBlock());
        blockStateModelGenerator.family(RDBlocks.CLOUDSTONE_BRICKS.asBlock());
        blockStateModelGenerator.family(RDBlocks.POINT_BLOCK.asBlock());
        blockStateModelGenerator.family(RDBlocks.POWER_BLOCK.asBlock());
        blockStateModelGenerator.family(RDBlocks.SILVER_ORE.asBlock());
        blockStateModelGenerator.family(RDBlocks.MOON_IRON_ORE.asBlock());
        blockStateModelGenerator.family(RDBlocks.MOON_GOLD_ORE.asBlock());
        blockStateModelGenerator.family(RDBlocks.MOON_DIAMOND_ORE.asBlock());
        blockStateModelGenerator.family(RDBlocks.MOON_QUARTZ_ORE.asBlock());
        blockStateModelGenerator.family(RDBlocks.DREAM_CRYSTAL_ORE.asBlock());
        blockStateModelGenerator.family(RDBlocks.SILVER_BLOCK.asBlock());
//        this.registerChest(blockStateModelGenerator, ModBlocks.SILVER_CHEST_BLOCK.chestBlock(), ModBlocks.SILVER_BLOCK);
        blockStateModelGenerator.family(RDBlocks.DEEPSLATE_SILVER_ORE.asBlock());
        registerOrbOre(blockStateModelGenerator, RDBlocks.ORB_ORE.asBlock());
        registerOrbOre(blockStateModelGenerator, RDBlocks.DEEPSLATE_ORB_ORE.asBlock());
        blockStateModelGenerator.family(RDBlocks.RED_ORB_BLOCK.asBlock());
        blockStateModelGenerator.family(RDBlocks.YELLOW_ORB_BLOCK.asBlock());
        blockStateModelGenerator.family(RDBlocks.BLUE_ORB_BLOCK.asBlock());
        blockStateModelGenerator.family(RDBlocks.GREEN_ORB_BLOCK.asBlock());
        blockStateModelGenerator.family(RDBlocks.PURPLE_ORB_BLOCK.asBlock());

        blockStateModelGenerator.family(RDBlocks.DREAM_BLUE_BLOCK.asBlock());
        blockStateModelGenerator.family(RDBlocks.DREAM_RED_BLOCK.asBlock());
        this.registerRotatable(blockStateModelGenerator, RDBlocks.CASH_BOX_BLOCK.asBlock());
        blockStateModelGenerator.createNonTemplateModelBlock(RDBlocks.ANTI_COLLISION_BARREL.asBlock());
        blockStateModelGenerator.createNonTemplateModelBlock(RDBlocks.WHEEL_CHAIR.asBlock());
        blockStateModelGenerator.createNonTemplateModelBlock(RDBlocks.WOODEN_BOX.chestBlock().asBlock());

        RedstoneBlockStates.createControllerRails(blockStateModelGenerator, RDBlocks.RAIL_CONTROLLER_BLOCK.asBlock());
        RedstoneBlockStates.createSignalRails(blockStateModelGenerator, RDBlocks.SIGNAL_RAIL_BLOCK.asBlock());
        RedstoneBlockStates.createSignalDelayer(blockStateModelGenerator, RDBlocks.SIGNAL_DELAYER_BLOCK.asBlock(), TexturedModel.ORIENTABLE_ONLY_TOP);
        RedstoneBlockStates.createSignalCS(blockStateModelGenerator, RDBlocks.REMOTE_CLIENT.asBlock());
        RedstoneBlockStates.createSignalCS(blockStateModelGenerator, RDBlocks.REMOTE_SERVER.asBlock());
        RedstoneBlockStates.createSignalCS(blockStateModelGenerator, RDBlocks.SPEAKER.asBlock());
        DirtPathSlabModels.generate(blockStateModelGenerator);
        Identifier moistFarmland = Identifier.withDefaultNamespace("block/farmland_moist");
        blockStateModelGenerator.blockStateOutput.accept(MultiVariantGenerator.dispatch(
                RDBlocks.PADDY_FIELD.asBlock(), plainVariant(moistFarmland)));
        blockStateModelGenerator.registerSimpleItemModel(RDBlocks.PADDY_FIELD.asBlock(), moistFarmland);
        for (Block block : List.of(RDBlocks.MYSTIA_BELL.asBlock(), RDBlocks.MENU_BOOK.asBlock())) {
            Identifier base = ModelLocationUtils.getModelLocation(block);
            blockStateModelGenerator.blockStateOutput.accept(MultiVariantGenerator.dispatch(block)
                    .with(PropertyDispatch.initial(BlockStateProperties.HORIZONTAL_FACING, BlockStateProperties.OPEN).generate((facing, open) -> {
                        MultiVariant variant = plainVariant(open ? base.withPath(base.getPath() + "_open") : base);
                        return switch (facing) {
                            case EAST -> variant.with(Y_ROT_90);
                            case SOUTH -> variant.with(Y_ROT_180);
                            case WEST -> variant.with(Y_ROT_270);
                            default -> variant;
                        };
                    })));
            blockStateModelGenerator.registerSimpleItemModel(block, base);
        }

        var recordPlayer = RDBlocks.RECORD_PLAYER.asBlock();
        var recordModel = ReverieDreams.id("block/record_player");
        blockStateModelGenerator.blockStateOutput.accept(MultiVariantGenerator.dispatch(recordPlayer)
                .with(PropertyDispatch.initial(BlockStateProperties.HORIZONTAL_FACING, RecordPlayerBlock.PLAYING).generate((facing, playing) -> {
                    MultiVariant variant = plainVariant(playing ? ReverieDreams.id("block/record_player_on") : recordModel);
                    return switch (facing) {
                        case EAST -> variant.with(Y_ROT_90);
                        case SOUTH -> variant.with(Y_ROT_180);
                        case WEST -> variant.with(Y_ROT_270);
                        default -> variant;
                    };
                })));
        blockStateModelGenerator.registerSimpleItemModel(recordPlayer, ReverieDreams.id("item/decoration/record_player"));

        AuthoredModels.upload(blockStateModelGenerator, ReverieDreams.id("block/lunar_lander"));
        AuthoredModels.upload(blockStateModelGenerator, ReverieDreams.id("item/lunar_lander"));
        DreamBlockModels.generate(blockStateModelGenerator);
        blockStateModelGenerator.blockStateOutput.accept(MultiVariantGenerator.dispatch(RDBlocks.NETHERWORLD_BARRIER.asBlock())
                .with(PropertyDispatch.initial(BlockStateProperties.HORIZONTAL_AXIS)
                        .select(Direction.Axis.X, plainVariant(Identifier.withDefaultNamespace("block/nether_portal_ns")))
                        .select(Direction.Axis.Z, plainVariant(Identifier.withDefaultNamespace("block/nether_portal_ew")))));
        blockStateModelGenerator.registerSimpleItemModel(RDBlocks.NETHERWORLD_BARRIER.asBlock(),
                Identifier.withDefaultNamespace("block/nether_portal_ns"));
        CropModels.generateCropBlockModel(blockStateModelGenerator);
        KitchenBlockModels.generateKitchenBlock(blockStateModelGenerator);
        JapaneseDecorModels.generateJapaneseDecorBlockAsset(blockStateModelGenerator);
        JapaneseExteriorModels.generateJapaneseExteriorBlockAsset(blockStateModelGenerator);
        JapaneseShrineModels.generate(blockStateModelGenerator);
        AuthoredModels.upload(blockStateModelGenerator, ReverieDreams.id("item/kogasa_umbrella"));
        AuthoredModels.upload(blockStateModelGenerator, ReverieDreams.id("item/kogasa_umbrella_open"));
        AuthoredModels.upload(blockStateModelGenerator, ReverieDreams.id("item/kogasa_umbrella_clasp"));
        JapaneseHomeModels.generate(blockStateModelGenerator);
        TenguBlockModels.generate(blockStateModelGenerator);
        JapaneseLivingModels.generate(blockStateModelGenerator);
        WorkshopBlockStates.generate(blockStateModelGenerator);
        SulfurBlockStates.generate(blockStateModelGenerator);
        // Declare these items before vanilla's fallback bypasses the display adapter.
        for (var block : List.of(RDBlocks.CASH_BOX_BLOCK, RDBlocks.CHAIR, RDBlocks.TABLE,
                RDBlocks.TSUKUBAI, RDBlocks.WHEEL_CHAIR)) {
            blockStateModelGenerator.registerSimpleItemModel(block.asBlock(),
                    ModelLocationUtils.getModelLocation(block.asBlock()));
        }
    }

    @Override
    public void generateItemModels(ItemModelGenerators generator) {
        OrdinaryItemModels.generateItemModels(generator, packOutput.getModContainer());
    }

    /**
     * Shoji screens keep the pane connection properties, but the paper panel
     * always fills the block face instead of shrinking to open bars. Each
     * connected side gets a half sheet running from the block edge to the
     * centre, so straight runs join seamlessly and corners form an L. A screen
     * without connections gets one full sheet so it never shows as an empty
     * frame.
     */

    /**
     * Builds a shoji screen condition; a null side is left unconstrained.
     */

    public final void registerChest(BlockModelGenerators blockStateModelGenerator, Block block, Block topBottom) {
        TextureMapping textureMap = new TextureMapping()
                .put(TextureSlot.FRONT, TextureMapping.getBlockTexture(block, "_front"))
                .put(TextureSlot.SIDE, TextureMapping.getBlockTexture(block, "_side"))
                .put(TextureSlot.TOP, TextureMapping.getBlockTexture(topBottom))
                .put(TextureSlot.BOTTOM, TextureMapping.getBlockTexture(topBottom));
        blockStateModelGenerator.createPumpkinVariant(
                block,
                textureMap
        );
    }

    public final void registerRotatable(BlockModelGenerators blockStateModelGenerator, Block block) {
//        Identifier id = BuiltInRegistries.BLOCK.getKey(block);
//        Identifier modelId = Identifier.fromNamespaceAndPath(id.getNamespace(), "block/" + id.getPath());
//
//        Variant modelVariant = new Variant(modelId);
        blockStateModelGenerator
                .blockStateOutput
                .accept(MultiVariantGenerator
                        .dispatch(block, BlockModelGenerators.plainVariant(ModelLocationUtils.getModelLocation(block)))
                        .with(BlockModelGeneratorsAccessor.getRotationHorizontalFacing())
                );
    }

    private static void registerSixteenDirectionBlock(BlockModelGenerators generator, Block block) {
        Identifier model = ModelLocationUtils.getModelLocation(block);
        MultiVariant variant = plainVariant(model);
        generator.blockStateOutput.accept(MultiVariantGenerator.dispatch(block)
                .with(PropertyDispatch.initial(RDBlockStateTemplates.FACING_16).generate(direction -> {
                    float yaw = direction.getYaw();
                    if (yaw >= 315 || yaw < 45) return variant;
                    if (yaw < 135) return variant.with(Y_ROT_90);
                    if (yaw < 225) return variant.with(Y_ROT_180);
                    return variant.with(Y_ROT_270);
                })));
        generator.registerSimpleItemModel(block, model);
    }

    @Override
    public @NonNull String getName() {
        return "Touhou Model Provider";
    }
}
