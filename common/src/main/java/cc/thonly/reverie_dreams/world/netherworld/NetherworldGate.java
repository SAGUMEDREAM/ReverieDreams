package cc.thonly.reverie_dreams.world.netherworld;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.dream.DreamTravel;
import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import cc.thonly.reverie_dreams.world.gensokyo.update.StructureRevision;
import dev.architectury.event.events.common.InteractionEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.portal.TeleportTransition;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Optional;

/** Only a deliberate use of one of the two architectural portals transports a player. */
public final class NetherworldGate {
    static final Identifier LANDMARK = ReverieDreams.id("netherworld_barrier");
    public static final BlockPos GATE = new BlockPos(0, 80, 268);
    public static final BlockPos ARRIVAL = GATE.north(6);

    private NetherworldGate() {}

    public static void initialize() {
        InteractionEvent.RIGHT_CLICK_BLOCK.register(NetherworldGate::use);
    }

    record Entrance(BlockPos threshold, Direction outward, BoundingBox bounds) {
        BlockPos landing() {
            return threshold.relative(outward, 9).above(3);
        }

        boolean contains(BlockPos pos) {
            var delta = pos.subtract(threshold);
            int along = outward.getAxis() == Direction.Axis.X ? delta.getZ() : delta.getX();
            int across = outward.getAxis() == Direction.Axis.X ? delta.getX() : delta.getZ();
            return across == 0 && Math.abs(along) <= 1 && delta.getY() >= 0 && delta.getY() <= 37;
        }
    }

    static Optional<Entrance> entrance(ServerLevel level) {
        if (!(level.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator generator)) {
            return Optional.empty();
        }
        for (var anchor : generator.mapData().anchors()) {
            if (!anchor.id().equals(LANDMARK) || anchor.template() == null
                    || anchor.scale() != 1) continue;
            var mirror = Mirror.valueOf(anchor.mirror().toUpperCase(Locale.ROOT));
            var rotation = Rotation.valueOf(anchor.rotation().toUpperCase(Locale.ROOT));
            var metadata = StructureRevision.load(level, anchor.template()).metadata();
            for (var point : metadata.functionPoints()) {
                if (!point.id().equals("barrier")) continue;
                var local = StructureTemplate.transform(point.pos(), mirror, rotation, BlockPos.ZERO);
                var last = new BlockPos(metadata.size()).offset(-1, -1, -1);
                var opposite = StructureTemplate.transform(last, mirror, rotation, BlockPos.ZERO);
                var bounds = BoundingBox.fromCorners(anchor.pos(), anchor.pos().offset(opposite));
                return Optional.of(new Entrance(anchor.pos().offset(local),
                        rotation.rotate(mirror.mirror(Direction.WEST)), bounds));
            }
        }
        return Optional.empty();
    }

    static InteractionResult use(Player user, InteractionHand hand, BlockPos pos, Direction side) {
        if (hand != InteractionHand.MAIN_HAND || user.isSpectator() || !(user instanceof ServerPlayer player)
                || player.blockPosition().distSqr(pos) > 64
                || !player.level().getBlockState(pos).is(RDBlocks.NETHERWORLD_BARRIER.asBlock())) {
            return InteractionResult.PASS;
        }
        var here = (ServerLevel) player.level();
        boolean returning = here.dimension().equals(RDBuiltinLevels.NETHERWORLD);
        if (!isEntrance(here, pos)) return InteractionResult.PASS;
        if (!here.mayInteract(player, pos)) return InteractionResult.FAIL;
        if (player.isOnPortalCooldown() || player.isPassenger() || player.isVehicle() || !player.isAlive()) {
            tell(player, "wait");
            return InteractionResult.SUCCESS_SERVER;
        }
        var server = here.getServer();
        if (!returning) {
            var target = server.getLevel(RDBuiltinLevels.NETHERWORLD);
            if (target != null && target.getChunkSource().getGenerator() instanceof NetherworldChunkGenerator
                    && move(player, target, ARRIVAL, 2, 180)) {
                tell(player, "arrival");
            } else tell(player, "blocked");
        } else {
            var home = GensokyoWorlds.getLevel(server);
            if (home != null && GensokyoWorlds.isGensokyo(home)) {
                var exit = entrance(home).orElse(null);
                if (exit != null && move(player, home, exit.landing(),
                        4, exit.outward.toYRot())) {
                    tell(player, "home");
                    return InteractionResult.SUCCESS_SERVER;
                }
            }
            // The map may have been disabled or its cloud platform removed while the traveler was away.
            var overworld = server.overworld();
            tell(player, move(player, overworld, overworld.getRespawnData().pos(), 8, 0) ? "fallback" : "blocked");
        }
        return InteractionResult.SUCCESS_SERVER;
    }

    public static boolean isEntrance(ServerLevel level, BlockPos pos) {
        if (!level.getBlockState(pos).is(RDBlocks.NETHERWORLD_BARRIER.asBlock())) return false;
        if (level.dimension().equals(RDBuiltinLevels.NETHERWORLD)) {
            return pos.getZ() == GATE.getZ() && Math.abs(pos.getX()) <= 3
                    && pos.getY() >= GATE.getY() && pos.getY() <= GATE.getY() + 5;
        }
        return GensokyoWorlds.isGensokyo(level) && entrance(level).filter(e -> e.contains(pos)).isPresent();
    }

    public static @Nullable TeleportTransition destination(ServerLevel source, Entity entity, BlockPos pos) {
        if (entity instanceof Player || !entity.isAlive() || !isEntrance(source, pos)) return null;
        var server = source.getServer();
        if (!source.dimension().equals(RDBuiltinLevels.NETHERWORLD)) {
            var target = server.getLevel(RDBuiltinLevels.NETHERWORLD);
            return target != null && target.getChunkSource().getGenerator() instanceof NetherworldChunkGenerator
                    ? transition(entity, target, ARRIVAL, 2, 180) : null;
        }
        var home = GensokyoWorlds.getLevel(server);
        if (home != null && GensokyoWorlds.isGensokyo(home)) {
            var exit = entrance(home).orElse(null);
            if (exit != null) {
                var result = transition(entity, home, exit.landing(), 4, exit.outward.toYRot());
                if (result != null) return result;
            }
        }
        var overworld = server.overworld();
        return transition(entity, overworld, overworld.getRespawnData().pos(), 8, 0);
    }

    private static @Nullable TeleportTransition transition(Entity entity, ServerLevel target,
                                                           BlockPos around, int radius, float yaw) {
        return DreamTravel.findSafeLanding(entity, target, around, radius)
                .map(p -> new TeleportTransition(target, p, Vec3.ZERO, yaw, 0, traveler -> {
                    traveler.fallDistance = 0;
                    traveler.setPortalCooldown(60);
                    traveler.placePortalTicket(BlockPos.containing(p));
                })).orElse(null);
    }

    private static boolean move(ServerPlayer player, ServerLevel target, BlockPos around, int radius, float yaw) {
        var p = DreamTravel.findSafeLanding(player, target, around, radius).orElse(null);
        if (p == null || !player.teleportTo(target, p.x, p.y, p.z, EnumSet.noneOf(Relative.class), yaw, 0, true)) {
            return false;
        }
        player.fallDistance = 0;
        player.setDeltaMovement(Vec3.ZERO);
        player.setPortalCooldown(60);
        return true;
    }

    static void tell(ServerPlayer player, String key, Object... args) {
        player.sendSystemMessage(Component.translatable("netherworld.reverie_dreams." + key, args), true);
    }
}
