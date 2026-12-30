package cc.thonly.reverie_dreams.mixin.server;

import cc.thonly.reverie_dreams.world.dream.DreamRewards;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentPrototype;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(AbstractContainerMenu.class)
abstract class ResidentQuestContainerMixin {
    @WrapMethod(method = "clicked")
    private void reverieDreams$observeTransfer(int slot, int button, ContainerInput input, Player player, Operation<Void> original) {
        Runnable step = DreamRewards.trackStep(player, (AbstractContainerMenu) (Object) this, slot);
        ResidentPrototype.observeInventory(player, () -> original.call(slot, button, input, player));
        if (step != null) step.run();
    }

    @WrapMethod(method = "removed")
    private void reverieDreams$observeClose(Player player, Operation<Void> original) {
        ResidentPrototype.observeInventory(player, () -> original.call(player));
    }
}
