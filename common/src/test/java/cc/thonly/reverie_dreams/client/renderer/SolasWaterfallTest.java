package cc.thonly.reverie_dreams.client.renderer;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SolasWaterfallTest {
    private static final String PASS = """
            #define OVERWORLD
            #define FSH
            #define GBUFFERS_WATER
            #define SOLAS_BY_SEPTONIOUS 1
            #ifdef FSH
            uniform vec3 cameraPosition;
            vec2 lightmap = clamp(lmCoord, vec2(0.0), vec2(1.0));
            vec3 worldPos = ToWorld(viewPos);
            float water = float(mat == 10001);
            refraction = (newNormal.xy - normal.xy) * 0.5;
            float NoU = clamp(dot(newNormal, upVec), -1.0, 1.0);
            gbuffersLighting(color, albedo, ...);
            if (water > 0.5 || glass > 0.5) {
                getReflection(albedo, viewPos, newNormal, fresnel, lightmap.y);
            }
            if (emission < 0.1 && portal < 0.1) {
                albedo.rgb += specularHighlight * mix(0.6, 1.0, albedo.a);
            }
            #endif
            #ifdef VSH
            attribute vec4 mc_Entity;
            mat = int(mc_Entity.x + 0.5);
            vec4 position = gbufferModelViewInverse * gl_ModelViewMatrix * gl_Vertex;
            gl_Position = gl_ProjectionMatrix * gbufferModelView * position;
            #endif
            """;
    private static final String VERTEX = PASS.replace("#define FSH", "#define VSH");

    @Test
    void alignsWaterCornersBeforeProjectionAndPreservesHeight() {
        String adapted = SolasWaterfall.adapt(VERTEX);
        int snap = adapted.indexOf("position.xz = rdCorner - cameraPosition.xz;");
        assertTrue(snap > adapted.indexOf("vec4 position ="));
        assertTrue(snap < adapted.indexOf("gl_Position ="));
        assertFalse(adapted.contains("position.y ="));
        assertTrue(adapted.contains("bool rdWater = mat == 10001;"));
        assertTrue(adapted.contains("uniform vec3 cameraPosition;\nuniform float cloudHeight;\nattribute vec4 mc_Entity;"));
        assertFalse(adapted.contains("fresnel *="));
        assertSame(adapted, SolasWaterfall.adapt(adapted));
    }

    @Test
    void vertexStageRequiresUnambiguousBindingsAndReusesGlobalCloudHeight() {
        String adapted = SolasWaterfall.adapt("uniform float cloudHeight;\n" + VERTEX);
        assertTrue(adapted.contains("position.xz = rdCorner"));
        assertEquals(1, adapted.lines().filter("uniform float cloudHeight;"::equals).count());
        for (String marker : new String[]{"#ifdef VSH", "mc_Entity.x", "attribute vec4 mc_Entity;",
                "vec4 position =", "gl_Position =", "uniform vec3 cameraPosition;"}) {
            String changed = VERTEX.replace(marker, "other");
            assertSame(changed, SolasWaterfall.adapt(changed), marker);
        }
        String both = "#define FSH\n" + VERTEX;
        assertSame(both, SolasWaterfall.adapt(both));
    }

    @Test
    void adaptsBeforeLightingOnceAndRetainsNonWaterEffects() {
        String adapted = SolasWaterfall.adapt(PASS);
        assertTrue(adapted.contains("float rdFallMix = 0.0;"));
        assertTrue(adapted.indexOf("float rdFallMix") < adapted.indexOf("float NoU"));
        assertTrue(adapted.contains("if (water > 0.5 || glass > 0.5)"));
        assertTrue(adapted.contains("if (emission < 0.1 && portal < 0.1)"));
        assertTrue(adapted.contains("gbuffersLighting(mix(color, vec4(1.0), rdFallMix), albedo,"));
        assertTrue(adapted.contains("uniform float cloudHeight;"));
        assertSame(adapted, SolasWaterfall.adapt(adapted));
    }

    @Test
    void blendsCrestAndSlopedRunoffWithoutRejectingTopFaces() {
        String adapted = SolasWaterfall.adapt(PASS);
        assertFalse(adapted.contains("dot(normal, upVec)"));
        assertTrue(adapted.contains("rdFallMix = bounds *"));
        assertTrue(adapted.contains("refraction = mix(refraction,"));
        assertTrue(adapted.contains("fresnel *= 1.0 - rdFallMix;"));
        assertTrue(adapted.contains("if (rdFallMix < 1.0) getReflection("));
        assertTrue(adapted.contains("(1.0 - rdFallMix) * specularHighlight"));
    }

    @Test
    void reusesTheCloudPassUniform() {
        String adapted = SolasWaterfall.adapt("uniform float cloudHeight;\n" + PASS);
        assertTrue(adapted.contains("float rdFallMix"));
        assertEquals(1, adapted.lines().filter("uniform float cloudHeight;"::equals).count());
    }

    @Test
    void ignoresOtherPacksPassesAndIncompleteLayouts() {
        String ambiguous = PASS + "gbuffersLighting(color, albedo, ...);";
        assertSame(ambiguous, SolasWaterfall.adapt(ambiguous));
        for (String marker : new String[]{"OVERWORLD", "FSH", "GBUFFERS_WATER", "SOLAS_BY_SEPTONIOUS",
                "uniform vec3 cameraPosition;", "float NoU", "getReflection", "specularHighlight", "gbuffersLighting",
                "vec2 lightmap", "vec3 worldPos"}) {
            String changed = PASS.replace(marker, "other");
            assertSame(changed, SolasWaterfall.adapt(changed), marker);
        }
    }
}
