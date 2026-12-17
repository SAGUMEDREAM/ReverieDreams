package cc.thonly.reverie_dreams.polymer.entity;

import cc.thonly.reverie_dreams.entity.ForestYoukai;
import cc.thonly.reverie_dreams.fabric.util.AnimationHelper;
import cc.thonly.reverie_dreams.polymer.entity.bridge.PolymerHolderEntity;
import cc.thonly.reverie_dreams.polymer.entity.bridge.TickHolderEntity;
import cc.thonly.reverie_dreams.polymer.entity.holder.ForestYoukaiHolder;
import cc.thonly.reverie_dreams.polymer.helper.PolymerEntityHelper;
import de.tomalbrc.bil.api.AnimatedEntity;
import de.tomalbrc.bil.api.AnimatedEntityHolder;
import de.tomalbrc.bil.core.model.Model;
import eu.pb4.polymer.virtualentity.api.attachment.EntityAttachment;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;

/** Uses the same appearance, locomotion phase and action token as the native renderer. */
public final class ForestYoukaiImpl implements AnimatedEntity, PolymerHolderEntity, TickHolderEntity {
    private final ForestYoukai source;
    private ForestYoukaiHolder holder;
    private Identifier appearance;
    private Model model;
    private ForestYoukaiPoseMixer poses;

    public ForestYoukaiImpl(ForestYoukai source) {
        this.source = source;
        if (!source.level().isClientSide()) PolymerEntityHelper.addEntityHolderModel(this, source);
    }

    @Override public void onCreated() {
        if (this.source.isRemoved() || this.holder != null) return;
        this.createHolder();
        TickHolderEntity.addTickHolder(this);
        this.updatePose();
    }

    private void createHolder() {
        this.appearance = this.source.species().appearance(this.source.variant());
        this.model = PolymerEntityHelper.getForestYoukaiModel(this.appearance);
        this.poses = PolymerEntityHelper.getForestYoukaiPoses(this.appearance);
        this.holder = new ForestYoukaiHolder(this.source, this, this.model);
        TickHolderEntity.addElementBind(this.source, this.holder);
        EntityAttachment.ofTicking(this.holder, this.source);
        this.holder.getAnimator().playAnimation("animation.idle");
    }

    @Override public void onTick() {
        if (this.holder == null) return;
        if (!this.appearance.equals(this.source.species().appearance(this.source.variant()))) {
            this.holder.destroy();
            this.createHolder();
        }
        this.updatePose();
        AnimationHelper.updateHurtVariant(this.source, this.holder);
    }

    private void updatePose() {
        String next = this.source.isWalking() ? "animation.walk" : "animation.idle";
        int cycle = Math.max(1, this.model.animations().get(next).duration() - 1);
        int frame = this.source.isWalking() ? (int) (this.source.walkingPhase(1) * 20)
                : Math.floorMod(this.source.tickCount, cycle);
        int token = this.source.actionToken();
        String hand = this.source.getMainArm() == HumanoidArm.LEFT ? "_left" : "";
        String nextAction = this.source.isUsingItem() ? "animation.use_item" + hand : switch (token & 3) {
            case 1 -> "animation.melee" + hand;
            case 2 -> "animation.ranged" + hand;
            case 3 -> "animation.use_item" + hand;
            default -> null;
        };
        int actionFrame = this.source.isUsingItem() ? this.source.getTicksUsingItem() : this.source.actionElapsedTicks();
        if (nextAction != null && (this.source.isUsingItem() || (token & 3) == 3)) {
            actionFrame = Math.floorMod(actionFrame, Math.max(1, this.model.animations().get(nextAction).duration() - 1));
        }
        this.holder.setPoses(this.poses.sample(next, frame, nextAction, actionFrame));
    }

    @Override public ForestYoukai getSource() { return this.source; }
    @Override public ForestYoukaiHolder getHolder() { return this.holder; }
    @Override public EntityType<?> getPolymerEntityType(PacketContext context) { return EntityType.BLOCK_DISPLAY; }
}
