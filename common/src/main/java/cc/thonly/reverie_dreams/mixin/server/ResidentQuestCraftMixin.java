package cc.thonly.reverie_dreams.mixin.server;

import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentQuest;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentQuestEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ResultSlot.class)
abstract class ResidentQuestCraftMixin {
    @Shadow private int removeCount;
    @Shadow @Final private Player player;
    @Inject(method = "checkTakeAchievements", at = @At("HEAD"))
    private void reverieDreams$crafted(ItemStack result, CallbackInfo callback) {
        if (player instanceof ServerPlayer serverPlayer && removeCount > 0)
            ResidentQuestEvents.item(serverPlayer, ResidentQuest.Event.CRAFT, result, removeCount);
    }
}
