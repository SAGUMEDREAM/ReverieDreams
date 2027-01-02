package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.data.danmaku.DanmakuCombat;
import cc.thonly.reverie_dreams.data.danmaku.SpellScore;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuSpawner;
import cc.thonly.reverie_dreams.entity.misc.DanmakuEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Per-bar attack memory. Pattern runtimes own their own projectiles independently. */
final class BossAttacks implements BossArtFrame.Cast {
    private final BossRoster.Entry entry;
    private final ArenaOpponent boss;
    private ServerPlayer player;
    private final BossFlight flight;
    private final BossPlan plan;
    private final BossPlan.Bar phase;
    private int emitted;
    private final List<DanmakuEntity> marked = new ArrayList<>();
    private Vec3 snapshot;
    private Vec3 oldAim;
    private Vec3 predicted;
    private int calling;
    private final List<DanmakuEntity> bullets = new ArrayList<>();
    private final boolean enhanced;
    private Vec3 mark;
    private Vec3 previous;
    private final BossBrain brain;
    private SpellScore score;
    private ChallengeStats stats;
    private final int bar;
    private BossBrain.Move action;
    private Vec3 priorTarget, targetAtDecision, previousPosition;
    private Vec3 travel = Vec3.ZERO;
    private double lane;
    private int period, side;
    private int cycle;
    private int beat;
    private int priorHits;
    private Vec3 destination;
    private double pace;
    private final BossTuning tuning;
    private final BossCounter counter;
    private final BossPhrase phrase, closing;
    private boolean closingWave;
    private final BossScore style;
    private final DuelCast cast;
    private final boolean finale;
    private int silence;
    private boolean response;
    private final BossSequence sequence;
    private final BossAbilities abilities;
    private final boolean contact;
    private int ordinaryAge, nextSequence, chains;
    private List<ServerPlayer> fighters;
    private boolean closed;

    BossAttacks(BossPlan plan, ArenaOpponent boss, ServerPlayer player, BossFlight flight, int index,
                BossBrain brain, SpellScore score, ChallengeStats stats) {
        this.stats = stats;
        this.brain = brain;
        this.score = score;
        this.bar = index;
        this.plan = plan;
        var entry = plan.entry();
        this.phase = plan.bars().get(index);
        this.tuning = plan.stage() && !phase.spell() ? BossTuning.forTier(plan.difficulty()) : null;
        this.counter = tuning == null ? null : new BossCounter();
        this.entry = entry;
        this.style = BossScore.style(entry.id());
        this.phrase = new BossPhrase(this, flight, boss);
        this.closing = new BossPhrase(this, flight, boss);
        this.cast = phase.spell() && phase.card().patternFactory() == null
                ? new DuelCast(DuelPatterns.require(phase.card().id()), plan.difficulty()) : null;
        this.finale = index == plan.bars().size() - 1;
        this.boss = boss;
        this.player = player;
        this.flight = flight;
        enhanced = phase.enhanced();
        fighters = List.of(player);
        var combo = phase.spell() ? null : BossCombos.forRole(entry.id());
        contact = combo != null && combo.hasContact();
        sequence = combo == null ? null : new BossSequence(plan, combo, enhanced, boss, flight);
        abilities = phase.spell() ? null : new BossAbilities(plan, boss, flight, this, index);
        if (abilities != null) boss.bindAbilities(abilities);
        nextSequence = (enhanced || contact && player.distanceTo(boss) <= 4.5) ? 0 : signaturePeriod();
        priorHits = boss.damagingHits();
    }

    void participants(List<ServerPlayer> players) {
        fighters = List.copyOf(players);
    }

    @Override public List<ServerPlayer> fighters() { return fighters; }
    @Override public List<ServerPlayer> viewers() { return fighters; }
    BossAbilities abilities() { return abilities; }
    boolean ordinaryFire() { return sequence != null && sequence.state() == BossSequence.State.IDLE; }
    String status() { return abilities == null ? "" : abilities.status(); }
    void onInterrupt(Consumer<ServerPlayer> reward) {
        if (abilities != null) abilities.onInterrupt(reward);
    }

