package cc.thonly.reverie_dreams.client.renderer.danmaku;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.ReverieDreamsClient;
import cc.thonly.reverie_dreams.client.renderer.entity.state.DanmakuEntityRenderState;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.component.DataComponents;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL43;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.OptionalInt;

/**
 * Static billboard meshes, with one compact transform per visible projectile.
 */
public final class DanmakuInstancedRenderer {
    public static final int STRIDE = 48;
    public static final int CHUNK = 256;
    private static final int BLOCK_BYTES = STRIDE * CHUNK;
    private static final Map<LevelRenderState, Frame> FRAMES = new IdentityHashMap<>();
    private static final Map<OrbSpriteCache.Sprite, Mesh> MESHES = new IdentityHashMap<>();
    private static RenderPipeline pipeline;
    private static GpuBuffer instances;
    private static ByteBuffer staging;
    private static boolean failed;
    private static long frameNumber;
    private static Stats stats = new Stats(0, 0, 0, 0);

    private DanmakuInstancedRenderer() {
    }

    public static boolean enabled() {
        return DanmakuRenderOptions.batchOrbs() && SodiumSpriteActivity.available()
                && (!IrisShaderStatus.active() || IrisDanmakuBridge.INSTANCE.available());
    }

    public static void prepare(LevelRenderState level) {
        FRAMES.remove(level);
        var sprites = DanmakuSpriteRenderer.prepare(level);
        if (!enabled())
            return;
        Frame frame = new Frame(sprites);
        for (var entity : level.entityRenderStates) {
            if (entity instanceof DanmakuEntityRenderState state && state.display
                    && (state.instanceSprite != null || sprites != null && state.cachedSprite != null)) {
                state.instanceFrame = frame;
            }
        }
        FRAMES.put(level, frame);
    }

    private static RenderPipeline pipeline() {
        if (pipeline == null) {
            var base = Sheets.cutoutItemSheet().pipeline();
            var builder = RenderPipeline.builder()
                    .withLocation(ReverieDreams.id("pipeline/danmaku_instanced"))
                    .withVertexShader(ReverieDreams.id("core/danmaku_instanced"))
                    .withFragmentShader("core/item")
                    .withShaderDefine("ALPHA_CUTOUT", 0.1f)
                    .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
                    .withUniform("Projection", UniformType.UNIFORM_BUFFER)
                    .withUniform("Fog", UniformType.UNIFORM_BUFFER)
                    .withUniform("Lighting", UniformType.UNIFORM_BUFFER)
                    .withUniform("DanmakuInstances", UniformType.UNIFORM_BUFFER)
                    .withSampler("Sampler0").withSampler("Sampler2")
                    .withVertexFormat(DefaultVertexFormat.ENTITY, VertexFormat.Mode.QUADS)
                    .withCull(base.isCull())
                    .withColorTargetState(base.getColorTargetState());
            DepthStencilState depthStencilState = base.getDepthStencilState();
            if (depthStencilState != null) {
                builder.withDepthStencilState(depthStencilState);
            }
            pipeline = builder.build();
        }
        return pipeline;
    }

    private static boolean ready() {
        if (IrisShaderStatus.active())
            return IrisDanmakuBridge.INSTANCE.available();
        if (failed)
            return false;
        try {
            if (!RenderSystem.getDevice().precompilePipeline(pipeline()).isValid()) {
                throw new IllegalStateException("Danmaku instance shader did not compile");
            }
            return true;
        } catch (RuntimeException failure) {
            fail(failure);
            return false;
        }
    }

    private static void fail(RuntimeException failure) {
        if (!failed)
            ReverieDreamsClient.LOGGER.warn("Using native danmaku rendering after instance renderer failure", failure);
        failed = true;
    }

    public static final class Frame {
        private final Map<Mesh, Records> batches = new LinkedHashMap<>();
        private final DanmakuSpriteRenderer.Frame sprites;
        private Boolean usable;
        private final boolean iris = IrisShaderStatus.active();
        private final boolean shadow = iris && IrisDanmakuBridge.INSTANCE.shadowPass();

        private Frame(DanmakuSpriteRenderer.Frame sprites) {
            this.sprites = sprites;
        }

