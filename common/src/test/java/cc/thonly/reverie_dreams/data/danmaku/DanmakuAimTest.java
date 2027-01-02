package cc.thonly.reverie_dreams.data.danmaku;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static cc.thonly.reverie_dreams.data.danmaku.DanmakuAim.Search.ASSIST;
import static cc.thonly.reverie_dreams.data.danmaku.DanmakuAim.Search.LOCK;
import static cc.thonly.reverie_dreams.data.danmaku.DanmakuAim.Search.SWITCH;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DanmakuAimTest {
    @Test void lockedPredictionAccountsForClosingSpeedAndRejectsTeleports() {
        Vec3 delta = new Vec3(0, 0, 8);
        var crossing = DanmakuAim.lockedLead(delta, new Vec3(.2, 0, 0), 2);
        assertEquals(.2 * 8 / Math.sqrt(3.96), crossing.x, 1e-6);
        assertTrue(DanmakuAim.lockedLead(delta, new Vec3(.2, 0, .3), 2).x > crossing.x);
        assertEquals(2.5, DanmakuAim.lockedLead(delta, new Vec3(.5, 0, 0), .1f).x);
        assertSame(delta, DanmakuAim.lockedLead(delta, new Vec3(5, 0, 0), 1));
        assertSame(delta, DanmakuAim.lockedLead(delta, Vec3.ZERO, Float.NaN));
    }

    private static final Vec3 FORWARD = new Vec3(0, 0, 1);

    private static Vec3 direction(double degrees) {
        double a = Math.toRadians(degrees);
        return new Vec3(Math.sin(a), 0, Math.cos(a));
    }

    @Test
    void previewIsNarrowerThanLockAndSwitchRequiresIntersection() {
        assertTrue(Double.isFinite(DanmakuAim.rank(FORWARD, direction(4.99), -1, ASSIST)));
        assertTrue(Double.isInfinite(DanmakuAim.rank(FORWARD, direction(5.01), -1, ASSIST)));
        assertTrue(Double.isFinite(DanmakuAim.rank(FORWARD, direction(-24.99), -1, LOCK)));
        assertTrue(Double.isInfinite(DanmakuAim.rank(FORWARD, direction(25.01), -1, LOCK)));
        assertTrue(Double.isInfinite(DanmakuAim.rank(FORWARD, FORWARD, -1, SWITCH)));
        assertEquals(36, DanmakuAim.rank(FORWARD, FORWARD, 36, SWITCH));
    }

    @Test
    void crosshairOutranksDistanceAndClosestIntersectionWins() {
        double ray = DanmakuAim.rank(FORWARD, direction(4), 31 * 31, LOCK);
        double accurate = DanmakuAim.rank(FORWARD, direction(1).scale(25), -1, LOCK);
        assertTrue(DanmakuAim.rank(FORWARD, FORWARD, 3, LOCK) < ray);
        assertTrue(ray < accurate);
        assertTrue(accurate < DanmakuAim.rank(FORWARD, direction(10).scale(3), -1, LOCK));
    }

    @Test
    void partialCorrectionAndGunCapsApplyEvenInsideLargeHitboxes() {
        Vec3 assisted = DanmakuAim.correct(FORWARD, direction(4), .8, 5);
        assertEquals(0, direction(3.2).distanceTo(assisted), 1e-6);
        assertEquals(0, direction(5).distanceTo(DanmakuAim.correct(FORWARD, direction(48), .8, 5)), 1e-6);
        assertEquals(0, direction(-1.5).distanceTo(DanmakuAim.correct(FORWARD, direction(-48), .35, 1.5)), 1e-6);
        assertEquals(FORWARD, DanmakuAim.correct(FORWARD, FORWARD, .8, 5));
    }

    @Test
    void predictionOnlyLeadsAcrossTheShotAndIsBoundedInTimeAndDistance() {
        Vec3 delta = FORWARD.scale(24);
        Vec3 walk = new Vec3(.2, 0, .3);
        assertEquals(0, delta.add(.45, 0, 0).distanceTo(DanmakuAim.lead(delta, walk, 8)), 1e-6);
        assertEquals(0, delta.add(.9, 0, 0).distanceTo(DanmakuAim.lead(delta, walk, .1f)), 1e-6);
        assertEquals(1.5, delta.distanceTo(DanmakuAim.lead(delta, new Vec3(1, 1, 0), 1)), 1e-6);
        assertSame(delta, DanmakuAim.lead(delta, walk, 0));
        assertSame(delta, DanmakuAim.lead(delta, walk, Float.NaN));
        assertSame(delta, DanmakuAim.lead(delta, walk.scale(20), 1));
    }
}
