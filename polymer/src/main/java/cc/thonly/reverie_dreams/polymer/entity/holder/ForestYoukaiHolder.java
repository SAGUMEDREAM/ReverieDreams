package cc.thonly.reverie_dreams.polymer.entity.holder;

import cc.thonly.reverie_dreams.entity.ForestYoukai;
import cc.thonly.reverie_dreams.polymer.entity.ForestYoukaiImpl;
import de.tomalbrc.bil.core.holder.wrapper.DisplayWrapper;
import de.tomalbrc.bil.core.model.Model;
import de.tomalbrc.bil.core.model.Pose;
import de.tomalbrc.bil.core.model.Node;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import org.joml.Matrix4f;
import org.joml.Vector3fc;

import java.util.Map;
import java.util.UUID;

/** Keeps displayed bones and held-item locators on the same composed native pose. */
public final class ForestYoukaiHolder extends EquippedHumanoidHolder<ForestYoukai, ForestYoukaiImpl> {
    private volatile Map<UUID, Pose> poses = Map.of();
    private final Model model;

    public ForestYoukaiHolder(ForestYoukai source, ForestYoukaiImpl adapter, Model model) {
        super(source, adapter, model);
        this.model = model;
    }

    public void setPoses(Map<UUID, Pose> poses) { this.poses = poses; }

    public Pose poseFor(String name) {
        var node = this.model.nodeMap().values().stream().filter(n -> n.name().equals(name)).findFirst().orElseThrow();
        return this.poses.get(node.uuid());
    }

    @Override protected void applyPose(ServerPlayer player, Pose pose, DisplayWrapper<?> display) {
        super.applyPose(player, this.poses.getOrDefault(display.node().uuid(), pose), display);
    }

    @Override protected Vector3fc getModelSpaceOrigin(ServerPlayer player, Node node) {
        var pose = this.poses.get(node.uuid());
        return pose == null ? super.getModelSpaceOrigin(player, node) : pose.readOnlyTranslation();
    }

    @Override protected Pose attachmentPose(String name) {
        var locator = this.getLocator(name);
        if (locator != null) {
            var pose = this.poses.get(locator.node().uuid());
            if (pose != null) return pose;
        }
        return super.attachmentPose(name);
    }

    @Override protected Matrix4f transformHand(Matrix4f transform, ItemStack stack, HumanoidArm arm) {
        super.transformHand(transform, stack, arm);
        if (stack.getItem() instanceof ShieldItem) {
            transform.translate(0, .125F, arm == HumanoidArm.RIGHT ? -.25F : .25F);
            if (arm == HumanoidArm.LEFT) transform.rotateY(Mth.PI);
        }
        return transform;
    }
}
