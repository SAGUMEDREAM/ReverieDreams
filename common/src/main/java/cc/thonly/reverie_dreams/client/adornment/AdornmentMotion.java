package cc.thonly.reverie_dreams.client.adornment;

import cc.thonly.reverie_dreams.registry.content.item.Adornment;
import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;

/** One sampler per wearer and slot. Render passes receive immutable snapshots. */
final class AdornmentMotion {
    record Frame(float age, float stride, float speed, float turn, float crouch, float air,
                 float swim, float riding, float folded, float treat, float landing, float hand) {}

    private Adornment lastPiece;
    private float lastTime;
    private float yaw;
    private float speed, turn, crouch, air, swim, riding, folded;
    private float lastTreat = Float.NEGATIVE_INFINITY;
    private float reaction = Float.NEGATIVE_INFINITY;
    private float landed = Float.NEGATIVE_INFINITY;
    private boolean holding, airborne;

    Frame sample(Player player, Adornment piece, float partialTick, boolean wings) {
        float age = player.tickCount + partialTick;
        float delta = age - lastTime;
        boolean reset = piece != lastPiece || delta < 0 || delta > 3;
        float amount = reset ? 1 : 1 - (float) Math.exp(-delta * .38f);
        float facing = piece.slot == Adornment.Slot.HORNS ? player.getViewYRot(partialTick)
                : Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
        if (delta > 0 || reset) {
            float rate = reset ? 0 : Mth.wrapDegrees(facing - yaw) / delta;
            turn = Mth.lerp(amount, turn, Mth.clamp(rate / 18f, -1, 1));
            yaw = facing;
        }
        speed = Mth.lerp(amount, speed, Mth.clamp(player.walkAnimation.speed(partialTick), 0f, 1f));
        boolean water = player.isVisuallySwimming() || player.isInWater() || player.isFallFlying();
        boolean sitting = player.isPassenger();
        boolean up = !player.onGround() && !water && !sitting && !player.onClimbable();
        boolean tucked = player.isCrouching() || player.onClimbable();
        crouch = Mth.lerp(amount, crouch, tucked ? 1 : 0);
        air = Mth.lerp(amount, air, up ? 1 : 0);
        swim = Mth.lerp(amount, swim, water ? 1 : 0);
        riding = Mth.lerp(amount, riding, sitting ? 1 : 0);
        folded = Mth.lerp(amount, folded, wings ? 1 : 0);
        boolean food = favorite(player, piece);
        boolean quiet = water || sitting || tucked;
        if (reset) {
            landed = lastTreat = reaction = Float.NEGATIVE_INFINITY;
        } else {
            if (airborne && player.onGround()) landed = age;
            if (food && !holding && !quiet && age - lastTreat >= 80) reaction = lastTreat = age;
        }
        if (quiet) reaction = Float.NEGATIVE_INFINITY;
        holding = food;
        airborne = up;
        lastTime = age;
        lastPiece = piece;
        return new Frame(age, player.walkAnimation.position(partialTick), speed, turn, crouch, air,
                swim, riding, folded, Math.min(1, (age - reaction) / 20), Math.min(1, (age - landed) / 9),
                player.getMainArm() == HumanoidArm.RIGHT ? -1 : 1);
    }

    private static boolean favorite(Player player, Adornment piece) {
        var hand = player.getMainHandItem();
        return switch (piece) {
            case WOLF -> hand.is(RDCuisineItems.BAMBOO_SHOOTS_FRIED_MEAT.asItem());
            case FOX, NINE -> hand.is(RDCuisineItems.FRIED_TOFU.asItem());
            case CAT -> hand.is(RDCuisineItems.SECRET_DRIED_FISH.asItem());
            case TANUKI -> hand.is(RDCuisineItems.RICE_BALL.asItem());
            case RABBIT -> hand.is(RDCuisineItems.MOCHI.asItem());
            default -> false;
        };
    }
}