    void stagger() {
        flight.stop();
        sequence.cancel();
        if (counter != null) counter.close();
        response = closingWave = false;
        phrase.reset();
        closing.reset();
        clearShots();
        // Resume on a complete phrase. Never release a canceled strike or rewind the phase clock.
        ordinaryAge = nextSequence;
        nextSequence += signaturePeriod();
        beat = silence = 0;
    }

    private int signaturePeriod() {
        return Math.max(50, phase.cadence() * 2);
    }

    void retarget(ServerPlayer next, SpellScore points, ChallengeStats counters) {
        if (abilities != null) abilities.retarget();
        flight.stop();
        previous = previousPosition = null;
        if (counter != null) counter.close();
        if (sequence != null) {
            sequence.cancel();
            clearShots();
            ordinaryAge = silence = 0;
            nextSequence = signaturePeriod();
            targetAtDecision = snapshot = null;
        }
        response = false;
        player = next;
        score = points;
        stats = counters;
        phrase.reset();
        closing.reset();
        if (cast != null) cast.cancel();
        priorTarget = null;
        travel = Vec3.ZERO;
        beat = 0;
    }

    void tick(int age) {
        if (closed) return;
        destination = null;
        int before = emitted;
        boolean spell = phase.spell();
        bullets.removeIf(Entity::isRemoved);
        Vec3 target = player.getBoundingBox().getCenter();
        if (priorTarget != null) {
            Vec3 observed = target.subtract(priorTarget).multiply(1, 0, 1);
            travel = observed.lengthSqr() > 4 ? Vec3.ZERO : travel.lerp(observed, .34);
        }
        priorTarget = target;
        if (sequence != null) {
            // Counter recovery runs in real combat ticks even when a chain suspends ordinary fire.
            boolean recoveringFromCounter = silence > 0;
            if (recoveringFromCounter) silence--;
            if (abilities.tick(age, player, travel, stats.dashes(), score, sequence.state() == BossSequence.State.IDLE)) return;
            // When a counter ends on the boundary, let the promised follow-up take this slot first.
            boolean openingPressure = age >= 12 && age < phase.openingTicks() && boss.barFraction() <= .65f;
            if (ordinaryAge > 0 && (ordinaryAge == nextSequence || openingPressure)
                    && sequence.state() == BossSequence.State.IDLE && !recoveringFromCounter
                    && abilities.tryArt(player, travel, score, stats.dashes())) {
                if (counter != null) counter.close();
                response = closingWave = false;
                beat = 0;
                return;
            }
            if (ordinaryAge == nextSequence && sequence.state() == BossSequence.State.IDLE) {
                if (ordinaryAge > 0 && silence == 0 && abilities.tryStart(player, travel, score)) {
                    beat = 0;
                    return;
                }
                nextSequence += signaturePeriod();
                sequence.begin((chains++ & 1) == 0 ? 1 : -1);
                flight.stop();
                beat = 0;
            }
            if (sequence.state() != BossSequence.State.IDLE) {
                sequence.tick(this, player, fighters, travel);
                priorHits = boss.damagingHits();
                return;
            }
            age = ordinaryAge++;
        }
        if (beat == 0) choose(target);
        if (spell) {
            double wave = Math.sin(age * .045);
            move(1.45 * wave, .4 + .2 * Math.cos(age * .08), -.45);
            if (cast != null) {
                emitted += cast.tick(age, boss, player, flight, target, entry.color(), plan.difficulty().speed, bullets);
            }
        } else {
            // Alternate the reactive AI with authored formations. Return to the AI
            // during the recovery so the next observation can react to a dodge.
            if (enhanced && (age / phraseLength() + bar / 2) % 3 == 0 && silence == 0) {
                move(2.4 * Math.sin(age * .06), .42, -.3);
                playPhrase(style, age, target);
            } else normal(age, target);
            signature(age, target);
            if (abilities.stunned()) return;
        }
        if (cast == null && age % 120 == 0) {
            closingWave = finale && (age == 0 || boss.barFraction() <= .45f);
        }
        if (closingWave && age % 120 < 40 && silence == 0)
            closing.play(style.answer(), age % 120, age % 240 < 120 ? 1 : -1, target, travel, -1);
        if (cast == null && emitted > before) {
            boss.fireSound(DuelSound.normal(entry.bullet().getPath(), action.attack, emitted - before));
        }
        priorHits = boss.damagingHits();
        if (destination != null && silence == 0) {
            int window = period - beat;
            if (sequence != null) window = Math.min(window, nextSequence - age);
            double gap = spell || contact ? 2 : 4;
            flight.reposition(abilities == null ? destination : abilities.destination(destination, player),
                    pace * plan.difficulty().movement, player.position(), gap, window, entry.color());
        }
        flight.tick(player.position(), plan.stage());
        if (abilities != null && silence == 0) abilities.afterMove(flight.takeAfterimage(), target);
        // SOURCE_FACING cards inherit this pose. A horizontal cast from a hovering boss flies over the player.
        flight.face(target);
        if (++beat >= period) {
            beat = 0;
            cycle++;
        }
    }

