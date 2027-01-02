package cc.thonly.reverie_dreams.client.renderer.danmaku;

import cc.thonly.reverie_dreams.ReverieDreamsClient;
import cc.thonly.reverie_dreams.mixin.client.DanmakuGlBufferAccessor;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.architectury.platform.Platform;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.opengl.GL;
import org.lwjgl.system.MemoryStack;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.ToIntFunction;
import java.util.regex.Pattern;

import static org.lwjgl.opengl.GL43.GL_ACTIVE_ATTRIBUTES;
import static org.lwjgl.opengl.GL43.GL_ACTIVE_RESOURCES;
import static org.lwjgl.opengl.GL43.GL_ACTIVE_UNIFORMS;
import static org.lwjgl.opengl.GL43.GL_ACTIVE_UNIFORM_BLOCKS;
import static org.lwjgl.opengl.GL43.GL_ARRAY_BUFFER;
import static org.lwjgl.opengl.GL43.GL_ARRAY_BUFFER_BINDING;
import static org.lwjgl.opengl.GL43.GL_ATTACHED_SHADERS;
import static org.lwjgl.opengl.GL43.GL_BOOL_VEC2;
import static org.lwjgl.opengl.GL43.GL_BOOL_VEC3;
import static org.lwjgl.opengl.GL43.GL_BOOL_VEC4;
import static org.lwjgl.opengl.GL43.GL_BUFFER_BINDING;
import static org.lwjgl.opengl.GL43.GL_BYTE;
import static org.lwjgl.opengl.GL43.GL_COMPILE_STATUS;
import static org.lwjgl.opengl.GL43.GL_CURRENT_PROGRAM;
import static org.lwjgl.opengl.GL43.GL_ELEMENT_ARRAY_BUFFER;
import static org.lwjgl.opengl.GL43.GL_FALSE;
import static org.lwjgl.opengl.GL43.GL_FLOAT;
import static org.lwjgl.opengl.GL43.GL_FLOAT_MAT2;
import static org.lwjgl.opengl.GL43.GL_FLOAT_MAT2x3;
import static org.lwjgl.opengl.GL43.GL_FLOAT_MAT2x4;
import static org.lwjgl.opengl.GL43.GL_FLOAT_MAT3;
import static org.lwjgl.opengl.GL43.GL_FLOAT_MAT3x2;
import static org.lwjgl.opengl.GL43.GL_FLOAT_MAT3x4;
import static org.lwjgl.opengl.GL43.GL_FLOAT_MAT4;
import static org.lwjgl.opengl.GL43.GL_FLOAT_MAT4x2;
import static org.lwjgl.opengl.GL43.GL_FLOAT_MAT4x3;
import static org.lwjgl.opengl.GL43.GL_FLOAT_VEC2;
import static org.lwjgl.opengl.GL43.GL_FLOAT_VEC3;
import static org.lwjgl.opengl.GL43.GL_FLOAT_VEC4;
import static org.lwjgl.opengl.GL43.GL_INT;
import static org.lwjgl.opengl.GL43.GL_INT_VEC2;
import static org.lwjgl.opengl.GL43.GL_INT_VEC3;
import static org.lwjgl.opengl.GL43.GL_INT_VEC4;
import static org.lwjgl.opengl.GL43.GL_INVALID_INDEX;
import static org.lwjgl.opengl.GL43.GL_LINK_STATUS;
import static org.lwjgl.opengl.GL43.GL_MAX_SHADER_STORAGE_BUFFER_BINDINGS;
import static org.lwjgl.opengl.GL43.GL_PROGRAM_OUTPUT;
import static org.lwjgl.opengl.GL43.GL_SHADER_STORAGE_BLOCK;
import static org.lwjgl.opengl.GL43.GL_SHADER_STORAGE_BUFFER;
import static org.lwjgl.opengl.GL43.GL_SHADER_STORAGE_BUFFER_BINDING;
import static org.lwjgl.opengl.GL43.GL_SHADER_STORAGE_BUFFER_SIZE;
import static org.lwjgl.opengl.GL43.GL_SHADER_STORAGE_BUFFER_START;
import static org.lwjgl.opengl.GL43.GL_SHADER_TYPE;
import static org.lwjgl.opengl.GL43.GL_SHORT;
import static org.lwjgl.opengl.GL43.GL_TESS_CONTROL_SHADER;
import static org.lwjgl.opengl.GL43.GL_TESS_EVALUATION_SHADER;
import static org.lwjgl.opengl.GL43.GL_TRIANGLES;
import static org.lwjgl.opengl.GL43.GL_UNIFORM_BLOCK_BINDING;
import static org.lwjgl.opengl.GL43.GL_UNSIGNED_BYTE;
import static org.lwjgl.opengl.GL43.GL_UNSIGNED_INT;
import static org.lwjgl.opengl.GL43.GL_UNSIGNED_INT_VEC2;
import static org.lwjgl.opengl.GL43.GL_UNSIGNED_INT_VEC3;
import static org.lwjgl.opengl.GL43.GL_UNSIGNED_INT_VEC4;
import static org.lwjgl.opengl.GL43.GL_UNSIGNED_SHORT;
import static org.lwjgl.opengl.GL43.GL_VERTEX_ARRAY_BINDING;
import static org.lwjgl.opengl.GL43.GL_VERTEX_SHADER;
import static org.lwjgl.opengl.GL43.glAttachShader;
import static org.lwjgl.opengl.GL43.glBindAttribLocation;
import static org.lwjgl.opengl.GL43.glBindBuffer;
import static org.lwjgl.opengl.GL43.glBindBufferBase;
import static org.lwjgl.opengl.GL43.glBindBufferRange;
import static org.lwjgl.opengl.GL43.glBindFragDataLocation;
import static org.lwjgl.opengl.GL43.glBindVertexArray;
import static org.lwjgl.opengl.GL43.glCompileShader;
import static org.lwjgl.opengl.GL43.glCreateProgram;
import static org.lwjgl.opengl.GL43.glCreateShader;
import static org.lwjgl.opengl.GL43.glDeleteProgram;
import static org.lwjgl.opengl.GL43.glDeleteShader;
import static org.lwjgl.opengl.GL43.glDeleteVertexArrays;
import static org.lwjgl.opengl.GL43.glDrawElementsInstanced;
import static org.lwjgl.opengl.GL43.glEnableVertexAttribArray;
import static org.lwjgl.opengl.GL43.glGenVertexArrays;
import static org.lwjgl.opengl.GL43.glGetActiveAttrib;
import static org.lwjgl.opengl.GL43.glGetActiveUniform;
import static org.lwjgl.opengl.GL43.glGetActiveUniformBlockName;
import static org.lwjgl.opengl.GL43.glGetActiveUniformBlocki;
import static org.lwjgl.opengl.GL43.glGetAttachedShaders;
import static org.lwjgl.opengl.GL43.glGetAttribLocation;
import static org.lwjgl.opengl.GL43.glGetFragDataLocation;
import static org.lwjgl.opengl.GL43.glGetInteger;
import static org.lwjgl.opengl.GL43.glGetInteger64i;
import static org.lwjgl.opengl.GL43.glGetIntegeri;
import static org.lwjgl.opengl.GL43.glGetProgramInfoLog;
import static org.lwjgl.opengl.GL43.glGetProgramInterfacei;
import static org.lwjgl.opengl.GL43.glGetProgramResourceIndex;
import static org.lwjgl.opengl.GL43.glGetProgramResourceName;
import static org.lwjgl.opengl.GL43.glGetProgramResourceiv;
import static org.lwjgl.opengl.GL43.glGetProgrami;
import static org.lwjgl.opengl.GL43.glGetShaderInfoLog;
import static org.lwjgl.opengl.GL43.glGetShaderSource;
import static org.lwjgl.opengl.GL43.glGetShaderi;
import static org.lwjgl.opengl.GL43.glGetUniformBlockIndex;
import static org.lwjgl.opengl.GL43.glGetUniformLocation;
import static org.lwjgl.opengl.GL43.glGetUniformfv;
import static org.lwjgl.opengl.GL43.glGetUniformiv;
import static org.lwjgl.opengl.GL43.glGetUniformuiv;
import static org.lwjgl.opengl.GL43.glLinkProgram;
import static org.lwjgl.opengl.GL43.glShaderSource;
import static org.lwjgl.opengl.GL43.glShaderStorageBlockBinding;
import static org.lwjgl.opengl.GL43.glUniform1fv;
import static org.lwjgl.opengl.GL43.glUniform1iv;
import static org.lwjgl.opengl.GL43.glUniform1uiv;
import static org.lwjgl.opengl.GL43.glUniform2fv;
import static org.lwjgl.opengl.GL43.glUniform2iv;
import static org.lwjgl.opengl.GL43.glUniform2uiv;
import static org.lwjgl.opengl.GL43.glUniform3fv;
import static org.lwjgl.opengl.GL43.glUniform3iv;
import static org.lwjgl.opengl.GL43.glUniform3uiv;
import static org.lwjgl.opengl.GL43.glUniform4fv;
import static org.lwjgl.opengl.GL43.glUniform4iv;
import static org.lwjgl.opengl.GL43.glUniform4uiv;
import static org.lwjgl.opengl.GL43.glUniformBlockBinding;
import static org.lwjgl.opengl.GL43.glUniformMatrix2fv;
import static org.lwjgl.opengl.GL43.glUniformMatrix2x3fv;
import static org.lwjgl.opengl.GL43.glUniformMatrix2x4fv;
import static org.lwjgl.opengl.GL43.glUniformMatrix3fv;
import static org.lwjgl.opengl.GL43.glUniformMatrix3x2fv;
import static org.lwjgl.opengl.GL43.glUniformMatrix3x4fv;
import static org.lwjgl.opengl.GL43.glUniformMatrix4fv;
import static org.lwjgl.opengl.GL43.glUniformMatrix4x2fv;
import static org.lwjgl.opengl.GL43.glUniformMatrix4x3fv;
import static org.lwjgl.opengl.GL43.glUseProgram;
import static org.lwjgl.opengl.GL43.glVertexAttribIPointer;
import static org.lwjgl.opengl.GL43.glVertexAttribPointer;

