package cc.thonly.reverie_dreams.client.audio.fumo;

import java.util.ArrayList;
import java.util.List;

/** Read-only render sampling of the reference GIF's planted squash, rebound and settling. */
final class FumoBounce {
    private static final double[] PHASE = {0, .08, .24, .33, .49, .65, .82, 1};
    private static final double[] POSE = {0, .06, 1, 1, -.45, -.10, .02, 0};

    private record Motion(long time, double duration, float strength) {}
    private volatile List<Motion> motions = List.of();

    void kick(long time, float strength, float bpm) {
        var previous = motions;
        var next = new ArrayList<Motion>();
        if (previous.isEmpty() || time >= previous.getLast().time) {
            for (var motion : previous) {
                if ((time - motion.time) / 1_000_000_000.0 < motion.duration) next.add(motion);
            }
        }
        // The 67-frame / 20 ms reference lasts 1.34 s; an established tempo fits it to one beat.
        double duration = Float.isFinite(bpm) && bpm > 0 ? Math.clamp(60.0 / bpm, .25, 1.34) : 1.34;
        if (Float.isFinite(strength) && strength > 0) {
            next.add(new Motion(time, duration, Math.clamp(strength, 0, 1)));
        }
        // Capture rejects kicks closer than 140 ms; leave headroom while bounding retained state.
        motions = List.copyOf(next.subList(Math.max(0, next.size() - 16), next.size()));
    }

    float pulse(long now) {
        var snapshot = motions;
        if (snapshot.isEmpty() || now < snapshot.getLast().time) return 0;
        double pulse = 0;
        for (var motion : snapshot) {
            double phase = (now - motion.time) / (motion.duration * 1_000_000_000.0);
            pulse += motion.strength * pose(phase);
        }
        return (float) Math.clamp(pulse, -1, 1);
    }

    private static double pose(double phase) {
        if (phase <= 0 || phase >= 1) return 0;
        for (int i = 1; i < PHASE.length; i++) {
            if (phase <= PHASE[i]) {
                double t = (phase - PHASE[i - 1]) / (PHASE[i] - PHASE[i - 1]);
                double ease = t * t * (3 - 2 * t);
                return POSE[i - 1] + (POSE[i] - POSE[i - 1]) * ease;
            }
        }
        return 0;
    }
}