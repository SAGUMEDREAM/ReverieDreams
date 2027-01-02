package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.advancement.JourneyGoal;
import cc.thonly.reverie_dreams.data.npc.NPCRoleType;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.ToIntFunction;
import java.util.function.Function;

final class ResidentQuestBook {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int MAX_ACTIVE = 32;
    private final MinecraftServer server;
    private final Map<UUID, ResidentQuestProfile> profiles = new HashMap<>();
    private final Set<UUID> dirty = new HashSet<>();
    private final Set<UUID> unreadable = new HashSet<>();

    record Context(ResidentQuestProfile profile, Map<Identifier, Integer> counts, long day, long tick,
                   ServerPlayer player, ResidentQuestCheck.Snapshot snapshot, MinecraftServer server) {
        Context(ResidentQuestProfile profile, Map<Identifier, Integer> counts, long day, long tick) {
            this(profile, counts, day, tick, null, null, null);
        }
        static Context read(MinecraftServer server, ResidentQuestProfile profile, Map<Identifier, Integer> counts) {
            var clockLevel = server.overworld();
            return new Context(profile, counts, Math.floorDiv(clockLevel.getOverworldClockTime(), 24000L),
                    clockLevel.getGameTime(), null, null, server);
        }
        static Context read(ServerPlayer player, ResidentQuestProfile profile, Map<Identifier, Integer> counts) {
            var context = read(player.level().getServer(), profile, counts);
            return new Context(profile, counts, context.day, context.tick, player,
                    ResidentQuestCheck.Snapshot.capture(player), context.server);
        }
        Context at(ResidentQuestCheck.Snapshot snapshot) { return new Context(profile, counts, day, tick, player, snapshot, server); }
        Context forProfile(ResidentQuestProfile value, Map<Identifier, Integer> counts) { return new Context(value, counts, day, tick, player, snapshot, server); }
        Context withCounts(Map<Identifier, Integer> counts) { return new Context(profile, counts, day, tick, player, snapshot, server); }
    }

    ResidentQuestBook(MinecraftServer server) {
        this.server = server;
    }

    ResidentQuestProfile load(ServerPlayer player) {
        return load(player.getUUID());
    }

    private ResidentQuestProfile load(UUID id) {
        var profile = profiles.get(id);
        if (profile != null || unreadable.contains(id)) return profile;
        try {
            profile = ResidentFiles.read(ResidentFiles.progress(server, id), ResidentQuestProfile.CODEC,
                            server.registryAccess().createSerializationContext(JsonOps.INSTANCE))
                    .orElse(ResidentQuestProfile.EMPTY);
            profiles.put(id, profile);
            return profile;
        } catch (IOException failure) {
            unreadable.add(id);
            LOGGER.error("Could not load resident quest progress for {}", id, failure);
            return null;
        }
    }

    private static boolean capacityPermits(ResidentQuest quest) {
        try { quest.validateRewardCapacity(); return true; }
        catch (IllegalArgumentException invalid) { LOGGER.error("Invalid resident reward capacity: {}", invalid.getMessage()); return false; }
    }

    boolean canAccept(ServerPlayer player, Identifier questId, ResidentQuest quest) {
        var profile = load(player);
        return profile != null && capacityPermits(quest) && profile.pending().isEmpty() && profile.active().size() < MAX_ACTIVE && !profile.active().containsKey(questId)
                && (quest.repeatable() || !profile.completed().containsKey(questId))
                && permits(profile, questId, quest) && quest.flow().flatMap(ResidentQuestFlow::exclusive).map(group ->
                profile.active().keySet().stream().noneMatch(id -> group.equals(ResidentDefinition.allQuests().get(id) == null ? null :
                        ResidentDefinition.allQuests().get(id).flow().flatMap(ResidentQuestFlow::exclusive).orElse(null)))
                && profile.completed().keySet().stream().noneMatch(id -> !id.equals(questId) && group.equals(ResidentDefinition.allQuests().get(id) == null ? null :
                        ResidentDefinition.allQuests().get(id).flow().flatMap(ResidentQuestFlow::exclusive).orElse(null)))).orElse(true)
                && quest.acceptWhen().map(rule -> rule.test(Context.read(player, profile, Map.of()))).orElse(true);
    }

