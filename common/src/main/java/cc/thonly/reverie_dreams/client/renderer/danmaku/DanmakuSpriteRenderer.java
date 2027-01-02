package cc.thonly.reverie_dreams.client.renderer.danmaku;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.ReverieDreamsClient;
import cc.thonly.reverie_dreams.client.renderer.entity.state.DanmakuEntityRenderState;
import cc.thonly.reverie_dreams.mixin.client.DanmakuGlBufferAccessor;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.opengl.GlSampler;
import com.mojang.blaze3d.opengl.GlTexture;
import com.mojang.blaze3d.preprocessor.GlslPreprocessor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.lwjgl.opengl.GL33C.GL_ACTIVE_TEXTURE;
import static org.lwjgl.opengl.GL33C.GL_ARRAY_BUFFER;
import static org.lwjgl.opengl.GL33C.GL_ARRAY_BUFFER_BINDING;
import static org.lwjgl.opengl.GL33C.GL_BLEND;
import static org.lwjgl.opengl.GL33C.GL_BLEND_DST_ALPHA;
import static org.lwjgl.opengl.GL33C.GL_BLEND_DST_RGB;
import static org.lwjgl.opengl.GL33C.GL_BLEND_EQUATION_ALPHA;
import static org.lwjgl.opengl.GL33C.GL_BLEND_EQUATION_RGB;
import static org.lwjgl.opengl.GL33C.GL_BLEND_SRC_ALPHA;
import static org.lwjgl.opengl.GL33C.GL_BLEND_SRC_RGB;
import static org.lwjgl.opengl.GL33C.GL_COLOR_ATTACHMENT0;
import static org.lwjgl.opengl.GL33C.GL_COLOR_WRITEMASK;
import static org.lwjgl.opengl.GL33C.GL_COMPILE_STATUS;
import static org.lwjgl.opengl.GL33C.GL_CULL_FACE;
import static org.lwjgl.opengl.GL33C.GL_CURRENT_PROGRAM;
import static org.lwjgl.opengl.GL33C.GL_DEPTH_ATTACHMENT;
import static org.lwjgl.opengl.GL33C.GL_DEPTH_FUNC;
import static org.lwjgl.opengl.GL33C.GL_DEPTH_TEST;
import static org.lwjgl.opengl.GL33C.GL_DEPTH_WRITEMASK;
import static org.lwjgl.opengl.GL33C.GL_DRAW_FRAMEBUFFER;
import static org.lwjgl.opengl.GL33C.GL_DRAW_FRAMEBUFFER_BINDING;
import static org.lwjgl.opengl.GL33C.GL_FALSE;
import static org.lwjgl.opengl.GL33C.GL_FLOAT;
import static org.lwjgl.opengl.GL33C.GL_FRAGMENT_SHADER;
import static org.lwjgl.opengl.GL33C.GL_FRAMEBUFFER_COMPLETE;
import static org.lwjgl.opengl.GL33C.GL_FUNC_ADD;
import static org.lwjgl.opengl.GL33C.GL_LEQUAL;
import static org.lwjgl.opengl.GL33C.GL_LINK_STATUS;
import static org.lwjgl.opengl.GL33C.GL_ONE;
import static org.lwjgl.opengl.GL33C.GL_ONE_MINUS_SRC_ALPHA;
import static org.lwjgl.opengl.GL33C.GL_POLYGON_OFFSET_FILL;
import static org.lwjgl.opengl.GL33C.GL_SAMPLER_BINDING;
import static org.lwjgl.opengl.GL33C.GL_SCISSOR_TEST;
import static org.lwjgl.opengl.GL33C.GL_SRC_ALPHA;
import static org.lwjgl.opengl.GL33C.GL_STREAM_DRAW;
import static org.lwjgl.opengl.GL33C.GL_TEXTURE0;
import static org.lwjgl.opengl.GL33C.GL_TEXTURE2;
import static org.lwjgl.opengl.GL33C.GL_TEXTURE_2D;
import static org.lwjgl.opengl.GL33C.GL_TEXTURE_BINDING_2D;
import static org.lwjgl.opengl.GL33C.GL_TRIANGLE_STRIP;
import static org.lwjgl.opengl.GL33C.GL_UNIFORM_BUFFER;
import static org.lwjgl.opengl.GL33C.GL_UNIFORM_BUFFER_BINDING;
import static org.lwjgl.opengl.GL33C.GL_UNIFORM_BUFFER_SIZE;
import static org.lwjgl.opengl.GL33C.GL_UNIFORM_BUFFER_START;
import static org.lwjgl.opengl.GL33C.GL_UNSIGNED_INT;
import static org.lwjgl.opengl.GL33C.GL_VERTEX_ARRAY_BINDING;
import static org.lwjgl.opengl.GL33C.GL_VERTEX_SHADER;
import static org.lwjgl.opengl.GL33C.GL_VIEWPORT;
import static org.lwjgl.opengl.GL33C.glActiveTexture;
import static org.lwjgl.opengl.GL33C.glAttachShader;
import static org.lwjgl.opengl.GL33C.glBindBuffer;
import static org.lwjgl.opengl.GL33C.glBindBufferBase;
import static org.lwjgl.opengl.GL33C.glBindBufferRange;
import static org.lwjgl.opengl.GL33C.glBindFramebuffer;
import static org.lwjgl.opengl.GL33C.glBindSampler;
import static org.lwjgl.opengl.GL33C.glBindTexture;
import static org.lwjgl.opengl.GL33C.glBindVertexArray;
import static org.lwjgl.opengl.GL33C.glBlendEquationSeparate;
import static org.lwjgl.opengl.GL33C.glBlendFuncSeparate;
import static org.lwjgl.opengl.GL33C.glBufferData;
import static org.lwjgl.opengl.GL33C.glBufferSubData;
import static org.lwjgl.opengl.GL33C.glCheckFramebufferStatus;
import static org.lwjgl.opengl.GL33C.glColorMask;
import static org.lwjgl.opengl.GL33C.glCompileShader;
import static org.lwjgl.opengl.GL33C.glCreateProgram;
import static org.lwjgl.opengl.GL33C.glCreateShader;
import static org.lwjgl.opengl.GL33C.glDeleteBuffers;
import static org.lwjgl.opengl.GL33C.glDeleteFramebuffers;
import static org.lwjgl.opengl.GL33C.glDeleteProgram;
import static org.lwjgl.opengl.GL33C.glDeleteShader;
import static org.lwjgl.opengl.GL33C.glDeleteVertexArrays;
import static org.lwjgl.opengl.GL33C.glDepthFunc;
import static org.lwjgl.opengl.GL33C.glDepthMask;
import static org.lwjgl.opengl.GL33C.glDisable;
import static org.lwjgl.opengl.GL33C.glDrawArraysInstanced;
import static org.lwjgl.opengl.GL33C.glDrawBuffer;
import static org.lwjgl.opengl.GL33C.glEnable;
import static org.lwjgl.opengl.GL33C.glEnableVertexAttribArray;
import static org.lwjgl.opengl.GL33C.glFramebufferTexture2D;
import static org.lwjgl.opengl.GL33C.glGenBuffers;
import static org.lwjgl.opengl.GL33C.glGenFramebuffers;
import static org.lwjgl.opengl.GL33C.glGenVertexArrays;
import static org.lwjgl.opengl.GL33C.glGetBoolean;
import static org.lwjgl.opengl.GL33C.glGetBooleanv;
import static org.lwjgl.opengl.GL33C.glGetInteger;
import static org.lwjgl.opengl.GL33C.glGetInteger64i;
import static org.lwjgl.opengl.GL33C.glGetIntegeri;
import static org.lwjgl.opengl.GL33C.glGetIntegerv;
import static org.lwjgl.opengl.GL33C.glGetProgramInfoLog;
import static org.lwjgl.opengl.GL33C.glGetProgrami;
import static org.lwjgl.opengl.GL33C.glGetShaderInfoLog;
import static org.lwjgl.opengl.GL33C.glGetShaderi;
import static org.lwjgl.opengl.GL33C.glGetUniformBlockIndex;
import static org.lwjgl.opengl.GL33C.glGetUniformLocation;
import static org.lwjgl.opengl.GL33C.glIsEnabled;
import static org.lwjgl.opengl.GL33C.glLinkProgram;
import static org.lwjgl.opengl.GL33C.glShaderSource;
import static org.lwjgl.opengl.GL33C.glUniform1i;
import static org.lwjgl.opengl.GL33C.glUniformBlockBinding;
import static org.lwjgl.opengl.GL33C.glUniformMatrix4fv;
import static org.lwjgl.opengl.GL33C.glUseProgram;
import static org.lwjgl.opengl.GL33C.glVertexAttribDivisor;
import static org.lwjgl.opengl.GL33C.glVertexAttribIPointer;
import static org.lwjgl.opengl.GL33C.glVertexAttribPointer;
import static org.lwjgl.opengl.GL33C.glViewport;

