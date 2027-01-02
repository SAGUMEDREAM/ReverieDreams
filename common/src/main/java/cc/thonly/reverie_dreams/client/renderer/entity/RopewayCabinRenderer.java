package cc.thonly.reverie_dreams.client.renderer.entity;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.client.adornment.WearableGeometry;
import cc.thonly.reverie_dreams.client.renderer.RopewayLines;
import cc.thonly.reverie_dreams.world.gensokyo.ropeway.RopewayCabin;
import cc.thonly.reverie_dreams.world.gensokyo.ropeway.RopewayPath;
import com.geckolib.loading.definition.geometry.Geometry;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;

/** Upright passenger saloon, two sliding doors, and an independently pitched twin sheave carriage. */
public final class RopewayCabinRenderer extends EntityRenderer<RopewayCabin, RopewayCabinRenderer.State> {
    private static final Identifier MODEL = ReverieDreams.id("vehicle_models/ropeway_cabin.geo.json");
    private static final Identifier ENAMEL = Identifier.withDefaultNamespace("textures/block/snow.png");
    private static final Identifier WOOD = ReverieDreams.id("textures/block/hauchiwa_maple_planks.png");

    private final List<Part> body = new ArrayList<>();
    private final List<Part> door = new ArrayList<>();
    private final List<Part> step = new ArrayList<>();
    private final List<Part> trolley = new ArrayList<>();

    public static final class State extends EntityRenderState {
        int lane;
        float yaw;
        float pitch;
        float slide;
        boolean openRight;
    }

    private record Part(ModelPart mesh, RenderType texture, int first, int second) {
        static Part of(String material, ModelPart mesh) {
            return switch (material) {
                case "lacquer" -> new Part(mesh, RenderTypes.entitySolid(ENAMEL), 0xffda5043, 0xff339e9a);
                case "timber" -> solid(mesh, WOOD, 0xffffffff);
                case "walnut" -> solid(mesh, WOOD, 0xffab9087);
                case "ivory" -> solid(mesh, ENAMEL, 0xfffff3d3);
                case "steel" -> solid(mesh, ENAMEL, 0xff354458);
                case "metal" -> solid(mesh, ENAMEL, 0xff72899b);
                case "brass" -> solid(mesh, ENAMEL, 0xffffcd69);
                case "indigo" -> solid(mesh, Identifier.withDefaultNamespace("textures/block/white_wool.png"), 0xff405fa5);
                default -> throw new IllegalArgumentException("Unknown ropeway material " + material);
            };
        }

        private static Part solid(ModelPart mesh, Identifier texture, int color) {
            return new Part(mesh, RenderTypes.entitySolid(texture), color, color);
        }
    }

    public RopewayCabinRenderer(EntityRendererProvider.Context context) {
        super(context);
        // One 16-pixel repeating material per bone. The renderer and meshes are rebuilt together on reload.
        try (var reader = context.getResourceManager().openAsReader(MODEL)) {
            var data = Geometry.GSON.fromJson(reader, Geometry.class);
            if (data == null || data.definitions().length != 1) {
                throw new IllegalArgumentException("Expected one ropeway geometry in " + MODEL);
            }
            var geometry = data.definitions()[0];
            var spec = geometry.description();
            for (var bone : geometry.bones()) {
                var names = bone.name().split("_", 2);
                if (names.length != 2) throw new IllegalArgumentException("Invalid ropeway part " + bone.name());
                var group = switch (names[0]) {
                    case "body" -> body;
                    case "door" -> door;
                    case "step" -> step;
                    case "trolley" -> trolley;
                    default -> throw new IllegalArgumentException("Unknown ropeway attachment " + bone.name());
                };
                var root = new MeshDefinition().getRoot();
                WearableGeometry.addCubes(root, bone);
                group.add(Part.of(names[1], root.bake(spec.textureWidth(), spec.textureHeight())));
            }
        } catch (IOException ex) {
            throw new UncheckedIOException("Cannot load " + MODEL, ex);
        }
    }

    @Override
    protected AABB getBoundingBoxForCulling(RopewayCabin cabin) {
        return cabin.getBoundingBox().inflate(.8, 0, .8).expandTowards(0, RopewayPath.HANGER, 0);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(RopewayCabin cabin, State state, float partialTick) {
        super.extractRenderState(cabin, state, partialTick);
        state.lane = cabin.lane();
        state.yaw = cabin.getYRot(partialTick);
        state.pitch = pitch(cabin, partialTick);
        float progress = cabin.doorProgress(partialTick);
        state.slide = progress * progress * (3 - 2 * progress);
        if (state.slide > 0) state.openRight = cabin.opensRight(state.yaw);
    }

    private static float pitch(RopewayCabin cabin, float partialTick) {
        var path = RopewayLines.path(cabin.lane());
        if (path == null) return 0; // Entity tracking may precede the station list.
        // Project the interpolated position onto the track near the last server sample.
        double s = cabin.distanceAlong();
        Vec3 tangent = path.cable(s + .5).subtract(path.cable(s - .5)).normalize();
        s += cabin.getPosition(partialTick).subtract(path.floor(s)).dot(tangent);
        Vec3 bogie = path.cable(s + .375).subtract(path.cable(s - .375));
        return (float) Math.atan2(bogie.y, bogie.horizontalDistance());
    }

    @Override
    public void submit(State state, PoseStack poses, SubmitNodeCollector output, CameraRenderState camera) {
        poses.pushPose();
        poses.mulPose(Axis.YP.rotationDegrees(-state.yaw));
        poses.scale(-1, -1, 1);
        draw(body, state, poses, output);
        for (int side = 0; side < 2; side++) {
            poses.pushPose();
            if (side == 1) poses.mulPose(Axis.YP.rotationDegrees(180));
            if ((side == 0) == state.openRight && state.slide > 0) {
                poses.pushPose();
                poses.translate(1.25, 0, 0);
                poses.scale(state.slide, 1, 1);
                draw(step, state, poses, output);
                poses.popPose();
                poses.translate(0, 0, state.slide);
            }
            draw(door, state, poses, output);
            poses.popPose();
        }
        poses.translate(0, -RopewayPath.HANGER, 0);
        poses.mulPose(Axis.XP.rotation(state.pitch));
        draw(trolley, state, poses, output);
        poses.popPose();
        super.submit(state, poses, output, camera);
    }

    private static void draw(List<Part> parts, State state, PoseStack pose, SubmitNodeCollector output) {
        for (var part : parts) {
            int color = state.lane == 0 ? part.first : part.second;
            output.submitModelPart(part.mesh, pose, part.texture, state.lightCoords, OverlayTexture.NO_OVERLAY,
                    null, false, false, color, null, state.outlineColor);
        }
    }
}