    private int phraseLength() { return 48 - plan.difficulty().spread * 2; }

    private void playPhrase(BossScore score, int age, Vec3 target) {
        int length = phraseLength();
        int wave = age / length;
        boolean answer = ((wave + bar / 2) & 1) != 0;
        phrase.play(answer ? score.answer() : score.lead(), age % length, wave % 4 < 2 ? 1 : -1,
                target, travel, plan.difficulty().spread);
    }

    private void choose(Vec3 target) {
        lane = target.subtract(flight.home).dot(flight.right);
        var held = player.getMainHandItem();
        action = brain.next(new BossBrain.Observation(bar, phase.spell(), enhanced,
                boss.barFraction(), player.distanceTo(boss), lane,
                travel.dot(flight.right), travel.dot(flight.forward), player.isShiftKeyDown(),
                player.isUsingItem() || !held.isEmpty() && player.getCooldowns().isOnCooldown(held),
                score.hits(), score.grazes(), score.bombs(), stats.dashes()), plan.stage());
        side = Math.abs(lane) > 1 ? (lane < 0 ? -1 : 1) : (cycle % 2 == 0 ? 1 : -1);
        period = Math.max(26, phase.cadence() + action.delay);
        previousPosition = previous == null ? flight.home : previous.add(0, -boss.getEyeHeight(), 0);
        previous = boss.getEyePosition();
        if (!phase.spell()) {
            Vec3 lead = travel.scale(7);
            if (lead.lengthSqr() > 4) lead = lead.normalize().scale(2);
            mark = switch (action.aim) {
                case LEAD -> target.add(lead);
                case ECHO -> targetAtDecision == null ? target : targetAtDecision;
                case CUT_OFF -> target.add(flight.right.scale(Math.abs(lane) > 4 ? -side : Math.signum(travel.dot(flight.right))));
                case CENTER -> target.subtract(flight.right.scale(lane * .55));
                case LOCK -> target;
            };
        }
        targetAtDecision = target;
    }