/** Optional GL 3.3 sprite batches; shader packs keep the existing renderer. */
public final class DanmakuSpriteRenderer {
    private static final Map<LevelRenderState, Frame> FRAMES = new IdentityHashMap<>();
    private static final Map<OrbSpriteCache.Sprite, List<DanmakuSpriteQuad>> SHAPES = new IdentityHashMap<>();
    private static int program, vao, buffer, framebuffer, viewLocation;
    private static ByteBuffer staging;
    private static GlTexture atlasIdentity;
    private static boolean failed;
    private static Stats stats = new Stats(0, 0, 0, 0, 0);

    private DanmakuSpriteRenderer() {}

    static Frame prepare(LevelRenderState level) {
        FRAMES.remove(level);
        stats = new Stats(0, 0, 0, 0, 0);
        if (!DanmakuRenderOptions.spriteRendering() || IrisShaderStatus.active()) return null;
        Frame frame = new Frame();
        FRAMES.put(level, frame);
        return frame;
    }

    private static List<DanmakuSpriteQuad> shape(OrbSpriteCache.Sprite sprite) {
        return SHAPES.computeIfAbsent(sprite, key -> {
            List<DanmakuSpriteQuad> quads = new ArrayList<>();
            for (var face : key.faces()) {
                if (face.normalZ() > -0.999f) continue;
                boolean alpha = face.renderType() == Sheets.translucentItemSheet();
                if (!alpha && face.renderType() != Sheets.cutoutItemSheet()) return List.of();
                var quad = DanmakuSpriteQuad.capture(face, alpha);
                if (quad == null) return List.of();
                quads.add(quad);
            }
            return quads.size() >= 1 && quads.size() <= 2 ? List.copyOf(quads) : List.of();
        });
    }

