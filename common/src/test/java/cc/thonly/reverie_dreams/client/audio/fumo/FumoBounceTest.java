package cc.thonly.reverie_dreams.client.audio.fumo;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FumoBounceTest {
    private static final long START = 1_000_000_000L;

    @Test
    void matchesReferenceSquashReboundAndSettlingAtDifferentTempos() {
        for (float bpm : new float[]{0, 60, 120, 180, 240}) {
            FumoBounce bounce = new FumoBounce();
            assertEquals(0, bounce.pulse(START));
            bounce.kick(START, 1, bpm);
            int peakMillis = 0;
            float peak = 0, rebound = 0;
            for (int millis = 0; millis <= 1600; millis++) {
                float pulse = bounce.pulse(START + millis * 1_000_000L);
                if (pulse > peak) {
                    peak = pulse;
                    peakMillis = millis;
                }
                rebound = Math.min(rebound, pulse);
            }
            assertTrue(peakMillis >= 60 && peakMillis <= 450, "BPM=" + bpm + " peak=" + peakMillis);
            assertEquals(1, peak, .001);
            assertTrue(rebound >= -.451 && rebound <= -.449, "rebound=" + rebound);
            assertTrue(Math.abs(bounce.pulse(START + 1_400_000_000L)) < .01);
            assertEquals(0, bounce.pulse(START + 1_500_000_000L));
        }
    }

    @Test
    void aNewKickPreservesDisplacementAndAddsToTheExistingReboundVelocity() {
        FumoBounce bounce = new FumoBounce();
        bounce.kick(START, .8f, 120);
        long second = START + 150_000_000L;
        float before = bounce.pulse(second);
        assertTrue(Math.abs(before) > .01);
        bounce.kick(second, .7f, 180);
        assertEquals(before, bounce.pulse(second), .000001f);
        assertEquals(before, bounce.pulse(second + 1), .000001f);
        assertTrue(bounce.pulse(second + 1_000_000L) > before);
        assertEquals(0, bounce.pulse(second + 2_000_000_000L));
    }

    @Test
    void renderingAtDifferentFrameRatesDoesNotAdvanceOrChangeTheAnimation() {
        FumoBounce reference = new FumoBounce();
        FumoBounce frequent = new FumoBounce();
        reference.kick(START, .8f, 180);
        frequent.kick(START, .8f, 180);
        for (int frame = 0; frame <= 144; frame++) {
            frequent.pulse(START + frame * 1_000_000_000L / 144);
        }
        for (int frame = 0; frame <= 30; frame++) {
            long now = START + frame * 1_000_000_000L / 30;
            assertEquals(reference.pulse(now), frequent.pulse(now));
        }
    }

    @Test
    void changingTempoPreservesTheCurrentVelocityBeforeAddingAnImpulse() {
        FumoBounce bounce = new FumoBounce();
        bounce.kick(START, .8f, 120);
        long change = START + 90_000_000L;
        float position = bounce.pulse(change);
        double beforeVelocity = (position - bounce.pulse(change - 10_000L)) / .00001;
        bounce.kick(change, 0, 240);
        assertEquals(position, bounce.pulse(change), .000001f);
        double afterVelocity = (bounce.pulse(change + 10_000L) - position) / .00001;
        assertEquals(beforeVelocity, afterVelocity, .02);
    }

    @Test
    void kickStrengthControlsAmplitudeAndDenseKicksStayBounded() {
        FumoBounce quiet = new FumoBounce();
        FumoBounce loud = new FumoBounce();
        quiet.kick(START, .35f, 120);
        loud.kick(START, 1, 120);
        assertEquals(loud.pulse(START + 30_000_000L) * .35f, quiet.pulse(START + 30_000_000L), .000001f);
        for (int beat = 0; beat < 100; beat++) {
            long now = START + beat * 140_000_000L;
            loud.kick(now, 1, 240);
            for (int millis = 0; millis < 140; millis++) {
                float pulse = loud.pulse(now + millis * 1_000_000L);
                assertTrue(Float.isFinite(pulse) && Math.abs(pulse) <= 1);
            }
        }
    }

    @Test
    void clockDiscontinuityStartsFromRest() {
        FumoBounce bounce = new FumoBounce();
        bounce.kick(START, 1, 120);
        assertEquals(0, bounce.pulse(START - 1));
        bounce.kick(START - 100_000_000L, .5f, 120);
        assertEquals(0, bounce.pulse(START - 100_000_000L));
    }
}
