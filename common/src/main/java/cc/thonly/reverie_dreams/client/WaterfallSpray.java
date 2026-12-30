package cc.thonly.reverie_dreams.client;

import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/** Falling ribbons and impact spray along the south face of the Nine Heavens waterfall. */
public final class WaterfallSpray {
    private static final int WEST = 5346, EAST = 5420, POOL = 683, CREST = 763, RANGE = 112;
    private static final Identifier CLOUD = Identifier.withDefaultNamespace("generic_7");
    private static final Identifier FROTH = Identifier.withDefaultNamespace("generic_6");
    private static final Identifier DROP = Identifier.withDefaultNamespace("drip_fall");

    private WaterfallSpray() {}

    /** Number of separate stretches sampled per tick, independent of frame rate. */
    public static int budget(ParticleStatus detail) {
        return switch (detail) {
            case ALL -> 18;
            case DECREASED -> 7;
            case MINIMAL -> 0;
        };
    }

    public static void tick(Minecraft client) {
        ClientLevel level = client.level;
        var camera = client.getCameraEntity();
        if (level == null || camera == null || client.isPaused() || !GensokyoWorlds.isGensokyo(level)) return;
        Vec3 eye = camera.getEyePosition();
        if (eye.x < WEST - RANGE || eye.x > EAST + RANGE || eye.z < 4965 - RANGE || eye.z > 5000 + RANGE
                || eye.y < POOL - RANGE || eye.y > CREST + RANGE || camera.isUnderWater()) return;
        int count = budget(client.options.particles().get());
        if (count == 0) return;

        var atlas = client.getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES);
        var random = level.getRandom();
        var pos = new BlockPos.MutableBlockPos();
        double phase = level.getGameTime() % 120 * Math.PI / 60;
        for (int i = 0; i < count; ++i) {
            double x = WEST + (i + random.nextDouble()) * (EAST + 1 - WEST) / count;
            int column = (int) x;
            // The hand-placed falling water extends several blocks beyond the heightmap edge.
            int edge = column <= 5374 ? 4997 - (column - WEST) / 4
                    : column <= 5394 ? 4990 - (column - 5374) * 17 / 20
                    : 4973 - (column - 5394) / 6;
            if (eye.distanceToSqr(x, Mth.clamp(eye.y, POOL + 1, CREST), edge) > RANGE * RANGE) continue;
            int z = curtain(level, pos, column, edge);
            if (z == 0) continue;
            if (i % 3 == level.getGameTime() % 3) fallingWater(client, level, eye, pos, atlas, x, z, phase);
            if (!level.getBlockState(pos.set(column, POOL, z)).is(Blocks.WATER)
                    || !level.isEmptyBlock(pos.set(column, POOL + 1, z))
                    || !level.isEmptyBlock(pos.set(column, POOL + 2, z))) continue;
            double distance = eye.distanceToSqr(x, POOL + 1, z);
            if (distance > 80 * 80 && random.nextDouble() > (RANGE * RANGE - distance) / (RANGE * RANGE - 80.0 * 80)) continue;

            // Short bursts drift along the curtain while the low foam persists between them.
            double surge = .5 + .5 * Math.sin((x - WEST) * .53 + phase);
            client.particleEngine.add(new Foam(level, x, z, atlas.getSprite(FROTH)));
            if (random.nextDouble() < .21 + .27 * surge) {
                client.particleEngine.add(new Mist(level, x, z, atlas.getSprite(CLOUD)));
            }
            if (distance < 64 * 64 && random.nextDouble() < .2 + .42 * surge) {
                for (int j = 0; j < 3; ++j) {
                    client.particleEngine.add(new Droplet(level, x, z, atlas.getSprite(DROP)));
                }
            }
        }
    }

    private static int curtain(ClientLevel level, BlockPos.MutableBlockPos pos, int x, int edge) {
        if (!level.hasChunk(x >> 4, (edge - 5) >> 4) || !level.hasChunk(x >> 4, (edge + 6) >> 4)) return 0;
        for (int z = edge + 5; z >= edge - 5; --z) {
            if (!level.getBlockState(pos.set(x, POOL + 1, z)).is(Blocks.WATER)) continue;
            if (level.getBlockState(pos.set(x, POOL + 12, z)).is(Blocks.WATER)) return z + 1;
        }
        return 0;
    }

    private static void fallingWater(Minecraft client, ClientLevel level, Vec3 eye, BlockPos.MutableBlockPos pos,
                                     TextureAtlas atlas, double x, int z, double phase) {
        var random = level.getRandom();
        int column = (int) x;
        int y = CREST - 1 - random.nextInt(10);
        if (eye.distanceToSqr(x, y, z) < RANGE * RANGE && exposed(level, pos, column, y, z)) {
            client.particleEngine.add(new Torrent(level, x, y, z, atlas.getSprite(DROP)));
        }
        // A gust lifts flecks off the sheet in broken, drifting bands.
        y = POOL + 12 + random.nextInt(60);
        double gust = Math.sin(phase * 2 + (x - WEST) * .22 - (y - POOL) * .14);
        if (gust > .58 && eye.distanceToSqr(x, y, z) < RANGE * RANGE && exposed(level, pos, column, y, z)) {
            client.particleEngine.add(new Spindrift(level, x, y, z, atlas.getSprite(CLOUD)));
        }
    }

    private static boolean exposed(ClientLevel level, BlockPos.MutableBlockPos pos, int x, int y, int z) {
        return level.getBlockState(pos.set(x, y, z - 1)).is(Blocks.WATER)
                && level.isEmptyBlock(pos.set(x, y, z));
    }

    private abstract static class Spray extends SingleQuadParticle {
        Spray(ClientLevel level, double x, double z, TextureAtlasSprite sprite) {
            this(level, x, POOL + 1.03, z, sprite);
        }

        Spray(ClientLevel level, double x, double y, double z, TextureAtlasSprite sprite) {
            super(level, x, y, z + .1, sprite);
            setColor(.89f, .96f, 1);
            roll = oRoll = random.nextFloat() * 6.28f;
        }

        @Override
        protected Layer getLayer() {
            return Layer.TRANSLUCENT;
        }
    }

    private static final class Torrent extends Spray {
        private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        Torrent(ClientLevel level, double x, int y, int z, TextureAtlasSprite sprite) {
            super(level, x, y, z, sprite);
            lifetime = 65;
            roll = oRoll = 0;
            setColor(.69f, .89f, 1);
            quadSize = .24f + random.nextFloat() * .34f;
            gravity = .82f;
            friction = 1;
            hasPhysics = false;
            setParticleSpeed(0, -.62 - random.nextDouble() * .58, .002);
        }

        @Override
        public void tick() {
            super.tick();
            if (y < POOL + 1 || !exposed(level, pos, (int) x, (int) y, (int) z)) remove();
        }

        // One falling point carries a tapered trail. Stretch it with velocity, keeping it vertical
        // in world space even when viewed from the pool or over the crest.
        @Override
        protected void extractRotatedQuad(QuadParticleRenderState state, Quaternionf rotation,
                                          float x, float y, float z, float partialTick) {
            float opacity = Math.min(1, (age + partialTick) / 5) * .52f;
            int light = getLightCoords(partialTick);
            for (int i = 0; i < 6; i++) {
                float taper = 1 - i * .12f;
                state.add(getLayer(), x, y - (float) yd * i * .095f, z,
                        rotation.x, rotation.y, rotation.z, rotation.w, quadSize * taper,
                        getU0(), getU1(), getV0(), getV1(), ARGB.colorFromFloat(opacity * taper, rCol, gCol, bCol), light);
            }
        }
    }

    private static final class Spindrift extends Spray {
        Spindrift(ClientLevel level, double x, int y, int z, TextureAtlasSprite sprite) {
            super(level, x, y, z, sprite);
            lifetime = 17 + random.nextInt(15);
            quadSize = .16f + random.nextFloat() * .34f;
            alpha = 0;
            friction = .93f;
            setParticleSpeed(.02 + random.nextDouble() * .1, -.22 - random.nextDouble() * .44, .07 + random.nextDouble() * .16);
        }

        @Override
        public void tick() {
            super.tick();
            float t = (float) age / lifetime;
            alpha = .88f * t * (1 - t);
            quadSize += .022f;
            oRoll = roll;
            roll += .035f;
        }
    }

    private static final class Mist extends Spray {
        Mist(ClientLevel level, double x, double z, TextureAtlasSprite sprite) {
            super(level, x, z, sprite);
            lifetime = 38 + random.nextInt(22);
            quadSize = .43f + random.nextFloat() * .37f;
            alpha = 0;
            friction = .985f;
            setParticleSpeed((random.nextDouble() - .35) * .11, .055 + random.nextDouble() * .12, .03 + random.nextDouble() * .1);
        }

        @Override
        public void tick() {
            super.tick();
            float t = (float) age / lifetime;
            // Vanilla discards alpha below 0.1. Keep the soft middle of the billow visible.
            alpha = .8f * t * (1 - t);
            quadSize += .012f;
            oRoll = roll;
            roll += .014f;
        }
    }

    private static final class Foam extends Spray {
        Foam(ClientLevel level, double x, double z, TextureAtlasSprite sprite) {
            super(level, x, z, sprite);
            lifetime = 16 + random.nextInt(13);
            quadSize = .38f + random.nextFloat() * .52f;
            alpha = .8f;
            setParticleSpeed((random.nextDouble() - .5) * .14, .04 + random.nextDouble() * .12, .08 + random.nextDouble() * .15);
        }

        @Override
        public void tick() {
            super.tick();
            float t = (float) age / lifetime;
            // Damped bobbing as each crest rolls away from the plunge.
            yd = yd * .78 + (POOL + 1.12 - y) * .16;
            alpha = .8f * (1 - t * t);
            oRoll = roll;
            roll += .14f;
        }
    }

    private static final class Droplet extends Spray {
        Droplet(ClientLevel level, double x, double z, TextureAtlasSprite sprite) {
            super(level, x, z, sprite);
            quadSize = .09f + random.nextFloat() * .17f;
            lifetime = 25;
            gravity = .95f;
            setParticleSpeed((random.nextDouble() - .5) * .32, .18 + random.nextDouble() * .34, .05 + random.nextDouble() * .24);
        }

        @Override
        public void tick() {
            super.tick();
            if (onGround || y < POOL + .9) remove();
        }
    }
}
