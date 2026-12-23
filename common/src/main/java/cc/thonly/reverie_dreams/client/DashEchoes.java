package cc.thonly.reverie_dreams.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;

/** Snapshots only. No extra world entities, equipment, shadows or name plates. */
final class DashEchoes {
    private static final int LIFE = 6;
    private record Echo(AvatarRenderState state, int born) {}
    private final ArrayDeque<Echo> echoes = new ArrayDeque<>(4);

    void tick(LocalPlayer player, boolean moving) {
        if (player.isInvisible() || player.isSpectator()) {
            echoes.clear();
            return;
        }
        while (!echoes.isEmpty() && player.tickCount - echoes.getFirst().born >= LIFE) echoes.removeFirst();
        if (!moving) return;
        var renderer = Minecraft.getInstance().getEntityRenderDispatcher().getPlayerRenderer(player);
        var state = renderer.createRenderState(player, 0);
        if (echoes.size() == 4) echoes.removeFirst();
        echoes.addLast(new Echo(state, player.tickCount));
    }

    void submit(LocalPlayer player, Vec3 camera, PoseStack poses, SubmitNodeCollector output, float partial, boolean precise) {
        if (echoes.isEmpty() || player.isInvisible() || player.isSpectator()) return;
        var renderer = Minecraft.getInstance().getEntityRenderDispatcher().getPlayerRenderer(player);
        for (Echo echo : echoes) {
            var state = echo.state;
            double x = state.x - camera.x, y = state.y - camera.y, z = state.z - camera.z;
            // Keep the near plane clear during backwards dashes and camera collisions.
            if (x * x + z * z < .55 && y > -2.3 && y < .4) continue;
            float remaining = 1 - (player.tickCount - echo.born + partial) / LIFE;
            if (remaining <= 0) continue;
            int tint = (Math.round(122 * remaining) << 24) | (precise ? 0xffe294 : 0x74d6cd);
            Vec3 offset = renderer.getRenderOffset(state);
            poses.pushPose();
            poses.translate(x + offset.x, y + offset.y, z + offset.z);
            poses.mulPose(Axis.YP.rotationDegrees(180 - state.bodyRot));
            float scale = .9375f * state.scale;
            poses.scale(-scale, -scale, scale);
            poses.translate(0, -1.501, 0);
            output.submitModel(renderer.getModel(), state, poses,
                    RenderTypes.entityTranslucent(renderer.getTextureLocation(state), false),
                    0xf000f0, OverlayTexture.NO_OVERLAY, tint, null, 0, null);
            poses.popPose();
        }
    }
}
