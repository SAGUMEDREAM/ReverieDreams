package cc.thonly.reverie_dreams.world.gensokyo.npc;

/** Single authoritative phase clock. A break on the deadline wins the tie. */
final class BossTimeline {
    enum State { READY, NORMAL, SPELL, BREAK, EXPIRED, TRANSITION, DECLARE, VICTORY, FAILED, CLOSED }
    private final BossPlan plan;
    private State state = State.READY;
    private int index, started, readyAt;
    private boolean anyBreak;

    BossTimeline(BossPlan plan) { this.plan = plan; }

    State state() { return state; }
    int index() { return index; }
    int age(int now) { return now - started; }
    int remaining(int now) { return Math.max(0, readyAt - now); }
    boolean active() { return state == State.NORMAL || state == State.SPELL; }

    State tick(int now, boolean broken) {
        if (state == State.CLOSED || state == State.VICTORY || state == State.FAILED) return state;
        var bar = plan.bars().get(index);
        if (active()) {
            if (broken) return state = State.BREAK;
            if (age(now) >= bar.ticks()) return state = State.EXPIRED;
            return state;
        }
        if (state == State.BREAK || state == State.EXPIRED)
            throw new IllegalStateException("Unsettled phase " + index);
        if (state != State.READY && now < readyAt) {
            if (bar.spell() && remaining(now) <= plan.difficulty().pause / 2) state = State.DECLARE;
            return state;
        }
        started = now;
        return state = bar.spell() ? State.SPELL : State.NORMAL;
    }

    // Called only after scoring and removing the outgoing phase's attacks.
    State settle(int now) {
        if (state != State.BREAK && state != State.EXPIRED) throw new IllegalStateException("No completed phase");
        anyBreak |= state == State.BREAK;
        if (index + 1 == plan.bars().size()) {
            // Surviving a final spell still counts after a break. A final rebirth bar must be defeated.
            boolean won = state == State.BREAK || anyBreak && plan.bars().get(index).spell();
            return state = won ? State.VICTORY : State.FAILED;
        }
        index++;
        readyAt = now + plan.difficulty().pause;
        return state = State.TRANSITION;
    }

    void close() { state = State.CLOSED; }
}
