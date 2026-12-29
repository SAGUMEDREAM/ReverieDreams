package cc.thonly.reverie_dreams.polymer.entity;

import cc.thonly.reverie_dreams.entity.misc.DreamCocoonEntity;
import cc.thonly.reverie_dreams.polymer.entity.bridge.PolymerHolderEntity;
import cc.thonly.reverie_dreams.polymer.helper.PolymerEntityHelper;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import eu.pb4.polymer.core.api.entity.PolymerEntity;
import eu.pb4.polymer.virtualentity.api.ElementHolder;
import eu.pb4.polymer.virtualentity.api.attachment.EntityAttachment;
import eu.pb4.polymer.virtualentity.api.data.InteractionEntityData;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.List;

/** Keep the real entity ID pickable so attacks reach the server's shell health and release logic. */
public final class DreamCocoonImpl implements PolymerEntity, PolymerHolderEntity {
    private final DreamCocoonEntity source;
    private final ElementHolder holder = new ElementHolder();

    public DreamCocoonImpl(DreamCocoonEntity source) {
        this.source = source;
        PolymerEntityHelper.addEntityHolderModel(this, source);
    }

    @Override
    public EntityType<?> getPolymerEntityType(PacketContext context) {
        return EntityType.INTERACTION;
    }

    @Override
    public void modifyRawTrackedData(List<SynchedEntityData.DataValue<?>> data, ServerPlayer player, boolean initial) {
        boolean resized = data.removeIf(value -> value.id() >= InteractionEntityData.WIDTH.id());
        if (!initial && !resized) return;
        data.add(SynchedEntityData.DataValue.create(InteractionEntityData.WIDTH, source.getBbWidth()));
        data.add(SynchedEntityData.DataValue.create(InteractionEntityData.HEIGHT, source.getBbHeight()));
        data.add(SynchedEntityData.DataValue.create(InteractionEntityData.RESPONSE, true));
    }

    @Override
    public void onCreated() {
        if (source.isRemoved() || holder.getAttachment() != null) return;
        var shell = new ItemDisplayElement(RDItems.DREAM_COCOON.createStack());
        shell.setItemDisplayContext(ItemDisplayContext.NONE);
        shell.setBillboardMode(Display.BillboardConstraints.VERTICAL);
        shell.setScale(new Vector3f(source.getBbWidth(), source.getBbHeight(), 1));
        shell.setOffset(new Vec3(0, source.getBbHeight() / 2, 0));
        shell.setTeleportDuration(2);
        holder.addElement(shell);
        EntityAttachment.ofTicking(holder, source);
    }
}
