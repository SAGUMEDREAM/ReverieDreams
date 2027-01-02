package cc.thonly.reverie_dreams.polymer.entity;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.data.skin.SkinType;
import cc.thonly.reverie_dreams.entity.HumanEntity;
import cc.thonly.reverie_dreams.entity.Lunarian;
import cc.thonly.reverie_dreams.entity.MoonbowMerchant;
import cc.thonly.reverie_dreams.entity.OldCapitalResident;
import cc.thonly.reverie_dreams.mixin.accessor.AvatarAccessor;
import cc.thonly.reverie_dreams.mixin.accessor.MannequinAccessor;
import cc.thonly.reverie_dreams.polymer.ResourcePackGenerator;
import cc.thonly.reverie_dreams.polymer.mixin.MannequinDataAccessor;
import cc.thonly.reverie_dreams.registry.content.skin.MobSkinTypes;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentEntity;
import cc.thonly.reverie_dreams.world.heaven.HeavenDweller;
import cc.thonly.reverie_dreams.world.heaven.HeavenGo;
import com.google.common.collect.ImmutableMultimap;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import com.mojang.datafixers.util.Pair;
import eu.pb4.polymer.core.api.entity.PolymerEntity;
import eu.pb4.polymer.core.api.entity.PolymerEntityUtils;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.core.ClientAsset;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAnimatePacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerPlayerConnection;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

/** Vanilla mannequins can use a resource-pack skin directly, without a player-list entry. */
public final class ResidentImpl implements PolymerEntity {
    private final Mob source;
    private Object appearance;
    private Property texture;
    private volatile ResolvableProfile profile;
    private HeavenFishingLine fishingLine;

    public ResidentImpl(Mob source) {
        this.source = source;
    }

    @Override
    public EntityType<?> getPolymerEntityType(PacketContext context) {
        return source instanceof ResidentEntity resident && !resident.isCharacter()
                ? EntityType.VILLAGER : EntityType.MANNEQUIN;
    }

    @Override
    public void onBeforeSpawnPacket(ServerPlayer player, Consumer<Packet<?>> sender) {
        updateProfile();
    }

    @Override
    public void beforeEntityTrackerTick(Set<ServerPlayerConnection> listeners) {
        if (source instanceof HeavenDweller walker) updateActivity(walker, listeners);
        if (!listeners.isEmpty()) {
            Property previous = texture;
            updateProfile();
            if (previous != texture) {
                PolymerEntityUtils.refreshEntity(source);
            }
        }
    }

    private static boolean fishing(HeavenDweller walker) {
        return walker.activity() == HeavenDweller.Activity.FISH && walker.getMainHandItem().is(Items.FISHING_ROD);
    }

    private void updateActivity(HeavenDweller walker, Set<ServerPlayerConnection> listeners) {
        boolean visible = !listeners.isEmpty() && walker.isAlive() && !walker.isInvisible();
        if (visible && fishing(walker)) {
            if (fishingLine == null && walker.activityTicks() > walker.getType().updateInterval()) {
                // A mannequin keeps the last walking direction as its body yaw when it stops.
                // After the final movement packet, spawn it once facing the cast. New viewers
                // already get this pose in their initial spawn packet.
                PolymerEntityUtils.refreshEntity(walker);
                fishingLine = new HeavenFishingLine(walker);
            }
        } else if (fishingLine != null) {
            fishingLine.destroy();
            fishingLine = null;
        }
        if (!visible) return;
        int elapsed = walker.activityTicks();
        boolean gesture = switch (walker.activity()) {
            case GO -> HeavenGo.gestureOffset(walker.site(), elapsed) == 0;
            case CHAT -> walker.chatGestureOffset() == 0;
            case PICK -> elapsed == HeavenDweller.PICK_TICKS - 5;
            default -> false;
        };
        if (gesture) {
            var swing = new ClientboundAnimatePacket(walker, ClientboundAnimatePacket.SWING_MAIN_HAND);
            for (var listener : listeners) listener.send(swing);
        }
    }

