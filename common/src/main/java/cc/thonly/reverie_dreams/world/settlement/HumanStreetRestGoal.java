package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.HumanEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

import java.util.EnumSet;

/** Bedless rest uses the synced sleeping pose, never a fake bed or vanilla bed teleport. */
public final class HumanStreetRestGoal extends Goal {
    private final HumanEntity human;
    private long nextChoice;
    private long restUntil;
    private boolean resting;

    public HumanStreetRestGoal(HumanEntity human) {
        this.human = human;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    static boolean hasNoHome(HumanEntity human, ServerLevel level) {
        return human.residenceBed() == null
                || SettlementBed.status(human, level, human.residenceBed()) == SettlementBed.Status.INVALID;
    }

    private boolean eligible(ServerLevel level) {
        return !this.human.isChild() && HumanResidenceGoal.isSleepTime(level.getOverworldClockTime())
                && hasNoHome(this.human, level) && !SettlementPilotData.hasAssignment(this.human)
                && !SettlementDutyGoal.isInterrupted(this.human)
                && !this.human.isOnFire() && this.human.hurtTime == 0
                && !this.human.settlementTradeSession().isActive()
                && !SettlementDutyGoal.hasNearbyFuse(level, this.human);
    }

    @Override
    public boolean canUse() {
        if (!(this.human.level() instanceof ServerLevel level)
                || level.getGameTime() < this.nextChoice) return false;
        // Check at most once every 10-30 seconds; a rejected choice leaves normal strolling in charge.
        this.nextChoice = level.getGameTime() + 200 + this.human.getRandom().nextInt(401);
        if (!this.eligible(level)) return false;
        this.human.setResidenceActivity("street_wandering");
        return this.human.getRandom().nextBoolean() && safeGround(this.human, level);
    }

    @Override
    public boolean canContinueToUse() {
        return this.resting && this.human.getPose() == Pose.SLEEPING
                && this.human.level() instanceof ServerLevel level
                && level.getGameTime() < this.restUntil && this.eligible(level)
                && safeGround(this.human, level);
    }

    @Override
    public void start() {
        this.resting = true;
        this.restUntil = this.human.level().getGameTime() + 600 + this.human.getRandom().nextInt(1801);
        this.human.getNavigation().stop();
        this.human.setJumping(false);
        this.human.setDeltaMovement(this.human.getDeltaMovement().multiply(0, 1, 0));
        this.human.setPose(Pose.SLEEPING);
        this.human.setResidenceActivity("street_sleeping");
    }

    @Override
    public boolean requiresUpdateEveryTick() { return true; }

    @Override
    public void tick() {
        this.human.setJumping(false);
        this.human.getNavigation().stop();
        // Keep gravity: zeroing Y every tick loses the ground collision and cancels rest.
        this.human.setDeltaMovement(this.human.getDeltaMovement().multiply(0, 1, 0));
    }

    @Override
    public void stop() {
        if (!this.resting) return;
        this.resting = false;
        if (this.human.getPose() == Pose.SLEEPING && !this.human.isSleeping())
            this.human.setPose(Pose.STANDING);
        this.nextChoice = this.human.level().getGameTime() + 200 + this.human.getRandom().nextInt(401);
        this.human.setResidenceActivity("waking_up");
    }

    static boolean safeGround(HumanEntity human, ServerLevel level) {
        if (!human.onGround() || human.isInWater() || human.isInLava()) return false;
        BlockPos feet = human.blockPosition();
        // A full standing footprint keeps the prone body away from edges, walls and damaging blocks.
        for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-1, 0, -1), feet.offset(1, 0, 1))) {
            if (!level.isPositionEntityTicking(pos) || !level.hasChunkAt(pos.below())
                    || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)
                    || !level.getFluidState(pos.below()).isEmpty()) return false;
            for (int y = 0; y < 2; y++) {
                BlockPos body = pos.above(y);
                var state = level.getBlockState(body);
                if (!state.getCollisionShape(level, body).isEmpty() || !state.getFluidState().isEmpty())
                    return false;
            }
            if (WalkNodeEvaluator.getPathTypeStatic(human, pos) != PathType.WALKABLE)
                return false;
        }
        return true;
    }
}
