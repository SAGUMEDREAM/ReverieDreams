package cc.thonly.reverie_dreams.client.audio;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.world.gensokyo.npc.DuelSound;
import com.mojang.blaze3d.audio.SoundBuffer;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.valueproviders.ConstantFloat;
import org.jetbrains.annotations.Nullable;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/** Local playback only. Resource reload reads a fixed list of short PCM files, never server-supplied paths. */
public final class DuelAudio {
    private static final String CONFIG = "reverie_dreams.th15Sounds";
    private static final int LIMIT = 512 * 1024;
    private static volatile Map<Identifier, Clip> clips = Map.of();

    private DuelAudio() {}

    public record Clip(ByteBuffer samples, AudioFormat format) {
        public SoundBuffer buffer() {
            return new SoundBuffer(samples.duplicate(), format);
        }
    }

    @Nullable
    public static Clip clip(Identifier path) {
        return clips.get(path);
    }

    @Nullable
    private static Path directory() {
        String override = System.getProperty(CONFIG);
        if (override != null && override.isBlank()) return null;
        try {
            if (override != null) return Path.of(override);
            if (File.separatorChar != '\\') return null;
            Path root = Path.of("E:/Game/THProject");
            if (!Files.isDirectory(root)) return null;
            try (var dirs = Files.list(root)) {
                return dirs.filter(p -> p.getFileName().toString().startsWith("[th15]"))
                        .sorted().map(p -> p.resolve("data")).filter(Files::isDirectory).findFirst().orElse(null);
            }
        } catch (IOException | InvalidPathException | SecurityException | UncheckedIOException ex) {
            ReverieDreams.LOGGER.warn("Cannot locate local duel sounds: {}", ex.getMessage());
            return null;
        }
    }

    static Clip read(Path file) throws IOException, UnsupportedAudioFileException {
        if (!Files.isRegularFile(file) || Files.size(file) > LIMIT) throw new IOException("Missing or oversized WAV");
        try (var input = AudioSystem.getAudioInputStream(file.toFile())) {
            var f = input.getFormat();
            boolean pcm8 = f.getSampleSizeInBits() == 8 && f.getEncoding() == AudioFormat.Encoding.PCM_UNSIGNED;
            boolean pcm16 = f.getSampleSizeInBits() == 16 && f.getEncoding() == AudioFormat.Encoding.PCM_SIGNED;
            if (f.getChannels() != 1 || !(pcm8 || pcm16) || f.isBigEndian()
                    || f.getFrameSize() != f.getSampleSizeInBits() / 8
                    || !(f.getSampleRate() >= 8000 && f.getSampleRate() <= 96000)) {
                throw new IOException("Expected mono PCM WAV");
            }
            long frames = input.getFrameLength();
            if (frames <= 0 || frames > LIMIT / f.getFrameSize()) throw new IOException("Invalid WAV length");
            int size = (int) frames * f.getFrameSize();
            byte[] data = input.readNBytes(size);
            if (data.length != size) throw new IOException("Truncated WAV");
            return new Clip(ByteBuffer.allocateDirect(size).put(data).flip().asReadOnlyBuffer(), f);
        }
    }

    public static void reload(Map<Identifier, WeighedSoundEvents> registry) {
        Path root = directory();
        Map<Identifier, Clip> loaded = new HashMap<>();
        var one = ConstantFloat.of(1);
        for (var cue : DuelSound.values()) {
            Identifier id = cue.event.location();
            if (root != null) {
                try {
                    var clip = read(root.resolve(cue.filename));
                    var sound = new Sound(id, one, one, 1, Sound.Type.FILE, false, false, 32);
                    var event = new WeighedSoundEvents(id, null);
                    event.addSound(sound);
                    loaded.put(sound.getPath(), clip);
                    registry.put(id, event);
                    continue;
                } catch (IOException | UnsupportedAudioFileException | IllegalArgumentException | SecurityException ex) {
                    ReverieDreams.LOGGER.warn("Using fallback for {}: {}", cue.filename, ex.getMessage());
                }
            }
            var fallback = registry.get(cue.fallback);
            if (fallback != null) registry.put(id, fallback);
            else registry.remove(id);
        }
        clips = Map.copyOf(loaded);
        ReverieDreams.LOGGER.info("Local duel sounds: {} of {} loaded (override with -D{}=<WAV directory>)",
                loaded.size(), DuelSound.values().length, CONFIG);
    }
}
