package cc.thonly.reverie_dreams.client.renderer.entity;

import cc.thonly.reverie_dreams.entity.npc.BaseNPCLikeEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.player.PlayerModelType;

/** Both original skin layouts use their matching body and equipment models. */
public final class HumanEntityRenderer<T extends BaseNPCLikeEntity> extends BaseNPCLikeEntityRenderer<T> {
    private final PlayerModel wide;
    private final PlayerModel slim;

    public HumanEntityRenderer(EntityRendererProvider.Context context) {
        super(context, false);
        this.wide = this.model;
        this.slim = new PlayerModel(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        this.layers.removeIf(layer -> layer instanceof HumanoidArmorLayer<?, ?, ?>);
        this.addLayer(armor(context, false));
        this.addLayer(armor(context, true));
    }

    private HumanoidArmorLayer<AvatarRenderState, PlayerModel, PlayerModel> armor(EntityRendererProvider.Context context, boolean slimArms) {
        return new HumanoidArmorLayer<>(this, ArmorModelSet.bake(
                slimArms ? ModelLayers.PLAYER_SLIM_ARMOR : ModelLayers.PLAYER_ARMOR,
                context.getModelSet(), part -> new PlayerModel(part, slimArms)), context.getEquipmentRenderer()) {
            @Override
            public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state, float yaw, float pitch) {
                if ((state.skin.model() == PlayerModelType.SLIM) == slimArms) super.submit(pose, collector, light, state, yaw, pitch);
            }
        };
    }

    @Override
    public void submit(AvatarRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        this.model = state.skin.model() == PlayerModelType.SLIM ? this.slim : this.wide;
        super.submit(state, pose, collector, camera);
    }
}
