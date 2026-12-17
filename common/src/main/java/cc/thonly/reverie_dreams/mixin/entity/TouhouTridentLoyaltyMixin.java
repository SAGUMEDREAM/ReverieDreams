package cc.thonly.reverie_dreams.mixin.entity;

import cc.thonly.reverie_dreams.entity.projectile.ThrownTouhouTrident;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(ThrownTrident.class)
public abstract class TouhouTridentLoyaltyMixin {
    @ModifyConstant(method = "tick", constant = {@Constant(doubleValue = 0.015D), @Constant(doubleValue = 0.05D)}, require = 2)
    private double reverie_dreams$scaleLoyaltyReturn(double amount) {
        return (Object) this instanceof ThrownTouhouTrident ? amount * 1.25D : amount;
    }
}