/** Iris owns pass setup and material state; this bridge only replaces a draw's instance transforms.
 * Shader derivation and uniform copying adapted from Carbon (MIT, Copyright (c) 2026 FirstSight).
 * See META-INF/licenses/reverie-dreams-carbon.txt for the complete notice and upstream revision.
 */
public final class IrisDanmakuBridge {
    public static final IrisDanmakuBridge INSTANCE = new IrisDanmakuBridge();
    private final Map<Integer, List<Stage>> sources = new ConcurrentHashMap<>();
    private final Map<Integer, Program> programs = new HashMap<>();
    private MethodHandle getLevel, setLevel, getShadow, getPipeline, getEntity, getBlock, getItem, setEntity, setBlock, setItem;
    private boolean checked, ready, blocked;
    private Object pipeline, worldSettings;
    private Method itemIds;
    private Constructor<?> namespacedId;
    private final Map<Identifier, Integer> itemMaterials = new HashMap<>();
    private Draw current;
    private int shadowInstances;

    private IrisDanmakuBridge() {}

    public boolean available() {
        // The public API may fail after initialization, even if the GL hooks are present.
        if (IrisShaderStatus.shadowQuery() == null) return false;
        if (!checked) {
            checked = true;
            try {
                var lookup = MethodHandles.publicLookup();
                Class<?> immediate = Class.forName("net.irisshaders.iris.vertices.ImmediateState");
                getLevel = lookup.unreflectGetter(immediate.getField("isRenderingLevel"));
                setLevel = lookup.unreflectSetter(immediate.getField("isRenderingLevel"));
                getShadow = IrisShaderStatus.shadowQuery();
                Object manager = Class.forName("net.irisshaders.iris.Iris").getMethod("getPipelineManager").invoke(null);
                getPipeline = lookup.unreflect(manager.getClass().getMethod("getPipelineNullable")).bindTo(manager);
                Class<?> captured = Class.forName("net.irisshaders.iris.uniforms.CapturedRenderingState");
                Object state = captured.getField("INSTANCE").get(null);
                getEntity = lookup.unreflect(captured.getMethod("getCurrentRenderedEntity")).bindTo(state);
                getBlock = lookup.unreflect(captured.getMethod("getCurrentRenderedBlockEntity")).bindTo(state);
                getItem = lookup.unreflect(captured.getMethod("getCurrentRenderedItem")).bindTo(state);
                setEntity = lookup.unreflect(captured.getMethod("setCurrentEntity", int.class)).bindTo(state);
                setBlock = lookup.unreflect(captured.getMethod("setCurrentBlockEntity", int.class)).bindTo(state);
                setItem = lookup.unreflect(captured.getMethod("setCurrentRenderedItem", int.class)).bindTo(state);
                Class<?> settings = Class.forName("net.irisshaders.iris.shaderpack.materialmap.WorldRenderingSettings");
                worldSettings = settings.getField("INSTANCE").get(null);
                itemIds = settings.getMethod("getItemIds");
                namespacedId = Class.forName("net.irisshaders.iris.shaderpack.materialmap.NamespacedId").getConstructor(String.class, String.class);
                ready = true;
            } catch (ReflectiveOperationException | LinkageError failure) {
                ReverieDreamsClient.LOGGER.warn("Iris danmaku bridge unavailable; keeping native items", failure);
            }
        }
        if (!ready) return false;
        try {
            Object next = getPipeline.invoke();
            if (next != pipeline) {
                invalidate();
                pipeline = next;
            }
        } catch (Throwable failure) { block(failure); }
        var caps = GL.getCapabilities();
        return !blocked && (caps.OpenGL43 || caps.GL_ARB_shader_storage_buffer_object
                && caps.GL_ARB_program_interface_query && caps.GL_ARB_shading_language_420pack);
    }

