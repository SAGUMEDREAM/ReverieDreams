package cc.thonly.reverie_dreams.polymer.entity;

import cc.thonly.reverie_dreams.polymer.entity.bridge.PolymerHolderEntity;
import cc.thonly.reverie_dreams.polymer.helper.PolymerEntityHelper;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.world.moon.travel.LunarLander;
import eu.pb4.polymer.core.api.entity.PolymerEntity;
import eu.pb4.polymer.virtualentity.api.ElementHolder;
import eu.pb4.polymer.virtualentity.api.attachment.EntityAttachment;
import eu.pb4.polymer.virtualentity.api.data.InteractionEntityData;
import eu.pb4.polymer.virtualentity.api.elements.InteractionElement;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.List;

public final class LunarLanderImpl extends ElementHolder implements PolymerEntity, PolymerHolderEntity {
    // Vanilla seats the passenger at the top of an Interaction, minus the player's vehicle attachment.
    private static final float SEAT_HEIGHT = (float) (.76 + Avatar.DEFAULT_VEHICLE_ATTACHMENT.y);
    private final LunarLander source;

    public LunarLanderImpl(LunarLander source) {
        this.source = source;
        PolymerEntityHelper.addEntityHolderModel(this, source);
    }

    @Override public EntityType<?> getPolymerEntityType(PacketContext context) { return EntityType.INTERACTION; }

    @Override public void modifyRawTrackedData(List<SynchedEntityData.DataValue<?>> data, ServerPlayer player, boolean initial) {
        data.removeIf(value -> value.id() >= InteractionEntityData.WIDTH.id());
        if (!initial) return;
        data.add(SynchedEntityData.DataValue.create(InteractionEntityData.WIDTH, source.getBbWidth()));
        data.add(SynchedEntityData.DataValue.create(InteractionEntityData.HEIGHT, SEAT_HEIGHT));
        data.add(SynchedEntityData.DataValue.create(InteractionEntityData.RESPONSE, true));
    }

    @Override public void onCreated() {
        if (source.isRemoved() || getAttachment() != null) return;
        // Keep the top of the hull clickable without moving the pilot above the rocket.
        var hull = InteractionElement.redirect(source);
        hull.setOffset(new Vec3(0, SEAT_HEIGHT, 0));
        hull.setSize(source.getBbWidth(), source.getBbHeight() - SEAT_HEIGHT);
        hull.setResponse(true);
        addElement(hull);
        var model = new ItemDisplayElement(RDItems.LUNAR_LANDER.createStack());
        model.setItemDisplayContext(ItemDisplayContext.NONE);
        model.setOffset(new Vec3(0, 1, 0));
        model.setScale(new Vector3f(2));
        model.setTeleportDuration(2);
        addElement(model);
        EntityAttachment.ofTicking(this, source);
    }
}
