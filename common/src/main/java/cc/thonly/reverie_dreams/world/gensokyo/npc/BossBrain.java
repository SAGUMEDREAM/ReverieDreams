package cc.thonly.reverie_dreams.world.gensokyo.npc;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossRoster.Style.BEAT;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossRoster.Style.BLOOM;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossRoster.Style.PINCER;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossRoster.Style.RIPOSTE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossRoster.Style.RUSH;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossRoster.Style.SNIPE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossRoster.Style.STEP;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossRoster.Style.WHEEL;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Path.ANCHOR;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Path.BASE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Path.BREAK_AWAY;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Path.CHASE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Path.CROSS;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Path.DIVE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Path.DRIFT;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Path.FLANK;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Path.MIRROR;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Path.REWIND;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Path.SWEEP;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Path.WEAVE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Aim.CENTER;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Aim.CUT_OFF;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Aim.ECHO;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Aim.LEAD;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossBrain.Aim.LOCK;

/**
 * A brain belongs to a single duel, not a roster entry or an arena slot. Decisions are
 * committed for one telegraphed action. The next decision sees the player's response.
 */
abstract class BossBrain {
    enum Path { BASE, DRIFT, CHASE, BREAK_AWAY, SWEEP, MIRROR, DIVE, ANCHOR, CROSS, WEAVE, REWIND, FLANK }
    enum Aim { LOCK, LEAD, ECHO, CUT_OFF, CENTER }
    enum Move {
        CHARGE(RUSH, BASE, LOCK, 0), INTERCEPT(RUSH, CHASE, LEAD, -3),
        POUNCE(RUSH, DIVE, CUT_OFF, 1), RETURN(RUSH, REWIND, ECHO, -2),
        AIM(SNIPE, ANCHOR, LOCK, 2), LEAD_SHOT(SNIPE, FLANK, LEAD, -2),
        VOLLEY(SNIPE, SWEEP, CUT_OFF, 3), RANGE(SNIPE, BREAK_AWAY, LOCK, 0),
        SPIN(WHEEL, BASE, LOCK, 2), VORTEX(WHEEL, CHASE, CENTER, 0),
        CIRCLE(WHEEL, WEAVE, ECHO, -2), SPIRAL(WHEEL, DRIFT, LEAD, 1),
        TRAP(PINCER, ANCHOR, ECHO, 0), GATE(PINCER, MIRROR, CUT_OFF, 2),
        CROSS_FIRE(PINCER, CROSS, LOCK, -2), CORNER(PINCER, FLANK, LEAD, 0),
        GUARD(RIPOSTE, ANCHOR, LOCK, 3), REFLECT(RIPOSTE, MIRROR, LEAD, 0),
        BAIT(RIPOSTE, BREAK_AWAY, ECHO, -2), PARRY(RIPOSTE, CHASE, CUT_OFF, 1),
        FADE(STEP, BREAK_AWAY, ECHO, -2), SWAP(STEP, CROSS, LOCK, 0),
        DOUBLE(STEP, REWIND, ECHO, 2), BLINK(STEP, FLANK, LEAD, -3),
        TRIPLE(BEAT, BASE, LOCK, -2), CHORD(BEAT, SWEEP, LEAD, 0),
        ECHO_SHOT(BEAT, REWIND, ECHO, 2), PULSE(BEAT, MIRROR, CUT_OFF, -1),
        FLOWER(BLOOM, ANCHOR, LOCK, 3), CURTAIN(BLOOM, DRIFT, CENTER, 0),
        SCATTER(BLOOM, WEAVE, LEAD, 1), BURST(BLOOM, DIVE, LOCK, -1);

        final BossRoster.Style attack;
        final Path path;
        final Aim aim;
        final int delay;
        Move(BossRoster.Style attack, Path path, Aim aim, int delay) {
            this.attack = attack;
            this.path = path;
            this.aim = aim;
            this.delay = delay;
        }
    }

    record Observation(int bar, boolean spell, boolean enhanced, double health, double distance,
                       double lane, double lateral, double advance, boolean focus, boolean firing,
                       int hits, int grazes, int bombs, int dashes) {}

    // Each character can retain its own counters in addition to this common observation history.
    int turn, round, bar, still, pressure, dodges, repeats;
    boolean spell, enhanced, low, near, far, edge, focus, firing, hurt, hit, grazed, bomb, dash,
            rushing, fleeing, reversed, changedLane, moving, left, first;
    double lane, speed, health;
    Move last, before;
    private Observation prior;

    final Move next(Observation obs) {
        return next(obs, false);
    }

    final Move next(Observation obs, boolean field) {
        first = prior == null || prior.bar != obs.bar;
        bar = obs.bar;
        if (first) {
            round = 0;
            still = pressure = dodges = repeats = 0;
            last = before = null;
        }
        spell = obs.spell;
        enhanced = obs.enhanced;
        health = obs.health;
        low = health < .42;
        near = obs.distance < 4.25;
        far = obs.distance > 8.2;
        lane = obs.lane;
        left = lane < 0;
        edge = Math.abs(lane) > 4.1;
        speed = Math.abs(obs.lateral);
        focus = obs.focus;
        firing = obs.firing;
        hurt = !first && health < prior.health - .005;
        hit = !first && obs.hits > prior.hits;
        grazed = !first && obs.grazes > prior.grazes;
        bomb = !first && obs.bombs > prior.bombs;
        dash = !first && obs.dashes > prior.dashes;
        moving = speed > .045 || Math.abs(obs.advance) > .05;
        rushing = obs.advance < -.08;
        fleeing = obs.advance > .08;
        reversed = !first && obs.lateral * prior.lateral < -.003;
        changedLane = !first && lane * prior.lane < -1;
        still = moving ? 0 : still + 1;
        pressure = hurt ? pressure + 1 : 0;
        dodges = hit ? 0 : dodges + 1;
        Move selected = decide();
        // Keep deliberate two-beat combinations. Break a third loop with a telegraphed
        // response, and feed that actual move back into this character's own memory.
        if (field && selected == last && repeats >= 2) {
            Move counter = near ? Move.RANGE : edge ? Move.GATE : moving ? Move.LEAD_SHOT : Move.SCATTER;
            selected = counter != last ? counter : Move.FADE;
        }
        repeats = last == selected ? repeats + 1 : 1;
        before = last;
        last = selected;
        prior = obs;
        round++;
        turn++;
        return selected;
    }

    static BossBrain create(String role) {
        return BossRoster.require(role).newBrain();
    }

    abstract Move decide();
    abstract String hint();
}
