package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.HumanEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumSet;

/** Short procurement trips reuse the residence evaluator, door rules and global path budget. */
public final class HumanEconomyGoal extends Goal {
    private final HumanEntity human;
    private long nextPath;
    private long progressAt;
    private Vec3 progress;
    private HumanEconomy.Visit active;

    public HumanEconomyGoal(HumanEntity human) { this.human = human; this.setFlags(EnumSet.of(Flag.MOVE)); }
    @Override public boolean canUse() {
        var visit = this.human.economy().visit();
        return !this.human.isChild() && visit != null && HumanEconomy.ready(this.human)
                && this.human.level() instanceof ServerLevel level && level.getGameTime() <= visit.quote().expires()
                && HumanEconomy.working(this.human);
    }
    @Override public boolean canContinueToUse() {
        return this.active == this.human.economy().visit() && this.canUse();
    }
    @Override public boolean requiresUpdateEveryTick() { return true; }
    @Override public void start() {
        this.active = this.human.economy().visit(); this.nextPath = 0;
        this.progress = this.human.position(); this.progressAt = this.human.level().getGameTime();
        ((SettlementGroundNavigation) this.human.getNavigation()).beginPilotControl();
    }
    @Override public void stop() {
        if (this.human.economy().visit() == this.active) this.human.economy().cancelVisit();
        ((SettlementGroundNavigation) this.human.getNavigation()).endPilotControl();
        if (this.human.level() instanceof ServerLevel level)
            SettlementPilotData.getOrCreate(level).withdrawPathRequest(this.human.getUUID());
        this.active = null;
    }
    @Override public void tick() {
        if (!(this.human.level() instanceof ServerLevel level) || this.active == null
                || this.active != this.human.economy().visit()) return;
        long now = level.getGameTime();
        var other = this.human.getUUID().equals(this.active.walker()) ? this.active.partner() : this.active.walker();
        if (!(level.getEntity(other) instanceof HumanEntity partner)
                || !this.active.current(this.human.economy().visit(), partner.economy().visit(), now)
                || !HumanEconomy.ready(partner)
                || !HumanEconomy.working(partner)) { this.human.economy().cancelVisit(); return; }
        if (!this.human.getUUID().equals(this.active.walker())) {
            ((SettlementGroundNavigation) this.human.getNavigation()).stopPilotPath(); return;
        }
        if (HumanEconomy.canHandoff(this.human, partner)) {
            this.human.economy().complete(level, partner, this.active.quote(), now); return;
        }
        var navigation = (SettlementGroundNavigation) this.human.getNavigation();
        if (this.human.position().distanceToSqr(this.progress) > .25) { this.progress = this.human.position(); this.progressAt = now; }
        if (now - this.progressAt > 100) { this.human.economy().cancelVisit(); return; }
        if (now < this.nextPath || !navigation.isDone()) return;
        var approaches = new ArrayList<BlockPos>();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            var position = partner.blockPosition().relative(side);
            var chunk = level.getChunkSource().getChunkNow(position.getX() >> 4, position.getZ() >> 4);
            if (chunk != null && HumanDoorPassage.standable(chunk, position)) approaches.add(position);
        }
        var search = navigation.findResidencePath(level, approaches, null);
        this.nextPath = now + (search.result() == SettlementGroundNavigation.StartResult.BUDGET_EXHAUSTED ? 2 : 40);
        if (search.result() == SettlementGroundNavigation.StartResult.STARTED) navigation.followResidencePath(search.path());
        else if (search.result() == SettlementGroundNavigation.StartResult.UNAVAILABLE) this.human.economy().cancelVisit();
    }
}
