package cc.thonly.reverie_dreams.world.gensokyo.npc;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.util.StringRepresentable;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** Data-only dialogue graph. Each option commits one authoritative action. */
public record ResidentDialogue(Identifier entry, Map<Identifier, Node> nodes) {
    public static final Codec<ResidentDialogue> CODEC = RecordCodecBuilder.<ResidentDialogue>create(i -> i.group(
            Identifier.CODEC.fieldOf("entry").forGetter(ResidentDialogue::entry),
            Codec.unboundedMap(Identifier.CODEC, Node.CODEC).fieldOf("nodes").forGetter(ResidentDialogue::nodes)
    ).apply(i, ResidentDialogue::new)).validate(graph -> {
        if (graph.nodes.size() > 256 || !graph.nodes.containsKey(graph.entry)) return DataResult.error(() -> "dialogue entry is missing or graph exceeds 256 nodes");
        for (var node : graph.nodes.values()) for (var option : node.options) if (option.next.isPresent() && !graph.nodes.containsKey(option.next.get()))
            return DataResult.error(() -> "unknown dialogue next node " + option.next.get());
        var reachable = new HashSet<Identifier>(); var queue = new ArrayDeque<Identifier>(); queue.add(graph.entry);
        while (!queue.isEmpty()) { var id = queue.remove(); if (reachable.add(id)) graph.nodes.get(id).options.forEach(option -> option.next.ifPresent(queue::add)); }
        return reachable.size() == graph.nodes.size() ? DataResult.success(graph) : DataResult.error(() -> "unreachable dialogue nodes");
    });
    public ResidentDialogue { nodes = Map.copyOf(nodes); }
    public record Node(String speaker, String text, List<Option> options) {
        static final Codec<Node> CODEC = RecordCodecBuilder.<Node>create(i -> i.group(
                Codec.string(0, 80).optionalFieldOf("speaker", "").forGetter(Node::speaker),
                Codec.string(1, 4000).fieldOf("text").forGetter(Node::text),
                Option.CODEC.listOf(0, 16).fieldOf("options").forGetter(Node::options)
        ).apply(i, Node::new)).validate(node -> node.options.stream().map(Option::id).distinct().count() == node.options.size()
                ? DataResult.success(node) : DataResult.error(() -> "duplicate dialogue option ID"));
        public Node { options = List.copyOf(options); }
    }
    public record Option(Identifier id, String label, Optional<ResidentQuest.Condition> when, Optional<Identifier> next, Optional<Action> action) {
        static final Codec<Option> CODEC = RecordCodecBuilder.create(i -> i.group(
                Identifier.CODEC.fieldOf("id").forGetter(Option::id), Codec.string(1, 120).fieldOf("label").forGetter(Option::label),
                ResidentQuest.CONDITION_CODEC.optionalFieldOf("when").forGetter(Option::when),
                Identifier.CODEC.optionalFieldOf("next").forGetter(Option::next), Action.CODEC.optionalFieldOf("action").forGetter(Option::action)
        ).apply(i, Option::new));
    }
    public enum Operation implements StringRepresentable {
        FACT, ACCEPT, TURN_IN, ABANDON, CHOOSE, RETRY, CHALLENGE, ACTIVITY, TEAM_CREATE, TEAM_START, TEAM_LEAVE, WORLD_JOIN, SHARED_CLAIM;
        static final Codec<Operation> CODEC = StringRepresentable.fromEnum(Operation::values);
        @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }
    public record Action(Operation operation, Identifier target, String value) {
        static final Codec<Action> CODEC = RecordCodecBuilder.create(i -> i.group(
                Operation.CODEC.fieldOf("operation").forGetter(Action::operation), Identifier.CODEC.fieldOf("target").forGetter(Action::target),
                Codec.string(0, 160).optionalFieldOf("value", "").forGetter(Action::value)
        ).apply(i, Action::new));
    }
}
