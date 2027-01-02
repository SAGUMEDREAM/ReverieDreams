package cc.thonly.reverie_dreams.client.renderer;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SolasCloudHeightTest {
    private static final String SOURCE = """
            #define OVERWORLD
            #define VC_SHADOWS
            #define VC_DYNAMIC_WEATHER
            #define VC_HEIGHT 190.0 // slider
            float height = VC_HEIGHT;
            """;

    @Test
    void adaptsCloudPassEvenWithPlanarCloudsAndOnlyOnce() {
        String adapted = SolasCloudHeight.adapt(SOURCE + "float cloudHeightFactor = 1.0;");
        assertTrue(adapted.contains("uniform float cloudHeight;"));
        assertTrue(adapted.contains("cloudHeight > 300.0 ? cloudHeight + (190.0 - 190.0) : 190.0"));
        assertSame(adapted, SolasCloudHeight.adapt(adapted));
    }

    @Test
    void keepsSliderOffsetAndAllShadowReferences() {
        String source = SOURCE.replace("190.0", "230.0") + "float delta = cameraPosition.y - VC_HEIGHT;";
        String adapted = SolasCloudHeight.adapt(source);
        assertTrue(adapted.contains("cloudHeight + (230.0 - 190.0) : 230.0"));
        assertEquals(source.substring(source.indexOf("// slider")), adapted.substring(adapted.indexOf("// slider")));
    }

    @Test
    void leavesOtherProgramsAndNativeCloudHeightAlone() {
        for (String source : new String[]{SOURCE.replace("OVERWORLD", "END"), SOURCE.replace("190.0", "BASE"),
                SOURCE.replace("VC_SHADOWS", "OTHER"), SOURCE + "uniform float cloudHeight;",
                SOURCE.replace("float height = VC_HEIGHT;", "")}) {
            assertSame(source, SolasCloudHeight.adapt(source));
        }
    }
}
