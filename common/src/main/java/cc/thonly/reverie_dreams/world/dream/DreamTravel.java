package cc.thonly.reverie_dreams.world.dream;

import cc.thonly.reverie_dreams.data.accessory.KeepsakeTimers;

import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentQuest;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentQuestEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.Optional;

/** Normal dream travel; the entry bed is separate from the spool's bed inside the dream. */
public final class DreamTravel {
    private static final int[] HEIGHT_OFFSETS = {0, 1, -1, 2, -2};

    public static boolean canDream(Level level) {
        return level.dimension().equals(Level.OVERWORLD) || GensokyoWorlds.isGensokyo(level);
    }

    public static boolean enterFromCushion(ServerPlayer player) {
        return enter(player, player.blockPosition(), true);
    }

    public static boolean enter(ServerPlayer player, BlockPos entryBed) {
        return enter(player, entryBed, false);
    }

    private static boolean enter(ServerPlayer player, BlockPos entryBed, boolean portable) {
        if (!canDream(player.level())) return false;
        ServerLevel dream = player.level().getServer().getLevel(RDBuiltinLevels.DREAM_WORLD);
        if (dream == null) return stationBlocked(player);
        Optional<BlockPos> arrival = DreamStationAccess.findArrival(dream);
        if (arrival.isEmpty()) return stationBlocked(player);
        Vec3 destination = Vec3.atBottomCenterOf(arrival.get());
        if (!isSafe(player, dream, destination)) return stationBlocked(player);
        GlobalPos entry = GlobalPos.of(player.level().dimension(), entryBed.immutable());
        if (!teleport(player, dream, destination)) return false;
        KeepsakeTimers.of(player).portableDream = portable;
        ((DreamSleepAnchor) player).reverie_dreams$setDreamEntryBed(entry);
        player.sendOverlayMessage(Component.translatable("message.reverie_dreams.dream.station"));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 5));
        ResidentQuestEvents.report(player,
                ResidentQuest.Event.DREAM_ENTER, RDBuiltinLevels.DREAM_WORLD.identifier(), 1);
        return true;
    }

    public static boolean wake(ServerPlayer player) {
        if (!player.level().dimension().equals(RDBuiltinLevels.DREAM_WORLD)) return false;
        ServerLevel overworld = player.level().getServer().overworld();
        GlobalPos entry = ((DreamSleepAnchor) player).reverie_dreams$getDreamEntryBed();
        Optional<Vec3> destination = Optional.empty();
        ServerLevel target = overworld;
        if (entry != null) {
            var origin = player.level().getServer().getLevel(entry.dimension());
            if (origin != null && canDream(origin)) {
                destination = KeepsakeTimers.of(player).portableDream
                        ? findSafeLanding(player, origin, entry.pos(), 2)
                        : findBedExit(player, origin, entry.pos());
                if (destination.isPresent()) target = origin;
            }
        }
        var respawn = player.getRespawnConfig();
        if (destination.isEmpty() && respawn != null && respawn.respawnData().dimension().equals(Level.OVERWORLD)) {
            BlockPos pos = respawn.respawnData().pos();
            destination = respawn.forced() ? findSafeLanding(player, overworld, pos, 3)
                    : findBedExit(player, overworld, pos);
        }
        if (destination.isEmpty()) {
            destination = findSafeLanding(player, overworld, overworld.getRespawnData().pos(), 8);
        }
        if (destination.isEmpty()) return blocked(player);
        if (!teleport(player, target, destination.get())) return false;

        ResidentQuestEvents.report(player,
                ResidentQuest.Event.DREAM_EXIT, RDBuiltinLevels.DREAM_WORLD.identifier(), 1);
        return true;
    }

    /** Only called after a lethal hit has exhausted medicine and vanilla death protection. */
    public static boolean awakenOnDeath(ServerPlayer player) {
        if (!player.level().dimension().equals(RDBuiltinLevels.DREAM_WORLD)) return false;
        player.setHealth(Math.min(6, player.getMaxHealth()));
        player.clearFire();
        player.setAirSupply(player.getMaxAirSupply());
        player.removeAllEffects();
        if (!wake(player)) {
            // A sealed home must not turn a nightmare into an inventory loss or a void loop.
            var dream = (ServerLevel) player.level();
            DreamStationAccess.findArrival(dream).ifPresent(pos -> teleport(player, dream, Vec3.atBottomCenterOf(pos)));
        }
        player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 80, 4));
        return true;
    }

    public static Optional<Vec3> findBedExit(ServerPlayer player, ServerLevel level, BlockPos head) {
        if (!level.getWorldBorder().isWithinBounds(head) || level.isOutsideBuildHeight(head)) return Optional.empty();
        loadArea(level, head, 4);
        var state = level.getBlockState(head);
        if (!(state.getBlock() instanceof BedBlock) || state.getValue(BedBlock.PART) != BedPart.HEAD) {
            return Optional.empty();
        }
        var foot = level.getBlockState(head.relative(state.getValue(BedBlock.FACING).getOpposite()));
        if (!foot.is(state.getBlock()) || foot.getValue(BedBlock.PART) != BedPart.FOOT
                || foot.getValue(BedBlock.FACING) != state.getValue(BedBlock.FACING)) {
            return Optional.empty();
        }
        return findSafeLanding(player, level, head, 3);
    }

    /** Bounded search using vanilla's floor/hazard checks plus the player's actual standing dimensions. */
    public static Optional<Vec3> findSafeLanding(ServerPlayer player, ServerLevel level, BlockPos center, int radius) {
        return findSafeLanding((Entity) player, level, center, radius);
    }

    /** Use the traveler's real dimensions, including non-player portal travelers. */
    public static Optional<Vec3> findSafeLanding(Entity player, ServerLevel level, BlockPos center, int radius) {
        if (!level.getWorldBorder().isWithinBounds(center) || level.isOutsideBuildHeight(center)) return Optional.empty();
        loadArea(level, center, radius + 1);
        for (int ring = 0; ring <= radius; ring++) {
            for (int dx = -ring; dx <= ring; dx++) {
                for (int dz = -ring; dz <= ring; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) continue;
                    for (int dy : HEIGHT_OFFSETS) {
                        BlockPos pos = center.offset(dx, dy, dz);
                        if (level.isOutsideBuildHeight(pos) || level.isOutsideBuildHeight(pos.above())) continue;
                        Vec3 candidate = DismountHelper.findSafeDismountLocation(player.getType(), level, pos, true);
                        if (candidate != null && isSafe(player, level, candidate)) return Optional.of(candidate);
                    }
                }
            }
        }
        return Optional.empty();
    }

    private static boolean isSafe(Entity player, ServerLevel level, Vec3 pos) {
        var box = player.getDimensions(Pose.STANDING).makeBoundingBox(pos);
        return level.getWorldBorder().isWithinBounds(box) && level.noCollision(player, box)
                && !level.containsAnyLiquid(box);
    }

    private static void loadArea(ServerLevel level, BlockPos center, int radius) {
        for (int x = (center.getX() - radius) >> 4; x <= (center.getX() + radius) >> 4; x++) {
            for (int z = (center.getZ() - radius) >> 4; z <= (center.getZ() + radius) >> 4; z++) {
                level.getChunk(x, z);
            }
        }
    }

    private static boolean teleport(ServerPlayer player, ServerLevel level, Vec3 pos) {
        if (!player.teleportTo(level, pos.x, pos.y, pos.z, EnumSet.noneOf(Relative.class),
                player.getYRot(), player.getXRot(), true)) return false;
        player.fallDistance = 0;
        player.setDeltaMovement(Vec3.ZERO);
        level.sendParticles(ParticleTypes.HEART, pos.x, pos.y + 1, pos.z, 5, 0.5, 0.5, 0.5, 0.1);
        return true;
    }

    private static boolean blocked(ServerPlayer player) {
        player.sendSystemMessage(Component.translatable("block.minecraft.bed.obstructed"), true);
        return false;
    }

    private static boolean stationBlocked(ServerPlayer player) {
        player.sendSystemMessage(Component.translatable("message.reverie_dreams.dream.station_blocked"));
        return false;
    }

    private DreamTravel() {
    }
}
