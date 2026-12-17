package cc.thonly.reverie_dreams.polymer.entity;

import cc.thonly.reverie_dreams.entity.misc.DanmakuLaserEntity;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuMath;
import eu.pb4.polymer.core.api.entity.PolymerEntity;
import eu.pb4.polymer.virtualentity.api.data.DisplayEntityData;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.DyedItemColor;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

/**
 * 激光的 Polymer 代理：映射成 ItemDisplay，用 laser 物品沿激光方向拉伸摆放。
 *
 * <p>固定激光原稿的长轴是 Y，飞行激光平面图的长轴是 X。
 * 将模型中心移到光束中点，并随长度、朝向和预警/激活状态更新。
 */
public record LaserImpl(DanmakuLaserEntity entity) implements PolymerEntity {
    public static final Brightness BRIGHTNESS = new Brightness(15, 15);

    @Override
    public EntityType<?> getPolymerEntityType(PacketContext packetContext) {
        return EntityType.ITEM_DISPLAY;
    }

    @Override
    public void modifyRawTrackedData(List<SynchedEntityData.DataValue<?>> data, ServerPlayer player, boolean initial) {
        PolymerEntity.super.modifyRawTrackedData(data, player, initial);
        // Entity-specific laser fields overlap Display's metadata IDs and serializers.
        data.removeIf(value -> value.id() >= DanmakuLaserEntity.DATA_PITCH.id());
        boolean traveling = this.entity.hasMovingBeamArt();
        var transform = transform(this.entity.getPitch(), this.entity.getYaw(), this.entity.getBeamLength(), this.entity.getBeamWidth(),
                this.entity.getState() == DanmakuLaserEntity.STATE_ACTIVE, traveling);
        var displayItem = this.entity.getDisplayItem().copy();
        if (traveling && !displayItem.has(DataComponents.DYED_COLOR)) {
            // The native renderer always draws the sheath, including an uncolored cue.
            displayItem.set(DataComponents.DYED_COLOR, new DyedItemColor(0x7DDFFF));
        }
        data.add(SynchedEntityData.DataValue.create(DisplayEntityData.BRIGHTNESS, BRIGHTNESS.pack()));
        data.add(SynchedEntityData.DataValue.create(DisplayEntityData.Item.ITEM, displayItem));
        data.add(SynchedEntityData.DataValue.create(DisplayEntityData.Item.ITEM_DISPLAY, ItemDisplayContext.NONE.getId()));
        data.add(SynchedEntityData.DataValue.create(DisplayEntityData.LEFT_ROTATION, transform.rotation()));
        data.add(SynchedEntityData.DataValue.create(DisplayEntityData.TRANSLATION, transform.translation()));
        data.add(SynchedEntityData.DataValue.create(DisplayEntityData.SCALE, transform.scale()));
        data.add(SynchedEntityData.DataValue.create(DisplayEntityData.TELEPORTATION_DURATION, 1));
        data.add(SynchedEntityData.DataValue.create(DisplayEntityData.INTERPOLATION_DURATION, 0));
    }

    static BeamTransform transform(float pitch, float yaw, float length, float width, boolean active, boolean traveling) {
        var target = DanmakuMath.direction(pitch, yaw).toVector3f();
        float visibleWidth = width * (active ? 1.0f : 0.22f);
        // Fixed model: 6/16 blocks across and 1 block tall. Traveling sprite:
        // 1 block along X, an opaque 8/32 band along Y and a 1/16 extrusion.
        var scale = traveling ? new Vector3f(length, visibleWidth * 4, visibleWidth * 16)
                : new Vector3f(visibleWidth * 16 / 6, length, visibleWidth * 16 / 6);
        // Preserve the entire native yaw/pitch basis, including the square section's roll.
        var rotation = new Quaternionf().rotateY((float) Math.toRadians(-yaw)).rotateX((float) Math.toRadians(pitch));
        if (traveling) rotation.rotateY(-(float) Math.PI / 2);
        else rotation.rotateX((float) Math.PI / 2);
        return new BeamTransform(rotation,
                new Vector3f(target).mul(length * 0.5f), scale);
    }

    record BeamTransform(Quaternionf rotation, Vector3f translation, Vector3f scale) {}
}
