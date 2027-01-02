package cc.thonly.reverie_dreams.data.danmaku;

import cc.thonly.reverie_dreams.server.player.SpiritComponent;

/** Transient counters for one combat session. The player owns the balance. */
public final class DanmakuResources {
    public static final int DASH_COST = 20;
    public static final int FLIGHT_TICKS = 60;

    private int flightTicks = FLIGHT_TICKS;
    private int grazes;
    private boolean exhausted;

    public int remainingFlight() {
        return flightTicks;
    }

    public int grazes() {
        return grazes;
    }

    void endLock() {
        grazes = 0;
    }

    void graze(SpiritComponent spirit, boolean bell) {
        grazes++;
        spirit.restore(bell ? 4 : 2);
    }

    void preciseDash(SpiritComponent spirit, boolean bell) {
        spirit.restore(bell ? 15 : 10);
    }

    boolean spendDash(SpiritComponent spirit) {
        return spirit.trySpend(DASH_COST);
    }

    boolean tick(SpiritComponent spirit, boolean grounded, boolean flyingAllowed, boolean jump) {
        if (grounded) flightTicks = FLIGHT_TICKS;
        if (!jump || grounded) exhausted = false;
        if (!grounded && flyingAllowed && jump && flightTicks > 0 && !exhausted) {
            if (spirit.payFlightTick()) {
                flightTicks--;
                return true;
            }
            // Require a fresh press after depletion instead of pulsing on each regen tick.
            exhausted = true;
        }
        return false;
    }

    boolean restored() {
        return flightTicks == FLIGHT_TICKS && !exhausted;
    }
}
