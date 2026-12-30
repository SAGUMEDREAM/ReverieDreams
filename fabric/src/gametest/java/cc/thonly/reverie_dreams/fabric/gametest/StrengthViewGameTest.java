package cc.thonly.reverie_dreams.fabric.gametest;

import cc.thonly.reverie_dreams.block.entity.StrengthenTableBlockEntity;
import cc.thonly.reverie_dreams.component.DanmakuUpgrades;
import cc.thonly.reverie_dreams.component.tooltip.InitTooltips;
import cc.thonly.reverie_dreams.data.danmaku.trajectory.PlayerTrajectoryType;
import cc.thonly.reverie_dreams.entity.misc.DanmakuEntity;
import cc.thonly.reverie_dreams.item.IngredientStack;
import cc.thonly.reverie_dreams.item.danmaku.BoundDanmaku;
import cc.thonly.reverie_dreams.item.danmaku.DanmakuItem;
import cc.thonly.reverie_dreams.registry.content.danmaku.DanmakuTemplates;
import cc.thonly.reverie_dreams.registry.content.danmaku.DanmakuTypes;
import cc.thonly.reverie_dreams.gui.block.StrengthTableGui;
import cc.thonly.reverie_dreams.gui.recipe.display.StrengthTableDisplayView;
import cc.thonly.reverie_dreams.networking.payload.RecipeManagerSyncPacket;
import cc.thonly.reverie_dreams.recipe.BaseRecipeType;
import cc.thonly.reverie_dreams.recipe.RecipeManager;
import cc.thonly.reverie_dreams.recipe.entry.StrengthTableRecipe;
import cc.thonly.reverie_dreams.recipe.type.StrengthTableRecipeType;
import cc.thonly.reverie_dreams.recipe.type.StrengthTableRecipeType.Fee;
import cc.thonly.reverie_dreams.recipe.type.StrengthTableRecipeType.UpgradeStatus;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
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
            test.assertTrue(display.costIcon().getCount() == operation.cost(false)
                    && display.costIcon().has(DataComponents.LORE), "Cost " + recipe.getId());
            test.assertTrue(recipe.getOffItem().getCount() == operation.materialCount(), "Material count " + recipe.getId());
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

    private static StrengthTableRecipeType.Upgrade evaluate(ItemStack ammo, ItemStack material) {
        return StrengthTableRecipeType.getInstance().evaluateUpgrade(new IngredientStack(ammo), new IngredientStack(material));
    }

    private static ItemStack apply(ItemStack ammo, ItemStack material) {
        var op = evaluate(ammo, material);
        if (op.status() != UpgradeStatus.READY) throw new AssertionError(material + " " + op.status());
        return op.output().build();
    }

    @GameTest
    public void ranksAndRecovery(GameTestHelper test) {
        var key = RDDataComponentTypes.DANMAKU_PROPERTIES.value();
        var ammo = DanmakuTypes.BALL.getItemHolder().createStack();
        var legacy = ammo.copy();
        legacy.set(key, legacy.get(key).withDamage(5.25f).withCount(2));
        test.assertTrue(evaluate(legacy, new ItemStack(Items.GUNPOWDER, 4)).status() == UpgradeStatus.LEGACY,
                "Old stats cannot stack with ranks");
        var migration = evaluate(legacy, RDItems.DANMAKU_CORE.createStack());
        test.assertTrue(legacy.get(key).damage() == 5.25f && migration.returns().isEmpty()
                && ItemStack.matches(migration.output().build(), ammo), "Opt-in migration without free orbs");
        test.assertTrue(evaluate(ammo, new ItemStack(Items.IRON_SWORD)).status() == UpgradeStatus.INVALID
                && evaluate(ammo, new ItemStack(Items.SLIME_BLOCK)).status() == UpgradeStatus.INVALID, "Old costs removed");
        test.assertTrue(evaluate(ammo, new ItemStack(Items.GUNPOWDER, 3)).status() == UpgradeStatus.NEEDS_MATERIAL
                && evaluate(ammo, RDItems.RED_ORB.createStack()).status() == UpgradeStatus.NEEDS_MATERIAL, "Starter required");
        test.assertTrue(ItemStack.matches(apply(ammo, new ItemStack(Items.FEATHER, 4)),
                apply(ammo, RDItems.SPEED_FEATHER.createStack())), "Speed Feather substitutes for four feathers");
        var fast = apply(ammo, RDItems.SPEED_FEATHER.createStack());
        test.assertTrue(evaluate(fast, RDItems.SPEED_FEATHER.createStack()).status() == UpgradeStatus.NEEDS_MATERIAL,
                "No substitute orb refunds");
        ammo = apply(ammo, new ItemStack(Items.GUNPOWDER, 4));
        for (int count : new int[]{1, 2, 4, 6}) ammo = apply(ammo, new ItemStack(RDItems.RED_ORB.asItem(), count));
        test.assertTrue(ammo.get(key).damage() == 4 && evaluate(ammo, RDItems.RED_ORB.createStack()).status() == UpgradeStatus.LIMIT,
                "Power is based on the original damage and capped at five");
        ammo = apply(ammo, new ItemStack(RDItems.FAIRY_DUST.asItem(), 4));
        ammo = apply(ammo, RDItems.PURPLE_ORB.createStack());
        ammo = apply(ammo, new ItemStack(Items.REDSTONE, 4));
        ammo = apply(ammo, RDItems.YELLOW_ORB.createStack());
        ammo = apply(ammo, new ItemStack(RDItems.YELLOW_ORB.asItem(), 2));
        test.assertTrue(DanmakuUpgrades.of(ammo).total() == 10 && ammo.get(key).count() == 3
                && Math.abs(ammo.get(key).damage() * 3 - 6.4f) < .001
                && evaluate(ammo, new ItemStack(Items.AMETHYST_SHARD, 4)).status() == UpgradeStatus.LIMIT, "Shared cap");
        var pattern = DanmakuTemplates.createItemStackTemplate(PlayerTrajectoryType.RAMP_SHOT.id()).create();
        pattern.set(DataComponents.CUSTOM_NAME, Component.literal("Test pattern"));
        ammo = apply(ammo, pattern);
        test.assertTrue(evaluate(ammo, pattern).status() == UpgradeStatus.NO_CHANGE, "Same template cannot be charged twice");
        var replacement = evaluate(ammo, DanmakuTemplates.createItemStackTemplate(PlayerTrajectoryType.LOB_SHOT.id()).create());
        test.assertTrue(ItemStack.matches(pattern, replacement.returned()), "Replacement returns previous template");
        ammo.setDamageValue(ammo.getMaxDamage());
        var restored = apply(ammo, RDItems.POWER.createStack());
        test.assertTrue(restored.getDamageValue() == 408 && DanmakuUpgrades.of(restored).total() == 10, "Refill keeps ranks");
        var reset = evaluate(ammo, RDItems.DANMAKU_CORE.createStack());
        test.assertTrue(reset.returns().stream().mapToInt(ItemStack::getCount).sum() == 8
                && reset.returns().stream().allMatch(stack -> stack.is(RDItems.RED_ORB.asItem())
                || stack.is(RDItems.YELLOW_ORB.asItem()) || stack.is(RDItems.PURPLE_ORB.asItem())), "Half of 17 orbs");
        var cleared = reset.output().build();
        test.assertTrue(cleared.getDamageValue() == 0 && DanmakuUpgrades.of(cleared).total() == 0
                && cleared.get(key).templateId().equals(PlayerTrajectoryType.RAMP_SHOT.id())
                && evaluate(cleared, RDItems.DANMAKU_CORE.createStack()).status() == UpgradeStatus.NO_CHANGE, "One reset only");
        var milk = evaluate(cleared, new ItemStack(Items.MILK_BUCKET));
        test.assertTrue(milk.returns().size() == 2 && ItemStack.matches(milk.returned(), pattern)
                && milk.returns().getLast().is(Items.BUCKET)
                && ItemStack.matches(milk.output().build(), DanmakuTypes.BALL.getItemHolder().createStack()), "Recover bucket and original template");
        test.succeed();
    }

    @GameTest
    public void chargeOnTake(GameTestHelper test) {
        var level = test.getLevel();
        var player = new EffectConnection().join(level, "OrbCosts");
        try {
            player.setGameMode(GameType.SURVIVAL);
            player.giveExperienceLevels(3);
            var pos = test.absolutePos(new BlockPos(1, 1, 1));
            level.setBlockAndUpdate(pos, RDBlocks.STRENGTH_TABLE.asBlock().defaultBlockState());
            var table = (StrengthenTableBlockEntity) level.getBlockEntity(pos);
            var inputs = table.getInventory();
            var ammo = apply(DanmakuTypes.BALL.getItemHolder().createStack(), new ItemStack(Items.AMETHYST_SHARD, 4));
            ammo = apply(ammo, RDItems.BLUE_ORB.createStack());
            inputs.setItem(0, ammo);
            inputs.setItem(1, new ItemStack(RDItems.BLUE_ORB.asItem(), 3));
            var gui = new StrengthTableGui(player, table, false);
            var take = gui.getGuiElement(6).getGuiCallback();
            inputs.getItem(1).shrink(2);
            take.click(6, ClickType.MOUSE_LEFT, ContainerInput.PICKUP, gui);
            test.assertTrue(player.experienceLevel == 3 && inputs.getItem(0) == ammo, "Stale material rejected");
            inputs.setItem(1, new ItemStack(RDItems.BLUE_ORB.asItem(), 3));
            gui.onTick();
            take = gui.getGuiElement(6).getGuiCallback();
            take.click(6, ClickType.MOUSE_LEFT, ContainerInput.PICKUP, gui);
            take.click(6, ClickType.MOUSE_LEFT, ContainerInput.PICKUP, gui);
            var result = player.getInventory().getItem(0);
            test.assertTrue(inputs.getItem(0).isEmpty() && inputs.getItem(1).getCount() == 1 && player.experienceLevel == 0
                    && DanmakuUpgrades.of(result).precision() == 3, "Two blue orbs and three levels exactly once");
            var template = DanmakuTemplates.createItemStackTemplate(PlayerTrajectoryType.LOB_SHOT.id()).create();
            template.set(DataComponents.CUSTOM_NAME, Component.literal("Recover this"));
            inputs.setItem(0, apply(DanmakuTypes.BALL.getItemHolder().createStack(), template));
            inputs.setItem(1, new ItemStack(Items.MILK_BUCKET));
            player.giveExperienceLevels(1);
            gui.onTick();
            var recover = gui.getGuiElement(6).getGuiCallback();
            recover.click(6, ClickType.MOUSE_LEFT, ContainerInput.PICKUP, gui);
            recover.click(6, ClickType.MOUSE_LEFT, ContainerInput.PICKUP, gui);
            test.assertTrue(inputs.isEmpty() && player.experienceLevel == 0
                    && ItemStack.matches(player.getInventory().getItem(1), DanmakuTypes.BALL.getItemHolder().createStack())
                    && ItemStack.matches(player.getInventory().getItem(2), template)
                    && ItemStack.matches(player.getInventory().getItem(3), new ItemStack(Items.BUCKET))
                    && player.getInventory().getItem(4).isEmpty(), "One ammo, original template and bucket");
            test.succeed();
        } finally {
            level.getServer().getPlayerList().remove(player);
        }
    }

    @GameTest(structure = "reverie_dreams:player_trajectory_test_range", padding = 7)
    public void lastVolley(GameTestHelper test) {
        var level = test.getLevel();
        var player = new EffectConnection().join(level, "OrbLastShot");
        try {
            player.setGameMode(GameType.SURVIVAL);
            player.setPos(test.absoluteVec(new Vec3(12.5, 2, 1.5)));
            var ammo = apply(DanmakuTypes.BALL.getItemHolder().createStack(), new ItemStack(Items.AMETHYST_SHARD, 4));
            ammo.setDamageValue(ammo.getMaxDamage() - 1);
            player.setItemInHand(InteractionHand.MAIN_HAND, ammo);
            var item = (DanmakuItem) ammo.getItem();
            test.assertTrue(item.use(test.getLevel(), player, InteractionHand.MAIN_HAND).consumesAction(), "Last use");
            test.assertTrue(!ammo.isEmpty() && ammo.isBroken() && DanmakuUpgrades.of(ammo).precision() == 1,
                    "Precision alone protects spent ammo");
            var filled = apply(ammo, RDItems.POWER.createStack());
            test.assertTrue(filled.getDamageValue() == 408 && DanmakuUpgrades.of(filled).precision() == 1, "Recharge after depletion");
            test.succeed();
        } finally {
            level.getServer().getPlayerList().remove(player);
        }
    }

    @GameTest(structure = "reverie_dreams:player_trajectory_test_range", padding = 7, maxTicks = 35)
    public void boundBurst(GameTestHelper test) {
        var level = test.getLevel();
        var player = test.makeMockServerPlayerInLevel();
        player.getAbilities().instabuild = false;
        player.setPos(test.absoluteVec(new Vec3(12.5, 2, 1.5)));
        player.setXRot(0);
        player.setYRot(0);
        var ammo = DanmakuTypes.PELLET.getItemHolder().createStack();
        ammo = apply(ammo, new ItemStack(RDItems.FAIRY_DUST.asItem(), 4));
        ammo = apply(ammo, RDItems.PURPLE_ORB.createStack());
        ammo = apply(ammo, new ItemStack(Items.REDSTONE, 4));
        ammo = apply(ammo, RDItems.YELLOW_ORB.createStack());
        ammo = apply(ammo, new ItemStack(RDItems.YELLOW_ORB.asItem(), 2));
        ammo = apply(ammo, DanmakuTemplates.createItemStackTemplate(PlayerTrajectoryType.BEAT_BURST.id()).create());
        var host = apply(new ItemStack(Items.IRON_SWORD), ammo);
        player.setItemInHand(InteractionHand.MAIN_HAND, host);
        var result = BoundDanmaku.fire(host, player, InteractionHand.MAIN_HAND, InteractionResult.PASS);
        test.assertTrue(result.consumesAction(), "Bound cast");
        var stored = host.get(RDDataComponentTypes.BOUND_DANMAKU.value()).create();
        test.assertTrue(stored.getDamageValue() == 1 && !host.isDamaged() && player.getCooldowns().isOnCooldown(stored)
                && ((DanmakuItem) stored.getItem()).cooldownTicks(stored) == 5, "One use and five-tick cooldown");
        // Embedded test connections don't drive a normal client tick loop. Sample the actual cooldown window.
        test.assertTrue(player.getCooldowns().getCooldownPercent(stored, 4f) > 0
                && player.getCooldowns().getCooldownPercent(stored, 5f) == 0, "Cooldown ends at tick five");
        test.runAfterDelay(5, () -> {
            var shots = level.getEntitiesOfClass(DanmakuEntity.class, AABB.ofSize(player.position(), 56, 56, 56),
                    bullet -> bullet.getOwner() == player);
            test.assertTrue(shots.size() == 9
                    && Math.abs(shots.stream().mapToDouble(s -> s.getDanmakuProperties().damage()).sum() - 2.4) < .001,
                    "Three split rounds before next cast, got " + shots.size());
            test.succeed();
        });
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
