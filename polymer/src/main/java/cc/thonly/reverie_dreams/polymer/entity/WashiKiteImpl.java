package cc.thonly.reverie_dreams.polymer.entity;

import cc.thonly.reverie_dreams.entity.WashiKite;
import cc.thonly.reverie_dreams.polymer.entity.bridge.PolymerHolderEntity;
import cc.thonly.reverie_dreams.polymer.helper.PolymerEntityHelper;
import cc.thonly.reverie_dreams.registry.content.item.RDTenguItems;
import eu.pb4.polymer.core.api.entity.PolymerEntity;
import eu.pb4.polymer.virtualentity.api.ElementHolder;
import eu.pb4.polymer.virtualentity.api.attachment.EntityAttachment;
import eu.pb4.polymer.virtualentity.api.data.EntityData;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityLinkPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;
import java.util.function.Consumer;

/** Use a silent, invisible leashable endpoint for the vanilla string. Only the item display is visible. */
public final class WashiKiteImpl extends ElementHolder implements PolymerEntity, PolymerHolderEntity {
    private final WashiKite source;
    private final ItemDisplayElement kite = new ItemDisplayElement(RDTenguItems.KITE.createStack());

    public WashiKiteImpl(WashiKite source) {
        this.source = source;
        PolymerEntityHelper.addEntityHolderModel(this, source);
    }

    @Override public EntityType<?> getPolymerEntityType(PacketContext context) { return EntityType.BAT; }

    @Override public void modifyRawTrackedData(List<SynchedEntityData.DataValue<?>> data, ServerPlayer player, boolean initial) {
        // The custom OWNER integer overlaps the client's living entity metadata.
        data.removeIf(value -> value.id() > EntityData.FROZEN_TICKS.id()
                || value.id() == EntityData.FLAGS.id() || value.id() == EntityData.SILENT.id());
        if (!initial) return;
        data.add(SynchedEntityData.DataValue.create(EntityData.FLAGS, (byte) (1 << EntityData.INVISIBLE_FLAG_INDEX)));
        data.add(SynchedEntityData.DataValue.create(EntityData.SILENT, true));
    }

    @Override public void onEntityPacketSent(Consumer<Packet<?>> sender, Packet<?> packet) {
        PolymerEntity.super.onEntityPacketSent(sender, packet);
        if (packet instanceof ClientboundAddEntityPacket && source.owner() != null) {
            sender.accept(new ClientboundSetEntityLinkPacket(source, source.owner()));
        }
    }

    @Override public void onCreated() {
        if (source.isRemoved() || getAttachment() != null) return;
        kite.setItemDisplayContext(ItemDisplayContext.NONE);
        kite.setScale(new Vector3f(1.65f));
        kite.setTeleportDuration(2);
        kite.setInterpolationDuration(2);
        onTick();
        addElement(kite);
        EntityAttachment.ofTicking(this, source);
    }

    @Override protected void onTick() {
        var player = source.owner();
        if (player == null) return;
        int side = player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        if (player.getUsedItemHand() == InteractionHand.OFF_HAND) side *= -1;
        Vec3 hand = player.getEyePosition().add(new Vec3(-.35 * side, -.64, .36).yRot(-player.yBodyRot * Mth.DEG_TO_RAD))
                .subtract(source.position());
        var rotation = new Quaternionf().rotationY((float) Math.atan2(hand.x, hand.z))
                .rotateX(.46f + .08f * (float) Math.sin(source.tickCount * .12))
                .rotateZ(.16f * (float) Math.sin(source.tickCount * .16));
        kite.setLeftRotation(rotation);
        kite.setTranslation(new Vector3f(0, -.125f * 1.65f, 0).rotate(rotation).add(0, .4f, 0));
        kite.startInterpolationIfDirty();
    }
}
