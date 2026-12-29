package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.data.danmaku.stg.motion.MotionSegment;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

/** Duel-only choreography. No registration as a player item or a scripted STG spell. */
public final class DuelPatterns {
    private static final Map<Identifier, Card> CARDS = build();

    private DuelPatterns() {}

    private static Map<Identifier, Card> build() {
        var book = new Book();
        ScarletCards.write(book);
        SpringCards.write(book);
        NightCards.write(book);
        MoonCards.write(book);
        MountainCards.write(book);
        return Map.copyOf(book.cards);
    }

    public static Stream<Identifier> soundIds() {
        return CARDS.values().stream().map(Card::sound).sorted();
    }

    static Card require(Identifier id) {
        return Objects.requireNonNull(CARDS.get(id), () -> "Missing duel pattern for " + id);
    }

    static final class Book {
        private final Map<Identifier, Card> cards = new LinkedHashMap<>();

        void add(String path, String type, int accent, int lanes, List<Integer> gaps, Equation equation) {
            var card = new Card(ReverieDreams.id("duel/" + path), ReverieDreams.id(type),
                    accent, lanes, List.copyOf(gaps), equation);
            if (cards.putIfAbsent(ReverieDreams.id(path), card) != null)
                throw new IllegalArgumentException("Duplicate duel pattern " + path);
        }
    }

    /**
     * The equation runs once per muzzle per volley. i is the lane, a its angle, u its signed
     * position across a line, s alternates lanes, v alternates volleys, t is phase in radians
     * and b is the volley index. A null result leaves a hole in the pattern.
     */
    @FunctionalInterface
    interface Equation {
        Shot plot(int i, double a, double u, int s, int v, double t, int b);
    }

    record Card(Identifier sound, Identifier type, int accent, int lanes, List<Integer> gaps, Equation equation) {
        int interval(int beat) { return gaps.get(beat % gaps.size()); }

        Shot plot(int lane, int beat) {
            return equation.plot(lane, Math.TAU * lane / lanes, 2.0 * lane / (lanes - 1) - 1,
                    lane % 2 == 0 ? 1 : -1, beat % 2 == 0 ? 1 : -1, beat * Math.PI / 6, beat);
        }
    }

    // Offsets in blocks in the arena frame, then offsets on the locked player plane.
    record Shot(double x, double y, double z, double aimX, double aimY, double speed, List<MotionSegment> motion) {}

    static Shot shot(double x, double y, double z, double aimX, double aimY, double speed, MotionSegment... motion) {
        return new Shot(x, y, z, aimX, aimY, speed, List.of(motion));
    }

    static MotionSegment turn(int tick, double degrees) {
        return MotionSegment.turn(tick, (float) degrees, new Vec3(0, 1, 0));
    }

    static MotionSegment bend(int tick, double degrees) {
        return MotionSegment.rotate(tick, (float) degrees);
    }

    static MotionSegment straight(int tick) { return MotionSegment.linear(tick); }
    static MotionSegment speed(int tick, double value) { return MotionSegment.setSpeed(tick, (float) value); }
    static MotionSegment hold(int tick, int duration) { return MotionSegment.freeze(tick, duration); }
    static MotionSegment push(int tick, double rate) { return MotionSegment.accelerate(tick, (float) rate); }

    static MotionSegment drop(int tick, double rate, int duration) {
        return MotionSegment.accelerateVector(tick, new Vec3(0, rate, 0), duration);
    }
}