    boolean accept(ServerPlayer player, Identifier questId, ResidentQuest quest) {
        boolean accepted = canAccept(player, questId, quest)
                && save(player.getUUID(), load(player).withActive(questId, Map.of())
                .journal(load(player).journal().attempt(questId, ResidentQuestJournal.Attempt.start(quest, server.overworld().getGameTime()))));
        if (accepted) JourneyGoal.ACCEPT_QUEST.grant(player);
        return accepted;
    }

    boolean abandon(ServerPlayer player, Identifier questId) {
        var profile = load(player);
        return profile != null && profile.pending().isEmpty() && profile.active().containsKey(questId)
                && save(player.getUUID(), profile.withActive(questId, null));
    }

    boolean choose(ServerPlayer player, Identifier questId, ResidentQuest quest, Identifier branch) {
        var profile = load(player);
        return profile != null && profile.pending().isEmpty() && profile.active().containsKey(questId)
                && !profile.choices().containsKey(questId) && quest.branches().containsKey(branch)
                && save(player.getUUID(), profile.choose(questId, branch));
    }

    private boolean permits(ResidentQuestProfile profile, Identifier questId, ResidentQuest quest) {
        long day = Context.read(server, profile, Map.of()).day();
        return quest.limits().stream().allMatch(limit -> limit.permits(profile.completed().get(questId), day));
    }

    boolean ready(ServerPlayer player, Identifier questId, ResidentQuest quest) {
        var profile = load(player);
        if (profile == null || profile.pending().isPresent() || profile.journal().notice().isPresent() || !permits(profile, questId, quest)) return false;
        var counts = profile.active().get(questId);
        if (counts == null) return false;
        var context = Context.read(player, profile, counts);
        var attempt = profile.journal().attempts().get(questId);
        if (attempt != null && (!attempt.failure().isEmpty() || !quest.compatible(attempt))) return false;
        return (quest.branches().isEmpty() || profile.choices().containsKey(questId)) && (quest.flow().isEmpty() ? quest.objectives().test(context) : attempt != null && attempt.ready())
                && quest.turnInWhen().map(rule -> rule.test(context)).orElse(true)
                && quest.costs().stream().allMatch(cost -> materials(player, cost) >= cost.amount());
    }

    boolean complete(ServerPlayer player, Identifier questId, ResidentQuest quest) {
        return complete(player, questId, quest, null);
    }

    boolean complete(ServerPlayer player, Identifier questId, ResidentQuest quest, UUID merchant) {
        player.closeContainer();
        if (!ready(player, questId, quest)) return false;
        var profile = load(player);
        return settle(player, questId, quest, profile, merchant);
    }

    boolean purchase(ServerPlayer player, SettlementRequest request, ResidentQuest quest) {
        player.closeContainer();
        if (!request.sale() || !canAccept(player, request.id(), quest)
                || quest.costs().stream().anyMatch(cost -> materials(player, cost) < cost.amount())) return false;
        // A shop only supports an immediate exchange. Do not bypass custom objectives or stages.
        var profile = load(player).withActive(request.id(), Map.of());
        var context = Context.read(player, profile, Map.of());
        if (!quest.branches().isEmpty() || quest.flow().isPresent() || profile.journal().notice().isPresent()
                || !quest.objectives().test(context) || !quest.turnInWhen().map(rule -> rule.test(context)).orElse(true)) return false;
        return settle(player, request.id(), quest, profile, null);
    }

