package cc.thonly.reverie_dreams.client.renderer.entity;

import cc.thonly.reverie_dreams.client.renderer.entity.layer.NPCItemInHandLayer;
import cc.thonly.reverie_dreams.client.renderer.entity.state.NPCAvatarRenderState;
import cc.thonly.reverie_dreams.world.heaven.HeavenDweller;
import cc.thonly.reverie_dreams.world.heaven.HeavenDweller.Activity;
import cc.thonly.reverie_dreams.world.heaven.HeavenDweller.Site;
import cc.thonly.reverie_dreams.world.heaven.HeavenGo;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.FishingHookRenderer;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.EnumMap;

public final class HeavenDwellerRenderer extends LivingEntityRenderer<HeavenDweller, AvatarRenderState, PlayerModel> {
    private final EnumMap<Site, PlayerSkin> skins = new EnumMap<>(Site.class);
    private final FishingHookRenderer hookRenderer;

    public HeavenDwellerRenderer(EntityRendererProvider.Context context) {
        super(context, new DwellerModel(context), .4F);
        addLayer(new NPCItemInHandLayer(this));
        hookRenderer = new FishingHookRenderer(context);
        for (var site : Site.values()) {
            skins.put(site, new PlayerSkin(new ClientAsset.ResourceTexture(site.texture),
                    null, null, PlayerModelType.SLIM, false));
        }
    }

    // Keep the NPC renderer when the dispatcher looks up the extracted avatar state for submission.
    private static final class DwellerState extends NPCAvatarRenderState {
        Activity activity = Activity.WALK;
        float elapsed;
        float gesture;
        float lift;
        Vec3 bobber;
    }

    @Override public AvatarRenderState createRenderState() { return new DwellerState(); }
    @Override public Identifier getTextureLocation(AvatarRenderState state) { return state.skin.body().texturePath(); }

    @Override public void extractRenderState(HeavenDweller walker, AvatarRenderState state, float tick) {
        super.extractRenderState(walker, state, tick);
        HumanoidMobRenderer.extractHumanoidRenderState(walker, state, tick, itemModelResolver);
        state.skin = skins.get(walker.site());
        state.showHat = state.showJacket = state.showLeftSleeve = state.showRightSleeve = true;
        state.showLeftPants = state.showRightPants = true;
        state.rightArmPose = state.rightHandItemStack.isEmpty() ? ArmPose.EMPTY : ArmPose.ITEM;
        state.leftArmPose = state.leftHandItemStack.isEmpty() ? ArmPose.EMPTY : ArmPose.ITEM;
        if (!(state instanceof DwellerState pose)) return;
        pose.activity = walker.activity();
        pose.elapsed = walker.activityTicks() + tick;
        pose.gesture = switch (pose.activity) {
            case GO -> gesture(HeavenGo.gestureOffset(walker.site(), walker.activityTicks()) + tick, 10);
            case CHAT -> gesture(walker.chatGestureOffset() + tick, 15);
            default -> 0;
        };
        pose.lift = 0;
        pose.bobber = null;
        if (pose.activity == Activity.FISH && pose.getMainHandItemStack().is(Items.FISHING_ROD)
                && !pose.getMainHandItemState().isEmpty()) {
            var fishing = walker.fishingPose(tick);
            pose.lift = fishing.lift();
            pose.bobber = fishing.bobber().subtract(state.x, state.y, state.z);
        }
    }

    private static float gesture(float offset, int radius) {
        float weight = 1 - Math.min(1, Math.abs(offset) / radius);
        return weight * weight * (3 - 2 * weight);
    }

    @Override protected AABB getBoundingBoxForCulling(HeavenDweller walker) {
        AABB bounds = super.getBoundingBoxForCulling(walker);
        return walker.activity() == Activity.FISH
                ? bounds.expandTowards(walker.focusBlock().getCenter().subtract(walker.position())) : bounds;
    }

