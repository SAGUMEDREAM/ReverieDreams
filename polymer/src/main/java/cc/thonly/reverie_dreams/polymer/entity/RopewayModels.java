package cc.thonly.reverie_dreams.polymer.entity;

import cc.thonly.reverie_dreams.ReverieDreams;
import com.google.gson.JsonParser;
import com.mojang.math.Quadrant;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import eu.pb4.polymer.resourcepack.api.AssetPaths;
import eu.pb4.polymer.resourcepack.api.ResourcePackBuilder;
import eu.pb4.polymer.resourcepack.extras.api.format.item.ItemAsset;
import eu.pb4.polymer.resourcepack.extras.api.format.item.model.BasicItemModel;
import eu.pb4.polymer.resourcepack.extras.api.format.item.tint.ConstantTintSource;
import eu.pb4.polymer.resourcepack.extras.api.format.item.tint.ItemTintSource;
import eu.pb4.polymer.resourcepack.extras.api.format.model.ModelAsset;
import eu.pb4.polymer.resourcepack.extras.api.format.model.ModelElement;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Compile the native cabin artwork directly into the required Polymer pack, without client classes. */
public final class RopewayModels {
    private static final String SOURCE = "/assets/reverie_dreams/vehicle_models/ropeway_cabin.geo.json";
    static final float SCALE = 4;
    private static final Identifier SNOW = Identifier.withDefaultNamespace("block/snow");
    private static final Identifier MAPLE = ReverieDreams.id("block/hauchiwa_maple_planks");
    private static final Identifier WOOL = Identifier.withDefaultNamespace("block/white_wool");

    private RopewayModels() {}

