package cc.thonly.reverie_dreams.mixin.client;

import cc.thonly.reverie_dreams.world.settlement.tengu.MountainWind;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Sparkle classic and Host both consult this cosmetic query. Keep all model-owned
 * wing and locator decisions in the provider. Never equip an elytra on the player. */
@Pseudo
@Mixin(targets = "com.micaftic.morpher.core.compat.cosmeticarmorreworked.CosmeticArmorHelper", remap = false)
abstract class HagoromoElytraMixin {
    @Inject(method = "getElytraItem", at = @At("RETURN"), cancellable = true, require = 0, remap = false)
    private static void reverieDreams$showWings(LivingEntity entity, CallbackInfoReturnable<ItemStack> cir) {
        if (entity instanceof Player player && cir.getReturnValue().isEmpty() && MountainWind.wearing(player))
            cir.setReturnValue(new ItemStack(Items.ELYTRA));
    }
}
