package cc.thonly.reverie_dreams.fabric.datagen.model;

import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;

import java.io.StringReader;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Minecraft 26.1 cuboid encoding boundary for geometry derived from runtime shapes. */
public record GeometryModel(Optional<Identifier> parent, Map<String, Identifier> textures,
                            List<Element> elements, boolean ambientOcclusion) {
    public static final Identifier BLOCK_PARENT = Identifier.withDefaultNamespace("block/block");
    public static final Codec<GeometryModel> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Identifier.CODEC.optionalFieldOf("parent").forGetter(GeometryModel::parent),
            Codec.unboundedMap(Codec.STRING, Identifier.CODEC).fieldOf("textures").forGetter(GeometryModel::textures),
            Element.CODEC.listOf().fieldOf("elements").forGetter(GeometryModel::elements),
            Codec.BOOL.optionalFieldOf("ambientocclusion", true).forGetter(GeometryModel::ambientOcclusion)
    ).apply(instance, GeometryModel::new));

    public GeometryModel(Identifier parent, Map<String, Identifier> textures, List<Element> elements) {
        this(Optional.of(parent), textures, elements, true);
    }

    public JsonElement toJson() {
        JsonElement model = CODEC.encodeStart(JsonOps.INSTANCE, this).getOrThrow();
        CuboidModel.fromStream(new StringReader(model.toString()));
        return model;
    }

    public static List<Double> coordinates(double... values) {
        return Arrays.stream(values).boxed().toList();
    }

    public record Element(List<Double> from, List<Double> to, Map<Direction, Face> faces,
                          Optional<Rotation> rotation, boolean shade) {
        private static final Codec<List<Double>> POSITION = Codec.DOUBLE.listOf(3, 3);
        public static final Codec<Element> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                POSITION.fieldOf("from").forGetter(Element::from),
                POSITION.fieldOf("to").forGetter(Element::to),
                Codec.unboundedMap(Direction.CODEC, Face.CODEC).fieldOf("faces").forGetter(Element::faces),
                Rotation.CODEC.optionalFieldOf("rotation").forGetter(Element::rotation),
                Codec.BOOL.optionalFieldOf("shade", true).forGetter(Element::shade)
        ).apply(instance, Element::new));

        public Element(List<Double> from, List<Double> to, Map<Direction, Face> faces) {
            this(from, to, faces, Optional.empty(), true);
        }
    }

    public record Rotation(List<Double> origin, Direction.Axis axis, double angle, boolean rescale) {
        public static final Codec<Rotation> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.DOUBLE.listOf(3, 3).fieldOf("origin").forGetter(Rotation::origin),
                Direction.Axis.CODEC.fieldOf("axis").forGetter(Rotation::axis),
                Codec.DOUBLE.fieldOf("angle").forGetter(Rotation::angle),
                Codec.BOOL.optionalFieldOf("rescale", false).forGetter(Rotation::rescale)
        ).apply(instance, Rotation::new));
    }

    public record Face(String texture, Optional<List<Double>> uv, int rotation, Optional<Direction> cullFace) {
        public static final Codec<Face> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("texture").forGetter(Face::texture),
                Codec.DOUBLE.listOf(4, 4).optionalFieldOf("uv").forGetter(Face::uv),
                Codec.INT.optionalFieldOf("rotation", 0).forGetter(Face::rotation),
                Direction.CODEC.optionalFieldOf("cullface").forGetter(Face::cullFace)
        ).apply(instance, Face::new));

        public Face(String texture, List<Double> uv, int rotation) {
            this(texture, Optional.of(uv), rotation, Optional.empty());
        }

        public Face culled(Direction direction) {
            return new Face(texture, uv, rotation, Optional.of(direction));
        }

        public Face withoutCull() {
            return new Face(texture, uv, rotation, Optional.empty());
        }
    }
}
