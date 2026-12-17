package cc.thonly.reverie_dreams.world.gensokyo.npc;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

record ResidentQuestProfile(Map<Identifier, Map<Identifier, Integer>> active, Map<Identifier, Stamp> completed,
                            boolean trialCleared, Map<Identifier, Identifier> choices,
                            Optional<ResidentQuestSettlement> pending, ResidentQuestJournal journal) {
    ResidentQuestProfile(Map<Identifier, Map<Identifier, Integer>> active, Map<Identifier, Stamp> completed,
                         boolean trialCleared, Map<Identifier, Identifier> choices, Optional<ResidentQuestSettlement> pending) {
        this(active, completed, trialCleared, choices, pending, ResidentQuestJournal.EMPTY);
    }
    ResidentQuestProfile journal(ResidentQuestJournal value) { return new ResidentQuestProfile(active, completed, trialCleared, choices, pending, value); }
    static final ResidentQuestProfile EMPTY = new ResidentQuestProfile(Map.of(), Map.of(), false, Map.of(), Optional.empty());
    private static final Codec<Map<Identifier, Integer>> COUNTS_CODEC = Codec.unboundedMap(
            Identifier.CODEC, Codec.intRange(1, ResidentQuest.MAX_AMOUNT));
    private static final Codec<ResidentQuestProfile> PROFILE_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(1, 2).fieldOf("version").forGetter(profile -> 2),
            Codec.unboundedMap(Identifier.CODEC, COUNTS_CODEC).optionalFieldOf("active", Map.of())
                    .forGetter(ResidentQuestProfile::active),
            Codec.unboundedMap(Identifier.CODEC, Stamp.CODEC).optionalFieldOf("completed", Map.of())
                    .forGetter(ResidentQuestProfile::completed),
            Codec.BOOL.optionalFieldOf("trial_cleared", false).forGetter(ResidentQuestProfile::trialCleared),
            Codec.unboundedMap(Identifier.CODEC, Identifier.CODEC).optionalFieldOf("choices", Map.of()).forGetter(ResidentQuestProfile::choices),
            ResidentQuestSettlement.CODEC.optionalFieldOf("pending").forGetter(ResidentQuestProfile::pending),
            ResidentQuestJournal.CODEC.optionalFieldOf("journal", ResidentQuestJournal.EMPTY).forGetter(ResidentQuestProfile::journal)
    ).apply(instance, (version, active, completed, trialCleared, choices, pending, journal) ->
            new ResidentQuestProfile(active, completed, trialCleared, choices, pending, journal)));

    static final Codec<ResidentQuestProfile> CODEC = Codec.withAlternative(PROFILE_CODEC,
            ResidentDefinition.Progress.CODEC, ResidentQuestProfile::legacy);

    record Stamp(Optional<Long> day, Optional<Long> tick, int total, int daily, int weekly, Optional<Identifier> branch) {
        Stamp(Optional<Long> day, Optional<Long> tick) {
            this(day, tick, 1, 1, 1, Optional.empty());
        }
        private static final Stamp UNKNOWN = new Stamp(Optional.empty(), Optional.empty());
        static final Codec<Stamp> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.LONG.optionalFieldOf("day").forGetter(Stamp::day),
                Codec.LONG.validate(tick -> tick >= 0 ? DataResult.success(tick)
                        : DataResult.error(() -> "Negative completion tick")).optionalFieldOf("tick").forGetter(Stamp::tick),
                Codec.intRange(1, Integer.MAX_VALUE).optionalFieldOf("total", 1).forGetter(Stamp::total),
                Codec.intRange(1, Integer.MAX_VALUE).optionalFieldOf("daily", 1).forGetter(Stamp::daily),
                Codec.intRange(1, Integer.MAX_VALUE).optionalFieldOf("weekly", 1).forGetter(Stamp::weekly),
                Identifier.CODEC.optionalFieldOf("branch").forGetter(Stamp::branch)
        ).apply(instance, Stamp::new));

        static Stamp next(Stamp previous, long day, long tick, Identifier branch) {
            boolean sameDay = previous != null && previous.day().filter(value -> value == day).isPresent();
            boolean sameWeek = previous != null && previous.day().filter(value -> Math.floorDiv(value, 7) == Math.floorDiv(day, 7)).isPresent();
            return new Stamp(Optional.of(day), Optional.of(tick), increment(previous == null ? 0 : previous.total()),
                    increment(sameDay ? previous.daily() : 0), increment(sameWeek ? previous.weekly() : 0), Optional.ofNullable(branch));
        }

        private static int increment(int value) { return value == Integer.MAX_VALUE ? value : value + 1; }
    }

    private static ResidentQuestProfile legacy(ResidentDefinition.Progress progress) {
        return switch (progress) {
            case AVAILABLE -> EMPTY;
            case ACTIVE -> EMPTY.withActive(ResidentDefinition.PROTOTYPE, Map.of());
            case READY -> EMPTY.withActive(ResidentDefinition.PROTOTYPE, Map.of(ResidentQuest.VISIT_OBJECTIVE, 1));
            case REWARDED, CLEARED -> EMPTY.complete(ResidentDefinition.PROTOTYPE, Stamp.UNKNOWN, progress == ResidentDefinition.Progress.CLEARED);
        };
    }

    ResidentQuestProfile withActive(Identifier quest, Map<Identifier, Integer> counts) {
        var changed = new HashMap<>(active);
        if (counts == null) changed.remove(quest);
        else changed.put(quest, Map.copyOf(counts));
        var selected = new HashMap<>(choices);
        if (counts == null) selected.remove(quest);
        return new ResidentQuestProfile(Map.copyOf(changed), completed, trialCleared, Map.copyOf(selected), pending, counts == null ? journal.attempt(quest, null) : journal);
    }

    ResidentQuestProfile complete(Identifier quest, Stamp stamp, boolean cleared) {
        var remaining = new HashMap<>(active);
        remaining.remove(quest);
        var history = new HashMap<>(completed);
        history.put(quest, stamp);
        var selected = new HashMap<>(choices);
        selected.remove(quest);
        return new ResidentQuestProfile(Map.copyOf(remaining), Map.copyOf(history), cleared, Map.copyOf(selected), Optional.empty(), journal.attempt(quest, null));
    }

    ResidentQuestProfile clearTrial() {
        return new ResidentQuestProfile(active, completed, true, choices, pending, journal);
    }

    ResidentQuestProfile choose(Identifier quest, Identifier branch) {
        var selected = new HashMap<>(choices);
        selected.put(quest, branch);
        return new ResidentQuestProfile(active, completed, trialCleared, Map.copyOf(selected), pending, journal);
    }

    ResidentQuestProfile prepare(ResidentQuestSettlement settlement) {
        return new ResidentQuestProfile(active, completed, trialCleared, choices, Optional.of(settlement), journal);
    }
}
