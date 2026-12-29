package cc.thonly.reverie_dreams.polymer.entity;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.data.skin.SkinType;
import cc.thonly.reverie_dreams.entity.HumanEntity;
import cc.thonly.reverie_dreams.entity.Lunarian;
import cc.thonly.reverie_dreams.entity.OldCapitalResident;
import cc.thonly.reverie_dreams.mixin.accessor.AvatarAccessor;
import cc.thonly.reverie_dreams.mixin.accessor.MannequinAccessor;
import cc.thonly.reverie_dreams.polymer.mixin.MannequinDataAccessor;
import cc.thonly.reverie_dreams.registry.content.skin.MobSkinTypes;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentEntity;
import com.google.common.collect.ImmutableMultimap;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.PropertyMap;
import eu.pb4.polymer.core.api.entity.PolymerEntity;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.minecraft.core.ClientAsset;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerPlayerConnection;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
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
    private volatile ResolvableProfile profile;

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
        if (!listeners.isEmpty()) updateProfile();
    }

    // Resolve signed skins on the server thread, never in the packet encoder.
    private void updateProfile() {
        Object next = switch (source) {
            case OldCapitalResident resident -> resident.kimono();
            case Lunarian resident -> resident.outfit();
            case HumanEntity human -> human.getSkinType();
            case ResidentEntity resident -> resident.isCharacter() ? resident.characterSkin() : null;
            default -> throw new IllegalStateException("Unsupported resident " + source.getType());
        };
        if (Objects.equals(next, appearance)) return;
        if (next instanceof SkinType skin) {
            if (MobSkinTypes.HUMAN_VARIANTS.contains(skin)) {
                profile = localSkin(skin.getTexture(), skin.isSlim());
            } else {
                // Custom and protected character skins retain the existing signed-property path.
                profile = ResolvableProfile.createResolved(new GameProfile(source.getUUID(), "",
                        new PropertyMap(ImmutableMultimap.of("textures", skin.getProperty()))));
            }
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
