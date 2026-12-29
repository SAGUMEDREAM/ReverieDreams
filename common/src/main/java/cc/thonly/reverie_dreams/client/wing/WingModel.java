package cc.thonly.reverie_dreams.client.wing;

import cc.thonly.reverie_dreams.registry.content.item.WingAccessory;
import com.mojang.blaze3d.vertex.PoseStack;
import com.geckolib.loading.definition.geometry.Geometry;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;

import static cc.thonly.reverie_dreams.client.adornment.WearableGeometry.addCubes;

/** Bake the authored two-hinge Bedrock models into vanilla parts for Trinkets' deferred render pass. */
final class WingModel extends Model<WingModel.Frame> {
    record Frame(float age, float walk, float speed, float spread) {}

    private final WingAccessory type;
    private final Side left;
    private final Side right;

    private WingModel(ModelPart root, WingAccessory type) {
        super(root, RenderTypes::entityCutout);
        this.type = type;
        left = side(root, "left");
        right = side(root, "right");
    }

    static WingModel load(ResourceManager resources, WingAccessory type) {
        Identifier path = type.item().getId().withPath(id -> "wing_models/" + id + ".geo.json");
        try (var reader = resources.openAsReader(path)) {
            var geometry = Geometry.GSON.fromJson(reader, Geometry.class).definitions()[0];
            var mesh = new MeshDefinition();
            for (var bone : geometry.bones()) {
                if (bone.parent() != null) continue;
                // Body origin is at the shoulder, 24 pixels above the feet. Fold first, then flap locally.
                var p = bone.pivot();
                var mount = mesh.getRoot().addOrReplaceChild(bone.name(), CubeListBuilder.create(),
                        PartPose.offset((float)p.x, 24 - (float)p.y, (float)p.z));
                var hinge = mount.addOrReplaceChild("hinge", CubeListBuilder.create(), PartPose.ZERO);
                var wing = hinge.addOrReplaceChild("fan", CubeListBuilder.create(), PartPose.ZERO);
                addCubes(wing, bone);
                for (var child : geometry.bones()) {
                    if (!bone.name().equals(child.parent())) continue;
                    var offset = child.pivot().subtract(p);
                    addCubes(wing.addOrReplaceChild(child.name(), CubeListBuilder.create(),
                            PartPose.offset((float)offset.x, -(float)offset.y, (float)offset.z)), child);
                }
            }
            var description = geometry.description();
            return new WingModel(mesh.getRoot().bake(description.textureWidth(), description.textureHeight()), type);
        } catch (IOException ex) {
            throw new UncheckedIOException("Cannot load " + path, ex);
        }
    }

    private record Side(ModelPart mount, ModelPart hinge, ModelPart fan, List<ModelPart> tips) {}

    void transformFan(PoseStack poses, int sign) {
        Side side = sign > 0 ? left : right;
        side.mount.translateAndRotate(poses);
        side.hinge.translateAndRotate(poses);
        side.fan.translateAndRotate(poses);
    }

    private static Side side(ModelPart root, String prefix) {
        var mount = root.getChild(prefix + "_wing");
        var hinge = mount.getChild("hinge");
        var fan = hinge.getChild("fan");
        List<ModelPart> tips = new ArrayList<>();
        for (int i = 1; fan.hasChild(prefix + "_" + i); i++) tips.add(fan.getChild(prefix + "_" + i));
        return new Side(mount, hinge, fan, tips);
    }

    @Override
    public void setupAnim(Frame frame) {
        // Every animated axis is assigned absolutely, including when consecutive players share the model.
        animate(left, 1, frame);
        animate(right, -1, frame);
    }

    private void animate(Side side, int sign, Frame frame) {
        float spread = frame.spread();
        float phase = frame.age() * switch (type) {
            case DAIYOUSEI -> .63f;
            case CIRNO, FLANDRE -> .13f;
            case MYSTIA, CLOWNPIECE -> .34f;
            case NUE -> .105f;
            default -> .19f;
        };
        if (type == WingAccessory.NUE && sign < 0) phase += 1.4f;
        float beat = Mth.sin(phase);
        float step = frame.speed() * Mth.sin(frame.walk() * .65f);
        float rest = switch (type) {
            case FLANDRE, CIRNO, NUE -> 25;
            case CROW_TENGU, HATATE, UTSUHO -> 44;
            case LARVA -> 34 + beat * 10;
            default -> 36;
        };
        float fold = spread < 0 ? Mth.lerp(-spread, rest, 55) : Mth.lerp(spread, rest, 9);
        float lift = Mth.lerp((spread + 1) * .5f, -10, 6);
        if (type == WingAccessory.FLANDRE) {
            // Sweep the hanging crystals behind the hands as the arm swing increases.
            float stride = frame.speed();
            side.mount.xRot = .38f * stride;
            side.mount.z = side.mount.getInitialPose().z() + Math.min(1.2f, 1.5f * stride);
            fold = Math.max(fold, Math.min(110 * stride, 25 + 35 * stride));
            lift += 6 * stride;
        }
        float amplitude = switch (type) {
            case CIRNO, FLANDRE -> 1;
            case DAIYOUSEI -> 3;
            default -> 2;
        };
        float flap = lift + beat * (amplitude + Math.max(0, spread) * 3) + 1.6f * step;
        side.hinge.yRot = -sign * fold * Mth.DEG_TO_RAD;
        side.fan.zRot = -sign * flap * Mth.DEG_TO_RAD;
        for (int i = 0; i < side.tips.size(); i++) {
            float wave = Mth.sin(phase - i * .38f);
            float angle = switch (type) {
                case FLANDRE -> flap + wave * 2 + step * 2;
                case NUE -> wave * 2.5f;
                case CIRNO -> spread * (i - 1);
                default -> wave + spread * 1.5f;
            };
            side.tips.get(i).zRot = sign * angle * Mth.DEG_TO_RAD;
        }
    }
}
