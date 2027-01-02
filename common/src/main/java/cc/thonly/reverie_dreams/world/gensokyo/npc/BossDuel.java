package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.advancement.JourneyGoal;
import cc.thonly.reverie_dreams.data.danmaku.DanmakuCombat;
import cc.thonly.reverie_dreams.data.danmaku.SpellScore;
import cc.thonly.reverie_dreams.world.gensokyo.npc.BossTimeline.State;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.phys.AABB;

import java.util.UUID;
import java.util.List;
import java.util.LinkedHashMap;
import cc.thonly.reverie_dreams.data.danmaku.stg.runtime.DanmakuPatternRuntime;
import cc.thonly.reverie_dreams.networking.payload.DanmakuCombatPacket.Effect;
import cc.thonly.reverie_dreams.networking.payload.SpellcardCuePacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentChallengeResult.Outcome;

/** One fight per lease. Health, attack timeline and focus are shared. Each fighter owns a score. */
final class BossDuel {
    private final BossPlan plan;
    private final BossBrain brain;
    private final BossRoster.Entry entry;
    private final ArenaOpponent boss;
    private final BossFlight flight;
    private final BossPageant pageant;
    private final UUID session;
    private BossAttacks attacks;
    private DanmakuPatternRuntime pattern;
    private DanmakuPatternRuntime.Tally tally;
    private Runnable endCue;
    private record Fighter(ServerPlayer player, SpellScore score, ChallengeStats stats, BossCover cover) {}
    private BossSkillField coverField;
    private List<ServerPlayer> party = List.of();
    private final LinkedHashMap<UUID, Fighter> fighters = new LinkedHashMap<>();
    private Fighter focus;
    private boolean opened;

    void join(ServerPlayer player, ChallengeStats stats) {
        JourneyGoal.SPELL_RULES.grant(player);
        fighters.put(player.getUUID(), new Fighter(player, new SpellScore(), stats, new BossCover()));
        updateTargets();
    }

    private void updateTargets() {
        party = fighters.values().stream().map(Fighter::player).toList();
        if (attacks != null) attacks.participants(party);
    }

    SpellScore score(UUID id) {
        var member = fighters.get(id);
        return member == null ? null : member.score;
    }

    void depart(UUID id, ServerBossEvent bar) {
        var member = fighters.remove(id);
        if (member == null) return;
        updateTargets();
        bar.removePlayer(member.player);
        if (opened) signal(BossBattleEvents.Stage.CLOSE, member.player);
        if (!fighters.isEmpty() && attacks != null && !boss.broken() && clock.index() < plan.bars().size()) {
            // Use the solo plan every time. Keep damage already dealt and scale only the unfinished work.
            int maximum = BossTuning.partyHealth(plan.bars().get(clock.index()).hp(), fighters.size());
            float before = boss.barHealth();
            boss.resizeBar(maximum, boss.barFraction() * maximum);
            for (var fighter : fighters.values()) fighter.stats.reducePhaseTarget(before - boss.barHealth());
        }
        if (focus == member && !fighters.isEmpty()) {
            focus = fighters.firstEntry().getValue();
            boss.focus(focus.player);
            if (attacks != null) attacks.retarget(focus.player, focus.score, focus.stats);
            if (pattern != null) pattern.retargetPhase(member.player, focus.player);
        }
    }

    void updateViewers(ServerBossEvent bar) {
        for (var member : fighters.values()) {
            var player = member.player;
            if (player.isCreative() || player.getAbilities().flying || player.getAbilities().invulnerable)
                member.score.disqualify();
            if (!bar.getPlayers().contains(player)) bar.addPlayer(player);
        }
    }

    void profile(long elapsed, long serverAverage) {
        for (var member : fighters.values()) member.stats.profile(elapsed, serverAverage);
    }

    private final BossTimeline clock;
    private int displayedMaximum;
    private Component title;


    BossDuel(BossRoster.Entry entry, ArenaOpponent boss) {
        this(BossPlan.build(entry, BossPlan.Difficulty.NORMAL), boss, UUID.randomUUID(),
                boss.getBoundingBox().inflate(7), boss.position().add(0, 0, 6));
    }

    BossDuel(BossPlan plan, ArenaOpponent boss, UUID session, AABB bounds, Vec3 spawn) {
        this.plan = plan;
        this.clock = new BossTimeline(plan);
        this.brain = plan.entry().newBrain();
        this.entry = plan.entry();
        this.boss = boss;
        this.session = session;
        this.flight = new BossFlight(boss, bounds, spawn);
        this.pageant = new BossPageant(entry, boss, flight);
        flight.face(spawn.add(0, 1, 0));
        boss.fieldBounds(plan.stage() ? bounds : null);
    }

    boolean prepare(int elapsed, int total) {
        if (elapsed >= 10 && !party.isEmpty() && party.stream().allMatch(ServerPlayer::isShiftKeyDown)) return true;
        pageant.entrance(party, elapsed, total);
        return false;
    }

