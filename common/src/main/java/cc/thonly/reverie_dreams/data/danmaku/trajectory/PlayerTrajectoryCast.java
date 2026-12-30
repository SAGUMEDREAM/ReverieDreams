package cc.thonly.reverie_dreams.data.danmaku.trajectory;

import cc.thonly.reverie_dreams.component.DanmakuUpgrades;
import cc.thonly.reverie_dreams.data.danmaku.stg.motion.DanmakuMotion;
import cc.thonly.reverie_dreams.data.danmaku.stg.runtime.SpellCastOrigin;
import cc.thonly.reverie_dreams.item.danmaku.DanmakuItem;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Outstanding rounds for the two three-shot firing patterns.
 */
public final class PlayerTrajectoryCast {
    private static final List<PlayerTrajectoryCast> ACTIVE = new ArrayList<>();
    private final int interval;

    private final ServerLevel level;
    private final LivingEntity owner;
    @Nullable
    private final InteractionHand hand;
    private final ItemStack held;
    private final ItemStack ammunition;
    private final List<Vec3> directions;
    private final float speed;
    private final float damage;
    private final long startedAt;
    private int nextShot = 1;

    private PlayerTrajectoryCast(ServerLevel level, LivingEntity owner, @Nullable InteractionHand hand,
                                 ItemStack held, List<Vec3> directions, float speed, float damage) {
        this.level = level;
        this.owner = owner;
        this.hand = hand;
        // A bound volley uses a separate projectile stack, but switching the weapon still cancels it.
        this.held = hand == null ? held : owner.getItemInHand(hand);
        this.ammunition = held.copy();
        this.directions = directions;
        this.speed = speed;
        this.damage = damage;
        this.startedAt = level.getGameTime();
        // The last round must leave before the next use can replace the active cast.
        int cooldown = held.getItem() instanceof DanmakuItem item ? item.cooldownTicks(held) : 10;
        this.interval = Math.clamp((cooldown - 1) / 2, 1, 3);
    }

    static void start(ServerLevel level, @Nullable LivingEntity owner, @Nullable InteractionHand hand,
                      ItemStack stack, Vec3 source, List<Vec3> directions, float speed, float damage) {
        launchRound(level, owner, stack, source, directions.getFirst(), speed, damage);
        if (owner != null) {
            // Never retain a second pending volley for the same caster.
            ACTIVE.removeIf(cast -> cast.owner == owner);
            ACTIVE.add(new PlayerTrajectoryCast(level, owner, hand, stack, directions, speed, damage));
        }
    }

    private static void launchRound(ServerLevel level, @Nullable LivingEntity owner, ItemStack stack,
                                    Vec3 source, Vec3 direction, float speed, float damage) {
        var ranks = DanmakuUpgrades.of(stack);
        for (int lane = 0; lane <= ranks.split(); lane++) {
            var velocity = direction.yRot((float) -Math.toRadians(ranks.yawOffset(lane))).scale(speed);
            PlayerTrajectoryFlight.launch(level, owner, stack, source, source, DanmakuMotion.straight(velocity), damage, null);
        }
    }

    public static void tick(MinecraftServer server) {
        ACTIVE.removeIf(cast -> cast.level.getServer() == server && cast.advance());
        PlayerTrajectoryFlight.pruneSeeds();
    }

    public static void clear() {
        ACTIVE.clear();
        PlayerTrajectoryFlight.clearSeeds();
    }

    private boolean advance() {
        if (!this.owner.isAlive() || this.owner.level() != this.level
                || (this.hand != null && (this.held.isEmpty() || this.owner.getItemInHand(this.hand) != this.held))) {
            return true;
        }
        if (this.level.getGameTime() - this.startedAt >= this.nextShot * this.interval) {
            Vec3 body = SpellCastOrigin.fromBody(this.level, this.owner).position();
            launchRound(level, owner, ammunition, body, directions.get(nextShot), speed, damage);
            this.nextShot++;
        }
        return this.nextShot >= this.directions.size();
    }
}