    // Only the source format used by this vehicle is supported. Bedrock pivots are absolute pixels.
    private record Cube(Vec3 origin, Vec3 size, Vec3 pivot, Vec3 rotation, List<Float> uv) {
        static final Codec<Cube> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Vec3.CODEC.fieldOf("origin").forGetter(Cube::origin),
                Vec3.CODEC.fieldOf("size").forGetter(Cube::size),
                Vec3.CODEC.optionalFieldOf("pivot", Vec3.ZERO).forGetter(Cube::pivot),
                Vec3.CODEC.optionalFieldOf("rotation", Vec3.ZERO).forGetter(Cube::rotation),
                Codec.list(Codec.FLOAT, 2, 2).fieldOf("uv").forGetter(Cube::uv)
        ).apply(instance, Cube::new));
    }

    private record Bone(String name, Vec3 pivot, List<Cube> cubes) {
        static final Codec<Bone> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("name").forGetter(Bone::name),
                Vec3.CODEC.fieldOf("pivot").forGetter(Bone::pivot),
                Cube.CODEC.listOf().fieldOf("cubes").forGetter(Bone::cubes)
        ).apply(instance, Bone::new));
    }

    private static List<Bone> bones() {
        var stream = Objects.requireNonNull(RopewayModels.class.getResourceAsStream(SOURCE), SOURCE);
        try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            var definition = Bone.CODEC.listOf().fieldOf("bones").codec();
            return Codec.list(definition, 1, 1).fieldOf("minecraft:geometry").codec()
                    .parse(JsonOps.INSTANCE, JsonParser.parseReader(reader)).getOrThrow().getFirst();
        } catch (IOException failure) {
            throw new UncheckedIOException("Unable to read " + SOURCE, failure);
        }
    }

    static Identifier id(String part) { return ReverieDreams.id("ropeway/" + part); }

    static ItemStack item(String part) {
        var stack = Items.PAPER.getDefaultInstance();
        stack.set(DataComponents.ITEM_MODEL, id(part));
        return stack;
    }

    static ItemDisplayElement display(String part) {
        var result = new ItemDisplayElement(item(part));
        result.setItemDisplayContext(ItemDisplayContext.NONE);
        return result;
    }

    public record Part(ModelAsset model, ItemAsset item) {}

    public static void export(ResourcePackBuilder builder) {
        parts().forEach((id, part) -> {
            if (!builder.addData(AssetPaths.model(id) + ".json", part.model)
                    || !builder.addData(AssetPaths.itemAsset(id), part.item))
                throw new IllegalStateException("Failed to add ropeway model " + id);
        });
    }

    public static Map<Identifier, Part> parts() {
        var bones = bones();
        Map<Identifier, Part> parts = new LinkedHashMap<>();
        for (String name : List.of("body_red", "body_teal", "door_red", "door_teal", "step", "trolley")) {
            String group = name.split("_", 2)[0];
            var model = ModelAsset.builder().texture("particle", group.equals("body") || group.equals("door") ? MAPLE : SNOW);
            var tints = new ArrayList<ItemTintSource>();
            for (var bone : bones) {
                if (!bone.name.startsWith(group + "_")) continue;
                String material = bone.name.substring(group.length() + 1);
                model.texture(material, switch (material) {
                    case "timber", "walnut" -> MAPLE;
                    case "indigo" -> WOOL;
                    default -> SNOW;
                });
                int tint = tints.size();
                tints.add(new ConstantTintSource(color(material, name.endsWith("_teal"))));
                for (var cube : bone.cubes) model.element(element(bone, cube, material, tint));
            }
            if (tints.isEmpty()) throw new IllegalArgumentException("Missing " + name + " in " + SOURCE);
            parts.put(id(name), new Part(model.build(), new ItemAsset(new BasicItemModel(id(name), tints))));
        }
        for (String name : List.of("wire", "guide", "saddle")) parts.put(id(name), hardware(name));
        return parts;
    }

    private static int color(String material, boolean teal) {
        return switch (material) {
            case "lacquer" -> teal ? 0x339e9a : 0xda5043;
            case "timber" -> 0xffffff;
            case "walnut" -> 0xab9087;
            case "ivory" -> 0xfff3d3;
            case "steel" -> 0x354458;
            case "metal" -> 0x72899b;
            case "brass" -> 0xffcd69;
            case "indigo" -> 0x405fa5;
            default -> throw new IllegalArgumentException("Unknown ropeway material " + material);
        };
    }

    private static Vec3 pixel(Vec3 point) {
        return point.multiply(-1, 1, 1).scale(1 / SCALE).add(8, 8, 8);
    }

    private static ModelElement element(Bone bone, Cube cube, String material, int tint) {
        var min = cube.origin.subtract(bone.pivot);
        var max = min.add(cube.size);
        var builder = ModelElement.builder(pixel(new Vec3(max.x, min.y, min.z)), pixel(new Vec3(min.x, max.y, max.z)));
        if (!cube.rotation.equals(Vec3.ZERO)) {
            builder.rotation(pixel(cube.pivot.subtract(bone.pivot)).toVector3f(),
                    cube.rotation.multiply(-1, -1, 1).toVector3f());
        }
        // Unlike standalone entity textures, block-atlas sprites cannot repeat outside 0..16.
        for (var face : Direction.values()) {
            double width = face.getAxis() == Direction.Axis.X ? cube.size.z : cube.size.x;
            double height = face.getAxis() == Direction.Axis.Y ? cube.size.z : cube.size.y;
            float w = (float) Math.min(width, 16), h = (float) Math.min(height, 16);
            float u = Math.min(cube.uv.get(0), 16 - w), v = Math.min(cube.uv.get(1), 16 - h);
            builder.face(face, u, v, u + w, v + h, "#" + material, null, Quadrant.R0, tint);
        }
        return builder.build();
    }

    /** Twin rails and the outside hanger follow the dimensions of the native cable cross sections. */
    private static Part hardware(String name) {
        var model = ModelAsset.builder().texture("metal", SNOW).texture("particle", SNOW);
        for (int side : new int[]{-1, 1}) {
            if (name.equals("saddle")) {
                beam(model, side * 1.44, .65, .09, .9, .14, 1);
                beam(model, side * 1.44, 1.38, .20, .18, .28, 2);
                beam(model, side * 1.28, -.23, .25, .07, .07, 2);
                beam(model, side, -.215, .10, .15, .15, 3);
            } else if (name.equals("guide")) {
                beam(model, side, 0, .125, .073, 1, 1);
                beam(model, side, -.1, .085, .027, 1, 2);
            } else beam(model, side, 0, .073, .073, 1, 0);
        }
        var item = new BasicItemModel(id(name), List.of(new ConstantTintSource(0x394654),
                new ConstantTintSource(0x657585), new ConstantTintSource(0xcf9d50), new ConstantTintSource(0x263541)));
        return new Part(model.build(), new ItemAsset(item));
    }

    private static void beam(ModelAsset.Builder model, double x, double y, double w, double h, double d, int tint) {
        var center = new Vec3(8 + x * 8, 8 + y * 8, 8);
        var half = new Vec3(w, h, d).scale(8);
        var element = ModelElement.builder(center.subtract(half), center.add(half));
        for (var face : Direction.values()) element.face(face, 0, 0, 16, 16, "#metal", null, Quadrant.R0, tint);
        model.element(element.build());
    }
}
