package cc.thonly.reverie_dreams.world.gensokyo.ropeway;

/** One lane, measured uphill from zero even on the return trip. */
final class RopewayMotion {
    private static final double ACCELERATION = 1.4 / (20 * 20);
    private final RopewayPath path;
    private double distance;
    private double speed;
    private boolean fromUpper;

    RopewayMotion(RopewayPath path, boolean upper) {
        this.path = path;
        dock(upper);
    }

    void dock(boolean upper) {
        fromUpper = upper;
        distance = upper ? path.length() : 0;
        speed = 0;
    }

    boolean upper() { return fromUpper; }
    double distance() { return distance; }
    double remaining() { return fromUpper ? distance : path.length() - distance; }
    double ahead(double offset) { return fromUpper ? distance - offset : distance + offset; }
    double brakingDistance() { return speed * speed / (2 * ACCELERATION); }
    void brake() { speed = 0; }

    // Leave room for the current tick's displacement as well as the subsequent braking ramp.
    double step(double clear) {
        double room = Math.min(clear, remaining());
        if (room <= 0) return 0;
        double braking = Math.sqrt(2 * ACCELERATION * room + ACCELERATION * ACCELERATION / 4) - ACCELERATION / 2;
        double travel = Math.min(room, Math.min(braking, speed + ACCELERATION));
        return Math.min(travel, Math.min(path.speed(distance), path.speed(ahead(travel))));
    }

    void advance(double travel) {
        speed = travel;
        if (travel >= remaining()) distance = fromUpper ? 0 : path.length();
        else distance = ahead(travel);
    }

    /** Integrate only for a station query. Accounts for current speed, guide and terminal approach. */
    int secondsLeft() {
        double ticks = 0;
        double remaining = remaining();
        for (double s = 0; s < remaining; s++) {
            double ds = Math.min(1, remaining - s);
            double mid = s + ds / 2;
            double accelerating = Math.sqrt(speed * speed + 2 * ACCELERATION * mid);
            double braking = Math.sqrt(2 * ACCELERATION * (remaining - mid));
            ticks += ds / Math.min(path.speed(ahead(mid)), Math.min(accelerating, braking));
        }
        return (int) Math.ceil(ticks / 20);
    }

}
