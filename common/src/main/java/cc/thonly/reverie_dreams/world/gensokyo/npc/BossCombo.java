package cc.thonly.reverie_dreams.world.gensokyo.npc;

import net.minecraft.core.particles.SimpleParticleType;

import java.util.List;
import java.util.Objects;

/** One authored sequence. Windup, active and recovery are in server ticks. */
record BossCombo(SimpleParticleType trail, DuelSound call, DuelSound finish, List<Step> steps) {
    BossCombo {
        Objects.requireNonNull(trail);
        Objects.requireNonNull(call);
        Objects.requireNonNull(finish);
        steps = List.copyOf(steps);
        if (steps.size() < 2) throw new IllegalArgumentException("Incomplete combination");
        for (var step : steps) {
            if (step.windup() < 6 || step.active() < 1 || step.recovery() < 3)
                throw new IllegalArgumentException("Invalid attack timing " + step);
        }
    }

    boolean hasContact() {
        return steps.stream().anyMatch(Strike.class::isInstance);
    }

    sealed interface Step permits Strike, Volley {
        int windup();
        int active();
        int recovery();
        default int duration() { return windup() + active() + recovery(); }
    }

    enum Blow {
        DASH, DIVE, PALM, THRUST, SLASH, LIFT, STOMP;

        boolean travels() { return this == DASH || this == DIVE; }

        DuelSound sound() {
            return switch (this) {
                case DASH, DIVE -> DuelSound.DASH;
                case THRUST, SLASH -> DuelSound.SLASH;
                case PALM, LIFT -> DuelSound.PULSE;
                case STOMP -> DuelSound.IMPACT;
            };
        }
    }

    /** Reach and half-width are measured in blocks, damage in health points. */
    record Strike(Blow blow, int windup, int active, double reach, double radius, float damage,
                  int recovery) implements Step {
        Strike {
            Objects.requireNonNull(blow);
            if (!(reach > 0 && reach <= 14 && radius > 0 && radius <= 2 && damage > 0 && damage <= 6))
                throw new IllegalArgumentException("Invalid strike " + blow);
        }
    }

    enum Formation {
        STREAM, SCISSORS, WINGS, ORBIT, PETALS, SPIRAL, GATE, RAIN, COLUMN,
        ECHO, STASIS, REVERSE, MINE, CHORD, WAVE, CROSS, TRACE, RING
    }

    record Volley(Formation formation, int windup, int waves, int interval, int lanes,
                  double spread, float speed, int recovery) implements Step {
        Volley {
            Objects.requireNonNull(formation);
            if (waves < 2 || interval < 3 || lanes < 1 || spread <= 0 || !(speed > 0 && speed < 1))
                throw new IllegalArgumentException("Invalid volley " + formation);
        }

        @Override public int active() {
            int tail = switch (formation) {
                case REVERSE -> 12;
                case STASIS, MINE -> 9;
                default -> 0;
            };
            return (waves - 1) * interval + tail + 1;
        }
    }
}