    public boolean shadowPass() {
        if (!ready) return false;
        try { return (boolean) getShadow.invokeExact(); }
        catch (Throwable failure) { block(failure); return false; }
    }

    public boolean enterLevel() {
        try {
            boolean previous = (boolean) getLevel.invokeExact();
            setLevel.invokeExact(true);
            return previous;
        } catch (Throwable failure) { throw new IllegalStateException(failure); }
    }

    public void restoreLevel(boolean previous) {
        try { setLevel.invokeExact(previous); }
        catch (Throwable failure) { throw new IllegalStateException(failure); }
    }

    public long identifiers() {
        try {
            return ((int) getEntity.invokeExact() & 65535L)
                    | (((int) getBlock.invokeExact() & 65535L) << 16)
                    | (((int) getItem.invokeExact() & 65535L) << 32);
        } catch (Throwable failure) { throw new IllegalStateException(failure); }
    }

    @SuppressWarnings("unchecked")
    public long identifiers(ItemStack stack) {
        var id = stack.get(DataComponents.ITEM_MODEL);
        if (id == null) id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        Integer material = itemMaterials.get(id);
        if (material == null) {
            try {
                Object mapping = itemIds.invoke(worldSettings);
                material = mapping == null ? 0 : ((ToIntFunction<Object>) mapping)
                        .applyAsInt(namespacedId.newInstance(id.getNamespace(), id.getPath()));
                itemMaterials.put(id, material);
            } catch (ReflectiveOperationException failure) { throw new IllegalStateException(failure); }
        }
        return (identifiers() & 0xFFFFFFFFL) | ((material & 65535L) << 32);
    }

