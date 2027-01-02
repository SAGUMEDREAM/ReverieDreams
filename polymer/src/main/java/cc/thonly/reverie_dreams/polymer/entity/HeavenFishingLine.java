package cc.thonly.reverie_dreams.polymer.entity;

import cc.thonly.reverie_dreams.world.heaven.HeavenDweller;
import eu.pb4.polymer.virtualentity.api.ElementHolder;
import eu.pb4.polymer.virtualentity.api.attachment.EntityAttachment;
import eu.pb4.polymer.virtualentity.api.elements.BlockDisplayElement;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** A vanilla fishing hook requires a Player owner. This line belongs to a mannequin instead. */
final class HeavenFishingLine extends ElementHolder {
    private final BlockDisplayElement thread = part(Blocks.BLACK_CONCRETE);
    private final BlockDisplayElement top = part(Blocks.RED_CONCRETE);
    private final BlockDisplayElement bottom = part(Blocks.WHITE_CONCRETE);
    private final HeavenDweller walker;

    HeavenFishingLine(HeavenDweller walker) {
        this.walker = walker;
        updateLine();
        EntityAttachment.ofTicking(this, walker);
    }

    private BlockDisplayElement part(Block block) {
        var element = new BlockDisplayElement(block.defaultBlockState());
        element.setInterpolationDuration(2);
        addElement(element);
        return element;
    }

    @Override protected void onTick() {
        if ((walker.tickCount & 1) == 0) updateLine();
    }

    private void updateLine() {
        // Offset from the slim mannequin's shoulder with vanilla's ITEM arm pose.
        float side = walker.getMainArm() == HumanoidArm.RIGHT ? -1 : 1;
        var tip = new Vector3f(side * .325f, 1.18f, .855f)
                .mul(walker.getScale()).rotateY((float) Math.toRadians(-walker.yBodyRot));
        Vec3 focus = walker.fishingPose(0).bobber().subtract(walker.position());
        var origin = focus.toVector3f().add(0, .15f, 0);
        var delta = tip.sub(origin);
        float distance = delta.length();
        var rotation = new Quaternionf();
        if (distance > 1.0e-5f) rotation.rotationTo(0, 1, 0, delta.x, delta.y, delta.z);
        thread.setLeftRotation(rotation);
        thread.setScale(new Vector3f(.013f, distance, .013f));
        thread.setTranslation(new Vector3f(-.0065f, 0, -.0065f).rotate(rotation).add(origin));
        thread.startInterpolationIfDirty();
        positionFloat(top, focus, .07f);
        positionFloat(bottom, focus, -.01f);
    }

    private static void positionFloat(BlockDisplayElement part, Vec3 focus, float height) {
        part.setScale(new Vector3f(.12f, .08f, .12f));
        part.setTranslation(focus.toVector3f().add(-.06f, height, -.06f));
        part.startInterpolationIfDirty();
    }
}
