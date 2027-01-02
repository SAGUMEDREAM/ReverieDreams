package cc.thonly.reverie_dreams.polymer.entity;

import com.geckolib.cache.animation.KeyframeStack;
import com.geckolib.loading.loader.GeckoLibGsonLoader;
import com.geckolib.loading.math.MathParser;
import com.google.gson.JsonParser;
import de.tomalbrc.bil.core.model.Model;
import de.tomalbrc.bil.core.model.Node;
import de.tomalbrc.bil.core.model.Pose;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Shared baked local poses; combines only channels actually authored by each controller. */
public final class ForestYoukaiPoseMixer {
    private final List<Node> nodes;
    private final Map<UUID, Integer> indices = new HashMap<>();
    private final Map<String, LocalPose[][]> frames = new HashMap<>();
    private final Map<String, Map<UUID, Integer>> channels = new HashMap<>();

    public ForestYoukaiPoseMixer(Identifier id, Model model) {
        this.nodes = model.nodeMap().values().stream()
                .sorted(Comparator.comparingInt(ForestYoukaiPoseMixer::depth).thenComparing(Node::name)).toList();
        for (int i = 0; i < this.nodes.size(); i++) this.indices.put(this.nodes.get(i).uuid(), i);
        String path = "/assets/" + id.getNamespace() + "/geckolib/animations/entity/" + id.getPath() + ".animation.json";
        try (var input = Objects.requireNonNull(ForestYoukaiPoseMixer.class.getResourceAsStream(path), path);
             var reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
            var nativeClips = new GeckoLibGsonLoader().bakeGeckoLibAnimationsFile(id,
                    JsonParser.parseReader(reader).getAsJsonObject(), MathParser.create());
            nativeClips.animations().forEach((name, animation) -> {
                Map<UUID, Integer> mask = new HashMap<>();
                for (var bone : animation.boneAnimations()) for (var node : this.nodes) {
                    if (node.name().equals(bone.boneName())) {
                        int value = (present(bone.positionKeyFrames()) ? 1 : 0)
                                | (present(bone.rotationKeyFrames()) ? 2 : 0)
                                | (present(bone.scaleKeyFrames()) ? 4 : 0);
                        mask.put(node.uuid(), value);
                    }
                }
                this.channels.put(name, Map.copyOf(mask));
            });
        } catch (IOException e) {
            throw new IllegalStateException("Cannot load native animation channels: " + id, e);
        }
        model.animations().forEach((name, animation) -> {
            LocalPose[][] baked = new LocalPose[animation.frames().length][this.nodes.size()];
            for (int frame = 0; frame < baked.length; frame++) {
                var poses = animation.frames()[frame].poses();
                for (int i = 0; i < this.nodes.size(); i++) {
                    var node = this.nodes.get(i);
                    Matrix4f global = new Matrix4f(poses.get(node.uuid()).matrix()).scale(1 / node.transform().localScale());
                    Matrix4f parent = node.parent() == null ? new Matrix4f().rotateY((float) Math.PI)
                            : new Matrix4f(poses.get(node.parent().uuid()).matrix()).scale(1 / node.parent().transform().localScale());
                    Matrix4f local = parent.invert().mul(global);
                    baked[frame][i] = new LocalPose(local.getTranslation(new Vector3f()),
                            local.getUnnormalizedRotation(new Quaternionf()).normalize(), local.getScale(new Vector3f()));
                }
            }
            this.frames.put(name, baked);
        });
    }

    private static boolean present(KeyframeStack stack) {
        return stack.xKeyframes().length > 0 || stack.yKeyframes().length > 0 || stack.zKeyframes().length > 0;
    }

    private static int depth(Node node) {
        int depth = 0;
        while ((node = node.parent()) != null) depth++;
        return depth;
    }

    public Reference2ObjectOpenHashMap<UUID, Pose> sample(String locomotion, int locomotionFrame, String action, int actionFrame) {
        var base = this.frames.get(locomotion);
        var movement = base[Math.clamp(locomotionFrame, 0, base.length - 1)];
        var attackFrames = action == null ? null : this.frames.get(action);
        var attack = attackFrames == null ? null : attackFrames[Math.clamp(actionFrame, 0, attackFrames.length - 1)];
        var mask = action == null ? Map.<UUID, Integer>of() : this.channels.get(action);
        var globals = new Matrix4f[this.nodes.size()];
        var result = new Reference2ObjectOpenHashMap<UUID, Pose>();
        for (int i = 0; i < this.nodes.size(); i++) {
            var node = this.nodes.get(i);
            var local = movement[i];
            int authored = mask.getOrDefault(node.uuid(), 0);
            var position = attack != null && (authored & 1) != 0 ? attack[i].position : local.position;
            var rotation = attack != null && (authored & 2) != 0 ? attack[i].rotation : local.rotation;
            var scale = attack != null && (authored & 4) != 0 ? attack[i].scale : local.scale;
            Matrix4f transform = node.parent() == null ? new Matrix4f().rotateY((float) Math.PI)
                    : new Matrix4f(globals[this.indices.get(node.parent().uuid())]);
            transform.translate(position).rotate(rotation).scale(scale);
            globals[i] = transform;
            result.put(node.uuid(), Pose.of(new Matrix4f(transform).scale(node.transform().localScale())));
        }
        return result;
    }

    private record LocalPose(Vector3f position, Quaternionf rotation, Vector3f scale) {}
}
