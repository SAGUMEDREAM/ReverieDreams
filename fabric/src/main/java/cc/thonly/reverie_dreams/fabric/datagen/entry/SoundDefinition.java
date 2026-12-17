package cc.thonly.reverie_dreams.fabric.datagen.entry;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;
import java.util.Optional;

public record SoundDefinition(Optional<String> subtitle, Optional<Boolean> replace, List<Either<String, SoundFile>> sounds) {
    public static final Codec<SoundDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.optionalFieldOf("subtitle").forGetter(SoundDefinition::subtitle),
            Codec.BOOL.optionalFieldOf("replace").forGetter(SoundDefinition::replace),
            Codec.either(Codec.STRING, SoundFile.CODEC).listOf().fieldOf("sounds").forGetter(SoundDefinition::sounds)
    ).apply(instance, SoundDefinition::new));

    public static SoundDefinition file(String subtitle, String path) {
        return new SoundDefinition(Optional.of(subtitle), Optional.empty(), List.of(Either.left(path)));
    }

    public static SoundDefinition namedFile(String subtitle, String path) {
        return new SoundDefinition(Optional.of(subtitle), Optional.empty(), List.of(Either.right(
                new SoundFile(path, Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(),
                        Optional.empty(), Optional.empty(), Optional.empty()))));
    }

    public record SoundFile(String name, Optional<String> type, Optional<Float> volume, Optional<Float> pitch,
                            Optional<Integer> weight, Optional<Boolean> stream, Optional<Boolean> preload,
                            Optional<Integer> attenuationDistance) {
        private static final Codec<SoundFile> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("name").forGetter(SoundFile::name),
                Codec.STRING.optionalFieldOf("type").forGetter(SoundFile::type),
                Codec.FLOAT.optionalFieldOf("volume").forGetter(SoundFile::volume),
                Codec.FLOAT.optionalFieldOf("pitch").forGetter(SoundFile::pitch),
                Codec.INT.optionalFieldOf("weight").forGetter(SoundFile::weight),
                Codec.BOOL.optionalFieldOf("stream").forGetter(SoundFile::stream),
                Codec.BOOL.optionalFieldOf("preload").forGetter(SoundFile::preload),
                Codec.INT.optionalFieldOf("attenuation_distance").forGetter(SoundFile::attenuationDistance)
        ).apply(instance, SoundFile::new));
    }
}
