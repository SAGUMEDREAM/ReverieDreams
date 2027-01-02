package cc.thonly.reverie_dreams.world.heaven;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.registry.content.GensokyoLandmarkKeys;
import cc.thonly.reverie_dreams.registry.content.GensokyoLandmarks;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.dream.DreamTravel;
import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/** The summit and Heaven share an air current. Only a deliberate, grounded crouch takes it. */
public final class HeavenTravel extends SavedData {
    static final BlockPos CURRENT = new BlockPos(0, HeavenTerrain.LANDING + 1, 0);
    static final BlockPos ARRIVAL = CURRENT.south(4);
    private static final int HOLD_TICKS = 40;
    private static final int RESCUE_Y = HeavenTerrain.MIN_Y + 16;
    private static final String MESSAGE = "message.reverie_dreams.heaven.";

    // Keep progress transient. A disconnected player must deliberately start again.
    private record Hold(BlockPos current, long tick, int ticks) {}
    private static final Map<ServerPlayer, Hold> HOLDS = new WeakHashMap<>();

    static final Codec<HeavenTravel> CODEC = Codec.unboundedMap(Codec.STRING, GlobalPos.CODEC)
            .fieldOf("returns").codec().xmap(HeavenTravel::new, data -> Map.copyOf(data.returns));
    private static final SavedDataType<HeavenTravel> TYPE = new SavedDataType<>(ReverieDreams.id("heaven_travel"),
            () -> new HeavenTravel(Map.of()), CODEC, DataFixTypes.LEVEL);
    private final Map<String, GlobalPos> returns;

    private HeavenTravel(Map<String, GlobalPos> returns) {
        this.returns = new HashMap<>(returns);
    }

