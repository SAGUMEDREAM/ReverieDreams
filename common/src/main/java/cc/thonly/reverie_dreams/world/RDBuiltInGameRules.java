package cc.thonly.reverie_dreams.world;

import cc.thonly.reverie_dreams.registry.MCBuiltInRegistries;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.serialization.Codec;
import net.minecraft.core.Holder;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;
import net.minecraft.world.level.gamerules.GameRuleType;
import net.minecraft.world.level.gamerules.GameRuleTypeVisitor;

public class RDBuiltInGameRules {
    /** Legacy save key used by RuleMigration to recognize worlds predating the other rules. */
    @Deprecated(forRemoval = false)
    public static final Holder<GameRule<Boolean>> DO_GHOST = flag("do_ghost", GameRuleCategory.SPAWNING, false);
    public static final Holder<GameRule<Boolean>> FREE_CHOICE_OF_ROLE = flag("free_choice_of_role", GameRuleCategory.MISC, false);
    public static final Holder<GameRule<Boolean>> PROTECT_GENSOKYO_FROM_CREEPERS =
            flag("protect_gensokyo_from_creepers", GameRuleCategory.MOBS, true);
    public static final Holder<GameRule<Boolean>> DO_FAIRY_SPAWNING = flag("do_fairy_spawning", GameRuleCategory.SPAWNING, true);
    public static final Holder<GameRule<Boolean>> DO_AQUATIC_SPAWNING = flag("do_aquatic_spawning", GameRuleCategory.SPAWNING, true);
    public static final Holder<GameRule<Boolean>> DO_GENSOKYO_NPCS = flag("do_gensokyo_npcs", GameRuleCategory.SPAWNING, true);
    public static final Holder<GameRule<Boolean>> ALLOW_MULTIPLAYER_TIME_STOP =
            flag("allow_multiplayer_time_stop", GameRuleCategory.PLAYER, false);
    public static final Holder<GameRule<Boolean>> ALLOW_MANUAL_CUSTOMER_MODE =
            flag("allow_manual_customer_mode", GameRuleCategory.MOBS, false);
    public static final Holder<GameRule<Integer>> MAX_UPGRADED_HEALTH = health("max_upgraded_health", GameRuleCategory.PLAYER, 40);
    public static final Holder<GameRule<Integer>> MAX_NPC_UPGRADED_HEALTH = health("max_npc_upgraded_health", GameRuleCategory.MOBS, 1024);

    public static final Holder<GameRule<Boolean>> NPC_CLAIM_EMPTY_CHESTS = flag("npc_claim_empty_chests", GameRuleCategory.MOBS, true);
    public static final Holder<GameRule<Boolean>> NPC_AUTO_LOGISTICS = flag("npc_auto_logistics", GameRuleCategory.MOBS, true);
    public static final Holder<GameRule<Boolean>> PROTECT_GENSOKYO_BUILDINGS =
            flag("protect_gensokyo_buildings", GameRuleCategory.SPAWNING, true);

    private static Holder<GameRule<Boolean>> flag(String id, GameRuleCategory category, boolean initial) {
        return MCBuiltInRegistries.GAME_RULE.register(id, () -> new GameRule<>(category, GameRuleType.BOOL,
                BoolArgumentType.bool(), GameRuleTypeVisitor::visitBoolean, Codec.BOOL,
                value -> value ? 1 : 0, initial, FeatureFlagSet.of()));
    }

    private static Holder<GameRule<Integer>> health(String id, GameRuleCategory category, int initial) {
        return MCBuiltInRegistries.GAME_RULE.register(id, () -> new GameRule<>(category, GameRuleType.INT,
                IntegerArgumentType.integer(1, 1024), GameRuleTypeVisitor::visitInteger, Codec.intRange(1, 1024),
                value -> value, initial, FeatureFlagSet.of()));
    }

    public static void initialize() {
    }
}
