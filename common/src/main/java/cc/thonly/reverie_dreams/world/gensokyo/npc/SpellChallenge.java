package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.data.danmaku.DanmakuCombat;
import cc.thonly.reverie_dreams.data.danmaku.SpellScore;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuDefaults;
import cc.thonly.reverie_dreams.data.danmaku.stg.runtime.DanmakuPatternRuntime;
import cc.thonly.reverie_dreams.networking.payload.DanmakuCombatPacket.Effect;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentChallengeResult.Outcome;

/** A survival sequence owned by a single arena round. */
final class SpellChallenge {
    private static final int PHASE_TICKS = 200;
    private static final List<Identifier> PATTERNS = List.of(
            Identifier.parse("reverie_dreams:touhou/th06/s01_001_normal"),
            Identifier.parse("reverie_dreams:touhou/th06/s02_003_normal"),
            Identifier.parse("reverie_dreams:touhou/th06/s03_007_normal"));
    static final ResidentDefinition.Trial TRIAL = new ResidentDefinition.Trial(PATTERNS.getFirst(),
            PHASE_TICKS * PATTERNS.size(), Identifier.parse("reverie_dreams:spell_survival"), "normal", false);

    private final ServerBossEvent bar = new ServerBossEvent(UUID.randomUUID(), Component.empty(), BossEvent.BossBarColor.PURPLE,
            BossEvent.BossBarOverlay.PROGRESS);
    private DanmakuPatternRuntime pattern;
    private SpellScore score;
    private int deadline;

    SpellChallenge(int now) {
        deadline = now + 200;
    }

    @Nullable Outcome tick(ServerPlayer player, ArmorStand opponent, int now) {
        if (!opponent.isAlive() || !DanmakuCombat.armed(player)) return Outcome.EXIT;
        if (DanmakuCombat.target(player) != opponent) {
            if (score != null) return Outcome.EXIT;
            return now >= deadline ? Outcome.TIMEOUT : null;
        }
        if (score == null) {
            score = DanmakuCombat.score(player);
            bar.addPlayer(player);
        } else if (score != DanmakuCombat.score(player)) {
            return Outcome.EXIT;
        }
        if (player.isCreative() || player.getAbilities().flying || player.getAbilities().invulnerable) score.disqualify();
        if (pattern != null && now >= deadline) {
            pattern.stopAndClear();
            pattern = null;
            score.phaseCleared();
            if (score.phases() == PATTERNS.size()) return Outcome.WIN;
        }
        var id = PATTERNS.get(score.phases());
        if (pattern == null) {
            pattern = DanmakuPatternRuntime.castPhase(player.level(), opponent, opponent.getEyePosition(), player, id);
            if (pattern == null) return Outcome.INTERRUPTED;
            deadline = now + PHASE_TICKS;
            DanmakuCombat.cue(player, switch (score.phases()) {
                case 0 -> Effect.PHASE_ONE;
                case 1 -> Effect.PHASE_TWO;
                default -> Effect.PHASE_THREE;
            });
        }
        int left = deadline - now;
        bar.setProgress(left / (float) PHASE_TICKS);
        if (left % 5 == 0) {
            bar.setName(Component.literal((score.phases() + 1) + "/" + PATTERNS.size() + "  ")
                    .append(DanmakuDefaults.displayName(id))
                    .append("  " + ((left + 19) / 20) + "s   " + score.points(false) + " 分"
                            + (score.captured(true) ? "  无伤" : "")));
        }
        return null;
    }

    void close() {
        bar.removeAllPlayers();
        if (pattern != null) pattern.stopAndClear();
    }

    void metrics(Map<Identifier, Double> values, Outcome outcome) {
        if (score == null) return;
        values.put(Identifier.parse("reverie_dreams:score"), (double) score.points(outcome == Outcome.WIN));
        values.put(Identifier.parse("reverie_dreams:grazes"), (double) score.grazes());
        values.put(Identifier.parse("reverie_dreams:precise_dashes"), (double) score.preciseCount());
        values.put(Identifier.parse("reverie_dreams:hits"), (double) score.hits());
        values.put(Identifier.parse("reverie_dreams:bombs"), (double) score.bombs());
        values.put(Identifier.parse("reverie_dreams:phases"), (double) score.phases());
    }

    void settle(ServerPlayer player, Outcome outcome) {
        if (score == null) {
            player.sendSystemMessage(Component.literal("符卡挑战已结束，未开始计分。"));
            return;
        }
        boolean won = outcome == Outcome.WIN;
        player.sendSystemMessage(Component.literal((won ? "符卡挑战通过" : "符卡挑战结束") + "  " + score.points(won)
                + " 分  擦弹 " + score.grazes() + "  精准 " + score.preciseCount()
                + "  受击 " + score.hits() + "  Bomb " + score.bombs()));
        if (score.captured(won)) {
            DanmakuCombat.cue(player, Effect.CAPTURE);
            player.getInventory().placeItemBackInInventory(new ItemStack(RDItems.POINT.asItem()));
            player.sendSystemMessage(Component.literal("无伤收取！额外 3000 分，获得 1 个点。"));
        }
    }
}
