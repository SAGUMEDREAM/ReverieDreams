package cc.thonly.reverie_dreams.paper.specialweapons;

import cc.thonly.reverie_dreams.entity.misc.spark.MasterSparkBeam;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/** Same transforms as the project's vanilla-client BaguaFurnaceHolder. Only the furnace is saved. */
final class SparkDisplay {
    private static final int SEGMENTS = 6;
    private static final Display.Brightness BRIGHT = new Display.Brightness(15, 15);
    private final ItemDisplay furnace;
    private final List<BlockDisplay> parts = new ArrayList<>(2 * SEGMENTS + 1);
    private float strength = -1, length = -1, yaw = Float.NaN, pitch = Float.NaN;

    SparkDisplay(ItemDisplay furnace) {
        this.furnace = furnace;
    }

    static void prepare(ItemDisplay furnace) {
        furnace.setBrightness(BRIGHT);
        furnace.setInterpolationDuration(1);
        furnace.setTeleportDuration(2);
        furnace.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
    }

    private static BlockDisplay part(Location origin, Material material) {
        return origin.getWorld().spawn(origin, BlockDisplay.class, display -> {
            display.setPersistent(false);
            display.setBlock(material.createBlockData());
            display.setBrightness(BRIGHT);
            display.setInterpolationDuration(1);
            display.setDisplayWidth(64);
            display.setDisplayHeight(64);
            display.setTransformationMatrix(new Matrix4f().scale(0));
        });
    }

    private boolean assemble() {
        if (!parts.isEmpty() && parts.stream().allMatch(Display::isValid)) return true;
        clear();
        var at = furnace.getLocation();
        for (int i = 0; i < SEGMENTS; i++) {
            parts.add(part(at, Material.WHITE_CONCRETE));
            parts.add(part(at, Material.LIGHT_BLUE_STAINED_GLASS));
        }
        parts.add(part(at, Material.WHITE_STAINED_GLASS));
        if (parts.stream().allMatch(Display::isValid)) return true;
        clear();
        return false;
    }

    void update(int age, float pitch, float yaw, float charge, float strength, float length) {
        float pulse = 1 + (float) Math.sin(age * .3f) * .04f;
        var base = new Matrix4f().translate(0, (float) MasterSparkBeam.MOUNT_HEIGHT, 0)
                .rotateY((float) Math.toRadians(-yaw));
        apply(furnace, new Matrix4f(base).rotateX((float) Math.toRadians(pitch + 90))
                .scale(2 * pulse * (1 + charge * .08f)).translate(0, .5f, 0).rotateY((float) Math.PI));
        if (strength <= 0 && charge <= 0) {
            if (!parts.isEmpty()) clear();
            return;
        }
        if (!assemble()) return;
        if (this.pitch == pitch && this.yaw == yaw && this.strength == strength && this.length == length) return;
        this.pitch = pitch;
        this.yaw = yaw;
        this.strength = strength;
        this.length = length;
        var axis = base.rotateX((float) Math.toRadians(pitch)).translate(0, 0, (float) MasterSparkBeam.MUZZLE_OFFSET);
        float glow = Math.max(strength, charge) * .4f;
        apply(parts.getLast(), new Matrix4f(axis).translate(-glow, -glow, 0).scale(glow * 2, glow * 2, glow * .4f));
        for (int i = 0; i < SEGMENTS; i++) {
            float from = length * i / SEGMENTS;
            float radius = (float) MasterSparkBeam.radiusAt(from) * strength;
            apply(parts.get(2 * i), segment(axis, from, length / SEGMENTS, radius * .52f));
            apply(parts.get(2 * i + 1), segment(axis, from, length / SEGMENTS, radius));
        }
    }

    private static Matrix4f segment(Matrix4f axis, float from, float size, float radius) {
        if (radius <= 0 || size <= 0) return new Matrix4f().scale(0);
        return new Matrix4f(axis).translate(-radius, -radius, from).scale(radius * 2, radius * 2, size);
    }

    private static void apply(Display display, Matrix4f matrix) {
        display.setTransformationMatrix(matrix);
        display.setInterpolationDelay(0);
    }

    void clear() {
        for (var display : parts) display.remove();
        parts.clear();
        strength = -1;
    }
}
