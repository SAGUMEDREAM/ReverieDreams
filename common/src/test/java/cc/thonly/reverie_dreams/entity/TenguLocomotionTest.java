package cc.thonly.reverie_dreams.entity;

import cc.thonly.reverie_dreams.entity.variant.TenguAppearance;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

import static cc.thonly.reverie_dreams.entity.TenguLocomotion.Flight.Phase.FLAP;
import static cc.thonly.reverie_dreams.entity.TenguLocomotion.Flight.Phase.GLIDE;
import static cc.thonly.reverie_dreams.entity.TenguLocomotion.Flight.Phase.GROUND;
import static cc.thonly.reverie_dreams.entity.TenguLocomotion.Flight.Phase.LAND;
import static cc.thonly.reverie_dreams.entity.TenguLocomotion.Flight.Phase.TAKEOFF;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TenguLocomotionTest {
    @Test
    void forearmsNeverBendBackwardsRelativeToTheUpperArm() throws IOException {
        var ids = Arrays.stream(TenguAppearance.values()).map(TenguAppearance::animationId).distinct().toList();
        for (var id : ids) {
            String path = "/assets/" + id.getNamespace() + "/geckolib/animations/" + id.getPath() + ".animation.json";
            try (var stream = getClass().getResourceAsStream(path)) {
                assertNotNull(stream, path);
                var json = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
                var clips = json.getAsJsonObject().getAsJsonObject("animations");
                for (var clip : clips.entrySet()) {
                    var bones = clip.getValue().getAsJsonObject().getAsJsonObject("bones");
                    for (String arm : List.of("right_forearm", "left_forearm")) {
                        if (!bones.has(arm)) continue;
                        // On both Tengu rigs, local X is zero at extension and negative in flexion.
                        var rotations = bones.getAsJsonObject(arm).getAsJsonObject("rotation");
                        for (var key : rotations.entrySet()) {
                            double x = key.getValue().getAsJsonObject().getAsJsonArray("vector").get(0).getAsDouble();
                            assertTrue(x <= 0, () -> id + " " + clip.getKey() + " " + arm
                                    + " at " + key.getKey() + "s bends backwards by " + x + " degrees");
                        }
                    }
                }
            }
        }
    }

    @Test
    void missedPositionSampleHoldsTheStepAndStationaryNoiseDoesNotRestartIt() {
        var gait = new TenguLocomotion.Gait();
        gait.update(.18, 1, true);
        assertTrue(gait.active());
        assertTrue(gait.phase(1) > gait.phase(0));
        double lastStep = gait.phase(1);

        gait.update(0, 1, true);
        assertTrue(gait.active());
        assertEquals(lastStep, gait.phase(.5), 1e-9);
        gait.update(.002, 1, true);
        assertFalse(gait.active());
        gait.update(.004, 1, true);
        assertFalse(gait.active());
        gait.update(.03, 1, true);
        assertTrue(gait.active());

        gait.update(1.5, 1, true);
        assertFalse(gait.active(), "A position snap does not make a step");
        gait.update(.20, 1, false);
        assertFalse(gait.active(), "Airborne displacement is not a ground step");
    }

    @Test
    void crowLaunchesCoastsAndFoldsOnlyAfterConfirmedGroundContact() {
        var flight = new TenguLocomotion.Flight();
        ticks(flight, 2, true, 0, 0);
        ticks(flight, 1, false, .12, .055);
        assertEquals(GROUND, flight.phase());
        ticks(flight, 1, false, .12, .055);
        assertEquals(TAKEOFF, flight.phase());
        ticks(flight, 8, false, .12, .06);
        assertEquals(FLAP, flight.phase());
        ticks(flight, 12, false, .12, -.015);
        assertEquals(GLIDE, flight.phase());
        ticks(flight, 1, false, .025, 0);
        assertEquals(GLIDE, flight.phase());
        ticks(flight, 1, false, .025, 0);
        assertEquals(FLAP, flight.phase(), "A stationary hover must flap again");
        ticks(flight, 1, true, 0, -.025);
        assertEquals(FLAP, flight.phase());
        ticks(flight, 1, true, 0, 0);
        assertEquals(LAND, flight.phase());
        assertEquals(0, flight.elapsed());
        ticks(flight, 8, true, 0, 0);
        assertEquals(GROUND, flight.phase());
    }

    @Test
    void crowSkipsLaunchWhenFallingOrFirstSeenInAir() {
        var flight = new TenguLocomotion.Flight();
        ticks(flight, 2, true, 0, 0);
        ticks(flight, 4, false, .12, -.10);
        assertEquals(FLAP, flight.phase());
        var alreadyFlying = new TenguLocomotion.Flight();
        ticks(alreadyFlying, 4, false, .12, .08);
        assertEquals(FLAP, alreadyFlying.phase());
    }

    private static void ticks(TenguLocomotion.Flight flight, int count, boolean ground, double horizontal, double vertical) {
        for (int i = 0; i < count; i++) flight.update(ground, true, horizontal, vertical);
    }
}
