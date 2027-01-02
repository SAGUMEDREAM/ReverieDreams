package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.data.npc.NPCRoleType;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviderKeys;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoResidentSites;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.Optional;

/** A character's authored station, independent of quests and companion behaviour. */
public record ResidentCharacter(ResourceKey<NPCRoleType> character, Identifier anchor,
                                BlockPos offset, int walkRadius, float yaw, Optional<BlockPos> walkExtents,
                                String ysmModel, ResourceKey<Level> dimension, ResidentAvailability availability) {
    public static final Codec<ResidentCharacter> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceKey.codec(BuiltInRegistryProviderKeys.NPC_ROLE_TYPE).fieldOf("character").forGetter(ResidentCharacter::character),
            Identifier.CODEC.fieldOf("anchor").forGetter(ResidentCharacter::anchor),
            BlockPos.CODEC.fieldOf("offset").forGetter(ResidentCharacter::offset),
            Codec.intRange(0, 8).fieldOf("walk_radius").forGetter(ResidentCharacter::walkRadius),
            Codec.floatRange(-180, 180).fieldOf("yaw").forGetter(ResidentCharacter::yaw),
            BlockPos.CODEC.optionalFieldOf("walk_extents").forGetter(ResidentCharacter::walkExtents),
            ResidentYsmModel.CODEC.optionalFieldOf("ysm_model", "").forGetter(ResidentCharacter::ysmModel),
            ResourceKey.codec(Registries.DIMENSION).optionalFieldOf("dimension", RDBuiltinLevels.GENSOKYO).forGetter(ResidentCharacter::dimension),
            ResidentAvailability.CODEC.optionalFieldOf("availability", ResidentAvailability.ALWAYS).forGetter(ResidentCharacter::availability)
    ).apply(i, ResidentCharacter::new));

    public ResidentCharacter(ResourceKey<NPCRoleType> character, Identifier anchor, BlockPos offset, int walkRadius,
                             float yaw, Optional<BlockPos> walkExtents, String ysmModel, ResourceKey<Level> dimension) {
        this(character, anchor, offset, walkRadius, yaw, walkExtents, ysmModel, dimension, ResidentAvailability.ALWAYS);
    }

    public ResidentCharacter(ResourceKey<NPCRoleType> character, Identifier anchor, BlockPos offset, int walkRadius,
                             float yaw, Optional<BlockPos> walkExtents, String ysmModel) {
        this(character, anchor, offset, walkRadius, yaw, walkExtents, ysmModel, RDBuiltinLevels.GENSOKYO);
    }

    public ResidentCharacter(ResourceKey<NPCRoleType> character, Identifier anchor, BlockPos offset, int walkRadius, float yaw, Optional<BlockPos> walkExtents) {
        this(character, anchor, offset, walkRadius, yaw, walkExtents, "");
    }

    public ResidentCharacter {
        if (!RDBuiltinLevels.GENSOKYO.equals(dimension) && !RDBuiltinLevels.THE_MOON.equals(dimension)
                && !RDBuiltinLevels.NETHERWORLD.equals(dimension) && !RDBuiltinLevels.HEAVEN.equals(dimension)
                && !RDBuiltinLevels.DREAM_WORLD.equals(dimension))
            throw new IllegalArgumentException("Unsupported character station dimension: " + dimension);
        if (!ResidentYsmModel.isValid(ysmModel)) throw new IllegalArgumentException("Invalid ysm_model");
        if (!character.isFor(BuiltInRegistryProviderKeys.NPC_ROLE_TYPE))
            throw new IllegalArgumentException("Character key is not an NPC role: " + character);
        offset = offset.immutable();
        walkExtents = walkExtents.map(BlockPos::immutable);
        walkExtents.ifPresent(extent -> {
            if (extent.getY() != 0 || extent.getX() < 0 || extent.getZ() < 0
                    || extent.getX() > walkRadius || extent.getZ() > walkRadius)
                throw new IllegalArgumentException("Walk extents exceed station radius");
        });
        if (GensokyoResidentSites.waterline(anchor).isPresent() && (walkRadius != 0 || !dimension.equals(RDBuiltinLevels.GENSOKYO)))
            throw new IllegalArgumentException("Waterline meetings must be stationary in Gensokyo: " + anchor);
    }

    public ResidentCharacter(ResourceKey<NPCRoleType> character, Identifier anchor, BlockPos offset, int walkRadius, float yaw) {
        this(character, anchor, offset, walkRadius, yaw, Optional.empty());
    }

    public NPCRoleType role() {
        var role = BuiltInRegistryProviders.NPC_ROLE_TYPE.findValue(character.identifier()).orElse(null);
        if (role == null) throw new IllegalStateException("Unknown resident character " + character.identifier());
        return role;
    }
}
