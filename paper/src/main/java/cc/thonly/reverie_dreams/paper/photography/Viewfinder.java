package cc.thonly.reverie_dreams.paper.photography;

import java.util.List;

/** Square first-person camera. World reads stay on the tick thread, in small slices. */
final class Viewfinder {
    static final int SIZE = 128;
    static final int RANGE = 64;
    private static final double TAN = Math.tan(Math.toRadians(75) * 0.5);
    private final double x, y, z, sinYaw, cosYaw, sinPitch, cosPitch;
    private final int crop;
    private final List<Subject> subjects;
    private final byte sky;

    interface Scene {
        /** 0 is transparent, -1 ends the ray at an unavailable chunk. All palette indices are unsigned. */
        int sample(int x, int y, int z, int axis, int step);
    }

    /** A visible body part in world space relative to the shutter position. */
    record Subject(double minX, double minY, double minZ, double maxX, double maxY, double maxZ, byte color) {
        double entry(double ix, double iy, double iz, double far) {
            double x1 = minX * ix, x2 = maxX * ix;
            double y1 = minY * iy, y2 = maxY * iy;
            double near = Math.max(Math.min(x1, x2), Math.min(y1, y2));
            double end = Math.min(Math.max(x1, x2), Math.max(y1, y2));
            if (end < 0 || near > end || near >= far) return far;
            double z1 = minZ * iz, z2 = maxZ * iz;
            near = Math.max(near, Math.min(z1, z2));
            end = Math.min(end, Math.max(z1, z2));
            return near > 0 && near < far && near <= end ? near : far;
        }
    }

    Viewfinder(double x, double y, double z, float yaw, float pitch, int fov, List<Subject> subjects, byte sky) {
        this.x = x;
        this.y = y;
        this.z = z;
        sinYaw = Math.sin(Math.toRadians(yaw));
        cosYaw = Math.cos(Math.toRadians(yaw));
        sinPitch = Math.sin(Math.toRadians(pitch));
        cosPitch = Math.cos(Math.toRadians(pitch));
        crop = cropSize(fov);
        this.subjects = List.copyOf(subjects);
        this.sky = sky;
    }

    // Same integer crop as PhotoScreenshotHelper after resizeImage.
    static int cropSize(int fov) {
        double scale = Math.tan(Math.toRadians(Math.clamp(fov, 30, 110)) * 0.5) / TAN;
        return Math.clamp((int) (SIZE / scale), 1, SIZE);
    }

    private double position(int coordinate) {
        int source = (SIZE - crop) / 2 + coordinate * crop / SIZE;
        return ((source + .5) * 2 / SIZE - 1) * TAN;
    }

    byte pixel(Scene scene, int index) {
        double right = position(index % SIZE), down = position(index / SIZE);
        double horizontal = cosPitch - sinPitch * down;
        double dx = -sinYaw * horizontal - cosYaw * right;
        double dy = -sinPitch - cosPitch * down;
        double dz = cosYaw * horizontal - sinYaw * right;
        double ix = reciprocal(dx), iy = reciprocal(dy), iz = reciprocal(dz);
        double far = RANGE / Math.sqrt(1 + right * right + down * down);
        byte background = sky;
        for (var part : subjects) {
            double hit = part.entry(ix, iy, iz, far);
            if (hit < far) {
                far = hit;
                background = part.color();
            }
        }

        // Walk voxel boundaries in increasing distance. Never look behind a foreground block.
        int bx = (int) Math.floor(x), by = (int) Math.floor(y), bz = (int) Math.floor(z);
        int sx = ix < 0 ? -1 : 1, sy = iy < 0 ? -1 : 1, sz = iz < 0 ? -1 : 1;
        double tx = (bx + (sx > 0 ? 1 : 0) - x) * ix;
        double ty = (by + (sy > 0 ? 1 : 0) - y) * iy;
        double tz = (bz + (sz > 0 ? 1 : 0) - z) * iz;
        for (;;) {
            int color;
            if (tx <= ty && tx <= tz) {
                if (tx >= far) return background;
                bx += sx;
                tx += Math.abs(ix);
                color = scene.sample(bx, by, bz, 0, sx);
            } else if (ty <= tz) {
                if (ty >= far) return background;
                by += sy;
                ty += Math.abs(iy);
                color = scene.sample(bx, by, bz, 1, sy);
            } else {
                if (tz >= far) return background;
                bz += sz;
                tz += Math.abs(iz);
                color = scene.sample(bx, by, bz, 2, sz);
            }
            if (color != 0) return color < 0 ? sky : (byte) color;
        }
    }

    private static double reciprocal(double d) {
        return Math.abs(d) < 1e-12 ? 1e12 : 1 / d;
    }
}
