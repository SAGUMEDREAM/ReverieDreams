package cc.thonly.reverie_dreams.fabric.gametest;

import cc.thonly.reverie_dreams.block.entity.StrengthenTableBlockEntity;
import cc.thonly.reverie_dreams.component.tooltip.InitTooltips;
import cc.thonly.reverie_dreams.gui.block.StrengthTableGui;
import cc.thonly.reverie_dreams.gui.recipe.display.StrengthTableDisplayView;
import cc.thonly.reverie_dreams.networking.payload.RecipeManagerSyncPacket;
import cc.thonly.reverie_dreams.recipe.BaseRecipeType;
import cc.thonly.reverie_dreams.recipe.RecipeManager;
import cc.thonly.reverie_dreams.recipe.entry.StrengthTableRecipe;
import cc.thonly.reverie_dreams.recipe.type.StrengthTableRecipeType;
import cc.thonly.reverie_dreams.recipe.type.StrengthTableRecipeType.Fee;
import cc.thonly.reverie_dreams.recipe.view.RecipeKeyEntry;
import cc.thonly.reverie_dreams.recipe.view.StrengthTableExamples;
import cc.thonly.reverie_dreams.recipe.view.StrengthTablePreview;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.component.RDDataComponentTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import eu.pb4.sgui.api.ClickType;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

import java.util.ArrayList;
import java.util.EnumSet;