    @Nullable Outcome tick(int now, ServerBossEvent bar) {
        if (fighters.isEmpty() || clock.state() == State.CLOSED) return Outcome.INTERRUPTED;
        for (var member : fighters.values()) member.stats.observeEquipment(member.player);
        State prior = clock.state();
        boolean held = false;
        if (plan.stage() && clock.active() && !boss.broken()) {
            int elapsed = clock.age(now);
            held = prior == State.SPELL;
            for (var member : fighters.values()) {
                if (elapsed % BossCover.SAMPLE == 0)
                    member.cover.sample(coverField, member.player, member == focus, elapsed);
                held &= member.cover.sheltered();
                if (member.cover.prolonged()) member.score.disqualify();
            }
        }
        State state = clock.tick(now, boss.broken(), held);
        if (held && state == State.SPELL && pattern != null)
            pattern.extendPhaseTo(plan.bars().get(clock.index()).ticks() + clock.age(now) - clock.progress(now));
        if (state == State.VICTORY) return Outcome.WIN;
        if (state == State.FAILED) return Outcome.TIMEOUT;
        if (clock.active() && attacks == null) {
            flight.stop();
            focus = fighters.values().stream().skip(clock.index() % fighters.size()).findFirst().orElseThrow();
            boss.focus(focus.player);
        }
        var player = focus.player;
        if (plan.stage()) flight.follow(player.position());
        if (state == State.BREAK || state == State.EXPIRED) {
            boolean cleared = state == State.BREAK;
            boolean spell = plan.bars().get(clock.index()).spell();
            sample();
            for (var member : fighters.values()) {
                member.stats.endPhase(now, cleared);
                if (cleared) {
                    if (!member.cover.prolonged()) member.score.phaseCleared();
                }
                else if (spell) member.score.spellExpired();
                else member.score.normalExpired();
            }
            boss.setInvulnerable(true);
            clearBar();
            bar.setProgress(0);
            signal(cleared ? BossBattleEvents.Stage.BREAK : BossBattleEvents.Stage.EXPIRED);
            State settled = clock.settle(now);
            boolean won = settled == State.VICTORY;
            BossEffects.release(player, boss, cleared, spell, won);
            if (settled == State.FAILED) return Outcome.TIMEOUT;
            var result = ChallengeText.message(cleared ? "report.cleared" : "report.timeout");
            if (won) {
                for (var member : fighters.values())
                    member.player.sendOverlayMessage(Component.empty().append(entry.name()).append(" · ").append(result));
                BossEffects.victory(player, boss, entry);
                return Outcome.WIN;
            }
            bar.setColor(BossEvent.BossBarColor.WHITE);
            flight.reposition(flight.home, .36, player.position(), 2, plan.difficulty().pause, entry.color());
            bar.setName(Component.empty().append(entry.name()).append(" · ").append(result).append("  ")
                    .append(clock.index() + "/" + plan.bars().size())
                    .append(plan.bars().get(clock.index()).spell() ? "  符卡准备" : "  " + normalTitle() + " 准备"));
        }
        if (!clock.active()) {
            pageant.change(party, plan.difficulty().pause - clock.remaining(now),
                    plan.difficulty().pause, clock.index() == plan.bars().size() - 1);
            if (state == State.DECLARE && prior != State.DECLARE) {
                BossEffects.declare(boss);
                bar.setName(Component.literal("符卡宣言  ").append(BossDeck.title(plan.bars().get(clock.index()).card())));
            }
            if (clock.remaining(now) % 6 == 0) {
                double t = clock.remaining(now) / (double) plan.difficulty().pause;
                for (var member : fighters.values())
                    BossEffects.ring(member.player, boss.position().add(0, 1.6 - t, 0), entry.color(), .4 + 1.5 * t, t);
            }
            flight.tick(player.position(), plan.stage());
            flight.face(player.getBoundingBox().getCenter());
            return null;
        }
        var phase = plan.bars().get(clock.index());
        var card = phase.card();
        if (attacks == null) {
            pageant.clear(party);
            if (plan.stage()) {
                coverField = new BossSkillField(plan, boss, flight, player.position());
                for (var member : fighters.values()) member.cover.reset();
            }
            title = phase.spell() ? BossDeck.title(card) : Component.literal(normalTitle());
            int maximum = BossTuning.partyHealth(phase.hp(), fighters.size());
            boss.openBar(entry.skin(clock.index()), maximum);
            boss.guardOpening(now, phase.openingTicks());
            if (phase.spell() && prior != State.DECLARE) BossEffects.declare(boss);
            else if (!phase.spell() && clock.index() == 0) DuelSound.ARRIVE.play(boss);
            if (phase.spell() || clock.index() == plan.bars().size() - 1) {
                // A single burst at the source. No persistent particles in the player's dodge lane.
                var accent = new DustParticleOptions(entry.color(), .8f);
                for (int i = 0; i < 12; i++) {
                    double a = i * Math.PI / 6;
                    player.level().sendParticles(accent, boss.getX() + 1.15 * Math.cos(a),
                            boss.getY() + .8 + .24 * Math.sin(2 * a), boss.getZ() + 1.15 * Math.sin(a),
                            1, 0, .05, 0, 0);
                }
            }
            attacks = new BossAttacks(plan, boss, player, flight, clock.index(), brain, focus.score, focus.stats);
            attacks.onInterrupt(attacker -> {
                var member = fighters.get(attacker.getUUID());
                if (member != null) {
                    member.score.interruptCast();
                    member.stats.countered();
                }
            });
            updateTargets();
            for (var member : fighters.values())
                member.stats.startPhase(now, phase.ticks(), maximum, phase.spell());
            bar.setColor(phase.spell() ? BossEvent.BossBarColor.PURPLE : BossEvent.BossBarColor.BLUE);
            if (!opened) {
                opened = true;
                signal(BossBattleEvents.Stage.OPEN);
            }
            if (phase.spell()) {
                if (card.patternFactory() == null) {
                    endCue = SpellcardCuePacket.broadcast(player.level(), boss, title, phase.ticks(), clock.index() + 1);
                } else {
                    pattern = DanmakuPatternRuntime.castPhase(player.level(), boss, boss.getEyePosition(), player,
                            card.id(), clock.index() + 1, phase.ticks());
                    if (pattern == null) return Outcome.INTERRUPTED;
                    tally = pattern.measure();
                }
            }
            signal(phase.spell() ? BossBattleEvents.Stage.SPELL : BossBattleEvents.Stage.NORMAL);
            for (var member : fighters.values())
                DanmakuCombat.cue(member.player, clock.index() == 0 ? Effect.PHASE_ONE : clock.index() == 1 ? Effect.PHASE_TWO : Effect.PHASE_THREE);
        }
        int age = clock.age(now);
        if (age % 12 == 0) BossEffects.aura(player, boss, entry, age, phase.spell(), clock.index());
        attacks.tick(age);
        pageant.active(party, attacks.abilities(), age, clock.index() == plan.bars().size() - 1);
        if (plan.stage()) for (var member : fighters.values())
            member.cover.cast(coverField, member.player, party, attacks, age);
        sample();
        float fraction = boss.barFraction();
        if (age % (phase.spell() ? 20 : 5) == 0 || fraction != bar.getProgress() || displayedMaximum != boss.barMaximum()) {
            displayedMaximum = boss.barMaximum();
            bar.setProgress(fraction);
            bar.setName(Component.empty().append(entry.name()).append("  " + (clock.index() + 1) + "/" + plan.bars().size() + "  ")
                    .append(title).append("  " + (int) Math.ceil(boss.barHealth()) + "/" + displayedMaximum
                            + "  " + Math.ceilDiv(phase.ticks() - clock.progress(now), 20) + "s"
                            + (held ? " · 掩体暂停" : "") + attacks.status()));
        }
        return null;
    }

