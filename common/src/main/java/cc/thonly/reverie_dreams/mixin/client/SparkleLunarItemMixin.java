package cc.thonly.reverie_dreams.mixin.client;

import cc.thonly.reverie_dreams.client.compat.ysm.LunarGunPlacement;
import cc.thonly.reverie_dreams.item.weapon.WeaponOfTheMoon;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.micaftic.morpher.client.renderer.layer.CustomPlayerItemInHandLayer", remap = false)
abstract class SparkleLunarItemMixin {
    @Shadow
    private void renderVanillaItem(LivingEntity entity, ItemStack stack, ItemDisplayContext context,
                                   HumanoidArm arm, PoseStack poses, int light) {
        throw new AssertionError();
    }

    @Inject(method = "renderItem", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V"), cancellable = true, require = 0)
    private void reverieDreams$placeGun(@Coerce Object model, LivingEntity entity, ItemStack stack,
                                        ItemDisplayContext context, HumanoidArm arm, PoseStack poses,
                                        MultiBufferSource buffers, int light, float partialTick,
                                        @Coerce Object profile, CallbackInfo ci) {
        if (!(stack.getItem() instanceof WeaponOfTheMoon gun) || !(entity instanceof Player player)
                || (context != ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
                && context != ItemDisplayContext.THIRD_PERSON_LEFT_HAND)) return;

        poses.pushPose();
        try {
            if (LunarGunPlacement.apply(poses, model, player, arm, gun.getWeaponType(), partialTick)) {
                renderVanillaItem(entity, stack, context, arm, poses, light);
                ci.cancel();
            }
        } finally {
            poses.popPose();
        }
    }
}