public final class StrengthViewGameTest {
    @GameTest
    public void catalog(GameTestHelper test) {
        var type = (StrengthTableRecipeType) RecipeManager.STRENGTH_TABLE;
        var rebuilt = StrengthTableExamples.create(type);
        var registered = type.getRegistryView();
        test.assertTrue(registered.keySet().containsAll(rebuilt.keySet()), "Missing registered examples " + registered.size() + "/" + rebuilt.size());
        var fees = EnumSet.noneOf(Fee.class);
        for (var recipe : StrengthTableRecipe.createRecipeList()) {
            if (!rebuilt.containsKey(recipe.getId())) continue;
            var operation = type.evaluateUpgrade(recipe.getMainItem(), recipe.getOffItem());
            fees.add(operation.fee());
            var display = StrengthTablePreview.of(recipe, true);
            test.assertTrue(ItemStack.matches(operation.output().build(), recipe.getOutput().build()), "Output " + recipe.getId());
            test.assertTrue(display.costIcon().getCount() == operation.fee().cost(false)
                    && display.costIcon().has(DataComponents.LORE), "Cost " + recipe.getId());
            test.assertTrue(ItemStack.matches(operation.returned(), display.returned()), "Returns " + recipe.getId());
        }
        test.assertTrue(fees.equals(EnumSet.complementOf(EnumSet.of(Fee.NONE))), "Incomplete operations " + fees);
        var packets = RecipeManagerSyncPacket.split(type.getId(), BaseRecipeType.writeForTag(type));
        var assembler = new RecipeManagerSyncPacket.Assembler();
        CompoundTag snapshot = null;
        for (var packet : packets) {
            test.assertTrue(snapshot == null, "Incomplete batch was published");
            var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), test.getLevel().registryAccess());
            try {
                RecipeManagerSyncPacket.CODEC.encode(buffer, packet);
                snapshot = assembler.accept(RecipeManagerSyncPacket.CODEC.decode(buffer));
            } finally {
                buffer.release();
            }
        }
        test.assertTrue(snapshot != null, "Incomplete snapshot");
        var decoded = BaseRecipeType.readFromTag(type, snapshot).value();
        test.assertTrue(decoded.size() == registered.size(), "Recipe sync lost entries");
        for (var pair : decoded) {
            var original = registered.get(pair.first());
            var copy = pair.second();
            test.assertTrue(ItemStack.matches(original.getOutput().build(), copy.getOutput().build())
                    && ItemStack.matches(StrengthTablePreview.of(original, false).returned(), StrengthTablePreview.of(copy, false).returned()),
                    "Changed during recipe sync " + pair.first());
        }
        System.out.println("Strength examples " + rebuilt.size() + " packets " + packets.size() + " operations " + fees);
        test.succeed();
    }

    @GameTest
    public void detach(GameTestHelper test) {
        var level = test.getLevel();
        var player = new EffectConnection().join(level, "StrengthViewer");
        try {
            player.setGameMode(GameType.SURVIVAL);
            var recipe = StrengthTableRecipe.createRecipeList().stream()
                    .filter(r -> r.getOffItem().getItem() == Items.SHEARS).findFirst().orElseThrow();
            var binding = RDDataComponentTypes.BOUND_DANMAKU.value();
            var host = recipe.getMainItem().build();
            var ammo = host.get(binding).create();
            var book = new StrengthTableDisplayView(player, RecipeKeyEntry.of(recipe.getId(), recipe), null);
            test.assertTrue(book.getGuiElement(0).getItemStack().getCount() == 2
                    && book.getGuiElement(7).getItemStack().is(ammo.getItem()), "Book cost and return");
            var pos = test.absolutePos(new BlockPos(1, 1, 1));
            level.setBlockAndUpdate(pos, RDBlocks.STRENGTH_TABLE.asBlock().defaultBlockState());
            var table = (StrengthenTableBlockEntity) level.getBlockEntity(pos);
            var inputs = table.getInventory();
            inputs.setItem(0, host);
            inputs.setItem(1, new ItemStack(Items.SHEARS));
            var gui = new StrengthTableGui(player, table, false);
            test.assertTrue(gui.getGuiElement(7).getItemStack().is(ammo.getItem()), "Missing returned ammo");
            var take = gui.getGuiElement(6).getGuiCallback();
            take.click(6, ClickType.MOUSE_LEFT, ContainerInput.PICKUP, gui);
            test.assertTrue(inputs.getItem(0).has(binding) && !inputs.getItem(1).isDamaged(), "Insufficient XP");
            player.giveExperienceLevels(2);
            inputs.setItem(1, new ItemStack(Items.DIRT));
            take.click(6, ClickType.MOUSE_LEFT, ContainerInput.PICKUP, gui);
            test.assertTrue(player.experienceLevel == 2 && (gui.getGuiElement(7) == null
                    || gui.getGuiElement(7).getItemStack().isEmpty()), "Stale preview");
            inputs.setItem(1, new ItemStack(Items.SHEARS));
            gui.onTick();
            gui.getGuiElement(6).getGuiCallback().click(6, ClickType.MOUSE_LEFT, ContainerInput.PICKUP, gui);
            test.assertTrue(player.experienceLevel == 0 && inputs.getItem(1).getDamageValue() == 1, "Detach cost");
            test.assertTrue(ItemStack.matches(player.getInventory().getItem(0), recipe.getOutput().build())
                    && ItemStack.matches(player.getInventory().getItem(1), ammo), "Weapon and exact ammo returned");
            test.succeed();
        } finally {
            level.getServer().getPlayerList().remove(player);
        }
    }

    @GameTest
    public void tooltips(GameTestHelper test) {
        var gun = RDItems.LUNAR_TYPE_1_RIFLE.createStack();
        gun.setDamageValue(25);
        var lines = new ArrayList<Component>();
        InitTooltips.appendMaintenance(gun, null, null, null, lines::add, null);
        test.assertTrue(lines.stream().anyMatch(line -> line.getString().contains("1175/1200")), "Gun durability");
        var recipe = StrengthTableRecipe.createRecipeList().stream().filter(r -> r.getOffItem().getItem() == Items.SHEARS)
                .findFirst().orElseThrow();
        var ammo = StrengthTablePreview.of(recipe, false).returned();
        ammo.setDamageValue(ammo.getMaxDamage());
        lines.clear();
        InitTooltips.appendMaintenance(ammo, null, null, null, lines::add, null);
        test.assertTrue(lines.stream().anyMatch(line -> line.getString().contains("Depleted"))
                && lines.stream().anyMatch(line -> line.getString().contains("15%")), "Depleted ammo repair hint");
        test.succeed();
    }
}
