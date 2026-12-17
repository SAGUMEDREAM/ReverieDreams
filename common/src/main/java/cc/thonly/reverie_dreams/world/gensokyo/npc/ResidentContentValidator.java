package cc.thonly.reverie_dreams.world.gensokyo.npc;

import net.minecraft.resources.Identifier;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/** Cross-definition diagnostics run before publishing the replacement catalog. */
final class ResidentContentValidator {
    private ResidentContentValidator() {}
    static void validate(Map<Identifier, ResidentDefinition> roles, Map<Identifier, ResidentQuest> quests) {
        var shared = new HashSet<Identifier>(); var activities = new HashSet<Identifier>();
        for (var entry : roles.entrySet()) {
            var role = entry.getKey(); var definition = entry.getValue();
            if (definition.activities().size() > 32 || definition.shared().size() > 32) fail(role, "activities/shared", "more than 32 definitions");
            definition.activities().keySet().forEach(id -> { if (!activities.add(id)) fail(role, "activities", "duplicate activity producer " + id); });
            definition.shared().forEach((id, task) -> {
                if (!shared.add(id)) fail(role, "shared", "duplicate shared producer " + id);
                var quest = quests.get(task.quest()); if (quest == null) fail(role, "shared/" + id, "unknown quest " + task.quest());
                if (!quest.costs().isEmpty() || quest.acceptWhen().isPresent() || !quest.branches().isEmpty() || !quest.limits().isEmpty())
                    fail(role, "shared/" + id, "shared definitions use membership/contribution instead of personal acceptance, costs, branches or limits");
                Consumer<ResidentQuest.Condition> domain = condition -> {
                    if (condition instanceof ResidentQuest.Completed || condition instanceof ResidentQuest.Branch || condition instanceof ResidentQuest.Cooldown
                            || condition instanceof ResidentQuestCheck check && Set.of(ResidentQuestCheck.Probe.FACT, ResidentQuestCheck.Probe.ACTIVE_QUEST,
                            ResidentQuestCheck.Probe.FAILED_QUEST, ResidentQuestCheck.Probe.STAGE).contains(check.probe()))
                        fail(role, "shared/" + id, "personal-history condition is not a shared progress condition");
                };
                quest.allObjectives().forEach(rule -> rule.visit(domain)); quest.turnInWhen().ifPresent(rule -> rule.visit(domain));
                quest.flow().ifPresent(flow -> flow.stages().forEach(stage -> stage.failWhen().ifPresent(rule -> rule.visit(domain))));
            });
            definition.story().ifPresent(graph -> graph.nodes().forEach((nodeId, node) -> node.options().forEach(option -> {
                String field = "story/nodes/" + nodeId + "/options/" + option.id();
                option.when().ifPresent(rule -> rule.visit(condition -> {
                    if (condition instanceof ResidentQuest.Count) fail(role, field + "/when", "dialogue conditions cannot contain counters");
                    reference(role, field, condition, roles, quests);
                }));
                option.action().ifPresent(action -> {
                    switch (action.operation()) {
                        case ACCEPT -> { if (!definition.offered().contains(action.target())) fail(role, field, "quest is not offered here"); }
                        case TURN_IN -> { if (!definition.accepted().contains(action.target())) fail(role, field, "quest is not turned in here"); }
                        case ABANDON, RETRY, CHOOSE -> { if (!definition.visibleQuests().contains(action.target())) fail(role, field, "quest is not visible here");
                            if (action.operation() == ResidentDialogue.Operation.CHOOSE && (Identifier.tryParse(action.value()) == null
                                    || !quests.get(action.target()).branches().containsKey(Identifier.tryParse(action.value())))) fail(role, field, "unknown branch"); }
                        case CHALLENGE -> { if (definition.trial().filter(trial -> trial.challenge().equals(action.target())).isEmpty()) fail(role, field, "unknown challenge"); }
                        case ACTIVITY -> { if (!definition.activities().containsKey(action.target())) fail(role, field, "unknown activity"); }
                        case TEAM_CREATE, WORLD_JOIN, SHARED_CLAIM -> { if (!definition.shared().containsKey(action.target())) fail(role, field, "unknown shared task"); }
                        default -> { }
                    }
                });
            })));
        }
        var dependencies = new HashMap<Identifier, Set<Identifier>>();
        quests.forEach((id, quest) -> {
            quest.allObjectives().forEach(rule -> rule.visit(condition -> reference(id, "objectives", condition, roles, quests)));
            quest.acceptWhen().ifPresent(rule -> rule.visit(condition -> reference(id, "accept_when", condition, roles, quests)));
            quest.turnInWhen().ifPresent(rule -> rule.visit(condition -> reference(id, "turn_in_when", condition, roles, quests)));
            quest.flow().ifPresent(flow -> flow.stages().forEach(stage -> stage.failWhen().ifPresent(rule -> rule.visit(condition -> reference(id, "flow/" + stage.id() + "/fail_when", condition, roles, quests)))));
            dependencies.put(id, quest.acceptWhen().map(ResidentContentValidator::required).orElse(Set.of()));
        });
        var visiting = new HashSet<Identifier>(); var done = new HashSet<Identifier>();
        for (var id : quests.keySet()) cycle(id, dependencies, visiting, done);
    }
    private static void reference(Identifier owner, String field, ResidentQuest.Condition condition, Map<Identifier, ResidentDefinition> roles, Map<Identifier, ResidentQuest> quests) {
        if (condition instanceof ResidentQuest.Count count && count.event() == ResidentQuest.Event.INTERACT && !count.target().equals(ResidentQuestCounter.ANY)
                && !roles.containsKey(count.target())) fail(owner, field, "unknown interaction role " + count.target());
        Identifier quest = switch (condition) {
            case ResidentQuest.Completed completed -> completed.quest(); case ResidentQuest.Branch branch -> branch.quest(); case ResidentQuest.Cooldown cooldown -> cooldown.quest();
            case ResidentQuestCheck check when Set.of(ResidentQuestCheck.Probe.ACTIVE_QUEST, ResidentQuestCheck.Probe.FAILED_QUEST, ResidentQuestCheck.Probe.STAGE).contains(check.probe()) -> check.target().orElse(null);
            default -> null;
        };
        if (quest != null && !quests.containsKey(quest)) fail(owner, field, "unknown quest " + quest);
    }
    // Only mandatory positive prerequisites form a hard cycle. ANY alternatives remain usable.
    private static Set<Identifier> required(ResidentQuest.Condition condition) {
        if (condition instanceof ResidentQuest.Completed completed && completed.expected()) return Set.of(completed.quest());
        if (condition instanceof ResidentQuest.Group group) {
            var result = new HashSet<Identifier>(); boolean first = true;
            for (var child : group.children()) { var values = required(child); if (group.kind() == ResidentQuest.Kind.ALL || first) result.addAll(values); else result.retainAll(values); first = false; }
            return result;
        }
        if (condition instanceof ResidentQuest.Not not && not.child() instanceof ResidentQuest.Completed completed && !completed.expected()) return Set.of(completed.quest());
        return Set.of();
    }
    private static void cycle(Identifier id, Map<Identifier, Set<Identifier>> dependencies, Set<Identifier> visiting, Set<Identifier> done) {
        if (done.contains(id)) return; if (!visiting.add(id)) throw new IllegalArgumentException("quest accept_when cycle at " + id + " via " + visiting);
        for (var dependency : dependencies.getOrDefault(id, Set.of())) cycle(dependency, dependencies, visiting, done);
        visiting.remove(id); done.add(id);
    }
    private static void fail(Identifier owner, String field, String reason) { throw new IllegalArgumentException(owner + "/" + field + ": " + reason); }
}
