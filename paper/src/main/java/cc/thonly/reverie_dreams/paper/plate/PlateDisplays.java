package cc.thonly.reverie_dreams.paper.plate;

import cc.thonly.reverie_dreams.paper.util.Ids;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.momirealms.craftengine.bukkit.api.CraftEngineItems;
import net.momirealms.craftengine.core.util.Direction;
import org.bukkit.Location;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** The plate itself is a CE state renderer. Only the two contents are transient entities. */
final class PlateDisplays {
    static final double CUP = (13.25 - 8) / 16;
    static final double DISH = (5.5 - 8) / 16;
    static final float CUP_WIDTH = 4.5f / 16;
    private ItemDisplay dish;
    private ItemDisplay drink;

    static double offset(String support) {
        return switch (support) {
            case "path" -> -9.0 / 16;
            case "slab" -> -.5;
            default -> 0;
        };
    }

    boolean missing(boolean hasDish, boolean hasDrink) {
        return (hasDish && (dish == null || !dish.isValid())) || (hasDrink && (drink == null || !drink.isValid()));
    }

    void update(Location center, Direction facing, String support, ItemStack main, ItemStack side) {
        center.add(0, offset(support), 0);
        dish = show(dish, center, facing, main, false, side != null);
        drink = show(drink, center, facing, side, true, side != null);
    }

    private static ItemDisplay show(ItemDisplay current, Location center, Direction facing, ItemStack stack,
                                    boolean cup, boolean paired) {
        if (stack == null) {
            if (current != null) current.remove();
            return null;
        }
        var id = CraftEngineItems.getCustomItemId(stack);
        String ns = id == null ? "minecraft" : id.namespace();
        String path = id == null ? stack.getType().getKey().getKey() : id.value();
        boolean local = ns.equals(Ids.MOD_ID);
        var display = cup ? CraftEngineItems.byId(Ids.key("plated_drink/" + (local ? "" : ns + "/") + path)) : null;
        boolean modeledCup = display != null;
        if (!cup && local && path.startsWith("cuisine/")) display = CraftEngineItems.byId(Ids.key("plated_" + path));
        if (display == null) display = CraftEngineItems.byId(Ids.key("plated_food/" + ns + "/" + path));
        var visual = display != null ? display.buildBukkitItem() : stack.asQuantity(1);
        var context = ItemDisplay.ItemDisplayTransform.NONE;
        float scale = paired ? 10f / 14 : 1;
        double h = 1.0 / 16;
        float pitch = 0;
        if (cup) {
            // Non-catalogue models have no server-side mesh bounds. Fit an ordinary unit item.
            scale = modeledCup ? CUP_WIDTH * 2 : CUP_WIDTH;
            h = scale * .5;
        } else if (display != null) {
            h += scale * .5;
        } else if (stack.hasData(DataComponentTypes.FOOD) || ns.equals("farmersdelight")) {
            scale *= (float) (.74 / Math.sqrt(2));
            pitch = (float) -Math.PI / 2;
            h += scale / 32;
        } else {
            h += scale * (.2 - 1.0 / 16);
            context = ItemDisplay.ItemDisplayTransform.GROUND;
        }
        double shift = cup ? CUP : paired ? DISH : 0;
        var right = facing.counterClockWise();
        var offset = new Vector3f((float) (right.stepX() * shift), (float) (h - .5), (float) (right.stepZ() * shift));
        var turn = new Quaternionf().rotationY((float) Math.atan2(facing.stepX(), facing.stepZ())).rotateX(pitch);
        var pose = new Transformation(offset, turn, new Vector3f(scale), new Quaternionf().rotationY((float) Math.PI));
        if (current == null || !current.isValid()) {
            var transform = context;
            return center.getWorld().spawn(center, ItemDisplay.class, entity -> {
                entity.setGravity(false);
                entity.setPersistent(false);
                entity.setInvulnerable(true);
                entity.setItemDisplayTransform(transform);
                entity.setItemStack(visual);
                entity.setTransformation(pose);
            });
        }
        if (current.getLocation().distanceSquared(center) > 1e-8) current.teleport(center);
        current.setItemDisplayTransform(context);
        current.setItemStack(visual);
        current.setTransformation(pose);
        return current;
    }

    void clear() {
        if (dish != null) dish.remove();
        if (drink != null) drink.remove();
        dish = drink = null;
    }
}
