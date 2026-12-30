package cc.thonly.reverie_dreams.paper.wardrobe;

import cc.thonly.reverie_dreams.paper.wardrobe.WearableCatalog.Kind;
import cc.thonly.reverie_dreams.paper.wardrobe.WearableCatalog.Piece;
import cc.thonly.reverie_dreams.paper.wardrobe.WearableCatalog.Slot;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.inventory.MainHand;
import org.joml.Matrix4f;

import static cc.thonly.reverie_dreams.paper.wardrobe.WearablePose.DEG;
import static cc.thonly.reverie_dreams.paper.wardrobe.WearablePose.PI;
import static cc.thonly.reverie_dreams.paper.wardrobe.WearablePose.lerp;

/** Samples the same turn, stride, food, landing and fold responses as the Mod, once per wearer and slot. */
final class WearableMotion {
    private float lastTime = Float.NEGATIVE_INFINITY;
    private float speed, stride, turn, yaw, crouch, air, swim, riding, folded, spread;
    private float lastTreat = Float.NEGATIVE_INFINITY, reaction = Float.NEGATIVE_INFINITY, landed = Float.NEGATIVE_INFINITY;
    private boolean holding, airborne;
    private double x, z;

    static boolean favorite(Kind kind, String food) {
        if (food == null) return false;
        return switch (kind) {
            case WOLF -> food.equals("reverie_dreams:cuisine/bamboo_shoots_fried_meat");
            case FOX, NINE -> food.equals("reverie_dreams:cuisine/fried_tofu");
            case CAT -> food.equals("reverie_dreams:cuisine/secret_dried_fish");
            case TANUKI -> food.equals("reverie_dreams:cuisine/rice_ball");
            case RABBIT -> food.equals("reverie_dreams:cuisine/mochi");
            default -> false;
        };
    }

    WearablePose.Frame sample(Player player, Piece piece, Location at, boolean wings, String foodId) {
        float age = player.getTicksLived();
        float elapsed = age - lastTime;
        boolean reset = elapsed <= 0 || elapsed > 3;
        float amount = reset ? 1 : 1 - (float) Math.exp(-elapsed * .38f);
        float facing = piece.slot() == Slot.HORNS ? at.getYaw() : player.getBodyYaw();
        float rate = reset ? 0 : Location.normalizeYaw(facing - yaw) / elapsed;
        turn = lerp(amount, turn, Math.clamp(rate / 18, -1f, 1f));
        yaw = facing;
        // WalkAnimationState is client-only. Approximate its input using feet travel in blocks/tick.
        float distance = reset ? 0 : (float) Math.hypot(at.getX() - x, at.getZ() - z) / elapsed;
        speed = lerp(amount, speed, Math.min(1f, distance * 4));
        stride = reset ? 0 : stride + speed * elapsed;
        x = at.getX();
        z = at.getZ();
        boolean wet = player.isSwimming() || player.isInWater();
        boolean water = wet || player.isGliding();
        boolean sitting = player.isInsideVehicle();
        boolean up = !player.isOnGround() && !water && !sitting && !player.isClimbing();
        boolean tucked = player.isSneaking() || player.isClimbing();
        crouch = lerp(amount, crouch, tucked ? 1 : 0);
        air = lerp(amount, air, up ? 1 : 0);
        swim = lerp(amount, swim, water ? 1 : 0);
        riding = lerp(amount, riding, sitting ? 1 : 0);
        folded = lerp(amount, folded, wings ? 1 : 0);
        boolean food = favorite(piece.kind(), foodId);
        boolean quiet = water || sitting || tucked;
        if (reset) {
            landed = lastTreat = reaction = Float.NEGATIVE_INFINITY;
        } else {
            if (airborne && player.isOnGround()) landed = age;
            if (food && !holding && !quiet && age - lastTreat >= 80) reaction = lastTreat = age;
        }
        if (quiet) reaction = Float.NEGATIVE_INFINITY;
        holding = food;
        airborne = up;
        lastTime = age;
        float target;
        if (wet || sitting || tucked) target = -1;
        else if (player.isFlying() || player.isGliding()) target = 1;
        else if (!player.isOnGround()) target = player.getVelocity().getY() > 0 ? 1 : .72f;
        else target = -.48f * speed;
        float response = piece.kind() == Kind.CLOWNPIECE ? (target > spread ? .8f : .22f) : .4f;
        spread = reset ? target : lerp(1 - (float) Math.exp(-elapsed * response), spread, target);
        return new WearablePose.Frame(age, stride, speed, turn, crouch, air, swim, riding, folded,
                Math.min(1, (age - reaction) / 20), Math.min(1, (age - landed) / 9),
                player.getMainHand() == MainHand.RIGHT ? -1 : 1, spread);
    }

    static Matrix4f body(Player player, Location at, Slot slot) {
        boolean head = slot == Slot.HORNS;
        var scaleAttribute = player.getAttribute(Attribute.SCALE);
        float scale = scaleAttribute == null ? 1 : (float) scaleAttribute.getValue();
        boolean horizontal = player.isSwimming() || player.isGliding();
        float height = horizontal ? .42f : player.isSneaking() ? 1.2f : 1.5f;
        float pitch = head ? at.getPitch() * DEG : horizontal ? PI * .5f + at.getPitch() * DEG
                : player.isSneaking() ? .5f : 0;
        var body = new Matrix4f().rotateY(-player.getBodyYaw() * DEG).scale(scale)
                .translate(0, height, horizontal ? .52f : 0);
        if (head) body.rotateY((player.getBodyYaw() - at.getYaw()) * DEG);
        body.rotateX(PI + pitch);
        var inventory = player.getInventory();
        boolean chest = !WardrobeInventory.empty(inventory.getChestplate());
        if (head && !WardrobeInventory.empty(inventory.getHelmet())) body.scale(1.14f, 1.1f, 1.14f);
        if (slot == Slot.WINGS && chest) body.translate(0, 0, 1 / 16f);
        if (slot == Slot.TAILS && (chest || !WardrobeInventory.empty(inventory.getLeggings())))
            body.translate(0, 0, .65f / 16);
        return body;
    }
}
