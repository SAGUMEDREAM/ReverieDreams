package cc.thonly.reverie_dreams.command.service;

import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import cc.thonly.reverie_dreams.command.CommandService;
import cc.thonly.reverie_dreams.data.gensokyo.GensokyoLandmark;
import cc.thonly.reverie_dreams.registry.content.GensokyoLandmarkKeys;
import cc.thonly.reverie_dreams.registry.content.GensokyoLandmarks;
import cc.thonly.reverie_dreams.util.command.FilteredSuggestions;
import cc.thonly.reverie_dreams.util.command.PermissionPredicates;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.UUID;
import java.util.ArrayList;
import java.util.concurrent.CompletableFuture;
import cc.thonly.reverie_dreams.server.DelayedTask;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkLoads;
import net.minecraft.world.level.ChunkPos;
import org.slf4j.LoggerFactory;

/**
 * Teleports the executing player to a registered Gensokyo landmark.
 *
 * <p>The destination column is generated first so the search sees real blocks
 * (structures and trees are placed after the surface pass). Landing positions
 * require two air blocks above a sturdy, non-hazardous floor; when the exact
 * landmark column is occupied by a building, water or a tree, nearby columns
 * are tried in expanding rings. If none is safe, the highest block in the
 * landmark column is used as a last resort.</p>
 */
public final class TeleportLandmarkCommandService implements CommandService {
    private static final int SEARCH_RADIUS = 8;
    private static final int MAX_DESCENT = 32;
    private static final Map<UUID, Request> PENDING = new HashMap<>();

    private static final class Request {
        final CommandSourceStack source;
        final ServerPlayer player;
        final ServerLevel target;
        final GensokyoLandmark landmark;
        final GensokyoChunkLoads loads;
        final ResourceKey<Level> origin;
        CompletableFuture<?> ready;
        final long deadline = System.nanoTime() + 120_000_000_000L;
        boolean closed;
        Request(CommandSourceStack source, ServerPlayer player, ServerLevel target, GensokyoLandmark landmark) {
            this.source=source; this.player=player; this.target=target; this.landmark=landmark;
            this.origin=player.level().dimension(); this.loads=new GensokyoChunkLoads(target);
        }
        void close() {
            if (closed) return;
            closed=true;
            loads.close();
            PENDING.remove(player.getUUID(), this);
        }
        void poll() {
            if (closed) return;
            if (player.hasDisconnected() || !player.isAlive() || !player.level().dimension().equals(origin)) { close(); return; }
            if (System.nanoTime() >= deadline) { source.sendFailure(Component.translatable("command.touhou.teleport.timeout")); close(); return; }
            if (!ready.isDone()) { DelayedTask.create(source.getServer(), 1, this::poll); return; }
            try {
                ready.join();
                perform(source, player, target, landmark);
            } catch (Exception failure) {
                source.sendFailure(Component.translatable("command.touhou.teleport.failed"));
                LoggerFactory.getLogger(TeleportLandmarkCommandService.class).warn("Landmark loading failed", failure);
            } finally { close(); }
        }
    }

    public static void stopped(MinecraftServer server) {
        for (var request : List.copyOf(PENDING.values()))
            if (request.source.getServer() == server) request.close();
    }

    private static final SuggestionProvider<CommandSourceStack> LANDMARK_SUGGESTIONS =
            (context, builder) -> {
                for (Map.Entry<Identifier, GensokyoLandmark> entry : GensokyoLandmarks.sortedEntries()) {
                    FilteredSuggestions.resource(builder,entry.getKey());
                }
                return builder.buildFuture();
            };

