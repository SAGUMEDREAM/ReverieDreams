package cc.thonly.reverie_dreams.paper.danmaku;

import cc.thonly.reverie_dreams.paper.danmaku.DanmakuMath.V;

import java.util.ArrayList;
import java.util.List;

/** PapilioPatternFan.wingMotion, using acceleration before the projectile's per-step air or water factor. */
record PapilioArc(V initial, V acceleration, int ticks, double step, String colour) {
    private static final List<String> COLOURS = List.of("light_blue", "purple", "pink", "white", "magenta", "orange", "yellow");
    private static final double AIR = .99f;

    static List<PapilioArc> fan(V flight, float yaw) {
        double length = flight.length();
        if (length < .1) return List.of();
        V forward = flight.normal();
        V right = forward.cross(new V(0, 1, 0));
        if (right.length() < 1e-3) right = DanmakuMath.direction(0, yaw + 90);
        right = right.normal();
        V up = right.cross(forward).normal();
        int ticks = Math.clamp((int) Math.ceil(length / 1.45), 6, 23);
        double width = Math.min(3.8, length * .17);
        var result = new ArrayList<PapilioArc>(COLOURS.size());
        for (int i = 0; i < COLOURS.size(); i++) {
            double lane = (i - 3) / 3.0;
            V arch = right.scale(width * lane).add(up.scale(width * (.14 + .52 * Math.sin(Math.PI * Math.abs(lane)))));
            V a = arch.scale(-8 / (ticks * ticks * AIR));
            V velocity = flight.scale(1 / (ticks * AIR)).add(a.scale(-(ticks + 1) * .5));
            result.add(new PapilioArc(velocity, a, ticks, length / ticks, COLOURS.get(i)));
        }
        return result;
    }
}