    static HeavenTravel of(ServerPlayer player) {
        return player.level().getServer().overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    @Nullable GlobalPos returnPoint(ServerPlayer player) {
        return returns.get(player.getStringUUID());
    }

    public static void tick(ServerPlayer player) {
        tick(player, player.level().getGameTime());
    }

    static void tick(ServerPlayer player, long now) {
        if (!player.isAlive() || player.isSpectator()) {
            HOLDS.remove(player);
            return;
        }
        ServerLevel here = (ServerLevel) player.level();
        boolean above = here.dimension().equals(RDBuiltinLevels.HEAVEN);
        if (above && (now + player.getId()) % 60 == 0) HeavenEcology.populate(here, player);
        if (above && player.getY() <= RESCUE_Y) {
            HOLDS.remove(player);
            // Falling is independent of the return channel, even during its cooldown.
            if (player.isPassenger()) player.stopRiding();
            if (land(player, here, ARRIVAL, 4) || of(player).descend(player)) {
                player.sendOverlayMessage(Component.translatable(MESSAGE + "rescued"));
            }
            return;
        }
        boolean crouching = player.isShiftKeyDown() && player.onGround() && !player.isPassenger()
                && !player.isVehicle() && !player.isOnPortalCooldown();
        if (!crouching) {
            HOLDS.remove(player);
            if (now % 4 != 0) return;
        }
        BlockPos point = above ? CURRENT : summit(here, player);
        if (point == null || player.position().distanceToSqr(Vec3.atBottomCenterOf(point)) > 32 * 32) {
            HOLDS.remove(player);
            return;
        }
        if (now % 4 == 0) showCurrent(player, here, point, now, above);
        double dx = player.getX() - point.getX() - .5;
        double dz = player.getZ() - point.getZ() - .5;
        if (!crouching || dx * dx + dz * dz > 4 || Math.abs(player.getY() - point.getY()) > 2) {
            HOLDS.remove(player);
            return;
        }
        Hold last = HOLDS.get(player);
        int ticks = last != null && last.current.equals(point) && last.tick + 1 == now ? last.ticks + 1 : 1;
        if (ticks < HOLD_TICKS) {
            HOLDS.put(player, new Hold(point, now, ticks));
            return;
        }
        HOLDS.remove(player);
        var data = of(player);
        if (!(above ? data.descend(player) : data.ascend(player, here))) {
            player.sendOverlayMessage(Component.translatable(MESSAGE + "blocked"));
        }
    }

    /** Use the authored ground, not a heightmap that might select the market floating over this mountain. */
    static @Nullable BlockPos summit(ServerLevel level, @Nullable ServerPlayer observer) {
        if (!GensokyoWorlds.isGensokyo(level)
                || !(level.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator generator)) return null;
        var peak = GensokyoLandmarks.get(GensokyoLandmarkKeys.YOUKAI_MOUNTAIN_PEAK.identifier()).orElse(null);
        if (peak == null) return null;
        var map = generator.mapData();
        int x = map.originX() + peak.x();
        int z = map.originZ() + peak.z();
        // Distant players must not keep a remote terrain page resident.
        if (observer != null && (Math.abs(observer.getX() - x) > 33 || Math.abs(observer.getZ() - z) > 33))
            return null;
        return map.contains(x, z) ? new BlockPos(x, map.heightAt(x, z) + 1, z) : null;
    }

    private static void showCurrent(ServerPlayer player, ServerLevel level, BlockPos point, long now, boolean above) {
        for (int i = 0; i < 4; i++) {
            double angle = now * .085 + i * Math.PI / 2;
            double x = point.getX() + .5 + Math.cos(angle) * 1.8;
            double z = point.getZ() + .5 + Math.sin(angle) * 1.8;
            level.sendParticles(player, ParticleTypes.CLOUD, false, false, x, point.getY() + (above ? 2.5 : .65), z,
                    0, 0, above ? -1 : 1, 0, .12);
        }
        if (now % 40 == 0 && player.blockPosition().distSqr(point) <= 8 * 8 && !player.isOnPortalCooldown()) {
            player.sendOverlayMessage(Component.translatable(MESSAGE + (above ? "descend" : "ascend")));
        }
    }

    private boolean ascend(ServerPlayer player, ServerLevel source) {
        var target = source.getServer().getLevel(RDBuiltinLevels.HEAVEN);
        if (target == null) return false;
        // Leave room outside the current on both ends so holding shift cannot bounce a traveler back.
        var exit = mountainExit(source, player.blockPosition());
        if (exit == null) return false;
        var back = GlobalPos.of(source.dimension(), exit);
        if (!land(player, target, ARRIVAL, 1)) return false;
        returns.put(player.getStringUUID(), back);
        setDirty();
        return true;
    }

    private static @Nullable BlockPos mountainExit(ServerLevel source, BlockPos point) {
        if (!(source.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator generator)) return null;
        var map = generator.mapData();
        int x = point.getX(), z = point.getZ() + 6;
        return map.contains(x, z) ? new BlockPos(x, map.heightAt(x, z) + 1, z) : null;
    }

    private boolean descend(ServerPlayer player) {
        var server = player.level().getServer();
        var back = returnPoint(player);
        var origin = back == null ? null : server.getLevel(back.dimension());
        boolean moved = origin != null && GensokyoWorlds.isGensokyo(origin) && land(player, origin, back.pos(), 1);
        if (!moved) {
            var home = GensokyoWorlds.getLevel(server);
            var peak = home == null ? null : summit(home, null);
            var exit = peak == null ? null : mountainExit(home, peak);
            moved = exit != null && land(player, home, exit, 2);
        }
        if (!moved) {
            var overworld = server.overworld();
            moved = land(player, overworld, overworld.getRespawnData().pos(), 8);
        }
        if (moved && returns.remove(player.getStringUUID()) != null) setDirty();
        return moved;
    }

    private static boolean land(ServerPlayer player, ServerLevel target, BlockPos around, int radius) {
        var pos = DreamTravel.findSafeLanding(player, target, around, radius).orElse(null);
        // Face the ascent on arrival, and the summit current on the way back.
        float yaw = target.dimension().equals(RDBuiltinLevels.HEAVEN) ? 0 : 180;
        if (pos == null || !player.teleportTo(target, pos.x, pos.y, pos.z, EnumSet.noneOf(Relative.class), yaw, 0, true))
            return false;
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
        player.setPortalCooldown(60);
        return true;
    }
}
