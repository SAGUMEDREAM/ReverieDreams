package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.ReverieDreams;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Stream;

public record ResidentQuest(String title, boolean repeatable, Optional<Condition> acceptWhen, Condition objectives,
                            Optional<Condition> turnInWhen, List<Reward> rewards, List<Reward> costs,
                            Map<Identifier, String> branches, List<Limit> limits, Optional<ResidentQuestFlow> flow) {
    public ResidentQuest(String title, boolean repeatable, Optional<Condition> acceptWhen, Condition objectives,
                         Optional<Condition> turnInWhen, List<Reward> rewards, List<Reward> costs,
                         Map<Identifier, String> branches, List<Limit> limits) {
        this(title, repeatable, acceptWhen, objectives, turnInWhen, rewards, costs, branches, limits, Optional.empty());
    }
    static Codec<Long> ticks(long min, long max) { return Codec.LONG.validate(value -> value >= min && value <= max
            ? DataResult.success(value) : DataResult.error(() -> "game ticks outside [" + min + "," + max + "]")); }
    static final Identifier VISIT_OBJECTIVE = ReverieDreams.id("visit_observation_point");
    static final int MAX_AMOUNT = 1_000_000;
    public static final Codec<Condition> CONDITION_CODEC = conditionCodec(8);

    public static final Codec<ResidentQuest> CODEC = RecordCodecBuilder.<ResidentQuest>create(instance -> instance.group(
            Codec.STRING.fieldOf("title").forGetter(ResidentQuest::title),
            Codec.BOOL.optionalFieldOf("repeatable", false).forGetter(ResidentQuest::repeatable),
            CONDITION_CODEC.optionalFieldOf("accept_when").forGetter(ResidentQuest::acceptWhen),
            CONDITION_CODEC.optionalFieldOf("objectives", new Group(Kind.ALL, List.of())).forGetter(ResidentQuest::objectives),
            CONDITION_CODEC.optionalFieldOf("turn_in_when").forGetter(ResidentQuest::turnInWhen),
            Reward.CODEC.listOf(0, 16).optionalFieldOf("rewards", List.of()).forGetter(ResidentQuest::rewards),
            Reward.CODEC.listOf(0, 16).optionalFieldOf("costs", List.of()).forGetter(ResidentQuest::costs),
            Codec.unboundedMap(Identifier.CODEC, Codec.STRING).optionalFieldOf("branches", Map.of()).forGetter(ResidentQuest::branches),
            Limit.CODEC.listOf(0, 3).optionalFieldOf("limits", List.of()).forGetter(ResidentQuest::limits),
            Codec.lazyInitialized(() -> ResidentQuestFlow.CODEC).optionalFieldOf("flow").forGetter(ResidentQuest::flow)
    ).apply(instance, ResidentQuest::new)).validate(ResidentQuest::validate);

    public ResidentQuest {
        rewards = List.copyOf(rewards);
        costs = List.copyOf(costs);
        branches = Map.copyOf(branches);
        limits = List.copyOf(limits);
    }

    static ResidentQuest prototype() {
        return new ResidentQuest("观测委托", false, Optional.empty(),
                new Count(VISIT_OBJECTIVE, Event.VISIT, ResidentDefinition.PROTOTYPE, false, 1),
                Optional.empty(), List.of(), List.of(), Map.of(), List.of());
    }

    private DataResult<ResidentQuest> validate() {
        var counts = new HashSet<Identifier>();
        var errors = new ArrayList<String>();
        int[] nodes = {0};
        Consumer<Condition> countNodes = rule -> nodes[0]++;
        acceptWhen.ifPresent(rule -> rule.visit(countNodes));
        allObjectives().forEach(rule -> rule.visit(countNodes));
        turnInWhen.ifPresent(rule -> rule.visit(countNodes));
        if (nodes[0] > 256) errors.add("too many condition nodes");
        if (title.isBlank() || title.length() > 120) errors.add("invalid title");
        acceptWhen.ifPresent(rule -> rule.visit(node -> {
            if (node instanceof Count) errors.add("count is only allowed in objectives");
        }));
        allObjectives().forEach(objective -> objective.visit(node -> {
            if (node instanceof Count count) {
                if (!counts.add(count.id())) errors.add("duplicate objective ID " + count.id());
                if (count.counter.mode() == ResidentQuestCounter.Mode.DISTINCT && count.amount > 256) errors.add("distinct supports at most 256 keys");
                if (!count.hasValidTarget()) errors.add("invalid target " + count.target() + " for " + count.event());
                count.where().ifPresent(where -> where.visit(child -> {
                    if (child instanceof Count) errors.add("event filters cannot contain counters");
                }));
            }
        }));
        turnInWhen.ifPresent(rule -> rule.visit(node -> {
            if (node instanceof Count) errors.add("count is only allowed in objectives");
        }));
        flow.ifPresent(value -> value.stages().forEach(stage -> stage.failWhen().ifPresent(rule -> rule.visit(node -> {
            if (node instanceof Count) errors.add("failure conditions cannot contain counters");
        }))));
        if (counts.size() > 64) errors.add("too many count objectives");
        if (branches.size() > 8 || branches.values().stream().anyMatch(label -> label.isBlank() || label.length() > 80)) {
            errors.add("invalid branches");
        }
        if (limits.stream().map(Limit::period).distinct().count() != limits.size()) errors.add("duplicate limit period");
        if (!repeatable && !limits.isEmpty()) errors.add("limits require a repeatable quest");
        if (costs.stream().map(Reward::item).distinct().count() != costs.size()) errors.add("duplicate cost item");
        for (Reward reward : Stream.concat(rewards.stream(), costs.stream()).toList()) {
            if (!BuiltInRegistries.ITEM.containsKey(reward.item()) || reward.item().equals(Identifier.withDefaultNamespace("air"))) {
                errors.add("invalid reward item " + reward.item());
            }
        }
        if (flow.map(value -> value.bonuses().stream().mapToInt(bonus -> bonus.rewards().size()).sum()).orElse(0) + rewards.size() > 16)
            errors.add("base and optional rewards support up to 16 entries combined");
        return errors.isEmpty() ? DataResult.success(this) : DataResult.error(() -> String.join(", ", errors));
    }

    void validateRewardCapacity() {
        var all = new ArrayList<>(rewards);
        flow.ifPresent(value -> value.bonuses().forEach(bonus -> all.addAll(bonus.rewards())));
        long stacks = 0;
        for (var reward : all) {
            var item = BuiltInRegistries.ITEM.getValue(reward.item());
            if (item == null || item == Items.AIR) throw new IllegalArgumentException("unknown reward " + reward.item());
            if (!item.builtInRegistryHolder().areComponentsBound()) return; // Initial resource reload precedes component binding.
            stacks += Math.ceilDiv(reward.amount(), item.getDefaultMaxStackSize());
        }
        if (stacks > 1024) throw new IllegalArgumentException("more than 1024 reward stacks");
    }

    DataResult<ResidentQuest> validateReferences(Set<Identifier> quests) {
        var missing = new HashSet<Identifier>();
        Consumer<Condition> check = node -> {
            Identifier reference = switch (node) {
                case Completed completed -> completed.quest();
                case Cooldown cooldown -> cooldown.quest();
                case Branch branch -> branch.quest();
                default -> null;
            };
            if (reference != null && !quests.contains(reference)) missing.add(reference);
        };
        acceptWhen.ifPresent(rule -> rule.visit(check));
        allObjectives().forEach(rule -> rule.visit(check));
        flow.ifPresent(value -> value.stages().forEach(stage -> stage.failWhen().ifPresent(rule -> rule.visit(check))));
        turnInWhen.ifPresent(rule -> rule.visit(check));
        return missing.isEmpty() ? DataResult.success(this) : DataResult.error(() -> "unknown quest references " + missing);
    }

    List<Condition> allObjectives() {
        var result = new ArrayList<Condition>();
        result.add(objectives);
        flow.ifPresent(value -> { value.stages().forEach(stage -> result.add(stage.objectives())); value.bonuses().forEach(bonus -> result.add(bonus.objectives())); });
        return result;
    }
    Condition current(ResidentQuestProfile profile, Identifier id) {
        var attempt = profile.journal().attempts().get(id);
        if (flow.isEmpty() || attempt == null) return objectives;
        var stage = flow.get().stage(attempt.stage());
        return stage == null ? objectives : stage.objectives();
    }
    boolean compatible(ResidentQuestJournal.Attempt attempt) {
        return attempt != null && flow.map(value -> value.version() == attempt.version() && value.stage(attempt.stage()) != null).orElse(attempt.version() == 0);
    }
    void watch(ResidentQuestProfile profile, Identifier id, Consumer<Condition> visitor) {
        current(profile, id).visit(visitor);
        flow.ifPresent(value -> value.bonuses().forEach(bonus -> bonus.objectives().visit(visitor)));
    }
    ResidentQuest withRewards(List<Reward> values) { return new ResidentQuest(title, repeatable, acceptWhen, objectives, turnInWhen, values, costs, branches, limits, flow); }
    private static Codec<Condition> conditionCodec(int depth) {
        if (depth < 0) return MapCodec.unit((Condition) new Group(Kind.ALL, List.of())).codec()
                .validate(ignored -> DataResult.error(() -> "Quest condition nesting limit exceeded"));
        Codec<Condition> child = Codec.lazyInitialized(() -> conditionCodec(depth - 1));
        return Kind.CODEC.dispatch(Condition::kind, kind -> switch (kind) {
            case ALL, ANY -> depth > 0
                    ? child.listOf(1, 16).fieldOf("children").xmap(children -> new Group(kind, children), Group::children)
                    : MapCodec.unit(new Group(kind, List.of())).validate(ignored ->
                            DataResult.error(() -> "Quest condition nesting limit exceeded"));
            case COUNT -> Count.codec(child);
            case QUEST_COMPLETED -> Completed.CODEC;
            case COOLDOWN -> Cooldown.CODEC;
            case BRANCH -> Branch.CODEC;
            case CHECK -> ResidentQuestCheck.CODEC;
            case NOT -> depth > 0 ? child.fieldOf("child").xmap(Not::new, Not::child)
                    : MapCodec.unit(new Not(new Group(Kind.ALL, List.of()))).validate(ignored -> DataResult.error(() -> "condition nesting limit exceeded"));
            case AT_LEAST -> depth > 0 ? RecordCodecBuilder.<AtLeast>mapCodec(instance -> instance.group(
                    Codec.intRange(1, 16).fieldOf("required").forGetter(AtLeast::required),
                    child.listOf(1, 16).fieldOf("children").forGetter(AtLeast::children)
            ).apply(instance, AtLeast::new)).validate(group -> group.required() <= group.children().size()
                    ? DataResult.success(group) : DataResult.error(() -> "at_least exceeds child count"))
                    : MapCodec.unit(new AtLeast(1, List.of())).validate(ignored -> DataResult.error(() -> "condition nesting limit exceeded"));
        });
    }

    public enum Kind implements StringRepresentable {
        ALL, ANY, COUNT, QUEST_COMPLETED, COOLDOWN, BRANCH, CHECK, NOT, AT_LEAST;

        static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public enum Event implements StringRepresentable {
        VISIT, INTERACT, KILL, OBTAIN, CRAFT, COOK, BUY, SELL, USE, HARVEST, DREAM_ENTER, DREAM_EXIT, CHALLENGE,
        ENTER, LEAVE, TICK, DEATH, DISCONNECT, DIALOGUE, INVESTIGATE, PATROL, PUZZLE, ESCORT, PROTECT, TRANSPORT;

        static final Codec<Event> CODEC = StringRepresentable.fromEnum(Event::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public enum Period implements StringRepresentable {
        EVER, TODAY, WEEK;

        static final Codec<Period> CODEC = StringRepresentable.fromEnum(Period::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public enum Truth {
        TRUE, FALSE, UNKNOWN;
        Truth negate() { return this == UNKNOWN ? UNKNOWN : this == TRUE ? FALSE : TRUE; }
    }

    public sealed interface Condition permits Group, Count, Completed, Cooldown, Branch, ResidentQuestCheck, Not, AtLeast {
        Kind kind();

        boolean test(ResidentQuestBook.Context context);

        default Truth truth(ResidentQuestBook.Context context) { return test(context) ? Truth.TRUE : Truth.FALSE; }

        default void visit(Consumer<Condition> consumer) {
            consumer.accept(this);
        }
    }

    public record Group(Kind kind, List<Condition> children) implements Condition {
        public Group {
            children = List.copyOf(children);
        }

        @Override
        public boolean test(ResidentQuestBook.Context context) {
            return truth(context) == Truth.TRUE;
        }

        @Override
        public Truth truth(ResidentQuestBook.Context context) {
            boolean unknown = false;
            for (var child : children) {
                var result = child.truth(context);
                if (kind == Kind.ALL && result == Truth.FALSE) return Truth.FALSE;
                if (kind == Kind.ANY && result == Truth.TRUE) return Truth.TRUE;
                unknown |= result == Truth.UNKNOWN;
            }
            return unknown ? Truth.UNKNOWN : kind == Kind.ALL ? Truth.TRUE : Truth.FALSE;
        }

        @Override
        public void visit(Consumer<Condition> consumer) {
            consumer.accept(this);
            children.forEach(rule -> rule.visit(consumer));
        }
    }

    public record Not(Condition child) implements Condition {
        @Override public Kind kind() { return Kind.NOT; }
        @Override public boolean test(ResidentQuestBook.Context context) { return truth(context) == Truth.TRUE; }
        @Override public Truth truth(ResidentQuestBook.Context context) { return child.truth(context).negate(); }
        @Override public void visit(Consumer<Condition> consumer) { consumer.accept(this); child.visit(consumer); }
    }

    public record AtLeast(int required, List<Condition> children) implements Condition {
        public AtLeast { children = List.copyOf(children); }
        @Override public Kind kind() { return Kind.AT_LEAST; }
        @Override public boolean test(ResidentQuestBook.Context context) { return truth(context) == Truth.TRUE; }
        @Override public Truth truth(ResidentQuestBook.Context context) {
            int passed = 0, unknown = 0;
            for (var child : children) { var result = child.truth(context); if (result == Truth.TRUE) passed++; else if (result == Truth.UNKNOWN) unknown++; }
            return passed >= required ? Truth.TRUE : passed + unknown >= required ? Truth.UNKNOWN : Truth.FALSE;
        }
        @Override public void visit(Consumer<Condition> consumer) { consumer.accept(this); children.forEach(child -> child.visit(consumer)); }
    }

    public record Count(Identifier id, Event event, Identifier target, boolean tag, int amount,
                        Optional<Condition> where, ResidentQuestCounter counter) implements Condition {
        public Count(Identifier id, Event event, Identifier target, boolean tag, int amount) {
            this(id, event, target, tag, amount, Optional.empty(), ResidentQuestCounter.SUM);
        }
        public Count(Identifier id, Event event, Identifier target, boolean tag, int amount, Optional<Condition> where) {
            this(id, event, target, tag, amount, where, ResidentQuestCounter.SUM);
        }
        static MapCodec<Count> codec(Codec<Condition> child) { return RecordCodecBuilder.mapCodec(instance -> instance.group(
                Identifier.CODEC.fieldOf("id").forGetter(Count::id),
                Event.CODEC.fieldOf("event").forGetter(Count::event),
                Identifier.CODEC.fieldOf("target").forGetter(Count::target),
                Codec.BOOL.optionalFieldOf("tag", false).forGetter(Count::tag),
                Codec.intRange(1, MAX_AMOUNT).fieldOf("amount").forGetter(Count::amount),
                child.optionalFieldOf("where").forGetter(Count::where),
                ResidentQuestCounter.CODEC.optionalFieldOf("counter", ResidentQuestCounter.SUM).forGetter(Count::counter)
        ).apply(instance, Count::new)); }

        @Override
        public Kind kind() {
            return Kind.COUNT;
        }

        @Override
        public boolean test(ResidentQuestBook.Context context) {
            return context.counts().getOrDefault(id, 0) >= amount;
        }

        private boolean hasValidTarget() {
            if (!tag && target.equals(ResidentQuestCounter.ANY)) return true;
            return switch (event) {
                case VISIT, INTERACT -> !tag;
                case KILL -> tag || BuiltInRegistries.ENTITY_TYPE.containsKey(target);
                case OBTAIN -> tag || BuiltInRegistries.ITEM.containsKey(target);
                case CRAFT, COOK, BUY, SELL, USE -> tag || BuiltInRegistries.ITEM.containsKey(target);
                case HARVEST -> tag || BuiltInRegistries.BLOCK.containsKey(target);
                default -> !tag;
            };
        }

        @Override public void visit(Consumer<Condition> consumer) {
            consumer.accept(this);
            where.ifPresent(condition -> condition.visit(consumer));
        }

        boolean matches(Identifier value) {
            return !tag && (target.equals(value) || target.equals(ResidentQuestCounter.ANY));
        }

        boolean matches(Holder<Item> item) {
            return tag ? item.is(TagKey.create(Registries.ITEM, target))
                    : matches(BuiltInRegistries.ITEM.getKey(item.value()));
        }

        boolean matches(EntityType<?> entity) {
            return tag ? entity.builtInRegistryHolder().is(TagKey.create(Registries.ENTITY_TYPE, target))
                    : matches(BuiltInRegistries.ENTITY_TYPE.getKey(entity));
        }
    }

    public record Completed(Identifier quest, Period period, boolean expected) implements Condition {
        static final MapCodec<Completed> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Identifier.CODEC.fieldOf("quest").forGetter(Completed::quest),
                Period.CODEC.optionalFieldOf("period", Period.EVER).forGetter(Completed::period),
                Codec.BOOL.optionalFieldOf("expected", true).forGetter(Completed::expected)
        ).apply(instance, Completed::new));

        @Override
        public Kind kind() {
            return Kind.QUEST_COMPLETED;
        }

        @Override
        public boolean test(ResidentQuestBook.Context context) {
            var stamp = context.profile().completed().get(quest);
            boolean completed = stamp != null && switch (period) {
                case EVER -> true;
                case TODAY -> stamp.day().filter(day -> day == context.day()).isPresent();
                case WEEK -> stamp.day().filter(day -> Math.floorDiv(day, 7L) == Math.floorDiv(context.day(), 7L)).isPresent();
            };
            return completed == expected;
        }
    }

    public record Cooldown(Identifier quest, long ticks) implements Condition {
        static final MapCodec<Cooldown> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Identifier.CODEC.fieldOf("quest").forGetter(Cooldown::quest),
                Codec.LONG.validate(ticks -> ticks > 0 ? DataResult.success(ticks)
                        : DataResult.error(() -> "Cooldown must use a positive number of game ticks"))
                        .fieldOf("ticks").forGetter(Cooldown::ticks)
        ).apply(instance, Cooldown::new));

        @Override
        public Kind kind() {
            return Kind.COOLDOWN;
        }

        @Override
        public boolean test(ResidentQuestBook.Context context) {
            var stamp = context.profile().completed().get(quest);
            return stamp == null || stamp.tick().map(tick -> context.tick() - tick >= ticks).orElse(true);
        }
    }

    public record Reward(Identifier item, int amount) {
        static final Codec<Reward> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Identifier.CODEC.fieldOf("item").forGetter(Reward::item),
                Codec.intRange(1, 4096).fieldOf("amount").forGetter(Reward::amount)
        ).apply(instance, Reward::new));
    }

    public record Branch(Identifier quest, Identifier value, boolean expected, boolean current) implements Condition {
        static final MapCodec<Branch> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Identifier.CODEC.fieldOf("quest").forGetter(Branch::quest),
                Identifier.CODEC.fieldOf("value").forGetter(Branch::value),
                Codec.BOOL.optionalFieldOf("expected", true).forGetter(Branch::expected),
                Codec.BOOL.optionalFieldOf("current", false).forGetter(Branch::current)
        ).apply(instance, Branch::new));

        @Override
        public Kind kind() { return Kind.BRANCH; }

        @Override
        public boolean test(ResidentQuestBook.Context context) {
            var stamp = context.profile().completed().get(quest);
            var selected = current ? context.profile().choices().get(quest)
                    : stamp == null ? null : stamp.branch().orElse(null);
            return value.equals(selected) == expected;
        }
    }

    public record Limit(Period period, int amount) {
        static final Codec<Limit> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Period.CODEC.fieldOf("period").forGetter(Limit::period),
                Codec.intRange(1, MAX_AMOUNT).fieldOf("amount").forGetter(Limit::amount)
        ).apply(instance, Limit::new));

        boolean permits(ResidentQuestProfile.Stamp stamp, long day) {
            if (stamp == null) return true;
            int used = switch (period) {
                case EVER -> stamp.total();
                case TODAY -> stamp.day().filter(previous -> previous == day).isPresent() ? stamp.daily() : 0;
                case WEEK -> stamp.day().filter(previous -> Math.floorDiv(previous, 7) == Math.floorDiv(day, 7)).isPresent()
                        ? stamp.weekly() : 0;
            };
            return used < amount;
        }
    }
}
