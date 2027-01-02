package cc.thonly.reverie_dreams.fabric.gametest;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopKind;
import cc.thonly.reverie_dreams.block.entity.KitchenSupplies;
import cc.thonly.reverie_dreams.block.entity.KitchenwareBlockEntity;
import cc.thonly.reverie_dreams.block.entity.WorkshopStorageBlockEntity;
import cc.thonly.reverie_dreams.gui.block.KitchenBlockGui;
import cc.thonly.reverie_dreams.item.IngredientStack;
import cc.thonly.reverie_dreams.recipe.RecipeManager;
import cc.thonly.reverie_dreams.recipe.entry.KitchenRecipe;
import cc.thonly.reverie_dreams.recipe.type.KitchenRecipeType;
import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseSet2Blocks;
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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;

public final class CounterKitchenGameTest {
    private static final BlockPos BASE = new BlockPos(2, 1, 2);

    private static WorkshopStorageBlockEntity counter(GameTestHelper test, BlockPos pos) {
        test.setBlock(pos, RDJapaneseSet2Blocks.get(WorkshopKind.CONNECTED_COUNTER).asBlock());
        return test.getBlockEntity(pos, WorkshopStorageBlockEntity.class);
    }

    private static ServerPlayer cook(GameTestHelper test) {
        var player = test.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(test.absolutePos(BASE.south()).getBottomCenter());
        return player;
    }

    private static int findDish(KitchenBlockGui<?> gui, KitchenRecipe recipe) {
        for (int slot = 0; slot < 27; slot++) {
            var button = gui.getGuiElement(slot);
            if (button != null && button.getItemStack().is(recipe.getOutput().asItem())) return slot;
        }
        return -1;
    }

    @GameTest
    public void placePreviewDisconnectAndCook(GameTestHelper test) {
        var base = counter(test, BASE);
        counter(test, BASE.east());
        var corner = counter(test, BASE.east().north());
        var player = cook(test);
        var pan = new ItemStack(RDKitchenBlocks.FRYING_PAN.asBlock());
        player.setItemInHand(InteractionHand.MAIN_HAND, pan);
        var pos = base.getBlockPos();
        var hit = new BlockHitResult(pos.getCenter().add(0, 0.5, 0), Direction.UP, pos, false);
        player.gameMode.useItemOn(player, test.getLevel(), pan, InteractionHand.MAIN_HAND, hit);
        var kitchen = test.getBlockEntity(BASE.above(), KitchenwareBlockEntity.class);
        test.assertTrue(base.isEmpty() && pan.isEmpty(), "top click placed the pan without depositing it");
        var recipe = RecipeManager.KITCHEN_TYPE.getRecipeById(ReverieDreams.id("giant_tamagoyaki"));
        base.setItem(0, RDIngredientItems.FLOUR.toStack(3));
        base.setItem(1, new ItemStack(Items.DIAMOND, 5));
        corner.setItem(26, new ItemStack(Items.EGG, 2));
        var gui = new KitchenBlockGui<>(kitchen.getBlockState().getBlock(), kitchen, player);
        gui.onTick();
        int slot = findDish(gui, recipe);
        test.assertTrue(slot >= 0 && base.getItem(0).getCount() == 3 && corner.getItem(26).getCount() == 2,
                "turning network previews a dish without moving any items");
        var callback = gui.getGuiElement(slot).getGuiCallback();
        test.setBlock(BASE.east(), Blocks.AIR);
        callback.click(slot, ClickType.MOUSE_LEFT, ContainerInput.PICKUP, gui);
        test.assertTrue(findDish(gui, recipe) < 0 && kitchen.getPreOutput().isEmpty()
                && base.getItem(0).getCount() == 3 && corner.getItem(26).getCount() == 2,
                "stale click cannot borrow diagonally or charge the remaining counter");
        counter(test, BASE.east());
        gui.onTick();
        slot = findDish(gui, recipe);
        test.assertTrue(slot >= 0, "menu recovered on reconnect");
        gui.getGuiElement(slot).getGuiCallback().click(slot, ClickType.MOUSE_LEFT, ContainerInput.PICKUP, gui);
        test.assertTrue(kitchen.getPreOutput().asItem() == recipe.getOutput().asItem()
                && base.getItem(0).getCount() == 1 && corner.isEmpty() && base.getItem(1).getCount() == 5,
                "two eggs and two flour consumed, unrelated stock untouched");
        test.succeed();
    }

