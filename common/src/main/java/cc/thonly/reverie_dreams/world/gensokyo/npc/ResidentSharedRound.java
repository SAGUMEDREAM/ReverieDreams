package cc.thonly.reverie_dreams.world.gensokyo.npc;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

record ResidentSharedRound(UUID id, Identifier activity, ResidentSharedTask definition, ResidentQuest quest, long period,
                           UUID leader, Map<UUID, Integer> members, Set<UUID> departed, Map<UUID, Boolean> claims,
                           boolean started, ResidentQuestProfile progress, Map<UUID, UUID> notices) {
    ResidentSharedRound(UUID id, Identifier activity, ResidentSharedTask definition, ResidentQuest quest, long period, UUID leader,
                        Map<UUID, Integer> members, Set<UUID> departed, Map<UUID, Boolean> claims, boolean started, ResidentQuestProfile progress) {
        this(id, activity, definition, quest, period, leader, members, departed, claims, started, progress, Map.of());
    }
    static final Codec<ResidentSharedRound> CODEC = RecordCodecBuilder.<ResidentSharedRound>create(i -> i.group(
            UUIDUtil.STRING_CODEC.fieldOf("id").forGetter(ResidentSharedRound::id), Identifier.CODEC.fieldOf("activity").forGetter(ResidentSharedRound::activity),
            ResidentSharedTask.CODEC.fieldOf("definition").forGetter(ResidentSharedRound::definition), ResidentQuest.CODEC.fieldOf("quest").forGetter(ResidentSharedRound::quest),
            Codec.LONG.fieldOf("period").forGetter(ResidentSharedRound::period), UUIDUtil.STRING_CODEC.fieldOf("leader").forGetter(ResidentSharedRound::leader),
            Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.intRange(0, Integer.MAX_VALUE)).fieldOf("members").forGetter(ResidentSharedRound::members),
            UUIDUtil.STRING_CODEC.listOf(0, 4096).xmap(Set::copyOf, values -> values.stream().sorted().toList()).fieldOf("departed").forGetter(ResidentSharedRound::departed),
            Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.BOOL).fieldOf("claims").forGetter(ResidentSharedRound::claims),
            Codec.BOOL.fieldOf("started").forGetter(ResidentSharedRound::started), ResidentQuestProfile.CODEC.fieldOf("progress").forGetter(ResidentSharedRound::progress),
            Codec.unboundedMap(UUIDUtil.STRING_CODEC, UUIDUtil.STRING_CODEC).optionalFieldOf("notices", Map.of()).forGetter(ResidentSharedRound::notices)
    ).apply(i, ResidentSharedRound::new)).validate(round -> round.members.size() <= (round.definition.scope() == ResidentSharedTask.Scope.TEAM ? 8 : 4096)
            && round.members.keySet().containsAll(round.departed) && round.members.keySet().containsAll(round.claims.keySet())
            ? DataResult.success(round) : DataResult.error(() -> "invalid shared participants or claims"));
    ResidentSharedRound { members = Map.copyOf(members); departed = Set.copyOf(departed); claims = Map.copyOf(claims); notices = Map.copyOf(notices); }
    ResidentSharedRound notice(UUID id, UUID owner) {
        var values = new HashMap<>(notices); if (owner == null) values.remove(id); else values.put(id, owner);
        return new ResidentSharedRound(this.id, activity, definition, quest, period, leader, members, departed, claims, started, progress, values);
    }
    ResidentSharedRound join(UUID player) {
        var values = new HashMap<>(members); values.putIfAbsent(player, 0);
        return new ResidentSharedRound(id, activity, definition, quest, period, leader, values, departed, claims, started, progress, notices);
    }
    ResidentSharedRound leave(UUID player) {
        var values = new HashSet<>(departed); values.add(player);
        return new ResidentSharedRound(id, activity, definition, quest, period, leader, members, values, claims, started, progress, notices);
    }
    ResidentSharedRound start(long tick) {
        var profile = ResidentQuestProfile.EMPTY.withActive(definition.quest(), Map.of()).journal(ResidentQuestJournal.EMPTY.attempt(definition.quest(), ResidentQuestJournal.Attempt.start(quest, tick)));
        var reset = new HashMap<>(members); reset.replaceAll((id, value) -> 0);
        return new ResidentSharedRound(id, activity, definition, quest, period, leader, reset, departed, claims, true, profile, notices);
    }
    ResidentSharedRound advance(UUID player, ResidentQuestProfile profile) {
        int before = progress.active().values().stream().flatMap(value -> value.values().stream()).mapToInt(Integer::intValue).sum();
        int after = profile.active().values().stream().flatMap(value -> value.values().stream()).mapToInt(Integer::intValue).sum();
        var oldAttempt = progress.journal().attempts().get(definition.quest()); var newAttempt = profile.journal().attempts().get(definition.quest());
        boolean advanced = after > before || oldAttempt != null && newAttempt != null && (!oldAttempt.stage().equals(newAttempt.stage()) || !oldAttempt.ready() && newAttempt.ready());
        var values = new HashMap<>(members); if (advanced) values.computeIfPresent(player, (id, credit) -> credit == Integer.MAX_VALUE ? credit : credit + 1);
        return new ResidentSharedRound(id, activity, definition, quest, period, leader, values, departed, claims, started, profile, notices);
    }
    ResidentSharedRound claim(UUID player, boolean delivered) {
        var values = new HashMap<>(claims); values.put(player, delivered);
        return new ResidentSharedRound(id, activity, definition, quest, period, leader, members, departed, values, started, progress, notices);
    }
}
