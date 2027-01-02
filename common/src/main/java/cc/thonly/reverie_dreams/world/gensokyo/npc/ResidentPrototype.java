package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.advancement.JourneyEvents;
import cc.thonly.reverie_dreams.data.danmaku.DanmakuCombat;
import cc.thonly.reverie_dreams.data.danmaku.SpellScore;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentDefinition.Progress;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentQuest.Event;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.architectury.event.EventResult;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ServerboundCustomClickActionPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;

import static cc.thonly.reverie_dreams.util.command.PermissionPredicates.isGameMasters;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentDefinition.PROTOTYPE;

public final class ResidentPrototype {
    public static final Identifier ACTION = ReverieDreams.id("npc_prototype/dialogue");
    private static ResidentPrototype current;
    private final MinecraftServer server;
    private final ResidentQuestBook quests;
    private final ResidentQuestInventory inventory;
    private final ResidentQuestEnvironment environment;
    private final ResidentDialogueSession stories;
    private final SettlementDialog settlements;
    private final ResidentBondDialog bonds;
    private final ResidentTaskActivity activities;
    private final ResidentSharedTasks shared;
    private final Map<UUID, Menu> menus = new HashMap<>();
    private final Map<UUID, BossMenu.Prompt> bossPrompts = new HashMap<>();
    private final ResidentArena arena;

    private enum Action {
        ACCEPT, TURN_IN, ABANDON, TRIAL, CHOOSE, RETRY
    }

    private record Choice(Action action, Identifier quest, String label, Identifier branch) {
        Choice(Action action, Identifier quest, String label) { this(action, quest, label, null); }
    }

    private record Menu(UUID token, ResidentEntity entity, Progress step, ResidentDefinition definition, int expires,
                        List<Choice> choices) {
    }

    private ResidentPrototype(MinecraftServer server) {
        this.server = server;
        quests = new ResidentQuestBook(server);
        shared = new ResidentSharedTasks(server, quests);
        inventory = new ResidentQuestInventory(quests, player -> shared.watches(player.getUUID(), Event.OBTAIN),
                (player, item, amount, snapshot) -> shared.record(player.getUUID(), Event.OBTAIN, snapshot, count -> count.matches(item) ? amount : 0));
        environment = new ResidentQuestEnvironment(quests, shared);
        stories = new ResidentDialogueSession(this, quests);
        settlements = new SettlementDialog(quests);
        bonds = new ResidentBondDialog(quests);
        activities = new ResidentTaskActivity(server, this);
        arena = new ResidentArena(server, this);
        arena.load();
    }

    public static ResidentPrototype get(MinecraftServer server) {
        if (current == null || current.server != server) current = new ResidentPrototype(server);
        return current;
    }

