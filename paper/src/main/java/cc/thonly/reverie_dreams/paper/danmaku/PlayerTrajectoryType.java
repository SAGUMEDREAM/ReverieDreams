package cc.thonly.reverie_dreams.paper.danmaku;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Player-facing templates only. The old pattern library is still used by scripted attacks. */
public enum PlayerTrajectoryType {
    RAMP_SHOT, LOB_SHOT, BEAT_BURST, RANGE_CONVERGENCE,
    WEAVE_SHOT("abandoned_mineshaft"), RETURN_ARC("shipwreck_treasure"),
    CORKSCREW_SHOT("end_city_treasure"), WALL_RICOCHET("trial_chambers/supply"),
    NEEDLE_PIERCE("pillager_outpost"),
    STAR_FORK, PLUNGE_SHOT, GROUND_SKIMMER, PROXIMITY_SEED, LANE_SWEEP, SHORT_GUIDANCE, INTERCEPT_SHOT;

    private static final Map<String, PlayerTrajectoryType> TYPES = Arrays.stream(values())
            .collect(Collectors.toUnmodifiableMap(PlayerTrajectoryType::id, Function.identity()));
    public static final List<String> IDS = Arrays.stream(values()).map(PlayerTrajectoryType::id).toList();
    private final String id = "reverie_dreams:" + name().toLowerCase(Locale.ROOT);
    private final String lootTable;

    PlayerTrajectoryType() { this.lootTable = null; }
    PlayerTrajectoryType(String chest) { this.lootTable = "minecraft:chests/" + chest; }

    public String id() { return id; }
    public String translationKey() { return id.replace(':', '.'); }
    public static PlayerTrajectoryType fromId(String id) { return TYPES.get(id); }
    public static PlayerTrajectoryType forChest(String key) {
        for (var type : values()) if (key.equals(type.lootTable)) return type;
        return null;
    }
}
