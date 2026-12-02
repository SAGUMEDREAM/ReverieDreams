package cc.thonly.reverie_dreams.fabric.gametest;

import cc.thonly.reverie_dreams.data.danmaku.DanmakuType.ColorDanmakuTypeItemStackTemplate;
import cc.thonly.reverie_dreams.registry.BuiltInBiRegistryProviders;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import cc.thonly.reverie_dreams.registry.content.ItemColor;
import cc.thonly.reverie_dreams.registry.content.danmaku.DanmakuTypes;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDWoolBlocks;
import cc.thonly.reverie_dreams.registry.delegate.BlockDelegate;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.Holder;

public final class ItemColorGameTest {
    @GameTest
    public void coloredBlocksKeepDeferredHolderReferences(GameTestHelper helper) {
        for (var family : RDWoolBlocks.FAMILIES) {
            var color = ItemColor.fromDyeColor(family.color());
            var view = color.view(BlockDelegate.class);
            assertBlock(helper, view.get(RDBlocks.ZABUTON_COLOR_KEY),
                    RDBlocks.ZABUTONS.get(family.color()), "reverie_dreams:" + family.color().getName() + "_zabuton");
            assertBlock(helper, view.get(RDWoolBlocks.WOOL_COLOR_KEY),
                    family.wool().builtInRegistryHolder(), "minecraft:" + family.color().getName() + "_wool");
            assertBlock(helper, view.get(RDWoolBlocks.SLAB_COLOR_KEY),
                    family.slab(), "reverie_dreams:" + family.color().getName() + "_wool_slab");
            assertBlock(helper, view.get(RDWoolBlocks.STAIRS_COLOR_KEY),
                    family.stairs(), "reverie_dreams:" + family.color().getName() + "_wool_stairs");
            helper.assertTrue(view.get(RDBlocks.ZABUTON_COLOR_KEY) == RDBlocks.ZABUTONS.get(family.color()),
                    "zabuton view preserves original Architectury delegate");
            helper.assertTrue(view.get(RDWoolBlocks.SLAB_COLOR_KEY) == family.slab()
                    && view.get(RDWoolBlocks.STAIRS_COLOR_KEY) == family.stairs(), "wool view preserves delegates");
            helper.assertTrue(BuiltInBiRegistryProviders.ITEM_COLOR.getKey(color).equals(color.dyeItem()),
                    "block holder registration preserves color identity");
        }
        helper.succeed();
    }

    private static void assertBlock(GameTestHelper helper, Holder<Block> actual, Holder<Block> expected, String id) {
        helper.assertTrue(actual != null && actual.isBound(), "bound holder for " + id);
        helper.assertTrue(actual.unwrapKey().orElseThrow().identifier().equals(Identifier.parse(id)), "registry key for " + id);
        helper.assertTrue(actual.value() == expected.value(), "registry value for " + id);
    }

    @GameTest
    public void everyDanmakuKeepsItsTypeAndColor(GameTestHelper helper) {
        for (var type : BuiltInRegistryProviders.DANMAKU_TYPE.values()) {
            var pairs = type.getColorPairs().get();
            helper.assertTrue(pairs.size() == 16, "all dye variants exist for " + type.getId());
            for (var pair : pairs) {
                var color = BuiltInBiRegistryProviders.ITEM_COLOR.get(pair.getA().builtInRegistryHolder());
                var template = DanmakuTypes.withColor(type, color);
                helper.assertTrue(template == pair.getB(), "enumeration and direct lookup share template");
                helper.assertTrue(template == type.getColoredTemplate(color), "lookup reuses keyed template");
                helper.assertTrue(color.view(ColorDanmakuTypeItemStackTemplate.class).get(type.getId()).template() == template,
                        "view indexes template by actual danmaku id");
                var stack = template.create();
                helper.assertTrue(stack.is(type.getItemHolder().asItem()), "correct item for " + type.getId());
                helper.assertTrue(stack.get(DataComponents.DYED_COLOR).rgb() == color.color().intValue(), "correct RGB");
                stack.setCount(0);
                helper.assertTrue(!template.create().isEmpty(), "created stacks do not consume cached template");
                helper.assertTrue(BuiltInBiRegistryProviders.ITEM_COLOR.getKey(color).equals(color.dyeItem()),
                        "reverse lookup survives template registration");
            }
        }
        helper.assertTrue(DanmakuTypes.withColor(DanmakuTypes.RICE, ItemColor.RED)
                != DanmakuTypes.withColor(DanmakuTypes.STAR, ItemColor.RED), "same color keeps distinct danmaku templates");
        helper.succeed();
    }
}
