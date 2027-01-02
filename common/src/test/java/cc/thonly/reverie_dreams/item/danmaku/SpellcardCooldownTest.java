package cc.thonly.reverie_dreams.item.danmaku;

import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpellcardCooldownTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        var stick = Items.STICK.builtInRegistryHolder();
        if (!stick.areComponentsBound()) {
            stick.bindComponents(DataComponentMap.builder().set(DataComponents.MAX_STACK_SIZE, 64).build());
        }
    }

    @Test
    void identicalPatternsShareTheirCooldownAndDifferentPatternsRotate() {
        var first = new ItemStack(Items.STICK);
        var second = first.copy();
        var pattern = Identifier.withDefaultNamespace("one");
        SpellcardCooldown.ensureGroup(first, pattern);
        SpellcardCooldown.ensureGroup(second, pattern);
        var cooldowns = new ItemCooldowns();
        var group = cooldowns.getCooldownGroup(first);
        assertEquals(group, cooldowns.getCooldownGroup(second));
        cooldowns.addCooldown(first, 3);
        assertTrue(cooldowns.isOnCooldown(second));
        SpellcardCooldown.ensureGroup(second, Identifier.withDefaultNamespace("two"));
        var inventoryCopy = first.copy();
        SpellcardCooldown.ensureGroup(inventoryCopy, pattern);
        assertEquals(group, cooldowns.getCooldownGroup(inventoryCopy));
        cooldowns.tick();
        assertTrue(cooldowns.isOnCooldown(inventoryCopy));
        assertFalse(cooldowns.isOnCooldown(second));
    }
}
