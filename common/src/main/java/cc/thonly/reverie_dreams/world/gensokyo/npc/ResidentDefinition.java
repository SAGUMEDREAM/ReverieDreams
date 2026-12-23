package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.IOException;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

public record ResidentDefinition(String name, int walkRadius, BlockPos visitOffset, String reward,
                                 Map<Progress, Dialogue> dialogue, Optional<Trial> trial,
                                 Map<Identifier, ResidentQuest> quests, Optional<Access> access, Optional<ResidentDialogue> story,
                                 Map<Identifier, ResidentTaskActivity.Definition> activities, Map<Identifier, ResidentSharedTask> shared, String ysmModel) {
    public static final String DIRECTORY = "gensokyo_npc";
    public static final Identifier PROTOTYPE = ReverieDreams.id("prototype");
    private record Catalog(Map<Identifier, ResidentDefinition> roles, Map<Identifier, ResidentQuest> quests) {}
    private static Catalog catalog = new Catalog(Map.of(), Map.of());

    public ResidentDefinition(String name, int walkRadius, BlockPos visitOffset, String reward, Map<Progress, Dialogue> dialogue,
                              Optional<Trial> trial, Map<Identifier, ResidentQuest> quests, Optional<Access> access,
                              Optional<ResidentDialogue> story, Map<Identifier, ResidentTaskActivity.Definition> activities) {
        this(name, walkRadius, visitOffset, reward, dialogue, trial, quests, access, story, activities, Map.of());
    }
    public ResidentDefinition(String name, int walkRadius, BlockPos visitOffset, String reward,
                              Map<Progress, Dialogue> dialogue, Optional<Trial> trial, Map<Identifier, ResidentQuest> quests, Optional<Access> access) {
        this(name, walkRadius, visitOffset, reward, dialogue, trial, quests, access, Optional.empty(), Map.of());
    }
    public ResidentDefinition(String name, int walkRadius, BlockPos visitOffset, String reward,
                              Map<Progress, Dialogue> dialogue, Optional<Trial> trial,
                              Map<Identifier, ResidentQuest> quests, Optional<Access> access, Optional<ResidentDialogue> story,
                              Map<Identifier, ResidentTaskActivity.Definition> activities, Map<Identifier, ResidentSharedTask> shared) {
        this(name, walkRadius, visitOffset, reward, dialogue, trial, quests, access, story, activities, shared, "");
    }

    public ResidentDefinition {
        if (!ResidentYsmModel.isValid(ysmModel)) throw new IllegalArgumentException("Invalid ysm_model");
        visitOffset = visitOffset.immutable();
        var orderedDialogue = new EnumMap<Progress, Dialogue>(Progress.class);
        orderedDialogue.putAll(dialogue);
        dialogue = Collections.unmodifiableMap(orderedDialogue);
        quests = Map.copyOf(quests); activities = Map.copyOf(activities); shared = Map.copyOf(shared);
    }

    public ResidentDefinition(String name, int walkRadius, BlockPos visitOffset, String reward,
                              Map<Progress, Dialogue> dialogue, Optional<Trial> trial) {
        this(name, walkRadius, visitOffset, reward, dialogue, trial, defaultQuests(), Optional.empty());
    }

    public ResidentDefinition(String name, int walkRadius, BlockPos visitOffset, String reward,
                              Map<Progress, Dialogue> dialogue, Optional<Trial> trial, Map<Identifier, ResidentQuest> quests) {
        this(name, walkRadius, visitOffset, reward, dialogue, trial, quests, Optional.empty());
    }

    public record Access(Set<Identifier> accept, Set<Identifier> turnIn) {
        public static final Codec<Access> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Identifier.CODEC.listOf(0, 512).xmap(Set::copyOf, set -> set.stream().sorted().toList())
                        .optionalFieldOf("accept", Set.of()).forGetter(Access::accept),
                Identifier.CODEC.listOf(0, 512).xmap(Set::copyOf, set -> set.stream().sorted().toList())
                        .optionalFieldOf("turn_in", Set.of()).forGetter(Access::turnIn)
        ).apply(instance, Access::new));
        public Access { accept = Set.copyOf(accept); turnIn = Set.copyOf(turnIn); }
    }

    public Set<Identifier> offered() { return access.map(Access::accept).orElse(quests.keySet()); }
    public Set<Identifier> accepted() { return access.map(Access::turnIn).orElse(quests.keySet()); }
    public Set<Identifier> visibleQuests() {
        var ids = new java.util.HashSet<>(offered());
        ids.addAll(accepted());
        return Set.copyOf(ids);
    }

    private static Map<Identifier, ResidentQuest> defaultQuests() {
        return Map.of(PROTOTYPE, ResidentQuest.prototype());
    }

    public enum Progress {
        AVAILABLE, ACTIVE, READY, REWARDED, CLEARED;

        public static final Codec<Progress> CODEC = Codec.STRING.comapFlatMap(key -> {
            for (Progress progress : values()) {
                if (progress.name().equalsIgnoreCase(key)) return DataResult.success(progress);
            }
            return DataResult.error(() -> "Unknown resident progress: " + key);
        }, progress -> progress.name().toLowerCase(java.util.Locale.ROOT));
    }

    public record Dialogue(String text, Optional<String> action) {
        public static final Codec<Dialogue> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("text").forGetter(Dialogue::text),
                Codec.STRING.optionalFieldOf("action").forGetter(Dialogue::action)
        ).apply(instance, Dialogue::new));
    }

    public record Trial(Identifier pattern, int ticks, Identifier challenge, String difficulty, boolean defeatTarget) {
        public Trial(Identifier pattern, int ticks) { this(pattern, ticks, PROTOTYPE, "normal", false); }
        public static final Codec<Trial> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Identifier.CODEC.fieldOf("pattern").forGetter(Trial::pattern),
                Codec.intRange(20, 1200).fieldOf("ticks").forGetter(Trial::ticks),
                Identifier.CODEC.optionalFieldOf("challenge", PROTOTYPE).forGetter(Trial::challenge),
                Codec.STRING.optionalFieldOf("difficulty", "normal").forGetter(Trial::difficulty),
                Codec.BOOL.optionalFieldOf("defeat_target", false).forGetter(Trial::defeatTarget)
        ).apply(instance, Trial::new));
    }

    public static final Codec<ResidentDefinition> CODEC = RecordCodecBuilder.<ResidentDefinition>create(instance -> instance.group(
            Codec.STRING.fieldOf("name").forGetter(ResidentDefinition::name),
            Codec.intRange(0, 8).fieldOf("walk_radius").forGetter(ResidentDefinition::walkRadius),
            BlockPos.CODEC.fieldOf("visit_offset").forGetter(ResidentDefinition::visitOffset),
            Codec.STRING.fieldOf("reward").forGetter(ResidentDefinition::reward),
            Codec.unboundedMap(Progress.CODEC, Dialogue.CODEC).fieldOf("dialogue").forGetter(ResidentDefinition::dialogue),
            Trial.CODEC.optionalFieldOf("trial").forGetter(ResidentDefinition::trial),
            Codec.unboundedMap(Identifier.CODEC, ResidentQuest.CODEC).optionalFieldOf("quests")
                    .forGetter(definition -> Optional.of(definition.quests())),
            Access.CODEC.optionalFieldOf("access").forGetter(ResidentDefinition::access),
            ResidentDialogue.CODEC.optionalFieldOf("story").forGetter(ResidentDefinition::story),
            Codec.unboundedMap(Identifier.CODEC, ResidentTaskActivity.Definition.CODEC).optionalFieldOf("activities", Map.of()).forGetter(ResidentDefinition::activities),
            Codec.unboundedMap(Identifier.CODEC, ResidentSharedTask.CODEC).optionalFieldOf("shared", Map.of()).forGetter(ResidentDefinition::shared),
            ResidentYsmModel.CODEC.optionalFieldOf("ysm_model", "").forGetter(ResidentDefinition::ysmModel)
    ).apply(instance, (name, radius, offset, reward, dialogue, trial, quests, access, story, activities, shared, ysmModel) ->
            new ResidentDefinition(name, radius, offset, reward, dialogue, trial,
                    quests.orElseGet(ResidentDefinition::defaultQuests), access, story, activities, shared, ysmModel))).validate(ResidentDefinition::validate);

    private DataResult<ResidentDefinition> validate() {
        long distance = Math.abs((long) visitOffset.getX()) + Math.abs((long) visitOffset.getY()) + Math.abs((long) visitOffset.getZ());
        if (name.isBlank() || reward.isBlank() || distance < 3 || distance > 16) {
            return DataResult.error(() -> "Resident needs a name, reward, and a visit point 3–16 blocks from its station");
        }
        if (quests.size() > 512) return DataResult.error(() -> "Resident supports up to 512 quest definitions");
        for (Progress progress : Progress.values()) {
            Dialogue node = dialogue.get(progress);
            if (node == null || node.text().isBlank() || node.action().filter(String::isBlank).isPresent()) {
                return DataResult.error(() -> "Invalid or missing dialogue for " + progress);
            }
            boolean needsAction = switch (progress) {
                case AVAILABLE, READY -> true;
                case ACTIVE -> false;
                case REWARDED, CLEARED -> trial.isPresent();
            };
            if (node.action().isPresent() != needsAction) {
                return DataResult.error(() -> "Incorrect button for " + progress);
            }
        }
        return DataResult.success(this);
    }

    public static ResidentDefinition prototype() {
        return get(PROTOTYPE);
    }

    public static ResidentDefinition get(Identifier role) { return catalog.roles().get(role); }
    public static Map<Identifier, ResidentDefinition> roles() { return catalog.roles(); }
    public static Map<Identifier, ResidentQuest> allQuests() { return catalog.quests(); }

    public static void reload(ResourceManager manager) {
        var converter = FileToIdConverter.json(DIRECTORY);
        var resources = new TreeMap<>(manager.listResources(DIRECTORY, path -> path.getPath().endsWith(".json")));
        // Keep single-resource test managers and legacy pack overrides compatible.
        var prototypePath = converter.idToFile(PROTOTYPE);
        manager.getResource(prototypePath).ifPresent(resource -> resources.put(prototypePath, resource));
        var roles = new TreeMap<Identifier, ResidentDefinition>();
        var quests = new TreeMap<Identifier, ResidentQuest>();
        for (var entry : resources.entrySet()) {
            try (var reader = entry.getValue().openAsReader()) {
                var definition = CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader)).getOrThrow();
                definition.trial().ifPresent(trial -> {
                    if (BuiltInRegistryProviders.DANMAKU_PATTERN.findValue(trial.pattern()).isEmpty())
                        throw new IllegalArgumentException("Unknown trial pattern " + trial.pattern());
                });
                roles.put(converter.fileToId(entry.getKey()), definition);
                definition.quests().forEach((id, quest) -> {
                    if (quests.putIfAbsent(id, quest) != null) throw new IllegalArgumentException("Duplicate quest producer " + id);
                });
            } catch (IOException | RuntimeException error) {
                throw new IllegalStateException("Could not load resident definition " + entry.getKey(), error);
            }
        }
        if (roles.size() > 256 || quests.size() > 4096) throw new IllegalArgumentException("Resident catalog is too large");
        for (var entry : roles.entrySet()) {
            if (!quests.keySet().containsAll(entry.getValue().visibleQuests()))
                throw new IllegalArgumentException("Unknown offered/turn-in quest in " + entry.getKey());
        }
        for (var entry : quests.entrySet()) {
            entry.getValue().validateReferences(quests.keySet()).getOrThrow();
            entry.getValue().validateRewardCapacity();
            java.util.function.Consumer<ResidentQuest.Condition> check = node -> {
                if (node instanceof ResidentQuest.Branch branch && !quests.get(branch.quest()).branches().containsKey(branch.value()))
                    throw new IllegalArgumentException("Unknown branch in " + entry.getKey() + ": " + branch.value());
            };
            entry.getValue().acceptWhen().ifPresent(rule -> rule.visit(check));
            entry.getValue().allObjectives().forEach(rule -> rule.visit(check));
            entry.getValue().turnInWhen().ifPresent(rule -> rule.visit(check));
        }
        ResidentContentValidator.validate(roles, quests);
        catalog = new Catalog(Map.copyOf(roles), Map.copyOf(quests));
    }
}
