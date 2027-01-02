package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.world.RDBuiltInGameRules;
import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class ResidentStation extends SavedData {
    public record Site(Identifier role, BlockPos position) {
        static final Codec<Site> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Identifier.CODEC.fieldOf("role").forGetter(Site::role),
                BlockPos.CODEC.fieldOf("position").forGetter(Site::position)
        ).apply(instance, Site::new));
        public Site { position = position.immutable(); }
    }
    private static final Codec<ResidentStation> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BlockPos.CODEC.optionalFieldOf("site").forGetter(station -> Optional.<BlockPos>empty()),
            Codec.unboundedMap(Identifier.CODEC, Site.CODEC).optionalFieldOf("sites", Map.of()).forGetter(station -> station.sites),
            Identifier.CODEC.listOf().optionalFieldOf("disabled_characters", List.of()).forGetter(station -> station.disabled.stream().sorted().toList())
    ).apply(instance, (legacy, sites, disabled) -> {
        var station = new ResidentStation();
        station.sites.putAll(sites);
        station.disabled.addAll(disabled);
        legacy.ifPresent(pos -> station.sites.putIfAbsent(ResidentDefinition.PROTOTYPE, new Site(ResidentDefinition.PROTOTYPE, pos)));
        return station;
    }));
    private static final SavedDataType<ResidentStation> TYPE = new SavedDataType<>(
            ReverieDreams.id("npc_prototype_station"), ResidentStation::new, CODEC, DataFixTypes.LEVEL);
    private final Map<Identifier, Site> sites = new HashMap<>();
    // Loaded, temporary destinations only. The saved station map stays authoritative at home.
    private final Map<Identifier, Site> visits = new HashMap<>();
    private final Set<Identifier> disabled = new HashSet<>();

    static boolean disabled(ServerLevel level, Identifier id) {
        var data = level.getDataStorage().get(TYPE);
        return data != null && data.disabled.contains(id);
    }

    static void installCharacter(ServerLevel level, Identifier id, BlockPos position) {
        var data = level.getDataStorage().computeIfAbsent(TYPE);
        var previous = data.sites.get(id);
        if (previous != null) {
            if (previous.role().equals(id) && !previous.position().equals(position)) {
                if (data.sites.entrySet().stream().anyMatch(entry -> !entry.getKey().equals(id)
                        && entry.getValue().position().equals(position))) return;
                data.sites.put(id, new Site(id, position));
                data.setDirty();
                if (level.getEntity(instanceId(level, id)) instanceof ResidentEntity entity) {
                    entity.getNavigation().stop();
                    entity.setDeltaMovement(Vec3.ZERO);
                    var character = ResidentCharacters.get(id);
                    entity.setPos(character == null ? Vec3.atBottomCenterOf(position) : ResidentCharacters.position(character, position));
                }
            }
            return;
        }
        if (data.sites.size() >= 256 || data.disabled.contains(id)
                || data.sites.values().stream().anyMatch(site -> site.position().equals(position))) return;
        if (data.sites.putIfAbsent(id, new Site(id, position)) == null) data.setDirty();
    }

    public static Map<Identifier, Site> sites(ServerLevel level) {
        var station = level.getDataStorage().get(TYPE);
        if (station == null) return Map.of();
        if (station.visits.isEmpty()) return Map.copyOf(station.sites);
        var active = new HashMap<>(station.sites);
        active.putAll(station.visits);
        return Map.copyOf(active);
    }
    static boolean visiting(ServerLevel level, Identifier id) {
        var data = level.getDataStorage().get(TYPE);
        return data != null && data.visits.containsKey(id);
    }
    static void visit(ServerLevel level, Identifier id, BlockPos destination) {
        if (destination == null && !visiting(level, id)) return;
        var data = level.getDataStorage().computeIfAbsent(TYPE);
        var home = data.sites.get(id);
        if (home != null && !home.role().equals(id)) return;
        if (destination == null) {
            data.visits.remove(id);
        } else {
            var next = new Site(id, destination);
            if (next.equals(data.visits.put(id, next))) return;
        }
        // Let ensureResident use the original UUID in the loaded destination. Never load the
        // temple/shop just to send a visitor back when the shift ends.
        if (level.getEntity(instanceId(level, id)) instanceof ResidentEntity entity) entity.discard();
    }
    static Site activeSite(ServerLevel level, Identifier id) {
        var data = level.getDataStorage().get(TYPE);
        return data == null ? null : data.visits.getOrDefault(id, data.sites.get(id));
    }
    public static BlockPos site(ServerLevel level) { return site(level, ResidentDefinition.PROTOTYPE); }
    public static BlockPos site(ServerLevel level, Identifier id) {
        var site = activeSite(level, id);
        return site == null ? null : site.position();
    }
    public static ResidentDefinition definition(ServerLevel level, Identifier id) {
        var data = level.getDataStorage().get(TYPE);
        var site = data == null ? null : data.sites.get(id);
        return site == null ? null : ResidentDefinition.get(site.role());
    }
    public static UUID instanceId(ServerLevel level) { return instanceId(level, ResidentDefinition.PROTOTYPE); }
    public static UUID instanceId(ServerLevel level, Identifier id) {
        return UUID.nameUUIDFromBytes((level.dimension().identifier() + "|" + id).getBytes(StandardCharsets.UTF_8));
    }
    public static boolean place(ServerLevel level, BlockPos pos) {
        return place(level, ResidentDefinition.PROTOTYPE, ResidentDefinition.PROTOTYPE, pos);
    }
    public static boolean place(ServerLevel level, Identifier id, Identifier role, BlockPos pos) {
        var definition = ResidentDefinition.get(role);
        var existing = sites(level);
        if (definition == null || existing.containsKey(id) || existing.size() >= 256
                || existing.values().stream().anyMatch(site -> site.position().equals(pos))
                || landing(level, pos) == null || landing(level, pos.offset(definition.visitOffset())) == null) return false;
        var station = level.getDataStorage().computeIfAbsent(TYPE);
        station.sites.put(id, new Site(role, pos));
        station.setDirty();
        ensureResident(level);
        return true;
    }
    public static boolean remove(ServerLevel level) { return remove(level, ResidentDefinition.PROTOTYPE); }
    public static boolean remove(ServerLevel level, Identifier id) {
        var station = level.getDataStorage().get(TYPE);
        if (station == null) return false;
        var visit = station.visits.remove(id);
        if (station.sites.remove(id) == null && visit == null) return false;
        if (ResidentCharacters.get(id) != null) station.disabled.add(id);
        station.setDirty();
        if (level.getEntity(instanceId(level, id)) instanceof ResidentEntity entity) entity.discard();
        return true;
    }
    public static void ensureResident(ServerLevel level) {
        if (!level.getGameRules().get(RDBuiltInGameRules.DO_GENSOKYO_NPCS.value())) return;
        ResidentCharacters.install(level);
        for (var entry : sites(level).entrySet()) ensureResident(level, entry.getKey(), entry.getValue());
    }
    private static void ensureResident(ServerLevel level, Identifier id, Site site) {
        var definition = ResidentDefinition.get(site.role());
        var character = ResidentCharacters.get(site.role());
        if ((definition == null && character == null) || level.getEntity(instanceId(level, id)) != null) return;
        if (character != null && (!ResidentCharacters.belongsTo(level, character)
                || !character.availability().active(level))) return;
        int radius = (character != null ? character.walkRadius() : definition.walkRadius()) + 1;
        var home = site.position();
        for (int x = (home.getX() - radius) >> 4; x <= (home.getX() + radius) >> 4; x++) {
            for (int z = (home.getZ() - radius) >> 4; z <= (home.getZ() + radius) >> 4; z++) {
                var chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null || !level.areEntitiesLoaded(chunk.getPos().pack())) return;
            }
        }
        Vec3 position = character != null ? (ResidentCharacters.safe(level, character, home, null)
                ? ResidentCharacters.position(character, home) : null) : landing(level, home);
        if (position == null) return;
        var entity = RDEntityTypes.GENSOKYO_NPC.get().create(level, EntitySpawnReason.MOB_SUMMONED);
        if (entity == null) return;
        if (character != null) {
            entity.bindCharacter(instanceId(level, id), id, character);
            entity.setYRot(character.yaw());
            entity.setYBodyRot(character.yaw());
            entity.setYHeadRot(character.yaw());
        } else entity.bind(instanceId(level, id), id, definition);
        entity.setPos(position);
        level.addFreshEntity(entity);
    }
    static Vec3 landing(ServerLevel level, BlockPos pos) {
        if (level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos)) return null;
        return DismountHelper.findSafeDismountLocation(RDEntityTypes.GENSOKYO_NPC.get(), level, pos, true);
    }
    static boolean contains(BlockPos site, BlockPos position, int radius) {
        return Math.abs((long) site.getX() - position.getX()) <= radius
                && Math.abs((long) site.getZ() - position.getZ()) <= radius
                && Math.abs((long) site.getY() - position.getY()) <= 1;
    }
}
