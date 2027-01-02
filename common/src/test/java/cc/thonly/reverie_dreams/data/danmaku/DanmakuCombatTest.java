package cc.thonly.reverie_dreams.data.danmaku;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DanmakuCombatTest {
    @Test
    void dashEasesOutWithoutChangingRange() {
        assertEquals(40, DanmakuCombat.COOLDOWN);
        double distance = 0;
        for (int tick = 5; tick > 0; tick--) {
            distance += DanmakuCombat.dashSpeed(tick);
            assertTrue(DanmakuCombat.dashSpeed(tick) >= DanmakuCombat.dashSpeed(tick - 1));
        }
        assertEquals(3.5, distance, 1e-6);
        assertEquals(0, DanmakuCombat.dashSpeed(0));
    }

    @Test
    void combatTagExtendsAmmoWithoutChangingStrengtheningEligibility() throws IOException {
        var tags = "/data/reverie_dreams/tags/item/";
        for (String name : new String[]{"danmaku_shooters", "danmaku_item"}) {
            try (var stream = getClass().getResourceAsStream(tags + name + ".json")) {
                assertNotNull(stream);
                var values = new HashSet<String>();
                var json = JsonParser.parseString(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
                json.getAsJsonObject().getAsJsonArray("values").forEach(value -> values.add(value.getAsString()));
                if (name.equals("danmaku_shooters")) {
                    assertTrue(values.contains("#reverie_dreams:danmaku_item"));
                    assertTrue(values.contains("reverie_dreams:spellcard"));
                    assertTrue(values.contains("reverie_dreams:trumpet_gun"));
                    assertFalse(values.contains("reverie_dreams:bomb"));
                } else {
                    assertTrue(values.contains("reverie_dreams:knife"));
                    assertFalse(values.contains("reverie_dreams:trumpet_gun"));
                }
            }
        }
    }

    @Test
    void dashIsCameraRelativeNormalizedAndRejectsInvalidInput() {
        for (int f = -1; f <= 1; f++) {
            for (int r = -1; r <= 1; r++) {
                if (f == 0 && r == 0) continue;
                Vec3 d = DanmakuCombat.dashDirection(f, r, 0);
                assertNotNull(d);
                assertEquals(1, d.length(), 1e-6);
                assertEquals(0, d.y, 1e-6);
                assertEquals(-r / Math.hypot(f, r), d.x, 1e-6);
                assertEquals(f / Math.hypot(f, r), d.z, 1e-6);
            }
        }
        assertEquals(-1, DanmakuCombat.dashDirection(1, 0, 90).x, 1e-6);
        assertNull(DanmakuCombat.dashDirection(0, 0, 0));
        assertNull(DanmakuCombat.dashDirection(Integer.MIN_VALUE, 0, 0));
        assertNull(DanmakuCombat.dashDirection(1, 2, 0));
    }

    @Test
    void dashRequiresLockCooldownAndUnusedAirCharge() {
        assertFalse(DanmakuCombat.canDash(50, 50, true, false, false, true));
        assertFalse(DanmakuCombat.canDash(49, 50, true, false, true, true));
        assertFalse(DanmakuCombat.canDash(50, 50, true, false, true, false));
        assertFalse(DanmakuCombat.canDash(50, 50, false, true, true, true));
        assertTrue(DanmakuCombat.canDash(50, 50, false, false, true, true));
        assertTrue(DanmakuCombat.canDash(50, 50, true, true, true, true));
    }

    @Test
    void aimUsesMuzzleToTargetIncludingHeight() {
        for (Vec3 delta : new Vec3[]{new Vec3(2, -1, 6), new Vec3(-4, 3, -2), new Vec3(0, 3, 0)}) {
            var aim = DanmakuCombat.Aim.towards(delta);
            assertEquals(0, delta.normalize().distanceTo(Vec3.directionFromRotation(aim.pitch(), aim.yaw())), 1e-4);
        }
    }

    @Test
    void focusSweepCatchesFastAndOverlappingShotsButAllowsNarrowMisses() {
        AABB core = AABB.ofSize(Vec3.ZERO, .24, .24, .24);
        Vec3 speed = new Vec3(8, 0, 0);
        assertTrue(DanmakuCombat.swept(core, new Vec3(-4, 0, 0), speed, .05));
        assertTrue(DanmakuCombat.swept(core, Vec3.ZERO, Vec3.ZERO, .05));
        assertFalse(DanmakuCombat.swept(core, new Vec3(-4, .2, 0), speed, .05));
        assertTrue(DanmakuCombat.swept(core, new Vec3(-4, .2, 0), speed, .1));
    }
}
