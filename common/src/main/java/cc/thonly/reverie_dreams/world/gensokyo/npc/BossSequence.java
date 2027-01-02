package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.data.danmaku.DanmakuCombat;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Step;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Strike;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Volley;

/** Owned by one non-spell bar. No scheduled callbacks survive a change of target or bar. */
final class BossSequence {
    enum State { IDLE, WINDUP, ACTIVE, RECOVERY }

    private final BossCombo combo;
    private final BossTelegraph effects;
    private final BossPlan plan;
    private final BossFlight flight;
    private final ArenaOpponent boss;
    private final boolean enhanced;
    private State state = State.IDLE;
    private int step, tick, hand;
    private Vec3 previous;
    private BossMelee melee;
    private BossVolley volley;

    BossSequence(BossPlan plan, BossCombo combo, boolean enhanced, ArenaOpponent boss, BossFlight flight) {
        this.plan = plan;
        this.combo = combo;
        this.enhanced = enhanced;
        this.boss = boss;
        this.flight = flight;
        effects = new BossTelegraph(boss, combo, plan.entry().color());
    }

    State state() { return state; }

    void begin(int hand) {
        this.hand = hand;
        step = tick = 0;
        state = State.WINDUP;
    }

    void cancel() {
        state = State.IDLE;
        melee = null;
        volley = null;
        previous = null;
    }

    void tick(BossAttacks attacks, ServerPlayer focus, List<ServerPlayer> fighters, Vec3 motion) {
        if (state == State.IDLE) return;
        var move = combo.steps().get(step);
        if (state == State.WINDUP) {
            if (tick == 0) lock(move, focus, motion);
            if (melee != null) effects.warnStrike(melee, (Strike) move, tick);
            else volley.warn(effects, tick);
            if (++tick == move.windup()) {
                tick = 0;
                state = State.ACTIVE;
            }
        } else if (state == State.ACTIVE) {
            if (move instanceof Strike hit) {
                float damage = hit.damage() * (enhanced ? 1.07f : 1);
                if (plan.stage()) damage = BossTuning.forTier(plan.difficulty()).damage(damage);
                else damage *= switch (plan.difficulty()) {
                    case EASY -> .7f;
                    case NORMAL -> .9f;
                    case HARD -> 1f;
                    case LUNATIC -> 1.1f;
                };
                melee.apply(boss, flight, fighters, tick, damage, effects);
            } else {
                int before = attacks.emitted();
                volley.fire(attacks, effects, tick);
                int count = attacks.emitted() - before;
                if (count > 0) boss.fireSound(count >= 12 ? DuelSound.BURST
                        : DuelSound.projectile(plan.entry().bullet().getPath()));
            }
            if (++tick == move.active()) {
                tick = 0;
                state = State.RECOVERY;
            }
        } else if (++tick == move.recovery()) {
            if (++step == combo.steps().size()) cancel();
            else {
                tick = 0;
                hand = -hand;
                state = State.WINDUP;
            }
        }
    }

    private void lock(Step move, ServerPlayer focus, Vec3 motion) {
        Vec3 target = focus.getBoundingBox().getCenter();
        Vec3 direction = target.subtract(boss.position()).multiply(1, 0, 1);
        Vec3 forward = direction.lengthSqr() < .0001 ? flight.forward : direction.normalize();
        var facing = DanmakuCombat.Aim.towards(forward);
        boss.setXRot(0);
        boss.setYRot(facing.yaw());
        boss.setYHeadRot(facing.yaw());
        boss.setYBodyRot(facing.yaw());
        effects.begin(step);
        if (move instanceof Strike hit) {
            volley = null;
            melee = new BossMelee(hit, boss.position(), focus.position(), forward, hand);
        } else {
            melee = null;
            // A follow-up after a dash launches from behind the attacker, not inside its victim.
            double room = direction.horizontalDistance();
            Vec3 origin = boss.getEyePosition().subtract(forward.scale(Math.max(0, 4.6 - room)));
            volley = new BossVolley((Volley) move, origin, target,
                    previous == null ? target : previous, motion, forward, hand,
                    plan.difficulty().spread + (enhanced ? 1 : 0));
        }
        previous = target;
    }
}
