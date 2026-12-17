package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.entity.misc.BaseDanmakuEntity;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentDefinition.Progress;
import com.mojang.authlib.GameProfile;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ServerboundCustomClickActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.server.dialog.action.StaticAction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.players.NameAndId;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Predicate;
import java.util.stream.Stream;

public final class ResidentPrototypeGameTest {
    private static final Identifier COLLECTION = Identifier.parse("reverie_dreams:test_collection");
    private static final Identifier KEEP_COUNT = Identifier.parse("reverie_dreams:test_keep_count");
    private static final Identifier APPLES = Identifier.parse("reverie_dreams:test_apples");
    private static final Identifier ZOMBIE = Identifier.parse("reverie_dreams:test_zombie");
    private static final Identifier TALK = Identifier.parse("reverie_dreams:test_talk");

    @GameTest(padding = 16)
    public void visitAttemptsResetWithoutRecountingOtherTasks(GameTestHelper test) {
        var world = test.getLevel(); var original = world.getServer().getResourceManager(); var actor = connect(world, profile("VisitIsolation"));
        var runtime = ResidentPrototype.get(world.getServer()); var book = runtime.questBook();
        var site = Identifier.parse("reverie_dreams:visit_isolation_site"); var a = Identifier.parse("reverie_dreams:visit_a"); var b = Identifier.parse("reverie_dreams:visit_b");
        var goal = Identifier.parse("reverie_dreams:visit_isolation_goal"); var origin = test.absolutePos(new BlockPos(2, 5, 2)); buildFloor(world, origin);
        var quest = new ResidentQuest("到访隔离", false, Optional.empty(), new ResidentQuest.Count(goal, ResidentQuest.Event.VISIT, site, false, 3), Optional.empty(), List.of(), List.of(), Map.of(), List.of());
        try {
            installQuests(original, Map.of(a, quest, b, quest));
            test.assertTrue(ResidentStation.place(world, site, ResidentDefinition.PROTOTYPE, origin) && book.accept(actor, a, quest) && book.accept(actor, b, quest), "two tasks watch the same station independently");
            actor.snapTo(origin.offset(ResidentDefinition.prototype().visitOffset()).getCenter()); runtime.checkVisit(actor); runtime.checkVisit(actor);
            test.assertTrue(book.load(actor).active().get(a).getOrDefault(goal, 0) == 1 && book.load(actor).active().get(b).getOrDefault(goal, 0) == 1, "standing inside counts each goal once");
            test.assertTrue(runtime.storyAction(actor, ResidentDefinition.prototype(), new ResidentDialogue.Action(ResidentDialogue.Operation.ABANDON, a, ""))
                    && runtime.storyAction(actor, ResidentDefinition.prototype(), new ResidentDialogue.Action(ResidentDialogue.Operation.ACCEPT, a, "")), "abandon and reaccept create an independent attempt");
            runtime.checkVisit(actor);
            test.assertTrue(book.load(actor).active().get(a).getOrDefault(goal, 0) == 1 && book.load(actor).active().get(b).getOrDefault(goal, 0) == 1,
                    "resetting one visit attempt does not give the other task another entry");
            var c = Identifier.parse("reverie_dreams:visit_retry");
            var failedFlow = new ResidentQuestFlow(1, List.of(new ResidentQuestFlow.Stage(c, "重试到访", quest.objectives(),
                    Optional.of(new ResidentQuestCheck(ResidentQuestCheck.Probe.HEALTH, Optional.empty(), Optional.empty(), Optional.empty(), "", 0, 100)), 0)), List.of(), true, Optional.empty());
            var retryQuest = new ResidentQuest("合作到访重试", false, Optional.empty(), new ResidentQuest.Group(ResidentQuest.Kind.ALL, List.of()), Optional.empty(), List.of(), List.of(), Map.of(), List.of(), Optional.of(failedFlow));
            installQuests(original, Map.of(a, quest, b, quest, c, retryQuest));
            var team = runtime.sharedTasks().createTeam(actor, c, new ResidentSharedTask(ResidentSharedTask.Scope.TEAM, c, 0, 1));
            test.assertTrue(team != null && runtime.sharedTasks().startTeam(actor), "shared visit scope starts independently"); runtime.checkVisit(actor);
            test.assertTrue(runtime.sharedTasks().round(team).progress().active().get(c).getOrDefault(goal, 0) == 1
                    && book.load(actor).active().get(b).getOrDefault(goal, 0) == 1, "shared and personal visit samplers do not borrow each other's entry state");
            test.assertTrue(runtime.sharedTasks().retryTeam(actor), "leader retries the failed shared attempt"); runtime.checkVisit(actor);
            test.assertTrue(runtime.sharedTasks().round(team).progress().active().get(c).getOrDefault(goal, 0) == 1,
                    "shared retry receives fresh visit state while the player remains at the station");
            runtime.sharedTasks().leaveTeam(actor); runtime.sharedTasks().sample();
        } finally { ResidentStation.remove(world, site); ResidentDefinition.reload(original); ResidentPrototype.disconnect(actor); world.getServer().getPlayerList().remove(actor); }
        test.succeed();
    }

    @GameTest
    public void storageFailurePreservesProgressAndCommandPermissions(GameTestHelper test) throws IOException {
        var world = test.getLevel(); var actor = connect(world, profile("WriteFailure")); var book = new ResidentQuestBook(world.getServer());
        var path = ResidentFiles.progress(world.getServer(), actor.getUUID()); var marker = path.resolve("preserved.txt");
        var id = Identifier.parse("reverie_dreams:write_failure");
        var quest = new ResidentQuest("写入故障", false, Optional.empty(), count("write_kills", ResidentQuest.Event.KILL, "minecraft:zombie", 1),
                Optional.empty(), List.of(), List.of(), Map.of(), List.of());
        try {
            test.assertTrue(book.load(actor) == ResidentQuestProfile.EMPTY, "missing player archive starts empty");
            Files.createDirectories(path); Files.writeString(marker, "preserve");
            test.assertTrue(!book.accept(actor, id, quest) && book.load(actor).active().isEmpty() && Files.readString(marker).equals("preserve"),
                    "a real atomic-write failure neither advances cache nor damages existing contents");
            Files.delete(marker); Files.delete(path);
            test.assertTrue(book.accept(actor, id, quest), "same operation succeeds once storage is writable");
            var root = world.getServer().getCommands().getDispatcher().getRoot().getChild("touhou");
            var source = actor.createCommandSourceStack();
            test.assertTrue(root.getChild("resident") != null && root.getChild("resident").canUse(source), "ordinary players can access resident team and reward commands");
            test.assertTrue(!root.getChild("debug").canUse(source) && root.getChild("debug").getChild("npc").getChild("tasks") != null,
                    "authoring commands remain behind the game-master gate");
        } finally {
            if (Files.isDirectory(path)) { Files.deleteIfExists(marker); Files.delete(path); }
            book.disconnect(actor); world.getServer().getPlayerList().remove(actor);
        }
        test.succeed();
    }

    @GameTest
    public void sharedEnvironmentUsesTheSameBoundaryCounters(GameTestHelper test) {
        var world = test.getLevel(); var original = world.getServer().getResourceManager(); var actor = connect(world, profile("SharedBoundary"));
        var runtime = ResidentPrototype.get(world.getServer()); var id = Identifier.parse("reverie_dreams:shared_boundary");
        actor.snapTo(test.absolutePos(new BlockPos(2, 5, 2)).getCenter()); var box = new ResidentQuestCheck.Box(actor.blockPosition(), actor.blockPosition());
        var region = new ResidentQuestCheck(ResidentQuestCheck.Probe.REGION, Optional.empty(), Optional.of(world.dimension().identifier()), Optional.of(box), "", 1, Double.MAX_VALUE);
        var enter = new ResidentQuest.Count(Identifier.parse("reverie_dreams:shared_enter"), ResidentQuest.Event.ENTER, ResidentQuestEnvironment.REGION, false, 3, Optional.of(region));
        var leave = new ResidentQuest.Count(Identifier.parse("reverie_dreams:shared_leave"), ResidentQuest.Event.LEAVE, ResidentQuestEnvironment.REGION, false, 3, Optional.of(region));
        var quest = new ResidentQuest("共享区域", false, Optional.empty(), new ResidentQuest.Group(ResidentQuest.Kind.ALL, List.of(enter, leave)), Optional.empty(), List.of(), List.of(), Map.of(), List.of());
        try {
            installQuests(original, Map.of(id, quest));
            var round = runtime.sharedTasks().createTeam(actor, id, new ResidentSharedTask(ResidentSharedTask.Scope.TEAM, id, 0, 1));
            test.assertTrue(round != null && runtime.sharedTasks().startTeam(actor), "shared boundary team starts");
            var environment = new ResidentQuestEnvironment(runtime.questBook(), runtime.sharedTasks()); environment.tick(actor); environment.tick(actor);
            actor.snapTo(actor.position().add(2, 0, 0)); environment.tick(actor); environment.tick(actor);
            var counts = runtime.sharedTasks().round(round).progress().active().get(id);
            test.assertTrue(counts.getOrDefault(enter.id(), 0) == 1 && counts.getOrDefault(leave.id(), 0) == 1,
                    "shared entry and exit each count once with no personal task required");
            test.assertTrue(runtime.sharedTasks().round(round).members().get(actor.getUUID()) == 2, "only effective transitions receive contribution");
            runtime.sharedTasks().leaveTeam(actor); runtime.sharedTasks().sample(); environment.forget(actor);
        } finally { ResidentDefinition.reload(original); world.getServer().getPlayerList().remove(actor); }
        test.succeed();
    }

    @GameTest(padding = 24, maxTicks = 300)
    public void multipleRolesShareAQuestWithoutSharingSites(GameTestHelper test) {
        var world = test.getLevel();
        var guide = Identifier.parse("reverie_dreams:prototype_guide");
        var recorder = Identifier.parse("reverie_dreams:prototype_recorder");
        var guideSite = Identifier.parse("reverie_dreams:test_guide_site");
        var recorderSite = Identifier.parse("reverie_dreams:test_recorder_site");
        var extraSite = Identifier.parse("reverie_dreams:test_recorder_site_two");
        var quest = Identifier.parse("reverie_dreams:prototype_handoff");
        var first = test.absolutePos(new BlockPos(2, 5, 2));
        var second = first.east(18);
        var third = first.east(36);
        buildFloor(world, first); buildFloor(world, second); buildFloor(world, third);
        test.assertTrue(ResidentStation.place(world, guideSite, guide, first)
                && ResidentStation.place(world, recorderSite, recorder, second)
                && ResidentStation.place(world, extraSite, recorder, third), "three independent sites bind two role definitions");
        var actor = connect(world, profile("Handoff"));
        test.startSequence().thenWaitUntil(() -> {
            test.assertTrue(world.getEntity(ResidentStation.instanceId(world, guideSite)) instanceof ResidentEntity
                    && world.getEntity(ResidentStation.instanceId(world, recorderSite)) instanceof ResidentEntity
                    && world.getEntity(ResidentStation.instanceId(world, extraSite)) instanceof ResidentEntity, "all site entities load");
        }).thenExecute(() -> {
            var a = (ResidentEntity) world.getEntity(ResidentStation.instanceId(world, guideSite));
            var b = (ResidentEntity) world.getEntity(ResidentStation.instanceId(world, recorderSite));
            actor.snapTo(a.position());
            ResidentPrototype.handle(actor, open(actor, a, "接取 跨角色登记"));
            actor.snapTo(b.position());
            var delivery = open(actor, b, "交付 跨角色登记");
            test.assertTrue(ResidentPrototype.get(world.getServer()).questProfile(actor).active().get(quest)
                    .getOrDefault(Identifier.parse("reverie_dreams:meet_recorder"), 0) == 1, "interacting with B advances A's quest");
            ResidentPrototype.handle(actor, delivery);
            ResidentPrototype.handle(actor, delivery);
            test.assertTrue(ResidentPrototype.get(world.getServer()).questProfile(actor).completed().get(quest).total() == 1,
                    "B turns in once; stale dialogue packet cannot submit twice");
            b.discard(); ResidentStation.ensureResident(world);
        }).thenWaitUntil(() -> test.assertTrue(world.getEntity(ResidentStation.instanceId(world, recorderSite)) instanceof ResidentEntity,
                "missing B respawns at its own stable site")).thenExecute(() -> {
            test.assertTrue(ResidentPrototype.get(world.getServer()).questProfile(actor).completed().containsKey(quest), "respawn does not reset personal archive");
            ResidentStation.remove(world, guideSite); ResidentStation.remove(world, recorderSite); ResidentStation.remove(world, extraSite);
            world.getServer().getPlayerList().remove(actor);
        }).thenSucceed();
    }