    private boolean settle(ServerPlayer player, Identifier questId, ResidentQuest quest, ResidentQuestProfile profile, UUID merchant) {
        var context = Context.read(server, profile, profile.active().get(questId));
        var stamp = ResidentQuestProfile.Stamp.next(profile.completed().get(questId), context.day(), context.tick(),
                profile.choices().get(questId));
        try {
            var receipt = ((ResidentQuestReceipt) player).reverieDreams$questReceipt();
            if (!ResidentQuestSettlement.savePlayer(player, receipt)) return false;
            var rewards = new ArrayList<>(quest.rewards());
            quest.flow().ifPresent(flow -> flow.bonuses().stream().filter(bonus -> bonus.objectives().test(Context.read(player, profile, profile.active().get(questId))))
                    .forEach(bonus -> rewards.addAll(bonus.rewards())));
            var settlement = ResidentQuestSettlement.plan(player, questId, quest.withRewards(rewards), stamp);
            if (merchant != null) settlement = settlement.atMerchant(merchant);
            if (!save(player.getUUID(), profile.prepare(settlement))) return false;
            return recover(player);
        } catch (IOException | RuntimeException failure) {
            LOGGER.error("Could not prepare quest settlement for {}", player.getUUID(), failure);
            return false;
        }
    }

    static int materials(ServerPlayer player, ResidentQuest.Reward cost) {
        var item = BuiltInRegistries.ITEM.getValue(cost.item());
        int total = 0;
        for (int slot = 0; slot < 36; slot++) {
            var stack = player.getInventory().getItem(slot);
            if (stack.is(item)) total += stack.getCount();
        }
        return total;
    }

    boolean recover(ServerPlayer player) {
        var profile = load(player);
        if (profile == null) return false;
        if (profile.pending().isEmpty()) return drainNotice(player, profile);
        var settlement = profile.pending().get();
        try {
            if (!settlement.deliver(player)) return suspend(player);
            profile = load(player);
            var completed = profile.complete(settlement.quest(), settlement.stamp(), profile.trialCleared());
            completed = SettlementLife.reward(completed, settlement.quest());
            completed = ResidentBonds.settled(completed, settlement);
            completed = advance(completed, Context.read(player, completed, Map.of()), ResidentQuest.Event.OBTAIN, count ->
                    settlement.gains().stream().filter(gain -> count.matches(BuiltInRegistries.ITEM.getValue(gain.item()).builtInRegistryHolder()))
                            .mapToInt(ResidentQuest.Reward::amount).sum(), null);
            completed = completed.journal(completed.journal().notice(Optional.of(new ResidentQuestNotice(settlement.id(),
                    Context.read(server, completed, Map.of()).day(), settlement.gains(), ResidentQuestCheck.Snapshot.capture(player)))));
            boolean stocked = SettlementLife.restock(server, settlement);
            if (!save(player.getUUID(), completed)) return suspend(player);
            JourneyHistory.quests(player, completed);
            SettlementLife.finished(player, settlement, stocked);
            ResidentPrototype.resetInventoryObservation(player);
            var level = server.getLevel(settlement.origin().dimension());
            if (level != null) for (var drop : settlement.drops()) {
                if (ResidentQuestSettlement.findDrop(level, ChunkPos.containing(settlement.origin().pos()), drop.id())
                        instanceof ItemEntity entity) ResidentQuestSettlement.release(entity);
            }
            return drainNotice(player, completed);
        } catch (IOException | RuntimeException failure) {
            LOGGER.error("Could not recover quest settlement for {}", player.getUUID(), failure);
            return suspend(player);
        }
    }

