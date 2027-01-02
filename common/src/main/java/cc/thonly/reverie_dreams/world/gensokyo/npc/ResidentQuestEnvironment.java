package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import cc.thonly.reverie_dreams.registry.content.GensokyoLandmarks;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

final class ResidentQuestEnvironment {
    static final Identifier PLAYER = Identifier.parse("reverie_dreams:player");
    static final Identifier REGION = Identifier.parse("reverie_dreams:region");
    private record Key(UUID domain, UUID attempt, Identifier quest, Identifier objective, ResidentQuest.Event event, Identifier source) {}
    private final Map<UUID, Map<Key, ResidentQuestCheck.Snapshot>> positions = new HashMap<>();
    private final ResidentQuestBook book;
    private final ResidentSharedTasks shared;
    ResidentQuestEnvironment(ResidentQuestBook book) { this(book, null); }
    ResidentQuestEnvironment(ResidentQuestBook book, ResidentSharedTasks shared) { this.book = book; this.shared = shared; }
    void forget(ServerPlayer player) { positions.remove(player.getUUID()); }
    void reset(ServerPlayer player, Identifier quest) {
        var previous = positions.get(player.getUUID());
        if (previous != null) previous.keySet().removeIf(key -> key.domain == null && key.quest.equals(quest));
    }
    void tick(ServerPlayer player) {
        boolean watching = book.watches(player, null, ResidentQuest.Event.ENTER) || book.watches(player, null, ResidentQuest.Event.LEAVE)
                || book.watches(player, null, ResidentQuest.Event.TICK) || shared != null && (shared.watches(player.getUUID(), ResidentQuest.Event.ENTER)
                || shared.watches(player.getUUID(), ResidentQuest.Event.LEAVE) || shared.watches(player.getUUID(), ResidentQuest.Event.TICK));
        if (!player.isAlive() || player.isSpectator()) { forget(player); return; }
        if (!watching) { clear(player, false); return; }
        var profile = book.load(player);
        var snapshot = ResidentQuestCheck.Snapshot.capture(player);
        var prior = positions.computeIfAbsent(player.getUUID(), ignored -> new HashMap<>());
        var retained = new HashSet<Key>();
        if (profile != null) for (var active : profile.active().entrySet()) {
            var quest = ResidentDefinition.allQuests().get(active.getKey());
            if (quest == null) continue;
            sample(player, null, active.getKey(), quest, profile, snapshot, prior, retained);
        }
        if (shared != null) for (var round : shared.environment(player.getUUID()))
            sample(player, round.id(), round.definition().quest(), round.quest(), round.progress(), snapshot, prior, retained);
        prior.keySet().removeIf(key -> key.event != ResidentQuest.Event.VISIT && !retained.contains(key));
    }
    void visit(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) { forget(player); return; }
        if (!book.watches(player, null, ResidentQuest.Event.VISIT) && (shared == null || !shared.watches(player.getUUID(), ResidentQuest.Event.VISIT))) {
            clear(player, true); return;
        }
        var profile = book.load(player); var snapshot = ResidentQuestCheck.Snapshot.capture(player);
        var prior = positions.computeIfAbsent(player.getUUID(), ignored -> new HashMap<>()); var retained = new HashSet<Key>();
        if (profile != null) for (var active : profile.active().keySet()) {
            var quest = ResidentDefinition.allQuests().get(active);
            if (quest != null) visit(player, null, active, quest, profile, snapshot, prior, retained);
        }
        if (shared != null) for (var round : shared.environment(player.getUUID()))
            visit(player, round.id(), round.definition().quest(), round.quest(), round.progress(), snapshot, prior, retained);
        prior.keySet().removeIf(key -> key.event == ResidentQuest.Event.VISIT && !retained.contains(key));
    }
    private void clear(ServerPlayer player, boolean visits) {
        var prior = positions.get(player.getUUID());
        if (prior != null) {
            prior.keySet().removeIf(key -> (key.event == ResidentQuest.Event.VISIT) == visits);
            if (prior.isEmpty()) positions.remove(player.getUUID());
        }
    }
    private void visit(ServerPlayer player, UUID domain, Identifier id, ResidentQuest quest, ResidentQuestProfile profile,
                       ResidentQuestCheck.Snapshot snapshot, Map<Key, ResidentQuestCheck.Snapshot> prior, Set<Key> retained) {
        var attempt = profile.journal().attempts().get(id);
        for (var site : ResidentStation.sites(player.level()).entrySet()) {
            var definition = ResidentDefinition.get(site.getValue().role()); if (definition == null) continue;
            var entered = new HashSet<Identifier>();
            quest.watch(profile, id, condition -> {
                if (!(condition instanceof ResidentQuest.Count count) || count.event() != ResidentQuest.Event.VISIT || !count.matches(site.getKey())) return;
                var key = new Key(domain, attempt == null ? null : attempt.id(), id, count.id(), ResidentQuest.Event.VISIT, site.getKey()); retained.add(key);
                boolean inside = ResidentStation.contains(site.getValue().position().offset(definition.visitOffset()), player.blockPosition(), 1);
                var before = inside ? prior.put(key, snapshot) : prior.remove(key);
                if (inside && before == null) entered.add(count.id());
            });
            if (!entered.isEmpty()) {
                var atSite = snapshot.with(Map.of(ResidentQuestCounter.TARGET, site.getKey().toString()), Map.of());
                if (domain == null) book.record(player, ResidentQuest.Event.VISIT, atSite, count -> entered.contains(count.id()) ? 1 : 0, id);
                else shared.record(player.getUUID(), ResidentQuest.Event.VISIT, atSite, count -> entered.contains(count.id()) ? 1 : 0, domain);
            }
        }
    }
    private void sample(ServerPlayer player, UUID domain, Identifier id, ResidentQuest quest, ResidentQuestProfile profile,
                        ResidentQuestCheck.Snapshot snapshot, Map<Key, ResidentQuestCheck.Snapshot> prior, Set<Key> retained) {
        var context = ResidentQuestBook.Context.read(player, profile, profile.active().getOrDefault(id, Map.of())).at(snapshot);
        var attempt = profile.journal().attempts().get(id);
        quest.watch(profile, id, condition -> {
            if (!(condition instanceof ResidentQuest.Count count)) return;
            var event = count.event();
            if (event == ResidentQuest.Event.TICK) {
                if (count.matches(PLAYER)) record(player, domain, id, count.id(), event, snapshot, 20);
                return;
            }
            if (event != ResidentQuest.Event.ENTER && event != ResidentQuest.Event.LEAVE) return;
            var key = new Key(domain, attempt == null ? null : attempt.id(), id, count.id(), event, REGION);
            retained.add(key);
            boolean inside = inside(count, snapshot, context);
            var before = inside ? prior.put(key, snapshot) : prior.remove(key);
            if ((event == ResidentQuest.Event.ENTER && inside && before == null)
                    || (event == ResidentQuest.Event.LEAVE && !inside && before != null)) {
                record(player, domain, id, count.id(), event, event == ResidentQuest.Event.LEAVE ? before : snapshot, 1);
            }
        });
    }
    private void record(ServerPlayer player, UUID domain, Identifier quest, Identifier objective, ResidentQuest.Event event,
                        ResidentQuestCheck.Snapshot snapshot, int amount) {
        var targeted = snapshot.attributes().containsKey(ResidentQuestCounter.TARGET) ? snapshot
                : snapshot.with(Map.of(ResidentQuestCounter.TARGET, snapshot.dimension().toString()), Map.of());
        if (domain == null) book.record(player, event, targeted, rule -> rule.id().equals(objective) ? amount : 0, quest);
        else shared.record(player.getUUID(), event, targeted, rule -> rule.id().equals(objective) ? amount : 0, domain);
    }
    private static boolean inside(ResidentQuest.Count count, ResidentQuestCheck.Snapshot snapshot, ResidentQuestBook.Context context) {
        if (count.where().filter(where -> !where.test(context)).isPresent()) return false;
        if (count.target().equals(REGION)) return count.where().isPresent();
        if (GensokyoWorlds.matchesDimension(context.server(), count.target(), snapshot.dimension()) || count.target().equals(snapshot.biome())) return true;
        return GensokyoWorlds.matchesDimension(context.server(), RDBuiltinLevels.GENSOKYO.identifier(), snapshot.dimension()) && GensokyoLandmarks.get(count.target())
                .map(landmark -> landmark.horizontalDistance(snapshot.position().getX() + .5, snapshot.position().getZ() + .5) <= 32).orElse(false);
    }
}
