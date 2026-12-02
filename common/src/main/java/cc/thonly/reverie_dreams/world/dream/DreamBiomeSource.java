package cc.thonly.reverie_dreams.world.dream;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import java.util.stream.Stream;

public final class DreamBiomeSource extends BiomeSource {
    public static final MapCodec<DreamBiomeSource> CODEC=RecordCodecBuilder.mapCodec(i->i.group(
            Biome.CODEC.fieldOf("dream").forGetter(s->s.dream),
            Biome.CODEC.fieldOf("nightmare").forGetter(s->s.nightmare)
    ).apply(i,DreamBiomeSource::new));
    private final Holder<Biome> dream,nightmare;
    private volatile long seed;
    public DreamBiomeSource(Holder<Biome> dream,Holder<Biome> nightmare){this.dream=dream;this.nightmare=nightmare;}
    public void bindSeed(long seed){this.seed=seed;}
    @Override protected MapCodec<? extends BiomeSource> codec(){return CODEC;}
    @Override protected Stream<Holder<Biome>> collectPossibleBiomes(){return Stream.of(dream,nightmare);}
    @Override public Holder<Biome> getNoiseBiome(int x,int y,int z,Climate.Sampler sampler){return DreamNightmareRegions.at(seed,x*4,z*4)?nightmare:dream;}
}
