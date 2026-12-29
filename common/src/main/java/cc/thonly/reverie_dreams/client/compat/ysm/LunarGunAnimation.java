package cc.thonly.reverie_dreams.client.compat.ysm;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.client.scope.LunarWeaponPoseClient;
import cc.thonly.reverie_dreams.item.weapon.LunarWeaponType;
import cc.thonly.reverie_dreams.item.weapon.WeaponOfTheMoon;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;
import java.util.function.Predicate;

/** The model provider owns both the clips and the controller. Never cache a player's model across reloads. */
public final class LunarGunAnimation {
    private static Function<Object, Object> backend = event -> null;
    private static final Map<Player, HeldGun> genericPoses = new WeakHashMap<>();

    record HeldGun(LunarWeaponType type, HumanoidArm arm, boolean raised, int tick) {}

    private LunarGunAnimation() {}

    public static void install(Function<Object, Object> playerAnimation) {
        backend = playerAnimation;
    }

    public static @Nullable Object play(Object event) {
        return backend.apply(event);
    }

    public static @Nullable String select(Player player, float partialTick, Predicate<String> available) {
        genericPoses.remove(player);
        if (!player.isAlive() || player.isSpectator() || player.isSleeping()
                || player.isFallFlying() || player.getSwimAmount(partialTick) > 0) return null;

        InteractionHand hand = LunarWeaponPoseClient.getPoseHand(player);
        boolean raised = hand != null;
        if (!raised) {
            // Leave the other hand and any active interaction to the model's own controllers.
            if (player.isUsingItem() || player.swinging || player.isSprinting()) return null;
            hand = player.getMainHandItem().isEmpty() ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            if (hand == InteractionHand.MAIN_HAND && !player.getOffhandItem().isEmpty()) return null;
        }
        if (!(player.getItemInHand(hand).getItem() instanceof WeaponOfTheMoon gun)) return null;
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        LunarWeaponType type = gun.getWeaponType();
        String clip = clip(type, arm, raised, available);
        // Only generic poses need a grip correction. Item-specific clips own their locators.
        if (clip != null && !clip.contains("$")) {
            genericPoses.put(player, new HeldGun(type, arm, raised, player.tickCount));
        }
        return clip;
    }

    static @Nullable HeldGun current(Player player, HumanoidArm arm, LunarWeaponType type) {
        HeldGun pose = genericPoses.get(player);
        return pose != null && pose.arm == arm && pose.type == type && pose.tick == player.tickCount ? pose : null;
    }

    static @Nullable String clip(LunarWeaponType type, HumanoidArm arm, boolean raised, Predicate<String> available) {
        // YSM's TAC clips animate the right-hand locator. Hand-specific clips refer to physical sides.
        boolean right = arm == HumanoidArm.RIGHT;
        String specific = (raised ? "use_" : "hold_") + (right ? "mainhand$" : "offhand$")
                + ReverieDreams.MOD_ID + ":" + type.itemPath();
        if (available.test(specific)) return specific;
        String weapon = type == LunarWeaponType.PISTOL ? "pistol" : "rifle";
        String action = (raised ? "tac:aim:" : "tac:hold:") + weapon;
        if (right && available.test(action)) return action;
        String hold = right ? "hold_mainhand:charged_crossbow" : "hold_offhand:charged_crossbow";
        if (available.test(hold)) return hold;
        // A model with only a ready pose should not lower its arms when the trigger is pressed.
        return right && raised && available.test("tac:hold:" + weapon) ? "tac:hold:" + weapon : null;
    }
}
