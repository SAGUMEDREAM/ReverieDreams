package cc.thonly.reverie_dreams.data.danmaku.stg.runtime;

import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuBulletSpec;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuLaser;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuMath;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuPattern;
import cc.thonly.reverie_dreams.data.danmaku.stg.motion.DanmakuMotion;
import cc.thonly.reverie_dreams.data.danmaku.stg.motion.MotionSegment;
import cc.thonly.reverie_dreams.data.danmaku.stg.shape.EmitShape;
import cc.thonly.reverie_dreams.registry.content.danmaku.touhou.TouhouSpells;
import net.minecraft.SharedConstants;
import net.minecraft.resources.Identifier;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpellFormationTest {
    private static final Vec3 FORWARD = new Vec3(0, 0, 1);

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static SpellFormation at(double distance) {
        return SpellFormation.towards(Vec3.ZERO, FORWARD.scale(distance), 0);
    }

    @Test
    void fullCatalogRespectsSpaceAndLeavesDataPackOverridesAlone() {
        var field = at(12);
        int[] totals = new int[3];
        TouhouSpells.register((id, pattern) -> {
            assertTrue(TouhouSpells.isBuiltin(id, pattern));
            assertFalse(TouhouSpells.isBuiltin(id, pattern.withTiming(pattern.timing())));
            assertFalse(TouhouSpells.isBuiltin(Identifier.fromNamespaceAndPath("addon", id.getPath()), pattern));
            totals[0]++;
            inspect(pattern, field, totals);
        });
        assertEquals(TouhouSpells.catalog().stream().filter(s -> s.patternFactory() != null).count(), totals[0]);
        System.out.printf("Checked %d spells, %d emitters, %d laser cues including familiars%n",
                totals[0], totals[1], totals[2]);
    }

    private static void inspect(DanmakuPattern pattern, SpellFormation field, int[] totals) {
        for (var e : pattern.emitters()) {
            totals[1]++;
            var bullet = field.orient(e.bullet());
            for (int tick : new int[]{0, 20}) {
                var shots = field.shots(e.shape(), e.pitch(), e.yaw(), tick, 48);
                assertFalse(shots.isEmpty());
                assertTrue(shots.size() <= 48);
                for (var shot : shots) {
                    assertTrue(Float.isFinite(shot.pitch()) && Float.isFinite(shot.yaw()));
                    var adjusted = field.flight(bullet, shot.speedScale());
                    assertTrue(Float.isFinite(adjusted.speed()));
                    if (bullet.motion().isStraight() && bullet.speed() > 0 && shot.speedScale() > 0) {
                        int life = adjusted.lifetime() == 0 ? 200 : adjusted.lifetime();
                        assertTrue(life * adjusted.speed() * shot.speedScale() >= 15.99);
                    }
                }
            }
        }
        for (var laser : pattern.lasers()) {
            totals[2]++;
            DanmakuLaser adjusted = field.beam(laser);
            assertTrue(adjusted.warnTicks() >= 12 && adjusted.length() >= 12);
            assertEquals(laser.activeTicks(), adjusted.activeTicks());
        }
        for (var familiar : pattern.familiars()) inspect(familiar.pattern(), field, totals);
    }

    @Test
    void murasaSpiralsKeepFiringWithoutHittingTheLiveCap() {
        TouhouSpells.register((id, pattern) -> {
            String path = id.getPath();
            if (!path.equals("touhou/th12/s04_055_normal") && !path.equals("touhou/th12/s04_056_hard")) return;
            assertEquals(880, pattern.timing().duration());
            int[] due = new int[880];
            int[] expire = new int[880];
            for (var e : pattern.emitters()) {
                assertEquals(0, e.duration());
                int shots = e.shape().emit(0, 0).size();
                due[e.delay()] += shots;
                int end = e.delay() + e.bullet().lifetime();
                if (end < expire.length) expire[end] += shots;
            }
            int live = 0, peak = 0, total = 0, last = 49, pause = 0;
            for (int tick = 0; tick < due.length; tick++) {
                live -= expire[tick];
                if (due[tick] == 0) continue;
                assertTrue(due[tick] <= 5);
                live += due[tick];
                total += due[tick];
                peak = Math.max(live, peak);
                pause = Math.max(pause, tick - last - 1);
                last = tick;
            }
            assertTrue(last >= 800 && pause < 24 && peak < 384);
            System.out.printf("%s shots=%d peak=%d longest internal pause=%d ticks%n", path, total, peak, pause);
        });
    }

    @Test
    void denseFansKeepTheirOpeningAndGapAcrossDistances() {
        for (int distance : new int[]{5, 12, 24}) {
            var field = at(distance);
            var arc = field.shots(EmitShape.fan(140, 280), 0, 12, 0, 48);
            assertEquals(0, arc.size() % 2);
            assertEquals(-128, arc.getFirst().yaw(), 1e-4);
            assertEquals(152, arc.getLast().yaw(), 1e-4);
            double step = Math.toRadians(arc.get(1).yaw() - arc.getFirst().yaw());
            assertTrue(2 * distance * Math.tan(step / 2) >= 1.549);
            var aimed = field.shots(EmitShape.fan(31, 30), 2, 17, 20, 48);
            assertEquals(1, aimed.size() % 2);
            assertEquals(17, aimed.get(aimed.size() / 2).yaw(), 1e-5);
            assertEquals(2, aimed.get(aimed.size() / 2).pitch(), 1e-5);
        }
    }

    @Test
    void lowWaveCrossesBelowJumpAndStandingHoopChangesSides() {
        var field = at(12);
        var ring = EmitShape.ring(64, 0, true);
        var low = field.shots(ring, 0, 0, 0, 48);
        double height = .9 - 12 * Math.tan(Math.toRadians(low.getFirst().pitch()));
        assertEquals(.42, height, 1e-5);
        assertTrue(low.stream().anyMatch(s -> s.yaw() == 180));
        for (int tick : new int[]{20, 60}) {
            var hoop = field.shots(ring, 0, 0, tick, 48);
            assertEquals(12, hoop.size());
            double side = tick == 20 ? 2.35 : -2.35;
            for (var shot : hoop) {
                Vec3 ray = DanmakuMath.direction(shot.pitch(), shot.yaw());
                Vec3 point = ray.scale(12 / ray.z);
                assertTrue(point.y + .9 > .2);
                assertEquals(1, Math.pow((point.x - side) / 2.75, 2) + Math.pow((point.y - .85) / 1.5, 2), 1e-5);
            }
        }
    }

    @Test
    void verticalFireKeepsLocalAxesAndScriptedPauses() {
        var bullet = DanmakuBulletSpec.of(Identifier.parse("reverie_dreams:rice"), .07f,
                DanmakuMotion.of(Vec3.ZERO, 0, 0, List.of(MotionSegment.freeze(2, 12), MotionSegment.rotate(16, 7))));
        for (double y : new double[]{-12, 12}) {
            var field = SpellFormation.towards(Vec3.ZERO, new Vec3(0, y, 0), 33);
            var oriented = field.orient(bullet);
            assertSame(oriented, field.flight(oriented, 1));
            assertSame(bullet.motion().segments().getFirst(), oriented.motion().segments().getFirst());
            assertEquals(0, oriented.motion().segments().getLast().axis().y, 1e-6);
            assertEquals(Math.signum(y), field.frame().toWorld(FORWARD).y, 1e-6);
            assertEquals(0, field.offset(Vec3.ZERO).length());
            assertTrue(field.offset(new Vec3(0, 0, 40)).length() < 6);
        }
    }

    @Test
    void slowerLayersStillTrailAndTheLastSlotCannotMultiply() {
        var shot = DanmakuBulletSpec.of(Identifier.parse("reverie_dreams:icicle"), .975f);
        for (int range : new int[]{2, 10, 20}) {
            var field = at(range);
            float fast = field.flight(shot, 1).speed();
            float slow = field.flight(shot, .4f).speed() * .4f;
            assertTrue(slow < fast);
            assertEquals(1, field.shots(EmitShape.multiRing(5, 30, 0, true, 7, 0, 0), 0, 0, 20, 1).size());
            assertTrue(field.shots(EmitShape.aim(), 0, 0, 0, 0).isEmpty());
        }
    }
}