    private void normal(int age, Vec3 target) {
        if (beat == 0 && entry.id().equals("prismriver")) boss.setDuelSkin(entry.skin(cycle));
        double wave = Math.sin(age * .052);
        double hover = .4 + .18 * Math.cos(age * .1);
        int width = (enhanced ? 7 : 5) + plan.difficulty().spread;
        switch (action.attack) {
            case RUSH -> {
                // Open a firing lane. Only a telegraphed combo can make contact.
                move(side * (contact ? 1.6 : 3.1), hover, contact ? .8 : -.85);
                if (beat == 6) warn(mark);
                if (beat == 15) fan(boss.getEyePosition(), mark, width, 17, 0, .24f);
            }
            case SNIPE -> {
                move(side * 2.65, hover, -.65);
                if (beat == 4) warn(mark);
                if (beat == 14 || beat == 19 || (enhanced && beat == 24))
                    fan(boss.getEyePosition(), mark, 3, 8, 0, .44f);
            }
            case WHEEL -> {
                move(2.8 * wave, hover, .9 * Math.cos(age * .052));
                if (beat >= 6 && beat <= 24 && beat % 6 == 0)
                    fan(boss.getEyePosition(), mark, width, 19, side * (beat - 15), .23f);
            }
            case PINCER -> {
                move(1.6 * wave, hover, -.5);
                for (int sign = -1; sign <= 1; sign += 2) {
                    Vec3 wing = flight.at(sign * 3.9, 1.45, .4);
                    if (beat == 4) warn(wing);
                    if (beat == (sign == side ? 12 : 19)) fan(wing, mark, width, 12, 0, .26f);
                }
            }
            case RIPOSTE -> {
                move(-2.4 * wave, hover, -.3);
                // A hit cuts the wait short, never the telegraph or recovery.
                int trigger = period - 18;
                if (beat >= 4 && beat < trigger && boss.damagingHits() != priorHits) beat = trigger;
                if (beat == trigger) {
                    if (action.aim == BossBrain.Aim.LOCK) mark = target;
                    warn(boss.getEyePosition());
                }
                if (beat == trigger + 8) fan(boss.getEyePosition(), mark, width, 13, 0, .32f);
            }
            case STEP -> {
                if (beat == 2) warn(previous);
                move(side * 3.45, hover, -.5);
                if (beat == 10) fan(previous, mark, 3, 15, 0, .24f);
                if (beat == 21) fan(boss.getEyePosition(), target, width, 13, 0, .27f);
            }
            case BEAT -> {
                move(2.6 * wave, .25 + .55 * Math.abs(Math.sin(beat * Math.PI / 7)), 0);
                if (beat == 6 || beat == 13 || beat == 20)
                    fan(boss.getEyePosition(), action.aim == BossBrain.Aim.LOCK ? target : mark, beat == 20 ? width : 3, 13, side * (beat - 13), .26f);
            }
            case BLOOM -> {
                move(1.25 * wave, hover, -.75);
                if (beat == 8) fan(boss.getEyePosition(), mark, width + 2, 16, 0, .18f);
                if (beat == 18) fan(boss.getEyePosition(), mark, width + 1, 16, 0, .29f);
            }
        }
    }