    private boolean drainNotice(ServerPlayer player, ResidentQuestProfile profile) {
        var notice = profile.journal().notice();
        if (notice.isEmpty()) return true;
        var runtime = ResidentPrototype.get(server);
        if (!runtime.sharedTasks().rewardNotice(player.getUUID(), notice.get())) return false;
        if (!save(player.getUUID(), profile.journal(profile.journal().notice(Optional.empty())))) return false;
        runtime.sharedTasks().acknowledgeNotice(notice.get().id());
        return true;
    }
    boolean hasNotice(UUID player, UUID id) {
        var profile = load(player);
        boolean present = profile == null || profile.journal().receipts().contains(id) || profile.journal().notice().filter(notice -> notice.id().equals(id)).isPresent();
        if (profile != null && server.getPlayerList().getPlayer(player) == null && !dirty.contains(player)) profiles.remove(player);
        return present;
    }
    boolean grant(ServerPlayer player, Identifier claim, List<ResidentQuest.Reward> rewards) {
        var profile = load(player); if (profile == null) return false;
        if (profile.pending().isPresent()) return profile.pending().get().quest().equals(claim) && recover(player);
        if (profile.completed().containsKey(claim)) return true;
        if (!drainNotice(player, profile)) return false;
        profile = load(player);
        try {
            if (!ResidentQuestSettlement.savePlayer(player, ((ResidentQuestReceipt) player).reverieDreams$questReceipt())) return false;
            var quest = new ResidentQuest("共享奖励", false, Optional.empty(), new ResidentQuest.Group(ResidentQuest.Kind.ALL, List.of()), Optional.empty(),
                    rewards, List.of(), Map.of(), List.of());
            quest.validateRewardCapacity();
            var context = Context.read(server, profile, Map.of());
            var settlement = ResidentQuestSettlement.plan(player, claim, quest, new ResidentQuestProfile.Stamp(Optional.of(context.day()), Optional.of(context.tick())));
            return save(player.getUUID(), profile.prepare(settlement)) && recover(player);
        } catch (IOException | RuntimeException failure) { LOGGER.error("Could not grant shared task reward for {}", player.getUUID(), failure); return false; }
    }
    void forgetClaim(UUID player, Identifier claim) {
        var profile = load(player);
        if (profile != null && profile.pending().isEmpty() && profile.completed().containsKey(claim)) {
            var history = new HashMap<>(profile.completed()); history.remove(claim);
            save(player, new ResidentQuestProfile(profile.active(), history, profile.trialCleared(), profile.choices(), profile.pending(), profile.journal()));
        }
        if (server.getPlayerList().getPlayer(player) == null && !dirty.contains(player)) profiles.remove(player);
    }

    private static boolean suspend(ServerPlayer player) {
        player.connection.disconnect(Component.literal("任务结算暂时无法保存，请重新连接以恢复。"));
        return false;
    }

    boolean pendingReward(UUID player, UUID settlement) {
        var profile = load(player);
        boolean pending = profile == null || profile.pending().filter(value -> value.id().equals(settlement)).isPresent();
        if (profile != null && profile.pending().isEmpty() && !dirty.contains(player) && server.getPlayerList().getPlayer(player) == null) {
            profiles.remove(player);
        }
        return pending;
    }

    boolean clearTrial(ServerPlayer player) {
        var profile = load(player);
        return profile != null && profile.completed().containsKey(ResidentDefinition.PROTOTYPE)
                && (profile.trialCleared() || save(player.getUUID(), profile.clearTrial()));
    }

    boolean watches(ServerPlayer player, ResidentDefinition definition, ResidentQuest.Event event) {
        var profile = profiles.get(player.getUUID());
        if (profile == null || profile.active().isEmpty()) return false;
        for (var entry : profile.active().entrySet()) {
            var quest = ResidentDefinition.allQuests().get(entry.getKey());
            if (quest == null) continue;
            boolean[] watching = {false};
            quest.watch(profile, entry.getKey(), rule -> {
                if (rule instanceof ResidentQuest.Count count && (count.event() == event || count.counter().resetOn().contains(event))
                        && (entry.getValue().getOrDefault(count.id(), 0) < count.amount() || count.counter().continuous() || count.counter().resetOn().contains(event))) watching[0] = true;
            });
            if (watching[0]) return true;
        }
        return false;
    }

