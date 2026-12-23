package cc.thonly.reverie_dreams.world;

import cc.thonly.reverie_dreams.entity.aquatic.AquaticSpecies;
import cc.thonly.reverie_dreams.registry.content.entity.RDAquaticEntities;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;
import net.minecraft.world.level.gamerules.GameRules;

import java.util.HashSet;
import java.util.Set;

/** Remove disabled entries before the weighted draw. Never mutate the biome or structure list. */
public final class SpawnRuleFilter {
    private static final Set<EntityType<?>> FAIRIES = new HashSet<>();
    private static final Set<EntityType<?>> AQUATIC = new HashSet<>();

    static {
        for (var rule : EntityBiomeSpawns.RULES) if (rule.fairy()) FAIRIES.add(rule.entity().get());
        for (var species : AquaticSpecies.values()) AQUATIC.add(RDAquaticEntities.type(species).value());
    }

    private SpawnRuleFilter() {}

    public static WeightedList<SpawnerData> filter(WeightedList<SpawnerData> original, GameRules rules, MobCategory category) {
        boolean aquatic = category == MobCategory.WATER_AMBIENT && !rules.get(RDBuiltInGameRules.DO_AQUATIC_SPAWNING.value());
        boolean fairy = category == MobCategory.MONSTER && !rules.get(RDBuiltInGameRules.DO_FAIRY_SPAWNING.value());
        boolean ghost = category == MobCategory.MONSTER && !rules.get(RDBuiltInGameRules.DO_GHOST.value());
        if (!aquatic && !fairy && !ghost) return original;
        var entries = original.unwrap();
        for (int i = 0; i < entries.size(); i++) {
            if (disabled(entries.get(i).value().type(), aquatic, fairy, ghost)) {
                var allowed = new java.util.ArrayList<>(entries);
                allowed.removeIf(entry -> disabled(entry.value().type(), aquatic, fairy, ghost));
                return WeightedList.of(allowed);
            }
        }
        return original;
    }

    private static boolean disabled(EntityType<?> type, boolean aquatic, boolean fairy, boolean ghost) {
        return ghost && type == RDEntityTypes.GHOST.value() || fairy && FAIRIES.contains(type) || aquatic && AQUATIC.contains(type);
    }
}