    static final class Frame {
        private final List<Instance> opaque = new ArrayList<>(), translucent = new ArrayList<>();
        private int projectiles;

        boolean append(DanmakuEntityRenderState state, PoseStack.Pose pose) {
            var sprite = state.instanceSprite != null ? state.instanceSprite : state.cachedSprite;
            if (sprite == null || !ready()) return false;
            var quads = shape(sprite);
            if (quads.isEmpty()) return false;
            Matrix4f transform = new Matrix4f(pose.pose());
            if (quads.getFirst().edgeOn(transform)) return false;
            try {
                SodiumSpriteActivity.mark(sprite);
            } catch (RuntimeException failure) {
                fail(failure);
                return false;
            }
            var dye = state.itemStack.get(DataComponents.DYED_COLOR);
            int white = (state.opacity << 24) | 0xffffff;
            int tint = dye == null ? white : white & (0xff000000 | dye.rgb());
            int flags = state.imminent ? 12 : state.threat ? 4 : 0;
            for (var quad : quads) {
                (quad.translucent() || state.opacity < 255 ? translucent : opaque)
                        .add(new Instance(quad, transform, quad.dyed() ? tint : white, state.lightCoords, flags));
            }
            projectiles++;
            return true;
        }
    }

    private record Instance(DanmakuSpriteQuad quad, Matrix4f transform, int tint, int light, int flags) {
        double viewZ(Matrix4f view) {
            float[] v = quad.vertices();
            float x = (v[0] + v[10]) * 0.5f, y = (v[1] + v[11]) * 0.5f, z = (v[2] + v[12]) * 0.5f;
            float px = transform.m00() * x + transform.m10() * y + transform.m20() * z + transform.m30();
            float py = transform.m01() * x + transform.m11() * y + transform.m21() * z + transform.m31();
            float pz = transform.m02() * x + transform.m12() * y + transform.m22() * z + transform.m32();
            return view.m02() * px + view.m12() * py + view.m22() * pz + view.m32();
        }
    }

