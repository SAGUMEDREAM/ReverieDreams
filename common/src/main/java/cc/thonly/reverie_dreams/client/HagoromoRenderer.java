package cc.thonly.reverie_dreams.client;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.client.wing.WingRenderer;
import cc.thonly.reverie_dreams.registry.content.item.RDTenguItems;
import eu.pb4.trinkets.api.client.TrinketRendererRegistry;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.object.equipment.ElytraModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;

public final class HagoromoRenderer {
    private HagoromoRenderer() {}

    public static void initialize() {
        var texture = ReverieDreams.id("textures/entity/tengu_hagoromo.png");
        TrinketRendererRegistry.registerRenderer(RDTenguItems.MANTLE.asItem(), context -> {
            var root = context.bakeLayer(ModelLayers.ELYTRA);
            // The feather outline is cut out of the two broad faces. Vanilla's deep
            // elytra box exposes the space between them on turns. Flatten this baked
            // pair in local Z, retaining a non-zero scale for the normal transform.
            for (String name : new String[]{"left_wing", "right_wing"}) {
                var wing = root.getChild(name);
                wing.setInitialPose(wing.getInitialPose().scaled(1, 1, 1f / 128));
            }
            var wings = new ElytraModel(root);
            return (stack, slot, model, pose, submit, light, state, yaw, pitch) -> {
                if (!(state instanceof AvatarRenderState avatar) || avatar.chestEquipment.has(DataComponents.GLIDER)
                        || avatar.isInvisible || WingRenderer.visible(slot.inventory().getAttachment().getEntity())) return;
                pose.pushPose();
                pose.translate(0, 0, .15625);
                submit.submitModel(wings, avatar, pose, texture, light, OverlayTexture.NO_OVERLAY, state.outlineColor, null);
                pose.popPose();
            };
        });
    }
}
