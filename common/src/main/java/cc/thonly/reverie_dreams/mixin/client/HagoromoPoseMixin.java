package cc.thonly.reverie_dreams.mixin.client;

import cc.thonly.reverie_dreams.client.wing.WingRenderer;
import cc.thonly.reverie_dreams.world.settlement.tengu.MountainWind;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
abstract class HagoromoPoseMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
    private void reverieDreams$open(Avatar entity, AvatarRenderState state, float partial, CallbackInfo ci) {
        if (!(entity instanceof Player player) || state.chestEquipment.has(DataComponents.GLIDER)) return;
        if (WingRenderer.visible(player)) {
            state.showCape = false;
            return;
        }
        if (!MountainWind.wearing(player)) return;
        state.showCape = false;
        if (player.onGround() || player.isPassenger() || player.isSwimming() || player.isCrouching()
                || player.getAbilities().flying || player.isInWater() || player.isInLava() || player.onClimbable()) return;
        // The vanilla walk cycle keeps swinging the rear arm through the feathers in mid-air.
        // Relax both limbs during the glide, leaving item-use and attack poses intact.
        state.walkAnimationSpeed = 0.0f;
        double speed = player.getDeltaMovement().horizontalDistance();
        float spread = (float) Math.clamp(speed * 2, 0, 1);
        state.elytraRotZ -= spread * 1.12f;
        state.elytraRotX += spread * .24f;
    }
}
