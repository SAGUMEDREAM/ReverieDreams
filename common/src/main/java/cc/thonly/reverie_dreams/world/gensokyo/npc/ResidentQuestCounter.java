package cc.thonly.reverie_dreams.world.gensokyo.npc;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.util.StringRepresentable;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public record ResidentQuestCounter(Mode mode, Identifier key, Set<ResidentQuest.Event> resetOn, long maxGap, boolean continuous) {
    public enum Mode implements StringRepresentable {
        SUM, DISTINCT, STREAK, DURATION, BEST;
        static final Codec<Mode> CODEC = StringRepresentable.fromEnum(Mode::values);
        @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }
    public static final Identifier ANY = Identifier.parse("reverie_dreams:any");
    static final Identifier TARGET = Identifier.parse("reverie_dreams:target");
    public static final ResidentQuestCounter SUM = new ResidentQuestCounter(Mode.SUM, TARGET, Set.of(), 0, false);
    public static final Codec<ResidentQuestCounter> CODEC = RecordCodecBuilder.<ResidentQuestCounter>create(instance -> instance.group(
            Mode.CODEC.fieldOf("mode").forGetter(ResidentQuestCounter::mode),
            Identifier.CODEC.optionalFieldOf("key", TARGET).forGetter(ResidentQuestCounter::key),
            ResidentQuest.Event.CODEC.listOf(0, 8).xmap(Set::copyOf, values -> values.stream().sorted().toList())
                    .optionalFieldOf("reset_on", Set.of()).forGetter(ResidentQuestCounter::resetOn),
            ResidentQuest.ticks(0, 1_000_000_000L).optionalFieldOf("max_gap", 0L).forGetter(ResidentQuestCounter::maxGap),
            Codec.BOOL.optionalFieldOf("continuous", false).forGetter(ResidentQuestCounter::continuous)
    ).apply(instance, ResidentQuestCounter::new)).validate(config -> config.resetOn().contains(ResidentQuest.Event.TICK)
            ? DataResult.error(() -> "tick cannot reset a counter") : DataResult.success(config));
    public ResidentQuestCounter { resetOn = Set.copyOf(resetOn); }

    record State(Set<String> seen, long tick, boolean matching, long best) {
        static final State EMPTY = new State(Set.of(), -1, false, 0);
        static final Codec<State> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.listOf(0, 256).xmap(Set::copyOf, values -> values.stream().sorted().toList())
                        .optionalFieldOf("seen", Set.of()).forGetter(State::seen),
                Codec.LONG.optionalFieldOf("tick", -1L).forGetter(State::tick),
                Codec.BOOL.optionalFieldOf("matching", false).forGetter(State::matching),
                ResidentQuest.ticks(0, 1_000_000_000L).optionalFieldOf("best", 0L).forGetter(State::best)
        ).apply(instance, State::new));
        State { seen = Set.copyOf(seen); }
    }
    record Update(int count, State state) {}

    Update update(State previous, int current, int goal, ResidentQuest.Event event, long tick,
                  int increment, boolean matches, String distinctKey, Double metric) {
        if (resetOn.contains(event)) return new Update(0, State.EMPTY);
        if (!matches) {
            if (mode == Mode.DURATION) return new Update(continuous ? 0 : current,
                    new State(Set.of(), tick, false, previous.best));
            return new Update(current, previous);
        }
        if (current >= goal) return new Update(current, previous);
        int result = current;
        State state = previous;
        switch (mode) {
            case SUM -> result = plus(current, increment, goal);
            case DISTINCT -> {
                if (distinctKey == null || distinctKey.length() > 160 || previous.seen.contains(distinctKey)) break;
                var keys = new HashSet<>(previous.seen);
                keys.add(distinctKey);
                result = plus(current, 1, goal);
                state = new State(result >= goal ? Set.of() : keys, tick, true, previous.best);
            }
            case STREAK -> {
                if (maxGap > 0 && previous.tick >= 0 && (tick < previous.tick || tick - previous.tick > maxGap)) result = 0;
                result = plus(result, increment, goal);
                state = new State(Set.of(), tick, true, Math.max(previous.best, result));
            }
            case DURATION -> {
                long elapsed = previous.tick < 0 || !previous.matching || tick < previous.tick ? 0 : tick - previous.tick;
                if (elapsed > (maxGap == 0 ? 40 : maxGap)) { elapsed = 0; if (continuous) current = 0; }
                result = plus(current, (int) Math.min(elapsed, Integer.MAX_VALUE), goal);
                state = new State(Set.of(), tick, true, previous.best);
            }
            case BEST -> {
                if (metric == null || !Double.isFinite(metric) || metric < 0 || metric > 1_000_000_000L) break;
                long best = Math.max(previous.best, (long) Math.floor(metric));
                result = (int) Math.min(goal, best);
                state = new State(Set.of(), tick, true, best);
            }
        }
        return new Update(result, state);
    }
    private static int plus(int value, int increment, int goal) { return (int) Math.min(goal, (long) value + Math.max(0, increment)); }
}
