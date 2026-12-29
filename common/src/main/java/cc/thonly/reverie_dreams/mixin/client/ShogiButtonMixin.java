package cc.thonly.reverie_dreams.mixin.client;

import cc.thonly.reverie_dreams.world.settlement.tengu.ShogiTable;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.screens.dialog.DialogScreen;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.server.dialog.action.StaticAction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DialogScreen.class)
abstract class ShogiButtonMixin {
    @Shadow @Final private Dialog dialog;
    @Shadow @Final private HeaderAndFooterLayout layout;
    @Shadow private ScrollableLayout bodyScroll;

    @Inject(method = "repositionElements", at = @At("HEAD"))
    private void reverieDreams$fitBoard(CallbackInfo ci) {
        if (!(dialog instanceof MultiActionDialog board) || board.columns() != 11 || board.actions().size() != 99
                || !(board.actions().getFirst().action().orElse(null) instanceof StaticAction action)
                || !(action.value() instanceof ClickEvent.Custom click) || !ShogiTable.ACTION.equals(click.id())) return;
        // Vanilla reuses the widgets on resize. Measure the localized hint including its padding
        // before the grid is arranged, keeping the two hand columns and all nine ranks visible.
        int width = Math.clamp((((DialogScreen<?>)(Object)this).width - 36) / 11, 21, 26);
        bodyScroll.visitWidgets(widget -> {
            if (!(widget instanceof ContainerEventHandler body)) return;
            int remaining = layout.getContentHeight() - 8 * 2;
            for (var child : body.children()) {
                if (!(child instanceof Button)) remaining -= child.getRectangle().height() + 10;
            }
            int height = Math.clamp(remaining / 9, 12, 20);
            for (var child : body.children()) {
                if (child instanceof Button button) button.setSize(width, height);
            }
        });
    }
}
