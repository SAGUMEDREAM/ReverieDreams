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
    static final int WEST = 5346, EAST = 5420, POOL = 683, CREST = 763;
    private static final int RANGE = 160;
    // Use the soft alpha ramp across this sprite for the flow, broken pixels for the spray.
    private static final Identifier HAZE = Identifier.withDefaultNamespace("flash");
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
        WaterfallAmbience.tick(client);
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
        double phase = level.getGameTime() % 240 * Math.PI / 120;
        int splashCount = client.options.particles().get() == ParticleStatus.ALL ? 3 : 2;
        for (int i = 0; i < count; ++i) {
            double x = WEST + (i + random.nextDouble()) * (EAST + 1 - WEST) / count;
            int column = (int) x;
            int edge = edge(column);
            double distance = eye.distanceToSqr(x, Mth.clamp(eye.y, POOL + 1, CREST), edge);
            if (distance >= RANGE * RANGE) continue;
            if (distance > 96 * 96 && random.nextDouble() > (RANGE - Math.sqrt(distance)) / 64) continue;
            int z = curtain(level, pos, column, edge);
            if (z == 0) continue;
            // Keep distinct heavy and thin channels, with surges travelling across them.
            double flow = flow(x, phase);
            if (random.nextDouble() < .26 + .65 * flow) {
                fallingWater(client, level, eye, pos, atlas, x, z, phase, flow);
            }
            if (!level.getBlockState(pos.set(column, POOL, z)).is(Blocks.WATER)
                    || !level.isEmptyBlock(pos.set(column, POOL + 1, z))
                    || !level.isEmptyBlock(pos.set(column, POOL + 2, z))) continue;
            double poolDistance = eye.distanceToSqr(x, POOL + 1, z);
            if (poolDistance > RANGE * RANGE) continue;
            client.particleEngine.add(new Foam(level, x, z, atlas.getSprite(FROTH), flow));
            if (random.nextDouble() < .36 + .58 * flow) {
                client.particleEngine.add(new Mist(level, x, z, atlas.getSprite(HAZE), atlas.getSprite(CLOUD), flow));
            }
            if (poolDistance < 78 * 78 && random.nextDouble() < .15 + .48 * flow) {
                for (int j = 0; j < splashCount; ++j) {
                    client.particleEngine.add(new Droplet(level, x, z, atlas.getSprite(DROP)));
                }
            }
        }
    }

    // The hand-placed falling water extends several blocks beyond the heightmap edge.
    static int edge(int column) {
        return column <= 5374 ? 4997 - (column - WEST) / 4
                : column <= 5394 ? 4990 - (column - 5374) * 17 / 20
                : 4973 - (column - 5394) / 6;
    }

    private static double flow(double x, double phase) {
        double offset = x - WEST;
        return .5 + .23 * Math.sin(offset * .32 + Math.sin(phase))
                + .14 * Math.sin(offset * .87 - phase) + .13 * Math.sin(offset * .15 + phase * 3);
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
                                     TextureAtlas atlas, double x, int z, double phase, double flow) {
        var random = level.getRandom();
        int column = (int) x;
        if (exposed(level, pos, column, CREST - 1, z)) {
            client.particleEngine.add(new Torrent(level, x, z, atlas.getSprite(HAZE), flow));
            if (eye.distanceToSqr(x, CREST, z) < 96 * 96) {
                int upstream = z - 2 - random.nextInt(6);
                if (level.hasChunk(column >> 4, upstream >> 4)
                        && level.getBlockState(pos.set(column, CREST, upstream)).is(Blocks.WATER)
                        && level.isEmptyBlock(pos.set(column, CREST + 1, upstream))) {
                    client.particleEngine.add(new Rapids(level, x, upstream, z, atlas.getSprite(FROTH)));
                }
            }
        }
        // A gust lifts flecks off the sheet in broken, drifting bands.
        int y = POOL + 12 + random.nextInt(60);
        double gust = Math.sin(phase * 2 + (x - WEST) * .22 - (y - POOL) * .14);
        if (gust > .38 && eye.distanceToSqr(x, y, z) < 104 * 104 && exposed(level, pos, column, y, z)) {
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

    /** Broken flecks of foam approach the lip, accelerating into the drop. */
    private static final class Rapids extends Spray {
        private final int lip;

        Rapids(ClientLevel level, double x, int z, int lip, TextureAtlasSprite sprite) {
            super(level, x, CREST + .94, z, sprite);
            this.lip = lip;
            lifetime = 30;
            alpha = 0;
            quadSize = .32f + random.nextFloat() * .55f;
            hasPhysics = false;
            friction = 1;
            setParticleSpeed(0, 0, .22 + random.nextDouble() * .12);
        }

        @Override
        public void tick() {
            super.tick();
            zd *= 1.055;
            alpha = Math.min(1, age * .22f) * .68f;
            if (z >= lip) remove();
        }

        @Override
        protected void extractRotatedQuad(QuadParticleRenderState state, Quaternionf rotation,
                                          float x, float y, float z, float partialTick) {
            // Lay foam on the surface rather than standing it on edge above the lake.
            rotation.rotationX(-Mth.HALF_PI).rotateZ(roll);
            super.extractRotatedQuad(state, rotation, x, y, z, partialTick);
        }
    }

    private static final class Torrent extends Spray {
        private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        private final int face;

        Torrent(ClientLevel level, double x, int z, TextureAtlasSprite sprite, double flow) {
            super(level, x, CREST + .86, z, sprite);
            face = z;
            lifetime = 66;
            roll = oRoll = 0;
            setColor(.69f, .9f, 1);
            quadSize = .17f + random.nextFloat() * .19f + (float) flow * .18f;
            gravity = 1.24f;
            friction = 1;
            hasPhysics = false;
            setParticleSpeed(0, -.15 - random.nextDouble() * .36, .04 + flow * .13);
        }

        @Override
        public void tick() {
            super.tick();
            zd *= .932;
            if (y < POOL + 1 || !level.hasChunk((int) x >> 4, (face - 1) >> 4)
                    || !level.hasChunk((int) x >> 4, face >> 4)
                    || !exposed(level, pos, (int) x, (int) y, face)) remove();
        }

        @Override
        public FacingCameraMode getFacingCameraMode() {
            return FacingCameraMode.LOOKAT_Y;
        }

        // Sample the same horizontal line of the soft sprite along the whole strip.
        // Contiguous vertical segments avoid dotted trails as the water accelerates.
        @Override
        protected void extractRotatedQuad(QuadParticleRenderState state, Quaternionf rotation,
                                          float x, float y, float z, float partialTick) {
            float opacity = Math.min(1, (age + partialTick) / 4) * .35f;
            int light = getLightCoords(partialTick);
            float v = (getV0() + getV1()) * .5f;
            float length = Math.min((float) (CREST + .92 - this.y), .45f - (float) yd * 3);
            float rise = 0;
            for (int i = 0; i < 11 && rise < length; i++) {
                float taper = 1 - .052f * i;
                float radius = Math.min(quadSize * taper, (length - rise) * .5f);
                float strength = opacity * taper * (i == 0 ? .64f : 1);
                state.add(getLayer(), x, y + rise + radius, z,
                        rotation.x, rotation.y, rotation.z, rotation.w, radius,
                        getU0(), getU1(), v, v, ARGB.colorFromFloat(strength, rCol, gCol, bCol), light);
                rise += radius * 2;
            }
        }
    }

    private static final class Spindrift extends Spray {
        Spindrift(ClientLevel level, double x, int y, int z, TextureAtlasSprite sprite) {
            super(level, x, y, z, sprite);
            lifetime = 17 + random.nextInt(15);
            quadSize = .13f + random.nextFloat() * .29f;
            alpha = 0;
            friction = .93f;
            setParticleSpeed(.02 + random.nextDouble() * .1, -.22 - random.nextDouble() * .44, .07 + random.nextDouble() * .16);
        }

        @Override
        public void tick() {
            super.tick();
            float t = (float) age / lifetime;
            alpha = 1.25f * t * (1 - t);
            quadSize += .013f;
            oRoll = roll;
            roll += .035f;
        }
    }

    private static final class Mist extends Spray {
        private final TextureAtlasSprite flecks;

        Mist(ClientLevel level, double x, double z, TextureAtlasSprite sprite, TextureAtlasSprite flecks, double flow) {
            super(level, x, z, sprite);
            this.flecks = flecks;
            lifetime = 42 + random.nextInt(29);
            quadSize = .52f + random.nextFloat() * .61f;
            alpha = 0;
            friction = .98f;
            // Rolling low spray under isolated, much taller impact plumes.
            double lift = .05 + random.nextDouble() * (.14 + flow * flow * .63);
            setParticleSpeed((random.nextDouble() - .32) * .24, lift, .06 + random.nextDouble() * .28);
        }

        @Override
        public void tick() {
            super.tick();
            float t = (float) age / lifetime;
            // Vanilla discards alpha below 0.1. Keep the soft middle of the billow visible.
            alpha = Math.min(1, age * .22f) * .34f * (1 - t * t);
            quadSize += .023f;
            oRoll = roll;
            roll += .014f;
        }

        @Override
        protected void extractRotatedQuad(QuadParticleRenderState state, Quaternionf rotation,
                                          float x, float y, float z, float partialTick) {
            float distance = Mth.sqrt(x * x + y * y + z * z);
            if (distance < 3) return;
            float opacity = alpha * Math.min(1, (distance - 3) / 6);
            if (opacity < .1f) return;
            // Only droplets close to the primary bow around the antisolar direction catch colour.
            var sky = Minecraft.getInstance().gameRenderer.getGameRenderState().levelRenderState.skyRenderState;
            float sunHeight = Mth.cos(sky.sunAngle);
            float alignment = (Mth.sin(sky.sunAngle) * x - sunHeight * y) / distance;
            int color = ARGB.colorFromFloat(opacity, rCol, gCol, bCol);
            if (sunHeight > .08f && sunHeight < .69f && alignment > .68f && alignment < .81f) {
                float band = (alignment - .68f) / .13f;
                float weight = Mth.sin(band * Mth.PI) * sky.rainBrightness;
                int tint = Mth.hsvToRgb(.75f * band, .8f, 1);
                color = ARGB.srgbLerp(weight, color, ARGB.color(opacity, tint));
            }
            int light = getLightCoords(partialTick);
            float size = quadSize * Math.min(1, distance / 18);
            state.add(getLayer(), x, y, z, rotation.x, rotation.y, rotation.z, rotation.w, size,
                    getU0(), getU1(), getV0(), getV1(), color, light);
            // Ragged spray drifts off the billow without a second simulation or light lookup.
            state.add(getLayer(), x + .55f * size * Mth.sin(roll), y + .57f * size, z + .23f,
                    rotation.x, rotation.y, rotation.z, rotation.w, size * .58f,
                    flecks.getU0(), flecks.getU1(), flecks.getV0(), flecks.getV1(), color, light);
        }
    }

    private static final class Foam extends Spray {
        Foam(ClientLevel level, double x, double z, TextureAtlasSprite sprite, double flow) {
            super(level, x, z, sprite);
            lifetime = 24 + random.nextInt(18);
            quadSize = .42f + random.nextFloat() * .51f;
            alpha = .8f;
            setParticleSpeed((random.nextDouble() - .5) * .29, .09 + random.nextDouble() * .28, .16 + .38 * flow);
        }

        @Override
        public void tick() {
            super.tick();
            float t = (float) age / lifetime;
            // Damped bobbing as each crest rolls away from the plunge.
            yd = yd * .78 + (POOL + 1.12 - y) * .16;
            alpha = .86f * (1 - t * t);
            oRoll = roll;
            roll += .055f;
        }

        @Override
        protected void extractRotatedQuad(QuadParticleRenderState state, Quaternionf rotation,
                                          float x, float y, float z, float partialTick) {
            if (age > 7) rotation.rotationX(-Mth.HALF_PI).rotateZ(Mth.lerp(partialTick, oRoll, roll));
            super.extractRotatedQuad(state, rotation, x, y, z, partialTick);
        }
    }

    private static final class Droplet extends Spray {
        Droplet(ClientLevel level, double x, double z, TextureAtlasSprite sprite) {
            super(level, x, z, sprite);
            quadSize = .12f + random.nextFloat() * .22f;
            lifetime = 40;
            gravity = 1.1f;
            setParticleSpeed((random.nextDouble() - .5) * .46, .24 + random.nextDouble() * .65, .06 + random.nextDouble() * .36);
        }

        @Override
        public void tick() {
            super.tick();
            if (onGround || y < POOL + .9) remove();
        }
    }
}
