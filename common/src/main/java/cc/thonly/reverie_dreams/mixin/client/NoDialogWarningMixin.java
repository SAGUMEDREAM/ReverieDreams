package cc.thonly.reverie_dreams.mixin.client;

import cc.thonly.reverie_dreams.server.page.GuidebookCanvas;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.layouts.SpacerElement;
import net.minecraft.client.gui.screens.dialog.DialogScreen;
import net.minecraft.server.dialog.Dialog;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(DialogScreen.class)
abstract class NoDialogWarningMixin {
    @Shadow @Final private Dialog dialog;
    @Shadow @Final private HeaderAndFooterLayout layout;
    @Shadow private Button warningButton;
    @Shadow private ScrollableLayout bodyScroll;
    @Unique private boolean reverieDreams$guidebook;

    @Inject(method = "createTitleWithWarningButton", at = @At("HEAD"), cancellable = true)
    private void reverieDreams$bookHeader(CallbackInfoReturnable<LayoutElement> cir) {
        reverieDreams$guidebook = GuidebookCanvas.isGuidebook(dialog);
        if (!reverieDreams$guidebook) return;

        // Vanilla registers this button separately, even if the header contains no widgets.
        warningButton.visible = false;
        warningButton.active = false;
        layout.setHeaderHeight(0);
        cir.setReturnValue(SpacerElement.height(0));
    }

    @Inject(method = "repositionElements", at = @At("TAIL"))
    private void reverieDreams$centerBook(CallbackInfo ci) {
        if (!reverieDreams$guidebook) return;
        // The empty action grid adds one 10px gap below the text. Move the scroll
        // container itself so the book and its clickable text move together on resize.
        int available = layout.getHeight() - bodyScroll.getHeight();
        bodyScroll.setY(Math.clamp((available + 10) / 2, 0, Math.max(0, available)));
    }
}