    public static void tick(MinecraftServer server) {
        ResidentPrototype runtime = get(server);
        runtime.arena.tick();
        runtime.activities.tick();
        runtime.shared.tick();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            runtime.quests.recover(player);
            runtime.inventory.reconcile(player);
        }
        if (server.getTickCount() % 100 == 0) runtime.quests.flush();
        if (server.getTickCount() % 5 == 0) runtime.settlements.tick(server);
        if (server.getTickCount() % 20 != 0) return;
        runtime.stories.expire(server.getTickCount());
        runtime.bonds.expire(server.getTickCount());
        runtime.menus.values().removeIf(menu -> menu.expires() < server.getTickCount());
        runtime.bossPrompts.values().removeIf(prompt -> prompt.expires() <= server.getTickCount());
        for (ServerLevel level : server.getAllLevels()) ResidentStation.ensureResident(level);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            runtime.quests.refresh(player);
            runtime.checkVisit(player);
            runtime.environment.tick(player);
        }
    }

    public static void stop(MinecraftServer server) {
        if (current == null || current.server != server) return;
        current.arena.stop();
        current.activities.stop();
        current.quests.flush();
        current.shared.flush();
        current = null;
    }

    public static void join(ServerPlayer player) {
        var runtime = get(player.level().getServer());
        runtime.quests.load(player);
        runtime.quests.recover(player);
        var profile = runtime.quests.load(player);
        if (profile != null) for (var receipt : Set.copyOf(profile.journal().receipts()))
            if (!runtime.arena.ownsReceipt(receipt) && !runtime.activities.ownsReceipt(receipt)) runtime.acknowledge(player.getUUID(), receipt);
        runtime.inventory.reconcile(player);
        JourneyHistory.restore(player, profile);
    }

    public static boolean pendingReward(MinecraftServer server, UUID player, UUID settlement) {
        return get(server).quests.pendingReward(player, settlement);
    }

    static void resetInventoryObservation(ServerPlayer player) {
        if (current != null) current.inventory.forget(player);
    }

    public static boolean lockedReward(ItemEntity entity) {
        return ResidentQuestSettlement.locked(entity);
    }

    public static void releaseReward(ItemEntity entity) {
        ResidentQuestSettlement.release(entity);
    }

    public static void disconnect(ServerPlayer player) {
        if (current == null || player == null || current.server != player.level().getServer()) return;
        current.inventory.reconcile(player);
        current.inventory.forget(player);
        current.environment.forget(player);
        current.arena.disconnect(player);
        current.activities.disconnect(player);
        current.stories.forget(player);
        current.settlements.forget(player);
        current.bonds.forget(player);
        current.shared.record(player.getUUID(), Event.DISCONNECT, ResidentQuestCheck.Snapshot.capture(player), ignored -> 0);
        current.shared.flush();
        current.quests.disconnect(player);
        current.menus.remove(player.getUUID());
        current.bossPrompts.remove(player.getUUID());
    }

    public static <T> T observeInventory(Player player, Supplier<T> operation) {
        if (current != null && player instanceof ServerPlayer serverPlayer && current.server == serverPlayer.level().getServer()) {
            return current.inventory.observe(serverPlayer, operation);
        }
        return operation.get();
    }

    public static void killed(ServerPlayer player, Entity victim) {
        if (current != null && current.server == player.level().getServer()
                && victim instanceof LivingEntity living && living != player && living.isDeadOrDying()) {
            SettlementOccasion.defended(player, living);
            current.record(player, Event.KILL, ResidentQuestCheck.Snapshot.capture(player).with(Map.of(ResidentQuestCounter.TARGET,
                    BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType()).toString()), Map.of()), count -> count.matches(victim.getType()) ? 1 : 0);
        }
    }

    void record(ServerPlayer player, Event event, ResidentQuestCheck.Snapshot snapshot,
                ToIntFunction<ResidentQuest.Count> amount) {
        quests.record(player, event, snapshot, amount);
        shared.record(player.getUUID(), event, snapshot, amount);
    }
    boolean recordOffline(UUID owner, Event event, ResidentQuestCheck.Snapshot snapshot,
                          ToIntFunction<ResidentQuest.Count> amount) {
        if (!quests.recordOffline(owner, event, snapshot, amount)) return false;
        shared.record(owner, event, snapshot, amount);
        shared.flush(); return true;
    }
    boolean recordOnce(UUID owner, UUID receipt, Event event, Identifier target, ResidentQuestCheck.Snapshot snapshot) { return quests.recordOnce(owner, receipt, event, target, snapshot) && shared.recordOnce(owner, receipt, event, target, snapshot); }
    void acknowledge(UUID owner, UUID receipt) { quests.acknowledge(owner, receipt); shared.acknowledgeNotice(receipt); }
    void acknowledge(UUID owner, Set<UUID> receipts) { quests.acknowledge(owner, receipts); shared.acknowledgeNotices(receipts); }
    public static void died(ServerPlayer player) { get(player.level().getServer()).record(player, Event.DEATH, ResidentQuestCheck.Snapshot.capture(player), ignored -> 0); }
    ResidentSharedTasks sharedTasks() { return shared; }
    /** Field notes only read the journal. Never open a menu or reserve a quest during a scan. */
    public static void readNotes(ServerPlayer player) {
        var runtime = get(player.level().getServer());
        var profile = runtime.quests.load(player);
        if (profile == null || profile.pending().isPresent()) return;
        var nearby = player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(12),
                mob -> mob.isAlive() && !mob.isInvisibleTo(player) && player.hasLineOfSight(mob));
        nearby.sort(Comparator.comparingDouble(mob -> player.distanceToSqr(mob)));
        Component face = null;
        Component request = null;
        for (var mob : nearby) {
            if (face == null && mob instanceof ResidentEntity npc && npc.isCharacter()
                    && !profile.journal().facts().containsKey(npc.roleId().withPrefix("met/"))) {
                var entry = ResidentCharacters.get(npc.roleId());
                if (entry != null && profile.journal().bond(entry.character()).points() == 0) {
                    face = Component.translatable("keepsake.reverie_dreams.face", npc.getName());
                }
            }
            if (request == null && runtime.settlements.hasOffer(player, mob, profile)) {
                request = Component.translatable("keepsake.reverie_dreams.job", mob.getName());
            }
            if (face != null && request != null) break;
        }
        if (face != null && request != null) player.sendOverlayMessage(face.copy().append("  ").append(request));
        else if (face != null || request != null) player.sendOverlayMessage(face == null ? request : face);
    }

    ResidentQuestBook questBook() { return quests; }
    ResidentTaskActivity taskActivities() { return activities; }
    ResidentQuestProfile questProfile(ServerPlayer player) { return quests.load(player); }
    ResidentBondDialog bondDialog() { return bonds; }

    private static boolean inArena(LivingEntity entity) {
        return current != null && ArenaProtection.isArena(entity.level()) && entity.level() instanceof ServerLevel level
                && current.server == level.getServer();
    }

    public static boolean preventTrialDeath(ServerPlayer player) {
        return inArena(player) && current.arena.preventDeath(player);
    }

    /** Per-connection acknowledgement for the cross-dimension transfer that opens a duel. */
    public interface ArenaConnection {
        void reverie_dreams$awaitArenaLoad();
        boolean reverie_dreams$arenaReady();
    }

    public static void recordCombatDamage(LivingEntity victim, DamageSource source, float health, float absorbed) {
        if (inArena(victim)) current.arena.damage(victim, source, health, absorbed);
    }

    public static SpellScore duelScore(ServerPlayer player) {
        return inArena(player) ? current.arena.duelScore(player) : null;
    }

    public static void recordCombatAction(ServerPlayer player, ChallengeStats.Action action) {
        if (inArena(player)) current.arena.action(player, action);
    }

    public static EventResult hurt(LivingEntity entity, DamageSource source, float amount) {
        if (ArenaProtection.isArena(entity.level())
                && entity.getType() == RDEntityTypes.NPC_PROTOTYPE_TARGET.get()
                && (current == null || !current.arena.canDamageTarget(source.getEntity(), entity)))
            return EventResult.interruptFalse();
        if (current != null && entity instanceof ServerPlayer player
                && current.server == player.level().getServer() && current.arena.blocksDamage(player, source)) {
            return EventResult.interruptFalse();
        }
        return EventResult.pass();
    }

    public static boolean talk(ServerPlayer player, Mob resident, Component greeting) {
        var runtime = get(player.level().getServer());
        if (!runtime.settlements.open(player, resident, greeting)) return false;
        JourneyEvents.talk(player, resident);
        runtime.stories.forget(player);
        runtime.menus.remove(player.getUUID());
        return true;
    }

    void prompt(ServerPlayer player, BossMenu.Prompt prompt) {
        bossPrompts.put(player.getUUID(), prompt);
        prompt.open(player);
    }

    public static void handle(ServerPlayer player, ServerboundCustomClickActionPacket packet) {
        if (player == null || !(packet.payload().orElse(null) instanceof CompoundTag tag)) return;
        ResidentPrototype runtime = get(player.level().getServer());
        if (tag.contains("boss_prompt")) {
            var prompt = runtime.bossPrompts.get(player.getUUID());
            if (prompt == null || !prompt.token().toString().equals(tag.getStringOr("boss_prompt", ""))) return;
            runtime.bossPrompts.remove(player.getUUID());
            prompt.choose(player, tag.getStringOr("action", ""));
            return;
        }
        if (tag.getBooleanOr("graph", false)) { runtime.stories.handle(player, tag); return; }
        if (tag.getBooleanOr("bond", false)) { runtime.bonds.handle(player, tag); return; }
        if (tag.getBooleanOr("settlement", false)) { runtime.settlements.handle(player, tag); return; }
        Menu menu = runtime.menus.get(player.getUUID());
        if (menu == null || !menu.token().toString().equals(tag.getStringOr("session", ""))) return;
        runtime.menus.remove(player.getUUID());
        int index = tag.getIntOr("choice", -1);
        if (index < 0 || index >= menu.choices().size() || menu.expires() < runtime.server.getTickCount()
                || menu.definition() != menu.entity().definition() || !canInteract(player, menu.entity())
                || runtime.progress(player) != menu.step()) return;
        if (runtime.apply(player, menu.definition(), menu.choices().get(index))) {
            if (player.level() == menu.entity().level()) runtime.open(player, menu.entity());
        } else {
            player.sendSystemMessage(Component.literal("当前无法完成该操作。"));
        }
    }

    void interact(ServerPlayer player, ResidentEntity entity) {
        ResidentDefinition definition = entity.definition();
        if (definition == null || !canInteract(player, entity)) return;
        settlements.forget(player);
        record(player, Event.INTERACT, ResidentQuestCheck.Snapshot.capture(player).with(Map.of(ResidentQuestCounter.TARGET, entity.roleId().toString()), Map.of()), count -> count.matches(entity.roleId()) ? 1 : 0);
        JourneyEvents.talk(player, entity);
        if (!stories.open(player, entity)) open(player, entity);
    }

    private void open(ServerPlayer player, ResidentEntity entity) {
        ResidentDefinition definition = entity.definition();
        if (definition == null || !canInteract(player, entity)) return;
        checkVisit(player);
        Progress step = progress(player);
        if (step == null) {
            player.sendSystemMessage(Component.literal("原型进度暂时无法读取。"));
            return;
        }
        var profile = quests.load(player);
        if (profile.pending().isPresent()) {
            player.sendSystemMessage(Component.literal("任务结算正在恢复，请稍后再试。"));
            return;
        }
        var dialogue = definition.dialogue().get(step);
        var choices = new ArrayList<Choice>();
        dialogue.action().ifPresent(label -> {
            var action = primaryAction(step);
            if (PROTOTYPE.equals(entity.roleId()) && action != null
                    && (action != Action.ACCEPT || definition.offered().contains(PROTOTYPE))
                    && (action != Action.TURN_IN || definition.accepted().contains(PROTOTYPE))
                    && (action != Action.ACCEPT || quests.canAccept(player, PROTOTYPE, ResidentDefinition.allQuests().get(PROTOTYPE)))) {
                var key = action == Action.TRIAL ? definition.trial().orElseThrow().challenge() : PROTOTYPE;
                choices.add(new Choice(action, key, label));
            }
        });
        if (definition.visibleQuests().contains(PROTOTYPE) && profile.active().containsKey(PROTOTYPE)) choices.add(new Choice(Action.ABANDON, PROTOTYPE, "放弃观测委托"));
        definition.visibleQuests().stream().sorted().forEach(id -> {
            ResidentQuest quest = ResidentDefinition.allQuests().get(id);
            boolean primary = PROTOTYPE.equals(entity.roleId()) && id.equals(PROTOTYPE) && (step == Progress.AVAILABLE || profile.active().containsKey(id));
            if (profile.active().containsKey(id)) {
                if (!profile.choices().containsKey(id)) quest.branches().entrySet().stream()
                        .sorted(Map.Entry.comparingByKey()).forEach(branch ->
                                choices.add(new Choice(Action.CHOOSE, id, branch.getValue(), branch.getKey())));
                if (primary) return;
                if (definition.accepted().contains(id) && quests.ready(player, id, quest)) choices.add(new Choice(Action.TURN_IN, id, "交付 " + quest.title()));
                var attempt = profile.journal().attempts().get(id);
                if (attempt != null && !attempt.failure().isEmpty() && quest.flow().map(ResidentQuestFlow::retry).orElse(false))
                    choices.add(new Choice(Action.RETRY, id, "重试 " + quest.title()));
                choices.add(new Choice(Action.ABANDON, id, "放弃 " + quest.title()));
            } else if (!primary && definition.offered().contains(id) && quests.canAccept(player, id, quest)) {
                choices.add(new Choice(Action.ACCEPT, id, "接取 " + quest.title()));
            }
        });
        if (!PROTOTYPE.equals(entity.roleId())) definition.trial().ifPresent(trial ->
                choices.add(new Choice(Action.TRIAL, trial.challenge(), "发起挑战")));
        if (!PROTOTYPE.equals(entity.roleId()) || profile.completed().containsKey(PROTOTYPE)) {
            for (var option : definition.challenges()) {
                choices.add(new Choice(Action.TRIAL, option.trial().challenge(), option.title()));
            }
        }
        Menu menu = new Menu(UUID.randomUUID(), entity, step, definition, server.getTickCount() + 600, List.copyOf(choices));
        menus.put(player.getUUID(), menu);
        var layout = new ResidentDialogLayout(Component.literal(definition.name()));
        layout.speech(Component.literal(dialogue.text()));
        if (profile.active().containsKey(PROTOTYPE)
                && quests.watches(player, definition, Event.VISIT)) {
            BlockPos point = ResidentStation.site(player.level(), entity.stationId()).offset(definition.visitOffset());
            layout.status(Component.literal("观察点 " + point.getX() + " " + point.getY() + " " + point.getZ()));
        }
        if (step == Progress.REWARDED || step == Progress.CLEARED) layout.status(Component.literal(definition.reward()));
        for (var entry : profile.active().entrySet().stream().sorted(Map.Entry.comparingByKey()).toList()) {
            if (!definition.visibleQuests().contains(entry.getKey())) continue;
            var quest = ResidentDefinition.allQuests().get(entry.getKey());
            if (quest == null) continue;
            var text = new ArrayList<String>();
            quest.watch(profile, entry.getKey(), rule -> {
                if (rule instanceof ResidentQuest.Count count) {
                    text.add(count.target() + " " + entry.getValue().getOrDefault(count.id(), 0) + "/" + count.amount());
                }
            });
            var attempt = profile.journal().attempts().get(entry.getKey());
            if (quest.flow().isPresent() && attempt != null) layout.status(Component.literal("阶段 " + attempt.stage() + (attempt.failure().isEmpty() ? "" : " · 失败: " + attempt.failure())));
            if (!text.isEmpty()) layout.status(Component.literal(quest.title() + " " + String.join(" · ", text)));
            if (!quest.costs().isEmpty()) layout.status(Component.literal("交付材料 " + quest.costs().stream()
                    .map(cost -> cost.item() + " × " + cost.amount()).collect(Collectors.joining("、"))));
            var selected = profile.choices().get(entry.getKey());
            if (selected != null) layout.status(Component.literal("已选择 " + quest.branches().getOrDefault(selected, selected.toString())));
        }
        for (int index = 0; index < menu.choices().size(); index++) {
            var payload = new CompoundTag();
            payload.putString("session", menu.token().toString());
            payload.putInt("choice", index);
            var choice = menu.choices().get(index);
            if (choice.action() == Action.CHOOSE || choice.label().length() > 14) layout.singleColumn();
            layout.choice(Component.literal(choice.label()), payload);
        }
        layout.open(player);
    }

    static boolean canInteract(ServerPlayer player, ResidentEntity entity) {
        return player.level() == entity.level() && !player.isSpectator() && player.isAlive() && entity.isAlive()
                && player.isWithinEntityInteractionRange(entity, 0.0)
                && entity.stationId() != null && player.level().getEntity(ResidentStation.instanceId(player.level(), entity.stationId())) == entity
                && ResidentStation.site(player.level(), entity.stationId()) != null;
    }

    boolean applyChoice(ServerPlayer player, Progress step) {
        ResidentDefinition definition = ResidentDefinition.prototype();
        if (definition == null || progress(player) != step) return false;
        var action = primaryAction(step);
        var key = action == Action.TRIAL ? definition.trial().map(ResidentDefinition.Trial::challenge).orElse(PROTOTYPE) : PROTOTYPE;
        return action != null && apply(player, definition, new Choice(action, key, ""));
    }

    private static Action primaryAction(Progress step) {
        return switch (step) {
            case AVAILABLE -> Action.ACCEPT;
            case READY -> Action.TURN_IN;
            case REWARDED, CLEARED -> Action.TRIAL;
            case ACTIVE -> null;
        };
    }

    private boolean apply(ServerPlayer player, ResidentDefinition definition, Choice choice) {
        if (choice.action() == Action.TRIAL) return definition.trialFor(choice.quest()).filter(trial ->
                (definition != ResidentDefinition.prototype() || quests.load(player).completed().containsKey(PROTOTYPE))
                        && arena.start(player, trial)).isPresent();
        var quest = ResidentDefinition.allQuests().get(choice.quest());
        if (quest == null) return false;
        inventory.reconcile(player);
        boolean changed = switch (choice.action()) {
            case ACCEPT -> definition.offered().contains(choice.quest()) && quests.accept(player, choice.quest(), quest);
            case TURN_IN -> definition.accepted().contains(choice.quest()) && quests.complete(player, choice.quest(), quest);
            case ABANDON -> definition.visibleQuests().contains(choice.quest()) && quests.abandon(player, choice.quest());
            case RETRY -> definition.visibleQuests().contains(choice.quest()) && quests.retry(player, choice.quest(), quest);
            case CHOOSE -> definition.visibleQuests().contains(choice.quest()) && quests.choose(player, choice.quest(), quest, choice.branch());
            case TRIAL -> throw new IllegalStateException("Challenge handled before quest lookup");
        };
        if (changed && (choice.action() == Action.ACCEPT || choice.action() == Action.ABANDON || choice.action() == Action.RETRY)) resetAttempt(player, choice.quest());
        inventory.reconcile(player);
        return changed;
    }

    boolean storyAction(ServerPlayer player, ResidentDefinition definition, ResidentDialogue.Action action) {
        if (action.operation() == ResidentDialogue.Operation.TEAM_START) return shared.startTeam(player);
        if (action.operation() == ResidentDialogue.Operation.TEAM_LEAVE) return shared.leaveTeam(player);
        if (action.operation() == ResidentDialogue.Operation.TEAM_CREATE || action.operation() == ResidentDialogue.Operation.WORLD_JOIN) {
            var sharedDefinition = definition.shared().get(action.target()); if (sharedDefinition == null) return false;
            var id = action.operation() == ResidentDialogue.Operation.TEAM_CREATE ? shared.createTeam(player, action.target(), sharedDefinition) : shared.joinWorld(player, action.target(), sharedDefinition);
            if (id == null) return false;
            player.sendSystemMessage(Component.literal("活动场次 " + id + (action.operation() == ResidentDialogue.Operation.TEAM_CREATE ? " · 同伴加入：/touhou resident team join " + id + " · 队长开始：/touhou resident team start" : " · 达标后领取：/touhou resident claim " + id)));
            return true;
        }
        if (action.operation() == ResidentDialogue.Operation.SHARED_CLAIM) {
            var team = shared.team(player.getUUID());
            if (team != null && team.activity().equals(action.target())) return shared.claim(player, team.id());
            var task = definition.shared().get(action.target()); if (task == null || task.scope() != ResidentSharedTask.Scope.WORLD) return false;
            var id = shared.joinWorld(player, action.target(), task); return id != null && shared.claim(player, id);
        }
        if (action.operation() == ResidentDialogue.Operation.FACT) return quests.fact(player, action.target(), action.value());
        if (action.operation() == ResidentDialogue.Operation.ACTIVITY) return definition.activities().containsKey(action.target()) && activities.start(player, action.target(), definition.activities().get(action.target()));
        if (action.operation() == ResidentDialogue.Operation.CHALLENGE) return apply(player, definition, new Choice(Action.TRIAL, action.target(), ""));
        var branch = Identifier.tryParse(action.value());
        if (action.operation() == ResidentDialogue.Operation.CHOOSE && branch == null) return false;
        return apply(player, definition, new Choice(switch (action.operation()) {
            case ACCEPT -> Action.ACCEPT; case TURN_IN -> Action.TURN_IN; case ABANDON -> Action.ABANDON;
            case CHOOSE -> Action.CHOOSE; case RETRY -> Action.RETRY; default -> throw new IllegalArgumentException("unsupported story action");
        }, action.target(), "", branch));
    }
    public static boolean ownsActivityActor(MinecraftServer server, UUID id) { return current == null || current.server != server || current.activities.ownsActor(id); }
    public static void activitySignal(ServerPlayer player, BlockPos position) { get(player.level().getServer()).activities.signal(player, position); }

    void checkVisit(ServerPlayer player) {
        environment.visit(player);
    }
    void resetAttempt(ServerPlayer player, Identifier quest) { environment.reset(player, quest); }

    boolean completeTrial(ServerPlayer player) {
        return quests.clearTrial(player);
    }

    Progress progress(ServerPlayer player) {
        var profile = quests.load(player);
        if (profile == null) return null;
        if (profile.active().containsKey(PROTOTYPE)) {
            var definition = ResidentDefinition.prototype();
            return definition != null && quests.ready(player, PROTOTYPE, ResidentDefinition.allQuests().get(PROTOTYPE))
                    ? Progress.READY : Progress.ACTIVE;
        }
        if (profile.completed().containsKey(PROTOTYPE)) return profile.trialCleared() ? Progress.CLEARED : Progress.REWARDED;
        return Progress.AVAILABLE;
    }

    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("npc").requires(isGameMasters()).then(ResidentQuestCommands.authorCommand())
                .then(Commands.literal("place").requires(isGameMasters()).executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    if (!GensokyoWorlds.isGensokyo(player.level())
                            || !ResidentStation.place(player.level(), player.blockPosition())) {
                        context.getSource().sendFailure(Component.literal("须在幻想乡的安全站位放置，且观察点可站立。每个世界限一个原型站点。"));
                        return 0;
                    }
                    context.getSource().sendSuccess(() -> Component.literal("已设置原型接待员站点。"), false);
                    return 1;
                }))
                .then(Commands.literal("remove").requires(isGameMasters()).executes(context ->
                        ResidentStation.remove(context.getSource().getLevel()) ? 1 : 0)
                        .then(Commands.argument("site", IdentifierArgument.id()).executes(context ->
                                ResidentStation.remove(context.getSource().getLevel(),
                                        IdentifierArgument.getId(context, "site")) ? 1 : 0)))
                .then(Commands.literal("station").then(Commands.argument("site", IdentifierArgument.id())
                        .then(Commands.argument("role", IdentifierArgument.id()).executes(context -> {
                            var player = context.getSource().getPlayerOrException();
                            return ResidentStation.place(player.level(), IdentifierArgument.getId(context, "site"),
                                    IdentifierArgument.getId(context, "role"), player.blockPosition()) ? 1 : 0;
                        }))));
    }

    public static boolean transferring(ServerPlayer player) {
        return current != null && current.arena.transferring(player);
    }

    public static boolean acceptsBullet(Projectile projectile) {
        return current != null && current.arena.acceptsBullet(projectile.getOwner(), projectile.position());
    }

    static boolean previewAllowed(CommandSourceStack source) {
        return isGameMasters().test(source) || source.getEntity() instanceof ServerPlayer player
                && ResidentDefinition.arenas().values().stream().anyMatch(map -> map.canPreview(player.getUUID(), false));
    }

    ResidentArena arena() { return arena; }

    public static LiteralArgumentBuilder<CommandSourceStack> challengeCommand() {
        return Commands.literal("challenge")
                .then(BossCommands.versus())
                .then(BossCommands.balance())
                .then(BossCommands.stage())
                .then(BossCommands.book())
                .then(Commands.literal("stats")
                        .then(Commands.literal("summary").executes(context ->
                                ChallengeHistory.overview(context.getSource().getPlayerOrException()) ? 1 : 0))
                        .executes(context -> get(context.getSource().getServer()).arena
                                .showStats(context.getSource().getPlayerOrException(), 0) ? 1 : 0)
                        .then(Commands.argument("recent", IntegerArgumentType.integer(1, ChallengeHistory.LIMIT))
                                .executes(context -> get(context.getSource().getServer()).arena.showStats(
                                        context.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(context, "recent")) ? 1 : 0)))
                .then(Commands.literal("status").requires(isGameMasters()).executes(context -> {
                    var source = context.getSource();
                    var pool = get(source.getServer()).arena;
                    source.sendSuccess(() -> Component.literal("场位 " + pool.occupied() + "/" + ArenaPool.SIZE
                            + "，场地定义 " + ResidentDefinition.arenas().size()), false);
                    return 1;
                }))
                .then(Commands.literal("preview").requires(ResidentPrototype::previewAllowed)
                        .then(Commands.argument("arena", IdentifierArgument.id()).suggests((context, builder) -> {
                            var source = context.getSource();
                            var player = source.getPlayerOrException();
                            var admin = isGameMasters().test(source);
                            return SharedSuggestionProvider.suggestResource(
                                    ResidentDefinition.arenas().entrySet().stream()
                                            .filter(e -> e.getValue().canPreview(player.getUUID(), admin))
                                            .map(Map.Entry::getKey), builder);
                        }).executes(context -> {
                            var source = context.getSource();
                            return get(source.getServer()).arena.preview(source.getPlayerOrException(),
                                    IdentifierArgument.getId(context, "arena"), isGameMasters().test(source)) ? 1 : 0;
                        })))
                .then(Commands.literal("boss")
                        .executes(context -> challengeBoss(context.getSource().getPlayerOrException(), null))
                        .then(Commands.literal("list")
                                .executes(context -> BossRoster.list(context.getSource().getPlayerOrException(), 1))
                                .then(Commands.argument("page", IntegerArgumentType.integer(1))
                                        .executes(context -> BossRoster.list(context.getSource().getPlayerOrException(),
                                                IntegerArgumentType.getInteger(context, "page")))))
                        .then(Commands.argument("character", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider
                                        .suggest(BossRoster.entries().keySet(), builder))
                                .executes(context -> challengeBoss(context.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(context, "character")))
                                .then(BossCommands.difficulty())))
                .then(Commands.literal("leave").executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    return get(player.level().getServer()).arena.leave(player) ? 1 : 0;
                }));
    }

    private static int challengeBoss(ServerPlayer player, String id) {
        var entry = id == null ? null : BossRoster.entries().get(id);
        if (id != null && entry == null) {
            player.sendSystemMessage(ChallengeText.message("book.unknown")
                    .append(ChallengeText.command(ChallengeText.message("book.list"), "boss list")));
            return 0;
        }
        if (entry == null && !DanmakuCombat.armed(player)) {
            player.sendSystemMessage(ChallengeText.message("arena.arm"));
            return 0;
        }
        var arena = get(player.level().getServer()).arena;
        return (entry == null ? arena.start(player, SpellChallenge.TRIAL) : arena.startDuel(player, entry)) ? 1 : 0;
    }
}
