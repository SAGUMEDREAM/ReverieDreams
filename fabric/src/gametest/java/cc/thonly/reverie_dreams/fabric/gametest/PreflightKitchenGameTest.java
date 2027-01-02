package cc.thonly.reverie_dreams.fabric.gametest;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.block.entity.BrewingBarrelBlockEntity;
import cc.thonly.reverie_dreams.block.entity.CupboardBlockEntity;
import cc.thonly.reverie_dreams.block.entity.KitchenwareBlockEntity;
import cc.thonly.reverie_dreams.gui.block.CupboardGui;
import cc.thonly.reverie_dreams.item.IngredientStack;
import cc.thonly.reverie_dreams.recipe.RecipeManager;
import cc.thonly.reverie_dreams.recipe.entry.KitchenRecipe;
import cc.thonly.reverie_dreams.recipe.type.KitchenRecipeType;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDKitchenBlocks;
import cc.thonly.reverie_dreams.registry.content.component.RDDataComponentTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDIngredientItems;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import eu.pb4.sgui.api.ClickType;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayList;
import java.util.List;

import static cc.thonly.reverie_dreams.block.entity.KitchenwareBlockEntity.OUTPUT_SLOT;

public final class PreflightKitchenGameTest {
    private static final BlockPos POS = new BlockPos(2, 1, 2);

    private static KitchenwareBlockEntity kitchen(GameTestHelper test, Block block) {
        test.setBlock(POS.below(), Blocks.STONE);
        test.setBlock(POS, block);
        return test.getBlockEntity(POS, KitchenwareBlockEntity.class);
    }

    private static int dropped(GameTestHelper test, Item item) {
        var area = new AABB(test.absolutePos(POS)).inflate(1);
        return test.getLevel().getEntitiesOfClass(ItemEntity.class, area).stream()
                .map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    @GameTest
    public void outputConservation(GameTestHelper test) {
        var kitchen = kitchen(test, RDKitchenBlocks.FRYING_PAN.asBlock());
        for (var face : Direction.values()) {
            var offered = new ItemStack(Items.DIAMOND, 7);
            var remaining = HopperBlockEntity.addItem(null, kitchen, offered, face);
            test.assertTrue(remaining.getCount() == 7 && kitchen.isEmpty(), "hopper insert rejected on " + face);
        }
        test.assertTrue(!kitchen.canPlaceItem(OUTPUT_SLOT, new ItemStack(Items.DIAMOND)), "direct insert rejected");
        kitchen.setItem(OUTPUT_SLOT, new ItemStack(Items.DIAMOND, 7));
        kitchen.setOutput(new ItemStack(Items.APPLE, 2), 0.0);
        kitchen.handleOutput();
        kitchen.handleOutput();
        test.assertTrue(dropped(test, Items.DIAMOND) == 7 && kitchen.getItem(OUTPUT_SLOT).getCount() == 2,
                "return old output once and deliver the whole batch");
        kitchen.setOutput(new ItemStack(Items.APPLE, 62), 0.0);
        kitchen.handleOutput();
        test.assertTrue(kitchen.getItem(OUTPUT_SLOT).getCount() == 64 && dropped(test, Items.APPLE) == 0,
                "compatible batch fills the stack");
        kitchen.setOutput(new ItemStack(Items.APPLE), 0.0);
        kitchen.handleOutput();
        test.assertTrue(kitchen.getItem(OUTPUT_SLOT).getCount() == 1 && dropped(test, Items.APPLE) == 64,
                "full output does not swallow the next batch");
        var named = new ItemStack(Items.APPLE);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("separate batch"));
        kitchen.setOutput(named, 0.0);
        kitchen.handleOutput();
        test.assertTrue(ItemStack.matches(named, kitchen.getItem(OUTPUT_SLOT)) && dropped(test, Items.APPLE) == 65,
                "distinct components are not merged");
        test.assertTrue(kitchen.canTakeItemThroughFace(OUTPUT_SLOT, named, Direction.DOWN)
                && !kitchen.canTakeItemThroughFace(0, named, Direction.DOWN), "bottom extraction only sees finished food");
        test.succeed();
    }

