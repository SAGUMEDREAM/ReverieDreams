package cc.thonly.reverie_dreams.client.renderer.entity;

import cc.thonly.reverie_dreams.client.DanmakuCombatClient;
import cc.thonly.reverie_dreams.client.renderer.danmaku.DanmakuGlow;
import cc.thonly.reverie_dreams.client.renderer.danmaku.DanmakuRenderOptions;
import cc.thonly.reverie_dreams.client.renderer.danmaku.DanmakuInstancedRenderer;
import cc.thonly.reverie_dreams.client.renderer.danmaku.OrbSpriteCache;
import cc.thonly.reverie_dreams.client.renderer.danmaku.CachedDanmakuRenderer;
import cc.thonly.reverie_dreams.client.renderer.danmaku.IrisShaderStatus;
import cc.thonly.reverie_dreams.client.renderer.entity.state.DanmakuEntityRenderState;
import cc.thonly.reverie_dreams.data.danmaku.DanmakuType;
import cc.thonly.reverie_dreams.entity.misc.DanmakuEntity;
import cc.thonly.reverie_dreams.entity.misc.DanmakuVisualPosition;
import cc.thonly.reverie_dreams.item.weapon.LunarBulletVisuals;
import cc.thonly.reverie_dreams.item.weapon.PapilioPatternFan;
import cc.thonly.reverie_dreams.data.danmaku.stg.motion.MotionSegment;
import net.minecraft.core.component.DataComponents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import com.mojang.blaze3d.vertex.VertexConsumer;
import cc.thonly.reverie_dreams.registry.content.danmaku.DanmakuTypes;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Vector3f;

public class DanmakuLikeRenderer extends EntityRenderer<DanmakuEntity, DanmakuEntityRenderState> {
    protected static final float MIN_DISTANCE = 2;
    private static final double[] TRAIL_STROKES = {0.16, 0.85, 1.00, 1.75, 1.98, 2.6, 2.94, 3.6};
    private final EntityRenderDispatcher entityRenderDispatcher;
    private final ItemModelResolver itemModelResolver;
    private final OrbSpriteCache orbSprites = new OrbSpriteCache();