    @Override
    public LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("teleport")
                .requires(PermissionPredicates.isGameMasters())
                .then(Commands.argument("id", IdentifierArgument.id())
                        .suggests(LANDMARK_SUGGESTIONS)
                        .executes(this::execute)
                );
    }

    private int execute(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.translatable("command.touhou.teleport.not_player"));
            return 0;
        }

        ServerLevel gensokyo = GensokyoWorlds.getLevel(source.getServer());
        if (gensokyo == null) {
            source.sendFailure(Component.translatable("command.touhou.teleport.no_level"));
            return 0;
        }

        Identifier requested = IdentifierArgument.getId(context, "id");
        GensokyoLandmark landmark = GensokyoLandmarks.get(requested).orElse(null);
        if (landmark == null) {
            source.sendFailure(Component.translatable("command.touhou.teleport.unknown", requested.toString()));
            return 0;
        }

        Request previous = PENDING.get(player.getUUID());
        if (previous != null) previous.close();
        Request request = new Request(source, player, gensokyo, landmark);
        PENDING.put(player.getUUID(), request);
        source.sendSuccess(() -> Component.translatable("command.touhou.teleport.loading", landmark.displayName()), false);
        try {
            var futures = new ArrayList<CompletableFuture<?>>();
            futures.add(((GensokyoChunkGenerator) gensokyo.getChunkSource().getGenerator()).prepareAuthoredStructures(gensokyo));
            for (int x=(landmark.x()-SEARCH_RADIUS)>>4; x<=((landmark.x()+SEARCH_RADIUS)>>4); x++)
                for (int z=(landmark.z()-SEARCH_RADIUS)>>4; z<=((landmark.z()+SEARCH_RADIUS)>>4); z++)
                    futures.add(request.loads.load(new ChunkPos(x,z)));
            request.ready = CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new));
            request.poll();
        } catch (Exception failure) {
            request.close();
            source.sendFailure(Component.translatable("command.touhou.teleport.failed"));
            return 0;
        }
        return 1;
    }

    private static int perform(CommandSourceStack source, ServerPlayer player, ServerLevel gensokyo, GensokyoLandmark landmark) {
        BlockPos landing = findLanding(gensokyo, landmark);
        if (landing == null) {
            source.sendFailure(Component.translatable(
                    "command.touhou.teleport.no_safe_position", landmark.displayName()));
            return 0;
        }

        if (player.isPassenger()) {
            player.stopRiding();
        }
        player.fallDistance = 0;
        player.setDeltaMovement(Vec3.ZERO);
        boolean teleported = player.teleportTo(
                gensokyo,
                landing.getX() + 0.5D, landing.getY(), landing.getZ() + 0.5D,
                EnumSet.noneOf(Relative.class),
                player.getYRot(), player.getXRot(), true
        );
        if (!teleported) {
            source.sendFailure(Component.translatable("command.touhou.teleport.failed"));
            return 0;
        }

        // The installer may have been idle outside this dimension; protect the first view immediately.
        ((GensokyoChunkGenerator) gensokyo.getChunkSource().getGenerator()).generationPriority().players(
                gensokyo.players().stream().mapToLong(p -> p.chunkPosition().pack()).toArray(),
                source.getServer().getPlayerList().getViewDistance() + 2);

        source.sendSuccess(() -> Component.translatable(
                "command.touhou.teleport.success",
                landmark.displayName(),
                landing.getX(), landing.getY(), landing.getZ()
        ), true);
        return 1;
    }

    /** Closest-first ring search around the landmark centre. */
    private static BlockPos findLanding(ServerLevel level, GensokyoLandmark landmark) {
        int centerX=landmark.x(),centerZ=landmark.z();
        boolean pathCenter = GensokyoLandmarks.get(GensokyoLandmarkKeys.ROAD_OF_RETHINKING.identifier())
                .filter(landmark::equals).isPresent();
        Integer targetY=landmark.seaLevelOffset().map(offset->Math.addExact(
                ((GensokyoChunkGenerator)level.getChunkSource().getGenerator()).mapData().seaLevel(),offset)).orElse(null);
        for (int radius = 0; radius <= SEARCH_RADIUS; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) {
                        continue;
                    }
                    BlockPos landing = landingInColumn(level, centerX + dx, centerZ + dz, targetY, pathCenter && radius == 0);
                    if (landing != null) {
                        return landing;
                    }
                }
            }
        }
        return targetY==null?topOfLandmarkColumn(level, centerX, centerZ):null;
    }

    private static BlockPos topOfLandmarkColumn(ServerLevel level, int x, int z) {
        // WORLD_SURFACE includes leaves and structures that the safe search may skip.
        int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        if (y > level.getMaxY() - 2 || level.getBlockState(new BlockPos(x, y - 1, z)).isAir()) {
            return null;
        }
        return new BlockPos(x, y, z);
    }

    private static BlockPos landingInColumn(ServerLevel level, int x, int z, Integer targetY, boolean pathCenter) {
        // All search columns were requested asynchronously and remain ticketed.
        if (level.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) return null;
        int top = targetY==null?level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z):Math.min(level.getMaxY()-1,targetY+8);
        int bottom = Math.max(level.getMinY(), targetY==null?top-MAX_DESCENT:targetY-8);
        for (int y = top; y >= bottom; y--) {
            BlockPos candidate = new BlockPos(x, y, z);
            if (isSafeLanding(level, candidate, pathCenter)) {
                return candidate;
            }
        }
        return null;
    }

    private static boolean isSafeLanding(ServerLevel level, BlockPos pos, boolean pathCenter) {
        if (!level.getFluidState(pos).isEmpty() || !level.getBlockState(pos).isAir()) {
            return false;
        }
        // Two blocks of head room, nothing that would suffocate the player.
        if (!level.getBlockState(pos.above()).isAir()) {
            return false;
        }
        BlockPos below = pos.below();
        BlockState ground = level.getBlockState(below);
        if (ground.isAir() || !ground.getFluidState().isEmpty()) {
            return false;
        }
        // The path has a full footprint but its top is one pixel below a sturdy block face.
        if (!(pathCenter && ground.is(Blocks.DIRT_PATH)) && !ground.isFaceSturdy(level, below, Direction.UP)) {
            return false;
        }
        return !ground.is(Blocks.MAGMA_BLOCK)
                && !ground.is(Blocks.CACTUS)
                && !ground.is(Blocks.POWDER_SNOW)
                && !ground.is(Blocks.CAMPFIRE)
                && !ground.is(Blocks.SOUL_CAMPFIRE);
    }
}