    boolean record(ServerPlayer player, ResidentDefinition definition, ResidentQuest.Event event, ToIntFunction<ResidentQuest.Count> amount) {
        return record(player, event, ResidentQuestCheck.Snapshot.capture(player), amount);
    }

    boolean record(ServerPlayer player, ResidentQuest.Event event, ResidentQuestCheck.Snapshot snapshot, ToIntFunction<ResidentQuest.Count> amount) {
        return record(player, event, snapshot, amount, null);
    }

    boolean record(ServerPlayer player, ResidentQuest.Event event, ResidentQuestCheck.Snapshot snapshot,
                   ToIntFunction<ResidentQuest.Count> amount, Identifier onlyQuest) {
        var profile = load(player);
        if (profile == null || profile.active().isEmpty() || profile.pending().isPresent()
                && event != ResidentQuest.Event.DEATH && event != ResidentQuest.Event.DISCONNECT) return false;
        var updated = advance(profile, Context.read(player, profile, Map.of()).at(snapshot), event, amount, onlyQuest);
        if (updated == profile) return false;
        profiles.put(player.getUUID(), updated);
        dirty.add(player.getUUID());
        return true;
    }

    boolean recordOffline(UUID player, ResidentQuest.Event event, ResidentQuestCheck.Snapshot snapshot, ToIntFunction<ResidentQuest.Count> amount) {
        var profile = load(player);
        if (profile == null || profile.pending().isPresent()) return false;
        var updated = advance(profile, Context.read(server, profile, Map.of()).at(snapshot), event, amount, null);
        if (updated != profile && !save(player, updated)) return false;
        if (server.getPlayerList().getPlayer(player) == null && !dirty.contains(player)) profiles.remove(player);
        return true;
    }

    private static ResidentQuestProfile advance(ResidentQuestProfile profile, Context context,
                                                ResidentQuest.Event event, ToIntFunction<ResidentQuest.Count> amount, Identifier onlyQuest) {
        return advance(profile, context, event, amount, onlyQuest, ResidentDefinition.allQuests());
    }
    static ResidentQuestProfile advance(ResidentQuestProfile profile, Context context, ResidentQuest.Event event,
                                       ToIntFunction<ResidentQuest.Count> amount, Identifier onlyQuest, Map<Identifier, ResidentQuest> definitions) {
        var updated = profile;
        for (var entry : profile.active().entrySet()) {
            if (onlyQuest != null && !onlyQuest.equals(entry.getKey())) continue;
            var quest = definitions.get(entry.getKey());
            if (quest == null) continue;
            var attempt = profile.journal().attempts().get(entry.getKey());
            if (attempt == null && quest.flow().isPresent()) continue;
            if (attempt == null) attempt = ResidentQuestJournal.Attempt.start(quest, context.tick());
            if (!quest.compatible(attempt) || !attempt.failure().isEmpty()) continue;
            var counts = new HashMap<>(entry.getValue());
            var states = new HashMap<>(attempt.counters());
            quest.watch(profile, entry.getKey(), rule -> {
                if (!(rule instanceof ResidentQuest.Count count) || (count.event() != event && !count.counter().resetOn().contains(event))) return;
                int increment = count.event() == event ? amount.applyAsInt(count) : 0;
                boolean matches = increment > 0 && count.where().map(where -> where.test(context.withCounts(entry.getValue()))).orElse(true);
                var state = states.getOrDefault(count.id(), ResidentQuestCounter.State.EMPTY);
                var snapshot = context.snapshot();
                var key = snapshot == null ? null : snapshot.attributes().get(count.counter().key());
                if (key == null && count.counter().key().equals(ResidentQuestCounter.TARGET) && !count.tag()
                        && !count.target().equals(ResidentQuestCounter.ANY)) key = count.target().toString();
                var metric = snapshot == null ? null : snapshot.metrics().get(count.counter().key());
                var result = count.counter().update(state, counts.getOrDefault(count.id(), 0), count.amount(), event,
                        context.tick(), increment, matches, key, metric);
                if (result.count() == 0) counts.remove(count.id()); else counts.put(count.id(), result.count());
                if (result.state().equals(ResidentQuestCounter.State.EMPTY)) states.remove(count.id()); else states.put(count.id(), result.state());
            });
            var next = profile.withActive(entry.getKey(), counts).journal(profile.journal().attempt(entry.getKey(), attempt.counters(states)));
            next = stage(next, entry.getKey(), quest, context.forProfile(next, counts));
            if (!next.active().get(entry.getKey()).equals(entry.getValue()) || !next.journal().attempts().get(entry.getKey()).equals(profile.journal().attempts().get(entry.getKey()))) {
                updated = updated.withActive(entry.getKey(), next.active().get(entry.getKey()))
                        .journal(updated.journal().attempt(entry.getKey(), next.journal().attempts().get(entry.getKey())));
            }
        }
        return updated;
    }