    public void setIdentifiers(long ids) {
        try {
            setEntity.invokeExact((int) (ids & 65535));
            setBlock.invokeExact((int) ((ids >>> 16) & 65535));
            setItem.invokeExact((int) ((ids >>> 32) & 65535));
        } catch (Throwable failure) { throw new IllegalStateException(failure); }
    }

    public void captureProgram(int program) {
        if (!Platform.isModLoaded("iris")) return;
        int[] attached = new int[glGetProgrami(program, GL_ATTACHED_SHADERS)];
        glGetAttachedShaders(program, new int[1], attached);
        List<Stage> stages = new ArrayList<>();
        boolean iris = false;
        for (int shader : attached) {
            int type = glGetShaderi(shader, GL_SHADER_TYPE);
            String text = glGetShaderSource(shader);
            iris |= type == GL_VERTEX_SHADER && text.contains("iris_Position");
            stages.add(new Stage(type, text));
        }
        if (iris) sources.put(program, stages);
    }

    public void releaseProgram(int source) {
        sources.remove(source);
        Program derived = programs.remove(source);
        if (derived != null) derived.close();
    }

    public void begin(GpuBuffer vertices, GpuBuffer indices, VertexFormat format, int indexType,
                      int indexCount, int count, GpuBuffer instances, int offset, int bytes) {
        if (current != null) throw new IllegalStateException("Nested Iris danmaku draw");
        current = new Draw(((DanmakuGlBufferAccessor) vertices).reverie$handle(),
                ((DanmakuGlBufferAccessor) indices).reverie$handle(), format, indexType, indexCount,
                count, ((DanmakuGlBufferAccessor) instances).reverie$handle(), offset, bytes);
    }

