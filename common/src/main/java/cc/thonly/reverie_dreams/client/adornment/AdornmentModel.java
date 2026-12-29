package cc.thonly.reverie_dreams.client.adornment;

import cc.thonly.reverie_dreams.registry.content.item.Adornment;
import com.geckolib.loading.definition.geometry.Geometry;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.HashMap;

import static net.minecraft.util.Mth.DEG_TO_RAD;
import static net.minecraft.util.Mth.sin;

final class AdornmentModel extends Model<AdornmentMotion.Frame> {
    private final Adornment piece;
    private final ModelPart tie;
    private final Tail[] tails;

    private record Tail(ModelPart base, ModelPart tip, ModelPart end) {}

    private AdornmentModel(ModelPart root, Adornment piece) {
        super(root, RenderTypes::entityCutout);
        this.piece = piece;
        if (piece.slot == Adornment.Slot.HORNS) {
            var horns = root.getChild("horns");
            tie = horns.hasChild("tie") ? horns.getChild("tie") : null;
            tails = new Tail[0];
        } else {
            tie = null;
            tails = new Tail[switch (piece) { case CAT -> 2; case NINE -> 9; default -> 1; }];
            for (int i = 0; i < tails.length; i++) {
                var base = root.getChild("tail_" + i);
                var tip = base.getChild("tip_" + i);
                tails[i] = new Tail(base, tip, tip.hasChild("end_" + i) ? tip.getChild("end_" + i) : null);
            }
        }
    }

    private record Joint(PartDefinition part, Vec3 pivot) {}

    static AdornmentModel load(ResourceManager resources, Adornment piece) {
        var path = piece.item.getId().withPath(id -> "adornment_models/" + id + ".geo.json");
        try (var reader = resources.openAsReader(path)) {
            var geometry = Geometry.GSON.fromJson(reader, Geometry.class).definitions()[0];
            var mesh = new MeshDefinition();
            var joints = new HashMap<String, Joint>();
            var origin = new Joint(mesh.getRoot(), new Vec3(0, 24, 0));
            for (var bone : geometry.bones()) {
                var parent = bone.parent() == null ? origin : joints.get(bone.parent());
                if (parent == null || joints.containsKey(bone.name()))
                    throw new IllegalArgumentException("Invalid joint order or duplicate " + bone.name() + " in " + path);
                var offset = bone.pivot().subtract(parent.pivot());
                var part = parent.part().addOrReplaceChild(bone.name(), CubeListBuilder.create(),
                        PartPose.offset((float) offset.x, -(float) offset.y, (float) offset.z));
                WearableGeometry.addCubes(part, bone);
                joints.put(bone.name(), new Joint(part, bone.pivot()));
            }
            var desc = geometry.description();
            return new AdornmentModel(mesh.getRoot().bake(desc.textureWidth(), desc.textureHeight()), piece);
        } catch (IOException ex) {
            throw new UncheckedIOException("Cannot load " + path, ex);
        }
    }

    @Override
    public void setupAnim(AdornmentMotion.Frame f) {
        float step = f.speed() * sin(f.stride() * .66f);
        if (tie != null) {
            tie.zRot = (3 * sin(f.age() * .14f) + 8 * step + 19 * f.turn()) * DEG_TO_RAD;
            tie.xRot = (5 * step - 11 * f.air()) * DEG_TO_RAD;
        }
        for (int i = 0; i < tails.length; ++i) pose(tails[i], i, f, step);
    }