    static ResidentQuestProfile stage(ResidentQuestProfile profile, Identifier id, ResidentQuest quest, Context context) {
        var attempt = profile.journal().attempts().get(id);
        if (quest.flow().isEmpty() || !quest.compatible(attempt) || attempt.ready() || !attempt.failure().isEmpty()) return profile;
        var flow = quest.flow().get(); var stage = flow.stage(attempt.stage());
        if (stage.timeout() > 0 && context.tick() - attempt.stageStarted() >= stage.timeout())
            return profile.journal(profile.journal().attempt(id, attempt.fail("timeout")));
        if (stage.failWhen().map(condition -> condition.test(context)).orElse(false))
            return profile.journal(profile.journal().attempt(id, attempt.fail("condition")));
        if (!stage.objectives().test(context)) return profile;
        int index = flow.stages().indexOf(stage);
        if (index + 1 == flow.stages().size()) return profile.journal(profile.journal().attempt(id, attempt.stage(stage.id(), context.tick(), true)));
        var counts = new HashMap<>(profile.active().get(id)); var states = new HashMap<>(attempt.counters());
        stage.objectives().visit(node -> { if (node instanceof ResidentQuest.Count count) { counts.remove(count.id()); states.remove(count.id()); } });
        return profile.withActive(id, counts).journal(profile.journal().attempt(id, attempt.counters(states).stage(flow.stages().get(index + 1).id(), context.tick(), false)));
    }

    void refresh(ServerPlayer player) {
        var profile = load(player); if (profile == null || profile.pending().isPresent()) return;
        var changed = profile;
        for (var id : profile.active().keySet()) {
            var quest = ResidentDefinition.allQuests().get(id); if (quest == null) continue;
            changed = stage(changed, id, quest, Context.read(player, changed, changed.active().get(id)));
        }
        if (!changed.equals(profile)) { profiles.put(player.getUUID(), changed); dirty.add(player.getUUID()); }
    }
    boolean retry(ServerPlayer player, Identifier id, ResidentQuest quest) {
        var profile = load(player); if (profile == null || profile.pending().isPresent()) return false;
        var attempt = profile.journal().attempts().get(id);
        if (attempt == null || attempt.failure().isEmpty() || !quest.compatible(attempt) || !quest.flow().map(ResidentQuestFlow::retry).orElse(false)) return false;
        return save(player.getUUID(), profile.withActive(id, null).withActive(id, Map.of())
                .journal(profile.journal().attempt(id, ResidentQuestJournal.Attempt.start(quest, server.overworld().getGameTime()))));
    }
    boolean gift(ServerPlayer player, Identifier standing, Identifier lastGift, long day, int value) {
        var profile = load(player);
        if (profile == null || profile.pending().isPresent() || value <= 0) return false;
        var journal = profile.journal();
        try {
            if (Long.parseLong(journal.facts().getOrDefault(lastGift, Long.toString(Long.MIN_VALUE))) >= day) return false;
            int score = Math.clamp(Integer.parseInt(journal.facts().getOrDefault(standing, "0")), -25, 25);
            if (score == 25) return false;
            var next = journal.fact(lastGift, Long.toString(day))
                    .fact(standing, Integer.toString(Math.min(25, score + value)));
            return next.facts().size() <= 4096 && save(player.getUUID(), profile.journal(next));
        } catch (NumberFormatException invalid) {
            return false;
        }
    }

