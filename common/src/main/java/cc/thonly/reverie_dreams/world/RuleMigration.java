package cc.thonly.reverie_dreams.world;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.ReverieDreamsConfiguration;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleMap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.SavedDataStorage;

import java.util.ArrayList;
import java.util.List;

import static cc.thonly.reverie_dreams.world.RDBuiltInGameRules.ALLOW_MANUAL_CUSTOMER_MODE;
import static cc.thonly.reverie_dreams.world.RDBuiltInGameRules.ALLOW_MULTIPLAYER_TIME_STOP;
import static cc.thonly.reverie_dreams.world.RDBuiltInGameRules.DO_AQUATIC_SPAWNING;
import static cc.thonly.reverie_dreams.world.RDBuiltInGameRules.DO_FAIRY_SPAWNING;
import static cc.thonly.reverie_dreams.world.RDBuiltInGameRules.DO_GENSOKYO_NPCS;
import static cc.thonly.reverie_dreams.world.RDBuiltInGameRules.DO_GHOST;
import static cc.thonly.reverie_dreams.world.RDBuiltInGameRules.MAX_NPC_UPGRADED_HEALTH;
import static cc.thonly.reverie_dreams.world.RDBuiltInGameRules.MAX_UPGRADED_HEALTH;
import static cc.thonly.reverie_dreams.world.RDBuiltInGameRules.NPC_AUTO_LOGISTICS;
import static cc.thonly.reverie_dreams.world.RDBuiltInGameRules.NPC_CLAIM_EMPTY_CHESTS;
import static cc.thonly.reverie_dreams.world.RDBuiltInGameRules.PROTECT_GENSOKYO_BUILDINGS;

/** Per save. This runs before GameRules populates missing entries with their registered defaults. */
public final class RuleMigration extends SavedData {
    private static final Codec<RuleMigration> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("schemaVersion").forGetter(s -> s.schema),
            Codec.INT.fieldOf("gameRuleMigrationVersion").forGetter(s -> s.revision),
            Codec.BOOL.fieldOf("importedLegacyConfig").forGetter(s -> s.legacy),
            Codec.STRING.listOf().fieldOf("importedRules").forGetter(s -> s.imported)
    ).apply(i, RuleMigration::new));
    private static final SavedDataType<RuleMigration> TYPE = new SavedDataType<>(ReverieDreams.id("game_rule_migration"),
            () -> new RuleMigration(1, 0, false, List.of()), CODEC, DataFixTypes.LEVEL);

    private final int schema;
    private int revision;
    private boolean legacy;
    private final List<String> imported;

    private RuleMigration(int schema, int revision, boolean legacy, List<String> imported) {
        this.schema = schema;
        this.revision = revision;
        this.legacy = legacy;
        this.imported = new ArrayList<>(imported);
    }

    public static GameRuleMap apply(SavedDataStorage storage, GameRuleMap map) {
        storage.computeIfAbsent(TYPE).upgrade(map, ReverieDreams.config());
        return map;
    }

    @SuppressWarnings("deprecation")
    private void upgrade(GameRuleMap map, ReverieDreamsConfiguration old) {
        if (revision >= 1) return;
        // Only pre-migration RD saves have do_ghost but no complete set of new rules.
        // Fresh saves may contain either an empty map or all the choices from the creation UI.
        legacy = map.has(DO_GHOST.value()) && !(map.has(PROTECT_GENSOKYO_BUILDINGS.value())
                && map.has(DO_FAIRY_SPAWNING.value()) && map.has(DO_AQUATIC_SPAWNING.value())
                && map.has(DO_GENSOKYO_NPCS.value()) && map.has(ALLOW_MULTIPLAYER_TIME_STOP.value())
                && map.has(ALLOW_MANUAL_CUSTOMER_MODE.value()) && map.has(MAX_UPGRADED_HEALTH.value())
                && map.has(MAX_NPC_UPGRADED_HEALTH.value()) && map.has(NPC_AUTO_LOGISTICS.value())
                && map.has(NPC_CLAIM_EMPTY_CHESTS.value()));
        if (legacy) {
            // map.set(DO_GHOST.value(), map.get(DO_GHOST.value()) && old.enableGhostSpawn);
            // imported.add(DO_GHOST.value().getIdentifier().toString());
            supply(map, DO_FAIRY_SPAWNING, old.enableYouseiSpawn);
            supply(map, DO_AQUATIC_SPAWNING, old.enableAquaticSpawn);
            supply(map, DO_GENSOKYO_NPCS, old.enableGensokyoNpcs);
            supply(map, ALLOW_MULTIPLAYER_TIME_STOP, old.enableTimeStoppingMultiplayer);
            supply(map, ALLOW_MANUAL_CUSTOMER_MODE, old.enableManualCustomerMode);
            supply(map, MAX_UPGRADED_HEALTH, Math.clamp(old.maxUpgradedHealthValue, 1, 1024));
            supply(map, MAX_NPC_UPGRADED_HEALTH, Math.clamp(old.maxNpcUpgradedHealthValue, 1, 1024));
            supply(map, NPC_AUTO_LOGISTICS, old.npcWorkAutoLogistics);
            supply(map, NPC_CLAIM_EMPTY_CHESTS, old.chestSortClaimEmptyChests);
            map.setDirty();
        }
        revision = 1;
        setDirty();
    }

    private <T> void supply(GameRuleMap map, Holder<GameRule<T>> holder, T value) {
        var rule = holder.value();
        if (!map.has(rule)) {
            map.set(rule, value);
            imported.add(rule.getIdentifier().toString());
        }
    }
}