    // Tail axes are authored along +Z. Always set every animated channel, even between players.
    private void pose(Tail tail, int index, AdornmentMotion.Frame f, float step) {
        float t = f.age();
        float wave = sin(t * .105f + index * 1.4f);
        float food = sin(f.treat() * Mth.PI);
        float doubleBeat = food * sin(f.treat() * 4 * Mth.PI);
        float bounce = sin(f.landing() * 2 * Mth.PI) * (1 - f.landing());
        float sweep = 5 * wave + 8 * step - 12 * f.turn();
        float pitch = -14, curl = 18, roll = 0, end = 0;
        float flick = 6 * sin(t * .12f - 1.2f + index) - 9 * f.turn();
        switch (piece) {
            case WOLF -> {
                pitch = 16 - 26 * f.speed() + 12 * food;
                curl = 38 - 14 * f.speed();
                sweep += 10 + 22 * doubleBeat;
                flick += 7 * doubleBeat;
            }
            case FOX -> {
                pitch = -17 + 10 * f.speed() + 13 * food;
                curl = 32 + 10 * wave + 19 * food;
                sweep += 19 * (1 - f.speed()) + 14 * food * f.hand();
                flick += 15 * (1 - f.speed()) - 7 * f.turn();
            }
            case CAT -> {
                int sign = index == 0 ? -1 : 1;
                float perk = sin(Mth.clamp((f.treat() - index * .16f) / .84f, 0, 1) * Mth.PI);
                pitch = 4 + 10 * sign + 23 * perk;
                sweep = sign * (29 + 10 * f.air() - 9 * perk) + sweep * .5f;
                curl = 48 + 9 * wave + 10 * perk;
                flick = -sign * (14 + 18 * food) + 11 * sin(t * .19f + index * Mth.PI);
                end = 22 + 8 * wave;
            }
            case TANUKI -> {
                pitch = -29 + 15 * food + 10 * f.speed();
                curl = 15 + 5 * wave + 9 * food;
                sweep = sweep * .48f + 12 + 15 * f.crouch();
                flick *= .35f;
            }
            case RABBIT -> {
                pitch = 2 + 14 * doubleBeat + 17 * bounce;
                curl = 3 + 6 * wave;
                sweep *= .32f;
                flick *= .25f;
            }
            case HORSE -> {
                pitch = -38 + 29 * f.speed();
                curl = -22 + 16 * f.speed() + 6 * wave;
                end = 11 + 8 * sin(t * .1f - 2) + 12 * f.speed();
                flick += 14 * step - 6 * f.turn();
            }
            case DRAGON -> {
                pitch = -23 + 12 * f.speed();
                curl = 8 + 5 * wave;
                end = 28 + 8 * sin(t * .12f);
                sweep += 13 * sin(t * .17f);
                flick += 16 * sin(t * .17f - 1.2f);
            }
            case NINE -> {
                // Rotate the nine spokes around the depth axis. A second arc keeps the tips clear of wings.
                float lane = index - 4;
                float pack = Math.max(f.folded(), Math.max(f.speed() * .76f, f.crouch()));
                float layer = Math.abs(lane) % 3;
                pitch = 61 - layer * 8 - pack * 29 + 3 * wave + food * 5;
                roll = lane * (24 + 3 * pack) + 1.7f * wave;
                sweep = sweep * .25f + lane * 3.2f * pack;
                curl = 9 + 4 * sin(t * .09f - index * .7f);
                flick *= .27f;
            }
            default -> throw new IllegalStateException("No tail motion for " + piece);
        }
        pitch += 2 * wave + 9 * f.air() - 6 * bounce - (piece == Adornment.HORSE ? 0 : 10) * f.folded();
        // Counteract the crouching body's tilt before lowering the tail. Long locks must clear the floor.
        pitch += (piece == Adornment.HORSE ? 41 : 18) * f.crouch();
        pitch = Mth.lerp(f.riding(), pitch, 14);
        curl *= 1 - .7f * f.riding();
        float water = f.swim();
        pitch = Mth.lerp(water, pitch, -54);
        curl = Mth.lerp(water, curl, -12);
        sweep = Mth.lerp(water, sweep, 13 * sin(t * .24f) + (index - (tails.length - 1) * .5f) * 5);
        flick = Mth.lerp(water, flick, 18 * sin(t * .24f - 1.3f));
        tail.base.setRotation(pitch * DEG_TO_RAD, sweep * DEG_TO_RAD, roll * DEG_TO_RAD);
        tail.tip.setRotation(curl * DEG_TO_RAD, flick * DEG_TO_RAD, 0);
        if (tail.end != null) {
            tail.end.xRot = Mth.lerp(water, end, -9) * DEG_TO_RAD;
            tail.end.yRot = (flick * .45f + water * 20 * sin(t * .24f - 2.7f)) * DEG_TO_RAD;
        }
    }
}
