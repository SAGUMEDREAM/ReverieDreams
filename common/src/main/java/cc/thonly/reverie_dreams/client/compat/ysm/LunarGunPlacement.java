package cc.thonly.reverie_dreams.client.compat.ysm;

import cc.thonly.reverie_dreams.client.scope.LunarFirstPersonRenderer.GunPose;
import cc.thonly.reverie_dreams.item.weapon.LunarWeaponType;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.Function;

/** Places the regular item model on the animated palms of a generic YSM gun pose. */
public final class LunarGunPlacement {
    private static final float UNIT = 1 / 16f;
    private static final float DISPLAY_SCALE = .85f;
    private static BiFunction<Object, HumanoidArm, Palm> palms = (model, arm) -> null;

    private LunarGunPlacement() {}

    record Palm(Vector3f center, float scale) {}

    public static <M, B> void install(Class<M> modelType, Function<M, List<B>> right, Function<M, List<B>> left,
                                      Function<B, String> name, BiPredicate<PoseStack, List<B>> applyAndCheckHidden) {
        palms = (model, arm) -> {
            if (!modelType.isInstance(model)) return null;
            boolean isRight = arm == HumanoidArm.RIGHT;
            List<B> chain = (isRight ? right : left).apply(modelType.cast(model));
            return readPalm(chain, isRight ? "RightHand" : "LeftHand", name, applyAndCheckHidden);
        };
    }

    static <B> @Nullable Palm readPalm(@Nullable List<B> chain, String joint, Function<B, String> name,
                                       BiPredicate<PoseStack, List<B>> applyAndCheckHidden) {
        if (chain == null) return null;
        // The TAC item locator can scale to zero between actions. Stop at the wrist instead.
        for (int i = chain.size() - 1; i >= 0; i--) {
            if (!joint.equals(name.apply(chain.get(i)))) continue;
            PoseStack local = new PoseStack();
            // Both Sparkle APIs return true when any bone in the supplied chain is hidden.
            if (applyAndCheckHidden.test(local, chain.subList(0, i + 1))) return null;
            var wrist = local.last().pose();
            float scale = wrist.getScale(new Vector3f()).x;
            if (!wrist.isFinite() || scale < 1e-4f) return null;
            return new Palm(wrist.transformPosition(new Vector3f(0, -1.5f * UNIT, 0)), scale);
        }
        return null;
    }

    public static boolean apply(PoseStack poses, Object model, Player player, HumanoidArm arm,
                                LunarWeaponType type, float partialTick) {
        var gun = LunarGunAnimation.current(player, arm, type);
        if (gun == null) return false;
        Palm grip = palms.apply(model, arm);
        if (grip == null) return false;
        Palm support = type == LunarWeaponType.PISTOL ? null : palms.apply(model, arm.getOpposite());
        place(poses, type, arm, grip, support, gun.raised(), player.getViewYRot(partialTick), player.getViewXRot(partialTick));
        return true;
    }

    static void place(PoseStack poses, LunarWeaponType type, HumanoidArm arm, Palm grip, @Nullable Palm support,
                      boolean raised, float yaw, float pitch) {
        GunPose shape = GunPose.forWeapon(type);
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        float scale = grip.scale;
        Vector3f span = support == null ? null : new Vector3f(support.center).sub(grip.center);
        if (span != null) {
            // Keep the same length throughout the animation, including the transition between clips.
            scale *= Mth.clamp(11.3f / (shape.supportZ() - shape.gripZ()), .88f, 1.15f);
        }
        float pixel = DISPLAY_SCALE * scale * UNIT;
        float rise = (shape.supportY() - shape.gripY()) * pixel;
        Quaternionf orientation = new Quaternionf();
        if (raised) {
            // Remove the model's body turn before aligning local +Z to the player's view.
            poses.last().pose().getUnnormalizedRotation(orientation).invert()
                    .rotateY(-yaw * Mth.DEG_TO_RAD).rotateX(pitch * Mth.DEG_TO_RAD);
        } else if (span != null && span.z < -UNIT) {
            // Rest the fore-end across the palms, allowing space for the width of the receiver.
            float x = span.x + side * 3 * pixel;
            float horizontal = (float) Math.hypot(x, span.z);
            float drop = Math.max(2 * pixel, rise - span.y);
            orientation.rotationYXZ((float) Math.atan2(x, span.z), (float) Math.atan2(drop, horizontal), 0);
        } else {
            orientation.rotationYXZ(Mth.PI - side * .18f, .55f, 0);
        }
        poses.translate(grip.center.x, grip.center.y, grip.center.z);
        poses.mulPose(orientation);
        if (span != null) {
            orientation.transformInverse(span);
            // Share the lateral and vertical difference between the two contacts, bounded by palm size.
            float reach = 2.4f * pixel;
            // A low supporting palm has to reach the underside of the fore-end. The longer rear grip
            // has more vertical travel than the fore-end, so accommodate more of the drop there.
            float height = span.y - rise;
            float lift = height * (height < 0 ? .61f : .5f);
            poses.translate(Mth.clamp(span.x * .5f, -reach, reach), Mth.clamp(lift, -3.2f * pixel, reach), 0);
        }
        // Undo the shared third-person display transform before Minecraft applies it around (8, 8, 8).
        poses.translate(0, (8 - shape.gripY()) * pixel, (8 - shape.gripZ()) * pixel);
        poses.scale(scale, scale, scale);
        poses.mulPose(new Quaternionf().rotationXYZ(-Mth.PI, side * 1.63f * Mth.DEG_TO_RAD,
                side * 178.75f * Mth.DEG_TO_RAD).invert());
        poses.translate(0, -3 * UNIT, 2 * UNIT);
    }
}
