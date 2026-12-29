package cc.thonly.reverie_dreams.fabric.gametest;

import cc.thonly.reverie_dreams.api.entity.PlayerEntityDataModifier;
import cc.thonly.reverie_dreams.item.WingType;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.registry.content.item.RDTenguItems;
import cc.thonly.reverie_dreams.registry.content.item.WingAccessory;
import cc.thonly.reverie_dreams.world.settlement.tengu.MountainWind;
import eu.pb4.trinkets.api.DefaultTrinketSlots;
import eu.pb4.trinkets.api.TrinketDropRule;
import eu.pb4.trinkets.api.TrinketSlotUtils;
import eu.pb4.trinkets.api.TrinketsApi;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

public final class WingTrinketGameTest {
    @GameTest
    public void legacyPlayerWingsReadTheirOriginalNbt(GameTestHelper test) {
        var player = test.makeMockServerPlayerInLevel();
        var registries = test.getLevel().registryAccess();
        var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
        player.saveWithoutId(output);
        var tag = output.buildResult();
        for (var type : WingType.values()) {
            tag.putString("WingType", type.getSerializedName());
            player.load(TagValueInput.create(ProblemReporter.DISCARDING, registries, tag));
            test.assertTrue(((PlayerEntityDataModifier) player).reverie_dreams$getWingType() == type, "legacy " + type);
        }
        tag.remove("WingType");
        player.load(TagValueInput.create(ProblemReporter.DISCARDING, registries, tag));
        test.assertTrue(((PlayerEntityDataModifier) player).reverie_dreams$getWingType() == WingType.NONE, "absent wing tag");
        test.succeed();
    }

    @GameTest
    public void cosmeticSlot(GameTestHelper test) {
        var player = test.makeMockServerPlayerInLevel();
        var attachment = TrinketsApi.getAttachment(player);
        var slot = attachment.getSlotAccess(WingAccessory.SLOT, 0);
        test.assertTrue(slot != null && slot.slotType().isVanityOnly() && slot.inventory().getContainerSize() == 1,
                "one decorative wing slot");
        test.assertTrue(!TrinketSlotUtils.mayPlace(slot, RDTenguItems.MANTLE.createStack()), "functional mantle in wing slot");
        for (var wing : WingAccessory.ALL) {
            var stack = wing.item().createStack();
            test.assertTrue(TrinketSlotUtils.mayPlace(slot, stack) && slot.set(stack), "equip " + wing);
            test.assertTrue(!stack.has(DataComponents.GLIDER) && !slot.canApplyEffects() && !MountainWind.wearing(player),
                    "cosmetic wings must not grant flight or lift: " + wing);
            test.assertTrue(TrinketsApi.getDropRule(stack, slot, player, false) == TrinketDropRule.DROP
                            && TrinketsApi.getDropRule(stack, slot, player, true) == TrinketDropRule.KEEP,
                    "respect keepInventory: " + wing);
        }
        test.succeed();
    }

    @GameTest
    public void equippedWingsPersistAlongsideFunctionalItems(GameTestHelper test) {
        var player = test.makeMockServerPlayerInLevel();
        var attachment = TrinketsApi.getAttachment(player);
        attachment.getSlotAccess(WingAccessory.SLOT, 0).set(WingAccessory.FLANDRE.item().createStack());
        attachment.getSlotAccess(DefaultTrinketSlots.CHEST_BACK, 0).set(RDTenguItems.MANTLE.createStack());
        attachment.getSlotAccess(DefaultTrinketSlots.CHEST_CAPE, 0).set(RDItems.GRAZE_BELL.createStack());

        var registries = test.getLevel().registryAccess();
        var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
        player.saveWithoutId(output);
        var loaded = test.makeMockServerPlayerInLevel();
        loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, registries, output.buildResult()));
        var saved = TrinketsApi.getAttachment(loaded);
        var stack = saved.getSlotAccess(WingAccessory.SLOT, 0).get();
        test.assertTrue(stack.is(WingAccessory.FLANDRE.item().asItem()) && stack.getCount() == 1, "saved wing item");
        test.assertTrue(MountainWind.wearing(loaded) && saved.isEquipped(RDItems.GRAZE_BELL.asItem(), true),
                "mantle and bell should remain active after loading");
        test.succeed();
    }
}
