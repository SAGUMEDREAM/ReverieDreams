package cc.thonly.reverie_dreams.client.renderer;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.ReverieDreamsClient;
import cc.thonly.reverie_dreams.client.renderer.danmaku.IrisShaderStatus;
import cc.thonly.reverie_dreams.world.gensokyo.GensokyoBoundary;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryStack;

import java.util.OptionalInt;

/** A single depth-aware scene pass before the hand and HUD. No server-side particles. */
public final class HakureiVeilRenderer {
    private static final Identifier GAP = ReverieDreams.id("textures/entity/gap_portal.png");
    private static final RenderPipeline PIPELINE = RenderPipeline.builder(RenderPipelines.POST_PROCESSING_SNIPPET)
            .withLocation(ReverieDreams.id("pipeline/hakurei_veil"))
            .withVertexShader("core/screenquad")
            .withFragmentShader(ReverieDreams.id("post/hakurei_veil"))
            .withUniform("Veil", UniformType.UNIFORM_BUFFER)
            .withSampler("WorldDepth").withSampler("Scene").withSampler("Gap")
            .build();
    private static final BoundaryVeil veil = new BoundaryVeil();
    private static TextureTarget scene;
    private static boolean unavailable;
    private static BoundaryVeil.Region region;
    private static int playerId;
    private static double distance;

    private HakureiVeilRenderer() {}

    private static boolean visible(LocalPlayer player) {
        return player != null && !player.isSpectator() && GensokyoBoundary.applies(player.level());
    }

    public static void tick(Minecraft mc) {
        var player = mc.player;
        if (!visible(player) || mc.getCameraEntity() != player) {
            reset();
            return;
        }
        var level = player.level();
        var bounds = GensokyoBoundary.playerBounds(level);
        distance = BoundaryVeil.clearance(bounds, player.getRootVehicle().getBoundingBox());
        if (distance >= BoundaryVeil.RANGE) {
            reset();
            return;
        }
        if (mc.isPaused()) return;
        if (playerId != player.getId()) reset();
        playerId = player.getId();
        var eye = player.getEyePosition();
        var biome = level.getBiome(player.blockPosition()).unwrapKey().map(k -> k.identifier().getPath()).orElse("");
        region = BoundaryVeil.Region.at(eye.x - bounds.x(), eye.z - bounds.z(), biome);
        boolean pulse = veil.update(distance, eye, level.getGameTime());
        if (pulse) {
            level.playLocalSound(eye.x, eye.y, eye.z, SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.AMBIENT, .45f, .82f, false);
        }

        // Keep a light local warning even with shader packs or screen effects disabled.
        var random = level.getRandom();
        double dx = BoundaryVeil.edge(eye.x, bounds.x(), bounds.width());
        double dz = BoundaryVeil.edge(eye.z, bounds.z(), bounds.depth());
        boolean side = Math.abs(dx) < Math.abs(dz);
        double speed = side ? Math.signum(dx) * player.getDeltaMovement().x : Math.signum(dz) * player.getDeltaMovement().z;
        double approach = distance - Math.clamp(speed * 8, 0, 24);
        // Close-range impact sparks belong to the veil pass. A world-space particle
        // at the player's nose can obscure the whole seal from first person.
        if (approach < 24 && random.nextInt(approach < 5 ? 5 : 9) == 0) {
            double offset = (random.nextDouble() - .5) * 12;
            double height = (random.nextDouble() - .4) * 5;
            double x = eye.x + (side ? dx * .96 : offset);
            double z = eye.z + (side ? offset : dz * .96);
            if (bounds.contains(x, z) && eye.distanceToSqr(x, eye.y + height, z) > 6.25)
                level.addParticle(region.particle, x, eye.y + height, z,
                        side ? -.003 * dx : 0, .015, side ? 0 : -.003 * dz);
        }
    }

    private static void reset() {
        region = null;
        veil.reset();
        close();
    }

    public static void close() {
        if (scene != null) {
            scene.destroyBuffers();
            scene = null;
        }
    }

    public static void draw(Matrix4f projection, float partial) {
        var mc = Minecraft.getInstance();
        var player = mc.player;
        if (region == null || unavailable || !visible(player) || player.getId() != playerId
                || mc.getCameraEntity() != player || IrisShaderStatus.active()) return;
        var state = mc.gameRenderer.getGameRenderState();
        float scale = state.optionsRenderState.screenEffectScale;
        var target = mc.getMainRenderTarget();
        if (scale <= 0 || target.getDepthTextureView() == null || target.getColorTextureView() == null) return;
        var camera = state.levelRenderState.cameraRenderState;
        long now = player.level().getGameTime();
        Vec3 center = veil.center(player.getEyePosition(partial), now);
        Vec3 eye = camera.pos.subtract(center);
        var b = GensokyoBoundary.playerBounds(player.level());
        double dx = BoundaryVeil.edge(center.x, b.x(), b.width());
        double dz = BoundaryVeil.edge(center.z, b.z(), b.depth());
        var device = RenderSystem.getDevice();
        var encoder = device.createCommandEncoder();
        try (var stack = MemoryStack.stackPush()) {
            if (scene == null) scene = new TextureTarget("Hakurei refraction", target.width, target.height, false);
            else if (scene.width != target.width || scene.height != target.height) scene.resize(target.width, target.height);
            encoder.copyTextureToTexture(target.getColorTexture(), scene.getColorTexture(), 0, 0, 0, 0, 0, target.width, target.height);
            var params = stack.calloc(128);
            new Matrix4f(projection).mul(camera.viewRotationMatrix).invert().get(0, params);
            params.putFloat(64, (float) eye.x).putFloat(68, (float) eye.y).putFloat(72, (float) eye.z)
                    .putFloat(76, veil.age(now, partial));
            params.putFloat(80, (float) dx).putFloat(84, (float) dz)
                    .putFloat(88, (float) distance).putFloat(92, (now % 72000 + partial) / 20f);
            params.putFloat(96, (region.tint >> 16) / 255f).putFloat(100, ((region.tint >> 8) & 255) / 255f)
                    .putFloat(104, (region.tint & 255) / 255f).putFloat(108, scale);
            params.putFloat(112, device.isZZeroToOne() ? 1 : 0)
                    .putFloat(116, (float) (center.y % 256))
                    .putFloat(120, (float) ((Math.signum(dz) * center.x - Math.signum(dx) * center.z) % 256));
            var gap = mc.getTextureManager().getTexture(GAP);
            var samplers = RenderSystem.getSamplerCache();
            try (var buffer = device.createBuffer(() -> "Veil parameters", GpuBuffer.USAGE_UNIFORM, params);
                 var pass = encoder.createRenderPass(() -> "Hakurei veil", target.getColorTextureView(), OptionalInt.empty())) {
                pass.setPipeline(PIPELINE);
                pass.setUniform("Veil", buffer);
                pass.bindTexture("WorldDepth", target.getDepthTextureView(), samplers.getClampToEdge(FilterMode.NEAREST));
                pass.bindTexture("Scene", scene.getColorTextureView(), samplers.getClampToEdge(FilterMode.LINEAR));
                pass.bindTexture("Gap", gap.getTextureView(), samplers.getClampToEdge(FilterMode.NEAREST));
                pass.draw(0, 3);
            }
        } catch (RuntimeException failure) {
            unavailable = true;
            close();
            ReverieDreamsClient.LOGGER.warn("Hakurei veil unavailable, keeping local boundary particles", failure);
        }
    }
}