    // Snapshot an aim point before the attack. A later dodge must be able to beat the telegraph.
    private void signature(int age, Vec3 target) {
        var style = plan.signature();
        int interval = signaturePeriod();
        int t = age % interval;
        if (t == 0) {
            calling = age / interval;
            oldAim = snapshot == null ? target : snapshot;
            snapshot = target;
            Vec3 motion = travel;
            predicted = target.add(motion.lengthSqr() > .09 ? motion.normalize().scale(2.4) : motion.scale(8));
            marked.clear();
            warn(boss.getEyePosition());
        }
        if (counter != null) {
            if (t == 0) {
                response = calling % 2 == 0;
                if (response) counter.begin(plan, calling / 2, boss, player, flight, score.grazes(), stats.dashes());
            }
            if (response && counter.test(t, boss, player, flight, score.grazes(), stats.dashes())) {
                stats.countered();
                clearShots();
                silence = 18;
                abilities.countered();
            }
            if (silence > 0) return;
        }
        int side = calling % 2 == 0 ? 1 : -1;
        int count = Math.max(2, style.lanes() + plan.difficulty().spread);
        double angle = style.angle();
        Vec3 origin = boss.getEyePosition();
        var technique = style.technique();
        if (technique == BossSignature.Technique.QUEST) {
            technique = switch (calling % 5) {
                case 0 -> BossSignature.Technique.ORBIT;
                case 1 -> BossSignature.Technique.SEAL;
                case 2 -> BossSignature.Technique.PILLAR;
                case 3 -> BossSignature.Technique.CROSS;
                default -> BossSignature.Technique.SUN;
            };
        }
        if (technique == BossSignature.Technique.WORLDS) {
            technique = switch (calling % 3) {
                case 0 -> BossSignature.Technique.PURE;
                case 1 -> BossSignature.Technique.MIRAGE;
                default -> BossSignature.Technique.COMET;
            };
        }
        int priorShots = emitted;
        switch (technique) {
            case STOP, FREEZE -> {
                boolean clock = technique == BossSignature.Technique.STOP;
                if (t == 6) {
                    int first = bullets.size();
                    if (clock) {
                        for (int i : new int[]{-1, 1}) fan(flight.at(i * 2.8, 1.45, 1), snapshot, count, angle, 0, .32f);
                    } else fan(origin, snapshot, count + 2, angle, 0, .24f);
                    marked.addAll(bullets.subList(first, bullets.size()));
                }
                if (t == 12) {
                    for (var shot : marked) if (!shot.isRemoved()) {
                        shot.freezeMotion(clock ? 16 : 10);
                        warn(shot.position());
                    }
                }
                if (!clock && t == 22) {
                    int i = 0;
                    for (var shot : marked) if (!shot.isRemoved()) {
                        if (tooClose(shot.position(), .29 * plan.difficulty().speed)) { shot.discard(); continue; }
                        var direction = snapshot.subtract(shot.position()).normalize();
                        shot.redirect(direction.yRot(i++ % 2 == 0 ? .24f : -.24f).scale(.29 * plan.difficulty().speed));
                    }
                }
            }
            case PALM, CUT -> {
                boolean cut = technique == BossSignature.Technique.CUT;
                if (t == 0) steer(flight.at(side * 2.4, .3, 2), cut ? .4 : .34);
                var ghost = flight.at(side * 2.5, 1.2, 1.1);
                if (t == 6) warn(ghost);
                if (t == 12) fan(origin, snapshot, count, angle, side * 10, cut ? .43f : .28f);
                if (t == (cut ? 18 : 24)) fan(ghost, snapshot, count, angle, -side * 10, .32f);
            }
            case QUAD, DOLL, TURRET -> {
                boolean quad = technique == BossSignature.Technique.QUAD;
                int nodes = quad ? 4 : technique == BossSignature.Technique.DOLL ? 3 : 2;
                for (int i = 0; i < nodes; i++) {
                    var source = flight.at((i - (nodes - 1) * .5) * (quad ? 2.2 : 3), 1.2 + i % 2 * .4, i % 2);
                    if (i == 0 && counter != null) source = counter.emitter(source);
                if (t == 4 || t == 8) warn(source);
                    if (t == 14 + i * (quad ? 1 : 5) || nodes == 2 && t == 28 + i * 4)
                        fan(source, t > 24 ? target : snapshot, count, angle, 0, .25f);
                }
            }
            case GAP, MIRAGE, CROSS -> {
                Vec3 a = flight.at(side * 3.6, 1.6, 1), b = flight.at(-side * 3.6, .9, 2);
                if (t == 5) { warn(a); warn(b); }
                if (t == 13) fan(a, snapshot, count, angle, 0, .28f);
                if (t == 21) fan(b, technique == BossSignature.Technique.MIRAGE ? oldAim : snapshot, count, angle, 0, .28f);
                if (technique == BossSignature.Technique.GAP && t == 31)
                    fan(flight.at(side * 2.9, 1.1, 4.2), target, count, angle, 0, .23f);
                if (technique == BossSignature.Technique.CROSS && t == 27) fan(origin, snapshot, 3, angle, 0, .38f);
            }
            case ORBIT, FIREFLY, WIND -> {
                if (t >= 8 && t <= 36 && t % 4 == 0) {
                    double u = side * t * .14;
                    var source = flight.at(Math.sin(u) * 3, 1.5 + .5 * Math.cos(u), .65);
                    boolean wind = technique == BossSignature.Technique.WIND;
                    fan(source, technique == BossSignature.Technique.FIREFLY ? target : snapshot, Math.max(2, count / 2),
                            angle, wind ? side * (t - 20) * 2 : 0, wind ? .32f : .205f);
                }
            }
            case CHORD, PULSE, PURE -> {
                if (t == 9 || t == 19 || t == 29) {
                    boolean pure = technique == BossSignature.Technique.PURE;
                    int n = pure ? count + 6 : count;
                    fan(origin, snapshot, n, pure ? 360.0 / n : angle, (t - 19) * side * 1.2,
                            technique == BossSignature.Technique.CHORD ? .17f + t * .006f : .23f);
                    if (technique == BossSignature.Technique.PULSE && t == 29)
                        fan(origin, target, n, angle, 0, .35f);
                }
            }
            case MINE, PILLAR, RAIN -> {
                boolean high = technique != BossSignature.Technique.MINE;
                int nodes = Math.min(count, 5);
                for (int i = 0; i < nodes; i++) {
                    double offset = (i - (nodes - 1) * .5) * 1.45;
                    Vec3 spot = snapshot.add(flight.right.scale(offset));
                    if (t == 5) warn(spot);
                    if (t == 16 + i * (technique == BossSignature.Technique.RAIN ? 3 : 1)) {
                        Vec3 source = high ? spot.add(0, 2.6, 0) : spot.add(flight.forward.scale(-2));
                        fan(source, high ? spot.add(flight.forward.scale(.3)) : snapshot,
                                technique == BossSignature.Technique.PILLAR ? 1 : 3, angle, 0, high ? .27f : .17f);
                    }
                }
            }
            case COMET, PREDICT, MIND, ECHO -> {
                var aim = technique == BossSignature.Technique.ECHO ? oldAim : predicted;
                if (t == 5) warn(aim);
                if (technique == BossSignature.Technique.MIND) {
                    if (t == 16) fan(origin, aim, count, angle, 0, .26f);
                    if (t == 27) {
                    boolean recovering = player.getCooldowns().isOnCooldown(player.getMainHandItem());
                    fan(origin, recovering ? target : snapshot, player.isShiftKeyDown() ? 3 : 6, angle, 0, .31f);
                }
                } else if (t == 16 || t == 22 || technique == BossSignature.Technique.COMET && t == 28)
                    fan(origin, aim, count, angle, side * (t - 16), .32f + t * .003f);
            }
            case BAT, BLIND -> {
                var source = flight.at(side * 3.1, 1, 3);
                if (t == 0) steer(source.add(0, -.6, 0), .38);
                if (t == 3) warn(source);
                if (t == 16) fan(origin, snapshot, count, angle, 0, .29f);
                if (t == 26) fan(technique == BossSignature.Technique.BLIND ? flight.at(-side * 3, 1.2, 2) : origin,
                        target, 3, angle, 0, .32f);
            }
            case REVERSE, ECLIPSE -> {
                if (t == 8) {
                    int first = bullets.size();
                    fan(origin, snapshot, count, angle, 0, .17f);
                    marked.addAll(bullets.subList(first, bullets.size()));
                }
                if (t == 21) for (var shot : marked) if (!shot.isRemoved()) {
                    if (tooClose(shot.position(), .3)) { shot.discard(); continue; }
                    if (technique == BossSignature.Technique.REVERSE) shot.redirect(origin.subtract(shot.position()).normalize().scale(.3));
                    else shot.redirect(target.subtract(shot.position()).normalize().scale(.27));
                }
            }
            case BLOOM, SUN, SEAL, PHOENIX -> {
                if (t == 9 || t == 21 || t == 33 && (enhanced || technique == BossSignature.Technique.SUN)) {
                    var source = technique == BossSignature.Technique.SEAL ? flight.at(t == 9 ? -2 : 2, 1.3, 1) : origin;
                    int n = technique == BossSignature.Technique.BLOOM ? count + t / 9 : count;
                    fan(source, snapshot, n, angle, (t - 21) * 1.5, .18f + t * .004f);
                    if (technique == BossSignature.Technique.PHOENIX) fan(flight.at(0, .4, 1), target, 3, 15, 0, .25f);
                }
            }
            case QUEST, WORLDS -> throw new IllegalStateException("Unresolved multi-step technique");
        }
        if (emitted > priorShots) boss.fireSound(DuelSound.signature(technique, entry.bullet().getPath()));
    }

