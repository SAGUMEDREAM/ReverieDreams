package cc.thonly.reverie_dreams.world.moon.travel;

import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;

import cc.thonly.reverie_dreams.world.dream.DreamTravel;
import cc.thonly.reverie_dreams.world.gensokyo.GensokyoFeature;
import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import cc.thonly.reverie_dreams.world.moon.MoonChunkGenerator;
import cc.thonly.reverie_dreams.world.moon.MoonTerrain;
import cc.thonly.reverie_dreams.world.moon.lunarcity.LunarCoast;
import dev.architectury.event.events.common.InteractionEvent;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.MoonPhase;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

public final class LunarRoutes {
    // Center of a verified open-water patch of the v63 Misty Lake, not an arbitrary pond.
    public static final BlockPos LAKE = new BlockPos(5500, 645, 7470);
    private static final String SEAL = "reverie_dreams.lunar_seal.";
    private static final Map<ServerPlayer, Dwell> DWELL = new WeakHashMap<>();
    private record Dwell(BlockPos portal, long start, long last) {}

    private LunarRoutes() {}

    public static void initialize() {
        TickEvent.SERVER_POST.register(LunarRoutes::tick);
        InteractionEvent.RIGHT_CLICK_BLOCK.register(LunarRoutes::touchSeal);
        LifecycleEvent.SERVER_STOPPED.register(server -> DWELL.clear());
    }

    public static LunarCoast coast(ServerLevel moon) {
        return moon != null && moon.getChunkSource().getGenerator() instanceof MoonChunkGenerator g ? g.lunarCoast() : null;
    }

    public static BlockPos tide(LunarCoast site) {
        return new BlockPos(site.worldX(-315, 12), MoonTerrain.SEA_LEVEL, site.worldZ(-315, 12));
    }

    private static int progress(Player player) {
        for (int i = 3; i > 0; i--) if (player.entityTags().contains(SEAL + i)) return i;
        return 0;
    }

    static InteractionResult touchSeal(Player user, InteractionHand hand, BlockPos pos, Direction side) {
        if (hand != InteractionHand.MAIN_HAND || !user.level().dimension().equals(RDBuiltinLevels.DREAM_WORLD)
                || !user.level().getBlockState(pos).is(Blocks.SEA_LANTERN) || user.isSpectator()
                || !(user instanceof ServerPlayer player)) return InteractionResult.PASS;
        var hall = DreamCorridor.locate((ServerLevel) player.level());
        if (hall == null || player.blockPosition().distSqr(pos) > 49) return InteractionResult.PASS;
        for (int step = 0; step < 3; step++) {
            if (!pos.equals(hall.seal(step))) continue;
            if (step == progress(player)) player.addTag(SEAL + (step + 1));
            if (progress(player) == 3 && !player.level().getBlockState(hall.gate().below()).is(Blocks.SMOOTH_QUARTZ)) {
                player.sendOverlayMessage(Component.translatable("message.reverie_dreams.dream.legacy_gate"));
            } else tell(player, "seal_" + progress(player));
            return InteractionResult.SUCCESS_SERVER;
        }
        return InteractionResult.PASS;
    }

    static void tick(MinecraftServer server) {
        if (server.getTickCount() % 5 != 0) return;
        ServerLevel moon = server.getLevel(RDBuiltinLevels.THE_MOON);
        LunarCoast site = coast(moon);
        if (site == null) return;
        var rings = new HashSet<GlobalPos>();
        for (var player : server.getPlayerList().getPlayers()) {
            visit(player, moon, site, player.level().getGameTime(), rings);
        }
    }

    static void visit(ServerPlayer player, ServerLevel moon, LunarCoast site, long now) {
        visit(player, moon, site, now, new HashSet<>());
    }

