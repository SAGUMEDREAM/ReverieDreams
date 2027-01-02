package cc.thonly.reverie_dreams.client;

import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import com.mojang.math.Axis;
import eu.pb4.trinkets.api.DefaultTrinketSlots;
import eu.pb4.trinkets.api.client.TrinketRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;

public final class KogasaUmbrellaRenderer {
    private KogasaUmbrellaRenderer() {}

    public static void initialize() {
        TrinketRendererRegistry.registerRenderer(RDItems.KOGASA_UMBRELLA_OPEN.asItem(), context ->
                (stack, slot, parent, pose, submit, light, state, yaw, pitch) -> {
                    if (!(state instanceof AvatarRenderState avatar) || avatar.isInvisible || avatar.isSpectator
                            || !(parent instanceof HumanoidModel<?> body)
                            || !DefaultTrinketSlots.CHEST_BACK.equals(slot.slotType().getId())) return;
                    var owner = slot.inventory().getAttachment().getEntity();
                    var umbrella = new ItemStackRenderState();
                    Minecraft.getInstance().getItemModelResolver().updateForLiving(
                            umbrella, stack, ItemDisplayContext.NONE, owner);
                    pose.pushPose();
                    try {
                        body.body.translateAndRotate(pose);
                        // Pivot at the back clasp so crouching doesn't pitch the shaft through the head.
                        pose.translate(-2 / 16F, 3 / 16F, 2 / 16F);
                        pose.mulPose(Axis.XP.rotation(-body.body.xRot));
                        pose.translate(0, -3 / 16F, 5 / 16F);
                        pose.mulPose(Axis.ZP.rotationDegrees(180));
                        umbrella.submit(pose, submit, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
                    } finally {
                        pose.popPose();
                    }
                });
    }
}
