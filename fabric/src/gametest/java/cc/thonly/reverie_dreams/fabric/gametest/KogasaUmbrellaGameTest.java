package cc.thonly.reverie_dreams.fabric.gametest;

import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import eu.pb4.trinkets.api.DefaultTrinketSlots;
import eu.pb4.trinkets.api.TrinketSlotUtils;
import eu.pb4.trinkets.api.TrinketsApi;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.core.registries.Registries;

public final class KogasaUmbrellaGameTest {
    @GameTest
    public void switchForms(GameTestHelper test) {
        var player = test.makeMockServerPlayerInLevel();
        var back = TrinketsApi.getAttachment(player).getSlotAccess(DefaultTrinketSlots.CHEST_BACK, 0);
        for (var hand : InteractionHand.values()) {
            var sword = RDItems.KOGASA_UMBRELLA.createStack();
            sword.setDamageValue(57);
            sword.set(DataComponents.CUSTOM_NAME, Component.literal("Rain"));
            sword.enchant(test.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                    .getOrThrow(Enchantments.SHARPNESS), 2);
            test.assertTrue(sword.is(ItemTags.SWORDS) && !TrinketSlotUtils.mayPlace(back, sword), "folded eligibility");
            player.setItemInHand(hand, sword);
            player.setShiftKeyDown(false);
            test.assertTrue(sword.use(player.level(), player, hand) == InteractionResult.PASS, "ordinary use");
            player.setShiftKeyDown(true);
            player.gameMode.useItem(player, player.level(), sword, hand);
            var open = player.getItemInHand(hand);
            test.assertTrue(open.is(RDItems.KOGASA_UMBRELLA_OPEN.asItem()) && !open.is(ItemTags.SWORDS)
                    && open.get(DataComponents.ATTRIBUTE_MODIFIERS).modifiers().isEmpty(), "open properties");
            test.assertTrue(TrinketSlotUtils.mayPlace(back, open), "back slot");
            player.setItemInHand(hand, ItemStack.EMPTY);
            back.set(open);
            player.setItemInHand(hand, back.get());
            back.set(ItemStack.EMPTY);
            player.gameMode.useItem(player, player.level(), player.getItemInHand(hand), hand);
            test.assertTrue(ItemStack.matches(sword, player.getItemInHand(hand)), "round trip " + hand);
        }
        test.succeed();
    }
}
