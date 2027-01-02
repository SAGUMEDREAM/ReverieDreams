package cc.thonly.reverie_dreams.mixin.entity;

import cc.thonly.reverie_dreams.data.accessory.AccessoryEffects;
import cc.thonly.reverie_dreams.registry.content.item.Adornment;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Villager.class)
public abstract class TanukiTradeMixin {
    // Vanilla clears special prices on stopTrading. Fixed currency conversions reject discounts.
    @Inject(method = "updateSpecialPrices", at = @At("TAIL"))
    private void reverieDreams$discount(Player customer, CallbackInfo ci) {
        if (!(customer instanceof ServerPlayer player) || !AccessoryEffects.wearing(player, Adornment.TANUKI)) return;
        for (var offer : ((Villager) (Object) this).getOffers()) {
            int price = offer.getCostA().getCount();
            int discount = Math.min(price - 1, Math.round(price * .05F));
            if (discount > 0) offer.addToSpecialPriceDiff(-discount);
        }
    }
}