    static void drawOpaque(LevelRenderState level) {
        Frame frame = FRAMES.get(level);
        if (frame == null) return;
        stats = new Stats(frame.projectiles, 0, 0, 0, 0);
        draw(frame.opaque, level, Sheets.cutoutItemSheet(), false);
    }

    public static void drawTranslucent(LevelRenderState level) {
        Frame frame = FRAMES.remove(level);
        if (frame == null) return;
        frame.translucent.sort(Comparator.comparingDouble(instance -> instance.viewZ(level.cameraRenderState.viewRotationMatrix)));
        draw(frame.translucent, level, Sheets.translucentItemSheet(), true);
    }

    private static void draw(List<Instance> instances, LevelRenderState level, RenderType type, boolean translucent) {
        if (instances.isEmpty()) return;
        boolean issued = false;
        try (State saved = new State(); MemoryStack memory = MemoryStack.stackPush()) {
            var target = type.outputTarget().getRenderTarget();
            var color = RenderSystem.outputColorTextureOverride != null ? RenderSystem.outputColorTextureOverride : target.getColorTextureView();
            var depth = RenderSystem.outputDepthTextureOverride != null ? RenderSystem.outputDepthTextureOverride : target.getDepthTextureView();
            if (color == null || depth == null) throw new IllegalStateException("Sprite pass has no world color/depth");
            glBindFramebuffer(GL_DRAW_FRAMEBUFFER, framebuffer);
            glFramebufferTexture2D(GL_DRAW_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, ((GlTexture) color.texture()).glId(), color.baseMipLevel());
            glFramebufferTexture2D(GL_DRAW_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_TEXTURE_2D, ((GlTexture) depth.texture()).glId(), depth.baseMipLevel());
            glDrawBuffer(GL_COLOR_ATTACHMENT0);
            if (glCheckFramebufferStatus(GL_DRAW_FRAMEBUFFER) != GL_FRAMEBUFFER_COMPLETE) throw new IllegalStateException("Incomplete sprite framebuffer");
            glViewport(0, 0, color.texture().getWidth(color.baseMipLevel()), color.texture().getHeight(color.baseMipLevel()));
            glDisable(GL_SCISSOR_TEST);
            glDisable(GL_CULL_FACE);
            glDisable(GL_POLYGON_OFFSET_FILL);
            glEnable(GL_DEPTH_TEST);
            glDepthFunc(GL_LEQUAL);
            glDepthMask(type.pipeline().getDepthStencilState().writeDepth());
            glColorMask(true, true, true, true);
            if (translucent) {
                glEnable(GL_BLEND);
                glBlendEquationSeparate(GL_FUNC_ADD, GL_FUNC_ADD);
                glBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, GL_ONE, GL_ONE_MINUS_SRC_ALPHA);
            } else glDisable(GL_BLEND);
            glUseProgram(program);
            glUniformMatrix4fv(viewLocation, false, level.cameraRenderState.viewRotationMatrix.get(memory.mallocFloat(16)));
            bindUniform(0, RenderSystem.getProjectionMatrixBuffer());
            bindUniform(1, RenderSystem.getShaderFog());
            bindUniform(2, RenderSystem.getShaderLights());
            var client = Minecraft.getInstance();
            var atlas = client.getTextureManager().getTexture(TextureAtlas.LOCATION_ITEMS);
            glActiveTexture(GL_TEXTURE0);
            glBindTexture(GL_TEXTURE_2D, ((GlTexture) atlas.getTexture()).glId());
            glBindSampler(0, ((GlSampler) atlas.getSampler()).getId());
            glActiveTexture(GL_TEXTURE2);
            glBindTexture(GL_TEXTURE_2D, ((GlTexture) client.gameRenderer.levelLightmap().texture()).glId());
            glBindSampler(2, ((GlSampler) RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR)).getId());
            int bytes = Math.multiplyExact(instances.size(), DanmakuSpriteQuad.STRIDE);
            if (staging == null || staging.capacity() < bytes) {
                if (staging != null) MemoryUtil.memFree(staging);
                staging = MemoryUtil.memAlloc(Integer.highestOneBit(bytes - 1) << 1);
            }
            staging.clear();
            for (var instance : instances) instance.quad.write(staging, instance.transform, instance.tint, instance.light, instance.flags);
            staging.flip();
            glBindVertexArray(vao);
            glBindBuffer(GL_ARRAY_BUFFER, buffer);
            glBufferData(GL_ARRAY_BUFFER, staging.capacity(), GL_STREAM_DRAW);
            glBufferSubData(GL_ARRAY_BUFFER, 0, staging);
            glDrawArraysInstanced(GL_TRIANGLE_STRIP, 0, 4, instances.size());
            issued = true;
            stats = new Stats(stats.projectiles, stats.quads + instances.size(), stats.drawCalls + 1, stats.uploadedBytes + bytes, stats.cpuFallbacks);
        } catch (RuntimeException failure) {
            fail(failure);
            if (!issued) {
                drawCpu(instances, type);
                stats = new Stats(stats.projectiles, stats.quads, stats.drawCalls, stats.uploadedBytes, stats.cpuFallbacks + instances.size());
            }
        }
    }

    private static void drawCpu(List<Instance> instances, RenderType type) {
        try (ByteBufferBuilder allocator = new ByteBufferBuilder(4096)) {
            var builder = new BufferBuilder(allocator, VertexFormat.Mode.QUADS, DefaultVertexFormat.ENTITY);
            Vector3f point = new Vector3f(), normal = new Vector3f(), center = new Vector3f();
            for (var instance : instances) {
                instance.transform.transformDirection(0, 0, -1, normal).normalize();
                float[] v = instance.quad.vertices();
                instance.transform.transformPosition((v[0] + v[10]) * 0.5f, (v[1] + v[11]) * 0.5f, (v[2] + v[12]) * 0.5f, center);
                if (normal.dot(center) > 0) normal.negate();
                for (int i = 0; i < 4; i++) {
                    instance.transform.transformPosition(v[i * 5], v[i * 5 + 1], v[i * 5 + 2], point);
                    builder.addVertex(point.x, point.y, point.z, instance.tint,
                            v[i * 5 + 3], v[i * 5 + 4], OverlayTexture.NO_OVERLAY, instance.light, normal.x, normal.y, normal.z);
                }
            }
            type.draw(builder.buildOrThrow());
        }
    }

    private static void bindUniform(int binding, GpuBufferSlice slice) {
        if (slice == null) throw new IllegalStateException("Missing sprite world uniform " + binding);
        glBindBufferRange(GL_UNIFORM_BUFFER, binding, ((DanmakuGlBufferAccessor) slice.buffer()).reverie$handle(), slice.offset(), slice.length());
    }

    private static boolean ready() {
        if (failed) return false;
        var texture = Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_ITEMS).getTexture();
        if (!(texture instanceof GlTexture atlas)) return false;
        if (atlasIdentity != null && atlasIdentity != atlas) release();
        if (program != 0) return true;
        try (State saved = new State()) {
            int vertex = compile(GL_VERTEX_SHADER, "vsh"), fragment = 0;
            try {
                fragment = compile(GL_FRAGMENT_SHADER, "fsh");
                program = glCreateProgram();
                glAttachShader(program, vertex);
                glAttachShader(program, fragment);
                glLinkProgram(program);
                if (glGetProgrami(program, GL_LINK_STATUS) == GL_FALSE) throw new IllegalStateException(glGetProgramInfoLog(program));
            } finally {
                glDeleteShader(vertex);
                if (fragment != 0) glDeleteShader(fragment);
            }
            String[] blocks = {"Projection", "Fog", "Lighting"};
            for (int i = 0; i < blocks.length; i++) glUniformBlockBinding(program, glGetUniformBlockIndex(program, blocks[i]), i);
            glUseProgram(program);
            glUniform1i(glGetUniformLocation(program, "Sampler0"), 0);
            glUniform1i(glGetUniformLocation(program, "Sampler2"), 2);
            viewLocation = glGetUniformLocation(program, "View");
            vao = glGenVertexArrays(); buffer = glGenBuffers(); framebuffer = glGenFramebuffers();
            glBindVertexArray(vao);
            glBindBuffer(GL_ARRAY_BUFFER, buffer);
            int[] sizes = {3, 3, 3, 4, 4, 1, 1, 1};
            int[] offsets = {0, 12, 24, 36, 52, 68, 72, 76};
            for (int i = 0; i < sizes.length; i++) {
                glEnableVertexAttribArray(i);
                if (i < 5) glVertexAttribPointer(i, sizes[i], GL_FLOAT, false, DanmakuSpriteQuad.STRIDE, offsets[i]);
                else glVertexAttribIPointer(i, 1, GL_UNSIGNED_INT, DanmakuSpriteQuad.STRIDE, offsets[i]);
                glVertexAttribDivisor(i, 1);
            }
            atlasIdentity = atlas;
            return true;
        } catch (RuntimeException failure) {
            release();
            fail(failure);
            return false;
        }
    }

    private static int compile(int stage, String suffix) {
        var resources = Minecraft.getInstance().getResourceManager();
        GlslPreprocessor preprocessor = new GlslPreprocessor() {
            private final Set<Identifier> imports = new HashSet<>();
            @Override public String applyImport(boolean relative, String path) {
                Identifier name = Identifier.parse(path);
                Identifier id = name.withPath("shaders/include/" + name.getPath());
                if (!imports.add(id)) return null;
                return read(id);
            }
            private String read(Identifier id) {
                try (var stream = resources.getResourceOrThrow(id).open()) {
                    return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
                } catch (IOException failure) { throw new IllegalStateException("Cannot read sprite shader " + id, failure); }
            }
        };
        String source;
        try (var stream = resources.getResourceOrThrow(ReverieDreams.id("shaders/danmaku_sprite." + suffix)).open()) {
            source = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException failure) { throw new IllegalStateException(failure); }
        int shader = glCreateShader(stage);
        glShaderSource(shader, String.join("", preprocessor.process(source)));
        glCompileShader(shader);
        if (glGetShaderi(shader, GL_COMPILE_STATUS) == GL_FALSE) {
            String log = glGetShaderInfoLog(shader);
            glDeleteShader(shader);
            throw new IllegalStateException("Sprite shader: " + log);
        }
        return shader;
    }

    private static void fail(RuntimeException failure) {
        if (!failed) ReverieDreamsClient.LOGGER.warn("Sprite renderer disabled for this session; retaining existing danmaku rendering", failure);
        failed = true;
    }

    private static void release() {
        if (program != 0) glDeleteProgram(program);
        if (vao != 0) glDeleteVertexArrays(vao);
        if (buffer != 0) glDeleteBuffers(buffer);
        if (framebuffer != 0) glDeleteFramebuffers(framebuffer);
        program = vao = buffer = framebuffer = 0;
        if (staging != null) MemoryUtil.memFree(staging);
        staging = null;
        atlasIdentity = null;
        SHAPES.clear();
    }

    public static void reset() {
        FRAMES.clear();
        release();
        failed = false;
        stats = new Stats(0, 0, 0, 0, 0);
    }

    public static Stats statistics() { return stats; }
    public record Stats(int projectiles, int quads, int drawCalls, long uploadedBytes, int cpuFallbacks) {}

    /** Raw GL calls leave Minecraft's cached state untouched; restore the actual entry state exactly. */
    private static final class State implements AutoCloseable {
        final int program = glGetInteger(GL_CURRENT_PROGRAM), vao = glGetInteger(GL_VERTEX_ARRAY_BINDING);
        final int buffer = glGetInteger(GL_ARRAY_BUFFER_BINDING), framebuffer = glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING);
        final int active = glGetInteger(GL_ACTIVE_TEXTURE), uniform = glGetInteger(GL_UNIFORM_BUFFER_BINDING);
        final int depthFunc = glGetInteger(GL_DEPTH_FUNC), src = glGetInteger(GL_BLEND_SRC_RGB), dst = glGetInteger(GL_BLEND_DST_RGB);
        final int srcA = glGetInteger(GL_BLEND_SRC_ALPHA), dstA = glGetInteger(GL_BLEND_DST_ALPHA);
        final int eq = glGetInteger(GL_BLEND_EQUATION_RGB), eqA = glGetInteger(GL_BLEND_EQUATION_ALPHA);
        final boolean depth = glIsEnabled(GL_DEPTH_TEST), depthMask = glGetBoolean(GL_DEPTH_WRITEMASK);
        final boolean blend = glIsEnabled(GL_BLEND), cull = glIsEnabled(GL_CULL_FACE), scissor = glIsEnabled(GL_SCISSOR_TEST), offset = glIsEnabled(GL_POLYGON_OFFSET_FILL);
        final int[] viewport = new int[4], textures = new int[2], samplers = new int[2], ubos = new int[3];
        final long[] starts = new long[3], lengths = new long[3];
        final boolean[] colorMask = new boolean[4];
        State() {
            glGetIntegerv(GL_VIEWPORT, viewport);
            try (MemoryStack memory = MemoryStack.stackPush()) {
                ByteBuffer mask = memory.malloc(4); glGetBooleanv(GL_COLOR_WRITEMASK, mask);
                for (int i = 0; i < 4; i++) colorMask[i] = mask.get(i) != 0;
            }
            for (int i = 0; i < 2; i++) {
                glActiveTexture(GL_TEXTURE0 + i * 2);
                textures[i] = glGetInteger(GL_TEXTURE_BINDING_2D); samplers[i] = glGetInteger(GL_SAMPLER_BINDING);
            }
            glActiveTexture(active);
            for (int i = 0; i < 3; i++) {
                ubos[i] = glGetIntegeri(GL_UNIFORM_BUFFER_BINDING, i);
                starts[i] = glGetInteger64i(GL_UNIFORM_BUFFER_START, i); lengths[i] = glGetInteger64i(GL_UNIFORM_BUFFER_SIZE, i);
            }
        }
        private static void enable(int flag, boolean enabled) { if (enabled) glEnable(flag); else glDisable(flag); }
        @Override public void close() {
            for (int i = 0; i < 2; i++) {
                glActiveTexture(GL_TEXTURE0 + i * 2); glBindTexture(GL_TEXTURE_2D, textures[i]); glBindSampler(i * 2, samplers[i]);
            }
            glActiveTexture(active);
            for (int i = 0; i < 3; i++) {
                if (ubos[i] != 0 && lengths[i] > 0) glBindBufferRange(GL_UNIFORM_BUFFER, i, ubos[i], starts[i], lengths[i]);
                else glBindBufferBase(GL_UNIFORM_BUFFER, i, ubos[i]);
            }
            glBindBuffer(GL_UNIFORM_BUFFER, uniform);
            enable(GL_DEPTH_TEST, depth); enable(GL_BLEND, blend); enable(GL_CULL_FACE, cull);
            enable(GL_SCISSOR_TEST, scissor); enable(GL_POLYGON_OFFSET_FILL, offset);
            glDepthFunc(depthFunc); glDepthMask(depthMask);
            glBlendFuncSeparate(src, dst, srcA, dstA); glBlendEquationSeparate(eq, eqA);
            glColorMask(colorMask[0], colorMask[1], colorMask[2], colorMask[3]);
            glViewport(viewport[0], viewport[1], viewport[2], viewport[3]);
            glUseProgram(program); glBindVertexArray(vao); glBindBuffer(GL_ARRAY_BUFFER, buffer);
            glBindFramebuffer(GL_DRAW_FRAMEBUFFER, framebuffer);
        }
    }
}
