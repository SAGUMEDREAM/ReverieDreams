package cc.thonly.reverie_dreams.world.gensokyo.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;

    public record FarmlandPlan(int version, IntPair size, IntPair origin, String terrainSha256,
                        int seaLevel, List<Run> runs, List<Building> buildings) {
        public static final Codec<FarmlandPlan> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.intRange(2, 2).fieldOf("version").forGetter(FarmlandPlan::version),
                IntPair.CODEC.fieldOf("size").forGetter(FarmlandPlan::size),
                IntPair.CODEC.fieldOf("origin").forGetter(FarmlandPlan::origin),
                Codec.STRING.fieldOf("terrain_sha256").forGetter(FarmlandPlan::terrainSha256),
                Codec.INT.fieldOf("sea_level").forGetter(FarmlandPlan::seaLevel),
                Run.CODEC.listOf().fieldOf("runs").forGetter(FarmlandPlan::runs),
                Building.CODEC.listOf().fieldOf("buildings").forGetter(FarmlandPlan::buildings)
        ).apply(instance, FarmlandPlan::new));

    public record IntPair(int first, int second) {
        public static final Codec<IntPair> CODEC = Codec.INT.listOf(2, 2)
                .xmap(values -> new IntPair(values.get(0), values.get(1)), pair -> List.of(pair.first, pair.second));
    }

    /** Kind 5 (meadow) and 6 (yard) retain the original allocation weight when converted from
     * a field. Other grass and yards carry parcel zero. Only kind 1 is cultivable. */
    public record Run(int start, int length, int kind, int parcel, int y) {
        public static final Codec<Run> CODEC = Codec.INT.listOf(5, 5)
                .xmap(values -> new Run(values.get(0), values.get(1), values.get(2), values.get(3), values.get(4)),
                        run -> List.of(run.start, run.length, run.kind, run.parcel, run.y));
    }

    public record Building(String id, String variant, int x, int y, int z, int rotation, int width, int depth) {
        public static final Codec<Building> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("id").forGetter(Building::id),
                Codec.STRING.fieldOf("variant").forGetter(Building::variant),
                Codec.INT.fieldOf("x").forGetter(Building::x),
                Codec.INT.fieldOf("y").forGetter(Building::y),
                Codec.INT.fieldOf("z").forGetter(Building::z),
                Codec.INT.fieldOf("rotation").forGetter(Building::rotation),
                Codec.INT.fieldOf("width").forGetter(Building::width),
                Codec.INT.fieldOf("depth").forGetter(Building::depth)
        ).apply(instance, Building::new));
    }
}
