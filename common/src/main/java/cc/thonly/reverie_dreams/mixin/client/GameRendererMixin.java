package cc.thonly.reverie_dreams.mixin.client;

import cc.thonly.reverie_dreams.client.OldCapitalAtmosphere;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(method = "extractCamera", at = @At("TAIL"))
    private void reverie_dreams$capitalFog(CallbackInfo ci) {
        OldCapitalAtmosphere.extractFog();
    }
}
