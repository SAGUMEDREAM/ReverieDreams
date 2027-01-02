package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentDefinition;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentDialogue;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentQuest;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentQuestCheck;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentQuestFlow;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentSharedTask;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentTaskActivity;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Neutral scenario assembled from the shared runtime formats. */
final class ResidentStoryPrototype {
    private static Identifier id(String path) { return Identifier.parse("reverie_dreams:" + path); }
    private static final Identifier QUEST = id("prototype_story"), PUZZLE = id("prototype_story_puzzle"), ROOT = id("story/root"), TEAM = id("prototype_team"), WORLD = id("prototype_world"), TEAM_QUEST = id("prototype_team_quest"), WORLD_QUEST = id("prototype_world_quest"), TOPIC = id("story/topic");
    private static ResidentQuestCheck check(ResidentQuestCheck.Probe probe, Identifier target, String value) {
        return new ResidentQuestCheck(probe, Optional.of(target), Optional.empty(), Optional.empty(), value, 1, Double.MAX_VALUE);
    }
    private static ResidentDialogue.Option option(String key, String label, ResidentQuest.Condition when, ResidentDialogue.Operation operation, Identifier target, String value) {
        return new ResidentDialogue.Option(id("story/" + key), label, Optional.of(when), Optional.of(ROOT), Optional.of(new ResidentDialogue.Action(operation, target, value)));
    }
    static ResidentDefinition create(ResidentDefinition fallback) {
        var active = check(ResidentQuestCheck.Probe.ACTIVE_QUEST, QUEST, ""); var topic = check(ResidentQuestCheck.Probe.FACT, TOPIC, "asked");
        var flow = new ResidentQuestFlow(1, List.of(
                stage("meet", "拜访原型记录员", new ResidentQuest.Count(id("story/talk_recorder"), ResidentQuest.Event.INTERACT, ResidentPrototypeProvider.RECORDER, false, 1)),
                stage("investigate", "按顺序调查东侧方块", new ResidentQuest.Count(id("story/puzzle"), ResidentQuest.Event.PUZZLE, PUZZLE, false, 1,
                        Optional.of(check(ResidentQuestCheck.Probe.ATTRIBUTE, id("result"), "win")))),
                stage("report", "向原型剧情员报告", new ResidentQuest.Count(id("story/talk_host"), ResidentQuest.Event.INTERACT, ResidentPrototypeProvider.STORY_HOST, false, 1))),
                List.of(new ResidentQuestFlow.Bonus(id("story/bonus"), new ResidentQuest.Count(id("story/apple"), ResidentQuest.Event.OBTAIN, Identifier.parse("minecraft:apple"), false, 1),
                        List.of(new ResidentQuest.Reward(Identifier.parse("minecraft:book"), 1)))), true, Optional.empty());
        var quest = new ResidentQuest("分段剧情原型", false, Optional.of(topic), new ResidentQuest.Group(ResidentQuest.Kind.ALL, List.of()), Optional.empty(),
                List.of(new ResidentQuest.Reward(Identifier.parse("minecraft:emerald"), 1)), List.of(), Map.of(), List.of(), Optional.of(flow));
        var graph = new ResidentDialogue(ROOT, Map.of(ROOT, new ResidentDialogue.Node("原型剧情员",
                "中性流程测试：先询问线索，再找记录员，返回开始调查。调查从当前位置向东两格、四格，依次右击脚下附近的方块，最后回来报告。期间新获得一个苹果可得到额外书本。", List.of(
                option("ask", "询问线索", new ResidentQuest.Not(topic), ResidentDialogue.Operation.FACT, TOPIC, "asked"),
                option("accept", "接取分段原型", new ResidentQuest.Group(ResidentQuest.Kind.ALL, List.of(topic, new ResidentQuest.Not(active), new ResidentQuest.Completed(QUEST, ResidentQuest.Period.EVER, false))), ResidentDialogue.Operation.ACCEPT, QUEST, ""),
                option("investigate", "开始顺序调查", check(ResidentQuestCheck.Probe.STAGE, QUEST, id("story/investigate").toString()), ResidentDialogue.Operation.ACTIVITY, PUZZLE, ""),
                option("deliver", "交付分段原型", active, ResidentDialogue.Operation.TURN_IN, QUEST, ""),
                option("retry", "重试分段原型", check(ResidentQuestCheck.Probe.FAILED_QUEST, QUEST, ""), ResidentDialogue.Operation.RETRY, QUEST, ""),
                option("abandon", "放弃分段原型", active, ResidentDialogue.Operation.ABANDON, QUEST, ""),
                option("team", "创建合作练习队伍", topic, ResidentDialogue.Operation.TEAM_CREATE, TEAM, ""),
                option("team_start", "开始合作练习", topic, ResidentDialogue.Operation.TEAM_START, TEAM, ""),
                option("team_claim", "领取合作练习奖励", topic, ResidentDialogue.Operation.SHARED_CLAIM, TEAM, ""),
                option("team_leave", "退出合作练习队伍", topic, ResidentDialogue.Operation.TEAM_LEAVE, TEAM, ""),
                option("world", "参加今日收集活动", topic, ResidentDialogue.Operation.WORLD_JOIN, WORLD, ""),
                option("world_claim", "领取今日活动奖励", topic, ResidentDialogue.Operation.SHARED_CLAIM, WORLD, "")))));
        var activity = new ResidentTaskActivity.Definition(ResidentQuest.Event.PUZZLE, RDBuiltinLevels.GENSOKYO,
                new ResidentQuestCheck.Box(new BlockPos(-8, -4, -8), new BlockPos(8, 4, 8)), List.of(
                step("a", 2), step("b", 4)), 1200, Optional.empty(), Optional.empty(), true);
        return new ResidentDefinition("原型剧情员", 1, new BlockPos(4, 0, 0), "流程登记完成。", fallback.dialogue(), Optional.empty(),
                Map.of(QUEST, quest,
                        TEAM_QUEST, sharedQuest("合作练习：共同击杀两只僵尸", "team_kills", ResidentQuest.Event.KILL, "minecraft:zombie", 2),
                        WORLD_QUEST, sharedQuest("今日活动：共同新获得四个苹果", "world_apples", ResidentQuest.Event.OBTAIN, "minecraft:apple", 4)), Optional.of(new ResidentDefinition.Access(Set.of(QUEST), Set.of(QUEST))), Optional.of(graph), Map.of(PUZZLE, activity), Map.of(TEAM, new ResidentSharedTask(ResidentSharedTask.Scope.TEAM, TEAM_QUEST, 0, 1),
                        WORLD, new ResidentSharedTask(ResidentSharedTask.Scope.WORLD, WORLD_QUEST, 1, 1)));
    }
    private static ResidentQuest sharedQuest(String title, String key, ResidentQuest.Event event, String target, int amount) {
        return new ResidentQuest(title, false, Optional.empty(), new ResidentQuest.Count(id("story/" + key), event, Identifier.parse(target), false, amount),
                Optional.empty(), List.of(new ResidentQuest.Reward(Identifier.parse("minecraft:emerald"), 1)), List.of(), Map.of(), List.of());
    }
    private static ResidentQuestFlow.Stage stage(String key, String title, ResidentQuest.Condition condition) {
        return new ResidentQuestFlow.Stage(id("story/" + key), title, condition, Optional.empty(), 24000);
    }
    private static ResidentTaskActivity.Step step(String key, int x) {
        return new ResidentTaskActivity.Step(id("story/investigate_" + key), new ResidentQuestCheck.Box(new BlockPos(x, -1, 0), new BlockPos(x, 1, 0)), Optional.empty(), 0);
    }
}