    @GameTest(padding = 16)
    public void activitiesHandleTargetsCargoBoundsAndCompletion(GameTestHelper test) {
        var world = test.getLevel(); var actor = connect(world, profile("DomainEdges")); var service = ResidentPrototype.get(world.getServer()).taskActivities();
        var origin = test.absolutePos(new BlockPos(2, 5, 2)); buildFloor(world, origin); actor.snapTo(origin.getCenter());
        var bounds = new ResidentQuestCheck.Box(origin.offset(-2, -2, -2), origin.offset(5, 2, 2));
        var step = new ResidentTaskActivity.Step(Identifier.parse("reverie_dreams:edge_checkpoint"), new ResidentQuestCheck.Box(origin.east(2), origin.east(2)), Optional.empty(), 0);
        var pig = net.minecraft.resources.ResourceKey.create(Registries.ENTITY_TYPE, Identifier.parse("minecraft:pig"));
        var id = Identifier.parse("reverie_dreams:edge_activity");
        try {
            var protect = new ResidentTaskActivity.Definition(ResidentQuest.Event.PROTECT, world.dimension(), bounds, List.of(step), 1000, Optional.of(pig), Optional.empty());
            test.assertTrue(service.start(actor, id, protect), "protection spawns an independent task actor");
            var target = world.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new AABB(origin).inflate(5), entity -> entity.entityTags().contains("resident_activity_actor")).getFirst();
            target.setHealth(0); service.sample();
            test.assertTrue(!service.running(actor.getUUID()) && "target_dead".equals(service.lastResult(actor.getUUID())) && target.isRemoved(), "target death fails protection and removes the owned actor");
            var transport = new ResidentTaskActivity.Definition(ResidentQuest.Event.TRANSPORT, world.dimension(), bounds, List.of(step), 1000, Optional.empty(),
                    Optional.of(new ResidentQuest.Reward(Identifier.parse("minecraft:apple"), 1)));
            test.assertTrue(service.start(actor, id, transport), "transport starts"); actor.snapTo(origin.east(2).getCenter()); service.sample();
            test.assertTrue("cargo_missing".equals(service.lastResult(actor.getUUID())), "missing cargo has a definite failure result");
            actor.snapTo(origin.getCenter()); actor.getInventory().add(new ItemStack(Items.APPLE));
            test.assertTrue(service.start(actor, id, transport), "new transport attempt starts"); actor.snapTo(origin.east(2).getCenter()); service.sample(); service.sample();
            test.assertTrue("win".equals(service.lastResult(actor.getUUID())) && actor.getInventory().countItem(Items.APPLE) == 1,
                    "transport verifies arrival/cargo; final material consumption remains in quest settlement");
            actor.snapTo(origin.getCenter());
            var patrol = new ResidentTaskActivity.Definition(ResidentQuest.Event.PATROL, world.dimension(), bounds, List.of(step), 1000, Optional.empty(), Optional.empty());
            test.assertTrue(service.start(actor, id, patrol), "patrol starts"); actor.snapTo(origin.east(8).getCenter()); service.sample();
            test.assertTrue("out_of_bounds".equals(service.lastResult(actor.getUUID())), "leaving bounds terminates patrol");
            actor.snapTo(origin.getCenter());
            var escort = new ResidentTaskActivity.Definition(ResidentQuest.Event.ESCORT, world.dimension(), bounds, List.of(step), 1000, Optional.of(pig), Optional.empty());
            test.assertTrue(service.start(actor, id, escort), "escort starts with its own actor"); actor.snapTo(origin.east(2).getCenter()); service.sample();
            test.assertTrue(service.running(actor.getUUID()), "player arrival alone cannot complete escort");
            var escorted = world.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new AABB(origin).inflate(6), entity -> entity.entityTags().contains("resident_activity_actor")).getFirst();
            escorted.snapTo(origin.east(2).getCenter()); service.sample(); service.sample();
            test.assertTrue("win".equals(service.lastResult(actor.getUUID())) && escorted.isRemoved(), "escort completes only when both arrive, then removes its actor");
        } finally { service.disconnect(actor); world.getServer().getPlayerList().remove(actor); }
        test.succeed();
    }

    @GameTest(padding = 16, maxTicks = 200)
    public void activityTimeoutUsesServerTicks(GameTestHelper test) {
        var world = test.getLevel(); var actor = connect(world, profile("ActivityTimeout")); var service = ResidentPrototype.get(world.getServer()).taskActivities();
        var origin = test.absolutePos(new BlockPos(2, 5, 2)); buildFloor(world, origin); actor.snapTo(origin.getCenter());
        var activity = new ResidentTaskActivity.Definition(ResidentQuest.Event.INVESTIGATE, world.dimension(), new ResidentQuestCheck.Box(origin.offset(-2, -2, -2), origin.offset(5, 2, 2)),
                List.of(new ResidentTaskActivity.Step(Identifier.parse("reverie_dreams:timeout_checkpoint"), new ResidentQuestCheck.Box(origin.east(2), origin.east(2)), Optional.empty(), 0)), 20, Optional.empty(), Optional.empty());
        test.startSequence().thenIdle(60).thenExecute(() -> test.assertTrue(service.start(actor, Identifier.parse("reverie_dreams:timeout_activity"), activity), "timed investigation starts"))
                .thenIdle(35).thenExecute(() -> {
            try { test.assertTrue(!service.running(actor.getUUID()) && "timeout".equals(service.lastResult(actor.getUUID())), "unresolved investigation times out on server ticks"); }
            finally { service.disconnect(actor); world.getServer().getPlayerList().remove(actor); }
        }).thenSucceed();
    }

    @GameTest
    public void rewardObtainsReachSharedProgressExactlyOnce(GameTestHelper test) {
        var world = test.getLevel(); var original = world.getServer().getResourceManager(); var actor = connect(world, profile("RewardObtain"));
        var runtime = ResidentPrototype.get(world.getServer()); var id = Identifier.parse("reverie_dreams:shared_reward_obtain/" + actor.getUUID());
        var quest = new ResidentQuest("奖励获得测试", false, Optional.empty(), count("reward_apples", ResidentQuest.Event.OBTAIN, "minecraft:apple", 2), Optional.empty(), List.of(), List.of(), Map.of(), List.of());
        try {
            installQuests(original, Map.of(id, quest));
            var round = runtime.sharedTasks().joinWorld(actor, id, new ResidentSharedTask(ResidentSharedTask.Scope.WORLD, id, 1, 1));
            var receipt = Identifier.parse("reverie_dreams:test_reward_grant");
            test.assertTrue(runtime.questBook().grant(actor, receipt, List.of(new ResidentQuest.Reward(Identifier.parse("minecraft:apple"), 2))), "grant uses the ordinary durable settlement");
            runtime.questBook().recover(actor); runtime.questBook().recover(actor);
            test.assertTrue(runtime.sharedTasks().round(round).progress().active().get(id).getOrDefault(Identifier.parse("reverie_dreams:reward_apples"), 0) == 2
                    && runtime.sharedTasks().round(round).members().get(actor.getUUID()) == 1 && runtime.questProfile(actor).journal().notice().isEmpty(),
                    "post-commit obtain notification reaches shared progress once and is reclaimed");
            runtime.questBook().forgetClaim(actor.getUUID(), receipt);
        } finally { ResidentDefinition.reload(original); world.getServer().getPlayerList().remove(actor); }
        test.succeed();
    }

    @GameTest
    public void sharedTasksFreezeParticipantsAndRotateOnGameDays(GameTestHelper test) {
        var world = test.getLevel(); var server = world.getServer(); var original = server.getResourceManager();
        var a = connect(world, profile("TeamA")); var b = connect(world, profile("TeamB")); var c = connect(world, profile("TeamC"));
        var runtime = ResidentPrototype.get(server); var service = runtime.sharedTasks();
        var questId = Identifier.parse("reverie_dreams:test_shared"); var teamId = Identifier.parse("reverie_dreams:test_team"); var worldId = Identifier.parse("reverie_dreams:test_world/" + a.getUUID());
        var zombie = Identifier.parse("minecraft:zombie");
        var quest = new ResidentQuest("共享测试", false, Optional.empty(), count("shared_kills", ResidentQuest.Event.KILL, "minecraft:zombie", 2), Optional.empty(),
                List.of(new ResidentQuest.Reward(Identifier.parse("minecraft:emerald"), 2)), List.of(), Map.of(), List.of());
        var clock = server.registryAccess().lookupOrThrow(Registries.WORLD_CLOCK).getOrThrow(net.minecraft.world.clock.WorldClocks.OVERWORLD);
        long previous = server.overworld().getOverworldClockTime();
        try {
            installQuests(original, Map.of(questId, quest));
            var definition = new ResidentSharedTask(ResidentSharedTask.Scope.TEAM, questId, 0, 1);
            var team = service.createTeam(a, teamId, definition);
            test.assertTrue(team != null && service.joinTeam(b, team) && service.startTeam(a) && !service.joinTeam(c, team), "team membership freezes when the leader starts");
            ResidentQuestEvents.report(a, ResidentQuest.Event.KILL, zombie, 1); ResidentQuestEvents.report(b, ResidentQuest.Event.KILL, zombie, 1);
            test.assertTrue(service.eligible(a, team) && service.eligible(b, team) && !service.eligible(c, team), "shared progress requires each frozen participant's own contribution");
            test.assertTrue(service.claim(a, team) && !service.claim(a, team) && a.getInventory().countItem(Items.EMERALD) == 2, "personal reward is granted exactly once");
            test.assertTrue(service.leaveTeam(b) && !service.claim(b, team), "leaving removes unclaimed eligibility");
            var replacement = service.createTeam(b, teamId, definition);
            test.assertTrue(replacement != null && service.round(replacement).members().get(b.getUUID()) == 0 && service.round(replacement).progress().active().isEmpty(), "new team does not inherit previous progress or contributions");
            service.leaveTeam(b); service.leaveTeam(a); service.sample();
            server.clockManager().setTotalTicks(clock, 0);
            var rotating = new ResidentSharedTask(ResidentSharedTask.Scope.WORLD, questId, 1, 1);
            var first = service.joinWorld(a, worldId, rotating); service.joinWorld(b, worldId, rotating); service.joinWorld(c, worldId, rotating);
            ResidentQuestEvents.report(a, ResidentQuest.Event.KILL, zombie, 1); ResidentQuestEvents.report(b, ResidentQuest.Event.KILL, zombie, 1);
            test.assertTrue(service.claim(a, first) && service.claim(b, first) && !service.claim(c, first), "late/noncontributing members cannot claim another player's work");
            server.clockManager().setTotalTicks(clock, 24000);
            var second = service.joinWorld(a, worldId, rotating);
            test.assertTrue(!first.equals(second) && service.round(second).progress().active().get(questId).isEmpty() && !service.claim(a, first), "new game day creates an isolated round without old progress");
            ResidentQuestEvents.report(a, ResidentQuest.Event.KILL, zombie, 1);
            test.assertTrue(!service.eligible(a, second), "new round still needs its full goal");
            service.flush(); var cold = new ResidentSharedTasks(server, runtime.questBook());
            test.assertTrue(cold.round(second).members().get(a.getUUID()) == 1, "round contribution survives a cold read");
            server.clockManager().setTotalTicks(clock, 48000); service.sample();
            test.assertTrue(service.round(first) == null && runtime.questProfile(a).completed().keySet().stream().noneMatch(id -> id.getPath().startsWith("shared_claim/")),
                    "expired rounds and acknowledged personal claim receipts are reclaimed");
        } finally { server.clockManager().setTotalTicks(clock, previous); ResidentDefinition.reload(original); for (var actor : List.of(a, b, c)) server.getPlayerList().remove(actor); }
        test.succeed();
    }

    @GameTest
    public void authorValidationKeepsSnapshotsAndExplicitMigration(GameTestHelper test) {
        var world = test.getLevel(); var original = world.getServer().getResourceManager(); var actor = connect(world, profile("Authoring"));
        var a = Identifier.parse("reverie_dreams:cycle_a"); var b = Identifier.parse("reverie_dreams:cycle_b");
        var objective = count("author_talk", ResidentQuest.Event.INTERACT, "reverie_dreams:prototype", 2);
        var qa = new ResidentQuest("A", false, Optional.of(new ResidentQuest.Completed(b, ResidentQuest.Period.EVER, true)), objective, Optional.empty(), List.of(), List.of(), Map.of(), List.of());
        var qb = new ResidentQuest("B", false, Optional.of(new ResidentQuest.Completed(a, ResidentQuest.Period.EVER, true)), count("other_talk", ResidentQuest.Event.INTERACT, "reverie_dreams:prototype", 2), Optional.empty(), List.of(), List.of(), Map.of(), List.of());
        try {
            var prior = ResidentDefinition.allQuests(); boolean rejected = false;
            try { installQuests(original, Map.of(a, qa, b, qb)); } catch (RuntimeException error) { rejected = error.getMessage().contains("cycle"); }
            test.assertTrue(rejected && ResidentDefinition.allQuests() == prior, "mandatory dependency cycle rejects replacement and retains the old snapshot");
            var flow = new ResidentQuestFlow(1, List.of(new ResidentQuestFlow.Stage(a, "迁移阶段", objective, Optional.empty(), 0)), List.of(), true, Optional.empty());
            var quest = new ResidentQuest("迁移", false, Optional.empty(), new ResidentQuest.Group(ResidentQuest.Kind.ALL, List.of()), Optional.empty(), List.of(), List.of(), Map.of(), List.of(), Optional.of(flow));
            installQuests(original, Map.of(a, quest)); var book = new ResidentQuestBook(world.getServer());
            test.assertTrue(book.accept(actor, a, quest), "version-one attempt accepted"); book.record(actor, null, ResidentQuest.Event.INTERACT, count -> 1);
            var old = book.load(actor).journal().attempts().get(a).id();
            var newer = new ResidentQuest("迁移", false, Optional.empty(), quest.objectives(), Optional.empty(), List.of(), List.of(), Map.of(), List.of(),
                    Optional.of(new ResidentQuestFlow(2, flow.stages(), List.of(), true, Optional.empty())));
            installQuests(original, Map.of(a, newer)); book.record(actor, null, ResidentQuest.Event.INTERACT, count -> 1);
            test.assertTrue(!book.ready(actor, a, newer) && book.load(actor).active().get(a).values().stream().mapToInt(Integer::intValue).sum() == 1,
                    "incompatible version pauses without deleting the old progress");
            test.assertTrue(!new ResidentQuest("移除阶段", false, Optional.empty(), objective, Optional.empty(), List.of(), List.of(), Map.of(), List.of())
                    .compatible(book.load(actor).journal().attempts().get(a)), "removing a flow also pauses versioned attempts until migration");
            test.assertTrue(book.explain(actor, a).contains("版本兼容 false") && book.migrate(actor, a) && !book.load(actor).journal().attempts().get(a).id().equals(old)
                    && book.load(actor).active().get(a).isEmpty(), "explicit migration resets only the current attempt and diagnostics explain the pause");
            book.disconnect(actor);
        } finally { ResidentDefinition.reload(original); world.getServer().getPlayerList().remove(actor); }
        test.succeed();
    }

    @GameTest
    public void sharedRewardSurvivesServerProcessRestart(GameTestHelper test) {
        String mode = System.getProperty("resident.restart", "disabled"); if (mode.equals("disabled")) { test.succeed(); return; }
        var world = test.getLevel(); var server = world.getServer(); var original = server.getResourceManager();
        var identity = new GameProfile(UUID.nameUUIDFromBytes("resident-shared-restart".getBytes(StandardCharsets.UTF_8)), "SharedRestart");
        var questId = Identifier.parse("reverie_dreams:restart_shared_quest"); var activity = Identifier.parse("reverie_dreams:restart_shared");
        var path = server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("restart-shared-id.json");
        var quest = new ResidentQuest("合作重启", false, Optional.empty(), count("restart_shared_kill", ResidentQuest.Event.KILL, "minecraft:zombie", 1), Optional.empty(),
                List.of(new ResidentQuest.Reward(Identifier.parse("minecraft:emerald"), 2)), List.of(), Map.of(), List.of());
        TestPlayer actor = null;
        try {
            installQuests(original, Map.of(questId, quest)); actor = connect(world, identity);
            var runtime = ResidentPrototype.get(server); var shared = runtime.sharedTasks();
            if (mode.equals("prepare")) {
                var round = shared.createTeam(actor, activity, new ResidentSharedTask(ResidentSharedTask.Scope.TEAM, questId, 0, 1));
                test.assertTrue(round != null && shared.startTeam(actor), "restart team prepared");
                ResidentQuestEvents.report(actor, ResidentQuest.Event.KILL, Identifier.parse("minecraft:zombie"), 1);
                test.assertTrue(shared.reserveClaim(actor, round), "durable personal reward reservation prepared");
                var key = Identifier.parse("reverie_dreams:shared_claim/" + round);
                var pending = ResidentQuestSettlement.plan(actor, key, quest, new ResidentQuestProfile.Stamp(Optional.of(0L), Optional.of(server.overworld().getGameTime())));
                test.assertTrue(ResidentQuestSettlement.savePlayer(actor, ((ResidentQuestReceipt) (Object) actor).reverieDreams$questReceipt()), "player baseline saved before the pending grant");
                var profile = runtime.questProfile(actor); server.getPlayerList().remove(actor); actor = null;
                ResidentFiles.write(ResidentFiles.progress(server, identity.id()), ResidentQuestProfile.CODEC, profile.prepare(pending), server.registryAccess().createSerializationContext(JsonOps.INSTANCE));
                ResidentFiles.write(path, net.minecraft.core.UUIDUtil.STRING_CODEC, round);
            } else {
                var round = ResidentFiles.read(path, net.minecraft.core.UUIDUtil.STRING_CODEC).orElseThrow();
                test.assertTrue(actor.getInventory().countItem(Items.EMERALD) == 2 && shared.claim(actor, round) && !shared.claim(actor, round), "second JVM recovers the reserved grant and refuses a duplicate");
                test.assertTrue(actor.getInventory().countItem(Items.EMERALD) == 2 && Boolean.TRUE.equals(shared.round(round).claims().get(actor.getUUID()))
                        && runtime.questProfile(actor).pending().isEmpty() && runtime.questProfile(actor).completed().keySet().stream().noneMatch(id -> id.getPath().startsWith("shared_claim/")),
                        "round acknowledgement compacts the personal receipt after exactly one reward");
            }
        } catch (IOException failure) { throw new RuntimeException(failure); }
        finally { ResidentDefinition.reload(original); if (actor != null) server.getPlayerList().remove(actor); }
        test.succeed();
    }

    @GameTest
    public void stagedAttemptsKeepBonusesAndResetOnlyTheAttempt(GameTestHelper test) {
        var world = test.getLevel(); var actor = connect(world, profile("Stages")); var original = world.getServer().getResourceManager();
        var id = Identifier.parse("reverie_dreams:test_stages"); var first = Identifier.parse("reverie_dreams:first"); var second = Identifier.parse("reverie_dreams:second");
        var fact = Identifier.parse("reverie_dreams:promise");
        var stageA = new ResidentQuestFlow.Stage(first, "第一步", count("first_talk", ResidentQuest.Event.INTERACT, "reverie_dreams:prototype", 1), Optional.empty(), 0);
        var stageB = new ResidentQuestFlow.Stage(second, "第二步", count("second_talk", ResidentQuest.Event.INTERACT, "reverie_dreams:prototype", 1), Optional.empty(), 0);
        var bonus = new ResidentQuestFlow.Bonus(Identifier.parse("reverie_dreams:extra"), count("bonus_apples", ResidentQuest.Event.OBTAIN, "minecraft:apple", 2),
                List.of(new ResidentQuest.Reward(Identifier.parse("minecraft:emerald"), 3)));
        var flow = new ResidentQuestFlow(1, List.of(stageA, stageB), List.of(bonus), true, Optional.empty());
        var quest = new ResidentQuest("分段任务", true, Optional.empty(), new ResidentQuest.Group(ResidentQuest.Kind.ALL, List.of()), Optional.empty(),
                List.of(), List.of(), Map.of(), List.of(), Optional.of(flow));
        try {
            installQuests(original, Map.of(id, quest)); var book = new ResidentQuestBook(world.getServer());
            test.assertTrue(book.fact(actor, fact, "kept") && book.accept(actor, id, quest), "facts and a versioned attempt saved");
            var attempt = book.load(actor).journal().attempts().get(id).id();
            book.record(actor, null, ResidentQuest.Event.OBTAIN, rule -> rule.matches(Identifier.parse("minecraft:apple")) ? 2 : 0);
            book.record(actor, null, ResidentQuest.Event.INTERACT, rule -> 1);
            var halfway = book.load(actor);
            test.assertTrue(halfway.journal().attempts().get(id).stage().equals(second) && !book.ready(actor, id, quest)
                    && halfway.active().get(id).getOrDefault(Identifier.parse("reverie_dreams:second_talk"), 0) == 0,
                    "one event advances exactly one stage; it cannot leak into the next");
            book.disconnect(actor); book = new ResidentQuestBook(world.getServer());
            test.assertTrue(book.load(actor).journal().attempts().get(id).id().equals(attempt), "attempt and stage survive a cold book load");
            book.record(actor, null, ResidentQuest.Event.INTERACT, rule -> 1);
            test.assertTrue(book.ready(actor, id, quest) && book.complete(actor, id, quest), "final stage uses the ordinary settlement");
            test.assertTrue(actor.getInventory().countItem(Items.EMERALD) == 3 && book.load(actor).journal().attempts().isEmpty(), "optional reward delivered once and attempt compacted");
            test.assertTrue(book.accept(actor, id, quest), "repeat creates a new attempt");
            var active = book.load(actor); var current = active.journal().attempts().get(id);
            test.assertTrue(!current.id().equals(attempt), "attempt IDs are unique");
            var timed = new ResidentQuestFlow(1, List.of(new ResidentQuestFlow.Stage(first, "限时", stageA.objectives(), Optional.empty(), 10)), List.of(), true, Optional.empty());
            var timedQuest = new ResidentQuest("限时任务", true, Optional.empty(), quest.objectives(), Optional.empty(), List.of(), List.of(), Map.of(), List.of(), Optional.of(timed));
            var expired = ResidentQuestBook.stage(active, id, timedQuest, new ResidentQuestBook.Context(active, active.active().get(id), 0, current.stageStarted() + 10));
            test.assertTrue(expired.journal().attempts().get(id).failure().equals("timeout"), "timeout uses game ticks including exact deadline");
            test.assertTrue(book.abandon(actor, id) && book.load(actor).journal().attempts().isEmpty()
                    && book.load(actor).journal().facts().get(fact).equals("kept") && book.load(actor).completed().get(id).total() == 1,
                    "abandon clears only current attempt, retaining facts and completion summary");
            book.disconnect(actor);
        } finally { ResidentDefinition.reload(original); world.getServer().getPlayerList().remove(actor); }
        test.succeed();
    }

    @GameTest
    public void counterModesBoundDeduplicationAndElapsedTime(GameTestHelper test) {
        var key = Identifier.parse("reverie_dreams:target"); var e = ResidentQuest.Event.INTERACT;
        var distinct = new ResidentQuestCounter(ResidentQuestCounter.Mode.DISTINCT, key, Set.of(), 0, false);
        var a = distinct.update(ResidentQuestCounter.State.EMPTY, 0, 2, e, 10, 1, true, "a", null);
        var duplicate = distinct.update(a.state(), a.count(), 2, e, 11, 1, true, "a", null);
        var b = distinct.update(duplicate.state(), duplicate.count(), 2, e, 12, 1, true, "b", null);
        test.assertTrue(duplicate.count() == 1 && b.count() == 2 && b.state().seen().isEmpty(), "distinct ignores repeats and releases its bounded set when complete");
        var streak = new ResidentQuestCounter(ResidentQuestCounter.Mode.STREAK, key, Set.of(ResidentQuest.Event.DEATH), 20, false);
        var s1 = streak.update(ResidentQuestCounter.State.EMPTY, 0, 5, e, 10, 1, true, "", null);
        var s2 = streak.update(s1.state(), 1, 5, e, 31, 1, true, "", null);
        test.assertTrue(s2.count() == 1 && streak.update(s2.state(), 1, 5, ResidentQuest.Event.DEATH, 32, 0, false, "", null).count() == 0,
                "streak resets on excessive gap or explicit death");
        var duration = new ResidentQuestCounter(ResidentQuestCounter.Mode.DURATION, key, Set.of(ResidentQuest.Event.DISCONNECT), 40, true);
        var d1 = duration.update(ResidentQuestCounter.State.EMPTY, 0, 100, ResidentQuest.Event.TICK, 10, 20, true, "", null);
        var d2 = duration.update(d1.state(), d1.count(), 100, ResidentQuest.Event.TICK, 30, 20, true, "", null);
        var paused = duration.update(d2.state(), d2.count(), 100, ResidentQuest.Event.TICK, 31, 20, false, "", null);
        test.assertTrue(d1.count() == 0 && d2.count() == 20 && paused.count() == 0, "duration counts observed elapsed ticks and resets a broken continuous interval");
        var best = new ResidentQuestCounter(ResidentQuestCounter.Mode.BEST, key, Set.of(), 0, false);
        var record = best.update(ResidentQuestCounter.State.EMPTY, 0, 100, e, 10, 1, true, "", 73.9);
        test.assertTrue(record.count() == 73 && best.update(record.state(), 73, 100, e, 11, 1, true, "", 20.0).count() == 73, "best record cannot decrease");
        test.assertTrue(ResidentQuestCounter.State.CODEC.parse(JsonOps.INSTANCE, ResidentQuestCounter.State.CODEC.encodeStart(JsonOps.INSTANCE, s2.state()).getOrThrow()).getOrThrow().equals(s2.state()), "counter state round-trips");
        test.succeed();
    }

    @GameTest(padding = 16, maxTicks = 300)
    public void dialogueFactsArePersonalAndClicksAreConsumed(GameTestHelper test) {
        var world = test.getLevel(); var original = world.getServer().getResourceManager();
        var site = Identifier.parse("reverie_dreams:test_story_site"); var entry = Identifier.parse("reverie_dreams:entry");
        var fact = Identifier.parse("reverie_dreams:asked_topic"); var option = Identifier.parse("reverie_dreams:ask");
        var known = new ResidentQuestCheck(ResidentQuestCheck.Probe.FACT, Optional.of(fact), Optional.empty(), Optional.empty(), "yes", 1, 1);
        var graph = new ResidentDialogue(entry, Map.of(entry, new ResidentDialogue.Node("记录员", "原型对白", List.of(
                new ResidentDialogue.Option(option, "询问线索", Optional.of(new ResidentQuest.Not(known)), Optional.of(entry),
                        Optional.of(new ResidentDialogue.Action(ResidentDialogue.Operation.FACT, fact, "yes"))),
                new ResidentDialogue.Option(Identifier.parse("reverie_dreams:known"), "已经问过", Optional.of(known), Optional.empty(), Optional.empty())))));
        var definition = ResidentDefinition.prototype();
        var withStory = new ResidentDefinition(definition.name(), definition.walkRadius(), definition.visitOffset(), definition.reward(), definition.dialogue(),
                definition.trial(), definition.quests(), definition.access(), Optional.of(graph), Map.of());
        var position = test.absolutePos(new BlockPos(2, 5, 2)); buildFloor(world, position);
        test.assertTrue(ResidentStation.place(world, site, ResidentDefinition.PROTOTYPE, position), "story station placed");
        var a = connect(world, profile("StoryA")); var b = connect(world, profile("StoryB"));
        test.startSequence().thenWaitUntil(() -> test.assertTrue(world.getEntity(ResidentStation.instanceId(world, site)) instanceof ResidentEntity, "story actor loaded"))
                .thenExecute(() -> {
                    try {
                        installDefinition(original, withStory);
                        var resident = (ResidentEntity) world.getEntity(ResidentStation.instanceId(world, site)); a.snapTo(position.getCenter()); b.snapTo(position.getCenter());
                        var packet = open(a, resident, "询问线索"); ResidentPrototype.handle(a, packet); ResidentPrototype.handle(a, packet);
                        var runtime = ResidentPrototype.get(world.getServer());
                        test.assertTrue(runtime.questProfile(a).journal().facts().get(fact).equals("yes") && !runtime.questProfile(b).journal().facts().containsKey(fact), "facts belong to the player and repeated packet cannot affect another player");
                        test.assertTrue(open(a, resident, "已经问过") != null && open(b, resident, "询问线索") != null, "two players see different options");
                        ResidentPrototype.disconnect(a); ResidentPrototype.join(a);
                        test.assertTrue(runtime.questProfile(a).journal().facts().get(fact).equals("yes"), "facts survive disconnect and cold reload");
                    } finally { ResidentDefinition.reload(original); ResidentStation.remove(world, site); world.getServer().getPlayerList().remove(a); world.getServer().getPlayerList().remove(b); }
                }).thenSucceed();
    }

    @GameTest
    public void activityOrderAndResultsAreDurable(GameTestHelper test) {
        var world = test.getLevel(); var actor = connect(world, profile("Activities")); var runtime = ResidentPrototype.get(world.getServer());
        var service = runtime.taskActivities(); var origin = test.absolutePos(new BlockPos(2, 5, 2)); actor.snapTo(origin.getCenter());
        var first = new ResidentTaskActivity.Step(Identifier.parse("reverie_dreams:checkpoint_a"), new ResidentQuestCheck.Box(origin, origin), Optional.empty(), 0);
        var second = new ResidentTaskActivity.Step(Identifier.parse("reverie_dreams:checkpoint_b"), new ResidentQuestCheck.Box(origin.east(2), origin.east(2)), Optional.empty(), 0);
        var bounds = new ResidentQuestCheck.Box(origin.offset(-2, -2, -2), origin.offset(5, 2, 2));
        var puzzle = new ResidentTaskActivity.Definition(ResidentQuest.Event.PUZZLE, world.dimension(), bounds, List.of(first, second), 1000, Optional.empty(), Optional.empty());
        try {
            test.assertTrue(service.start(actor, Identifier.parse("reverie_dreams:puzzle_fixture"), puzzle), "activity starts with frozen participant and definition");
            service.signal(actor, origin.east(2)); service.sample();
            test.assertTrue(!service.running(actor.getUUID()) && "wrong_order".equals(service.lastResult(actor.getUUID())), "wrong checkpoint order terminates and releases activity");
            test.assertTrue(service.start(actor, Identifier.parse("reverie_dreams:puzzle_fixture"), puzzle), "retry starts independent session");
            service.signal(actor, origin); service.signal(actor, origin); // Duplicate old step is an explicit order error.
            service.sample();
            test.assertTrue(!service.running(actor.getUUID()) && "wrong_order".equals(service.lastResult(actor.getUUID())), "replaying a past checkpoint is rejected");
            test.assertTrue(service.start(actor, Identifier.parse("reverie_dreams:puzzle_fixture"), puzzle), "third session starts");
            service.signal(actor, origin); service.signal(actor, origin.east(2)); service.sample();
            test.assertTrue(!service.running(actor.getUUID()) && runtime.questProfile(actor).journal().receipts().isEmpty(), "successful terminal result clears session and acknowledged receipt");
            test.assertTrue(service.start(actor, Identifier.parse("reverie_dreams:puzzle_fixture"), puzzle), "restart fixture starts");
            var recovered = new ResidentTaskActivity(world.getServer(), runtime); recovered.sample();
            test.assertTrue(!recovered.running(actor.getUUID()), "a cold service load ends interrupted processes deterministically");
            service.disconnect(actor);
        } finally { world.getServer().getPlayerList().remove(actor); }
        test.succeed();
    }

    @GameTest(padding = 24, maxTicks = 400)
    public void generatedScenarioRunsAcrossTwoRolesAndBlockInteraction(GameTestHelper test) {
        var world = test.getLevel(); var original = world.getServer().getResourceManager();
        var hostRole = Identifier.parse("reverie_dreams:prototype_story_host"); var recorderRole = Identifier.parse("reverie_dreams:prototype_recorder");
        var hostSite = Identifier.parse("reverie_dreams:scenario_host"); var recorderSite = Identifier.parse("reverie_dreams:scenario_recorder");
        var hostPos = test.absolutePos(new BlockPos(2, 5, 2)); var recorderPos = hostPos.east(18);
        buildFloor(world, hostPos); buildFloor(world, recorderPos);
        var source = ResidentDefinition.get(hostRole); test.assertTrue(source != null && source.story().isPresent(), "generated story fixture loaded");
        var activities = new java.util.HashMap<Identifier, ResidentTaskActivity.Definition>();
        source.activities().forEach((id, activity) -> activities.put(id, new ResidentTaskActivity.Definition(activity.kind(), world.dimension(), activity.bounds(),
                activity.steps(), activity.timeout(), activity.actor(), activity.cargo(), activity.relative())));
        var definition = new ResidentDefinition(source.name(), source.walkRadius(), source.visitOffset(), source.reward(), source.dialogue(), source.trial(),
                source.quests(), source.access(), source.story(), activities, source.shared());
        test.assertTrue(ResidentStation.place(world, hostSite, hostRole, hostPos) && ResidentStation.place(world, recorderSite, recorderRole, recorderPos), "scenario roles placed");
        var actor = connect(world, profile("Scenario"));
        test.startSequence().thenWaitUntil(() -> test.assertTrue(world.getEntity(ResidentStation.instanceId(world, hostSite)) instanceof ResidentEntity
                && world.getEntity(ResidentStation.instanceId(world, recorderSite)) instanceof ResidentEntity, "scenario actors loaded"))
                .thenExecute(() -> {
                    try {
                        installRole(original, hostRole, definition);
                        var host = (ResidentEntity) world.getEntity(ResidentStation.instanceId(world, hostSite));
                        var recorder = (ResidentEntity) world.getEntity(ResidentStation.instanceId(world, recorderSite));
                        actor.snapTo(hostPos.getCenter()); ResidentPrototype.handle(actor, open(actor, host, "询问线索"));
                        ResidentPrototype.handle(actor, open(actor, host, "接取分段原型"));
                        ResidentPrototype.observeInventory(actor, () -> actor.getInventory().add(new ItemStack(Items.APPLE)));
                        var runtime = ResidentPrototype.get(world.getServer());
                        var questId = Identifier.parse("reverie_dreams:prototype_story");
                        test.assertTrue(runtime.questProfile(actor).active().get(questId).getOrDefault(Identifier.parse("reverie_dreams:story/apple"), 0) == 1, "scenario bonus acquisition recorded");
                        actor.snapTo(recorderPos.getCenter()); runtime.interact(actor, recorder);
                        test.assertTrue(runtime.questProfile(actor).journal().attempts().get(questId).stage().equals(Identifier.parse("reverie_dreams:story/investigate")), "recorder advances scenario to investigation");
                        actor.snapTo(hostPos.getCenter()); ResidentPrototype.handle(actor, open(actor, host, "开始顺序调查"));
                        test.assertTrue(runtime.taskActivities().running(actor.getUUID()), "scenario investigation starts");
                        for (int x : List.of(2, 4)) {
                            var block = actor.blockPosition().east(x).below(); world.setBlock(block, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
                            actor.gameMode.useItemOn(actor, world, ItemStack.EMPTY, InteractionHand.MAIN_HAND,
                                    new net.minecraft.world.phys.BlockHitResult(block.getCenter(), net.minecraft.core.Direction.UP, block, false));
                        }
                        runtime.taskActivities().sample();
                        test.assertTrue(runtime.questProfile(actor).journal().attempts().get(questId).stage().equals(Identifier.parse("reverie_dreams:story/report")), "physical block interactions advance scenario to report");
                        ResidentPrototype.handle(actor, open(actor, host, "交付分段原型"));
                        test.assertTrue(runtime.questProfile(actor).completed().containsKey(questId), "scenario delivery completed");
                        test.assertTrue(actor.getInventory().countItem(Items.EMERALD) == 1, "scenario base reward delivered");
                        test.assertTrue(actor.getInventory().countItem(Items.BOOK) == 1, "scenario optional reward delivered");
                        test.assertTrue(runtime.questProfile(actor).completed().containsKey(Identifier.parse("reverie_dreams:prototype_story"))
                                && actor.getInventory().countItem(Items.EMERALD) == 1 && actor.getInventory().countItem(Items.BOOK) == 1,
                                "generated graph, cross-role stage, physical interaction, report and optional reward run end-to-end");
                    } finally { ResidentDefinition.reload(original); ResidentStation.remove(world, hostSite); ResidentStation.remove(world, recorderSite); world.getServer().getPlayerList().remove(actor); }
                }).thenSucceed();
    }

    @GameTest(maxTicks = 1200)
    public void taskScaleKeepsArchivesSeparateAndCacheBounded(GameTestHelper test) {
        var world = test.getLevel(); var original = world.getServer().getResourceManager();
        var definitions = new java.util.LinkedHashMap<Identifier, ResidentQuest>();
        for (int index = 0; index < 500; index++) definitions.put(Identifier.parse("reverie_dreams:scale/quest_" + index),
                new ResidentQuest("规模委托 " + index, true, Optional.empty(), count("scale_kills_" + index, ResidentQuest.Event.KILL, "minecraft:zombie", 1000000),
                        Optional.empty(), List.of(), List.of(), Map.of(), List.of()));
        var actors = new java.util.ArrayList<TestPlayer>(); var book = new ResidentQuestBook(world.getServer());
        var measurements = new java.util.HashMap<String, Double>();
        try {
            long started = System.nanoTime(); installQuests(original, definitions);
            measurements.put("definition_load_ms", (System.nanoTime() - started) / 1000000.0);
            var history = new java.util.HashMap<Identifier, ResidentQuestProfile.Stamp>();
            for (int index = 0; index < 1000; index++) history.put(Identifier.parse("reverie_dreams:history/quest_" + index), new ResidentQuestProfile.Stamp(Optional.of(0L), Optional.of(0L)));
            var active = new java.util.HashMap<Identifier, Map<Identifier, Integer>>(); var attempts = new java.util.HashMap<Identifier, ResidentQuestJournal.Attempt>();
            definitions.entrySet().stream().limit(20).forEach(entry -> { active.put(entry.getKey(), Map.of()); attempts.put(entry.getKey(), ResidentQuestJournal.Attempt.start(entry.getValue(), world.getGameTime())); });
            var profile = new ResidentQuestProfile(active, history, false, Map.of(), Optional.empty(), new ResidentQuestJournal(Map.of(), attempts));
            long maxBytes = 0;
            for (int index = 0; index < 50; index++) {
                var identity = profile("Scale" + index); var path = ResidentFiles.progress(world.getServer(), identity.id());
                ResidentFiles.write(path, ResidentQuestProfile.CODEC, profile, world.registryAccess().createSerializationContext(JsonOps.INSTANCE));
                maxBytes = Math.max(maxBytes, Files.size(path)); actors.add(connect(world, identity));
            }
            started = System.nanoTime(); actors.forEach(book::load);
            measurements.put("cold_load_50_ms", (System.nanoTime() - started) / 1000000.0);
            var timings = new java.util.ArrayList<Long>();
            for (int repeat = 0; repeat < 20; repeat++) for (var actor : actors) {
                long before = System.nanoTime(); book.record(actor, null, ResidentQuest.Event.KILL, goal -> 1); timings.add(System.nanoTime() - before);
            }
            timings.sort(Long::compareTo);
            measurements.put("event_p50_ms", timings.get(timings.size() / 2) / 1000000.0);
            measurements.put("event_p95_ms", timings.get(timings.size() * 95 / 100) / 1000000.0);
            measurements.put("event_max_ms", timings.getLast() / 1000000.0);
            started = System.nanoTime(); book.flush(); measurements.put("flush_50_ms", (System.nanoTime() - started) / 1000000.0);
            for (var actor : actors) {
                test.assertTrue(book.load(actor).active().size() == 20 && book.load(actor).completed().size() == 1000, "scale profile preserves active tasks and compact summaries");
                book.disconnect(actor);
            }
            test.assertTrue(book.cachedProfiles() == 0 && maxBytes < 262144, "offline cache releases and 1000 summaries stay below 256 KiB per independent archive");
            measurements.put("max_archive_bytes", (double) maxBytes); measurements.put("players", 50.0); measurements.put("definitions", 500.0);
            measurements.put("active_per_player", 20.0); measurements.put("summaries_per_player", 1000.0);
            com.mojang.logging.LogUtils.getLogger().info("RESIDENT_SCALE {}", com.mojang.serialization.Codec.unboundedMap(com.mojang.serialization.Codec.STRING,
                    com.mojang.serialization.Codec.DOUBLE).encodeStart(JsonOps.INSTANCE, measurements).getOrThrow());
        } catch (IOException failure) { throw new RuntimeException(failure); }
        finally { ResidentDefinition.reload(original); for (var actor : actors) world.getServer().getPlayerList().remove(actor); }
        test.succeed();
    }

    @GameTest
    public void environmentCountsBoundaryTransitions(GameTestHelper test) {
        var world = test.getLevel();
        var actor = connect(world, profile("Boundaries"));
        var original = world.getServer().getResourceManager();
        var id = Identifier.parse("reverie_dreams:test_boundaries");
        actor.snapTo(test.absolutePos(new BlockPos(2, 5, 2)).getCenter());
        var box = new ResidentQuestCheck.Box(actor.blockPosition(), actor.blockPosition());
        var region = new ResidentQuestCheck(ResidentQuestCheck.Probe.REGION, Optional.empty(), Optional.of(world.dimension().identifier()),
                Optional.of(box), "", 1, Double.MAX_VALUE);
        var enter = new ResidentQuest.Count(Identifier.parse("reverie_dreams:entered"), ResidentQuest.Event.ENTER,
                ResidentQuestEnvironment.REGION, false, 3, Optional.of(region));
        var leave = new ResidentQuest.Count(Identifier.parse("reverie_dreams:left"), ResidentQuest.Event.LEAVE,
                ResidentQuestEnvironment.REGION, false, 3, Optional.of(region));
        var quest = new ResidentQuest("边界计数", false, Optional.empty(), new ResidentQuest.Group(ResidentQuest.Kind.ALL, List.of(enter, leave)),
                Optional.empty(), List.of(), List.of(), Map.of(), List.of());
        try {
            installQuests(original, Map.of(id, quest));
            var book = new ResidentQuestBook(world.getServer());
            test.assertTrue(book.accept(actor, id, quest), "boundary fixture accepted");
            var environment = new ResidentQuestEnvironment(book);
            environment.tick(actor); environment.tick(actor);
            test.assertTrue(book.load(actor).active().get(id).getOrDefault(enter.id(), 0) == 1, "remaining inside does not repeat entry");
            actor.snapTo(actor.position().add(2, 0, 0));
            environment.tick(actor); environment.tick(actor);
            test.assertTrue(book.load(actor).active().get(id).getOrDefault(leave.id(), 0) == 1, "leaving evaluates the region against the last inside snapshot once");
            actor.snapTo(box.min().getCenter()); environment.tick(actor);
            test.assertTrue(book.load(actor).active().get(id).getOrDefault(enter.id(), 0) == 2, "returning creates a new entry");
            book.disconnect(actor);
        } finally { ResidentDefinition.reload(original); world.getServer().getPlayerList().remove(actor); }
        test.succeed();
    }

    private static void installQuests(ResourceManager original, Map<Identifier, ResidentQuest> additions) {
        var definition = ResidentDefinition.prototype();
        var quests = new java.util.HashMap<>(definition.quests()); quests.putAll(additions);
        var combined = new ResidentDefinition(definition.name(), definition.walkRadius(), definition.visitOffset(), definition.reward(),
                definition.dialogue(), definition.trial(), quests, definition.access());
        installDefinition(original, combined);
    }
    private static void installDefinition(ResourceManager original, ResidentDefinition definition) {
        installRole(original, ResidentDefinition.PROTOTYPE, definition);
    }
    private static void installRole(ResourceManager original, Identifier role, ResidentDefinition definition) {
        var path = FileToIdConverter.json(ResidentDefinition.DIRECTORY).idToFile(role);
        var bytes = ResidentDefinition.CODEC.encodeStart(JsonOps.INSTANCE, definition).getOrThrow().toString().getBytes(StandardCharsets.UTF_8);
        ResidentDefinition.reload(new TestResource(original, path, new Resource(original.getResource(path).orElseThrow().source(),
                () -> new ByteArrayInputStream(bytes))));
    }

    @GameTest
    public void worldChecksKeepMissingContextUnknown(GameTestHelper test) {
        var world = test.getLevel();
        var actor = connect(world, profile("WorldChecks"));
        try {
            actor.snapTo(test.absolutePos(new BlockPos(2, 5, 2)).getCenter());
            var box = new ResidentQuestCheck.Box(actor.blockPosition().offset(-1, -1, -1), actor.blockPosition().offset(1, 1, 1));
            var region = new ResidentQuestCheck(ResidentQuestCheck.Probe.REGION, Optional.empty(), Optional.of(world.dimension().identifier()),
                    Optional.of(box), "", 1, Double.MAX_VALUE);
            var snapshot = ResidentQuestCheck.Snapshot.capture(actor);
            var context = ResidentQuestBook.Context.read(actor, ResidentQuestProfile.EMPTY, Map.of());
            test.assertTrue(region.test(context), "region includes its boundary and current dimension");
            actor.snapTo(actor.position().add(10, 0, 0));
            test.assertTrue(!region.test(ResidentQuestBook.Context.read(actor, ResidentQuestProfile.EMPTY, Map.of()))
                    && region.test(ResidentQuestBook.Context.read(actor, ResidentQuestProfile.EMPTY, Map.of()).at(snapshot)),
                    "event snapshot preserves the action location after the player moves");
            var foreign = new ResidentQuestCheck.Snapshot(Identifier.parse("minecraft:the_nether"), snapshot.biome(), snapshot.position(),
                    snapshot.time(), snapshot.moon(), false, false, false, Map.of(), Map.of());
            var weather = new ResidentQuestCheck(ResidentQuestCheck.Probe.WEATHER, Optional.empty(), Optional.empty(), Optional.empty(), "clear", 1, Double.MAX_VALUE);
            var unknown = context.at(foreign);
            test.assertTrue(!region.test(unknown) && weather.truth(unknown) == ResidentQuest.Truth.UNKNOWN
                    && new ResidentQuest.Not(weather).truth(unknown) == ResidentQuest.Truth.UNKNOWN,
                    "same coordinates in another dimension do not match; unknown weather stays unknown under NOT");
            var atLeast = new ResidentQuest.AtLeast(1, List.of(region, weather));
            test.assertTrue(atLeast.truth(unknown) == ResidentQuest.Truth.UNKNOWN, "at_least preserves unresolved children");
            var serialized = ResidentQuestCheck.Snapshot.CODEC.encodeStart(JsonOps.INSTANCE, snapshot).getOrThrow();
            test.assertTrue(ResidentQuestCheck.Snapshot.CODEC.parse(JsonOps.INSTANCE, serialized).getOrThrow().equals(snapshot), "event snapshot round-trips");
        } finally { world.getServer().getPlayerList().remove(actor); }
        test.succeed();
    }

    @GameTest(padding = 16, maxTicks = 300)
    public void productionCountsOnlyConfirmedActions(GameTestHelper test) {
        var world = test.getLevel();
        var actor = connect(world, profile("Production"));
        var id = Identifier.parse("reverie_dreams:test_production");
        var goals = List.<ResidentQuest.Condition>of(
                count("crafted", ResidentQuest.Event.CRAFT, "minecraft:stick", 20),
                count("cooked", ResidentQuest.Event.COOK, "minecraft:apple", 20),
                count("bought", ResidentQuest.Event.BUY, "minecraft:diamond", 20),
                count("sold", ResidentQuest.Event.SELL, "minecraft:emerald", 20),
                count("used", ResidentQuest.Event.USE, "minecraft:apple", 20),
                count("harvested", ResidentQuest.Event.HARVEST, "minecraft:wheat", 20),
                count("dream_enter", ResidentQuest.Event.DREAM_ENTER, "reverie_dreams:dream_world", 20),
                count("dream_exit", ResidentQuest.Event.DREAM_EXIT, "reverie_dreams:dream_world", 20));
        var quest = new ResidentQuest("生产事件验证", false, Optional.empty(), new ResidentQuest.Group(ResidentQuest.Kind.ALL, goals),
                Optional.empty(), List.of(), List.of(), Map.of(), List.of());
        var original = world.getServer().getResourceManager();
        var pack = original.getResource(FileToIdConverter.json(ResidentDefinition.DIRECTORY).idToFile(ResidentDefinition.PROTOTYPE)).orElseThrow().source();
        var json = ResidentDefinition.CODEC.encodeStart(JsonOps.INSTANCE, ResidentDefinition.prototype()).getOrThrow().getAsJsonObject();
        json.getAsJsonObject("quests").add(id.toString(), ResidentQuest.CODEC.encodeStart(JsonOps.INSTANCE, quest).getOrThrow());
        var path = FileToIdConverter.json(ResidentDefinition.DIRECTORY).idToFile(ResidentDefinition.PROTOTYPE);
        try {
            ResidentDefinition.reload(new TestResource(original, path, new Resource(pack,
                    () -> new ByteArrayInputStream(json.toString().getBytes(StandardCharsets.UTF_8)))));
            ResidentPrototype.disconnect(actor);
            test.assertTrue(new ResidentQuestBook(world.getServer()).accept(actor, id, quest), "production quest accepted");
            ResidentPrototype.join(actor);
            var runtime = ResidentPrototype.get(world.getServer());
            var position = test.absolutePos(new BlockPos(2, 5, 2));
            buildFloor(world, position); actor.snapTo(position.getCenter());
            var input = actor.inventoryMenu.getCraftSlots();
            input.setItem(0, new ItemStack(Items.OAK_PLANKS));
            input.setItem(2, new ItemStack(Items.OAK_PLANKS));
            actor.inventoryMenu.slotsChanged(input);
            var output = actor.inventoryMenu.getResultSlot();
            test.assertTrue(output.getItem().is(Items.STICK) && progress(runtime, actor, id, "crafted") == 0,
                    "crafting preview does not count");
            var crafted = output.remove(4); output.onTake(actor, crafted);
            actor.getInventory().add(crafted);
            test.assertTrue(progress(runtime, actor, id, "crafted") == 4, "actual vanilla crafting counts the produced amount once");

            var villager = EntityType.VILLAGER.create(world, net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
            villager.setPos(actor.position()); world.addFreshEntity(villager); villager.setTradingPlayer(actor);
            var offer = new net.minecraft.world.item.trading.MerchantOffer(new net.minecraft.world.item.trading.ItemCost(Items.EMERALD, 2),
                    new ItemStack(Items.DIAMOND), 8, 0, 0);
            villager.getOffers().clear(); villager.getOffers().add(offer);
            var merchant = new net.minecraft.world.inventory.MerchantMenu(4, actor.getInventory(), villager);
            actor.containerMenu = merchant;
            merchant.getSlot(0).set(new ItemStack(Items.EMERALD, 2));
            test.assertTrue(merchant.getSlot(2).getItem().is(Items.DIAMOND) && progress(runtime, actor, id, "bought") == 0,
                    "trade preview does not count");
            var goods = merchant.getSlot(2).remove(1); merchant.getSlot(2).onTake(actor, goods); actor.getInventory().add(goods);
            test.assertTrue(progress(runtime, actor, id, "bought") == 1 && progress(runtime, actor, id, "sold") == 2
                    && progress(runtime, actor, id, "crafted") == 4, "confirmed trade counts actual payment/output and never counts as crafting");
            actor.closeContainer(); villager.discard();

            actor.getFoodData().setFoodLevel(10);
            new ItemStack(Items.APPLE).finishUsingItem(world, actor);
            test.assertTrue(progress(runtime, actor, id, "used") == 1, "completed food use counts once");
            var cropPosition = position.east(3);
            world.setBlock(cropPosition.below(), Blocks.FARMLAND.defaultBlockState(), Block.UPDATE_CLIENTS);
            world.setBlock(cropPosition, Blocks.WHEAT.defaultBlockState(), Block.UPDATE_CLIENTS);
            test.assertTrue(actor.gameMode.destroyBlock(cropPosition) && progress(runtime, actor, id, "harvested") == 0, "immature crop is excluded");
            world.setBlock(cropPosition, ((net.minecraft.world.level.block.CropBlock) Blocks.WHEAT).getStateForAge(7), Block.UPDATE_CLIENTS);
            test.assertTrue(actor.gameMode.destroyBlock(cropPosition) && progress(runtime, actor, id, "harvested") == 1, "mature crop harvest has player attribution");

            var kitchenPosition = position.west(3);
            world.setBlock(kitchenPosition, cc.thonly.reverie_dreams.registry.content.block.RDKitchenBlocks.MYSTIA_COOKING_POT.get().defaultBlockState(), Block.UPDATE_CLIENTS);
            var kitchen = (cc.thonly.reverie_dreams.block.entity.KitchenwareBlockEntity) world.getBlockEntity(kitchenPosition);
            kitchen.setOutput(new ItemStack(Items.APPLE), 0.0); kitchen.setQuestCooker(actor.getUUID());
            test.assertTrue(progress(runtime, actor, id, "cooked") == 0, "starting cooking does not count as output");
            cc.thonly.reverie_dreams.block.entity.KitchenwareBlockEntity.tick(world, kitchenPosition, kitchen.getBlockState(), kitchen);
            test.assertTrue(progress(runtime, actor, id, "cooked") == 1, "actual kitchen output counts once");
            cc.thonly.reverie_dreams.block.entity.KitchenwareBlockEntity.tick(world, kitchenPosition, kitchen.getBlockState(), kitchen);
            test.assertTrue(progress(runtime, actor, id, "cooked") == 1, "completed cooking does not repeat next tick");

            var dream = world.getServer().getLevel(RDBuiltinLevels.DREAM_WORLD);
            var landing = cc.thonly.reverie_dreams.world.dream.DreamArchipelagoLayout.stationLanding(0, 0);
            var plan = cc.thonly.reverie_dreams.world.dream.DreamArchipelagoLayout.clusterBlocks();
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                var floor = landing.offset(dx, -1, dz);
                dream.setBlock(floor, plan.get(floor), Block.UPDATE_CLIENTS);
                dream.setBlock(floor.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                dream.setBlock(floor.above(2), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            var head = position.south();
            var bed = Blocks.RED_BED.defaultBlockState().setValue(net.minecraft.world.level.block.BedBlock.FACING, net.minecraft.core.Direction.SOUTH);
            world.setBlock(position, bed.setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.FOOT), Block.UPDATE_CLIENTS);
            world.setBlock(head, bed.setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD), Block.UPDATE_CLIENTS);
            test.assertTrue(cc.thonly.reverie_dreams.world.dream.DreamTravel.enter(actor, head)
                    && cc.thonly.reverie_dreams.world.dream.DreamTravel.wake(actor), "native dream travel succeeds in both directions");
            test.assertTrue(progress(runtime, actor, id, "dream_enter") == 1 && progress(runtime, actor, id, "dream_exit") == 1,
                    "only completed dream travel reports enter/exit events");
            ResidentPrototype.disconnect(actor); ResidentPrototype.join(actor);
            test.assertTrue(progress(runtime, actor, id, "crafted") == 4 && progress(runtime, actor, id, "cooked") == 1,
                    "production counters survive cold player archive reload");
        } finally {
            world.getServer().getPlayerList().remove(actor);
            ResidentDefinition.reload(original);
        }
        test.succeed();
    }

    private static ResidentQuest.Count count(String goal, ResidentQuest.Event event, String target, int amount) {
        return new ResidentQuest.Count(Identifier.parse("reverie_dreams:" + goal), event, Identifier.parse(target), false, amount);
    }
    private static int progress(ResidentPrototype runtime, TestPlayer actor, Identifier quest, String goal) {
        return runtime.questProfile(actor).active().get(quest).getOrDefault(Identifier.parse("reverie_dreams:" + goal), 0);
    }

    @GameTest(maxTicks = 200)
    public void settlementSurvivesServerProcessRestart(GameTestHelper test) {
        String mode = System.getProperty("resident.restart", "disabled");
        if (mode.equals("disabled")) { test.succeed(); return; }
        var world = test.getLevel();
        var identity = new GameProfile(UUID.nameUUIDFromBytes("resident-process-restart".getBytes(StandardCharsets.UTF_8)), "RestartProbe");
        var questId = Identifier.parse("reverie_dreams:restart_probe");
        try {
            if (mode.equals("prepare")) {
                var player = connect(world, identity);
                player.snapTo(test.absolutePos(new BlockPos(2, 5, 2)).getCenter());
                for (int slot = 0; slot < 36; slot++) player.getInventory().setItem(slot, new ItemStack(Items.STONE, 64));
                player.getInventory().setItem(0, new ItemStack(Items.APPLE, 4));
                var quest = new ResidentQuest("重启恢复", false, Optional.empty(),
                        new ResidentQuest.Count(TALK, ResidentQuest.Event.INTERACT, ResidentDefinition.PROTOTYPE, false, 1),
                        Optional.empty(), List.of(new ResidentQuest.Reward(Identifier.withDefaultNamespace("emerald"), 4)),
                        List.of(new ResidentQuest.Reward(Identifier.withDefaultNamespace("apple"), 3)), Map.of(), List.of());
                var context = ResidentQuestBook.Context.read(world.getServer(), ResidentQuestProfile.EMPTY, Map.of());
                var settlement = ResidentQuestSettlement.plan(player, questId, quest,
                        ResidentQuestProfile.Stamp.next(null, context.day(), context.tick(), null));
                test.assertTrue(ResidentQuestSettlement.savePlayer(player, ""), "restart baseline player saved");
                ResidentPrototype.disconnect(player);
                world.getServer().getPlayerList().remove(player);
                ResidentFiles.write(ResidentFiles.progress(world.getServer(), identity.id()), ResidentQuestProfile.CODEC,
                        ResidentQuestProfile.EMPTY.withActive(questId, Map.of(TALK, 1)).prepare(settlement),
                        world.registryAccess().createSerializationContext(JsonOps.INSTANCE));
            } else {
                test.assertTrue(mode.equals("verify"), "known restart mode");
                var before = ResidentFiles.read(ResidentFiles.progress(world.getServer(), identity.id()), ResidentQuestProfile.CODEC,
                        world.registryAccess().createSerializationContext(JsonOps.INSTANCE)).orElseThrow();
                test.assertTrue(before.pending().isPresent(), "previous server process left a durable pending transaction");
                var player = connect(world, identity);
                ResidentPrototype.join(player);
                test.assertTrue(readQuestProfile(player).pending().isEmpty(), "new process committed pending transaction");
                test.assertTrue(player.getInventory().getItem(0).getCount() == 1, "restart consumes cost once");
                var plan = before.pending().orElseThrow();
                var rewardLevel = world.getServer().getLevel(plan.origin().dimension());
                var drop = ResidentQuestSettlement.findDrop(rewardLevel, ChunkPos.containing(plan.origin().pos()), plan.drops().getFirst().id());
                test.assertTrue(drop instanceof ItemEntity item && item.getItem().is(Items.EMERALD) && item.getItem().getCount() == 4
                        && drop.position().distanceToSqr(plan.position()) < 0.01 && !ResidentPrototype.lockedReward((ItemEntity) drop),
                        "restart creates exactly one unlocked reward at the durable origin, including hidden sections");
                ResidentPrototype.disconnect(player);
                ResidentPrototype.join(player);
                test.assertTrue(ResidentQuestSettlement.findDrop(rewardLevel, ChunkPos.containing(plan.origin().pos()), drop.getUUID()) == drop,
                        "recovery after restart retains the same reward entity");
                world.getServer().getPlayerList().remove(player);
            }
            test.succeed();
        } catch (IOException failure) { throw new IllegalStateException(failure); }
    }

    @GameTest
    public void residentDefinitionRejectsInvalidContent(GameTestHelper test) {
        var definition = ResidentDefinition.prototype();
        test.assertTrue(definition != null, "datagen definition loaded with a registered pattern");
        var encoded = ResidentDefinition.CODEC.encodeStart(JsonOps.INSTANCE, definition).getOrThrow().getAsJsonObject();
        test.assertTrue(ResidentDefinition.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow().equals(definition),
                "generated definition round-trips through the shared codec");
        var invalidRadius = encoded.deepCopy();
        invalidRadius.addProperty("walk_radius", 9);
        test.assertTrue(ResidentDefinition.CODEC.parse(JsonOps.INSTANCE, invalidRadius).error().isPresent(),
                "invalid movement radius is rejected");
        var invalidDialogue = encoded.deepCopy();
        invalidDialogue.getAsJsonObject("dialogue").remove("ready");
        test.assertTrue(ResidentDefinition.CODEC.parse(JsonOps.INSTANCE, invalidDialogue).error().isPresent(),
                "missing quest dialogue is rejected");
        var noTrial = encoded.deepCopy();
        noTrial.remove("trial");
        noTrial.getAsJsonObject("dialogue").getAsJsonObject("rewarded").remove("action");
        noTrial.getAsJsonObject("dialogue").getAsJsonObject("cleared").remove("action");
        test.assertTrue(ResidentDefinition.CODEC.parse(JsonOps.INSTANCE, noTrial).getOrThrow().trial().isEmpty(),
                "a resident definition can omit challenges and their buttons");
        test.succeed();
    }

    @GameTest
    public void questGameCalendarAndDefinitionBounds(GameTestHelper test) {
        var definition = ResidentDefinition.CODEC.encodeStart(JsonOps.INSTANCE, ResidentDefinition.prototype())
                .getOrThrow().getAsJsonObject();
        var quest = definition.getAsJsonObject("quests").getAsJsonObject(ResidentDefinition.PROTOTYPE.toString());
        var objective = quest.get("objectives");
        for (int index = 0; index < 10; index++) {
            var group = new JsonObject();
            group.addProperty("type", "all");
            var children = new com.google.gson.JsonArray();
            children.add(objective);
            group.add("children", children);
            objective = group;
        }
        quest.add("objectives", objective);
        test.assertTrue(ResidentDefinition.CODEC.parse(JsonOps.INSTANCE, definition).error().isPresent(),
                "excessively deep groups are rejected");
        var stamp = new ResidentQuestProfile.Stamp(Optional.of(6L), Optional.of(100L));
        var profile = ResidentQuestProfile.EMPTY.complete(COLLECTION, stamp, false);
        var sameDay = new ResidentQuestBook.Context(profile, Map.of(), 6, 104);
        var nextWeek = new ResidentQuestBook.Context(profile, Map.of(), 7, 105);
        var earlierStamp = new ResidentQuestProfile.Stamp(Optional.of(5L), Optional.of(90L));
        var sameWeek = new ResidentQuestBook.Context(ResidentQuestProfile.EMPTY.complete(COLLECTION, earlierStamp, false), Map.of(), 6, 104);
        var today = new ResidentQuest.Completed(COLLECTION, ResidentQuest.Period.TODAY, true);
        var week = new ResidentQuest.Completed(COLLECTION, ResidentQuest.Period.WEEK, true);
        var interval = new ResidentQuest.Cooldown(COLLECTION, 5);
        test.assertTrue(today.test(sameDay) && !today.test(nextWeek) && !today.test(sameWeek),
                "daily completion follows the game day");
        test.assertTrue(week.test(sameDay) && !week.test(nextWeek) && week.test(sameWeek),
                "weekly completion follows seven game days");
        test.assertTrue(!interval.test(sameDay) && interval.test(nextWeek), "cooldown expires on the requested game tick");
        test.succeed();
    }

    @GameTest
    public void periodicLimitsUseTheSharedGameClock(GameTestHelper test) {
        var world = test.getLevel();
        var server = world.getServer();
        var clock = server.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.WORLD_CLOCK)
                .getOrThrow(net.minecraft.world.clock.WorldClocks.OVERWORLD);
        long previous = server.overworld().getOverworldClockTime();
        var player = connect(world, profile("Periods"));
        var book = new ResidentQuestBook(server);
        var id = Identifier.parse("reverie_dreams:test_periodic");
        var quest = ResidentQuest.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("""
                {"title":"周期测试","repeatable":true,
                 "objectives":{"type":"quest_completed","quest":"reverie_dreams:prototype","expected":false},
                 "limits":[{"period":"today","amount":2},{"period":"week","amount":3}]}
                """)).getOrThrow();
        try {
            server.clockManager().setTotalTicks(clock, 0);
            for (int run = 0; run < 2; run++) {
                test.assertTrue(book.accept(player, id, quest) && book.complete(player, id, quest), "daily run " + run + " settles");
            }
            test.assertTrue(!book.canAccept(player, id, quest), "same-game-day limit is enforced");
            server.clockManager().setTotalTicks(clock, 24000);
            test.assertTrue(book.accept(player, id, quest) && book.complete(player, id, quest), "next game day reopens daily quota");
            server.clockManager().setTotalTicks(clock, 48000);
            test.assertTrue(!book.canAccept(player, id, quest), "new day still observes the shared weekly cap");
            server.clockManager().setTotalTicks(clock, 168000);
            test.assertTrue(book.accept(player, id, quest) && book.complete(player, id, quest), "seven game days reopen weekly quota");
            book.disconnect(player);
            test.assertTrue(book.load(player).completed().get(id).total() == 4, "repeat totals survive cold archive loading");
        } finally {
            server.clockManager().setTotalTicks(clock, previous);
            server.getPlayerList().remove(player);
        }
        test.succeed();
    }

    @GameTest(padding = 8, maxTicks = 720)
    public void stationSurvivesRemovalAndKeepsPlayerArchivesSeparate(GameTestHelper test) {
        ServerLevel world = test.getLevel();
        BlockPos site = test.absolutePos(new BlockPos(2, 5, 2));
        buildFloor(world, site);
        test.assertTrue(ResidentStation.place(world, site), "first station is placed");
        test.assertTrue(!ResidentStation.place(world, site.east()), "a second station is rejected");
        var server = world.getServer();
        var runtime = ResidentPrototype.get(server);
        BlockPos distantSite = new BlockPos(2056, 85, 2056);
        ChunkPos distantChunk = ChunkPos.containing(distantSite);
        UUID identity = ResidentStation.instanceId(world);
        test.startSequence()
                .thenWaitUntil(() -> test.assertTrue(resident(world) != null, "chunks finish loading before residents spawn"))
                .thenExecute(() -> {
                    ResidentEntity entity = resident(world);
                    test.assertTrue(!entity.isAttackable() && !entity.hurtServer(world, world.damageSources().genericKill(), 1000),
                            "resident rejects damage");
                    entity.setDeltaMovement(Vec3.ZERO);
                    entity.knockback(20, 1, 0);
                    test.assertTrue(entity.getDeltaMovement().equals(Vec3.ZERO), "resident rejects knockback");
                    entity.setPos(Vec3.atBottomCenterOf(site.west(6)));
                    entity.tick();
                    test.assertTrue(ResidentStation.contains(site, entity.blockPosition(), 2), "resident returns when displaced");
                    entity.discard();
                    test.assertTrue(resident(world) == null, "resident is absent after discard");
                })
                .thenWaitUntil(() -> test.assertTrue(resident(world) != null, "station restores its resident with the same UUID"))
                .thenExecuteAfter(80, () -> {
                    ResidentEntity entity = resident(world);
                    test.assertTrue(ResidentStation.contains(site, entity.blockPosition(), 2), "normal AI stays inside the station area");
                    ResidentStation.ensureResident(world);
                    test.assertTrue(world.getEntitiesOfClass(ResidentEntity.class, new AABB(site).inflate(7)).size() == 1,
                            "repair is idempotent");

                    var first = connect(world, profile("ResidentA"));
                    var second = connect(world, profile("ResidentB"));
                    first.snapTo(entity.position().add(-1, 0, 0));
                    second.snapTo(entity.position().add(0, 0, 1));
                    var unavailableAtRange = open(first, entity);
                    first.snapTo(Vec3.atBottomCenterOf(site.east(7)));
                    first.connection.handleCustomClickAction(unavailableAtRange);
                    test.assertTrue(runtime.progress(first) == Progress.AVAILABLE, "an out-of-range dialogue packet cannot accept a quest");
                    first.snapTo(entity.position().add(-1, 0, 0));
                    var accept = open(first, entity);
                    second.connection.handleCustomClickAction(accept);
                    test.assertTrue(runtime.progress(second) == Progress.AVAILABLE, "another player cannot submit the dialogue token");
                    first.connection.handleCustomClickAction(accept);
                    first.connection.handleCustomClickAction(accept);
                    test.assertTrue(runtime.progress(first) == Progress.ACTIVE, "valid packet accepts once");
                    runtime.checkVisit(first);
                    test.assertTrue(runtime.progress(first) == Progress.ACTIVE, "acceptance alone does not satisfy the visit condition");
                    first.snapTo(Vec3.atBottomCenterOf(site.offset(ResidentDefinition.prototype().visitOffset())));
                    runtime.checkVisit(first);
                    test.assertTrue(runtime.progress(first) == Progress.READY, "the configured observation point completes the objective");
                    first.snapTo(entity.position().add(-1, 0, 0));
                    var claim = open(first, entity);
                    first.connection.handleCustomClickAction(claim);
                    first.connection.handleCustomClickAction(claim);
                    test.assertTrue(runtime.progress(first) == Progress.REWARDED, "turn-in unlocks the trial once");
                    ResidentPrototype.disconnect(first);
                    test.assertTrue(runtime.progress(first) == Progress.REWARDED, "cold archive read restores the reward");
                    test.assertTrue(!Files.exists(ResidentFiles.progress(server, second.getUUID())), "idle players have no progress file");

                    var npcTag = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, world.registryAccess());
                    var playerTag = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, world.registryAccess());
                    entity.saveWithoutId(npcTag);
                    first.saveWithoutId(playerTag);
                    test.assertTrue(npcTag.buildResult().getStringOr("station", "").equals(ResidentDefinition.PROTOTYPE.toString()),
                            "entity serializes its station identity");
                    test.assertTrue(!npcTag.buildResult().toString().contains(first.getStringUUID())
                                    && !playerTag.buildResult().contains("station"), "progress stays outside entity and vanilla player tags");
                    exerciseAdditionalQuests(test, world, entity, first, second);
                    test.assertTrue(ResidentStation.remove(world), "explicit removal deletes the station");
                    ResidentStation.ensureResident(world);
                    test.assertTrue(resident(world) == null, "explicitly removed station stays empty");
                    server.getPlayerList().remove(first);
                    server.getPlayerList().remove(second);
                    world.setChunkForced(distantChunk.x(), distantChunk.z(), true);
                    // Generate the isolated fixture before waiting for its entity storage.
                    world.getChunk(distantChunk.x(), distantChunk.z());
                })
                .thenWaitUntil(() -> test.assertTrue(world.areEntitiesLoaded(distantChunk.pack()), "isolated chunk is loaded"))
                .thenExecute(() -> {
                    buildFloor(world, distantSite);
                    test.assertTrue(ResidentStation.place(world, distantSite), "station can be placed again after removal");
                })
                .thenWaitUntil(() -> test.assertTrue(resident(world) != null, "distant station spawned"))
                .thenExecute(() -> world.setChunkForced(distantChunk.x(), distantChunk.z(), false))
                .thenWaitUntil(() -> test.assertTrue(!world.areEntitiesLoaded(distantChunk.pack()) && resident(world) == null,
                        "distant station leaves memory as its chunk unloads"))
                .thenExecute(() -> {
                    ResidentStation.ensureResident(world);
                    test.assertTrue(resident(world) == null && !world.areEntitiesLoaded(distantChunk.pack()),
                            "station repair does not load an inactive chunk");
                    world.setChunkForced(distantChunk.x(), distantChunk.z(), true);
                })
                .thenWaitUntil(() -> test.assertTrue(resident(world) != null, "station returns after the chunk loads again"))
                .thenExecuteAfter(25, () -> {
                    test.assertTrue(resident(world).getUUID().equals(identity)
                                    && world.getEntitiesOfClass(ResidentEntity.class, new AABB(distantSite).inflate(7)).size() == 1,
                            "chunk reload retains the stable resident identity without duplicating the entity");
                    ResidentStation.remove(world);
                    world.setChunkForced(distantChunk.x(), distantChunk.z(), false);
                })
                .thenSucceed();
    }

    @GameTest(padding = 8, maxTicks = 440)
    public void concurrentArenasReturnPlayersAfterWinLossAndDisconnect(GameTestHelper test) throws IOException {
        ServerLevel world = test.getLevel();
        var server = world.getServer();
        ServerLevel arena = server.getLevel(RDBuiltinLevels.NPC_PROTOTYPE_ARENA);
        test.assertTrue(arena != null, "dedicated arena dimension loaded");
        BlockPos origin = test.absolutePos(new BlockPos(2, 5, 2));
        buildFloor(world, origin);
        var first = connect(world, profile("TrialA"));
        var second = connect(world, profile("TrialB"));
        first.snapTo(Vec3.atBottomCenterOf(origin));
        second.snapTo(Vec3.atBottomCenterOf(origin.east(2)));
        ResidentFiles.write(ResidentFiles.progress(server, first.getUUID()), Progress.CODEC, Progress.REWARDED);
        ResidentFiles.write(ResidentFiles.progress(server, second.getUUID()), Progress.CODEC, Progress.REWARDED);
        ResidentPrototype.disconnect(first);
        ResidentPrototype.disconnect(second);
        var runtime = ResidentPrototype.get(server);
        test.assertTrue(runtime.applyChoice(first, Progress.REWARDED), "unlocked player starts a trial");
        test.assertTrue(!runtime.applyChoice(first, Progress.REWARDED), "the same player cannot start a second trial");
        test.assertTrue(runtime.applyChoice(second, Progress.REWARDED), "a second player starts concurrently");
        test.assertTrue(first.level() == arena && second.level() == arena
                && first.distanceToSqr(second) > 32 * 32, "players enter independent cells");
        BlockPos firstFloor = first.blockPosition().below();
        BlockPos secondFloor = second.blockPosition().below();
        test.assertTrue(arena.getBlockState(firstFloor).is(Blocks.SMOOTH_STONE)
                && arena.getBlockState(secondFloor).is(Blocks.SMOOTH_STONE), "each cell is built before teleporting");
        var firstTargets = arena.getEntitiesOfClass(ArmorStand.class, new AABB(first.blockPosition()).inflate(8),
                target -> target.getType() == RDEntityTypes.NPC_PROTOTYPE_TARGET.get());
        test.assertTrue(firstTargets.size() == 1, "the first cell contains one practice target");
        // A winning fixture need not dodge projectiles. The other player explicitly exercises lethal damage.
        first.setInvulnerable(true);
        second.hasChangedDimension();
        second.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        float health = second.getHealth();
        second.hurtServer(arena, arena.damageSources().mobAttack(firstTargets.getFirst()), 4);
        test.assertTrue(second.getHealth() == health, "an opponent cannot damage a player in a different round");
        second.hurtServer(arena, arena.damageSources().generic(), 1000);
        AABB firstCell = new AABB(firstFloor).inflate(16);
        var sawProjectiles = new AtomicBoolean();
        test.onEachTick(() -> {
            if (!sawProjectiles.get() && !arena.getEntitiesOfClass(BaseDanmakuEntity.class, firstCell).isEmpty()) {
                sawProjectiles.set(true);
            }
        });
        test.startSequence()
                .thenWaitUntil(() -> test.assertTrue(second.level() == world, "lethal damage returns the player"))
                .thenExecute(() -> {
                    test.assertTrue(second.isAlive() && runtime.progress(second) == Progress.REWARDED, "loss keeps the player alive without granting a clear");
                    test.assertTrue(arena.getBlockState(secondFloor).isAir(), "losing cell is cleared");
                    test.assertTrue(runtime.applyChoice(second, Progress.REWARDED), "the player may retry after a loss");
                    ResidentPrototype.disconnect(second);
                    server.getPlayerList().remove(second);
                })
                .thenExecuteAfter(25, () -> {
                    var reconnected = connect(world, second.getGameProfile());
                    test.assertTrue(reconnected.level() == arena, "login restores the saved arena location before recovery");
                })
                .thenWaitUntil(() -> {
                    var reconnected = server.getPlayerList().getPlayer(second.getUUID());
                    test.assertTrue(reconnected != null && reconnected.level() == world, "interrupted trial returns on login");
                    test.assertTrue(runtime.progress(reconnected) == Progress.REWARDED, "interrupted trial leaves progress unchanged");
                })
                .thenExecute(() -> {
                    var reconnected = server.getPlayerList().getPlayer(second.getUUID());
                    test.assertTrue(runtime.applyChoice(reconnected, Progress.REWARDED), "reconnected player can retry");
                    server.getCommands().performPrefixedCommand(reconnected.createCommandSourceStack(), "touhou challenge leave");
                    test.assertTrue(reconnected.level() == world && runtime.progress(reconnected) == Progress.REWARDED,
                            "exit command returns an ordinary player without marking a win");
                })
                .thenWaitUntil(() -> test.assertTrue(first.level() == world, "survival timer returns the winning player"))
                .thenExecute(() -> {
                    test.assertTrue(sawProjectiles.get(), "the configured pattern produced live projectiles before the timer ended");
                    test.assertTrue(runtime.progress(first) == Progress.CLEARED, "win persisted for the winning player");
                    test.assertTrue(arena.getBlockState(firstFloor).isAir(), "winning cell is cleared");
                    test.assertTrue(arena.getEntitiesOfClass(BaseDanmakuEntity.class, firstCell).isEmpty(),
                            "owned trial projectiles are removed after the round");
                    test.assertTrue(ResidentStation.contains(origin, first.blockPosition(), 1), "winner returns to the safe origin");
                    test.assertTrue(runtime.applyChoice(first, Progress.CLEARED), "a winner can start another practice round");
                    ResidentPrototype.stop(server);
                })
                .thenWaitUntil(() -> {
                    test.assertTrue(first.level() == world, "arena runtime reload restores an interrupted player");
                    test.assertTrue(ResidentPrototype.get(server).progress(first) == Progress.CLEARED,
                            "cold reload retains the previously won trial");
                })
                .thenExecute(() -> {
                    server.getPlayerList().remove(first);
                    server.getPlayerList().remove(server.getPlayerList().getPlayer(second.getUUID()));
                })
                .thenSucceed();
    }

    private static ResidentEntity resident(ServerLevel world) {
        return (ResidentEntity) world.getEntity(ResidentStation.instanceId(world));
    }

    private static void buildFloor(ServerLevel world, BlockPos site) {
        for (BlockPos block : BlockPos.betweenClosed(site.offset(-8, -1, -4), site.offset(8, -1, 4))) {
            world.setBlock(block, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private static GameProfile profile(String name) {
        return new GameProfile(UUID.randomUUID(), name);
    }

    private static void exerciseAdditionalQuests(GameTestHelper test, ServerLevel world, ResidentEntity entity,
                                                TestPlayer first, TestPlayer second) {
        var server = world.getServer();
        var original = server.getResourceManager();
        var definition = ResidentDefinition.CODEC.encodeStart(JsonOps.INSTANCE, ResidentDefinition.prototype())
                .getOrThrow().getAsJsonObject();
        var quests = definition.getAsJsonObject("quests");
        var extra = JsonParser.parseString("""
                {
                  "reverie_dreams:test_collection": {
                    "title": "系统采集测试",
                    "repeatable": true,
                    "accept_when": {"type":"quest_completed","quest":"reverie_dreams:test_collection","period":"today","expected":false},
                    "objectives": {"type":"all","children":[
                      {"type":"any","children":[
                        {"type":"count","id":"reverie_dreams:test_zombie","event":"kill","target":"minecraft:zombie","amount":1},
                        {"type":"count","id":"reverie_dreams:test_apples","event":"obtain","target":"minecraft:apple","amount":5}
                      ]},
                      {"type":"count","id":"reverie_dreams:test_talk","event":"interact","target":"reverie_dreams:prototype","amount":1}
                    ]},
                    "rewards":[{"item":"minecraft:emerald","amount":4}]
                  },
                  "reverie_dreams:test_keep_count": {
                    "title": "系统并行测试",
                    "objectives":{"type":"count","id":"reverie_dreams:test_apples","event":"obtain","target":"minecraft:apple","amount":30}
                  }
                }
                """).getAsJsonObject();
        extra.entrySet().forEach(entry -> quests.add(entry.getKey(), entry.getValue()));
        var path = FileToIdConverter.json(ResidentDefinition.DIRECTORY).idToFile(ResidentDefinition.PROTOTYPE);
        var pack = original.getResource(path).orElseThrow().source();
        try {
            ResidentDefinition.reload(new TestResource(original, path, new Resource(pack,
                    () -> new ByteArrayInputStream(definition.toString().getBytes(StandardCharsets.UTF_8)))));
            var acceptedDefinition = ResidentDefinition.prototype();
            var objective = acceptedDefinition.quests().get(COLLECTION).objectives();
            for (int mask = 0; mask < 8; mask++) {
                boolean killed = (mask & 1) != 0;
                boolean obtained = (mask & 2) != 0;
                boolean spoke = (mask & 4) != 0;
                var counts = Map.of(ZOMBIE, killed ? 1 : 0, APPLES, obtained ? 5 : 0, TALK, spoke ? 1 : 0);
                var context = new ResidentQuestBook.Context(ResidentQuestProfile.EMPTY, counts, 1, 1);
                test.assertTrue(objective.test(context) == ((killed || obtained) && spoke), "nested condition truth table row " + mask);
            }
            var invalid = definition.deepCopy();
            invalid.getAsJsonObject("quests").getAsJsonObject(COLLECTION.toString())
                    .getAsJsonObject("accept_when").addProperty("quest", "reverie_dreams:missing_test_quest");
            try {
                ResidentDefinition.reload(new TestResource(original, path, new Resource(pack,
                        () -> new ByteArrayInputStream(invalid.toString().getBytes(StandardCharsets.UTF_8)))));
                test.fail("invalid reload replaced the quest definitions");
            } catch (IllegalStateException expected) {
                test.assertTrue(ResidentDefinition.prototype() == acceptedDefinition, "failed reload keeps valid definitions");
            }

            first.connection.handleCustomClickAction(open(first, entity, "接取 系统并行测试"));
            first.connection.handleCustomClickAction(open(first, entity, "接取 系统采集测试"));
            var container = new SimpleContainer(27);
            container.setItem(0, new ItemStack(Items.APPLE, 2));
            var menu = ChestMenu.threeRows(42, first.getInventory(), container);
            first.containerMenu = menu;
            menu.clicked(0, 0, ContainerInput.PICKUP, first);
            menu.clicked(27, 0, ContainerInput.PICKUP, first);
            menu.clicked(27, 0, ContainerInput.PICKUP, first);
            menu.clicked(28, 0, ContainerInput.PICKUP, first);
            first.containerMenu = first.inventoryMenu;
            new ItemEntity(world, first.getX(), first.getY(), first.getZ(), new ItemStack(Items.APPLE)).playerTouch(first);
            ResidentPrototype.disconnect(first);
            var saved = readQuestProfile(first);
            test.assertTrue(saved.active().get(COLLECTION).get(APPLES) == 3 && saved.active().get(KEEP_COUNT).get(APPLES) == 3,
                    "container transfer and item pickup count once, while rearrangement changes no counts");
            ResidentPrototype.join(first);
            first.connection.handleCustomClickAction(open(first, entity, "放弃 系统采集测试"));
            saved = readQuestProfile(first);
            test.assertTrue(!saved.active().containsKey(COLLECTION) && saved.active().get(KEEP_COUNT).get(APPLES) == 3,
                    "abandon removes only its own persisted counters");
            first.connection.handleCustomClickAction(open(first, entity, "接取 系统采集测试"));
            test.assertTrue(readQuestProfile(first).active().get(COLLECTION).isEmpty(), "reaccept starts with no old-count credit");
            var removed = first.getInventory().removeItem(10, 1);
            test.assertTrue(removed.is(Items.APPLE), "one acquired apple is removed from the inventory");
            new ItemEntity(world, first.getX(), first.getY(), first.getZ(), removed).playerTouch(first);
            first.getInventory().add(new ItemStack(Items.APPLE, 4));
            first.getInventory().setSelectedSlot(8);
            var claim = open(first, entity, "交付 系统采集测试");
            for (int slot = 0; slot < 36; slot++) {
                first.getInventory().setItem(slot, new ItemStack(Items.STONE, 64));
            }
            first.getInventory().setItem(0, new ItemStack(Items.EMERALD, 62));
            first.connection.handleCustomClickAction(claim);
            first.connection.handleCustomClickAction(claim);
            saved = readQuestProfile(first);
            test.assertTrue(saved.completed().containsKey(COLLECTION) && first.getInventory().getItem(0).getCount() == 64,
                    "the acquisition route completes once and fills the existing reward stack");
            test.assertTrue(emeraldsAtFeet(world, first) == 2, "only the uninserted remainder drops exactly at the player's feet");
            test.assertTrue(first.dialog.actions().stream().noneMatch(button -> button.button().label().getString().equals("接取 系统采集测试")),
                    "same-game-day completion suppresses repeat acceptance");

            second.connection.handleCustomClickAction(open(second, entity, "接取 系统采集测试"));
            var zombie = new net.minecraft.world.entity.monster.zombie.Zombie(EntityType.ZOMBIE, world);
            zombie.snapTo(second.position().add(1, 0, 0));
            world.addFreshEntity(zombie);
            zombie.hurtServer(world, world.damageSources().playerAttack(second), 1000);
            var fullClaim = open(second, entity, "交付 系统采集测试");
            for (int slot = 0; slot < 36; slot++) {
                second.getInventory().setItem(slot, new ItemStack(Items.STONE, 64));
            }
            second.connection.handleCustomClickAction(fullClaim);
            test.assertTrue(readQuestProfile(second).completed().containsKey(COLLECTION),
                    "real player-attributed kill can satisfy the other branch for a different player");
            test.assertTrue(second.getInventory().countItem(Items.EMERALD) == 0 && emeraldsAtFeet(world, second) == 4,
                    "a completely full inventory drops the entire reward exactly at the player's feet");
            exercisePhaseTwo(test, world, entity, first, definition, original, path, pack);
        } finally {
            ResidentDefinition.reload(original);
        }
    }

    private static void exercisePhaseTwo(GameTestHelper test, ServerLevel world, ResidentEntity entity, TestPlayer player,
                                         JsonObject definition, ResourceManager original, Identifier path, PackResources pack) {
        var deliveryId = Identifier.parse("reverie_dreams:test_delivery");
        var successorId = Identifier.parse("reverie_dreams:test_successor");
        var north = Identifier.parse("reverie_dreams:north");
        var extra = JsonParser.parseString("""
                {
                  "reverie_dreams:test_delivery": {
                    "title":"系统交物测试", "repeatable":true,
                    "objectives":{"type":"count","id":"reverie_dreams:test_talk","event":"interact","target":"reverie_dreams:prototype","amount":1},
                    "costs":[{"item":"minecraft:apple","amount":3}],
                    "rewards":[{"item":"minecraft:emerald","amount":4}],
                    "branches":{"reverie_dreams:north":"选择北线","reverie_dreams:south":"选择南线"},
                    "limits":[{"period":"today","amount":2},{"period":"week","amount":3}]
                  },
                  "reverie_dreams:test_successor": {
                    "title":"系统前置测试",
                    "accept_when":{"type":"all","children":[
                      {"type":"quest_completed","quest":"reverie_dreams:test_delivery"},
                      {"type":"branch","quest":"reverie_dreams:test_delivery","value":"reverie_dreams:north"}
                    ]},
                    "objectives":{"type":"count","id":"reverie_dreams:test_talk","event":"interact","target":"reverie_dreams:prototype","amount":1}
                  },
                  "reverie_dreams:test_reward_count": {
                    "title":"系统奖励计数测试",
                    "objectives":{"type":"count","id":"reverie_dreams:test_emeralds","event":"obtain","target":"minecraft:emerald","amount":20}
                  }
                }
                """).getAsJsonObject();
        extra.entrySet().forEach(entry -> definition.getAsJsonObject("quests").add(entry.getKey(), entry.getValue()));
        ResidentDefinition.reload(new TestResource(original, path, new Resource(pack,
                () -> new ByteArrayInputStream(definition.toString().getBytes(StandardCharsets.UTF_8)))));
        for (int slot = 0; slot < 36; slot++) player.getInventory().setItem(slot, ItemStack.EMPTY);
        player.connection.handleCustomClickAction(open(player, entity, "接取 系统奖励计数测试"));
        player.connection.handleCustomClickAction(open(player, entity, "接取 系统交物测试"));
        player.connection.handleCustomClickAction(open(player, entity, "选择北线"));
        test.assertTrue(readQuestProfile(player).choices().get(deliveryId).equals(north), "branch choice persists");
        entity.mobInteract(player, InteractionHand.MAIN_HAND);
        test.assertTrue(player.dialog.actions().stream().noneMatch(button -> button.button().label().getString().equals("选择南线")),
                "the chosen branch cannot be switched by reopening the menu");
        test.assertTrue(player.dialog.actions().stream().noneMatch(button -> button.button().label().getString().equals("接取 系统前置测试")),
                "unfinished predecessor does not unlock the successor");
        player.getInventory().add(new ItemStack(Items.APPLE, 2));
        entity.mobInteract(player, InteractionHand.MAIN_HAND);
        test.assertTrue(player.dialog.actions().stream().noneMatch(button -> button.button().label().getString().equals("交付 系统交物测试")),
                "insufficient materials cannot be submitted");
        player.getInventory().add(new ItemStack(Items.APPLE));
        player.getInventory().setSelectedSlot(8);
        var staleTurnIn = open(player, entity, "交付 系统交物测试");
        player.getInventory().removeItem(0, 1);
        player.connection.handleCustomClickAction(staleTurnIn);
        test.assertTrue(!readQuestProfile(player).completed().containsKey(deliveryId), "materials are rechecked at actual submission");
        player.getInventory().add(new ItemStack(Items.APPLE));
        var successfulTurnIn = open(player, entity, "交付 系统交物测试");
        player.connection.handleCustomClickAction(successfulTurnIn);
        player.connection.handleCustomClickAction(successfulTurnIn);
        var profile = readQuestProfile(player);
        test.assertTrue(profile.completed().get(deliveryId).branch().orElseThrow().equals(north)
                        && player.getInventory().countItem(Items.APPLE) == 0 && player.getInventory().countItem(Items.EMERALD) == 4,
                "submission consumes materials once, grants the reward once and keeps the story branch");
        test.assertTrue(profile.active().get(Identifier.parse("reverie_dreams:test_reward_count"))
                        .get(Identifier.parse("reverie_dreams:test_emeralds")) == 4,
                "reward acquisition advances another active quest exactly once");
        player.connection.handleCustomClickAction(open(player, entity, "接取 系统前置测试"));
        test.assertTrue(readQuestProfile(player).active().containsKey(successorId), "completed branch unlocks the successor");
        player.connection.handleCustomClickAction(open(player, entity, "接取 系统交物测试"));
        player.connection.handleCustomClickAction(open(player, entity, "选择南线"));
        profile = readQuestProfile(player);
        var branchContext = ResidentQuestBook.Context.read(world.getServer(), profile, Map.of());
        test.assertTrue(new ResidentQuest.Branch(deliveryId, north, true, false).test(branchContext)
                        && new ResidentQuest.Branch(deliveryId, Identifier.parse("reverie_dreams:south"), true, true).test(branchContext),
                "historical branch and current attempt remain distinct");
        player.connection.handleCustomClickAction(open(player, entity, "放弃 系统交物测试"));
        profile = readQuestProfile(player);
        test.assertTrue(!profile.active().containsKey(deliveryId) && !profile.choices().containsKey(deliveryId)
                        && profile.active().containsKey(successorId) && profile.completed().get(deliveryId).branch().orElseThrow().equals(north),
                "abandon clears current attempt and choice while retaining other tasks and completed story");
        exerciseRecoveryCheckpoints(test, world);
    }

    private static void exerciseRecoveryCheckpoints(GameTestHelper test, ServerLevel world) {
        var questId = Identifier.parse("reverie_dreams:test_recovery");
        var questJson = JsonParser.parseString("""
                {"title":"恢复测试","objectives":{"type":"count","id":"reverie_dreams:test_talk","event":"interact","target":"reverie_dreams:prototype","amount":1},
                 "costs":[{"item":"minecraft:apple","amount":3}], "rewards":[{"item":"minecraft:emerald","amount":4}]}
                """);
        var quest = ResidentQuest.CODEC.parse(JsonOps.INSTANCE, questJson).getOrThrow();
        for (int checkpoint = 0; checkpoint < 4; checkpoint++) {
            var player = connect(world, profile("Recover" + checkpoint));
            player.snapTo(test.absolutePos(new BlockPos(2 + checkpoint * 3, 6, 2)).getCenter());
            for (int slot = 0; slot < 36; slot++) player.getInventory().setItem(slot, new ItemStack(Items.STONE, 64));
            player.getInventory().setItem(0, new ItemStack(Items.APPLE, 4));
            var sword = new ItemStack(Items.DIAMOND_SWORD);
            sword.enchant(world.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                    .getOrThrow(net.minecraft.world.item.enchantment.Enchantments.SHARPNESS), 3);
            sword.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal("recovery component probe"));
            player.getInventory().setItem(35, sword.copy());
            try {
                var beforeReceipt = ((ResidentQuestReceipt) (Object) player).reverieDreams$questReceipt();
                test.assertTrue(ResidentQuestSettlement.savePlayer(player, beforeReceipt), "pre-delivery inventory is durable");
                var before = world.getServer().getPlayerList().loadPlayerData(new NameAndId(player.getGameProfile())).orElseThrow();
                var empty = ResidentQuestProfile.EMPTY.withActive(questId, Map.of(TALK, 1));
                var context = ResidentQuestBook.Context.read(world.getServer(), empty, Map.of());
                var stamp = ResidentQuestProfile.Stamp.next(null, context.day(), context.tick(), null);
                var settlement = ResidentQuestSettlement.plan(player, questId, quest, stamp);
                ResidentFiles.write(ResidentFiles.progress(world.getServer(), player.getUUID()), ResidentQuestProfile.CODEC, empty.prepare(settlement),
                        world.registryAccess().createSerializationContext(JsonOps.INSTANCE));
                if (checkpoint >= 1) {
                    for (int slot = 0; slot < settlement.slots().size(); slot++) player.getInventory().setItem(slot, settlement.slots().get(slot).copy());
                    ((ResidentQuestReceipt) (Object) player).reverieDreams$questReceipt(settlement.id().toString());
                    if (checkpoint == 1) player.load(TagValueInput.create(ProblemReporter.DISCARDING, world.registryAccess(), before));
                    else test.assertTrue(ResidentQuestSettlement.savePlayer(player, settlement.id().toString()), "post-inventory checkpoint is durable");
                }
                if (checkpoint == 3) {
                    ResidentPrototype.disconnect(player);
                    test.assertTrue(settlement.deliver(player), "drop checkpoint is durable");
                    var drop = (ItemEntity) world.getEntity(settlement.drops().getFirst().id());
                    test.assertTrue(ResidentPrototype.lockedReward(drop), "uncommitted reward stays locked");
                    var frozen = drop.position();
                    drop.setDeltaMovement(2, -1, 0);
                    drop.tick();
                    test.assertTrue(drop.position().equals(frozen), "pending reward cannot move out of its durable chunk");
                    drop.setDeltaMovement(0, 0, 0);
                    var hopper = new SimpleContainer(5);
                    test.assertTrue(!net.minecraft.world.level.block.entity.HopperBlockEntity.addItem(hopper, drop)
                                    && hopper.isEmpty(), "hopper cannot steal uncommitted delivery");
                    drop.playerTouch(player);
                    test.assertTrue(drop.isAlive(), "player cannot consume an uncommitted delivery");
                }
                ResidentPrototype.disconnect(player);
                ResidentPrototype.join(player);
                var recovered = readQuestProfile(player);
                test.assertTrue(recovered.pending().isEmpty() && recovered.completed().containsKey(questId),
                        "recovery completes checkpoint " + checkpoint + " even after definition removal");
                test.assertTrue(player.getInventory().getItem(0).is(Items.APPLE) && player.getInventory().getItem(0).getCount() == 1,
                        "costs applied exactly once at checkpoint " + checkpoint);
                test.assertTrue(ItemStack.isSameItemSameComponents(sword, player.getInventory().getItem(35)),
                        "registry components and custom name survive recovery checkpoint " + checkpoint);
                test.assertTrue(emeraldsAtFeet(world, player) == 4, "one complete drop at checkpoint " + checkpoint);
                ResidentPrototype.disconnect(player);
                ResidentPrototype.join(player);
                test.assertTrue(emeraldsAtFeet(world, player) == 4, "repeated cold recovery grants no duplicate");
                var drop = (ItemEntity) world.getEntity(settlement.drops().getFirst().id());
                test.assertTrue(!ResidentPrototype.lockedReward(drop), "committed delivery is released");
                drop.discard();
                world.getServer().getPlayerList().remove(player);
            } catch (IOException error) {
                throw new IllegalStateException(error);
            }
        }
    }

    private static long emeraldsAtFeet(ServerLevel world, TestPlayer player) {
        return world.getEntitiesOfClass(ItemEntity.class, new AABB(player.blockPosition()).inflate(1),
                        drop -> drop.getItem().is(Items.EMERALD) && drop.position().distanceToSqr(player.position()) < 0.01)
                .stream().mapToLong(drop -> drop.getItem().getCount()).sum();
    }

    private static ResidentQuestProfile readQuestProfile(TestPlayer player) {
        try {
            return ResidentFiles.read(ResidentFiles.progress(player.level().getServer(), player.getUUID()), ResidentQuestProfile.CODEC)
                    .orElseThrow();
        } catch (IOException error) {
            throw new IllegalStateException(error);
        }
    }

    private static TestPlayer connect(ServerLevel world, GameProfile profile) {
        var cookie = CommonListenerCookie.createInitial(profile, false);
        var connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        var server = world.getServer();
        var data = server.getPlayerList().loadPlayerData(new NameAndId(profile))
                .map(tag -> TagValueInput.create(ProblemReporter.DISCARDING, server.registryAccess(), tag));
        var position = data.flatMap(tag -> tag.read(ServerPlayer.SavedPosition.MAP_CODEC))
                .orElse(ServerPlayer.SavedPosition.EMPTY);
        var player = new TestPlayer(position.dimension().map(server::getLevel).orElse(world), cookie);
        data.ifPresent(player::load);
        position.position().ifPresent(player::setPos);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        return player;
    }

    private static ServerboundCustomClickActionPacket open(TestPlayer player, ResidentEntity entity) {
        player.dialog = null;
        entity.mobInteract(player, InteractionHand.MAIN_HAND);
        return click(player.dialog.actions().getFirst());
    }

    private static ServerboundCustomClickActionPacket open(TestPlayer player, ResidentEntity entity, String label) {
        player.dialog = null;
        entity.mobInteract(player, InteractionHand.MAIN_HAND);
        return player.dialog.actions().stream().filter(button -> button.button().label().getString().equals(label))
                .findFirst().map(ResidentPrototypeGameTest::click).orElseThrow(() -> new IllegalStateException("Missing button " + label));
    }

    private static ServerboundCustomClickActionPacket click(net.minecraft.server.dialog.ActionButton button) {
        var action = (StaticAction) button.action().orElseThrow();
        var click = (ClickEvent.Custom) action.createAction(Map.of()).orElseThrow();
        return new ServerboundCustomClickActionPacket(click.id(), click.payload());
    }

    private record TestResource(ResourceManager original, Identifier path, Resource resource) implements ResourceManager {
        @Override
        public Optional<Resource> getResource(Identifier id) {
            return path.equals(id) ? Optional.of(resource) : original.getResource(id);
        }

        @Override
        public Set<String> getNamespaces() { return original.getNamespaces(); }

        @Override
        public List<Resource> getResourceStack(Identifier id) { return original.getResourceStack(id); }

        @Override
        public Map<Identifier, Resource> listResources(String directory, Predicate<Identifier> filter) {
            var resources = new java.util.HashMap<>(original.listResources(directory, filter));
            if (path.getPath().startsWith(directory + "/") && filter.test(path)) resources.put(path, resource);
            return resources;
        }

        @Override
        public Map<Identifier, List<Resource>> listResourceStacks(String directory, Predicate<Identifier> filter) {
            return original.listResourceStacks(directory, filter);
        }

        @Override
        public Stream<PackResources> listPacks() { return original.listPacks(); }
    }

    private static final class TestPlayer extends ServerPlayer {
        private MultiActionDialog dialog;

        private TestPlayer(ServerLevel level, CommonListenerCookie cookie) {
            super(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        }

        @Override
        public void openDialog(Holder<Dialog> dialog) {
            super.openDialog(dialog);
            this.dialog = (MultiActionDialog) dialog.value();
        }
    }
}
