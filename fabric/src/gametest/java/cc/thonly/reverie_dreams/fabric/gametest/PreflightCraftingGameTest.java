package cc.thonly.reverie_dreams.fabric.gametest;

import cc.thonly.reverie_dreams.registry.content.RDEnchantments;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseHomeBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDWoodBlocks;
import cc.thonly.reverie_dreams.registry.content.item.RDIngredientItems;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;

import java.util.Arrays;
import java.util.List;

public final class PreflightCraftingGameTest {
    @GameTest
    public void distinctPatterns(GameTestHelper test) {
        var w = Items.WHEAT;
        var b = Items.BRICK;
        var s = Items.STONE;
        var air = Items.AIR;
        craft(test, RDIngredientItems.FLOUR, 1, 2, w, w, w, w);
        craft(test, RDBlocks.TATAMI, 2, 3, w, w, w, air, w, air);
        craft(test, RDBlocks.TATAMI_CORNER, 1, 3, w, air, air, w, w, w);
        craft(test, Items.BRICKS, 1, 2, b, b, b, b);
        craft(test, RDBlocks.KAWARA_TILES, 4, 3, b, b, air, air, b, b);
        craft(test, Items.STONE_PRESSURE_PLATE, 1, 2, s, s);
        craft(test, RDBlocks.STEPPING_STONE, 4, 2, s, air, air, s);
        var p = RDWoodBlocks.IROHA_MAPLE_BUNDLE.planks();
        craft(test, RDJapaneseHomeBlocks.SHOJI_DOOR, 3, 2, p, p, Items.PAPER, Items.PAPER, p, p);
        craft(test, RDBlocks.FUSUMA_DOOR, 1, 2, p, Items.PAPER, p, Items.PAPER, p, p);
        var white = Items.WHITE_WOOL;
        craft(test, RDBlocks.ZABUTON, 2, 3, white, white, white, white, white, white, white, Items.STRING, white);
        textiles(test, DyeColor.WHITE, white, RDBlocks.NOREN_WHITE);
        textiles(test, DyeColor.BLACK, Items.BLACK_WOOL, RDBlocks.NOREN_BLACK);
        textiles(test, DyeColor.BLUE, Items.BLUE_WOOL, RDBlocks.NOREN_INDIGO);
        textiles(test, DyeColor.BROWN, Items.BROWN_WOOL, RDBlocks.NOREN_BROWN);
        textiles(test, DyeColor.RED, Items.RED_WOOL, RDBlocks.NOREN_RED);
        textiles(test, DyeColor.GREEN, Items.GREEN_WOOL, RDBlocks.NOREN_GREEN);
        test.succeed();
    }

    private static void textiles(GameTestHelper test, DyeColor color, ItemLike w, ItemLike noren) {
        craft(test, RDBlocks.ZABUTONS.get(color), 2, 3, w, w, w, w, Items.STRING, w, w, w, w);
        craft(test, noren, 2, 3, w, Items.STRING, w, w, w, w, w, w, w);
    }

    @GameTest
    public void woodAndEnchantedPeach(GameTestHelper test) {
        for (var set : List.of(RDWoodBlocks.SPIRITUAL_BUNDLE, RDWoodBlocks.LEMON_BUNDLE, RDWoodBlocks.PEACH_BUNDLE,
                RDWoodBlocks.GINKGO_BUNDLE, RDWoodBlocks.IROHA_MAPLE_BUNDLE,
                RDWoodBlocks.ITAYA_MAPLE_BUNDLE, RDWoodBlocks.HAUCHIWA_MAPLE_BUNDLE)) {
            var log = set.log();
            var stripped = set.strippedLog();
            craft(test, set.wood(), 3, 2, log, log, log, log);
            craft(test, set.strippedWood(), 3, 2, stripped, stripped, stripped, stripped);
        }
        var g = Items.GOLD_NUGGET;
        var peach = RDIngredientItems.PEACH;
        var result = craft(test, peach, 1, 3, g, g, g, g, peach, g, g, g, g);
        var powerful = test.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(RDEnchantments.POWERFUL);
        test.assertTrue(result.getEnchantments().getLevel(powerful) == 1, "Gold nuggets should add Powerful I");
        test.assertTrue(craft(test, peach, 1, 1, RDItems.CELESTIAL_PEACH).getEnchantments().isEmpty(),
                "An ordinary peach should remain unenchanted");
        test.succeed();
    }

    private static ItemStack craft(GameTestHelper test, ItemLike expected, int count, int width, ItemLike... slots) {
        var level = test.getLevel();
        var recipes = level.getServer().getRecipeManager();
        var input = CraftingInput.of(width, slots.length / width, Arrays.stream(slots)
                .map(item -> item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item)).toList());
        var matches = recipes.getRecipes().stream()
                .filter(holder -> holder.value() instanceof CraftingRecipe recipe && recipe.matches(input, level))
                .map(holder -> holder.id().identifier()).toList();
        test.assertTrue(matches.size() == 1, "Expected one recipe for " + expected + ", found " + matches);
        var result = recipes.getRecipeFor(RecipeType.CRAFTING, input, level).orElseThrow().value().assemble(input);
        test.assertTrue(result.is(expected.asItem()) && result.getCount() == count,
                "Expected " + count + " of " + expected + ", got " + result);
        return result;
    }

    @GameTest
    public void dreamOreSilkTouch(GameTestHelper test) {
        var level = test.getLevel();
        var pos = test.absolutePos(new BlockPos(1, 1, 1));
        var ore = RDBlocks.DREAM_CRYSTAL_ORE.asBlock().defaultBlockState();
        var pick = new ItemStack(Items.DIAMOND_PICKAXE);
        var normal = Block.getDrops(ore, level, pos, null, null, pick);
        test.assertTrue(normal.size() >= 1 && normal.size() <= 3 && normal.stream().allMatch(stack ->
                stack.is(RDItems.DREAM_CRYSTAL_FRAGMENT.asItem()) && stack.getCount() == 1), "Unexpected fragments " + normal);
        pick.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
        for (int i = 0; i < 16; i++) {
            var drops = Block.getDrops(ore, level, pos, null, null, pick);
            test.assertTrue(drops.size() == 1 && drops.getFirst().is(ore.getBlock().asItem())
                    && drops.getFirst().getCount() == 1, "Silk Touch should only drop one ore, got " + drops);
        }
        test.succeed();
    }
}
