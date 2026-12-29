package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.HumanEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** A continuous, interruptible operation at a real matching fixture, not a timer anywhere at home. */
public final class HumanProfessionGoal extends Goal {
    static final int OPERATION_TICKS = 160;
    private final HumanEntity human;
    private BlockPos post;
    private long nextAttempt;
    private int workedTicks;
    private HumanEconomyData.Profession job;

    public HumanProfessionGoal(HumanEntity human) {
        this.human = human;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override public boolean canUse() {
        if (!HumanProfessionWork.ready(this.human) || this.human.level().getGameTime() < this.nextAttempt)
            return false;
        this.job = HumanProfessionWork.account(this.human).profession();
        if (HumanFarmGoal.agricultural(this.job)) return false;
        this.post = this.human.residencePost();
        if (!this.atFixture()) return false;
        if (this.job == HumanEconomyData.Profession.FISHER && HumanProfessionWork.fishCount(this.human) == 0)
            return false;
        return true;
    }

    private boolean atFixture() {
        return this.post != null && this.post.equals(this.human.residencePost())
                && this.human.distanceToSqr(Vec3.atBottomCenterOf(this.post)) < 2.25
                && HumanResidenceGoal.matchingWorkstationNearby((ServerLevel) this.human.level(), this.post, this.job);
    }

    @Override public boolean canContinueToUse() {
        return HumanProfessionWork.ready(this.human)
                && HumanProfessionWork.account(this.human).profession() == this.job && this.atFixture()
                && this.workedTicks < OPERATION_TICKS;
    }

    @Override public void start() {
        this.workedTicks = 0;
        this.human.getNavigation().stop();
        this.human.setResidenceActivity("job_processing");
    }

    @Override public boolean requiresUpdateEveryTick() { return true; }

    @Override public void tick() {
        if (this.workedTicks >= OPERATION_TICKS || !this.atFixture() || !HumanProfessionWork.ready(this.human)) return;
        long now = this.human.level().getGameTime();
        if (now % 32 == 0) this.human.swing(InteractionHand.MAIN_HAND);
        // Count actual work updates. A goal may not be visited on the exact deadline
        // tick, and delayed cleanup must not commit two batches on adjacent ticks.
        if (++this.workedTicks < OPERATION_TICKS) return;
        var data = HumanEconomy.existing((ServerLevel) this.human.level());
        boolean produced;
        if (this.job == HumanEconomyData.Profession.FISHER)
            produced = HumanProfessionWork.cookFish(this.human, data) > 0;
        else if (HumanProfessionWork.processor(this.job))
            produced = data.work(this.human.getUUID(), now, true);
        else
            produced = HumanProfessionWork.depositCargo(this.human, data, this.job) > 0;
        if (produced && !HumanProfessionWork.processor(this.job)) data.work(this.human.getUUID(), now, false);
        if (produced) this.human.getFoodData().setExhaustionLevel(this.human.getFoodData().getExhaustionLevel() + .5f);
        this.nextAttempt = now + (produced ? 100 : 400);
    }

    @Override public void stop() {
        if (this.human.residenceActivity().equals("job_processing")) this.human.setResidenceActivity("at_workstation");
        this.nextAttempt = Math.max(this.nextAttempt, this.human.level().getGameTime() + 40);
    }
}
