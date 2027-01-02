package cc.thonly.reverie_dreams.polymer.entity;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.fabric.util.AnimationHelper;
import cc.thonly.reverie_dreams.fabric.util.ModelUtil;
import cc.thonly.reverie_dreams.polymer.entity.bridge.PolymerHolderEntity;
import cc.thonly.reverie_dreams.polymer.entity.bridge.TickHolderEntity;
import cc.thonly.reverie_dreams.polymer.entity.holder.OverlayLivingEntityHolder;
import cc.thonly.reverie_dreams.polymer.helper.PolymerEntityHelper;
import cc.thonly.reverie_dreams.world.heaven.HeavenFauna;
import cc.thonly.reverie_dreams.world.heaven.HeavenSpecies;
import de.tomalbrc.bil.api.AnimatedEntity;
import de.tomalbrc.bil.core.model.Model;
import eu.pb4.polymer.core.api.entity.PolymerEntity;
import eu.pb4.polymer.virtualentity.api.attachment.EntityAttachment;
import eu.pb4.polymer.virtualentity.api.data.EntityData;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.world.entity.EntityType;

import java.util.List;
import java.util.function.Function;
import java.util.stream.IntStream;

/** Renders the Common skeleton through BIL. Interaction and AI stay on the living entity. */
public final class HeavenFaunaImpl implements AnimatedEntity, PolymerHolderEntity, TickHolderEntity {
    private final HeavenFauna source;
    private final List<Model> models;
    private OverlayLivingEntityHolder<HeavenFauna, HeavenFaunaImpl> holder;
    private HeavenFauna.Clip clip;
    private boolean baby;

    // Load every variant before the pack is built. A saved mob's UUID is restored after construction.
    public static Function<HeavenFauna, PolymerEntity> factory(HeavenSpecies species) {
        var models = IntStream.range(0, species.patternCount())
                .mapToObj(i -> ModelUtil.loadBBModel(ReverieDreams.id("heaven/" + species.id + (i == 0 ? "" : "_" + i))))
                .toList();
        return source -> new HeavenFaunaImpl(source, models);
    }

    private HeavenFaunaImpl(HeavenFauna source, List<Model> models) {
        this.source = source;
        this.models = models;
        if (!source.level().isClientSide()) PolymerEntityHelper.addEntityHolderModel(this, source);
    }

    @Override public void onCreated() {
        if (source.isRemoved() || holder != null) return;
        holder = new OverlayLivingEntityHolder<>(source, this, models.get(source.pattern()));
        TickHolderEntity.addTickHolder(this);
        TickHolderEntity.addElementBind(source, holder);
        EntityAttachment.ofTicking(holder, source);
        holder.onSyncedDataUpdated(EntityData.FLAGS, source.getEntityData().get(EntityData.FLAGS));
        onTick();
    }

    @Override public void onTick() {
        if (clip == null || baby != source.isBaby()) {
            baby = source.isBaby();
            holder.setScale(source.getAgeScale());
            holder.onDimensionsUpdated(source.getDimensions(source.getPose()));
        }
        var next = source.clip();
        if (clip != next) {
            if (clip != null) holder.getAnimator().stopAnimation(clip.name);
            holder.getAnimator().playAnimation(next.name);
            clip = next;
        }
        if (source.isDeadOrDying()) holder.clearColor();
        else AnimationHelper.updateHurtVariant(source, holder);
    }

    @Override public HeavenFauna getSource() { return source; }
    @Override public OverlayLivingEntityHolder<HeavenFauna, HeavenFaunaImpl> getHolder() { return holder; }
    @Override public EntityType<?> getPolymerEntityType(PacketContext context) { return EntityType.BLOCK_DISPLAY; }
}