    @GameTest
    public void breakKitchenOnce(GameTestHelper test) {
        var kitchen = kitchen(test, RDKitchenBlocks.COOKING_POT.asBlock());
        var player = test.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        var pos = kitchen.getBlockPos();
        player.setPos(pos.south().getBottomCenter());
        kitchen.setItem(0, new ItemStack(Items.POTATO, 7));
        kitchen.setItem(OUTPUT_SLOT, new ItemStack(Items.APPLE, 3));
        test.assertTrue(player.gameMode.destroyBlock(pos) && test.getLevel().getBlockState(pos).isAir(),
                "survival player broke the kitchen");
        test.assertTrue(dropped(test, Items.POTATO) == 7 && dropped(test, Items.APPLE) == 3,
                "vanilla container removal releases ingredients and finished food once");
        test.succeed();
    }

    @GameTest
    public void repeatedIngredients(GameTestHelper test) {
        for (String name : List.of("burnt_pudding", "depressed_cheese_sticks", "giant_tamagoyaki",
                "hell_thrill_warning", "longyin_peach", "refreshing_pudding", "screaming_oden", "skinny_horse_dumpling")) {
            var recipe = RecipeManager.KITCHEN_TYPE.getRecipeById(ReverieDreams.id(name));
            test.assertTrue(recipe != null, "registered recipe " + name);
            var inputs = new ArrayList<>(recipe.getIngredients());
            var type = KitchenRecipeType.getInstance();
            test.assertTrue(type.isMatches(recipe, inputs), "full recipe matches " + name);
            for (int slot = 0; slot < inputs.size(); slot++) {
                var removed = inputs.set(slot, IngredientStack.empty());
                test.assertTrue(!type.isMatches(recipe, inputs), "missing ingredient refused " + name + " slot " + slot);
                inputs.set(slot, removed);
            }
        }
        var kitchen = kitchen(test, RDKitchenBlocks.FRYING_PAN.asBlock());
        var recipe = RecipeManager.KITCHEN_TYPE.getRecipeById(ReverieDreams.id("giant_tamagoyaki"));
        kitchen.setItem(0, RDIngredientItems.FLOUR.toStack(2));
        kitchen.setItem(1, new ItemStack(Items.EGG, 2));
        test.assertTrue(kitchen.startCooking(recipe, false).isEmpty() && kitchen.getItem(0).getCount() == 2
                && kitchen.getItem(1).getCount() == 2, "one stack cannot be reused for duplicate slots");
        kitchen.setItem(2, new ItemStack(Items.EGG));
        kitchen.setItem(3, RDIngredientItems.FLOUR.toStack());
        kitchen.setItem(4, new ItemStack(Items.POTATO, 3));
        test.assertTrue(!kitchen.startCooking(recipe, false).isEmpty() && kitchen.getItem(0).getCount() == 1
                && kitchen.getItem(1).getCount() == 1 && kitchen.getItem(2).isEmpty() && kitchen.getItem(3).isEmpty()
                && kitchen.getItem(4).getCount() == 2, "distinct requirements and extra seasoning are each consumed once");
        var counted = new KitchenRecipe(KitchenRecipeType.TypeInstance.FRYING_PAN,
                List.of(IngredientStack.of(Items.EGG), IngredientStack.of(Items.EGG, 2)), IngredientStack.of(Items.APPLE), 1);
        var costs = KitchenRecipeType.ingredientCosts(counted,
                List.of(IngredientStack.of(Items.EGG, 2), IngredientStack.of(Items.EGG))).orElseThrow();
        test.assertTrue(costs[0] == 2 && costs[1] == 1, "reserve the larger stack for a counted requirement");
        test.succeed();
    }