        public boolean append(DanmakuEntityRenderState state, PoseStack.Pose pose) {
            if (sprites != null && sprites.append(state, pose)) return true;
            if (state.instanceSprite == null) return false;
            if (usable == null)
                usable = ready();
            if (!usable)
                return false;
            try {
                Mesh mesh = MESHES.get(state.instanceSprite);
                if (mesh == null || mesh.iris != iris) {
                    if (mesh != null)
                        mesh.close();
                    mesh = new Mesh(state.instanceSprite, iris);
                    MESHES.put(state.instanceSprite, mesh);
                }
                mesh.lastUsed = frameNumber;
                batches.computeIfAbsent(mesh, ignored -> new Records()).add(state, pose);
                return true;
            } catch (RuntimeException failure) {
                if (iris)
                    IrisDanmakuBridge.INSTANCE.block(failure);
                else
                    fail(failure);
                usable = false;
                return false;
            }
        }
    }

    private static final class Records {
        int count;
        float[] transforms = new float[8 * 64];
        int[] colors = new int[64], lights = new int[64];
        long[] identifiers = new long[64];
        final Quaternionf rotation = new Quaternionf();

        void add(DanmakuEntityRenderState state, PoseStack.Pose pose) {
            if (count == colors.length) {
                transforms = Arrays.copyOf(transforms, transforms.length * 2);
                colors = Arrays.copyOf(colors, colors.length * 2);
                lights = Arrays.copyOf(lights, lights.length * 2);
                identifiers = Arrays.copyOf(identifiers, identifiers.length * 2);
            }
            var matrix = pose.pose();
            matrix.getUnnormalizedRotation(rotation).normalize();
            int at = count * 8;
            transforms[at] = matrix.m30();
            transforms[at + 1] = matrix.m31();
            transforms[at + 2] = matrix.m32();
            transforms[at + 3] = (float) Math.sqrt(matrix.m00() * matrix.m00() + matrix.m01() * matrix.m01() + matrix.m02() * matrix.m02());
            transforms[at + 4] = rotation.x;
            transforms[at + 5] = rotation.y;
            transforms[at + 6] = rotation.z;
            transforms[at + 7] = rotation.w;
            var dye = state.itemStack.get(DataComponents.DYED_COLOR);
            colors[count] = dye == null ? -1 : 0xFF000000 | dye.rgb();
            lights[count] = state.lightCoords;
            identifiers[count] = IrisShaderStatus.active() ? IrisDanmakuBridge.INSTANCE.identifiers(state.itemStack) : 0;
            count++;
        }

        void write(ByteBuffer target, int first, int size) {
            for (int i = first; i < first + size; i++) {
                for (int k = 0; k < 8; k++)
                    target.putFloat(transforms[i * 8 + k]);
                target.putInt(colors[i]).putInt(lights[i]).putLong(identifiers[i]);
            }
        }
    }

