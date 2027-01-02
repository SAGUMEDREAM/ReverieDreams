package cc.thonly.reverie_dreams.mixin.client;

import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.select.ContextDimension;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Select the vanilla daylight clock model in Gensokyo, which shares the overworld day cycle. */
@Mixin(ContextDimension.class)
public class GensokyoClockMixin {
    @Inject(method = "get(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/client/multiplayer/ClientLevel;"
            + "Lnet/minecraft/world/entity/LivingEntity;ILnet/minecraft/world/item/ItemDisplayContext;)"
            + "Lnet/minecraft/resources/ResourceKey;", at = @At("RETURN"), cancellable = true)
    private void reverie_dreams$clockDaylight(ItemStack stack, ClientLevel level, LivingEntity owner,
                                             int seed, ItemDisplayContext displayContext,
                                             CallbackInfoReturnable<ResourceKey<Level>> cir) {
        // Keep dimension selection unchanged for compasses and every other item/model.
        if (level != null && stack.is(Items.CLOCK) && GensokyoWorlds.isGensokyo(level)) {
            cir.setReturnValue(Level.OVERWORLD);
        }
    }
}
