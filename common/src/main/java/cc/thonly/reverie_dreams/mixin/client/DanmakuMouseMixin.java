package cc.thonly.reverie_dreams.mixin.client;

import cc.thonly.reverie_dreams.client.DanmakuCombatClient;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.input.MouseButtonEvent;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class DanmakuMouseMixin {
    @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    private void reverieDreams$lock(long window, MouseButtonInfo button, int action, CallbackInfo ci) {
        if (action != GLFW.GLFW_PRESS || (button.modifiers() & GLFW.GLFW_MOD_ALT) == 0) return;
        if (button.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT
                ? DanmakuCombatClient.toggle(window)
                : DanmakuCombatClient.mouse(window, new MouseButtonEvent(0, 0, button))) ci.cancel();
    }
}
