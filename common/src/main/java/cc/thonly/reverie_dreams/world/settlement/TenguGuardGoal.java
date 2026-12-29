package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.Tengu;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.Comparator;
import java.util.EnumSet;

/** Only posted guards answer alarms; their target lease expires independently of reputation. */
public final class TenguGuardGoal extends Goal {
    private final Tengu tengu;
    private LivingEntity target;
    public TenguGuardGoal(Tengu tengu) { this.tengu = tengu; setFlags(EnumSet.of(Flag.TARGET)); }
    @Override public boolean canUse() {
        var resident = TenguResidents.resident(tengu);
        if (tengu.isTame() || resident == null || resident.slot().role() != TenguResidentData.Role.GUARD
                || !(tengu.level() instanceof ServerLevel level)) return false;
        var state = level.getDataStorage().get(TenguRelationsData.TYPE);
        if (state == null) return false;
        state.expire(level.getGameTime());
        target = state.alerts().entrySet().stream()
                .filter(e -> state.active(e.getKey(), level.getGameTime()))
                .map(e -> level.getEntity(e.getKey()))
                .filter(e -> e instanceof LivingEntity).map(e -> (LivingEntity) e)
                .filter(e -> TenguSecurity.threatening(tengu, e, state.alerts().get(e.getUUID())))
                .min(Comparator.<LivingEntity>comparingDouble(tengu::distanceToSqr).thenComparing(LivingEntity::getUUID)).orElse(null);
        return target != null;
    }
    @Override public boolean canContinueToUse() {
        if (!(tengu.level() instanceof ServerLevel level) || tengu.isTame() || target == null || tengu.getTarget() != target) return false;
        var resident = TenguResidents.resident(tengu);
        var state = level.getDataStorage().get(TenguRelationsData.TYPE);
        return resident != null && resident.slot().role() == TenguResidentData.Role.GUARD && state != null
                && state.active(target.getUUID(), level.getGameTime())
                && TenguSecurity.threatening(tengu, target, state.alerts().get(target.getUUID()));
    }
    @Override public void start() {
        if (tengu.level() instanceof ServerLevel level) SettlementBed.wake(tengu, level);
        tengu.settlementTradeSession().close(); tengu.setTarget(target);
    }
    @Override public void stop() {
        if (tengu.getTarget() == target) { tengu.setTarget(null); tengu.getNavigation().stop(); }
        target = null;
    }
}
