package cc.thonly.reverie_dreams.data.danmaku;

/** Server-side Paper adapter for the Common lock, dash, resource and scoring rules. */
public final class CombatAttempt {
    public static final int DASH_TICKS = 5;
    public static final int DASH_COOLDOWN = 40;
    private final DanmakuResources resources = new DanmakuResources();
    private SpellScore score;
    private int ready, remaining, airDashes;
    private boolean precise;
    private Direction queued;
    private int expires;

    public record Direction(int forward, int right) {
        public Direction {
            if (Math.abs((long) forward) > 1 || Math.abs((long) right) > 1)
                throw new IllegalArgumentException("Invalid dash direction");
            if (forward == 0 && right == 0) forward = -1;
        }
    }

    public void begin() {
        if (score == null) score = new SpellScore();
    }

    public void end() {
        score = null;
        resources.endLock();
        stop();
    }

    public SpellScore score() { return score; }
    public int spirit() { return resources.spirit(); }
    public int flight() { return resources.remainingFlight(); }
    public int grazes() { return resources.grazes(); }
    public int cooldown(int tick) { return Math.max(0, ready - tick); }
    public int remaining() { return remaining; }
    public void landed() { airDashes = 0; }
    public boolean airSpent(boolean tengu) { return airDashes >= (tengu ? 2 : 1); }

    public boolean offer(Direction input, int tick) {
        if (score == null || cooldown(tick) > 4 || spirit() < DanmakuResources.DASH_COST) return false;
        queued = input;
        expires = tick + 4;
        return true;
    }

    /** Buffer the direction for the same four ticks as the client. Revalidate movement at execution. */
    public Direction poll(int tick, boolean grounded, boolean mobile, boolean tengu) {
        if (queued == null) return null;
        if (tick > expires || !mobile || !grounded && airSpent(tengu)) {
            queued = null;
            return null;
        }
        if (cooldown(tick) != 0) return null;
        var input = queued;
        queued = null;
        if (!resources.spendDash()) return null;
        airDashes = grounded ? 0 : airDashes + 1;
        ready = tick + (tengu ? 30 : DASH_COOLDOWN);
        remaining = DASH_TICKS;
        precise = false;
        return input;
    }

    public double impulse() {
        if (remaining <= 0) return 0;
        return switch (remaining--) {
            case 5, 4, 3 -> .85;
            case 2 -> .65;
            default -> .30;
        };
    }

    public void stop() {
        remaining = 0;
        queued = null;
    }

    public boolean graze(boolean bell) {
        if (score == null) return false;
        resources.graze(bell);
        score.graze();
        if (remaining <= DASH_TICKS - 3 || precise) return false;
        precise = true;
        resources.preciseDash(bell);
        score.precise();
        return true;
    }

    public boolean tick(boolean grounded, boolean flyingAllowed, boolean jump) {
        return resources.tick(grounded, flyingAllowed, jump);
    }

    public boolean restored(int now) {
        return score == null && airDashes == 0 && now >= ready && resources.restored();
    }
}
