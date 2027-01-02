package cc.thonly.reverie_dreams.item.danmaku;

import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BoundDanmakuTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        for (var item : List.of(Items.BOW, Items.PAPER, Items.ARROW, Items.AIR)) {
            var holder = item.builtInRegistryHolder();
            if (!holder.areComponentsBound()) {
                holder.bindComponents(DataComponentMap.builder()
                        .set(DataComponents.MAX_STACK_SIZE, item == Items.BOW ? 1 : 64).build());
            }
        }
    }

    @Test
    void templatePreservesHostAndAmmoIndependently() {
        var host = new ItemStack(Items.BOW);
        host.set(DataComponents.CUSTOM_NAME, Component.literal("Moon"));
        host.set(DataComponents.MAX_DAMAGE, 384);
        host.set(DataComponents.DAMAGE, 52);
        var ammo = new ItemStack(Items.ARROW);
        ammo.set(DataComponents.CUSTOM_NAME, Component.literal("Scatter"));
        ammo.set(DataComponents.DAMAGE, 3);
        var binding = DataComponentType.<ItemStackTemplate>builder().persistent(ItemStackTemplate.CODEC).build();
        var output = host.copy();
        BoundDanmaku.store(output, binding, ammo);
        assertFalse(host.has(binding));
        assertTrue(BoundDanmaku.isWeaponOrTool(output));
        assertFalse(BoundDanmaku.isWeaponOrTool(new ItemStack(Items.PAPER)));
        var loaded = output.copy().get(binding).create();
        assertTrue(ItemStack.matches(ammo, loaded));
        var cooldowns = new ItemCooldowns();
        cooldowns.addCooldown(loaded, 10);
        assertFalse(cooldowns.isOnCooldown(output));
        assertTrue(cooldowns.isOnCooldown(ammo));
        loaded.set(DataComponents.DAMAGE, 4);
        BoundDanmaku.store(output, binding, loaded);
        assertEquals(4, output.get(binding).create().get(DataComponents.DAMAGE).intValue());
        assertEquals(3, ammo.get(DataComponents.DAMAGE).intValue());
        BoundDanmaku.store(output, binding, ItemStack.EMPTY);
        assertTrue(ItemStack.matches(host, output));
    }

    @Test
    void ordinaryUseOnlyFiresOnPassWithFreeOffhand() {
        assertTrue(BoundDanmaku.shouldFire(false, false, InteractionResult.PASS));
        assertFalse(BoundDanmaku.shouldFire(false, true, InteractionResult.PASS));
        assertFalse(BoundDanmaku.shouldFire(false, false, InteractionResult.SUCCESS));
        assertFalse(BoundDanmaku.shouldFire(false, false, InteractionResult.SUCCESS_SERVER));
        assertFalse(BoundDanmaku.shouldFire(false, false, InteractionResult.FAIL));
    }

    @Test
    void sneakingCanOverrideOffhandBeforeUse() {
        assertTrue(BoundDanmaku.shouldFire(true, true, InteractionResult.PASS));
        assertTrue(BoundDanmaku.shouldFire(true, false, InteractionResult.PASS));
    }
}
