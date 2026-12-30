package cc.thonly.reverie_dreams.paper.workshop;

import net.momirealms.craftengine.core.util.Direction;
import org.bukkit.Location;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Reproduce WorkshopDisplays in block-local coordinates. No persistent copy of a stored stack. */
final class WorkshopDisplays {
    private final ItemDisplay[] parts = new ItemDisplay[5];
    private int lastAngle = -1;

    void update(WorkshopController host) {
        var state = host.blockEntity().blockState();
        Direction facing = state.get(state.<Direction>getProperty("facing"));
        int yaw = switch (facing) {
            case EAST -> 90;
            case SOUTH -> 180;
            case WEST -> 270;
            default -> 0;
        };
        var center = host.location();
        if (host.kind() == WorkshopKind.YAGEN) {
            if (parts[1] == null || !parts[1].isValid() || lastAngle != host.angle()) {
                var wheel = WorkshopModule.build("reverie_dreams:workshop/yagen_wheel", 1);
                part(1, center, wheel, 0, 7.0 / 16, 0, 1, yaw, host.angle() * 22.5f, lastAngle >= 0);
                lastAngle = host.angle();
            }
        }
        if (host.kind().tray()) {
            for (int i = 0; i < 4; i++) {
                part(i, center, host.item(i), i % 2 == 0 ? -.25 : .25, .15, i < 2 ? -.25 : .25,
                        .3f, yaw, 90, false);
            }
        } else {
            var output = host.item(4);
            boolean yagen = host.kind() == WorkshopKind.YAGEN;
            part(0, center, output == null ? host.item(0) : output, 0, yagen ? .18 : .79, 0,
                    yagen && output != null ? .3f : .25f, yaw, 90, false);
        }
    }

    private void part(int slot, Location center, ItemStack stack, double dx, double height, double dz,
                      float scale, float yaw, float pitch, boolean interpolate) {
        var display = parts[slot];
        if (stack == null || stack.isEmpty()) {
            if (display != null) display.remove();
            parts[slot] = null;
            return;
        }
        double angle = Math.toRadians(yaw);
        var pos = center.clone().add(dx * Math.cos(angle) - dz * Math.sin(angle), height - .5,
                dx * Math.sin(angle) + dz * Math.cos(angle));
        // The client item display renderer adds a half-turn around local Y after its transform.
        var pose = new Transformation(new Vector3f(), new Quaternionf().rotationY((float) -angle)
                .rotateX((float) Math.toRadians(pitch)), new Vector3f(scale), new Quaternionf().rotationY((float) Math.PI));
        if (display == null || !display.isValid()) {
            parts[slot] = pos.getWorld().spawn(pos, ItemDisplay.class, entity -> {
                entity.setPersistent(false);
                entity.setGravity(false);
                entity.setInvulnerable(true);
                entity.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
                entity.setItemStack(stack.asQuantity(1));
                entity.setTransformation(pose);
            });
        } else {
            display.setItemStack(stack.asQuantity(1));
            display.setInterpolationDuration(interpolate ? 4 : 0);
            display.setInterpolationDelay(0);
            display.setTransformation(pose);
        }
    }

    void clear() {
        for (int i = 0; i < parts.length; i++) {
            if (parts[i] != null) parts[i].remove();
            parts[i] = null;
        }
        lastAngle = -1;
    }
}
