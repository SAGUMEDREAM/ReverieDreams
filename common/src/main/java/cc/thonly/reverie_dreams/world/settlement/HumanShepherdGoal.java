package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.HumanEntity;
import cc.thonly.reverie_dreams.entity.ai.work.WorkClaims;
import cc.thonly.reverie_dreams.entity.npc.work.NPCProduction;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.item.Items;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

/** Only the map's explicit community livestock pens, not arbitrary player animals. */
public final class HumanShepherdGoal extends Goal {
    private final HumanEntity human;
    private Sheep sheep;
    private long nextCheck, until, nextPath;

    public HumanShepherdGoal(HumanEntity human) {
        this.human = human;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override public boolean canUse() {
        if (!HumanProfessionWork.ready(this.human) || this.human.level().getGameTime() < this.nextCheck
                || HumanProfessionWork.account(this.human).profession() != HumanEconomyData.Profession.SHEPHERD)
            return false;
        var level = (ServerLevel) this.human.level();
        long now = level.getGameTime();
        this.nextCheck = now + 400 + Math.floorMod(this.human.getUUID().hashCode(), 100);
        if (!(level.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator generator)) return false;
        var ready = generator.prepareAuthoredStructures(level);
        if (!ready.isDone() || ready.isCompletedExceptionally()) return false;
        this.sheep = level.getEntitiesOfClass(Sheep.class, this.human.getBoundingBox().inflate(24, 8, 24),
                        s -> valid(s) && ready.join().livestockPenAt(s.blockPosition())
                                && WorkClaims.of(level).available(s.getUUID(), this.human.getUUID(), now))
                .stream().min(Comparator.comparingDouble(this.human::distanceToSqr)).orElse(null);
        return this.sheep != null;
    }

    private static boolean valid(Sheep sheep) {
        return sheep != null && sheep.isAlive() && sheep.readyForShearing() && !sheep.hasCustomName() && !sheep.isLeashed();
    }

    @Override public boolean canContinueToUse() {
        return HumanProfessionWork.ready(this.human) && valid(this.sheep) && this.human.level().getGameTime() < this.until;
    }

    @Override public void start() {
        this.until = this.human.level().getGameTime() + 400;
        this.nextPath = 0;
        ((SettlementGroundNavigation) this.human.getNavigation()).beginPilotControl();
        this.human.setResidenceActivity("job_tending_sheep");
    }

    @Override public boolean requiresUpdateEveryTick() { return true; }

    @Override public void tick() {
        var level = (ServerLevel) this.human.level();
        long now = level.getGameTime();
        if (!valid(this.sheep)) { this.until = now; return; }
        var generator = (GensokyoChunkGenerator) level.getChunkSource().getGenerator();
        var prepared = generator.prepareAuthoredStructures(level);
        if (!prepared.isDone() || prepared.isCompletedExceptionally()
                || !prepared.join().livestockPenAt(this.sheep.blockPosition())) { this.until = now; return; }
        if (!WorkClaims.of(level).take(List.of(this.sheep.getUUID()), this.human.getUUID(), now)) {
            this.until = now; return;
        }
        var navigation = (SettlementGroundNavigation) this.human.getNavigation();
        if (this.human.distanceToSqr(this.sheep) <= 4 && this.human.hasLineOfSight(this.sheep)) {
            navigation.stopPilotPath();
            NPCProduction.capture(this.human, "human_shear", () ->
                    this.sheep.shear(level, SoundSource.NEUTRAL, Items.SHEARS.getDefaultInstance()));
            this.human.swing(InteractionHand.MAIN_HAND);
            this.until = now;
        } else if (now >= this.nextPath && navigation.isDone()) {
            this.nextPath = now + 40;
            var result = navigation.findResidencePath(level, List.of(this.sheep.blockPosition()), null);
            if (result.result() == SettlementGroundNavigation.StartResult.STARTED) navigation.followFarmPath(result.path());
            else if (result.result() == SettlementGroundNavigation.StartResult.UNAVAILABLE) this.until = now;
        }
    }

    @Override public void stop() {
        WorkClaims.of(this.human.level()).release(this.human.getUUID());
        ((SettlementGroundNavigation) this.human.getNavigation()).endPilotControl();
        SettlementPilotData.getOrCreate((ServerLevel) this.human.level()).withdrawPathRequest(this.human.getUUID());
        this.sheep = null;
        if (this.human.residenceActivity().equals("job_tending_sheep")) this.human.setResidenceActivity("at_home");
    }
}
