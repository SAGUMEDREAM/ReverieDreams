package cc.thonly.reverie_dreams.client;

import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

import java.lang.ref.WeakReference;

/** A broad, low rush in the gorge and a directional stream close to the falling water. */
final class WaterfallAmbience {
    private static final int RANGE = 136;
    private static Loop rush;
    private static Loop stream;

    private WaterfallAmbience() {}

    static void tick(Minecraft client) {
        ClientLevel level = client.level;
        var camera = client.getCameraEntity();
        if (level == null || camera == null || camera.isRemoved() || camera.level() != level
                || !GensokyoWorlds.isGensokyo(level) || camera.isUnderWater()
                || client.options.getFinalSoundSourceVolume(SoundSource.AMBIENT) <= 0) {
            reset(client);
            return;
        }
        if ((rush != null && rush.world.get() != level) || (stream != null && stream.world.get() != level)) {
            reset(client);
        }
        if (client.isPaused()) return;

        double x = Mth.clamp(camera.getX(), WaterfallSpray.WEST, WaterfallSpray.EAST);
        double y = Mth.clamp(camera.getEyeY(), WaterfallSpray.POOL + 1, WaterfallSpray.CREST);
        double z = WaterfallSpray.edge((int) x);
        double dx = camera.getX() - x, dy = camera.getEyeY() - y, dz = camera.getZ() - z;
        double distanceSquared = dx * dx + dy * dy + dz * dz;
        if (distanceSquared >= RANGE * RANGE) {
            reset(client);
            return;
        }
        double distance = Math.sqrt(distanceSquared);
        // The impact at the pool is louder than the lip above the falls.
        float strength = 1 - .38f * (float) (y - WaterfallSpray.POOL) / (WaterfallSpray.CREST - WaterfallSpray.POOL);
        rush = mix(client, rush, true, x, y, z, .48f * strength * falloff(distance, RANGE));
        stream = mix(client, stream, false, x, y, z, .85f * falloff(distance, 48));
    }

    private static float falloff(double distance, double range) {
        float gain = (float) Math.max(0, 1 - distance / range);
        return gain * gain * (3 - 2 * gain);
    }

    private static Loop mix(Minecraft client, Loop loop, boolean low, double x, double y, double z, float volume) {
        if (volume < .001f) {
            if (loop != null) loop.finish(client.getSoundManager());
            return null;
        }
        SoundManager manager = client.getSoundManager();
        if (loop == null || loop.isStopped() || !manager.isActive(loop)) {
            // Limit retries after a resource reload or if all audio channels are busy.
            if (client.level.getGameTime() % 10 != 0) return null;
            loop = new Loop(client.level, low);
            loop.update(x, y, z, volume);
            if (manager.play(loop) == SoundEngine.PlayResult.NOT_STARTED) return null;
        } else {
            loop.update(x, y, z, volume);
        }
        return loop;
    }

    private static void reset(Minecraft client) {
        if (rush != null) rush.finish(client.getSoundManager());
        if (stream != null) stream.finish(client.getSoundManager());
        rush = stream = null;
    }

    private static final class Loop extends AbstractTickableSoundInstance {
        private final WeakReference<ClientLevel> world;
        private final boolean low;
        private float target;

        private Loop(ClientLevel level, boolean low) {
            super(SoundEvents.WATER_AMBIENT, SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
            this.world = new WeakReference<>(level);
            this.low = low;
            attenuation = SoundInstance.Attenuation.NONE;
            looping = true;
            pitch = low ? .57f : .91f;
            volume = .001f;
        }

        @Override
        public WeighedSoundEvents resolve(SoundManager manager) {
            WeighedSoundEvents water = super.resolve(manager);
            if (low && water != null) {
                // Borrow only the continuous wind sample. The event and subtitle remain running water.
                WeighedSoundEvents wind = manager.getSoundEvent(SoundEvents.ELYTRA_FLYING.location());
                if (wind != null) sound = wind.getSound(random);
            }
            return water;
        }

        private void update(double x, double y, double z, float volume) {
            this.x = x;
            this.y = y;
            this.z = z;
            target = volume;
        }

        @Override
        public void tick() {
            ClientLevel current = Minecraft.getInstance().level;
            if (current == null || current != world.get()) {
                stop();
                return;
            }
            volume += (target - volume) * .15f;
        }

        private void finish(SoundManager manager) {
            stop();
            manager.stop(this);
        }
    }
}