    static void visit(ServerPlayer player, ServerLevel moon, LunarCoast site, long now, Set<GlobalPos> rings) {
        var server = moon.getServer();
        if (!player.isAlive() || player.isSpectator() || player.isPassenger() || player.isVehicle()) {
            DWELL.remove(player);
            return;
        }
        var level = (ServerLevel) player.level();
        var pos = player.blockPosition();
        if (level.dimension().equals(RDBuiltinLevels.DREAM_WORLD)) {
            if (Math.abs(pos.getX() + 152) > 65 || Math.abs(pos.getZ() + 152) > 65) return;
            var hall = DreamCorridor.locate(level);
            if (hall == null) return;
            int step = progress(player);
            if (step < 3) {
                var seal = hall.seal(step);
                if (now % 10 == 0)
                    level.sendParticles(player, ParticleTypes.END_ROD, false, false,
                            seal.getX() + .5, seal.getY() + 1.1, seal.getZ() + .5, 4, .2, .2, .2, .01);
            }
            BlockPos door = hall.gate();
            // Legacy chunks have the same upper landing but no extension.
            if (!level.getBlockState(door.below()).is(Blocks.SMOOTH_QUARTZ)) door = hall.at(-5,9,-7);
            if (channel(player, level, now, door, false, rings)) {
                if (step < 3) tell(player, "seal_" + step);
                else if (!dry(player, moon, site.arrival(), site.arrivalYaw())) tell(player, "blocked");
            }
        } else if (level == moon) {
            if (channel(player, level, now, site.arrival(), false, rings)) {
                var dream = server.getLevel(RDBuiltinLevels.DREAM_WORLD);
                var hall = dream == null ? null : DreamCorridor.locate(dream);
                if (hall == null || !dry(player, dream, hall.landing(), 0)
                        && !dry(player, dream, hall.at(-5,9,-7), 0)) tell(player, "blocked");
            } else if (channel(player, level, now, tide(site), true, rings)) {
                var land = GensokyoFeature.isEnabled() ? GensokyoWorlds.getLevel(server) : null;
                if (land == null || !surface(player, land, LAKE)) tell(player, "blocked");
            }
        } else if (GensokyoWorlds.isGensokyo(level) && pos.distSqr(LAKE) < 64 * 64
                && fullMoon(level) && channel(player, level, now, LAKE, true, rings)) {
            if (!surface(player, moon, tide(site))) tell(player, "blocked");
        }
    }

    static boolean fullMoon(ServerLevel level) {
        return level.isDarkOutside() && level.environmentAttributes().getValue(EnvironmentAttributes.MOON_PHASE, LAKE)
                == MoonPhase.FULL_MOON && level.canSeeSky(LAKE.above());
    }

    // Five-tick samples must be consecutive. Arrival on a portal never starts the reverse trip automatically.
    private static boolean channel(ServerPlayer player, ServerLevel level, long now, BlockPos point, boolean water,
                                   Set<GlobalPos> rings) {
        if (player.blockPosition().distSqr(point) > 48 * 48) return false;
        if (now % 10 == 0 && rings.add(GlobalPos.of(level.dimension(), point))) {
            for (int i = 0; i < 16; i++) {
                double a = i * Math.PI / 8;
                double radius = water ? 3 : 1;
                level.sendParticles(ParticleTypes.END_ROD, point.getX()+.5+Math.cos(a)*radius,
                        point.getY()+(water ? 1.08 : .15), point.getZ()+.5+Math.sin(a)*radius, 1, 0,.06,0,0);
            }
        }
        double x = player.getX()-point.getX()-.5, z = player.getZ()-point.getZ()-.5;
        double dy = player.getY()-point.getY();
        boolean inside = water ? x*x+z*z <= 9 && dy <= -1 && dy > -9 && player.isUnderWater()
                : x*x+z*z <= 1.6 && Math.abs(dy) < 1 && player.isShiftKeyDown();
        if (!inside || player.isOnPortalCooldown()) return false;
        Dwell previous = DWELL.get(player);
        long start = previous != null && previous.portal.equals(point) && now-previous.last == 5 ? previous.start : now;
        if (now-start < (water ? 60 : 20)) {
            DWELL.put(player, new Dwell(point, start, now));
            return false;
        }
        DWELL.remove(player);
        return true;
    }

    static boolean surface(ServerPlayer player, ServerLevel level, BlockPos point) {
        for (int y = 3; y >= -3; y--) {
            var pos = point.above(y);
            if (!level.getWorldBorder().isWithinBounds(pos) || !level.getBlockState(pos).is(Blocks.WATER)
                    || !level.isEmptyBlock(pos.above()) || !level.isEmptyBlock(pos.above(2))) continue;
            if (!move(player, level, Vec3.atBottomCenterOf(pos.above()), player.getYRot())) return false;
            player.setAirSupply(player.getMaxAirSupply());
            player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 600));
            return true;
        }
        return false;
    }

    static boolean dry(ServerPlayer player, ServerLevel level, BlockPos point, float yaw) {
        return DreamTravel.findSafeLanding(player, level, point, 2).filter(pos -> move(player, level, pos, yaw)).isPresent();
    }

    static boolean move(ServerPlayer player, ServerLevel level, Vec3 pos, float yaw) {
        if (!player.teleportTo(level, pos.x, pos.y, pos.z, EnumSet.noneOf(Relative.class), yaw, 0, true)) return false;
        player.fallDistance = 0;
        player.setDeltaMovement(Vec3.ZERO);
        player.setPortalCooldown(100);
        return true;
    }

    static void tell(ServerPlayer player, String key) {
        player.sendSystemMessage(Component.translatable("travel.reverie_dreams." + key), true);
    }
}