    boolean fact(ServerPlayer player, Identifier id, String value) {
        var profile = load(player); if (profile == null || profile.pending().isPresent() || value.length() > 160) return false;
        var journal = profile.journal().fact(id, value);
        if (journal.facts().size() > 4096) return false;
        return journal.equals(profile.journal()) || save(player.getUUID(), profile.journal(journal));
    }

    boolean recordOnce(UUID player, UUID receipt, ResidentQuest.Event event, Identifier target, ResidentQuestCheck.Snapshot snapshot) {
        var profile = load(player); if (profile == null || profile.pending().isPresent()) return false;
        if (profile.journal().receipts().contains(receipt)) return true;
        if (profile.journal().receipts().size() >= 256) return false;
        var context = server.getPlayerList().getPlayer(player) == null ? Context.read(server, profile, Map.of())
                : Context.read(server.getPlayerList().getPlayer(player), profile, Map.of());
        var updated = advance(profile, context.at(snapshot), event, count -> count.matches(target) ? 1 : 0, null);
        boolean saved = save(player, updated.journal(updated.journal().receipt(receipt, true)));
        if (saved && server.getPlayerList().getPlayer(player) == null) profiles.remove(player);
        return saved;
    }
    void acknowledge(UUID player, UUID receipt) {
        acknowledge(player, Set.of(receipt));
    }
    void acknowledge(UUID player, Set<UUID> receipts) {
        var profile = load(player);
        if (profile != null) {
            var journal = profile.journal();
            for (var receipt : receipts) if (journal.receipts().contains(receipt)) journal = journal.receipt(receipt, false);
            if (journal != profile.journal()) save(player, profile.journal(journal));
        }
        if (server.getPlayerList().getPlayer(player) == null && !dirty.contains(player)) profiles.remove(player);
    }

    void disconnect(ServerPlayer player) {
        record(player, ResidentQuest.Event.DISCONNECT, ResidentQuestCheck.Snapshot.capture(player), ignored -> 0);
        UUID id = player.getUUID();
        unreadable.remove(id);
        if (!dirty.contains(id) || save(id, profiles.get(id))) profiles.remove(id);
    }

    boolean migrate(ServerPlayer player, Identifier id) {
        var profile = load(player); var quest = ResidentDefinition.allQuests().get(id);
        if (profile == null || quest == null || profile.pending().isPresent() || !profile.active().containsKey(id)) return false;
        return save(player.getUUID(), profile.withActive(id, null).withActive(id, Map.of())
                .journal(profile.journal().attempt(id, ResidentQuestJournal.Attempt.start(quest, server.overworld().getGameTime()))));
    }
    String explain(ServerPlayer player, Identifier id) {
        var profile = load(player); var quest = ResidentDefinition.allQuests().get(id);
        if (profile == null) return "档案无法读取，保留原数据。";
        if (quest == null) return "未知任务 " + id;
        var counts = profile.active().getOrDefault(id, Map.of()); var context = Context.read(player, profile, counts);
        var lines = new ArrayList<String>();
        lines.add(id + " · 接取 " + canAccept(player, id, quest) + " · 可交付 " + ready(player, id, quest));
        if (profile.pending().isPresent()) lines.add("存在待恢复结算");
        var attempt = profile.journal().attempts().get(id);
        if (attempt != null) lines.add("尝试 " + attempt.id() + " · 阶段 " + attempt.stage() + " · 版本兼容 " + quest.compatible(attempt) + " · 失败 " + attempt.failure());
        quest.acceptWhen().ifPresent(rule -> lines.add("接取条件 " + rule.truth(context)));
        quest.watch(profile, id, node -> {
            if (node instanceof ResidentQuest.Count count) lines.add(count.id() + " " + counts.getOrDefault(count.id(), 0) + "/" + count.amount());
            else if (!(node instanceof ResidentQuest.Group)) lines.add(node.kind() + " " + node.truth(context));
        });
        quest.costs().forEach(cost -> lines.add("材料 " + cost.item() + " " + materials(player, cost) + "/" + cost.amount()));
        quest.limits().forEach(limit -> lines.add("限额 " + limit.period() + " " + limit.permits(profile.completed().get(id), context.day())));
        return String.join("\n", lines);
    }
    int cachedProfiles() { return profiles.size(); }