    @Override public void submit(AvatarRenderState state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poses, collector, camera);
        if (!(state instanceof DwellerState pose) || pose.bobber == null || state.isInvisible) return;
        // The hook is purely visual. Vanilla starts the line a quarter block above the bobber.
        var hook = hookRenderer.createRenderState();
        hook.lightCoords = state.lightCoords;
        hook.lineOriginOffset = rodTip(state).subtract(pose.bobber).subtract(0, .25, 0);
        poses.pushPose();
        try {
            poses.translate(pose.bobber);
            hookRenderer.submit(hook, poses, collector, camera);
            // The top of the hook sprite is transparent below vanilla's fixed line endpoint.
            float width = Minecraft.getInstance().gameRenderer.getGameRenderState().windowRenderState.appropriateLineWidth;
            collector.submitCustomGeometry(poses, RenderTypes.lines(), (matrix, buffer) -> {
                buffer.addVertex(matrix, 0, .25F, 0).setColor(0xFF000000).setNormal(matrix, 0, -1, 0).setLineWidth(width);
                buffer.addVertex(matrix, 0, .17F, 0).setColor(0xFF000000).setNormal(matrix, 0, -1, 0).setLineWidth(width);
            });
        } finally {
            poses.popPose();
        }
    }

    private Vec3 rodTip(AvatarRenderState state) {
        // Match LivingEntityRenderer's transform and the slim hand posed for NPCItemInHandLayer.
        var hand = new PoseStack();
        hand.scale(state.scale, state.scale, state.scale);
        setupRotations(state, hand, state.bodyRot, state.scale);
        hand.scale(-1, -1, 1);
        scale(state, hand);
        hand.translate(0, -1.501F, 0);
        model.translateToHand(state, state.mainArm, hand);
        // Pixel (14, 1) of fishing_rod_cast after vanilla handheld_rod's third-person transform.
        float x = state.mainArm == HumanoidArm.RIGHT ? -1F / 16 : 1F / 16;
        return new Vec3(new Vector3f(x, .384F, -.856F).mulPosition(hand.last().pose()));
    }

    @Override protected void scale(AvatarRenderState state, PoseStack poses) {
        poses.scale(.9375F, .9375F, .9375F);
    }

    private static final class DwellerModel extends PlayerModel {
        DwellerModel(EntityRendererProvider.Context context) {
            super(context.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        }

        @Override public void setupAnim(AvatarRenderState state) {
            super.setupAnim(state);
            if (!(state instanceof DwellerState pose)) return;
            switch (pose.activity) {
                case FISH -> reach(pose, 1, -.55F - .65F * pose.lift, 0);
                case PICK -> reach(pose, fade(pose.elapsed, HeavenDweller.PICK_TICKS, 8),
                        -Mth.HALF_PI + Mth.clamp(head.xRot, -1.1F, .3F), .18F);
                case EAT -> reach(pose, fade(pose.elapsed, HeavenDweller.EAT_TICKS, 5),
                        -1.59F + .07F * Mth.sin(pose.elapsed * .8F), .46F);
                case GO -> reach(pose, pose.gesture, -1.26F, .38F);
                case CHAT -> reach(pose, pose.gesture, -.82F, .22F);
            }
        }

        private static float fade(float elapsed, int duration, int ramp) {
            return Mth.clamp(Math.min(elapsed, duration - elapsed) / ramp, 0, 1);
        }

        private void reach(DwellerState pose, float weight, float pitch, float inward) {
            var arm = getArm(pose.mainArm);
            float side = pose.mainArm == HumanoidArm.RIGHT ? 1 : -1;
            arm.xRot = Mth.lerp(weight, arm.xRot, pitch);
            arm.yRot = Mth.lerp(weight, arm.yRot, -side * inward);
            arm.zRot = Mth.lerp(weight, arm.zRot, side * .05F);
        }
    }
}
