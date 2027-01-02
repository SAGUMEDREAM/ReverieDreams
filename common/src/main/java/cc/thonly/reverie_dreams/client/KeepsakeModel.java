package cc.thonly.reverie_dreams.client;

import cc.thonly.reverie_dreams.client.adornment.WearableGeometry;
import cc.thonly.reverie_dreams.registry.content.item.Keepsake;
import com.geckolib.loading.definition.geometry.Geometry;
import com.google.gson.JsonParseException;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;

import static net.minecraft.util.Mth.DEG_TO_RAD;
import static net.minecraft.util.Mth.sin;

/** Authored at four texels per player pixel. Pivots are relative to the attachment, not the player's feet. */
final class KeepsakeModel extends Model<KeepsakeModel.Frame> {
    record Frame(float age, float speed, float step, float leftLeg, float rightLeg, float attack) {
        Frame shifted(float phase) {
            return new Frame(age + phase, speed, step, leftLeg, rightLeg, attack);
        }
    }

    private record Joint(PartDefinition part, Vec3 pivot) {}

    final Identifier texture;
    private final Keepsake piece;
    private final boolean companion;
    private final Map<String, ModelPart> bones;

    private KeepsakeModel(ModelPart root, Identifier id, Keepsake piece, boolean companion, Map<String, ModelPart> bones) {
        super(root, RenderTypes::entityCutout);
        this.texture = id.withPath(path -> "textures/entity/keepsake/" + path + ".png");
        this.piece = piece;
        this.companion = companion;
        this.bones = bones;
    }

    static KeepsakeModel load(ResourceManager resources, Keepsake piece, Identifier id) {
        var path = id.withPath(name -> "keepsake_models/" + name + ".geo.json");
        try (var reader = resources.openAsReader(path)) {
            var data = Geometry.GSON.fromJson(reader, Geometry.class);
            if (data == null || data.definitions().length != 1) {
                throw new IllegalArgumentException("Expected one wearable geometry in " + path);
            }
            var geometry = data.definitions()[0];
            var mesh = new MeshDefinition();
            var joints = new HashMap<String, Joint>();
            var origin = new Joint(mesh.getRoot(), Vec3.ZERO);
            for (var bone : geometry.bones()) {
                var parent = bone.parent() == null ? origin : joints.get(bone.parent());
                if (parent == null || joints.containsKey(bone.name()) || bone.pivot() == null) {
                    throw new IllegalArgumentException("Invalid joint " + bone.name() + " in " + path);
                }
                var offset = bone.pivot().subtract(parent.pivot());
                var part = parent.part().addOrReplaceChild(bone.name(), CubeListBuilder.create(),
                        PartPose.offset((float) offset.x, -(float) offset.y, (float) offset.z));
                WearableGeometry.addCubes(part, bone);
                joints.put(bone.name(), new Joint(part, bone.pivot()));
            }
            var desc = geometry.description();
            var root = mesh.getRoot().bake(desc.textureWidth(), desc.textureHeight());
            var parts = new HashMap<String, ModelPart>();
            for (var bone : geometry.bones()) {
                var parent = bone.parent() == null ? root : parts.get(bone.parent());
                parts.put(bone.name(), parent.getChild(bone.name()));
            }
            return new KeepsakeModel(root, id, piece, !id.equals(piece.item.getId()), Map.copyOf(parts));
        } catch (IOException ex) {
            throw new UncheckedIOException("Cannot load " + path, ex);
        } catch (JsonParseException ex) {
            throw new IllegalArgumentException("Invalid wearable geometry " + path, ex);
        }
    }

