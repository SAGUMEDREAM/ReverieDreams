package cc.thonly.reverie_dreams.recipe.type;

import cc.thonly.reverie_dreams.recipe.type.StrengthTableRecipeType.Fee;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class StrengthTableFeeTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        for (var item : java.util.List.of(Items.STICK, Items.PAPER, Items.AIR)) {
            var holder = item.builtInRegistryHolder();
            if (!holder.areComponentsBound()) {
                holder.bindComponents(DataComponentMap.builder().set(DataComponents.MAX_STACK_SIZE, 64).build());
            }
        }
    }

    @Test
    void fixedLevelPrices() {
        assertEquals(1, Fee.SPEED.cost(false));
        assertEquals(1, Fee.DAMAGE.cost(false));
        assertEquals(1, Fee.TEMPLATE.cost(false));
        assertEquals(2, Fee.COUNT.cost(false));
        assertEquals(2, Fee.BIND.cost(false));
    }

    @Test
    void recheckAfterLevelLossAndRejectInvalidUpgrade() {
        var subject = new ItemStack(Items.STICK);
        var material = new ItemStack(Items.PAPER, 2);
        assertTrue(Fee.BIND.canAfford(2, false));
        assertFalse(Fee.BIND.consume(subject, material, 1, false, delta -> fail()));
        assertFalse(Fee.SPEED.consume(subject, material, 0, false, delta -> fail()));
        assertFalse(Fee.NONE.consume(subject, material, 42, true, delta -> fail()));
        assertEquals(1, subject.getCount());
        assertEquals(2, material.getCount());
    }

    @Test
    void exactBalanceAndRepeatedClickChargeOnce() {
        for (Fee fee : new Fee[]{Fee.DAMAGE, Fee.COUNT}) {
            var subject = new ItemStack(Items.STICK);
            var material = new ItemStack(Items.PAPER, 2);
            var balance = new AtomicInteger(fee.cost(false));
            assertTrue(fee.consume(subject, material, balance.get(), false, balance::addAndGet));
            assertEquals(0, balance.get());
            assertTrue(subject.isEmpty());
            assertFalse(fee.consume(subject, material, 30, false, delta -> fail()));
            assertEquals(1, material.getCount());
        }
    }

    @Test
    void creativeStillConsumesIngredients() {
        var subject = new ItemStack(Items.STICK);
        var material = new ItemStack(Items.PAPER);
        assertEquals(0, Fee.BIND.cost(true));
        assertFalse(Fee.BIND.consume(subject, ItemStack.EMPTY, 0, true, delta -> fail()));
        assertTrue(Fee.BIND.consume(subject, material, 0, true, delta -> fail()));
        assertTrue(subject.isEmpty());
        assertTrue(material.isEmpty());
    }
}
