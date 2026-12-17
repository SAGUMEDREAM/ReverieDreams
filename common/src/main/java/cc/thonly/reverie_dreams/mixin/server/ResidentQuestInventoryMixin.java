package cc.thonly.reverie_dreams.mixin.server;

import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentPrototype;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(Inventory.class)
abstract class ResidentQuestInventoryMixin {
    @Shadow @Final public Player player;

    @WrapMethod(method = "add(ILnet/minecraft/world/item/ItemStack;)Z")
    private boolean reverieDreams$observeInsertion(int slot, ItemStack stack, Operation<Boolean> original) {
        return ResidentPrototype.observeInventory(player, () -> original.call(slot, stack));
    }

    @WrapMethod(method = "setItem")
    private void reverieDreams$observeSlotWrite(int slot, ItemStack stack, Operation<Void> original) {
        ResidentPrototype.observeInventory(player, () -> original.call(slot, stack));
    }
}
