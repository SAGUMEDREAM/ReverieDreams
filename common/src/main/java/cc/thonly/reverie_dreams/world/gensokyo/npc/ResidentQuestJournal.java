package cc.thonly.reverie_dreams.world.gensokyo.npc;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Sparse long-lived facts and current attempts; never attached to resident entities. */
record ResidentQuestJournal(Map<Identifier, String> facts, Map<Identifier, Attempt> attempts, java.util.Set<UUID> receipts, java.util.Optional<ResidentQuestNotice> notice) {
    ResidentQuestJournal(Map<Identifier, String> facts, Map<Identifier, Attempt> attempts) { this(facts, attempts, java.util.Set.of(), java.util.Optional.empty()); }
    ResidentQuestJournal(Map<Identifier, String> facts, Map<Identifier, Attempt> attempts, java.util.Set<UUID> receipts) { this(facts, attempts, receipts, java.util.Optional.empty()); }
    static final ResidentQuestJournal EMPTY = new ResidentQuestJournal(Map.of(), Map.of());
    static final Codec<ResidentQuestJournal> CODEC = RecordCodecBuilder.<ResidentQuestJournal>create(i -> i.group(
            Codec.unboundedMap(Identifier.CODEC, Codec.string(0, 160)).optionalFieldOf("facts", Map.of()).forGetter(ResidentQuestJournal::facts),
            Codec.unboundedMap(Identifier.CODEC, Attempt.CODEC).optionalFieldOf("attempts", Map.of()).forGetter(ResidentQuestJournal::attempts),
            UUIDUtil.STRING_CODEC.listOf(0, 256).xmap(java.util.Set::copyOf, values -> values.stream().sorted().toList()).optionalFieldOf("receipts", java.util.Set.of()).forGetter(ResidentQuestJournal::receipts),
            ResidentQuestNotice.CODEC.optionalFieldOf("notice").forGetter(ResidentQuestJournal::notice)
    ).apply(i, ResidentQuestJournal::new)).validate(journal -> journal.facts.size() <= 4096 && journal.attempts.size() <= 32
            ? DataResult.success(journal) : DataResult.error(() -> "resident journal limit exceeded"));
    ResidentQuestJournal { facts = Map.copyOf(facts); attempts = Map.copyOf(attempts); receipts = java.util.Set.copyOf(receipts); }
    record Attempt(UUID id, int version, Identifier stage, long started, long stageStarted, boolean ready, String failure,
                   Map<Identifier, ResidentQuestCounter.State> counters) {
        static final Codec<Attempt> CODEC = RecordCodecBuilder.create(i -> i.group(
                UUIDUtil.STRING_CODEC.fieldOf("id").forGetter(Attempt::id), Codec.INT.fieldOf("version").forGetter(Attempt::version),
                Identifier.CODEC.fieldOf("stage").forGetter(Attempt::stage), Codec.LONG.fieldOf("started").forGetter(Attempt::started),
                Codec.LONG.fieldOf("stage_started").forGetter(Attempt::stageStarted),
                Codec.BOOL.optionalFieldOf("ready", false).forGetter(Attempt::ready),
                Codec.string(0, 160).optionalFieldOf("failure", "").forGetter(Attempt::failure),
                Codec.unboundedMap(Identifier.CODEC, ResidentQuestCounter.State.CODEC).optionalFieldOf("counters", Map.of()).forGetter(Attempt::counters)
        ).apply(i, Attempt::new));
        Attempt { counters = Map.copyOf(counters); }
        static Attempt start(ResidentQuest quest, long tick) {
            return new Attempt(UUID.randomUUID(), quest.flow().map(ResidentQuestFlow::version).orElse(0),
                    quest.flow().map(flow -> flow.stages().getFirst().id()).orElse(ResidentDefinition.PROTOTYPE), tick, tick, false, "", Map.of());
        }
        Attempt counters(Map<Identifier, ResidentQuestCounter.State> values) { return new Attempt(id, version, stage, started, stageStarted, ready, failure, values); }
        Attempt stage(Identifier next, long tick, boolean done) { return new Attempt(id, version, next, started, tick, done, "", counters); }
        Attempt fail(String reason) { return new Attempt(id, version, stage, started, stageStarted, false, reason, counters); }
    }
    ResidentQuestJournal notice(java.util.Optional<ResidentQuestNotice> value) { return new ResidentQuestJournal(facts, attempts, receipts, value); }
    ResidentQuestJournal receipt(UUID id, boolean add) {
        var changed = new java.util.HashSet<>(receipts); if (add) changed.add(id); else changed.remove(id);
        return new ResidentQuestJournal(facts, attempts, changed, notice);
    }
    ResidentQuestJournal attempt(Identifier quest, Attempt attempt) {
        var changed = new HashMap<>(attempts); if (attempt == null) changed.remove(quest); else changed.put(quest, attempt);
        return new ResidentQuestJournal(facts, changed, receipts, notice);
    }
    ResidentQuestJournal fact(Identifier id, String value) {
        var changed = new HashMap<>(facts); if (value.isEmpty()) changed.remove(id); else changed.put(id, value);
        return new ResidentQuestJournal(changed, attempts, receipts, notice);
    }
}
