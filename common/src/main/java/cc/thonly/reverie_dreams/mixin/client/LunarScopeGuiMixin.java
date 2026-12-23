package cc.thonly.reverie_dreams.mixin.client;

import cc.thonly.reverie_dreams.client.DanmakuCombatClient;
import cc.thonly.reverie_dreams.client.scope.LunarScopeClient;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public abstract class LunarScopeGuiMixin {
    @Inject(method = "extractCrosshair", at = @At("HEAD"), cancellable = true)
    private void reverie_dreams$lunarScopeCrosshair(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
        if (LunarScopeClient.extractCrosshair(graphics)) {
            ci.cancel();
        }
    }

    // Third-person and other mods can skip or cancel the vanilla crosshair entirely.
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void reverieDreams$combat(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
        DanmakuCombatClient.draw(graphics, delta.getGameTimeDeltaPartialTick(false));
    }
}
