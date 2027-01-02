package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.block.nature.LargeBambooBlock;
import cc.thonly.reverie_dreams.block.nature.LargeBambooShootBlock;
import cc.thonly.reverie_dreams.registry.content.block.RDBambooBlocks;
import cc.thonly.reverie_dreams.registry.content.item.RDIngredientItems;
import net.minecraft.advancements.criterion.StatePropertiesPredicate;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.MultiPartGenerator;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BambooLeaves;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.AlternativesEntry;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.ExplosionCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import static net.minecraft.client.data.models.BlockModelGenerators.condition;
import static net.minecraft.client.data.models.BlockModelGenerators.plainVariant;

/** The authored large_bamboo models own the geometry, UVs and default item appearance. */
final class LargeBambooData {
    // Blockbench exports the stalk and node sides under the same numeric texture slot.
    private static final TextureSlot CULM = TextureSlot.create("0");

    private static MultiVariant stemVariants(BlockModelGenerators generator, BambooLeaves leaves) {
        var parent = ReverieDreams.id("block/large_bamboo/" + leaves.getSerializedName());
        var template = new ModelTemplate(Optional.of(parent), Optional.empty(), CULM, TextureSlot.PARTICLE);
        var variants = WeightedList.<Variant>builder();
        variants.add(new Variant(parent), 1);
        for (String suffix : List.of("_2", "_3")) {
            var culm = new Material(ReverieDreams.id("block/large_bamboo/culm" + suffix));
            var textures = new TextureMapping().put(CULM, culm).put(TextureSlot.PARTICLE, culm);
            var model = template.create(parent.withSuffix(suffix), textures, generator.modelOutput);
            variants.add(new Variant(model), 1);
        }
        return new MultiVariant(variants.build());
    }

    static void models(BlockModelGenerators generator){
        var stem=MultiPartGenerator.multiPart(RDBambooBlocks.LARGE_BAMBOO.asBlock());
        for (var leaves : BambooLeaves.values()) {
            stem.with(condition().term(LargeBambooBlock.LEAVES, leaves), stemVariants(generator, leaves));
        }
        generator.blockStateOutput.accept(stem);
        var shoot=MultiPartGenerator.multiPart(RDBambooBlocks.LARGE_BAMBOO_SHOOT.asBlock());
        for(int age=0;age<=2;age++)shoot.with(condition().term(LargeBambooShootBlock.AGE,age),plainVariant(ReverieDreams.id("block/large_bamboo/shoot_"+age)));
        generator.blockStateOutput.accept(shoot);
        generator.registerSimpleItemModel(RDBambooBlocks.LARGE_BAMBOO.asBlock(),ReverieDreams.id("block/large_bamboo/large"));
        generator.registerSimpleItemModel(RDBambooBlocks.LARGE_BAMBOO_SHOOT.asBlock(),ReverieDreams.id("block/large_bamboo/shoot_2"));
    }

    static void loot(BiConsumer<Block,LootTable.Builder> output){
        output.accept(RDBambooBlocks.LARGE_BAMBOO.asBlock(),LootTable.lootTable().withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1))
                .when(ExplosionCondition.survivesExplosion()).add(LootItem.lootTableItem(RDBambooBlocks.LARGE_BAMBOO))));
        output.accept(RDBambooBlocks.LARGE_BAMBOO_SHOOT.asBlock(),LootTable.lootTable().withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1))
                .when(ExplosionCondition.survivesExplosion()).add(AlternativesEntry.alternatives(
                        LootItem.lootTableItem(RDIngredientItems.BAMBOO_SHOOTS).when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(RDBambooBlocks.LARGE_BAMBOO_SHOOT.asBlock())
                                .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(LargeBambooShootBlock.AGE,2)))
                                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1,2))),
                        LootItem.lootTableItem(RDBambooBlocks.LARGE_BAMBOO_SHOOT)))));
    }
    private LargeBambooData(){}
}
