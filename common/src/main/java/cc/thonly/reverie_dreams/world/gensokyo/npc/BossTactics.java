package cc.thonly.reverie_dreams.world.gensokyo.npc;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.DELAY;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.FLANK;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.LANCE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.PIN;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.PULSE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.TRAP;

/** All clocks are combat ticks, including time spent in a combo, recovery or stagger. */
final class BossTactics {
    enum Habit { NONE, SHIELD, DISTANT, CLOSE, STATIC, CIRCLING, DASHING }
    private final BossKit kit;
    private int nextSkill = 48, nextHeavy, nextReply, rotation;
    private int shields, far, near, still, strafing, lastDash = -1, dashAt = -1000, doubleDashUntil;
    private int protectedUntil, staggerUntil, lastHit = -1000;
    private double strain;

    BossTactics(BossKit kit) {
        this.kit = kit;
    }

    void forgetTarget() {
        shields = far = near = still = strafing = doubleDashUntil = 0;
        lastDash = -1;
        dashAt = -1000;
    }

    void observe(int now, double distance, double speed, double lateral, boolean shield, int dashes) {
        shields = shield ? shields + 1 : Math.max(0, shields - 1);
        far = distance > 10 ? far + 1 : 0;
        near = distance < 3.6 ? near + 1 : 0;
        still = speed < .035 ? still + 1 : 0;
        strafing = Math.abs(lateral) < .05 ? 0
                : lateral > 0 ? Math.max(0, strafing) + 1 : Math.min(0, strafing) - 1;
        if (lastDash >= 0 && dashes > lastDash) {
            if (now - dashAt <= 65) doubleDashUntil = now + 70;
            dashAt = now;
        }
        lastDash = dashes;
        if (now - lastHit > 65) strain = Math.max(0, strain - .35);
    }

    Habit habit(int now) {
        if (shields >= 16) return Habit.SHIELD;
        if (now < doubleDashUntil) return Habit.DASHING;
        if (near >= 25) return Habit.CLOSE;
        if (Math.abs(strafing) >= 20) return Habit.CIRCLING;
        if (far >= 35) return Habit.DISTANT;
        if (still >= 32) return Habit.STATIC;
        return Habit.NONE;
    }

    static BossKit.Skill reply(Habit habit) {
        return switch (habit) {
            case SHIELD -> FLANK;
            case DASHING -> DELAY;
            case CLOSE -> PULSE;
            case CIRCLING -> TRAP;
            case DISTANT -> LANCE;
            case STATIC -> PIN;
            case NONE -> throw new IllegalArgumentException("No observed habit");
        };
    }

    // Preserve the signature opener. A reaction replaces one regular slot, never a second attack.
    BossKit.Skill choose(int now, float roll) {
        if (now < nextSkill || staggered(now)) return null;
        boolean intuitive = kit.passives().contains(BossKit.Passive.INSTINCT);
        Habit habit = habit(now);
        BossKit.Skill skill;
        if (rotation > 0 && now >= nextReply && habit != Habit.NONE && roll < (intuitive ? .65f : .35f)) {
            nextReply = now + 270;
            skill = reply(habit);
        } else {
            skill = kit.rotation().get(rotation % 3);
            if (skill.heavy() && now < nextHeavy) return null;
            rotation++;
        }
        nextSkill = now + 108;
        if (skill.heavy()) nextHeavy = now + 260;
        return skill;
    }

    int poise() { return (int) Math.ceil(100 - strain); }
    boolean staggered(int now) { return now < staggerUntil; }
    boolean protectedAt(int now) { return now < protectedUntil; }

    boolean hit(int now, float damage, int maximum) {
        if (damage <= 0) return false;
        return weaken(now, Math.min(36, 7 + 145.0 * damage / maximum));
    }

    boolean counter(int now) { return weaken(now, 40); }

    private boolean weaken(int now, double points) {
        if (protectedAt(now)) return false;
        lastHit = now;
        strain += points;
        if (strain < 100) return false;
        strain = 0;
        staggerUntil = now + 40;
        protectedUntil = staggerUntil + 80;
        nextSkill = Math.max(nextSkill, staggerUntil + 20);
        return true;
    }
}