    private void move(double x, double y, double z) {
        if (beat != 0) return;
        // Choose the lane once per action. The flight controller owns the trip and recovery.
        double offset = Math.clamp(lane, -3.8, 3.8);
        var desired = switch (action.path) {
            case BASE -> flight.at(x, y, z);
            case DRIFT -> flight.at(side * 2.4, y, -.6);
            case CHASE -> flight.at(offset * .86, y, 1.9);
            case BREAK_AWAY -> flight.at(-side * 3.3, .7, -1.1);
            case SWEEP -> flight.at(-side * 3.75, y, .5);
            case MIRROR -> flight.at(-offset, y, .3);
            case DIVE -> flight.at(offset, .3, 2.65);
            case ANCHOR -> flight.at(.35 * x, .38, -.45);
            case CROSS -> flight.at(boss.position().subtract(flight.home).dot(flight.right) > 0 ? -3.6 : 3.6, y, 1.4);
            case WEAVE -> flight.at(cycle % 2 == 0 ? 3 : -3, y, .9);
            case REWIND -> previousPosition;
            case FLANK -> flight.at(side * 3.8, .6, 1.7);
        };
        // Authored cards keep their original emitter timeline. Limit casts to the back of the field.
        if (phase.spell()) desired = flight.home.lerp(desired, .44);
        double speed = action.attack == BossRoster.Style.STEP ? .40 : .32;
        steer(desired, speed);
    }