    void flush() {
        for (UUID id : Set.copyOf(dirty)) {
            if (save(id, profiles.get(id)) && server.getPlayerList().getPlayer(id) == null) profiles.remove(id);
        }
    }

    private boolean save(UUID id, ResidentQuestProfile profile) {
        try {
            ResidentFiles.write(ResidentFiles.progress(server, id), ResidentQuestProfile.CODEC, profile,
                    server.registryAccess().createSerializationContext(JsonOps.INSTANCE));
            profiles.put(id, profile);
            dirty.remove(id);
            return true;
        } catch (IOException | RuntimeException failure) {
            LOGGER.error("Could not save resident quest progress for {}", id, failure);
            return false;
        }
    }

    void recordMeeting(ServerPlayer player, Identifier role) {
        var profile = load(player);
        var key = role.withPrefix("met/");
        if (profile == null || profile.pending().isPresent() || profile.journal().facts().containsKey(key)
                || profile.journal().facts().size() >= 4096) return;
        save(player.getUUID(), profile.journal(profile.journal().fact(key, "1")));
    }

    boolean changeBond(ServerPlayer player, ResourceKey<NPCRoleType> role, Function<ResidentBond, Optional<ResidentBond>> operation) {
        var profile = load(player);
        if (profile == null || profile.pending().isPresent()) return false;
        return operation.apply(profile.journal().bond(role))
                .filter(next -> !next.equals(profile.journal().bond(role)))
                .map(next -> save(player.getUUID(), profile.journal(profile.journal().bond(role, next)))).orElse(false);
    }

    boolean bondGift(ServerPlayer player, ResidentBonds.Profile character, ItemStack expected) {
        player.closeContainer();
        var profile = load(player);
        if (profile == null) return false;
        int value = ResidentBonds.giftValue(character, expected);
        long day = Context.read(server, profile, Map.of()).day();
        if (player.hasInfiniteMaterials() || profile.pending().isPresent() || value == 0
                || profile.journal().bond(character.role()).gift(day, value).isEmpty()
                || player.getMainHandItem().isEmpty()
                || !ItemStack.isSameItemSameComponents(expected, player.getMainHandItem())
                || !drainNotice(player, profile)) return false;
        profile = load(player);
        try {
            if (!ResidentQuestSettlement.savePlayer(player, ((ResidentQuestReceipt) player).reverieDreams$questReceipt())) return false;
            var quest = new ResidentQuest("relationship gift", true, Optional.empty(),
                    new ResidentQuest.Group(ResidentQuest.Kind.ALL, List.of()), Optional.empty(),
                    List.of(), List.of(), Map.of(), List.of());
            var stamp = ResidentQuestProfile.Stamp.next(profile.completed().get(character.giftQuest()), day,
                    server.overworld().getGameTime(), ResidentBonds.preference(value));
            var settlement = ResidentQuestSettlement.plan(player, character.giftQuest(), quest, stamp)
                    .consumingSlot(player.getInventory().getSelectedSlot(), expected);
            return save(player.getUUID(), profile.prepare(settlement)) && recover(player);
        } catch (IOException | RuntimeException failure) {
            LOGGER.error("Could not prepare relationship gift for {} / {}", player.getUUID(), character.role(), failure);
            return false;
        }
    }
}
