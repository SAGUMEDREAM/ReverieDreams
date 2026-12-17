package cc.thonly.reverie_dreams.client.moon;

import java.util.function.DoubleBinaryOperator;

/** Visual choices for this mod, rather than an astronomical simulation. */
public final class MoonSkyProfile {
    public static final float SUN_AZIMUTH = -65;
    public static final float SUN_ALTITUDE = 50;
    public static final float EARTH_AZIMUTH = 135;
    public static final float EARTH_ALTITUDE = 30;
    public static final float SUN_RADIUS = 12;
    public static final float EARTH_RADIUS = 16;
    public static final float PHANTOM_AZIMUTH = 25;
    public static final float PHANTOM_ALTITUDE = 45;
    public static final float PHANTOM_RADIUS = 48;
    private static final int SAMPLE_SPACING = 16;
    private static final double BLEND_RADIUS = 48;

    private MoonSkyProfile() {}

    /** A world-anchored kernel stays continuous across both biome and sample-grid edges. */
    public static float seaWeight(double x, double z, DoubleBinaryOperator seaAt) {
        int gridX = (int) Math.floor(x / SAMPLE_SPACING);
        int gridZ = (int) Math.floor(z / SAMPLE_SPACING);
        double sea = 0;
        double total = 0;
        for (int dx = -2; dx <= 3; dx++) {
            double sampleX = (gridX + dx) * (double) SAMPLE_SPACING;
            double wx = kernel((sampleX - x) / BLEND_RADIUS);
            for (int dz = -2; dz <= 3; dz++) {
                double sampleZ = (gridZ + dz) * (double) SAMPLE_SPACING;
                double weight = wx * kernel((sampleZ - z) / BLEND_RADIUS);
                if (weight > 0) {
                    sea += weight * seaAt.applyAsDouble(sampleX, sampleZ);
                    total += weight;
                }
            }
        }
        return (float) (sea / total);
    }

    private static double kernel(double distance) {
        double value = Math.max(0, 1 - distance * distance);
        return value * value;
    }

    public static float starBrightness(float seaWeight) {
        return 0.55f - seaWeight * 0.15f;
    }
}