    @GameTest
    public void fastBookRemainder(GameTestHelper test) {
        var kitchen = kitchen(test, RDKitchenBlocks.STEAMER.asBlock());
        var player = test.makeMockServerPlayerInLevel();
        var book = RDItems.FAST_RECIPE_BOOK.toStack();
        book.set(RDDataComponentTypes.RECIPE_MEMORY.value(), new KitchenRecipe.IdEntry(ReverieDreams.id("burnt_pudding")));
        player.setItemInHand(InteractionHand.MAIN_HAND, book);
        var pos = kitchen.getBlockPos();
        var context = new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(pos.getCenter(), Direction.UP, pos, false));
        kitchen.setItem(0, RDIngredientItems.GRAPE.toStack(2));
        kitchen.setItem(1, new ItemStack(Items.HONEY_BOTTLE, 2));
        kitchen.setItem(2, RDIngredientItems.LEMON.toStack(2));
        kitchen.setItem(OUTPUT_SLOT, new ItemStack(Items.APPLE, 3));
        book.useOn(context);
        test.assertTrue(kitchen.getPreOutput().isEmpty() && dropped(test, Items.GLASS_BOTTLE) == 0
                && kitchen.getItem(1).getCount() == 2, "missing lemon consumes and returns nothing");
        kitchen.setItem(3, RDIngredientItems.LEMON.toStack(2));
        book.useOn(context);
        test.assertTrue(!kitchen.getPreOutput().isEmpty() && kitchen.getItem(OUTPUT_SLOT).getCount() == 3
                && kitchen.getItem(1).getCount() == 1 && dropped(test, Items.GLASS_BOTTLE) == 1,
                "fast book returns one bottle without clearing old food");
        kitchen.setTickLeft(1.0);
        book.useOn(context);
        test.assertTrue(kitchen.getItem(1).getCount() == 1 && dropped(test, Items.GLASS_BOTTLE) == 1,
                "last tick of a pending dish cannot be overwritten");
        test.succeed();
    }

    @GameTest
    public void barrelVessels(GameTestHelper test) {
        test.setBlock(POS, RDBlocks.BREWING_BARREL.asBlock());
        var barrel = test.getBlockEntity(POS, BrewingBarrelBlockEntity.class);
        var inventory = barrel.getInventory();
        inventory.setItem(0, new ItemStack(Items.SUGAR));
        inventory.setItem(1, new ItemStack(Items.MILK_BUCKET));
        inventory.setItem(2, new ItemStack(Items.HONEY_BOTTLE));
        test.assertTrue(!barrel.startMatchesBrewing(3) && inventory.getItem(1).is(Items.MILK_BUCKET)
                && dropped(test, Items.BUCKET) == 0, "strict automation refuses a partial match without paying out");
        test.assertTrue(barrel.startMatchesBrewing() && inventory.isEmpty(), "player extras remain valid");
        test.assertTrue(!barrel.startMatchesBrewing() && dropped(test, Items.BUCKET) == 1
                && dropped(test, Items.GLASS_BOTTLE) == 1, "each vessel returned exactly once");
        test.succeed();
    }

    @GameTest
    public void fullCupboard(GameTestHelper test) {
        test.setBlock(POS, RDBlocks.CUPBOARD.asBlock());
        var cupboard = test.getBlockEntity(POS, CupboardBlockEntity.class);
        var storage = cupboard.getInventory();
        var player = test.makeMockServerPlayerInLevel();
        var gui = new CupboardGui(player, cupboard.getBlockState(), test.getLevel(), cupboard.getBlockPos());
        for (int slot = 0; slot < storage.getContainerSize(); slot++) {
            var stack = new ItemStack(Items.POTATO);
            stack.set(DataComponents.CUSTOM_NAME, Component.literal("variety " + slot));
            storage.setItem(slot, stack);
        }
        var eggs = new ItemStack(Items.EGG, 8);
        test.assertTrue(gui.canInsertItem(eggs), "egg is an accepted ingredient");
        player.containerMenu.setCarried(eggs);
        gui.onTick();
        gui.click(0, ClickType.MOUSE_LEFT, ContainerInput.PICKUP);
        test.assertTrue(player.containerMenu.getCarried().getCount() == 8 && storage.getCount(eggs) == 0,
                "37th variant stays on the cursor");
        storage.removeItem(0, 1);
        gui.click(0, ClickType.MOUSE_RIGHT, ContainerInput.PICKUP);
        test.assertTrue(player.containerMenu.getCarried().getCount() == 7 && storage.getItemCount(0) == 1,
                "right click deposits one in the free slot");
        gui.click(0, ClickType.MOUSE_LEFT, ContainerInput.PICKUP);
        test.assertTrue(player.containerMenu.getCarried().isEmpty() && storage.getItemCount(0) == 8,
                "a matching stack can still merge when all slots are occupied");
        storage.setItem(0, new ItemStack(Items.EGG), 40);
        gui.click(0, ClickType.MOUSE_MIDDLE, ContainerInput.CLONE);
        test.assertTrue(player.containerMenu.getCarried().getCount() == 16 && storage.getItemCount(0) == 24,
                "a partial withdrawal debits only the stack received");
        test.setBlock(POS, Blocks.AIR);
        test.setBlock(POS, RDBlocks.CUPBOARD.asBlock());
        gui.click(0, ClickType.MOUSE_LEFT, ContainerInput.PICKUP);
        test.assertTrue(player.containerMenu.getCarried().getCount() == 16 && storage.getItemCount(0) == 24,
                "replacing the cupboard invalidates the old window before the next tick");
        test.succeed();
    }
}
