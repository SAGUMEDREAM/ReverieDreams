package cc.thonly.reverie_dreams.advancement;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UseItemTriggerTest {
    @Test
    void serializedItemConditionRejectsDiamondSwordAndSurvivesRoundTrip() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        for (var item : new Item[]{Items.APPLE, Items.DIAMOND_SWORD}) {
            if (!item.builtInRegistryHolder().areComponentsBound()) {
                item.builtInRegistryHolder().bindComponents(DataComponentMap.builder()
                        .set(DataComponents.MAX_STACK_SIZE, item == Items.APPLE ? 64 : 1).build());
            }
        }
        var ops = RegistryOps.create(JsonOps.INSTANCE, RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
        var json = JsonParser.parseString("{\"item\":{\"items\":\"minecraft:apple\"}}");
        var condition = UseItemTrigger.TriggerInstance.CODEC.parse(ops, json).getOrThrow();
        assertTrue(condition.item().isPresent());
        assertFalse(condition.matches(new ItemStack(Items.DIAMOND_SWORD)));
        assertTrue(condition.matches(new ItemStack(Items.APPLE)));
        var encoded = UseItemTrigger.TriggerInstance.CODEC.encodeStart(ops, condition).getOrThrow();
        assertTrue(encoded.getAsJsonObject().has("item"));
        var decoded = UseItemTrigger.TriggerInstance.CODEC.parse(ops, encoded).getOrThrow();
        assertFalse(decoded.matches(new ItemStack(Items.DIAMOND_SWORD)));
        assertTrue(decoded.matches(new ItemStack(Items.APPLE)));
    }
}