    // Submissions share a baked model. Assign every animated axis from this wearer's snapshot.
    @Override
    public void setupAnim(Frame f) {
        float age = f.age();
        float wave = sin(age * .12f);
        float sway = (4 * wave + 9 * f.step()) * DEG_TO_RAD;
        if (companion) {
            companionPose(age, wave, sway);
            return;
        }
        if (piece.slot == Keepsake.Slot.NECK) {
            var pendant = bones.get("charm");
            pendant.zRot = sway * .52f;
            pendant.xRot = -.11f * f.speed();
        }
        var drop = bones.get("drop");
        if (drop != null) drop.zRot = sway;
        switch (piece) {
            case SAKUYA -> bones.get("hand").zRot = age * Mth.TWO_PI / 1200;
            case NAZRIN -> bones.get("needle").zRot = .78f + .84f * sin(age * .065f) + .09f * wave;
            case WRIGGLE -> {
                float flutter = .2f + .17f * sin(age * .46f);
                bones.get("wing_left").yRot = flutter;
                bones.get("wing_right").yRot = -flutter;
            }
            case KAPPA -> bones.get("gear").zRot = age * .045f;
            case SHOU -> bones.get("wheel").zRot = age * .013f;
            case OKINA -> {
                float open = (.5f + .5f * sin(age * .046f));
                float turn = .06f + .73f * open * open;
                bones.get("leaf_left").yRot = turn;
                bones.get("leaf_right").yRot = -turn;
            }
            case TENSHI -> {
                bones.get("paper_left").zRot = sway;
                bones.get("paper_right").zRot = sway * .7f;
            }
            case RAN, DOREMY -> {
                bones.get("cord_left").zRot = sway;
                bones.get("cord_right").zRot = sway * .8f;
            }
            case IKU -> {
                float lift = .1f + .36f * f.speed() + .067f * wave;
                float ripple = .1f + .11f * sin(age * .12f - 1.2f);
                bones.get("ribbon_left").setRotation(lift, 0, sway * .6f);
                bones.get("ribbon_right").setRotation(lift, 0, sway * .48f);
                bones.get("streamer_left").setRotation(ripple, 0, sway);
                bones.get("streamer_right").setRotation(ripple, 0, sway * .8f);
            }
            case YUYUKO -> {
                float beat = .28f + .24f * sin(age * .18f);
                bones.get("petal_left").yRot = -beat;
                bones.get("petal_right").yRot = beat;
                bones.get("trail_left").setRotation(.13f + f.speed() * .3f, -beat * .6f, sway);
                bones.get("trail_right").setRotation(.13f + f.speed() * .3f, beat * .6f, sway);
            }
            case MYSTIA -> {
                // Only the advancing leg lifts the corresponding half of the apron.
                bones.get("skirt_left").xRot = Math.min(f.leftLeg(), 0) - .1f;
                bones.get("skirt_right").xRot = Math.min(f.rightLeg(), 0) - .1f;
            }
            case YOUMU -> {
                bones.get("wisp").setRotation(.14f * wave + .42f * f.attack(), 0, .24f * wave);
                bones.get("curl").zRot = .42f * sin(age * .12f - .88f);
                bones.get("spark").zRot = .52f * sin(age * .12f - 1.7f);
                bones.get("mote").zRot = .28f * sin(age * .19f);
            }
            default -> { /* Rigid pins and pendants only need the suspension motion above. */ }
        }
    }

    private void companionPose(float age, float wave, float sway) {
        if (piece == Keepsake.ALICE) {
            bones.get("head").setRotation(.09f * wave, .35f * sin(age * .07f), .09f * wave);
            bones.get("locks").xRot = -.19f - .14f * wave;
            bones.get("arm_left").setRotation(.17f * wave, 0, -.48f - sway);
            bones.get("arm_right").setRotation(-.17f * wave, 0, .48f + sway);
            bones.get("leg_left").xRot = .26f + .35f * wave;
            bones.get("leg_right").xRot = .26f - .35f * wave;
        } else {
            float fold = .44f * sin(age * .32f);
            bones.get("fin_left").yRot = fold;
            bones.get("fin_right").yRot = -fold;
            bones.get("fold_left").xRot = .35f + sway;
            bones.get("fold_right").xRot = .35f - sway;
        }
    }
}
