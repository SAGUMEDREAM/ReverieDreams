package cc.thonly.reverie_dreams.client.compat.ysm;

import cc.thonly.reverie_dreams.item.weapon.LunarWeaponType;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LunarGunAnimationTest {
    private static final Set<String> CLIPS = Set.of("tac:hold:rifle", "tac:aim:rifle",
            "tac:hold:pistol", "tac:aim:pistol", "hold_mainhand:charged_crossbow", "hold_offhand:charged_crossbow");

    @Test
    void choosesReadyAndRaisedClipsForAllFiveWeapons() {
        for (var type : LunarWeaponType.values()) {
            String weapon = type == LunarWeaponType.PISTOL ? "pistol" : "rifle";
            assertEquals("tac:hold:" + weapon, LunarGunAnimation.clip(type, HumanoidArm.RIGHT, false, CLIPS::contains));
            assertEquals("tac:aim:" + weapon, LunarGunAnimation.clip(type, HumanoidArm.RIGHT, true, CLIPS::contains));
        }
    }

    @Test
    void leftArmNeverUsesARightHandLocator() {
        for (boolean raised : new boolean[]{false, true}) {
            assertEquals("hold_offhand:charged_crossbow",
                    LunarGunAnimation.clip(LunarWeaponType.SMG, HumanoidArm.LEFT, raised, CLIPS::contains));
            assertNull(LunarGunAnimation.clip(LunarWeaponType.SMG, HumanoidArm.LEFT, raised, key -> key.startsWith("tac:")));
        }
    }

    @Test
    void preservesCustomClipsAndFallsBackOnlyToAvailableAnimations() {
        String custom = "use_mainhand$reverie_dreams:lunar_type_1_rifle";
        assertEquals(custom, LunarGunAnimation.clip(LunarWeaponType.RIFLE, HumanoidArm.RIGHT, true,
                key -> custom.equals(key) || CLIPS.contains(key)));
        assertEquals("hold_mainhand:charged_crossbow", LunarGunAnimation.clip(LunarWeaponType.RIFLE,
                HumanoidArm.RIGHT, true, key -> key.endsWith(":charged_crossbow")));
        assertEquals("tac:hold:rifle", LunarGunAnimation.clip(LunarWeaponType.RIFLE,
                HumanoidArm.RIGHT, true, "tac:hold:rifle"::equals));
        assertNull(LunarGunAnimation.clip(LunarWeaponType.RIFLE, HumanoidArm.RIGHT, true, key -> false));
    }

    @Test
    void visiblePalmStillAnchorsGunWhenItemLocatorIsHidden() {
        var bones = List.of("RightArm", "RightHand", "RightHandLocator");
        var palm = LunarGunPlacement.readPalm(bones, "RightHand", bone -> bone, (poses, chain) -> {
            assertEquals(List.of("RightArm", "RightHand"), chain);
            poses.scale(.8f, .8f, .8f);
            return chain.contains("RightHandLocator");
        });
        assertNotNull(palm);
        assertEquals(.8f, palm.scale(), .0001f);
        assertNull(LunarGunPlacement.readPalm(bones, "RightHand", bone -> bone, (poses, chain) -> true));
        assertNull(LunarGunPlacement.readPalm(bones, "LeftHand", bone -> bone, (poses, chain) -> false));
    }

    @Test
    void aimedBarrelFollowsViewDespiteBodyTurnAndMirroredItemDisplay() {
        for (HumanoidArm arm : HumanoidArm.values()) {
            float side = arm == HumanoidArm.RIGHT ? 1 : -1;
            var grip = new LunarGunPlacement.Palm(new Vector3f(side * 5.14f, 14.61f, -3.35f).div(16), .83f);
            var support = new LunarGunPlacement.Palm(new Vector3f(side * 2.27f, 16.55f, -10.61f).div(16), .78f);
            for (float pitch : new float[]{-27, 0, 24}) {
                var poses = new PoseStack();
                poses.mulPose(new Quaternionf().rotationY(2.4f));
                poses.scale(.66f, .66f, .66f);
                LunarGunPlacement.place(poses, LunarWeaponType.RIFLE, arm, grip, support, true, 63, pitch);
                poses.mulPose(new Quaternionf().rotationXYZ((float) -Math.PI, (float) Math.toRadians(side * 1.63),
                        (float) Math.toRadians(side * 178.75)));
                Vector3f barrel = poses.last().pose().transformDirection(new Vector3f(0, 0, 1)).normalize();
                Vec3 view = Vec3.directionFromRotation(pitch, 63);
                assertTrue(barrel.distance((float) view.x, (float) view.y, (float) view.z) < .001f);
            }
        }
    }
}
