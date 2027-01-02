package cc.thonly.reverie_dreams.client.renderer.blockentity;

import cc.thonly.reverie_dreams.block.entity.ReactorBeaconBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BeaconRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jspecify.annotations.Nullable;

import java.util.List;

public final class ReactorBeaconRenderer implements BlockEntityRenderer<ReactorBeaconBlockEntity, BeaconRenderState> {
    @Override public BeaconRenderState createRenderState() { return new BeaconRenderState(); }

    @Override public void extractRenderState(ReactorBeaconBlockEntity beacon, BeaconRenderState state, float partial,
            Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay overlay) {
        BlockEntityRenderer.super.extractRenderState(beacon, state, partial, camera, overlay);
        state.animationTime = Math.floorMod(beacon.getLevel().getGameTime(), 40) + partial;
        state.sections = beacon.getBlockState().getValue(BlockStateProperties.ENABLED)
                ? beacon.segments().stream().map(s -> new BeaconRenderState.Section(s.color(), s.height())).toList()
                : List.of();
    }

    @Override public void submit(BeaconRenderState state, PoseStack poses, SubmitNodeCollector nodes, CameraRenderState camera) {
        int offset = 1;
        for (var section : state.sections) {
            BeaconRenderer.submitBeaconBeam(poses, nodes, BeaconRenderer.BEAM_LOCATION, 1, state.animationTime,
                    offset, section.height(), section.color(), BeaconRenderer.SOLID_BEAM_RADIUS, BeaconRenderer.BEAM_GLOW_RADIUS);
            offset += section.height();
        }
    }

    @Override public boolean shouldRenderOffScreen() { return true; }

    @Override public boolean shouldRender(ReactorBeaconBlockEntity beacon, Vec3 camera) {
        double distance = Minecraft.getInstance().options.getEffectiveRenderDistance() * 16.0;
        return camera.subtract(beacon.getBlockPos().getCenter()).horizontalDistanceSqr() < distance * distance;
    }
}
