package cc.thonly.reverie_dreams.mixin.server;

import cc.thonly.reverie_dreams.entity.villager.AbstractSeller;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentQuestEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractVillager.class)
abstract class ResidentQuestTradeMixin {
    @Inject(method = "notifyTrade", at = @At("TAIL"))
    private void reverieDreams$traded(MerchantOffer offer, CallbackInfo callback) {
        if (!((Object) this instanceof AbstractSeller)
                && ((AbstractVillager) (Object) this).getTradingPlayer() instanceof ServerPlayer player)
            ResidentQuestEvents.traded(player, offer, 1);
    }
}
