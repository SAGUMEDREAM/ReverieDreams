package cc.thonly.reverie_dreams.client.renderer.entity;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.entity.WashiKite;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;

public final class WashiKiteRenderer extends EntityRenderer<WashiKite, WashiKiteRenderer.State> {
    public static final class State extends EntityRenderState {
        Vec3 hand;
        float yaw;
    }

    public WashiKiteRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override public State createRenderState() { return new State(); }

    @Override public void extractRenderState(WashiKite kite, State state, float partialTick) {
        super.extractRenderState(kite, state, partialTick);
        var player = kite.owner();
        state.hand = null;
        if (player == null) return;
        int side = player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        if (player.getUsedItemHand() == InteractionHand.OFF_HAND) side *= -1;
        var client = Minecraft.getInstance();
        Vec3 eye = player.getEyePosition(partialTick);
        Vec3 hand;
        if (player == client.player && client.options.getCameraType().isFirstPerson() && entityRenderDispatcher.camera != null) {
            float fov = client.options.fov().get();
            hand = eye.add(entityRenderDispatcher.camera.getNearPlane(fov).getPointOnPlane(.49F * side, -.4F).scale(580 / fov));
        } else {
            hand = eye.add(new Vec3(-.35 * side, -.64, .36).yRot(-player.yBodyRot * (float)Math.PI / 180));
        }
        state.hand = hand.subtract(kite.getPosition(partialTick).add(0, .4, 0));
        state.yaw = (float)Math.atan2(state.hand.x, state.hand.z);
    }

    @Override public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.hand == null) return;
        pose.pushPose();
        pose.translate(0, .4, 0);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotation(state.yaw));
        pose.mulPose(Axis.XP.rotation(.46F + .08F * (float)Math.sin(state.ageInTicks * .12)));
        pose.mulPose(Axis.ZP.rotation(.16F * (float)Math.sin(state.ageInTicks * .16)));
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(ReverieDreams.id("textures/item/washi_kite.png")),
                (matrix, buffer) -> {
                    corner(buffer, matrix, state.lightCoords, 0, 1);
                    corner(buffer, matrix, state.lightCoords, 1, 1);
                    corner(buffer, matrix, state.lightCoords, 1, 0);
                    corner(buffer, matrix, state.lightCoords, 0, 0);
                });
        pose.popPose();
        Vec3 end = state.hand;
        float width = Minecraft.getInstance().gameRenderer.getGameRenderState().windowRenderState.appropriateLineWidth;
        collector.submitCustomGeometry(pose, RenderTypes.lines(), (matrix, buffer) -> {
            for (int i = 0; i < 20; i++) {
                var a = string(end, i / 20.);
                var b = string(end, (i + 1) / 20.);
                var normal = b.subtract(a).normalize();
                point(buffer, matrix, a, normal, width);
                point(buffer, matrix, b, normal, width);
            }
        });
        pose.popPose();
        super.submit(state, pose, collector, camera);
    }

    private static Vec3 string(Vec3 end, double t) {
        return end.scale(t).add(0, -Math.min(1.6, end.length() * .12) * t * (1 - t), 0);
    }

    private static void point(VertexConsumer out, PoseStack.Pose pose, Vec3 p, Vec3 n, float width) {
        out.addVertex(pose, (float)p.x, (float)p.y, (float)p.z).setColor(0xff634025)
                .setNormal(pose, (float)n.x, (float)n.y, (float)n.z).setLineWidth(width);
    }

    private static void corner(VertexConsumer out, PoseStack.Pose pose, int light, int u, int v) {
        out.addVertex(pose, (u - .5F) * 1.65F, (.375F - v) * 1.65F, 0).setColor(-1)
                .setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, 1);
    }
}
