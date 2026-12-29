package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.mixin.accessor.StructureTemplateAccessor;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.clock.ClockNetworkState;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;

/** Static scenery and playable volume. Challenge identity, rewards and scripts belong to the trial. */
public record ChallengeArenaMap(Identifier structure, BlockPos center, BlockPos playerSpawn, BlockPos targetSpawn,
                                int radius, int height, Access access, List<UUID> testers,
                                Optional<Integer> timeOfDay, Optional<Boolean> raining) {
    public enum Access implements StringRepresentable {
        DRAFT, PREVIEW, TESTING, RELEASED, DISABLED;
        @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }

    public static final Codec<ChallengeArenaMap> CODEC = RecordCodecBuilder.<ChallengeArenaMap>create(i -> i.group(
            Identifier.CODEC.fieldOf("structure").forGetter(ChallengeArenaMap::structure),
            BlockPos.CODEC.fieldOf("center").forGetter(ChallengeArenaMap::center),
            BlockPos.CODEC.optionalFieldOf("player_spawn", new BlockPos(0, 0, 3)).forGetter(ChallengeArenaMap::playerSpawn),
            BlockPos.CODEC.optionalFieldOf("target_spawn", new BlockPos(0, 0, -3)).forGetter(ChallengeArenaMap::targetSpawn),
            Codec.intRange(4, 24).optionalFieldOf("radius", 16).forGetter(ChallengeArenaMap::radius),
            Codec.intRange(4, 48).optionalFieldOf("height", 24).forGetter(ChallengeArenaMap::height),
            StringRepresentable.fromEnum(Access::values).optionalFieldOf("access", Access.PREVIEW).forGetter(ChallengeArenaMap::access),
            UUIDUtil.STRING_CODEC.listOf(0, 256).optionalFieldOf("testers", List.of()).forGetter(ChallengeArenaMap::testers),
            Codec.intRange(0, 23999).optionalFieldOf("time_of_day").forGetter(ChallengeArenaMap::timeOfDay),
            Codec.BOOL.optionalFieldOf("raining").forGetter(ChallengeArenaMap::raining)
    ).apply(i, ChallengeArenaMap::new)).validate(ChallengeArenaMap::validate);

    public ChallengeArenaMap { testers = List.copyOf(testers); }

    /** Cosmetic overrides only. Never change the shared world's clock or weather. */
    void syncEnvironment(ServerPlayer player, boolean restore) {
        var level = player.level();
        timeOfDay.ifPresent(time -> {
            var clock = level.registryAccess().getOrThrow(WorldClocks.OVERWORLD);
            var packet = restore ? level.clockManager().createFullSyncPacket() :
                    new ClientboundSetTimePacket(level.getGameTime(), Map.of(clock, new ClockNetworkState(time, 0, 0)));
            player.connection.send(packet);
        });
        raining.ifPresent(rain -> {
            boolean wet = restore ? level.isRaining() : rain;
            player.connection.send(new ClientboundGameEventPacket(wet ? ClientboundGameEventPacket.START_RAINING
                    : ClientboundGameEventPacket.STOP_RAINING, 0));
            player.connection.send(new ClientboundGameEventPacket(ClientboundGameEventPacket.RAIN_LEVEL_CHANGE,
                    restore ? level.getRainLevel(1) : wet ? 1 : 0));
            player.connection.send(new ClientboundGameEventPacket(ClientboundGameEventPacket.THUNDER_LEVEL_CHANGE,
                    restore ? level.getThunderLevel(1) : 0));
        });
    }

    private DataResult<ChallengeArenaMap> validate() {
        if (center.getX() < radius || center.getZ() < radius || center.getX() > 128 || center.getZ() > 128
                || center.getY() < 1 || center.getY() > 127)
            return DataResult.error(() -> "Arena center must leave space for a floor and the full battle area");
        if (!inside(playerSpawn) || !inside(targetSpawn) || playerSpawn.distSqr(targetSpawn) < 4)
            return DataResult.error(() -> "Arena spawns must be inside the boundary and at least two blocks apart");
        return DataResult.success(this);
    }

    private boolean inside(BlockPos pos) {
        return pos.getX() >= -radius && pos.getX() <= radius && pos.getZ() >= -radius && pos.getZ() <= radius
                && pos.getY() >= 0 && pos.getY() <= height - 2;
    }

    boolean canPreview(UUID player, boolean admin) {
        return switch (access) {
            case DRAFT, DISABLED -> false;
            case PREVIEW, RELEASED -> admin;
            case TESTING -> admin || testers.contains(player);
        };
    }

    AABB bounds(BlockPos origin) {
        return AABB.encapsulatingFullBlocks(origin.offset(-radius, 0, -radius), origin.offset(radius, height - 1, radius));
    }

    StructureTemplate resolve(ServerLevel level) {
        var template = level.getStructureManager().get(structure)
                .orElseThrow(() -> new IllegalArgumentException("Missing arena structure " + structure));
        var size = template.getSize();
        if (size.getX() <= center.getX() + radius || size.getZ() <= center.getZ() + radius
                || size.getX() > center.getX() + 129 || size.getZ() > center.getZ() + 129
                || size.getY() < center.getY() || size.getY() > 128)
            throw new IllegalArgumentException("Invalid size or center for arena " + structure + ": " + size);
        if (((StructureTemplateAccessor) template).reverie$getPalettes().size() != 1)
            throw new IllegalArgumentException("Arena requires a single palette: " + structure);
        return template;
    }

    static Map<Identifier, ChallengeArenaMap> read(ResourceManager manager) {
        var converter = FileToIdConverter.json("challenge_arena");
        var maps = new TreeMap<Identifier, ChallengeArenaMap>();
        for (var entry : converter.listMatchingResources(manager).entrySet()) {
            try (var reader = entry.getValue().openAsReader()) {
                maps.put(converter.fileToId(entry.getKey()), CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader)).getOrThrow());
            } catch (IOException | RuntimeException error) {
                throw new IllegalStateException("Invalid arena " + entry.getKey(), error);
            }
        }
        return Map.copyOf(maps);
    }
}
