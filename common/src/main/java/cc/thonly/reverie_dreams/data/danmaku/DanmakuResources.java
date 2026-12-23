package cc.thonly.reverie_dreams.data.danmaku;

/** One unit is 1/20 spirit. Retained between locks until both budgets are full. */
public final class DanmakuResources {
    public static final int MAX_SPIRIT = 100;
    public static final int DASH_COST = 20;
    public static final int FLIGHT_TICKS = 60;
    private static final int UNITS = 20;
    private static final int REGEN = 3;
    private static final int FLIGHT_COST = 15;

    private int units = MAX_SPIRIT * UNITS;
    private int flightTicks = FLIGHT_TICKS;
    private int grazes;
    private boolean exhausted;

    public int spirit() {
        return units / UNITS;
    }

    public int remainingFlight() {
        return flightTicks;
    }

    public int grazes() {
        return grazes;
    }

    void endLock() {
        grazes = 0;
    }

    void graze() {
        graze(false);
    }

    void graze(boolean bell) {
        grazes++;
        restore(bell ? 4 : 2);
    }

    void preciseDash(boolean bell) {
        restore(bell ? 15 : 10);
    }

    private void restore(int amount) {
        units = Math.min(MAX_SPIRIT * UNITS, units + amount * UNITS);
    }

    boolean spendDash() {
        if (units < DASH_COST * UNITS) return false;
        units -= DASH_COST * UNITS;
        return true;
    }

    boolean tick(boolean grounded, boolean flyingAllowed, boolean jump) {
        if (grounded) flightTicks = FLIGHT_TICKS;
        if (!jump || grounded) exhausted = false;
        if (!grounded && flyingAllowed && jump && flightTicks > 0 && !exhausted) {
            if (units >= FLIGHT_COST) {
                units -= FLIGHT_COST;
                flightTicks--;
                return true;
            }
            // Require a fresh press after depletion instead of pulsing on each regen tick.
            exhausted = true;
        }
        units = Math.min(MAX_SPIRIT * UNITS, units + REGEN);
        return false;
    }

    boolean restored() {
        return units == MAX_SPIRIT * UNITS && flightTicks == FLIGHT_TICKS && !exhausted;
    }
}
