package cc.thonly.reverie_dreams.client.renderer;

import cc.thonly.reverie_dreams.world.gensokyo.GensokyoBoundaryCollision.Bounds;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BoundaryVeilTest {
    @Test void planesIncludeTheLastPlayableBlock() {
        var b = new Bounds(-50, 100, 100, 200);
        assertEquals(-3, BoundaryVeil.edge(-47, -50, 100));
        assertEquals(3, BoundaryVeil.edge(47, -50, 100));
        for (var box : new AABB[]{
                new AABB(-50, 4, 110, -49, 6, 111), new AABB(49, 4, 110, 50, 6, 111),
                new AABB(0, 4, 100, 1, 6, 101), new AABB(0, 4, 299, 1, 6, 300)})
            assertEquals(0, BoundaryVeil.clearance(b, box));
        assertEquals(2, BoundaryVeil.clearance(b, new AABB(47, 4, 297, 48, 6, 298)));
    }

    @Test void aSinglePulseStaysWhereContactBegan() {
        var veil = new BoundaryVeil();
        var eye = new Vec3(.3, 666, .3);
        assertFalse(veil.update(.1, eye, 5));
        assertTrue(veil.update(0, eye, 6));
        assertFalse(veil.update(.04, eye, 7));
        assertFalse(veil.update(0, eye, 8));
        assertEquals(eye, veil.center(eye.add(1, 0, 0), 9));
        assertEquals(.5f, veil.age(16, 0));
        assertEquals(-1, veil.age(54, 0));
        assertFalse(veil.update(0, eye, 55));
        assertFalse(veil.update(1, eye, 56));
        assertTrue(veil.update(0, eye, 57));
        veil.reset();
        assertEquals(-1, veil.age(58, 0));
    }
}
