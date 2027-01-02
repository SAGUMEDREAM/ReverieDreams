package cc.thonly.reverie_dreams.polymer.entity.bridge;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.polymer.helper.PolymerEntityHelper;
import cc.thonly.reverie_dreams.entity.npc.BaseNPCLikeEntity;
import cc.thonly.reverie_dreams.mixin.accessor.EntityAccessor;
import cc.thonly.reverie_dreams.mixin.accessor.AvatarAccessor;
import cc.thonly.reverie_dreams.mixin.accessor.MannequinAccessor;
import com.google.common.collect.ImmutableMultimap;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import com.mojang.datafixers.util.Pair;
import eu.pb4.polymer.core.api.entity.PolymerEntity;
import eu.pb4.polymer.core.api.entity.PolymerEntityUtils;
import eu.pb4.polymer.virtualentity.api.ElementHolder;
import eu.pb4.polymer.virtualentity.api.VirtualEntityUtils;
import eu.pb4.polymer.virtualentity.api.attachment.EntityAttachment;
import eu.pb4.polymer.virtualentity.api.elements.ItemDisplayElement;
import org.joml.Vector3f;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundMoveEntityPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundRotateHeadPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerPlayerConnection;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

public interface PlayerPolymerEntity extends PolymerEntity, PolymerHolderEntity {

    @Override
    default void onCreated() {
        var entity = this.getEntity();
        var existing = PolymerEntityHelper.POLYMER_PLAYER_ELEMENTS.get(entity);
        if (entity.isRemoved()) return;
        if (existing != null && existing.getHolder() != null && existing.getHolder().getAttachment() != null) {
            return;
        }
        PolymerEntityHelper.releasePlayerElement(entity);
        var element = new ItemDisplayElement();
        var holder = new ElementHolder();
        element.setInvisible(true);
        element.setTeleportDuration(3);
        element.setScale(new Vector3f(0.5f));
        holder.addElement(element);
        EntityAttachment.of(holder, entity);
        VirtualEntityUtils.addVirtualPassenger(entity, element.getEntityId());
        PolymerEntityHelper.POLYMER_PLAYER_ELEMENTS.put(entity, element);
    }

    @Override
    default void onEntityPacketSent(Consumer<Packet<?>> consumer, Packet<?> packet) {
        PolymerEntity.super.onEntityPacketSent(consumer, packet);
        if (packet instanceof ClientboundRotateHeadPacket headYawS2CPacket) {
            var ent = this.getEntity();
            consumer.accept(new ClientboundMoveEntityPacket.Rot(ent.getId(), Mth.packDegrees(headYawS2CPacket.getYHeadRot()), (byte) (ent.getXRot() * 256.0F / 360.0F), ent.onGround()));
        }
    }

    @Override
    default List<Pair<EquipmentSlot, ItemStack>> getPolymerVisibleEquipment(List<Pair<EquipmentSlot, ItemStack>> items, ServerPlayer player) {
        return PolymerEntity.super.getPolymerVisibleEquipment(items, player);
    }

    @Override
    default void onBeforeSpawnPacket(ServerPlayer player, Consumer<Packet<?>> packetConsumer) {
        var packet = PolymerEntityUtils.createMutablePlayerInfoUpdatePacket(EnumSet.of(ClientboundPlayerInfoUpdatePacket.Action.ADD_PLAYER));
        Property texture = getSkin();
        if (getEntity() instanceof BaseNPCLikeEntity npc) {
            PolymerEntityHelper.PLAYER_SKINS.putIfAbsent(npc, new PolymerEntityHelper.PlayerSkin(npc.getSkinType(), texture));
        }
        var profile = new GameProfile(getEntity().getUUID(), "", new PropertyMap(ImmutableMultimap.of("textures", texture)));
        packet.entries().add(new ClientboundPlayerInfoUpdatePacket.Entry(
                profile.id(),
                profile,
                false,
                Integer.MAX_VALUE,
                GameType.ADVENTURE,
                Component.empty(),
                true,
                0,
                null
        ));
        packetConsumer.accept(packet);
    }

    default void sendRefreshPacket() {
        var e = this.getEntity();
        PolymerEntityUtils.refreshEntity(e);
    }

    @Override
    default void modifyRawTrackedData(List<SynchedEntityData.DataValue<?>> data, ServerPlayer player, boolean initial) {
        if (!(this.getEntity() instanceof BaseNPCLikeEntity)) {
            ReverieDreams.LOGGER.error("{} is not class BaseNPCLikeEntity.class", this.getEntity());
            return;
        }
        var e = (BaseNPCLikeEntity) this.getEntity();
        data.removeIf(x -> x.id() >= AvatarAccessor.getPlayerMainHand().id());
        if (initial) {
            data.add(SynchedEntityData.DataValue.create(
                    AvatarAccessor.getPlayerModelParts(),
                    MannequinAccessor.getAllLayers()
            ));
            data.add(SynchedEntityData.DataValue.create(
                    AvatarAccessor.getPlayerMainHand(),
                    Avatar.DEFAULT_MAIN_HAND
            ));
            data.add(SynchedEntityData.DataValue.create(
                    EntityAccessor.getNameVisible(),
                    false
            ));
        }
    }

    default void onTrackingStopped(ServerPlayer player) {
        // The holder is shared by every viewer; the source unload event releases it.
        // One viewer leaving must only remove that viewer's player-list profile.
        player.connection.send(new ClientboundPlayerInfoRemovePacket(List.of((this.getEntity().getUUID()))));
    }

    @Override
    default void onEntityTrackerTick(Set<ServerPlayerConnection> listeners) {
        PolymerEntity.super.onEntityTrackerTick(listeners);
        if (!listeners.isEmpty() && getEntity() instanceof BaseNPCLikeEntity npc) {
            // Only spawn profiles carry the skin. Re-pair once per change, not once per viewer.
            var previous = PolymerEntityHelper.PLAYER_SKINS.get(npc);
            var type = npc.getSkinType();
            var texture = npc.getSkin();
            if (previous == null || previous.type() != type || previous.texture() != texture) {
                PolymerEntityHelper.PLAYER_SKINS.put(npc, new PolymerEntityHelper.PlayerSkin(type, texture));
                sendRefreshPacket();
            }
        }
    }

    @Override
    default EntityType<?> getPolymerEntityType(PacketContext context) {
        return EntityType.PLAYER;
    }

    LivingEntity getEntity();

    Property getSkin();
}
