package cc.thonly.reverie_dreams.client.audio.fumo;

/** Capture-thread impulses with frame-rate-independent, read-only render sampling. */
final class FumoBounce {
    private record Motion(long time, double position, double velocity, double frequency) {
    }

    private record Sample(double position, double velocity) {
        private static final Sample REST = new Sample(0, 0);
    }

    private volatile Motion motion = new Motion(Long.MIN_VALUE, 0, 0, 0);

    void kick(long time, float strength, float bpm) {
        Sample previous = sample(motion, time);
        double period = bpm > 0 ? Math.clamp(60.0 / bpm * .38, .14, .20) : .18;
        double frequency = 2 * Math.PI / period;
        double decay = frequency * .4;
        double peakTime = Math.atan2(frequency, decay) / frequency;
        // Normalize the impulse so one isolated full-strength kick peaks at one.
        double impulse = frequency * Math.exp(decay * peakTime) / Math.sin(frequency * peakTime);
        motion = new Motion(time, previous.position,
                previous.velocity + impulse * Math.clamp(strength, 0f, 1f), frequency);
    }

    float pulse(long now) {
        return (float) Math.clamp(sample(motion, now).position, -1, 1);
    }

    private static Sample sample(Motion motion, long now) {
        if (motion.time == Long.MIN_VALUE || now < motion.time) {
            return Sample.REST;
        }
        double seconds = (now - motion.time) / 1_000_000_000.0;
        if (seconds > 5 * 2 * Math.PI / motion.frequency) {
            return Sample.REST;
        }
        double decay = motion.frequency * .4;
        double sine = Math.sin(motion.frequency * seconds);
        double cosine = Math.cos(motion.frequency * seconds);
        double envelope = Math.exp(-decay * seconds);
        double coefficient = (motion.velocity + decay * motion.position) / motion.frequency;
        double position = motion.position * cosine + coefficient * sine;
        double velocity = motion.frequency * (coefficient * cosine - motion.position * sine) - decay * position;
        return new Sample(envelope * position, envelope * velocity);
    }
}
