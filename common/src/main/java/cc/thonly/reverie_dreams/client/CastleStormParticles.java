package cc.thonly.reverie_dreams.client;

import cc.thonly.reverie_dreams.world.gensokyo.CastleStorm;
import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Only emit the stretch of the storm near the viewer, including the bend above the trees. */
public final class CastleStormParticles {
    private static final DustParticleOptions JADE = new DustParticleOptions(0x74D6CD, 1.2f);
    private static final DustParticleOptions VIOLET = new DustParticleOptions(0xBD96D2, 1.25f);
    private static final DustParticleOptions PEARL = new DustParticleOptions(0xE8D5EE, 1.05f);
    private static final ColorParticleOption LEAF = ColorParticleOption.create(ParticleTypes.TINTED_LEAVES, 0xFFB7CF63);
    private static final BlockParticleOption STONE = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ANDESITE.defaultBlockState());

    private CastleStormParticles() {}

    public static void tick(Minecraft client) {
        ClientLevel level = client.level;
        var camera = client.getCameraEntity();
        if (level == null || camera == null || client.isPaused() || !GensokyoWorlds.isGensokyo(level)) return;
        Vec3 eye = camera.getEyePosition();
        Vec3 base = CastleStorm.CLEARING, top = CastleStorm.LEDGE;
        if (eye.z < top.z - 34 || eye.z > base.z + 34 || eye.y < base.y - 32 || eye.y > top.y + 32
                || eye.x < base.x - 34 || eye.x > top.x + 34) return;
        double time = level.getGameTime() % 24000 * Math.PI / 80;
        if (eye.distanceToSqr(base) < 1024) seal(level, base, time, 1.65);
        if (eye.distanceToSqr(top) < 1024) seal(level, top, -time, 1.18);
        var random = level.getRandom();
        if (Math.abs(eye.x - base.x) < 31) {
            for (int i = 0; i < 12; i++) {
                double y = eye.y + (random.nextDouble() - .5) * 54;
                if (y < base.y + .1 || y > top.y + 2) continue;
                double angle = time * 2 - (y - base.y) * .48 + i * Math.PI;
                double radius = 1.8 + .5 * Math.sin(y * .32) + random.nextDouble() * .6;
                double u = Math.cos(angle), v = Math.sin(angle);
                double x = base.x + u * radius, z = base.z + v * radius;
                level.addParticle(i % 3 == 0 ? ParticleTypes.CLOUD : ParticleTypes.END_ROD,
                        x, y, z, -.065 * v, .19, .065 * u);
                if (i == 0) {
                    // Vanilla leaves and debris reset their initial velocity in their factories.
                    var mote = client.particleEngine.createParticle(y < base.y + 36 ? LEAF : STONE, x, y, z, 0, 0, 0);
                    if (mote != null) {
                        mote.setParticleSpeed(-.055 * v, y < base.y + 36 ? .22 : .39, .055 * u);
                        mote.setLifetime(y < base.y + 36 ? 32 : 8);
                    }
                }
            }
        }
        if (Math.abs(eye.y - top.y) > 25) return;
        for (int i = 2; i < CastleStorm.ROUTE.size() - 1; i++) {
            Vec3 a = CastleStorm.ROUTE.get(i - 1), b = CastleStorm.ROUTE.get(i);
            Vec3 direction = b.subtract(a).normalize();
            double start = Math.max(0, eye.subtract(a).dot(direction) - 25);
            double end = Math.min(a.distanceTo(b), eye.subtract(a).dot(direction) + 25);
            if (end < start) continue;
            for (double t = start + random.nextDouble() * 4; t < end; t += 4) {
                Vec3 point = a.add(direction.scale(t));
                if (point.distanceToSqr(eye) > 900 || point.x > top.x - 10) continue;
                double side = (random.nextBoolean() ? 1 : -1) * (1.05 + .2 * Math.sin(t * .45 - time));
                Vec3 edge = point.add(-direction.z * side, .5 + random.nextDouble() * .6, direction.x * side);
                level.addParticle(random.nextInt(4) == 0 ? ParticleTypes.CLOUD : ParticleTypes.END_ROD,
                        edge.x, edge.y, edge.z, direction.x * .18, direction.y * .18, direction.z * .18);
                level.addParticle(ParticleTypes.GLOW, edge.x, edge.y, edge.z, 0, .18, 0);
            }
        }
    }

    private static void seal(ClientLevel level, Vec3 center, double time, double radius) {
        for (int k = 0; k < 16; k++) {
            double angle = k * Math.PI / 8 + time;
            double u = Math.cos(angle), v = Math.sin(angle);
            level.addParticle(k % 4 == 0 ? PEARL : JADE,
                    center.x + radius * u, center.y + .13, center.z + radius * v, 0, .008, 0);
            // The counter-rotating inner square marks where the player should stand.
            double inner = .62 * radius / Math.max(Math.abs(u), Math.abs(v));
            level.addParticle(VIOLET, center.x + inner * u, center.y + .19, center.z - inner * v, 0, .01, 0);
        }
        for (int i = 0; i < 3; i++) {
            double angle = time * 2 + i * Math.PI * 2 / 3;
            level.addParticle(ParticleTypes.END_ROD, center.x + Math.cos(angle) * radius,
                    center.y + .12, center.z + Math.sin(angle) * radius, 0, .09, 0);
        }
    }
}
