package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.data.danmaku.DanmakuCombat;
import cc.thonly.reverie_dreams.data.danmaku.SpellScore;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuDefaults;
import cc.thonly.reverie_dreams.data.danmaku.stg.runtime.DanmakuPatternRuntime;
import cc.thonly.reverie_dreams.networking.payload.DanmakuCombatPacket.Effect;
import cc.thonly.reverie_dreams.networking.payload.CombatVisuals;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentChallengeResult.Outcome;

/** Survival follows a lock. A knockout duel owns its score even with both hands empty. */
final class SpellChallenge {
    static final int LOAD_TIMEOUT = 60 * 20;
    private static final int PREPARE_TICKS = 60;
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

    private final ChallengeStats stats;
    private final BossDuel duel;
    private final Map<UUID, ResidentPrototype.ArenaConnection> loading = new HashMap<>();
    private final int enteredAt;
    private Integer readyAt;

    SpellChallenge(int now) {
        this(now, null);
    }

    SpellChallenge(int now, ChallengeStats stats) {
        this(now, stats, null);
    }

    SpellChallenge(int now, ChallengeStats stats, @Nullable BossDuel duel) {
        this.stats = stats;
        this.duel = duel;
        enteredAt = now;
        if (duel == null) deadline = now + 200;
    }

    void join(ServerPlayer player, ChallengeStats personal) {
        if (duel == null) return;
        duel.join(player, personal);
        // Every duel enters from outside the arena dimension. Only a fresh load packet counts.
        var connection = (ResidentPrototype.ArenaConnection) player.connection;
        connection.reverie_dreams$awaitArenaLoad();
        loading.put(player.getUUID(), connection);
    }

    boolean loading() {
        return !loading.isEmpty();
    }

    boolean tickLoadTimeout(UUID id, int now) {
        var connection = loading.get(id);
        if (connection == null) return false;
        if (connection.reverie_dreams$arenaReady()) {
            loading.remove(id);
            return false;
        }
        return now - enteredAt >= LOAD_TIMEOUT;
    }

    int loadingTicks(int now) {
        return duel == null ? 0 : (readyAt == null ? now : readyAt) - enteredAt;
    }

    void depart(UUID id) {
        loading.remove(id);
        if (duel != null) duel.depart(id, bar);
    }

    @Nullable SpellScore duelScore(UUID id) {
        return duel == null ? null : duel.score(id);
    }

    private boolean started;

    @Nullable Outcome tick(ServerPlayer player, ArenaOpponent opponent, int now) {
        if (!opponent.isAlive() || player.isSpectator()) return Outcome.EXIT;
        if (duel != null) {
            duel.updateViewers(bar);
            if (!started) {
                if (loading()) {
                    bar.setName(Component.literal("等待玩家加载世界  ·  " + loading.size() + " 人"));
                    return null;
                }
                if (readyAt == null) {
                    readyAt = now;
                    deadline = now + PREPARE_TICKS;
                }
                // The legacy training room also supports its original immediate lock start.
                if (now < deadline && (duel.field() || DanmakuCombat.target(player) != opponent)
                        && !duel.prepare(now - readyAt, PREPARE_TICKS)) {
                    int left = deadline - now;
                    bar.setProgress(left / (float) PREPARE_TICKS);
                    bar.setName(Component.empty().append(opponent.getName()).append("  ·  准备  " + Math.ceilDiv(left, 20))
                            .append("  ·  全员潜行跳过"));
                    return null;
                }
                started = true;
            }
            long begin = System.nanoTime();
            var outcome = duel.tick(now, bar);
            duel.profile(System.nanoTime() - begin, now % 20 == 0 ? player.level().getServer().getAverageTickTimeNanos() : 0);
            return outcome;
        }
        if (!DanmakuCombat.armed(player)) return Outcome.EXIT;
        if (!DanmakuCombat.maintainsLock(player, opponent)) {
            if (score != null) return Outcome.EXIT;
            return now >= deadline ? Outcome.TIMEOUT : null;
        }
        if (score == null) {
            if (DanmakuCombat.target(player) == null) return now >= deadline ? Outcome.TIMEOUT : null;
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
            pattern = DanmakuPatternRuntime.castPhase(player.level(), opponent, opponent.getEyePosition(), player,
                    id, score.phases() + 1, PHASE_TICKS);
            if (pattern == null) return Outcome.INTERRUPTED;
            if (stats != null) stats.startPhase(now);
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
        if (duel != null) duel.close();
        if (pattern != null) pattern.stopAndClear();
    }

    void metrics(Map<Identifier, Double> values, Outcome outcome, UUID id) {
        var score = duel == null ? this.score : duelScore(id);
        if (score == null) return;
        values.put(Identifier.parse("reverie_dreams:eligible"), score.eligible() ? 1.0 : 0.0);
        values.put(Identifier.parse("reverie_dreams:score"), (double) score.points(outcome == Outcome.WIN));
        values.put(Identifier.parse("reverie_dreams:grazes"), (double) score.grazes());
        values.put(Identifier.parse("reverie_dreams:precise_dashes"), (double) score.preciseCount());
        values.put(Identifier.parse("reverie_dreams:hits"), (double) score.hits());
        values.put(Identifier.parse("reverie_dreams:bombs"), (double) score.bombs());
        values.put(Identifier.parse("reverie_dreams:phases"), (double) score.phases());
        if (duel != null) {
            values.put(Identifier.parse("reverie_dreams:expired_spells"), (double) score.expiredSpells());
            values.put(Identifier.parse("reverie_dreams:expired_normals"), (double) score.expiredNormals());
        }
        if (score.captured(outcome == Outcome.WIN) && (duel == null || !duel.field())) {
            values.put(Identifier.parse("reverie_dreams:capture_point"), 1.0);
        }
    }

    void showVictory(ServerPlayer player) {
        var score = duel == null ? this.score : duelScore(player.getUUID());
        if (score != null) {
            CombatVisuals.send(player, new CombatVisuals.Result(score.captured(true), score.points(true),
                    score.grazes(), score.preciseCount(), score.hits(), score.bombs()));
        }
    }
}
