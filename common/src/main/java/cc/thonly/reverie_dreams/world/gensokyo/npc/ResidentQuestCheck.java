package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import cc.thonly.reverie_dreams.entity.ai.YoukaiRelations;
import cc.thonly.reverie_dreams.registry.content.GensokyoLandmarks;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EquipmentSlot;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Read-only predicates shared by live conditions and event snapshots. */
public record ResidentQuestCheck(Probe probe, Optional<Identifier> target, Optional<Identifier> dimension,
                                 Optional<Box> area, String value, double min, double max) implements ResidentQuest.Condition {
    public enum Probe implements StringRepresentable {
        DIMENSION, BIOME, REGION, LANDMARK, TIME, MOON, WEATHER, HEALTH, FOOD, LEVEL, GAMEMODE,
        EFFECT, HAS_ITEM, HELD, EQUIPPED, REPUTATION, ADVANCEMENT, ATTRIBUTE, METRIC, FACT, ACTIVE_QUEST, FAILED_QUEST, STAGE;
        static final Codec<Probe> CODEC = StringRepresentable.fromEnum(Probe::values);
        @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }
    public record Box(BlockPos min, BlockPos max) {
        static final Codec<Box> CODEC = RecordCodecBuilder.<Box>create(instance -> instance.group(
                BlockPos.CODEC.fieldOf("min").forGetter(Box::min),
                BlockPos.CODEC.fieldOf("max").forGetter(Box::max)
        ).apply(instance, Box::new)).validate(box -> box.min.getX() <= box.max.getX()
                && box.min.getY() <= box.max.getY() && box.min.getZ() <= box.max.getZ()
                ? DataResult.success(box) : DataResult.error(() -> "region min must not exceed max"));
        public Box { min = min.immutable(); max = max.immutable(); }
        boolean contains(BlockPos point) {
            return point.getX() >= min.getX() && point.getX() <= max.getX()
                    && point.getY() >= min.getY() && point.getY() <= max.getY()
                    && point.getZ() >= min.getZ() && point.getZ() <= max.getZ();
        }
    }
    public record Snapshot(Identifier dimension, Identifier biome, BlockPos position, long time, int moon,
                           boolean sky, boolean rain, boolean thunder, Map<Identifier, String> attributes,
                           Map<Identifier, Double> metrics) {
        public static final Codec<Snapshot> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Identifier.CODEC.fieldOf("dimension").forGetter(Snapshot::dimension),
                Identifier.CODEC.fieldOf("biome").forGetter(Snapshot::biome),
                BlockPos.CODEC.fieldOf("position").forGetter(Snapshot::position),
                Codec.LONG.fieldOf("time").forGetter(Snapshot::time),
                Codec.intRange(0, 7).fieldOf("moon").forGetter(Snapshot::moon),
                Codec.BOOL.fieldOf("sky").forGetter(Snapshot::sky),
                Codec.BOOL.fieldOf("rain").forGetter(Snapshot::rain),
                Codec.BOOL.fieldOf("thunder").forGetter(Snapshot::thunder),
                Codec.unboundedMap(Identifier.CODEC, Codec.STRING).fieldOf("attributes").forGetter(Snapshot::attributes),
                Codec.unboundedMap(Identifier.CODEC, Codec.DOUBLE).fieldOf("metrics").forGetter(Snapshot::metrics)
        ).apply(instance, Snapshot::new));
        public Snapshot {
            position = position.immutable(); attributes = Map.copyOf(attributes); metrics = Map.copyOf(metrics);
        }
        public static Snapshot capture(ServerPlayer player) {
            return capture(player.level(), player.blockPosition());
        }
        public static Snapshot capture(ServerLevel level, BlockPos position) {
            long time = level.getDefaultClockTime();
            return new Snapshot(level.dimension().identifier(), level.getBiome(position).unwrapKey().orElseThrow().identifier(),
                    position, Math.floorMod(time, 24000), (int) Math.floorMod(Math.floorDiv(time, 24000), 8),
                    level.dimensionType().hasSkyLight() && level.dimensionType().defaultClock().isPresent(), level.isRaining(), level.isThundering(), Map.of(), Map.of());
        }
        public Snapshot with(Map<Identifier, String> attributes, Map<Identifier, Double> metrics) {
            var addedAttributes = new HashMap<>(this.attributes); addedAttributes.putAll(attributes);
            var addedMetrics = new HashMap<>(this.metrics); addedMetrics.putAll(metrics);
            return new Snapshot(dimension, biome, position, time, moon, sky, rain, thunder, addedAttributes, addedMetrics);
        }
    }

    public static final MapCodec<ResidentQuestCheck> CODEC = RecordCodecBuilder.<ResidentQuestCheck>mapCodec(instance -> instance.group(
            Probe.CODEC.fieldOf("probe").forGetter(ResidentQuestCheck::probe),
            Identifier.CODEC.optionalFieldOf("target").forGetter(ResidentQuestCheck::target),
            Identifier.CODEC.optionalFieldOf("dimension").forGetter(ResidentQuestCheck::dimension),
            Box.CODEC.optionalFieldOf("area").forGetter(ResidentQuestCheck::area),
            Codec.STRING.optionalFieldOf("value", "").forGetter(ResidentQuestCheck::value),
            Codec.DOUBLE.optionalFieldOf("min", 1.0).forGetter(ResidentQuestCheck::min),
            Codec.DOUBLE.optionalFieldOf("max", Double.MAX_VALUE).forGetter(ResidentQuestCheck::max)
    ).apply(instance, ResidentQuestCheck::new)).validate(check -> {
        if (!Double.isFinite(check.min) || !Double.isFinite(check.max) || check.min > check.max)
            return DataResult.error(() -> "invalid numeric predicate bounds");
        boolean needsTarget = switch (check.probe) {
            case DIMENSION, BIOME, LANDMARK, EFFECT, HAS_ITEM, HELD, EQUIPPED, REPUTATION, ADVANCEMENT, ATTRIBUTE, METRIC, FACT, ACTIVE_QUEST, FAILED_QUEST, STAGE -> true;
            default -> false;
        };
        if (check.target.isPresent()) {
            var id = check.target.get();
            if (Set.of(Probe.HAS_ITEM, Probe.HELD, Probe.EQUIPPED).contains(check.probe) && !BuiltInRegistries.ITEM.containsKey(id))
                return DataResult.error(() -> "unknown predicate item " + id);
            if (check.probe == Probe.EFFECT && !BuiltInRegistries.MOB_EFFECT.containsKey(id)) return DataResult.error(() -> "unknown effect " + id);
            if (check.probe == Probe.REPUTATION && (!id.getNamespace().equals("reverie_dreams") || !Set.of("human", "fairy", "yokai", "deity", "oni", "immortal", "celestial", "lunarian", "house_of_eternity").contains(id.getPath())))
                return DataResult.error(() -> "unknown reputation " + id);
        }
        if (needsTarget && check.target.isEmpty()) return DataResult.error(() -> "predicate needs target: " + check.probe);
        if (check.probe == Probe.REGION && (check.area.isEmpty() || check.dimension.isEmpty()))
            return DataResult.error(() -> "region needs dimension and area");
        if (switch (check.probe) { case WEATHER, GAMEMODE, ATTRIBUTE -> check.value.isBlank(); default -> false; })
            return DataResult.error(() -> "predicate needs value: " + check.probe);
        return DataResult.success(check);
    });

    @Override public ResidentQuest.Kind kind() { return ResidentQuest.Kind.CHECK; }
    @Override public boolean test(ResidentQuestBook.Context context) { return truth(context) == ResidentQuest.Truth.TRUE; }
    @Override public ResidentQuest.Truth truth(ResidentQuestBook.Context context) {
        var snapshot = context.snapshot();
        var player = context.player();
        if (probe == Probe.ACTIVE_QUEST || probe == Probe.FAILED_QUEST || probe == Probe.STAGE) {
            var id = target.orElseThrow(); var attempt = context.profile().journal().attempts().get(id);
            boolean result = switch (probe) { case ACTIVE_QUEST -> context.profile().active().containsKey(id);
                case FAILED_QUEST -> attempt != null && !attempt.failure().isEmpty();
                case STAGE -> attempt != null && attempt.stage().toString().equals(value); default -> false; };
            return result ? ResidentQuest.Truth.TRUE : ResidentQuest.Truth.FALSE;
        }
        if (probe == Probe.FACT) return value.equals(context.profile().journal().facts().getOrDefault(target.orElseThrow(), ""))
                ? ResidentQuest.Truth.TRUE : ResidentQuest.Truth.FALSE;
        if (snapshot == null) return ResidentQuest.Truth.UNKNOWN;
        if (dimension.isPresent() && !GensokyoWorlds.matchesDimension(context.server(), dimension.get(), snapshot.dimension())) return ResidentQuest.Truth.FALSE;
        Identifier id = target.orElse(null);
        Boolean result = switch (probe) {
            case DIMENSION -> GensokyoWorlds.matchesDimension(context.server(), id, snapshot.dimension());
            case BIOME -> id.equals(snapshot.biome());
            case REGION -> area.orElseThrow().contains(snapshot.position());
            case LANDMARK -> GensokyoWorlds.matchesDimension(context.server(), RDBuiltinLevels.GENSOKYO.identifier(), snapshot.dimension())
                    && GensokyoLandmarks.get(id).map(landmark -> range(landmark.horizontalDistance(snapshot.position().getX() + .5,
                    snapshot.position().getZ() + .5))).orElse(false);
            case TIME -> snapshot.sky() ? range(snapshot.time()) : null;
            case MOON -> snapshot.sky() ? range(snapshot.moon()) : null;
            case WEATHER -> snapshot.sky() ? value.equals(snapshot.thunder() ? "thunder" : snapshot.rain() ? "rain" : "clear") : null;
            case ATTRIBUTE -> snapshot.attributes().containsKey(id) ? value.equals(snapshot.attributes().get(id)) : null;
            case METRIC -> snapshot.metrics().containsKey(id) ? range(snapshot.metrics().get(id)) : null;
            default -> player == null ? null : playerState(player, id);
        };
        return result == null ? ResidentQuest.Truth.UNKNOWN : result ? ResidentQuest.Truth.TRUE : ResidentQuest.Truth.FALSE;
    }

    private Boolean playerState(ServerPlayer player, Identifier id) {
        return switch (probe) {
            case HEALTH -> range(player.getHealth());
            case FOOD -> range(player.getFoodData().getFoodLevel());
            case LEVEL -> range(player.experienceLevel);
            case GAMEMODE -> value.equals(player.gameMode().getName());
            case EFFECT -> BuiltInRegistries.MOB_EFFECT.get(id).map(player::getEffect)
                    .map(effect -> range(effect.getAmplifier() + 1)).orElse(false);
            case HAS_ITEM -> {
                int amount = 0;
                for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                    var stack = player.getInventory().getItem(slot);
                    if (BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(id)) amount += stack.getCount();
                }
                yield range(amount);
            }
            case HELD -> BuiltInRegistries.ITEM.getKey(player.getMainHandItem().getItem()).equals(id);
            case EQUIPPED -> {
                boolean equipped = false;
                for (var slot : EquipmentSlot.values()) if (slot.isArmor() && BuiltInRegistries.ITEM.getKey(player.getItemBySlot(slot).getItem()).equals(id)) equipped = true;
                yield equipped;
            }
            case REPUTATION -> {
                var reputation = YoukaiRelations.reputation(player);
                Integer points = switch (id.getPath()) {
                    case "human" -> reputation.getHuman(); case "fairy" -> reputation.getFairy(); case "yokai" -> reputation.getYokai();
                    case "deity" -> reputation.getDeity(); case "oni" -> reputation.getOni(); case "immortal" -> reputation.getImmortal();
                    case "celestial" -> reputation.getCelestial(); case "lunarian" -> reputation.getLunarian();
                    case "house_of_eternity" -> reputation.getHouseOfEternity(); default -> null;
                };
                yield points == null ? null : range(points);
            }
            case ADVANCEMENT -> {
                var advancement = player.level().getServer().getAdvancements().get(id);
                yield advancement == null ? null : player.getAdvancements().getOrStartProgress(advancement).isDone();
            }
            default -> null;
        };
    }
    private boolean range(double number) { return number >= min && number <= max; }
}