    public void end() { current = null; }

    /** Called only for our own RenderPass, after Iris has set up its program, FBO and bindings. */
    public boolean drawCurrent() {
        Draw draw = current;
        if (draw == null) return false;
        if (blocked) throw new IllegalStateException("Iris instance bridge blocked");
        int source = glGetInteger(GL_CURRENT_PROGRAM), vao = glGetInteger(GL_VERTEX_ARRAY_BINDING);
        int array = glGetInteger(GL_ARRAY_BUFFER_BINDING);
        try (MemoryStack memory = MemoryStack.stackPush()) {
            Program program = programs.get(source);
            if (program == null) {
                program = new Program(source);
                programs.put(source, program);
            }
            int previous = glGetIntegeri(GL_SHADER_STORAGE_BUFFER_BINDING, program.binding);
            long start = glGetInteger64i(GL_SHADER_STORAGE_BUFFER_START, program.binding);
            long size = glGetInteger64i(GL_SHADER_STORAGE_BUFFER_SIZE, program.binding);
            int storage = glGetInteger(GL_SHADER_STORAGE_BUFFER_BINDING);
            try {
                glUseProgram(program.id);
                FloatBuffer floats = memory.mallocFloat(16);
                IntBuffer integers = memory.mallocInt(16);
                for (Uniform uniform : program.uniforms) uniform.copy(source, floats, integers);
                int vertexArray = program.vaos.get(draw.vertexBuffer);
                if (vertexArray == 0) {
                    vertexArray = glGenVertexArrays();
                    program.vaos.put(draw.vertexBuffer, vertexArray);
                    glBindVertexArray(vertexArray);
                    glBindBuffer(GL_ARRAY_BUFFER, draw.vertexBuffer);
                    var names = draw.format.getElementAttributeNames();
                    var elements = draw.format.getElements();
                    for (int i = 0; i < elements.size(); i++) {
                        var element = elements.get(i);
                        String name = names.get(i);
                        if (name.equals("Position") || name.equals("Color") || name.equals("Normal") || name.startsWith("UV")) name = "iris_" + name;
                        int attribute = glGetAttribLocation(program.id, name);
                        if (attribute < 0) continue;
                        int type = switch (element.type().name()) {
                            case "FLOAT" -> GL_FLOAT;
                            case "BYTE" -> GL_BYTE;
                            case "UBYTE" -> GL_UNSIGNED_BYTE;
                            case "SHORT" -> GL_SHORT;
                            case "USHORT" -> GL_UNSIGNED_SHORT;
                            case "INT" -> GL_INT;
                            default -> GL_UNSIGNED_INT;
                        };
                        if (name.equals("iris_UV1") || name.equals("iris_UV2") || name.equals("iris_Entity"))
                            glVertexAttribIPointer(attribute, element.count(), type, draw.format.getVertexSize(), draw.format.getOffset(element));
                        else glVertexAttribPointer(attribute, element.count(), type, element.normalized(), draw.format.getVertexSize(), draw.format.getOffset(element));
                        glEnableVertexAttribArray(attribute);
                    }
                } else glBindVertexArray(vertexArray);
                // Sequential index buffers can grow; never retain a stale EBO in a cached VAO.
                glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, draw.indexBuffer);
                glBindBufferRange(GL_SHADER_STORAGE_BUFFER, program.binding, draw.instanceBuffer, draw.offset, draw.bytes);
                glDrawElementsInstanced(GL_TRIANGLES, draw.indices, draw.indexType, 0L, draw.instances);
                if (shadowPass()) shadowInstances += draw.instances;
                return true;
            } finally {
                if (previous != 0 && size > 0) glBindBufferRange(GL_SHADER_STORAGE_BUFFER, program.binding, previous, start, size);
                else glBindBufferBase(GL_SHADER_STORAGE_BUFFER, program.binding, previous);
                glBindBuffer(GL_SHADER_STORAGE_BUFFER, storage);
            }
        } catch (Throwable failure) {
            block(failure);
            // Propagate before cancelling: the caller redraws this exact batch through native items.
            throw new IllegalStateException("Iris danmaku draw failed", failure);
        } finally {
            glUseProgram(source);
            glBindVertexArray(vao);
            glBindBuffer(GL_ARRAY_BUFFER, array);
        }
    }

    void block(Throwable failure) {
        if (!blocked) ReverieDreamsClient.LOGGER.warn("Iris danmaku instancing failed; restoring native batches", failure);
        blocked = true;
    }

    public void releaseMesh(GpuBuffer buffer) {
        int handle = ((DanmakuGlBufferAccessor) buffer).reverie$handle();
        for (Program program : programs.values()) {
            int vao = program.vaos.remove(handle);
            if (vao != 0) glDeleteVertexArrays(vao);
        }
    }

    public void invalidate() {
        programs.values().forEach(Program::close);
        programs.clear();
        itemMaterials.clear();
        blocked = false;
        shadowInstances = 0;
    }

    public int shadowInstances() { return shadowInstances; }
    public void beginShadow() { shadowInstances = 0; }
    private record Stage(int type, String text) {}
    private record Draw(int vertexBuffer, int indexBuffer, VertexFormat format, int indexType, int indices,
                        int instances, int instanceBuffer, int offset, int bytes) {}

    private static final class Program implements AutoCloseable {
        private final int id, binding;
        private final List<Uniform> uniforms = new ArrayList<>();
        private final Int2IntOpenHashMap vaos = new Int2IntOpenHashMap();

        private Program(int source) throws Exception {
            List<Stage> stages = INSTANCE.sources.get(source);
            if (stages == null) throw new IllegalStateException("Missing Iris shader source");
            int vertex = 0;
            String text = null;
            for (Stage stage : stages) {
                if (stage.type == GL_VERTEX_SHADER) text = stage.text;
                if (stage.type == GL_TESS_CONTROL_SHADER || stage.type == GL_TESS_EVALUATION_SHADER) throw new IllegalArgumentException("Tessellated item shader requires native submissions");
            }
            if (text == null) throw new IllegalStateException("Missing Iris vertex source");
            Set<Integer> used = new HashSet<>();
            int blocks = glGetProgramInterfacei(source, GL_SHADER_STORAGE_BLOCK, GL_ACTIVE_RESOURCES);
            for (int i = 0; i < blocks; i++) {
                int[] result = new int[1];glGetProgramResourceiv(source, GL_SHADER_STORAGE_BLOCK, i, new int[]{GL_BUFFER_BINDING}, new int[1], result);used.add(result[0]);
            }
            int selected = glGetInteger(GL_MAX_SHADER_STORAGE_BUFFER_BINDINGS) - 1;
            while (used.contains(selected)) selected--;
            if (selected < 0) throw new IllegalStateException("No free shader storage binding");
            binding = selected;
            var version = Pattern.compile("#version\\s+(\\d+)[^\\r\\n]*").matcher(text);
            if (version.find() && Integer.parseInt(version.group(1)) < 330) text = version.replaceFirst("#version 330 core");
            for (String name : new String[]{"Position", "Normal", "Color", "UV0", "UV1", "UV2"}) {
                if (Pattern.compile("\\bin\\s+\\w+\\s+" + name + "\\s*;").matcher(text).find()) {
                    text = text.replaceAll("\\b" + name + "\\b", "iris_" + name);
                }
            }
            String[] inputs = {"iris_Position", "iris_Normal", "iris_UV1", "iris_UV2", "at_tangent", "iris_Entity", "iris_Color"};
            String[] types = {"vec3", "vec3", "ivec2", "ivec2", "vec4", "ivec3", "vec4"};
            StringBuilder declarations = new StringBuilder();
            for (int i = 0; i < inputs.length; i++) {
                String name = inputs[i];
                var declaration = Pattern.compile("\\bin\\s+(\\w+)\\s+" + name + "\\s*;").matcher(text);
                if (declaration.find()) types[i] = declaration.group(1);
                else declarations.append("in ").append(types[i]).append(' ').append(name).append(";\n");
                text = text.replaceAll("\\b" + name + "\\b", "rd_" + name);
                text = text.replaceFirst("\\bin\\s+" + types[i] + "\\s+rd_" + name + "\\s*;", "in " + types[i] + " " + name + ";");
                declarations.append(types[i]).append(" rd_").append(name).append(";\n");
            }
            text = text.replaceFirst("void\\s+main\\s*\\([^)]*\\)", "void rd_original_main()");
            String kernel;
            try (var stream = IrisDanmakuBridge.class.getResourceAsStream("/assets/reverie_dreams/shaders/core/danmaku_iris.glsl")) {
                if (stream == null) throw new IllegalStateException("Missing instance shader bridge");
                kernel = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            }
            String header = "\n#extension GL_ARB_shader_storage_buffer_object : require\n#extension GL_ARB_shading_language_420pack : require\n#define RD_UV2_TYPE " + types[3]
                    + "\nlayout(std430, binding=" + binding + ") readonly buffer ReverieDanmakuInstances { uint rd_data[]; };\n" + declarations;
            int versionEnd = text.indexOf('\n');
            var extensions = Pattern.compile("(?m)^\\s*#extension[^\\r\\n]*").matcher(text);
            while (extensions.find()) versionEnd = extensions.end();
            text = text.substring(0, versionEnd + 1) + header + text.substring(versionEnd + 1) + "\n" + kernel;
            id = glCreateProgram();
            try (MemoryStack memory = MemoryStack.stackPush()) {
                vertex = glCreateShader(GL_VERTEX_SHADER);glShaderSource(vertex, text);glCompileShader(vertex);
                if (glGetShaderi(vertex, GL_COMPILE_STATUS) == GL_FALSE) throw new IllegalStateException(glGetShaderInfoLog(vertex));
                glAttachShader(id, vertex);
                for (Stage stage : stages) if (stage.type != GL_VERTEX_SHADER) {
                    int shader = glCreateShader(stage.type);
                    glShaderSource(shader, stage.text);
                    glCompileShader(shader);
                    if (glGetShaderi(shader, GL_COMPILE_STATUS) == GL_FALSE) {
                        String log = glGetShaderInfoLog(shader);
                        glDeleteShader(shader);
                        throw new IllegalStateException(log);
                    }
                    glAttachShader(id, shader);
                    glDeleteShader(shader);
                }
                IntBuffer size = memory.mallocInt(1), type = memory.mallocInt(1);
                for (int i = 0; i < glGetProgrami(source, GL_ACTIVE_ATTRIBUTES); i++) {
                    String name = glGetActiveAttrib(source, i, 256, size, type);
                    String attribute = name.equals("Position") || name.equals("Normal") || name.equals("Color") || name.startsWith("UV") ? "iris_" + name : name;
                    int location = glGetAttribLocation(source, name);
                    if (location >= 0) glBindAttribLocation(id, location, attribute);
                }
                int outputs = glGetProgramInterfacei(source, GL_PROGRAM_OUTPUT, GL_ACTIVE_RESOURCES);
                for (int i = 0; i < outputs; i++) {
                    String name = glGetProgramResourceName(source, GL_PROGRAM_OUTPUT, i);int location = glGetFragDataLocation(source, name);
                    if (location >= 0) glBindFragDataLocation(id, location, name);
                }
                glLinkProgram(id);
                if (glGetProgrami(id, GL_LINK_STATUS) == GL_FALSE) throw new IllegalStateException(glGetProgramInfoLog(id));
                for (int i = 0; i < glGetProgrami(source, GL_ACTIVE_UNIFORM_BLOCKS); i++) {
                    String name = glGetActiveUniformBlockName(source, i);
                    int block = glGetUniformBlockIndex(id, name);
                    if (block != GL_INVALID_INDEX) glUniformBlockBinding(id, block, glGetActiveUniformBlocki(source, i, GL_UNIFORM_BLOCK_BINDING));
                }
                for (int i = 0; i < blocks; i++) {
                    String name = glGetProgramResourceName(source, GL_SHADER_STORAGE_BLOCK, i);
                    int block = glGetProgramResourceIndex(id, GL_SHADER_STORAGE_BLOCK, name);
                    int[] originalBinding = new int[1];
                    glGetProgramResourceiv(source, GL_SHADER_STORAGE_BLOCK, i, new int[]{GL_BUFFER_BINDING}, new int[1], originalBinding);
                    if (block != GL_INVALID_INDEX) glShaderStorageBlockBinding(id, block, originalBinding[0]);
                }
                for (int i = 0; i < glGetProgrami(source, GL_ACTIVE_UNIFORMS); i++) {
                    String name = glGetActiveUniform(source, i, 256, size, type);
                    for (int element = 0; element < size.get(0); element++) {
                        String uniform = size.get(0) > 1 ? name.replace("[0]", "[" + element + "]") : name;
                        int location = glGetUniformLocation(id, uniform);
                        if (location >= 0) uniforms.add(new Uniform(glGetUniformLocation(source, uniform), location, type.get(0)));
                    }
                }
            } catch (Throwable exception) {
                glDeleteProgram(id);throw exception;
            } finally { if (vertex != 0) glDeleteShader(vertex); }

        }

        @Override
        public void close() {
            for (int vao : vaos.values()) glDeleteVertexArrays(vao);
            glDeleteProgram(id);
        }
    }

    private record Uniform(int source, int target, int type) {
        private void copy(int program, FloatBuffer floats, IntBuffer integers) {
            floats.clear();integers.clear();
            switch (type) {
                case GL_FLOAT, GL_FLOAT_VEC2, GL_FLOAT_VEC3, GL_FLOAT_VEC4, GL_FLOAT_MAT2, GL_FLOAT_MAT3, GL_FLOAT_MAT4, GL_FLOAT_MAT2x3, GL_FLOAT_MAT2x4, GL_FLOAT_MAT3x2, GL_FLOAT_MAT3x4, GL_FLOAT_MAT4x2, GL_FLOAT_MAT4x3 -> {
                    glGetUniformfv(program, source, floats);
                    switch (type) {
                        case GL_FLOAT -> glUniform1fv(target, floats.limit(1));
                        case GL_FLOAT_VEC2 -> glUniform2fv(target, floats.limit(2));
                        case GL_FLOAT_VEC3 -> glUniform3fv(target, floats.limit(3));
                        case GL_FLOAT_VEC4 -> glUniform4fv(target, floats.limit(4));
                        case GL_FLOAT_MAT2 -> glUniformMatrix2fv(target, false, floats.limit(4));
                        case GL_FLOAT_MAT3 -> glUniformMatrix3fv(target, false, floats.limit(9));
                        case GL_FLOAT_MAT2x3 -> glUniformMatrix2x3fv(target, false, floats.limit(6));
                        case GL_FLOAT_MAT2x4 -> glUniformMatrix2x4fv(target, false, floats.limit(8));
                        case GL_FLOAT_MAT3x2 -> glUniformMatrix3x2fv(target, false, floats.limit(6));
                        case GL_FLOAT_MAT3x4 -> glUniformMatrix3x4fv(target, false, floats.limit(12));
                        case GL_FLOAT_MAT4x2 -> glUniformMatrix4x2fv(target, false, floats.limit(8));
                        case GL_FLOAT_MAT4x3 -> glUniformMatrix4x3fv(target, false, floats.limit(12));
                        default -> glUniformMatrix4fv(target, false, floats.limit(16));
                    }
                }
                case GL_UNSIGNED_INT, GL_UNSIGNED_INT_VEC2, GL_UNSIGNED_INT_VEC3, GL_UNSIGNED_INT_VEC4 -> {
                    glGetUniformuiv(program, source, integers);
                    switch(type) {
                        case GL_UNSIGNED_INT_VEC2 -> glUniform2uiv(target, integers.limit(2));
                        case GL_UNSIGNED_INT_VEC3 -> glUniform3uiv(target, integers.limit(3));
                        case GL_UNSIGNED_INT_VEC4 -> glUniform4uiv(target, integers.limit(4));
                        default -> glUniform1uiv(target, integers.limit(1));
                    }
                }
                default -> {
                    glGetUniformiv(program, source, integers);
                    switch(type) {
                        case GL_INT_VEC2, GL_BOOL_VEC2 -> glUniform2iv(target, integers.limit(2));
                        case GL_INT_VEC3, GL_BOOL_VEC3 -> glUniform3iv(target, integers.limit(3));
                        case GL_INT_VEC4, GL_BOOL_VEC4 -> glUniform4iv(target, integers.limit(4));
                        default -> glUniform1iv(target, integers.limit(1));
                    }
                }
            }
        }
    }
}
