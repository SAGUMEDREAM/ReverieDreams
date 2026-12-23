package cc.thonly.reverie_dreams.mixin.client;

import cc.thonly.reverie_dreams.client.compat.ysm.NPCActionClock;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

@Pseudo
@Mixin(targets = "dev.spm.core.scene.CodedPlayback", remap = false)
public abstract class SparkleActionClockMixin {
    @ModifyExpressionValue(method = "sample", at = @At(value = "INVOKE",
            target = "Ljava/lang/Math;max(DD)D", ordinal = 0), require = 1)
    private double reverie_dreams$actionTime(double original, long step, @Coerce Object decision,
                                            @Coerce Object context, int bones, boolean emit) {
        return NPCActionClock.sample(original, this, context, step);
    }
}
