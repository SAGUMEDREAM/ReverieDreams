package cc.thonly.reverie_dreams.client.renderer;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/** Adapt the paired vertex and fragment stages of the known Solas water pass in memory. */
public final class SolasWaterfall {
    private static final String CAMERA = "uniform vec3 cameraPosition;";
    private static final String CLOUD = "uniform float cloudHeight;";
    private static final String NORMAL = "float NoU = clamp(dot(newNormal, upVec), -1.0, 1.0);";
    private static final String LIGHTING = "gbuffersLighting(color, albedo,";
    private static final String MIRROR = "getReflection(albedo, viewPos, newNormal, fresnel, lightmap.y);";
    private static final String GLINT = "albedo.rgb += specularHighlight * mix(";
    private static final String ENTITY = "attribute vec4 mc_Entity;";
    private static final String MATERIAL = "mat = int(mc_Entity.x + 0.5);";
    private static final String POSITION = "vec4 position = gbufferModelViewInverse * gl_ModelViewMatrix * gl_Vertex;";
    private static final String PROJECT = "gl_Position = gl_ProjectionMatrix * gbufferModelView * position;";
    private static final String PATH = "/assets/reverie_dreams/shaders/core/solas_waterfall.glsl";

    private SolasWaterfall() {}

    public static String adapt(String source) {
        boolean vertex = source.contains("#define VSH");
        if (vertex == source.contains("#define FSH") || !source.contains("#define GBUFFERS_WATER")
                || !source.contains("#define OVERWORLD") || !source.contains("SOLAS_BY_SEPTONIOUS")
                || !source.contains("float water = float(mat == 10001);") || source.contains("rdFallMix")) {
            return source;
        }
        int normal = source.indexOf(NORMAL);
        if (normal < 0 || !unique(source, NORMAL) || !unique(source, CAMERA)
                || !unique(source, LIGHTING) || !unique(source, MIRROR) || !unique(source, GLINT)
                || source.indexOf(LIGHTING) < normal || source.indexOf(MIRROR) < source.indexOf(LIGHTING)
                || source.indexOf(GLINT) < source.indexOf(LIGHTING) || !source.contains("refraction = (newNormal.xy - normal.xy)")
                || !source.contains("vec2 lightmap = clamp(") || !source.contains("vec3 worldPos = ToWorld(viewPos);")) {
            return source;
        }
        if (vertex) {
            return adaptVertices(source);
        }
        return source.replace(CAMERA, uniforms(source))
                .replace(NORMAL, Material.SOURCE + "\n" + NORMAL)
                .replace(LIGHTING, "gbuffersLighting(mix(color, vec4(1.0), rdFallMix), albedo,")
                // Solas uses fresnel again for opacity immediately after the reflection call.
                .replace(MIRROR, "fresnel *= 1.0 - rdFallMix;\nif (rdFallMix < 1.0) " + MIRROR)
                .replace(GLINT, "albedo.rgb += (1.0 - rdFallMix) * specularHighlight * mix(");
    }

    private static String adaptVertices(String source) {
        int fragment = source.indexOf("#ifdef FSH");
        int vertex = source.indexOf("#ifdef VSH");
        // Solas declares cameraPosition only in FSH. Only accept this exact layout.
        if (fragment < 0 || source.indexOf(CAMERA) < fragment || vertex < source.indexOf(CAMERA)
                || !unique(source, ENTITY) || !unique(source, MATERIAL)
                || !unique(source, POSITION) || !unique(source, PROJECT)
                || source.indexOf(ENTITY) < vertex || source.indexOf(MATERIAL) < source.indexOf(ENTITY)
                || source.indexOf(POSITION) < source.indexOf(MATERIAL) || source.indexOf(PROJECT) < source.indexOf(POSITION)
                || source.indexOf(CLOUD) > fragment) {
            return source;
        }
        return source.replace(ENTITY, uniforms(source) + "\n" + ENTITY)
                .replace(PROJECT, Material.SOURCE + "\n" + PROJECT);
    }

    private static String uniforms(String source) {
        return source.contains(CLOUD) ? CAMERA : CAMERA + "\n" + CLOUD;
    }

    private static boolean unique(String source, String marker) {
        int first = source.indexOf(marker);
        return first >= 0 && first == source.lastIndexOf(marker);
    }

    private static final class Material {
        static final String SOURCE = read();

        private static String read() {
            try (var stream = SolasWaterfall.class.getResourceAsStream(PATH)) {
                if (stream == null) throw new IllegalStateException("Missing waterfall material " + PATH);
                return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            } catch (IOException ex) {
                throw new UncheckedIOException("Cannot read waterfall material " + PATH, ex);
            }
        }
    }
}
