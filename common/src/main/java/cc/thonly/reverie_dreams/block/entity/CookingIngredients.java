package cc.thonly.reverie_dreams.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;

final class CookingIngredients {
    private CookingIngredients() {}

    /** Return each consumed vessel once, including items with both a use and a crafting remainder. */
    static void consume(ServerLevel level, BlockPos pos, ItemStack stack, int amount) {
        if (amount == 0) return;
        var use = stack.get(DataComponents.USE_REMAINDER);
        var remainder = use != null ? use.convertInto() : stack.getItem().getCraftingRemainder();
        stack.shrink(amount);
        if (remainder != null) {
            for (int i = 0; i < amount; i++) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), remainder.create());
            }
        }
    }
}
