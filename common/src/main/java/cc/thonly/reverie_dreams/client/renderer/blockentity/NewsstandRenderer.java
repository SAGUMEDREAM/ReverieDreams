package cc.thonly.reverie_dreams.client.renderer.blockentity;

import cc.thonly.reverie_dreams.world.settlement.tengu.TenguStationEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.MapRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.phys.Vec3;

public final class NewsstandRenderer implements BlockEntityRenderer<TenguStationEntity, NewsstandRenderer.State> {
    public static final class State extends BlockEntityRenderState {
        final MapRenderState picture = new MapRenderState();
        boolean hasPhoto;
        Component title;
        float angle;
    }

    public NewsstandRenderer(BlockEntityRendererProvider.Context context) {}

    @Override public State createRenderState() { return new State(); }

    @Override public void extractRenderState(TenguStationEntity rack, State state, float partialTick, Vec3 camera,
                                              ModelFeatureRenderer.CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(rack, state, partialTick, camera, breaking);
        state.title = null;
        state.hasPhoto = false;
        if (rack.stand == null || rack.getLevel() == null) return;
        state.angle = rack.getBlockState().getValue(HorizontalDirectionalBlock.FACING).toYRot();
        if (rack.stand.number() >= 0) state.title = Component.translatable("tengu.reverie_dreams.news.issue",
                Long.toString(rack.stand.number()));
        if (rack.stand.photo() < 0) return;
        var id = new MapId(rack.stand.photo());
        var picture = rack.getLevel().getMapData(id);
        if (picture == null) return;
        Minecraft.getInstance().getMapRenderer().extractRenderState(id, picture, state.picture);
        state.hasPhoto = true;
    }

    @Override public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.title == null && !state.hasPhoto) return;
        var client = Minecraft.getInstance();
        pose.pushPose();
        pose.translate(.5, .5, .5);
        pose.mulPose(Axis.YP.rotationDegrees(-state.angle));
        pose.translate(0, 0, .502);
        if (state.title != null) {
            pose.pushPose();
            int width = client.font.width(state.title);
            float scale = Math.min(.011F, .72F / Math.max(1, width));
            pose.translate(0, .407, 0);
            pose.scale(scale, -scale, scale);
            collector.submitText(pose, -width / 2F, 0, state.title.getVisualOrderText(), false, Font.DisplayMode.NORMAL,
                    state.lightCoords, 0xff842d26, 0, 0);
            pose.popPose();
        }
        if (state.hasPhoto) {
            pose.translate(-.3125, .25, 0);
            pose.scale(1 / 256F, -1 / 256F, -1 / 256F);
            client.getMapRenderer().render(state.picture, pose, collector, true, state.lightCoords);
        }
        pose.popPose();
    }
}
