package cc.thonly.reverie_dreams.paper.danmaku;

import cc.thonly.reverie_dreams.paper.danmaku.DanmakuMath.V;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class PapilioArcTest {
    private static V displacement(PapilioArc arc, int ticks) {
        var at = new V(0, 0, 0);
        var velocity = arc.initial();
        for (int i = 0; i < ticks; i++) {
            velocity = velocity.add(arc.acceleration());
            at = at.add(velocity.scale(.99f));
        }
        return at;
    }

    @Test void discreteAirStepsConvergeAtEveryRangeAndElevation() {
        for (var direction : List.of(new V(0, 0, 1), new V(0, 1, 0), new V(0, -1, 0),
                new V(.35, -.52, .7).normal(), new V(.00001, 1, .00003).normal())) {
            for (double distance : new double[]{.11, 1, 8.7, 9, 17, 25.1, 32}) {
                var goal = direction.scale(distance);
                var fan = PapilioArc.fan(goal, -70);
                assertEquals(7, fan.size());
                for (var arc : fan) {
                    assertEquals(Math.clamp((int) Math.ceil(goal.length() / 1.45), 6, 23), arc.ticks());
                    assertEquals(0, goal.add(displacement(arc, arc.ticks()).scale(-1)).length(), 1e-10);
                }
            }
        }
        assertTrue(PapilioArc.fan(new V(0, .099, 0), 0).isEmpty());
        assertEquals(6, PapilioArc.fan(new V(0, 0, .1), 0).getFirst().ticks());
        assertEquals(23, PapilioArc.fan(new V(0, 0, 32), 0).getFirst().ticks());
    }

    @Test void sevenOrderedColoursTraceTheTwoRaisedWings() {
        var fan = PapilioArc.fan(new V(0, 0, 28), 0);
        assertEquals(List.of("light_blue", "purple", "pink", "white", "magenta", "orange", "yellow"),
                fan.stream().map(PapilioArc::colour).toList());
        for (int i = 0; i < 7; i++) {
            var mid = displacement(fan.get(i), 10);
            double lane = (i - 3) / 3.0;
            assertEquals(-3.8 * lane, mid.x(), 1e-10);
            assertEquals(3.8 * (.14 + .52 * Math.sin(Math.PI * Math.abs(lane))), mid.y(), 1e-10);
            assertEquals(14, mid.z(), 1e-10);
        }
    }

    @Test void verticalShotUsesTheCastersYaw() {
        var at = new V(0, 5, 0);
        V a = displacement(PapilioArc.fan(at, 0).getLast(), 3);
        V b = displacement(PapilioArc.fan(at, 90).getLast(), 3);
        assertEquals(-.85, a.x(), 1e-9);
        assertEquals(-.85, b.z(), 1e-9);
        assertEquals(2.5, b.y(), 1e-9);
        assertEquals(a.z(), -b.x(), 1e-9);
    }
}
