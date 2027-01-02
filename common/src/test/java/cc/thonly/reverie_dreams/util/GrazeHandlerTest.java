package cc.thonly.reverie_dreams.util;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class GrazeHandlerTest {
    private static final AABB CORE = AABB.ofSize(Vec3.ZERO, .24, .24, .24);

    @Test void fastShotGrazesBetweenTicksButDirectHitsDoNot() {
        assertEquals(new Vec3(0, .5, 0), pass(.5));
        assertNull(pass(0));
        assertNull(pass(.2));
        assertNull(pass(1.51));
    }

    @Test void stationaryAndEndpointPassesStayFinite() {
        var p = new Vec3(1, 0, 0);
        assertEquals(p, GrazeHandler.nearestPass(p, p, CORE, .05, .05));
        assertEquals(p, GrazeHandler.nearestPass(p.scale(4), p, CORE, .05, .05));
        assertNull(GrazeHandler.nearestPass(Vec3.ZERO, p, CORE, .05, .05));
    }

    private static Vec3 pass(double y) {
        return GrazeHandler.nearestPass(new Vec3(-4, y, 0), new Vec3(4, y, 0), CORE, .05, .05);
    }
}