    @GameTest
    public void mixedFastBook(GameTestHelper test) {
        var base = counter(test, BASE);
        test.setBlock(BASE.above(), RDKitchenBlocks.SUPER_STEAMER.asBlock());
        var kitchen = test.getBlockEntity(BASE.above(), KitchenwareBlockEntity.class);
        kitchen.setItem(0, RDIngredientItems.GRAPE.toStack(2));
        kitchen.setItem(4, new ItemStack(Items.POTATO, 2));
        base.setItem(0, RDIngredientItems.GRAPE.toStack(3));
        base.setItem(1, new ItemStack(Items.HONEY_BOTTLE, 2));
        base.setItem(2, RDIngredientItems.LEMON.toStack());
        var player = cook(test);
        var book = RDItems.FAST_RECIPE_BOOK.toStack();
        book.set(RDDataComponentTypes.RECIPE_MEMORY.value(), new KitchenRecipe.IdEntry(ReverieDreams.id("burnt_pudding")));
        player.setItemInHand(InteractionHand.MAIN_HAND, book);
        var pos = kitchen.getBlockPos();
        var use = new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(pos.getCenter(), Direction.UP, pos, false));
        book.useOn(use);
        test.assertTrue(kitchen.getPreOutput().isEmpty() && kitchen.getItem(0).getCount() == 2
                && base.getItem(1).getCount() == 2, "missing one lemon consumes nothing");
        base.setItem(3, RDIngredientItems.LEMON.toStack());
        book.useOn(use);
        book.useOn(use);
        int bottles = test.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1)).stream()
                .map(ItemEntity::getItem).filter(stack -> stack.is(Items.GLASS_BOTTLE)).mapToInt(ItemStack::getCount).sum();
        test.assertTrue(!kitchen.getPreOutput().isEmpty() && kitchen.getItem(0).getCount() == 1
                && kitchen.getItem(4).getCount() == 1 && base.getItem(0).getCount() == 3
                && base.getItem(1).getCount() == 1 && base.getItem(2).isEmpty() && base.getItem(3).isEmpty()
                && bottles == 1, "local first, one seasoning, no duplicate batch or bottle");
        test.succeed();
    }

    @GameTest
    public void loopAndAccess(GameTestHelper test) {
        var base = counter(test, BASE);
        var east = counter(test, BASE.east());
        counter(test, BASE.north());
        counter(test, BASE.north().east());
        test.setBlock(BASE.above(), RDKitchenBlocks.COOKING_POT.asBlock());
        var kitchen = test.getBlockEntity(BASE.above(), KitchenwareBlockEntity.class);
        var player = cook(test);
        var special = new ItemStack(Items.EGG);
        special.set(DataComponents.CUSTOM_NAME, Component.literal("reserved"));
        base.setItem(0, special.copy());
        east.setItem(0, new ItemStack(Items.EGG));
        var recipe = new KitchenRecipe(KitchenRecipeType.TypeInstance.COOKING_POT,
                List.of(IngredientStack.of(Items.EGG, 2), IngredientStack.of(special)), IngredientStack.of(Items.APPLE), 1);
        var supplies = new KitchenSupplies(kitchen, player);
        test.assertTrue(supplies.counterCount() == 4 && supplies.preview(recipe).isEmpty(), "loop does not double count");
        base.setItem(1, new ItemStack(Items.EGG));
        player.setGameMode(GameType.SPECTATOR);
        test.assertTrue(new KitchenSupplies(kitchen, player).counterCount() == 0, "spectators cannot read the network");
        player.setGameMode(GameType.SURVIVAL);
        test.assertTrue(kitchen.startCooking(recipe, false).isEmpty(), "no player access for automatic transfers");
        for (int slot = 0; slot < 4; slot++) kitchen.setItem(slot, new ItemStack(Items.POTATO));
        test.assertTrue(kitchen.startCooking(recipe, false, player).isEmpty() && !base.isEmpty() && !east.isEmpty(),
                "two borrowed entries need two free input slots");
        kitchen.clearContent();
        test.assertTrue(!kitchen.startCooking(recipe, false, player).isEmpty() && base.isEmpty() && east.isEmpty(),
                "component-specific egg reserved before taking two ordinary eggs across counters");
        test.succeed();
    }
}
