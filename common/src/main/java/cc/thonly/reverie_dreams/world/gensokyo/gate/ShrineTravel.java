package cc.thonly.reverie_dreams.world.gensokyo.gate;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.block.decor.shrine.BoundaryStatueBlock;
import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseShrineBlocks;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.dream.DreamTravel;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Optional;

/** Owned by the overworld. A journey belongs to the traveler, never the player who opened the gate. */
public final class ShrineTravel extends SavedData {
    record ReturnPoint(GlobalPos statue, BlockPos exit) {
        static final Codec<ReturnPoint> CODEC = RecordCodecBuilder.create(i -> i.group(
                GlobalPos.CODEC.fieldOf("statue").forGetter(ReturnPoint::statue),
                BlockPos.CODEC.fieldOf("exit").forGetter(ReturnPoint::exit)
        ).apply(i, ReturnPoint::new));
    }

    static final Codec<ShrineTravel> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.unboundedMap(Codec.STRING, ReturnPoint.CODEC).fieldOf("returns").forGetter(s -> Map.copyOf(s.returns)),
            Codec.BOOL.optionalFieldOf("installed", false).forGetter(s -> s.installed),
            Codec.STRING.listOf().optionalFieldOf("crossed", List.of()).forGetter(s -> s.crossed.stream().sorted().toList()),
            Codec.unboundedMap(Codec.STRING, Level.RESOURCE_KEY_CODEC.listOf()).optionalFieldOf("visited", Map.of())
                    .forGetter(s -> Map.copyOf(s.visited))
    ).apply(i, ShrineTravel::new));
    static final SavedDataType<ShrineTravel> TYPE = new SavedDataType<>(ReverieDreams.id("shrine_travel"),
            () -> new ShrineTravel(Map.of(), false, List.of(), Map.of()), CODEC, DataFixTypes.LEVEL);

    private final Map<String, ReturnPoint> returns;
    private final Set<String> crossed;
    private final Map<String, List<ResourceKey<Level>>> visited;
    private boolean installed;

    private ShrineTravel(Map<String, ReturnPoint> returns, boolean installed, List<String> crossed,
                         Map<String, List<ResourceKey<Level>>> visited) {
        this.crossed = new HashSet<>(crossed);
        // An outstanding return point proves a successful crossing in an older save.
        this.crossed.addAll(returns.keySet());
        this.visited = new HashMap<>(visited);
        this.returns = new HashMap<>(returns);
        this.installed = installed;
    }

    public static ShrineTravel of(ServerPlayer player) {
        return player.level().getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    void visit(ServerPlayer player, ResourceKey<Level> dimension) {
        var id = player.getStringUUID();
        var previous = visited.getOrDefault(id, List.of());
        if (previous.contains(dimension)) return;
        var updated = new ArrayList<>(previous);
        updated.add(dimension);
        visited.put(id, List.copyOf(updated));
        setDirty();
    }

    public boolean crossedTorii(ServerPlayer player) {
        return crossed.contains(player.getStringUUID());
    }

    public boolean hasVisited(ServerPlayer player, ResourceKey<Level> dimension) {
        return player.level().dimension().equals(dimension)
                || visited.getOrDefault(player.getStringUUID(), List.of()).contains(dimension)
                || dimension.equals(RDBuiltinLevels.GENSOKYO) && crossedTorii(player);
    }

    public static Optional<BlockPos> shrineLanding(ServerPlayer player, ServerLevel land) {
        var shrine = Torii.hakurei(land);
        if (shrine == null || !land.getWorldBorder().isWithinBounds(shrine.center())) return Optional.empty();
        return DreamTravel.findSafeLanding(player, land, shrine.center().relative(shrine.normal(), 2), 1)
                .map(BlockPos::containing);
    }

    // Don't overwrite builds or repeatedly give out a free statue after someone mines it.
    private boolean ensureStatue(ServerLevel level, Torii shrine) {
        BlockPos pos = shrine.shrineStatue();
        if (installed) return true;
        if (!level.getBlockState(pos).is(RDJapaneseShrineBlocks.BOUNDARY_STATUE.asBlock())) {
            if (!level.isEmptyBlock(pos) || !level.getWorldBorder().isWithinBounds(pos)
                    || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP))
                return false;
            var state = RDJapaneseShrineBlocks.BOUNDARY_STATUE.asBlock().defaultBlockState()
                    .setValue(HorizontalDirectionalBlock.FACING, shrine.normal().getClockWise())
                    .setValue(BoundaryStatueBlock.LIT, true);
            if (!level.setBlock(pos, state, Block.UPDATE_ALL)) return false;
        }
        installed = true;
        setDirty();
        return true;
    }

    boolean enter(ServerPlayer player, ServerLevel land, Torii gate, BlockPos statue, Vec3 approach) {
        var shrine = Torii.hakurei(land);
        if (shrine == null || !land.getWorldBorder().isWithinBounds(shrine.center())) return false;
        var home = (ServerLevel) player.level();
        var exit = gate.center().relative(gate.normal(), gate.distance(approach) < 0 ? -2 : 2);
        var landing = DreamTravel.findSafeLanding(player, land, shrine.center().relative(shrine.normal(), 2), 1);
        if (landing.isEmpty() || !shrine.intact(land) || !ensureStatue(land, shrine)) return false;
        if (!teleport(player, land, landing.get(), shrine.normal().toYRot())) return false;
        crossed.add(player.getStringUUID());
        returns.put(player.getStringUUID(), new ReturnPoint(GlobalPos.of(home.dimension(), statue), exit));
        player.sendSystemMessage(Component.translatable("gate.reverie_dreams.arrival"), false);
        setDirty();
        return true;
    }

    boolean leave(ServerPlayer player, ServerLevel home) {
        var record = returns.get(player.getStringUUID());
        Optional<Vec3> landing = Optional.empty();
        if (record != null && record.statue.dimension().equals(home.dimension())
                && home.getWorldBorder().isWithinBounds(record.statue.pos()) && !home.isOutsideBuildHeight(record.statue.pos())) {
            var state = home.getBlockState(record.statue.pos());
            if (state.is(RDJapaneseShrineBlocks.BOUNDARY_STATUE.asBlock()) && state.getValue(BoundaryStatueBlock.LIT)) {
                landing = DreamTravel.findSafeLanding(player, home, record.exit, 2);
            }
        }
        boolean fallback = landing.isEmpty();
        var respawn = player.getRespawnConfig();
        if (fallback && respawn != null && respawn.respawnData().dimension().equals(Level.OVERWORLD)) {
            var pos = respawn.respawnData().pos();
            landing = respawn.forced() ? DreamTravel.findSafeLanding(player, home, pos, 3)
                    : DreamTravel.findBedExit(player, home, pos);
        }
        if (landing.isEmpty()) landing = DreamTravel.findSafeLanding(player, home, home.getRespawnData().pos(), 8);
        if (landing.isEmpty() || !teleport(player, home, landing.get(), player.getYRot())) return false;
        if (returns.remove(player.getStringUUID()) != null) setDirty();
        if (fallback) player.sendSystemMessage(Component.translatable("gate.reverie_dreams.fallback"), true);
        return true;
    }

    private static boolean teleport(ServerPlayer player, ServerLevel target, Vec3 pos, float yaw) {
        if (!player.teleportTo(target, pos.x, pos.y, pos.z, EnumSet.noneOf(Relative.class), yaw, 0, true)) return false;
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
        player.setPortalCooldown(10);
        return true;
    }
}
