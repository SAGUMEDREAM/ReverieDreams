package cc.thonly.reverie_dreams.world.gensokyo.ropeway;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RopewayDeckTest {
    @Test void walkingUsesTheCurrentCarEvenWhenTheViewIsBehindOnTheBend() {
        var path = RopewayPath.of(1);
        var feet = new Vec3(-.56, 0, .16);
        for (double s = path.bendEnd() + 16; s > path.bendStart() - 64; s -= .25) {
            var view = new RopewayDeck(path.floor(s), path.yaw(s));
            var actual = new RopewayDeck(path.floor(s - 1.5), path.yaw(s - 1.5));
            var step = view.local(view.world(feet.x, 0, feet.z));
            assertTrue(RopewayDeck.validStep(step));
            assertEquals(0, feet.distanceTo(actual.local(actual.carry(step, .6, 1.8))), 1e-7);
        }
        assertFalse(RopewayDeck.validStep(new Vec3(Double.NaN, 0, 0)));
        assertFalse(RopewayDeck.validStep(new Vec3(0, Double.POSITIVE_INFINITY, 0)));
        assertFalse(RopewayDeck.validStep(new Vec3(0, 0, -4)));
    }

    @Test void opposingSeatsLimitHeadTurnsAcrossTheAngleWrap() {
        for (float yaw : new float[]{0, 179, 180, 265, 359, -181}) {
            for (int seat = 0; seat < 4; seat++) {
                float body = RopewayDeck.facing(yaw, seat);
                assertEquals(seat < 2 ? yaw : yaw + 180, body);
                for (int delta = -720; delta <= 720; delta++) {
                    float look = RopewayDeck.limitLook(body + delta, body);
                    assertEquals(Math.clamp(Mth.wrapDegrees(delta), -80, 80), Mth.wrapDegrees(look - body), .001);
                    assertEquals(look, RopewayDeck.limitLook(look, body), .001);
                }
            }
        }
    }

    @Test void rotatedFloorAndRoofSupportAllFourStandingPositionsWithoutFillingTheInterior() {
        for (int yaw = 0; yaw < 360; yaw += 3) {
            var deck = new RopewayDeck(new Vec3(5611.5, 819, 4848.5), yaw);
            var panels = deck.panels(0);
            for (int seat = 0; seat < 4; seat++) {
                var feet = deck.aisle(seat);
                var body = AABB.ofSize(feet.add(0, .9, 0), .6, 1.8, .6);
                assertTrue(deck.supports(deck.local(feet)));
                assertTrue(panels.stream().noneMatch(body.deflate(.0001)::intersects));
                assertTrue(panels.stream().anyMatch(body.move(0, -.01, 0)::intersects));
                assertTrue(panels.stream().anyMatch(body.move(0, RopewayDeck.ROOF - .01, 0)::intersects));
                assertEquals(0, feet.distanceTo(deck.carry(deck.local(feet), .6, 1.8)), 1e-7);
            }
            assertFalse(deck.supports(new Vec3(1.75, 0, 0)));
            assertFalse(deck.supports(new Vec3(0, 1, 0)));
        }
    }

    @Test void onlyThePlatformFacingDoorOpens() {
        for (int yaw : new int[]{0, 90, 180, 270}) {
            var deck = new RopewayDeck(Vec3.ZERO, yaw);
            for (int side : new int[]{-1, 1}) {
                var door = AABB.ofSize(deck.world(side * 1.2, .91, 0), .6, 1.8, .6);
                assertTrue(deck.panels(0).stream().anyMatch(door::intersects));
                assertTrue(deck.panels(-side).stream().anyMatch(door::intersects));
                assertTrue(deck.panels(side).stream().noneMatch(door::intersects));
            }
        }
    }
}
