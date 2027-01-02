package cc.thonly.reverie_dreams.recipe.type;

import cc.thonly.reverie_dreams.component.DanmakuUpgrades;
import cc.thonly.reverie_dreams.component.DanmakuUpgrades.Stat;
import cc.thonly.reverie_dreams.item.IngredientStack;
import cc.thonly.reverie_dreams.recipe.type.StrengthTableRecipeType.Fee;
import cc.thonly.reverie_dreams.recipe.type.StrengthTableRecipeType.Upgrade;
import cc.thonly.reverie_dreams.recipe.type.StrengthTableRecipeType.UpgradeStatus;
import com.mojang.serialization.JsonOps;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class StrengthTableFeeTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        for (var item : List.of(Items.STICK, Items.PAPER, Items.AIR)) {
            var holder = item.builtInRegistryHolder();
            if (!holder.areComponentsBound()) {
                holder.bindComponents(DataComponentMap.builder().set(DataComponents.MAX_STACK_SIZE, 64).build());
            }
        }
    }

    @Test
    void rankCapsPricesAndCodec() {
        var max = new DanmakuUpgrades(5, 0, 2, 3, 0);
        assertEquals(10, max.total());
        assertFalse(max.canRaise(Stat.SPEED));
        assertThrows(IllegalArgumentException.class, () -> max.raise(Stat.SPEED));
        assertFalse(new DanmakuUpgrades(0, 0, 2, 0, 0).canRaise(Stat.SPLIT));
        assertEquals(5, max.cooldown(8));
        assertEquals(0, max.yawOffset(1));
        assertEquals(-max.yawOffset(0), max.yawOffset(2));
        assertEquals(.55f, new DanmakuUpgrades(0, 0, 0, 0, 3).spreadFactor(), .0001);
        int[] prices = {4, 1, 2, 4, 6};
        for (int i = 0; i < prices.length; i++) assertEquals(prices[i], DanmakuStrengthening.quantity(i + 1));
        var json = DanmakuUpgrades.CODEC.encodeStart(JsonOps.INSTANCE, max).getOrThrow();
        assertEquals(max, DanmakuUpgrades.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
        json.getAsJsonObject().addProperty("speed", 1);
        assertTrue(DanmakuUpgrades.CODEC.parse(JsonOps.INSTANCE, json).error().isPresent());
        json.getAsJsonObject().addProperty("power", -1);
        assertTrue(DanmakuUpgrades.CODEC.parse(JsonOps.INSTANCE, json).error().isPresent());
    }

    @Test
    void recheckAfterLevelLossAndRejectInvalidUpgrade() {
        var subject = new ItemStack(Items.STICK);
        var material = new ItemStack(Items.PAPER, 2);
        var bind = new Upgrade(new IngredientStack(subject), UpgradeStatus.READY, Fee.BIND);
        assertTrue(bind.canAfford(2, false));
        assertFalse(bind.consume(subject, material, 1, false, delta -> fail()));
        assertFalse(new Upgrade(null, UpgradeStatus.LIMIT).consume(subject, material, 42, true, delta -> fail()));
        assertEquals(1, subject.getCount());
        assertEquals(2, material.getCount());
    }

    @Test
    void exactBalanceAndRepeatedClickChargeOnce() {
        for (int rank = 1; rank <= 5; rank++) {
            var subject = new ItemStack(Items.STICK);
            int count = DanmakuStrengthening.quantity(rank);
            var material = new ItemStack(Items.PAPER, count - 1);
            var balance = new AtomicInteger(rank);
            var op = new Upgrade(new IngredientStack(subject), UpgradeStatus.READY, Fee.DAMAGE, rank, count, List.of());
            assertFalse(op.consume(subject, material, rank, false, delta -> fail()));
            material = new ItemStack(Items.PAPER, count + 1);
            assertFalse(op.consume(subject, material, rank - 1, false, delta -> fail()));
            assertTrue(op.consume(subject, material, balance.get(), false, balance::addAndGet));
            assertEquals(0, balance.get());
            assertTrue(subject.isEmpty());
            assertFalse(op.consume(subject, material, 30, false, delta -> fail()));
            assertEquals(1, material.getCount());
        }
    }

    @Test
    void creativeStillConsumesIngredients() {
        var subject = new ItemStack(Items.STICK);
        var material = new ItemStack(Items.PAPER);
        var bind = new Upgrade(new IngredientStack(subject), UpgradeStatus.READY, Fee.BIND);
        assertEquals(0, bind.cost(true));
        assertFalse(bind.consume(subject, ItemStack.EMPTY, 0, true, delta -> fail()));
        assertTrue(bind.consume(subject, material, 0, true, delta -> fail()));
        assertTrue(subject.isEmpty());
        assertTrue(material.isEmpty());
    }
}
