package cc.thonly.reverie_dreams.world.region;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Optional;

public record SpawnRegionConfig(List<Definition> regions, int defaultRevision, int gensokyoSeaLevel) {
    public static final int CURRENT_REVISION = 2;
    private static final int LEGACY_SEA_LEVEL = 1024;
    public static final Codec<SpawnRegionConfig> CODEC = RecordCodecBuilder.<SpawnRegionConfig>create(instance -> instance.group(
            Definition.CODEC.listOf().fieldOf("regions").forGetter(SpawnRegionConfig::regions),
            Codec.INT.optionalFieldOf("default_revision", 0).forGetter(SpawnRegionConfig::defaultRevision),
            Codec.INT.optionalFieldOf("gensokyo_sea_level", LEGACY_SEA_LEVEL).forGetter(SpawnRegionConfig::gensokyoSeaLevel)
    ).apply(instance, SpawnRegionConfig::new)).validate(config -> {
        Set<String> ids = new HashSet<>();
        for (Definition region : config.regions) {
            if (!ids.add(region.id())) {
                return DataResult.error(() -> "Duplicate region id: " + region.id());
            }
        }
        return DataResult.success(config);
    });

    public SpawnRegionConfig {
        regions = List.copyOf(regions);
    }

    public List<NaturalSpawnRegions.Region> compile() {
        return regions.stream().map(Definition::compile).toList();
    }

    public record Vertex(double x, double z) {
        private static final Codec<Vertex> CODEC = Codec.DOUBLE.listOf(2, 2)
                .xmap(values -> new Vertex(values.get(0), values.get(1)), vertex -> List.of(vertex.x, vertex.z));
    }

    public record Definition(String id, Identifier dimension, List<Vertex> vertices, double buffer,
                             boolean vanillaMonstersOnly, int minY, int maxY, Optional<SpawnVolume> interior) {
        public Definition(String id, Identifier dimension, List<Vertex> vertices, double buffer,
                          boolean vanillaMonstersOnly, int minY, int maxY) {
            this(id, dimension, vertices, buffer, vanillaMonstersOnly, minY, maxY, Optional.empty());
        }

        public static final Codec<Definition> CODEC = RecordCodecBuilder.<Definition>create(instance -> instance.group(
                Codec.STRING.fieldOf("id").forGetter(Definition::id),
                Identifier.CODEC.fieldOf("dimension").forGetter(Definition::dimension),
                Vertex.CODEC.listOf().fieldOf("vertices").forGetter(Definition::vertices),
                Codec.DOUBLE.optionalFieldOf("buffer", 0.0).forGetter(Definition::buffer),
                Codec.BOOL.optionalFieldOf("vanilla_monsters_only", false).forGetter(Definition::vanillaMonstersOnly),
                Codec.INT.optionalFieldOf("min_y", Integer.MIN_VALUE).forGetter(Definition::minY),
                Codec.INT.optionalFieldOf("max_y", Integer.MAX_VALUE).forGetter(Definition::maxY),
                SpawnVolume.CODEC.optionalFieldOf("interior").forGetter(Definition::interior)
        ).apply(instance, Definition::new)).validate(region -> region.minY <= region.maxY
                ? DataResult.success(region)
                : DataResult.error(() -> "Inverted region height range: " + region.id));

        public Definition {
            vertices = List.copyOf(vertices);
        }

        NaturalSpawnRegions.Region compile() {
            double[] xs = new double[vertices.size()];
            double[] zs = new double[vertices.size()];
            for (int i = 0; i < vertices.size(); i++) {
                xs[i] = vertices.get(i).x();
                zs[i] = vertices.get(i).z();
            }
            return new NaturalSpawnRegions.Region(id, dimension, new Polygon2D(xs, zs, buffer), vanillaMonstersOnly, minY, maxY, interior);
        }
    }
}
