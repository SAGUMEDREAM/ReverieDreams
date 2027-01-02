package cc.thonly.reverie_dreams.world.gensokyo.ropeway;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** The cabin's origin is the centre of the walking surface, with local +Z along the track. */
final class RopewayDeck {
    static final double CEILING = 2.125;
    static final double ROOF = 2.25;
    private static final float LOOK_LIMIT = 80;
    private static final double HALF_WIDTH = 1.25;
    private static final double HALF_LENGTH = 1.5;
    private final Vec3 origin;
    private final double cos;
    private final double sin;

    RopewayDeck(Vec3 origin, float yaw) {
        this.origin = origin;
        double angle = Math.toRadians(yaw);
        cos = Math.cos(angle);
        sin = Math.sin(angle);
    }

    static float facing(float yaw, int seat) {
        return yaw + (seat < 2 ? 0 : 180);
    }

    static float limitLook(float look, float facing) {
        float relative = Mth.wrapDegrees(look - facing);
        return look + (Mth.clamp(relative, -LOOK_LIMIT, LOOK_LIMIT) - relative);
    }

    Vec3 world(double x, double y, double z) {
        return origin.add(x * cos - z * sin, y, x * sin + z * cos);
    }

    Vec3 local(Vec3 position) {
        var v = position.subtract(origin);
        return new Vec3(v.x * cos + v.z * sin, v.y, v.z * cos - v.x * sin);
    }

    Vec3 aisle(int seat) {
        return world((seat & 1) == 0 ? -.46 : .46, 0, seat < 2 ? -.34 : .34);
    }

    boolean supports(Vec3 local) {
        return Math.abs(local.x) <= HALF_WIDTH && Math.abs(local.z) <= HALF_LENGTH
                && (Math.abs(local.y) < .065 || Math.abs(local.y - ROOF) < .065);
    }

    static boolean validStep(Vec3 feet) {
        return Math.abs(feet.x) <= HALF_WIDTH && Math.abs(feet.z) <= HALF_LENGTH
                && feet.y >= -.125 && feet.y < CEILING;
    }

    // A closed car carries even a jumping passenger. Keep feet inside the rail on the
    // outside of a bend and account for the player's axis-aligned width as the car turns.
    Vec3 carry(Vec3 local, double width, double height) {
        double margin = width * .5 * (Math.abs(cos) + Math.abs(sin)) + .18;
        double x = Math.max(0, HALF_WIDTH - margin);
        double z = Math.max(0, HALF_LENGTH - margin);
        return world(Mth.clamp(local.x, -x, x), Mth.clamp(local.y, 0, Math.max(0, CEILING - height)),
                Mth.clamp(local.z, -z, z));
    }

    /** Split oblique panels into short strips so their AABBs don't fill the aisle. */
    List<AABB> panels(int doorSide) {
        var boxes = new ArrayList<AABB>();
        horizontal(boxes, -.125, 0);
        horizontal(boxes, CEILING, ROOF);
        for (int side : new int[]{-1, 1}) {
            double end = side * (HALF_LENGTH - .0625);
            panel(boxes, -HALF_WIDTH, HALF_WIDTH, end - .0625, end + .0625, 0, CEILING);
            double edge = side * (HALF_WIDTH - .0625);
            if (side == doorSide) {
                panel(boxes, edge - .0625, edge + .0625, -HALF_LENGTH, -.5, 0, CEILING);
                panel(boxes, edge - .0625, edge + .0625, .5, HALF_LENGTH, 0, CEILING);
            } else {
                panel(boxes, edge - .0625, edge + .0625, -HALF_LENGTH, HALF_LENGTH, 0, CEILING);
            }
        }
        return boxes;
    }

    // Intersect each horizontal strip with both pairs of sides of the rotated rectangle.
    // A single bounding box would leave invisible ledges past the diagonal corners.
    private void horizontal(List<AABB> boxes, double bottom, double top) {
        if (Math.abs(sin * cos) < 1e-6) {
            panel(boxes, -HALF_WIDTH, HALF_WIDTH, -HALF_LENGTH, HALF_LENGTH, bottom, top);
            return;
        }
        double reach = HALF_WIDTH * Math.abs(sin) + HALF_LENGTH * Math.abs(cos);
        int count = (int) Math.ceil(2 * reach * 8);
        double half = reach / count;
        double width = (HALF_WIDTH + half * Math.abs(sin)) / Math.abs(cos);
        double length = (HALF_LENGTH + half * Math.abs(cos)) / Math.abs(sin);
        double extent = HALF_WIDTH * Math.abs(cos) + HALF_LENGTH * Math.abs(sin);
        for (int i = 0; i < count; i++) {
            double z = (2 * i + 1 - count) * half;
            double a = -z * sin / cos;
            double b = z * cos / sin;
            double left = Math.max(-extent, Math.max(a - width, b - length));
            double right = Math.min(extent, Math.min(a + width, b + length));
            boxes.add(new AABB(origin.x + left, origin.y + bottom, origin.z + z - half,
                    origin.x + right, origin.y + top, origin.z + z + half));
        }
    }

    private void panel(List<AABB> boxes, double x0, double x1, double z0, double z1, double y0, double y1) {
        boolean alongX = x1 - x0 > z1 - z0;
        int steps = Math.abs(sin * cos) < 1e-6 ? 1 : (int) Math.ceil(Math.max(x1 - x0, z1 - z0) * 4);
        double dx = (x1 - x0) / (alongX ? steps : 1);
        double dz = (z1 - z0) / (alongX ? 1 : steps);
        double rx = (Math.abs(cos) * dx + Math.abs(sin) * dz) / 2;
        double rz = (Math.abs(sin) * dx + Math.abs(cos) * dz) / 2;
        for (int i = 0; i < steps; i++) {
            var center = world(x0 + dx * (alongX ? i + .5 : .5), 0, z0 + dz * (alongX ? .5 : i + .5));
            boxes.add(new AABB(center.x - rx, center.y + y0, center.z - rz,
                    center.x + rx, center.y + y1, center.z + rz));
        }
    }
}