    public static void draw(LevelRenderState level) {
        DanmakuSpriteRenderer.drawOpaque(level);
        Frame frame = FRAMES.remove(level);
        frameNumber++;
        MESHES.values().removeIf(mesh -> {
            if (frameNumber - mesh.lastUsed <= 300)
                return false;
            mesh.close();
            return true;
        });
        if (frame == null || frame.batches.isEmpty()) {
            stats = new Stats(0, 0, 0, 0);
            return;
        }
        var type = Sheets.cutoutItemSheet();
        var target = type.outputTarget().getRenderTarget();
        var color = RenderSystem.outputColorTextureOverride != null ? RenderSystem.outputColorTextureOverride : target.getColorTextureView();
        var depth = RenderSystem.outputDepthTextureOverride != null ? RenderSystem.outputDepthTextureOverride : target.getDepthTextureView();
        int rendered = 0, draws = 0, fallback = 0;
        long bytes = 0;
        int alignment = RenderSystem.getDevice().getUniformOffsetAlignment();
        if (frame.iris)
            alignment = Math.max(alignment, GL43.glGetInteger(GL43.GL_SHADER_STORAGE_BUFFER_OFFSET_ALIGNMENT));
        int blockStride = ((BLOCK_BYTES + alignment - 1) / alignment) * alignment;
        int blocks = frame.batches.values().stream().mapToInt(r -> (r.count + CHUNK - 1) / CHUNK).sum();
        int required = Math.multiplyExact(blocks, blockStride);
        boolean usable = color != null && depth != null && ready();
        if (usable) {
            try {
                if (instances == null || instances.size() < required) {
                    if (instances != null)
                        instances.close();
                    instances = RenderSystem.getDevice().createBuffer(() -> "Danmaku frame instances",
                            GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, required);
                }
                if (staging == null || staging.capacity() < required) {
                    if (staging != null)
                        MemoryUtil.memFree(staging);
                    staging = MemoryUtil.memAlloc(required);
                }
                staging.clear().limit(required);
                int offset = 0;
                for (Records records : frame.batches.values()) {
                    for (int first = 0; first < records.count; first += CHUNK) {
                        staging.position(offset);
                        records.write(staging, first, Math.min(CHUNK, records.count - first));
                        offset += blockStride;
                    }
                }
                staging.position(0);
                RenderSystem.getDevice().createCommandEncoder().writeToBuffer(instances.slice(0, required), staging);
                bytes = required;
            } catch (RuntimeException failure) {
                if (frame.iris)
                    IrisDanmakuBridge.INSTANCE.block(failure);
                else
                    fail(failure);
                usable = false;
            }
        }
        boolean previousLevel = frame.iris && IrisDanmakuBridge.INSTANCE.enterLevel();
        try {
            var transform = RenderSystem.getDynamicUniforms().writeTransform(frame.shadow ? new Matrix4f() : level.cameraRenderState.viewRotationMatrix,
                    new Vector4f(1), new Vector3f(), new Matrix4f());
            var client = Minecraft.getInstance();
            var atlas = client.getTextureManager().getTexture(TextureAtlas.LOCATION_ITEMS);
            var lightmap = client.gameRenderer.levelLightmap();
            int offset = 0;
            for (var entry : frame.batches.entrySet()) {
                Mesh mesh = entry.getKey();
                Records records = entry.getValue();
                try {
                    SodiumSpriteActivity.mark(mesh.sprite);
                } catch (RuntimeException failure) {
                    fail(failure);
                    usable = false;
                }
                var indices = RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS);
                var indexBuffer = indices.getBuffer(mesh.indexCount);
                for (int first = 0; first < records.count; first += CHUNK) {
                    int count = Math.min(CHUNK, records.count - first);
                    boolean issued = false;
                    if (usable) {
                        try (var pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                                () -> "Instanced danmaku", color, OptionalInt.empty(), depth, OptionalDouble.empty())) {
                            pass.setPipeline(frame.iris ? type.pipeline() : pipeline());
                            RenderSystem.bindDefaultUniforms(pass);
                            pass.setUniform("DynamicTransforms", transform);
                            if (!frame.iris)
                                pass.setUniform("DanmakuInstances", instances.slice(offset, BLOCK_BYTES));
                            pass.bindTexture("Sampler0", atlas.getTextureView(), atlas.getSampler());
                            pass.bindTexture("Sampler2", lightmap, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
                            pass.setVertexBuffer(0, mesh.vertices);
                            pass.setIndexBuffer(indexBuffer, indices.type());
                            if (frame.iris)
                                IrisDanmakuBridge.INSTANCE.begin(mesh.vertices, indexBuffer, mesh.format,
                                        indices.type() == VertexFormat.IndexType.SHORT ? GL11.GL_UNSIGNED_SHORT : GL11.GL_UNSIGNED_INT,
                                        mesh.indexCount, count, instances, offset, BLOCK_BYTES);
                            try {
                                pass.drawIndexed(0, 0, mesh.indexCount, count);
                            } finally {
                                if (frame.iris)
                                    IrisDanmakuBridge.INSTANCE.end();
                            }
                            issued = true;
                            rendered += count;
                            draws++;
                        } catch (RuntimeException failure) {
                            if (!frame.iris)
                                fail(failure);
                            usable = false;
                            if (!issued) {
                                drawCpu(mesh.sprite, records, first, count);
                                fallback += count;
                            }
                        }
                    } else {
                        drawCpu(mesh.sprite, records, first, count);
                        fallback += count;
                    }
                    offset += blockStride;
                }
            }
            stats = new Stats(rendered, draws, bytes, fallback);
        } finally {
            if (frame.iris)
                IrisDanmakuBridge.INSTANCE.restoreLevel(previousLevel);
        }
    }

    private static void drawCpu(OrbSpriteCache.Sprite sprite, Records records, int first, int count) {
        long previousIds = IrisShaderStatus.active() ? IrisDanmakuBridge.INSTANCE.identifiers() : 0;
        try (ByteBufferBuilder allocator = new ByteBufferBuilder(4096)) {
            var builder = new BufferBuilder(allocator, VertexFormat.Mode.QUADS, DefaultVertexFormat.ENTITY);
            Quaternionf rotation = new Quaternionf();
            Vector3f vertex = new Vector3f(), normal = new Vector3f();
            for (int i = first; i < first + count; i++) {
                if (IrisShaderStatus.active())
                    IrisDanmakuBridge.INSTANCE.setIdentifiers(records.identifiers[i]);
                int at = i * 8;
                rotation.set(records.transforms[at + 4], records.transforms[at + 5], records.transforms[at + 6], records.transforms[at + 7]);
                for (var face : sprite.faces()) {
                    rotation.transform(face.normalX(), face.normalY(), face.normalZ(), normal);
                    float[] source = face.vertices();
                    for (int v = 0; v < source.length; v += OrbSpriteCache.Face.STRIDE) {
                        rotation.transform(source[v], source[v + 1], source[v + 2], vertex).mul(records.transforms[at + 3]);
                        builder.addVertex(vertex.x + records.transforms[at], vertex.y + records.transforms[at + 1], vertex.z + records.transforms[at + 2],
                                face.dyed() ? records.colors[i] : -1, source[v + 3], source[v + 4], OverlayTexture.NO_OVERLAY, records.lights[i],
                                normal.x, normal.y, normal.z);
                    }
                }
            }
            Sheets.cutoutItemSheet().draw(builder.buildOrThrow());
        } finally {
            if (IrisShaderStatus.active())
                IrisDanmakuBridge.INSTANCE.setIdentifiers(previousIds);
        }
    }

    private static final class Mesh {
        final OrbSpriteCache.Sprite sprite;
        final GpuBuffer vertices;
        final int indexCount;
        final VertexFormat format;
        final boolean iris;
        long lastUsed;

        Mesh(OrbSpriteCache.Sprite sprite, boolean iris) {
            this.sprite = sprite;
            this.iris = iris;
            boolean previousLevel = iris && IrisDanmakuBridge.INSTANCE.enterLevel();
            indexCount = sprite.faces().length * 6;
            try (ByteBufferBuilder allocator = new ByteBufferBuilder(4096)) {
                var builder = new BufferBuilder(allocator, VertexFormat.Mode.QUADS, DefaultVertexFormat.ENTITY);
                for (var face : sprite.faces()) {
                    float[] source = face.vertices();
                    for (int v = 0; v < source.length; v += OrbSpriteCache.Face.STRIDE) {
                        builder.addVertex(source[v], source[v + 1], source[v + 2], face.dyed() ? 0x00FFFFFF : -1,
                                source[v + 3], source[v + 4], OverlayTexture.NO_OVERLAY, 0, face.normalX(), face.normalY(), face.normalZ());
                    }
                }
                try (MeshData data = builder.buildOrThrow()) {
                    format = data.drawState().format();
                    vertices = RenderSystem.getDevice().createBuffer(() -> "Danmaku billboard mesh", GpuBuffer.USAGE_VERTEX, data.vertexBuffer());
                }
            } finally {
                if (iris)
                    IrisDanmakuBridge.INSTANCE.restoreLevel(previousLevel);
            }
        }

        void close() {
            if (iris)
                IrisDanmakuBridge.INSTANCE.releaseMesh(vertices);
            vertices.close();
        }
    }

    public static Stats statistics() {
        return stats;
    }

    public record Stats(int instances, int drawCalls, long uploadedBytes, int cpuFallbacks) {
    }

    public static void reset() {
        DanmakuSpriteRenderer.reset();
        FRAMES.clear();
        MESHES.values().forEach(Mesh::close);
        IrisDanmakuBridge.INSTANCE.invalidate();
        MESHES.clear();
        if (instances != null)
            instances.close();
        instances = null;
        if (staging != null)
            MemoryUtil.memFree(staging);
        staging = null;
        failed = false;
        stats = new Stats(0, 0, 0, 0);
    }
}