    void steer(Vec3 point, double speed) {
        destination = point;
        pace = speed;
    }

    void warn(Vec3 pos) {
        player.level().sendParticles(ParticleTypes.END_ROD, pos.x, pos.y, pos.z, 6, .16, .16, .16, .012);
    }

    private boolean tooClose(Vec3 source, double speed) {
        double margin = tuning == null ? 1.1 : Math.max(1.65, speed * tuning.reactionTicks() + .5);
        for (var fighter : fighters) {
            if (source.distanceToSqr(fighter.getBoundingBox().getCenter()) < margin * margin) return true;
        }
        return false;
    }

    void turn(DanmakuEntity shot, Vec3 aim, float speed) {
        double velocity = speed * plan.difficulty().speed * (tuning == null ? 1 : tuning.normalSpeed());
        if (tooClose(shot.position(), velocity)) shot.discard();
        else shot.redirect(aim.subtract(shot.position()).normalize().scale(velocity));
    }

    void markFan(List<DanmakuEntity> shots, Vec3 pos, Vec3 target, int count, double angle, float speed) {
        markFan(shots, pos, target, count, angle, 0, speed);
    }

    void markFan(List<DanmakuEntity> shots, Vec3 pos, Vec3 target, int count, double angle,
                 double offset, float speed) {
        int first = bullets.size();
        fan(pos, target, count, angle, offset, speed);
        shots.addAll(bullets.subList(first, bullets.size()));
    }

    @Override public void fan(Vec3 pos, Vec3 target, int count, double spacing, double offset, float speed) {
        fan(pos, target, count, spacing, offset, speed, entry.color());
    }

    void fan(Vec3 pos, Vec3 target, int count, double spacing, double offset, float speed, int color) {
        if (!flight.open(pos)) {
            if (!phase.spell()) return;
            pos = boss.getEyePosition();
            if (!flight.open(pos)) return;
        }
        if (pos.distanceToSqr(player.getBoundingBox().getCenter()) < (phase.spell() ? 4 : 1.15)) return;
        speed *= (float) plan.difficulty().speed;
        if (tuning != null) speed *= (float) tuning.normalSpeed();
        if (!phase.spell() && (silence > 0 || tooClose(pos, speed))) return;
        var aim = DanmakuCombat.Aim.towards(target.subtract(pos));
        for (int i = 0; i < count && bullets.size() < 96; i++) {
            float yaw = aim.yaw() + (float) (offset + (i - (count - 1) * .5) * spacing);
            var bullet = DanmakuSpawner.spawn(player.level(), boss, pos, aim.pitch(), yaw,
                    entry.bullet(), color, .85f, speed, 70);
            if (bullet != null) {
                if (abilities != null) {
                    bullet.disableNoteRicochet();
                    abilities.infuse(bullet, i);
                }
                if (tuning != null) {
                    var stats = bullet.getDanmakuProperties();
                    bullet.setDanmakuProperties(stats.withDamage(tuning.damage(stats.damage())));
                }
                bullets.add(bullet);
                emitted++;
            }
        }
    }

    int live() { return bullets.size(); }
    int emitted() { return emitted; }

    void clear() {
        closed = true;
        if (abilities != null) abilities.close();
        flight.stop();
        if (sequence != null) sequence.cancel();
        if (counter != null) counter.close();
        clearShots();
    }

    @Override public void clearShots() {
        if (cast != null) cast.cancel();
        marked.clear();
        bullets.forEach(Entity::discard);
        bullets.clear();
    }
}