    @Override
    public List<Pair<EquipmentSlot, ItemStack>> getPolymerVisibleEquipment(
            List<Pair<EquipmentSlot, ItemStack>> items, ServerPlayer player) {
        if (!(source instanceof HeavenDweller walker) || !fishing(walker)) return items;
        return items.stream().map(pair -> {
            if (pair.getFirst() != EquipmentSlot.MAINHAND || !pair.getSecond().is(Items.FISHING_ROD)) return pair;
            var rod = pair.getSecond().copy();
            rod.set(DataComponents.ITEM_MODEL, ResourcePackGenerator.CAST_ROD);
            return Pair.of(EquipmentSlot.MAINHAND, rod);
        }).toList();
    }

    // Resolve signed skins on the server thread, never in the packet encoder.
    private void updateProfile() {
        Object next = switch (source) {
            case OldCapitalResident resident -> resident.kimono();
            case Lunarian resident -> resident.outfit();
            case HeavenDweller resident -> resident.site();
            case HumanEntity human -> human.getSkinType();
            case MoonbowMerchant merchant -> merchant.getSkinType();
            case ResidentEntity resident -> resident.isCharacter() ? resident.characterSkin() : null;
            default -> throw new IllegalStateException("Unsupported resident " + source.getType());
        };
        Property resolved = next instanceof SkinType skin && !MobSkinTypes.HUMAN_VARIANTS.contains(skin)
                ? skin.getProperty() : null;
        if (Objects.equals(next, appearance) && resolved == texture) return;
        texture = resolved;
        if (next instanceof SkinType skin) {
            if (MobSkinTypes.HUMAN_VARIANTS.contains(skin)) {
                profile = localSkin(skin.getTexture(), skin.isSlim());
            } else {
                // Custom and protected character skins retain the existing signed-property path.
                profile = ResolvableProfile.createResolved(new GameProfile(source.getUUID(), "",
                        new PropertyMap(ImmutableMultimap.of("textures", texture))));
            }
        } else if (next instanceof HeavenDweller.Site site) {
            profile = localSkin(site.texture, true);
        } else if (next instanceof Integer index) {
            String path = source instanceof OldCapitalResident
                    ? String.format(Locale.ROOT, "entity/old_capital/kimono_%02d", index + 1)
                    : "entity/lunarian/" + Lunarian.Profession.values()[index / 4].key() + "_" + index % 4;
            profile = localSkin(ReverieDreams.id(path), true);
        } else {
            profile = null;
        }
        appearance = next;
    }

    static ResolvableProfile localSkin(Identifier id, boolean slim) {
        var patch = new PlayerSkin.Patch(Optional.of(new ClientAsset.ResourceTexture(id)),
                Optional.empty(), Optional.empty(), Optional.of(slim ? PlayerModelType.SLIM : PlayerModelType.WIDE));
        // A patch-only profile is static. Vanilla's public profile factories all drop the patch.
        var tag = PlayerSkin.Patch.MAP_CODEC.codec().encodeStart(NbtOps.INSTANCE, patch).getOrThrow();
        return ResolvableProfile.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
    }

    @Override
    public void modifyRawTrackedData(List<SynchedEntityData.DataValue<?>> data, ServerPlayer player, boolean initial) {
        int firstAvatarField = AvatarAccessor.getPlayerMainHand().id();
        boolean changed = data.removeIf(value -> value.id() >= firstAvatarField);
        var current = profile;
        if (current == null || !initial && !changed) return;
        data.add(SynchedEntityData.DataValue.create(MannequinDataAccessor.profile(), current));
        if (initial) {
            data.add(SynchedEntityData.DataValue.create(MannequinDataAccessor.description(), Optional.empty()));
            data.add(SynchedEntityData.DataValue.create(AvatarAccessor.getPlayerModelParts(), MannequinAccessor.getAllLayers()));
            data.add(SynchedEntityData.DataValue.create(AvatarAccessor.getPlayerMainHand(), source.getMainArm()));
        }
    }
}