    public DanmakuLikeRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.entityRenderDispatcher = context.getEntityRenderDispatcher();
        this.itemModelResolver = context.getItemModelResolver();
    }

    @Override
    protected int getBlockLightLevel(DanmakuEntity entity, BlockPos pos) {
        return 15;
    }

    @Override
    public void extractRenderState(DanmakuEntity entity, DanmakuEntityRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        DanmakuVisualPosition visualPosition = entity.getVisualPosition();
        if (visualPosition != null) {
            var from = visualPosition.previous();
            var to = visualPosition.current();
            state.x = Mth.lerp((double) partialTick, from.x, to.x);
            state.y = Mth.lerp((double) partialTick, from.y, to.y);
            state.z = Mth.lerp((double) partialTick, from.z, to.z);
        }
        state.display = false;
        state.itemRenderState = null;
        state.orbSprite = null;
        state.orbFrame = null;
        state.instanceSprite = null;
        state.glowFaces = null;
        state.glowAlpha = 0;
        state.cachedSprite = null;
        state.instanceFrame = null;
        state.itemStack = entity.getItemStack();
        state.properties = entity.getDanmakuProperties();
        state.trailTicks = 0;
        if (isType(state, DanmakuTypes.BUTTERFLY) && PapilioPatternFan.hasTrail(state.itemStack)) {
            extractPapilioTrail(entity, state);
        }
        state.scale = state.properties.scale() * 0.85f;
        var player = Minecraft.getInstance().player;
        var shooter = entity.getOwner();
        boolean friendly = player != null && shooter != null && (shooter == player || player.isAlliedTo(shooter));
        var options = DanmakuRenderOptions.current();
        state.opacity = 255;
        state.threat = state.imminent = false;
        state.streak = Vec3.ZERO;
        state.halo = 0;
        if (friendly && DanmakuCombatClient.active() && !LunarBulletVisuals.isBullet(state.itemStack)) {
            state.scale *= .55f;
            state.opacity = Math.round(2.55f * Math.clamp(options.friendlyVisibility, 10, 100));
        } else if (!friendly && player != null && options.threats && !LunarBulletVisuals.isBullet(state.itemStack)) {
            double distance = player.distanceToSqr(entity);
            state.threat = distance < 18 * 18;
            if (distance < 9 * 9) {
                Vec3 motion = entity.getDeltaMovement();
                Vec3 delta = player.getBoundingBox().getCenter().subtract(entity.position());
                double closest = Math.clamp(delta.dot(motion) / Math.max(1e-6, motion.lengthSqr()), 0, 5);
                state.imminent = delta.subtract(motion.scale(closest)).lengthSqr() < 1.2;
                if (motion.lengthSqr() > .36 && state.trailTicks == 0) {
                    state.streak = motion.normalize().scale(Math.min(.85, motion.length() * .68));
                }
                if (state.imminent || state.scale > 1.3f) {
                    state.halo = Math.clamp(entity.getBbWidth() * .64f, .09f, .85f);
                }
            }
        }
        state.alignToFlight = isType(state, DanmakuTypes.AMULET)
                || isType(state, DanmakuTypes.ARROWHEAD) || isType(state, DanmakuTypes.ARROW)
                || isType(state, DanmakuTypes.BULLET) || isType(state, DanmakuTypes.KUNAI)
                || isType(state, DanmakuTypes.RICE) || isType(state, DanmakuTypes.ICICLE)
                || isType(state, DanmakuTypes.THROWING_KNIFE)
                || isType(state, DanmakuTypes.OVAL) || isType(state, DanmakuTypes.NEEDLE)
                || isType(state, DanmakuTypes.WATER_DROP)
                || isType(state, DanmakuTypes.BACILLUS);
        state.flightOrientation = state.alignToFlight
                ? entity.getVisualDirection().orientation(partialTick) : null;
        state.bossEdge = state.threat && state.flightOrientation != null && shooter != null
                && shooter.getType() == RDEntityTypes.NPC_PROTOTYPE_TARGET.get();
        state.flightRotation = state.alignToFlight && state.flightOrientation == null && this.entityRenderDispatcher.camera != null
                ? entity.getVisualDirection().rotation(this.entityRenderDispatcher.camera.rotation(), partialTick) : 0f;
        state.yinYang = isType(state, DanmakuTypes.YIN_YANG);
        state.tile = state.properties.tile() || state.alignToFlight || state.yinYang
                || isType(state, DanmakuTypes.HEART) || isType(state, DanmakuTypes.SAKURA_PETAL);
        state.xRot = entity.getXRot();
        state.yRot = entity.getYRot();
        state.xRotO = entity.xRotO;
        state.yRotO = entity.yRotO;
        state.roll = entity.getRoll();
        state.rollO = entity.getRollO();
        state.partialTick = partialTick;
        if (friendly && !LunarBulletVisuals.isBullet(state.itemStack) && player.distanceToSqr(entity) < MIN_DISTANCE) {
            return;
        }
        if (!state.itemStack.isEmpty()) {
            state.display = true;
            boolean projectile = state.scale > 0 && entity.getType() == RDEntityTypes.DANMAKU.value()
                    && !LunarBulletVisuals.isBullet(state.itemStack);
            boolean billboard = projectile && state.tile;
            boolean instanced = billboard && DanmakuInstancedRenderer.enabled();
            boolean shaders = projectile && IrisShaderStatus.active();
            boolean glow = shaders && options.shaderGlow > 0 && IrisShaderStatus.colorPass();
            if (instanced || glow || (billboard && state.opacity < 255)) {
                var sprite = state.tile ? this.orbSprites.resolveBillboard(state.itemStack, this.itemModelResolver)
                        : this.orbSprites.resolveFlat(state.itemStack, this.itemModelResolver);
                if (sprite != null) {
                    if (glow) {
                        state.glowFaces = sprite.glowFaces();
                        state.glowAlpha = DanmakuGlow.alpha(options.shaderGlow, state.opacity);
                    }
                    if (state.opacity < 255 && !shaders) {
                        state.cachedSprite = sprite;
                        return;
                    }
                    if (sprite.supportsInstancing() && instanced) {
                        state.instanceSprite = sprite;
                        return;
                    }
                    if (!shaders) {
                        state.cachedSprite = sprite;
                        return;
                    }
                }
            }
            if (billboard && !shaders
                    && DanmakuRenderOptions.batchOrbs() && !state.alignToFlight && !state.yinYang
                    && !isType(state, DanmakuTypes.STAR)) {
                state.orbSprite = this.orbSprites.resolve(state.itemStack, this.itemModelResolver);
                if (state.orbSprite != null) {
                    return;
                }
            }
            state.itemRenderState = new ItemStackRenderState();
            this.itemModelResolver.updateForNonLiving(state.itemRenderState, state.itemStack,
                    LunarBulletVisuals.isBullet(state.itemStack) ? ItemDisplayContext.NONE : state.tile ? ItemDisplayContext.FIXED : ItemDisplayContext.GUI, entity);
        }
    }

    @Override
    public void submit(DanmakuEntityRenderState state,
                       PoseStack matrices,
                       SubmitNodeCollector nodeCollector,
                       CameraRenderState cameraRenderState
    ) {
        if (!state.display) {
            return;
        }
        if (state.itemStack.isEmpty()) {
            return;
        }
        if (state.trailTicks > 0) submitPapilioTrail(state, matrices, nodeCollector, cameraRenderState.pos);
        if (state.halo > 0 || state.streak != Vec3.ZERO) submitWarning(state, matrices, nodeCollector, cameraRenderState.pos);
        float edge = state.bossEdge ? edgeWidth(state, cameraRenderState.pos) : 0;
        if (state.instanceFrame != null && state.outlineColor == 0) {
            this.modifyPoseStack(state, matrices);
            boolean accepted = state.instanceFrame.append(state, matrices.last());
            if (accepted) DanmakuGlow.submit(state, matrices, nodeCollector);
            if (accepted && edge > 0) {
                // The narrow side marker is a visibility aid, not another light source.
                sidePose(matrices, edge);
                state.instanceFrame.append(state, matrices.last());
            }
            matrices.popPose();
            if (accepted) return;
        }
        if (state.cachedSprite != null && state.outlineColor == 0) {
            this.modifyPoseStack(state, matrices);
            boolean accepted = CachedDanmakuRenderer.submit(state, matrices, nodeCollector);
            if (accepted && edge > 0) {
                sidePose(matrices, edge);
                CachedDanmakuRenderer.submit(state, matrices, nodeCollector);
            }
            matrices.popPose();
            if (accepted) return;
        }
        if (state.orbFrame != null && state.outlineColor == 0) {
            state.orbFrame.append(state, matrices, nodeCollector, cameraRenderState);
            return;
        }
        if (state.itemRenderState == null) {
            // The static model was eligible, but this render pass did not prepare a batch.
            state.itemRenderState = new ItemStackRenderState();
            this.itemModelResolver.updateForTopItem(state.itemRenderState, state.itemStack,
                    ItemDisplayContext.FIXED, null, null, 0);
        }
        if (LunarBulletVisuals.isBullet(state.itemStack)) {
            matrices.pushPose();
            matrices.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(state.partialTick, state.yRotO, state.yRot)));
            matrices.mulPose(Axis.XP.rotationDegrees(Mth.rotLerp(state.partialTick, state.xRotO, state.xRot)));
            matrices.scale(state.scale, state.scale, state.scale);
        } else if (state.tile) {
            this.modifyPoseStack(state, matrices);
        } else {
            this.modifyPoseStackFlat(state, matrices);
        }
        state.itemRenderState.submit(matrices, nodeCollector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        DanmakuGlow.submit(state, matrices, nodeCollector);
        if (edge > 0) {
            sidePose(matrices, edge);
            state.itemRenderState.submit(matrices, nodeCollector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        }
        matrices.popPose();
    }

    // The existing face keeps its world-space attitude. A narrow orthogonal face fills
    // only the grazing angles. Both faces have the same +Y flight axis, tip and centre.
    private static float edgeWidth(DanmakuEntityRenderState state, Vec3 eye) {
        var normal = state.flightOrientation.transformPositiveZ(new Vector3f());
        double dx = eye.x - state.x, dy = eye.y - state.y - .25 * state.scale, dz = eye.z - state.z;
        double depth = dx * normal.x + dy * normal.y + dz * normal.z;
        double distance2 = dx * dx + dy * dy + dz * dz;
        if (distance2 < 1e-6 || depth * depth >= .09 * distance2) return 0;
        float width = .26f * (1f - (float) (depth * depth / (.09 * distance2)));
        return width < .04f ? 0 : width;
    }

    private static void sidePose(PoseStack pose, float width) {
        pose.mulPose(Axis.YP.rotationDegrees(90));
        pose.scale(width, 1, width);
    }

    public void modifyPoseStack(DanmakuEntityRenderState state, PoseStack matrices) {
        matrices.pushPose();
        matrices.scale(state.scale, state.scale, state.scale);
        matrices.translate(0.0f, 0.25f, 0.0f);
        if (state.flightOrientation != null) {
            matrices.mulPose(state.flightOrientation);
        } else if (this.entityRenderDispatcher.camera != null) {
            var cameraRotation = this.entityRenderDispatcher.camera.rotation();
            matrices.mulPose(cameraRotation);
            if (state.alignToFlight) {
                matrices.mulPose(Axis.ZP.rotation(state.flightRotation));
            }
        }
        matrices.mulPose(Axis.YP.rotationDegrees(180.0f));
        if (state.yinYang) {
            matrices.mulPose(Axis.ZP.rotationDegrees((state.ageInTicks * 7.5f) % 360f));
        } else if (isType(state, DanmakuTypes.STAR)) {
            // After the camera billboard transform, the local Z axis is the
            // screen normal; this produces a true 2D spin like a Touhou star.
            matrices.mulPose(Axis.ZP.rotation(Mth.rotLerpRad(
                    state.partialTick, state.rollO, state.roll
            )));
        }
    }

    private static boolean isType(DanmakuEntityRenderState state, DanmakuType type) {
        return state.itemStack.is(type.getItemHolder().asItem()) || type.getId().equals(state.properties.templateId());
    }

    public void modifyPoseStackFlat(DanmakuEntityRenderState state, PoseStack matrices) {
        matrices.pushPose();
        matrices.scale(state.scale, state.scale, state.scale);
        matrices.mulPose(Axis.YP.rotationDegrees(Mth.lerp(state.partialTick, state.yRotO, state.yRot) - 90.0f));
        matrices.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(state.partialTick, state.xRotO, state.xRot)));
        matrices.mulPose(Axis.XP.rotationDegrees(90.0f));
        matrices.mulPose(Axis.ZP.rotationDegrees(-90.0f));
    }

    private static void submitWarning(DanmakuEntityRenderState state, PoseStack matrices, SubmitNodeCollector collector, Vec3 eye) {
        Vec3 view = eye.subtract(state.x, state.y, state.z).normalize();
        Vec3 streak = state.streak;
        float radius = state.halo;
        float turn = state.ageInTicks * .045f;
        int rgb = state.imminent ? 0xffedaa : 0xe8d5ee;
        collector.submitCustomGeometry(matrices, RenderTypes.lightning(), (pose, vertices) -> {
            if (streak != Vec3.ZERO) {
                Vec3 side = streak.cross(view).normalize().scale(.038);
                trailVertex(vertices, pose, side, rgb, 155);
                trailVertex(vertices, pose, side.scale(-1), rgb, 155);
                trailVertex(vertices, pose, streak.scale(-1).subtract(side.scale(.15)), rgb, 0);
                trailVertex(vertices, pose, streak.scale(-1).add(side.scale(.15)), rgb, 0);
            }
            if (radius <= 0) return;
            Vec3 right = view.cross(Math.abs(view.y) < .95 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0)).normalize();
            Vec3 up = view.cross(right);
            for (int i = 0; i < 8; i++) {
                double a = turn + Math.PI * i / 4;
                Vec3 dir = right.scale(Math.cos(a)).add(up.scale(Math.sin(a)));
                Vec3 side = dir.cross(view).scale(radius * .14);
                Vec3 base = dir.scale(radius);
                Vec3 tip = dir.scale(radius * 1.12);
                trailVertex(vertices, pose, base.subtract(side), rgb, 160);
                trailVertex(vertices, pose, base.add(side), rgb, 160);
                trailVertex(vertices, pose, tip.add(side), rgb, 90);
                trailVertex(vertices, pose, tip.subtract(side), rgb, 90);
            }
        });
    }

    private static void extractPapilioTrail(DanmakuEntity entity, DanmakuEntityRenderState state) {
        var motion = entity.getDanmakuMotion();
        if (motion.segments().isEmpty()) return;
        var curve = motion.segments().getFirst();
        var dye = state.itemStack.get(DataComponents.DYED_COLOR);
        if (dye == null || !curve.is(MotionSegment.ACCELERATE_VECTOR) || curve.duration() <= 0) return;
        double n = curve.duration();
        Vec3 a = curve.axis().scale(0.99F);
        Vec3 v = motion.velocity().scale(0.99F);
        // The arc's lateral movement cancels at the endpoint, so forward progress measures its phase.
        Vec3 step = v.add(a.scale((n + 1) * 0.5));
        if (step.lengthSqr() < 1.0E-6) return;
        Vec3 distance = new Vec3(state.x, state.y, state.z).subtract(motion.origin());
        double t = Math.clamp(distance.dot(step) / step.lengthSqr(), 0, n);
        // Leave the first three blocks of flight clear, including the first-person camera.
        state.trailTicks = Math.clamp(t - 3.0 / step.length(), 0, 3.6);
        state.trailVelocity = v.add(a.scale(t + 0.5));
        state.trailAcceleration = a;
        state.trailColor = dye.rgb();
    }

    private static void submitPapilioTrail(DanmakuEntityRenderState state, PoseStack matrices, SubmitNodeCollector collector, Vec3 eye) {
        Vec3 viewer = eye.subtract(state.x, state.y, state.z);
        Vec3 velocity = state.trailVelocity, acceleration = state.trailAcceleration;
        double limit = state.trailTicks;
        int color = state.trailColor;
        collector.submitCustomGeometry(matrices, RenderTypes.lightning(), (pose, vertices) -> {
            // Broken, tapered strokes leave the animated wings and their convergence point readable.
            for (int i = 0; i < TRAIL_STROKES.length && TRAIL_STROKES[i] < limit; i += 2) {
                double from = TRAIL_STROKES[i], to = Math.min(TRAIL_STROKES[i + 1], limit);
                Vec3 p = velocity.scale(-from).add(acceleration.scale(0.5 * from * from));
                Vec3 q = velocity.scale(-to).add(acceleration.scale(0.5 * to * to));
                Vec3 side = q.subtract(p).cross(viewer.subtract(p)).normalize();
                Vec3 head = side.scale(0.085 * (1 - 0.21 * from));
                Vec3 tail = side.scale(0.044 * (1 - 0.23 * to));
                int alpha = (int)(220 - 42 * from);
                trailVertex(vertices, pose, p.subtract(head), color, alpha);
                trailVertex(vertices, pose, p.add(head), color, alpha);
                trailVertex(vertices, pose, q.add(tail), color, alpha / 2);
                trailVertex(vertices, pose, q.subtract(tail), color, alpha / 2);
            }
        });
    }

    private static void trailVertex(VertexConsumer buffer, PoseStack.Pose pose, Vec3 p, int rgb, int alpha) {
        buffer.addVertex(pose, (float)p.x, (float)p.y, (float)p.z).setColor((alpha << 24) | (rgb & 0xffffff));
    }

    @Override
    public DanmakuEntityRenderState createRenderState() {
        return new DanmakuEntityRenderState();
    }
}
