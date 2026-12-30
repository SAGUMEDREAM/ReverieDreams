package cc.thonly.reverie_dreams.polymer.entity;

import cc.thonly.reverie_dreams.entity.Kappa;
import cc.thonly.reverie_dreams.entity.KappaProfession;
import cc.thonly.reverie_dreams.fabric.util.AnimationHelper;
import cc.thonly.reverie_dreams.polymer.entity.bridge.PolymerHolderEntity;
import cc.thonly.reverie_dreams.polymer.entity.bridge.TickHolderEntity;
import cc.thonly.reverie_dreams.polymer.entity.holder.OverlayLivingEntityHolder;
import cc.thonly.reverie_dreams.polymer.helper.PolymerEntityHelper;
import de.tomalbrc.bil.api.AnimatedEntity;
import eu.pb4.polymer.virtualentity.api.attachment.EntityAttachment;
import eu.pb4.polymer.virtualentity.api.data.EntityData;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.world.entity.EntityType;

public final class KappaImpl implements AnimatedEntity, PolymerHolderEntity, TickHolderEntity {
    private final Kappa source;
    private OverlayLivingEntityHolder<Kappa, KappaImpl> holder;
    private KappaProfession job;
    private int style;
    private String animation;
    private byte flags;

    public KappaImpl(Kappa source) {
        this.source = source;
        if (!source.level().isClientSide()) PolymerEntityHelper.addEntityHolderModel(this, source);
    }

    @Override public void onCreated() {
        if (source.isRemoved() || holder != null) return;
        onTick();
        TickHolderEntity.addTickHolder(this);
    }

    @Override public void onTick() {
        if (holder == null || job != source.job() || style != source.style()) {
            if (holder != null) holder.destroy();
            job = source.job();
            style = source.style();
            holder = new OverlayLivingEntityHolder<>(source, this, PolymerEntityHelper.getKappaModel(job.model(style)));
            TickHolderEntity.addElementBind(source, holder);
            EntityAttachment.ofTicking(holder, source);
            animation = null;
        }
        byte current = source.getEntityData().get(EntityData.FLAGS);
        if (animation == null || flags != current) {
            flags = current;
            holder.onSyncedDataUpdated(EntityData.FLAGS, flags);
        }
        String next = source.swinging && job == KappaProfession.ENGINEER ? "animation.extend"
                : source.resting() ? "animation.rest" : source.isInWater() ? "animation.swim"
                : source.getDeltaMovement().horizontalDistanceSqr() > 1.0E-5 ? "animation.walk" : "animation.idle";
        if (!next.equals(animation)) {
            if (animation != null) holder.getAnimator().stopAnimation(animation);
            holder.getAnimator().playAnimation(next);
            animation = next;
        }
        if (source.isDeadOrDying()) holder.clearColor();
        else AnimationHelper.updateHurtVariant(source, holder);
    }

    @Override public Kappa getSource() { return source; }
    @Override public OverlayLivingEntityHolder<Kappa, KappaImpl> getHolder() { return holder; }
    @Override public EntityType<?> getPolymerEntityType(PacketContext context) { return EntityType.BLOCK_DISPLAY; }
}
