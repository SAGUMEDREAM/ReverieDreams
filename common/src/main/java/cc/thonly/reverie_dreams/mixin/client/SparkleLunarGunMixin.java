package cc.thonly.reverie_dreams.mixin.client;

import cc.thonly.reverie_dreams.client.compat.ysm.LunarGunAnimation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Run after the provider's preview/profile checks, before it discards a released trigger. */
@Pseudo
@Mixin(targets = "com.micaftic.morpher.client.animation.predicate.InteractionHandAnimationPredicate", remap = false)
abstract class SparkleLunarGunMixin {
    private static final String USED_HAND = "Lcom/micaftic/morpher/client/input/InputStateKey;"
            + "getUsedItemHand(Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/InteractionHand;";

    @Inject(method = "predicate(Lcom/micaftic/morpher/geckolib3/core/event/predicate/AnimationEvent;"
            + "Lcom/micaftic/morpher/molang/runtime/ExpressionEvaluator;)Lcom/micaftic/morpher/geckolib3/core/enums/PlayState;",
            at = @At(value = "INVOKE", target = USED_HAND), cancellable = true, require = 0)
    private void reverieDreams$classicGun(@Coerce Object event, @Coerce Object evaluator, CallbackInfoReturnable<Object> cir) {
        Object result = LunarGunAnimation.play(event);
        if (result != null) cir.setReturnValue(result);
    }

    @Inject(method = "predicate(Lcom/micaftic/morpher/client/core/HostActionEvent;)"
            + "Lcom/micaftic/morpher/client/core/HostPlayState$Decision;",
            at = @At(value = "INVOKE", target = USED_HAND), cancellable = true, require = 0)
    private void reverieDreams$modernGun(@Coerce Object event, CallbackInfoReturnable<Object> cir) {
        Object result = LunarGunAnimation.play(event);
        if (result != null) cir.setReturnValue(result);
    }
}
