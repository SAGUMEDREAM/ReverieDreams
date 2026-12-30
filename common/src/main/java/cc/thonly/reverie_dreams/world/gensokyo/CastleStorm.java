package cc.thonly.reverie_dreams.world.gensokyo;

import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** The west approach stays clear of the inverted roofs. Coordinates are player feet. */
public final class CastleStorm {
    public static final Vec3 CLEARING = new Vec3(9910.5, 698, 7298.5);
    public static final Vec3 LEDGE = new Vec3(10080.5, 945.1875, 7288.5);
    public static final Vec3 FORK = new Vec3(9473.5, 671.9375, 7298.5);
    // Below the inverted eave, then up through the open west window into the gallery.
    public static final List<Vec3> ROUTE = List.of(CLEARING,
            new Vec3(CLEARING.x, 944.25, CLEARING.z), new Vec3(CLEARING.x, 944.25, LEDGE.z),
            new Vec3(10055.5, 944.25, LEDGE.z), new Vec3(10065.5, 948.25, LEDGE.z),
            new Vec3(LEDGE.x, 948.25, LEDGE.z), LEDGE);
    private static final Map<ServerPlayer, Passage> PASSAGES = new WeakHashMap<>();

    private CastleStorm() {}

    private static final class Passage {
        final boolean returning;
        int next;
        boolean released;
        int crouching;
        int ticks;
        int landed = -1;

        Passage(boolean returning) {
            this.returning = returning;
            next = returning ? ROUTE.size() - 2 : 1;
            released = !returning;
        }
    }

    static boolean riding(ServerPlayer player) {
        var trip = PASSAGES.get(player);
        return trip != null && trip.landed < 0;
    }

    public static void disconnect(ServerPlayer player) {
        if (riding(player)) cushion(player);
        PASSAGES.remove(player);
    }

    public static void tick(Player actor) {
        if (!(actor instanceof ServerPlayer player)) return;
        var trip = PASSAGES.get(player);
        Vec3 pos = player.position();
        boolean atBase = pos.distanceToSqr(CLEARING) < 1.44;
        boolean atTop = pos.distanceToSqr(LEDGE) < 1.96 && Math.abs(pos.y - LEDGE.y) < .2;
        boolean hint = player.tickCount % 50 == 0;
        if (trip == null && !atBase && !atTop && !hint) return;
        if (!player.isAlive() || player.isSpectator() || !GensokyoWorlds.isGensokyo(player.level())
                || !(player.level().getChunkSource().getGenerator() instanceof GensokyoChunkGenerator gen)
                || !gen.mapId().equals(GensokyoChunkGenerator.DEFAULT_MAP)) {
            PASSAGES.remove(player);
            return;
        }
        if (trip != null && trip.landed >= 0) {
            // A passenger who stands still after the descent must not automatically take off again.
            if (player.tickCount - trip.landed < 40 || atBase || atTop && player.isShiftKeyDown()) return;
            PASSAGES.remove(player);
            trip = null;
        }
        if (player.isPassenger() || player.getAbilities().flying || player.isFallFlying() || player.isSleeping()) {
            PASSAGES.remove(player);
            return;
        }
        if (trip == null) {
            if (!player.onGround()) return;
            if (atBase && !player.isShiftKeyDown() || atTop && player.isShiftKeyDown()) {
                trip = new Passage(atTop);
                PASSAGES.put(player, trip);
                player.level().playSound(null, player.blockPosition(), SoundEvents.BREEZE_WHIRL, SoundSource.AMBIENT, .65f, 1.1f);
            } else {
                if (hint) {
                    if (pos.distanceToSqr(LEDGE) < 25) tell(player, "return");
                    else if (pos.distanceToSqr(CLEARING) < 100) tell(player, "enter");
                    else if (pos.distanceToSqr(FORK) < 49) tell(player, "trail");
                }
                return;
            }
        }
        advance(player, trip);
    }

    private static void advance(ServerPlayer player, Passage trip) {
        Vec3 pos = player.position();
        Vec3 end = trip.returning ? CLEARING : LEDGE;
        if (!player.isShiftKeyDown()) {
            trip.released = true;
            trip.crouching = 0;
        } else if (trip.released) {
            trip.crouching++;
        }
        if (++trip.ticks > 900 || trip.crouching >= 20 || !inCurrent(pos)) {
            release(player, trip, false);
            return;
        }
        if (trip.ticks % 60 == 1) tell(player, "flying");
        Vec3 target = ROUTE.get(trip.next);
        if (target.equals(end)) {
            if (pos.distanceToSqr(end) < .32) {
                // The gallery floor is made of low trapdoors. An open or missing panel is not a landing.
                BlockPos ground = BlockPos.containing(end.add(0, -.01, 0));
                var shape = player.level().getBlockState(ground).getCollisionShape(player.level(), ground);
                release(player, trip, !shape.isEmpty() && ground.getY() + shape.max(Direction.Axis.Y) == end.y);
                return;
            }
        } else if (pos.distanceToSqr(target) < .09) {
            trip.next += trip.returning ? -1 : 1;
            target = ROUTE.get(trip.next);
        }

        Vec3 delta = target.subtract(pos);
        double speed = Math.abs(delta.y) > 10 ? 1.15 : .85;
        Vec3 velocity = delta.scale(Math.min(.24, speed / delta.length()));
        // Sweep the next step, including the player's head. Never drag a player through player-built blocks.
        if (!player.level().hasChunkAt(BlockPos.containing(pos.add(velocity)))
                || !player.level().noCollision(player, player.getBoundingBox().expandTowards(velocity))) {
            release(player, trip, false);
            return;
        }
        player.connection.resetFlyingTicks();
        propel(player, velocity);
    }

    static boolean inCurrent(Vec3 pos) {
        for (int i = 1; i < ROUTE.size(); i++) {
            Vec3 a = ROUTE.get(i - 1);
            Vec3 line = ROUTE.get(i).subtract(a);
            double along = Mth.clamp(pos.subtract(a).dot(line) / line.lengthSqr(), 0, 1);
            if (pos.distanceToSqr(a.add(line.scale(along))) < 16) return true;
        }
        return false;
    }

    private static void propel(ServerPlayer player, Vec3 velocity) {
        player.setDeltaMovement(velocity);
        player.hurtMarked = true;
        player.fallDistance = 0;
    }

    private static void release(ServerPlayer player, Passage trip, boolean arrived) {
        trip.landed = player.tickCount;
        propel(player, Vec3.ZERO);
        if (arrived) {
            player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.AMBIENT, 1, .9f);
            if (!trip.returning) tell(player, "return");
        } else {
            cushion(player);
            tell(player, "drift");
        }
    }

    private static void cushion(ServerPlayer player) {
        int duration = Mth.clamp((int) ((player.getY() - 660) * 2.5), 80, 900);
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, duration, 0, false, false));
    }

    private static void tell(ServerPlayer player, String key) {
        player.sendSystemMessage(Component.translatable("castle_storm.reverie_dreams." + key), true);
    }
}
