package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.block.bundle.DecorativeBlockBundle;
import cc.thonly.reverie_dreams.block.bundle.WoodBundle;
import cc.thonly.reverie_dreams.block.base.FruitLeavesBlock;
import cc.thonly.reverie_dreams.mixin.accessor.BlockModelGeneratorsAccessor;
import cc.thonly.reverie_dreams.registry.content.block.RDWoodBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDWoolBlocks;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TexturedModel;
import net.minecraft.core.Direction.Axis;
import net.minecraft.data.BlockFamily;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import static net.minecraft.client.data.models.BlockModelGenerators.X_ROT_90;
import static net.minecraft.client.data.models.BlockModelGenerators.Y_ROT_90;
import static net.minecraft.client.data.models.BlockModelGenerators.plainVariant;

final class WoodFamilyModels {
    private WoodFamilyModels() {}

    static void registerWoodBundle(BlockModelGenerators generator, WoodBundle bundle) {

        // ===== LOG / WOOD =====
        generator.woodProvider(bundle.log().asBlock())
                .logWithHorizontal(bundle.log().asBlock())
                .wood(bundle.wood().asBlock());

        generator.woodProvider(bundle.strippedLog().asBlock())
                .logWithHorizontal(bundle.strippedLog().asBlock())
                .wood(bundle.strippedWood().asBlock());

        // ===== LEAVES =====
        generator.createTintedLeaves(bundle.leaves().asBlock(), TexturedModel.LEAVES, bundle.leafTintColor());

        // ===== 落叶层 =====
        if (bundle.leafLitter() != null) {
            ((BlockModelGeneratorsAccessor) (Object) generator).callCreateLeafLitter(bundle.leafLitter().asBlock());
        }

        // ===== SAPLING =====
        generator.createCrossBlockWithDefaultItem(
                bundle.sapling().asBlock(),
                BlockModelGenerators.PlantType.NOT_TINTED
        );

        // ===== 木板家族（核心）=====
        BlockFamily family = new BlockFamily.Builder(bundle.planks().asBlock())
                .stairs(bundle.stairs().asBlock())
                .slab(bundle.slab().asBlock())
                .fence(bundle.fence().asBlock())
                .fenceGate(bundle.fenceGate().asBlock())
                .button(bundle.button().asBlock())
                .pressurePlate(bundle.pressurePlate().asBlock())
                .door(bundle.door().asBlock())
                .trapdoor(bundle.trapdoor().asBlock())
                .getFamily();

        generator.family(bundle.planks().asBlock()).generateFor(family);
    }

    static void registerDecorativeBlockCreator(BlockModelGenerators blockStateModelGenerator, DecorativeBlockBundle creator) {
        blockStateModelGenerator.family(creator.block().asBlock()).stairs(creator.stair().asBlock()).slab(creator.slab().asBlock()).wall(creator.wall().asBlock());
    }

    static void registerFamily(BlockModelGenerators generator, BlockFamily family) {
        TexturedModel texturedModel = TexturedModel.CUBE.get(family.getBaseBlock());
        generator.new BlockFamilyProvider(texturedModel.getMapping()).fullBlock(family.getBaseBlock(), texturedModel.getTemplate()).generateFor(family);
    }

    static void registerWoolFamilies(BlockModelGenerators generator) {
        for (RDWoolBlocks.Family wool : RDWoolBlocks.FAMILIES) {
            TextureMapping texture = TextureMapping.cube(wool.wool());
            generator.new BlockFamilyProvider(texture).stairs(wool.stairs().asBlock());

            Block slab = wool.slab().asBlock();
            Identifier bottom = ModelTemplates.SLAB_BOTTOM.create(slab, texture, generator.modelOutput);
            Identifier top = ModelTemplates.SLAB_TOP.create(slab, texture, generator.modelOutput);
            generator.blockStateOutput.accept(MultiVariantGenerator.dispatch(slab)
                    .with(PropertyDispatch.initial(SlabBlock.TYPE).generate(type -> switch (type) {
                        case BOTTOM -> plainVariant(bottom);
                        case TOP -> plainVariant(top);
                        case DOUBLE -> plainVariant(ModelLocationUtils.getModelLocation(wool.wool()));
                    })));
            generator.registerSimpleItemModel(slab, bottom);
        }
    }

    static void registerFruitLeaves(BlockModelGenerators generator, Block block, Block rawBlock) {
        Identifier model = ModelTemplates.CUBE_ALL.create(block, TextureMapping.cube(block), generator.modelOutput);
        MultiVariant ripe = plainVariant(model);
        MultiVariant raw = plainVariant(ModelLocationUtils.getModelLocation(rawBlock));
        generator.blockStateOutput.accept(MultiVariantGenerator.dispatch(block).with(PropertyDispatch.initial(
                        FruitLeavesBlock.AGE_PROPERTY, LeavesBlock.DISTANCE, LeavesBlock.PERSISTENT, LeavesBlock.WATERLOGGED)
                .generate((age, distance, persistent, waterlogged) -> age == FruitLeavesBlock.MAX_AGE ? ripe : raw)));
        generator.registerSimpleItemModel(block, model);
    }

    static void registerBlessedSpiritualLog(BlockModelGenerators generator) {
        Block block = RDWoodBlocks.BLESSED_SPIRITUAL_LOG.asBlock();
        Identifier model = ModelLocationUtils.getModelLocation(block);
        MultiVariant variant = plainVariant(model);
        generator.blockStateOutput.accept(MultiVariantGenerator.dispatch(block)
                .with(PropertyDispatch.initial(BlockStateProperties.AXIS)
                        .select(Axis.X, variant.with(X_ROT_90).with(Y_ROT_90))
                        .select(Axis.Y, variant)
                        .select(Axis.Z, variant.with(X_ROT_90))));
        generator.registerSimpleItemModel(block, model);
    }
}