    boolean field() { return plan.stage(); }

    private String normalTitle() {
        return (clock.index() == 0 ? "非符 · " : clock.index() == plan.bars().size() - 1 &&
                plan.signature().technique() == BossSignature.Technique.PHOENIX ?
                "再生 · " : "强化 · ") + plan.signature().name();
    }

    private void signal(BossBattleEvents.Stage stage) {
        for (var member : fighters.values()) signal(stage, member.player);
    }

    private void signal(BossBattleEvents.Stage stage, ServerPlayer viewer) {
        var phase = plan.bars().get(Math.min(clock.index(), plan.bars().size() - 1));
        BossBattleEvents.fire(new BossBattleEvents.Cue(session, viewer, entry.trial().challenge(), plan.difficulty().id,
                stage, Math.min(clock.index() + 1, plan.bars().size()), plan.bars().size(),
                phase.spell() ? phase.card().id() : null, phase.ticks()));
    }

    private void sample() {
        var phase = plan.bars().get(clock.index());
        for (var member : fighters.values()) member.stats.combatSample(phase.spell() ? phase.card().id() : null,
                attacks.emitted() + (tally == null ? 0 : tally.spawned()),
                attacks.live() + (tally == null ? 0 : tally.peak()));
    }

    private void clearBar() {
        pageant.clear(party);
        if (attacks != null) attacks.clear();
        if (pattern != null) pattern.stopAndClear();
        if (endCue != null) endCue.run();
        attacks = null;
        pattern = null;
        endCue = null;
        tally = null;
    }

    void close() {
        if (clock.state() == State.CLOSED) return;
        clock.close();
        boss.fieldBounds(null);
        clearBar();
        if (opened) signal(BossBattleEvents.Stage.CLOSE);
        fighters.clear();
        focus = null;
    }
}
