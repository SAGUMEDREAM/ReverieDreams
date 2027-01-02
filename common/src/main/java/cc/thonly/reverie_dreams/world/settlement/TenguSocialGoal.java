package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.Tengu;
import cc.thonly.reverie_dreams.server.dialog.NPCSpeech;
import cc.thonly.reverie_dreams.world.settlement.tengu.TenguWork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.ArrayList;
import java.util.List;

/** Small local gatherings only. Failed/unloaded routes give way to ordinary duty instead of teleporting. */
public final class TenguSocialGoal extends Goal {
    private final Tengu tengu;
    private BlockPos destination;
    private List<BlockPos> shelters = List.of();
    private long nextAttempt, nextSpeech, until;
    private boolean evacuating, sheltering, changingWatch;
    private long lastSalute = Long.MIN_VALUE;
    public TenguSocialGoal(Tengu tengu) { this.tengu = tengu; setFlags(EnumSet.of(Flag.MOVE)); }
    @Override public boolean canUse() {
        var resident = TenguResidents.resident(tengu);
        if (!(tengu.level() instanceof ServerLevel level) || tengu.isTame() || resident == null
                || !(tengu.getNavigation() instanceof SettlementGroundNavigation) || tengu.isPassenger() || tengu.isLeashed()
                || tengu.isSleeping() || tengu.getTarget() != null || tengu.settlementTradeSession().isActive()) return false;
        boolean alert = TenguSecurity.nearbyAlert(tengu);
        boolean guard = resident.slot().role() == TenguResidentData.Role.GUARD;
        if (guard && alert) return false;
        // A newly raised alarm interrupts leisure immediately; failed evacuation paths still back off.
        if (level.getGameTime() < nextAttempt && (!alert || evacuating)) return false;
        if (!alert && (tengu.isOnFire() || tengu.hurtTime > 0)) return false;
        long clock = level.getOverworldClockTime();
        changingWatch = guard && overlap(clock);
        if (guard && !changingWatch) return false;
        sheltering = !guard && !alert && level.isRainingAt(tengu.blockPosition())
                && resident.slot().role().routine(resident.slot().id()).isWorking(clock);
        if (!alert && !changingWatch && !sheltering && (!TenguLife.socialTime(clock)
                || resident.slot().role() != TenguResidentData.Role.RESIDENT
                && resident.slot().role() != TenguResidentData.Role.TAVERN)) return false;
        evacuating = alert;
        if (!alert) nextAttempt = level.getGameTime() + 100;
        if (sheltering) {
            shelters = shelters(level, tengu.blockPosition());
            if (shelters.isEmpty()) return false;
            destination = shelters.getFirst();
        } else {
            destination = alert ? resident.slot().home() : changingWatch ? resident.slot().post()
                    : gathering(tengu, resident, level);
        }
        return destination != null && tengu.blockPosition().distSqr(destination) <= 24*24;
    }

    static boolean overlap(long clock) { return Math.floorMod(clock, 12000) < 1000; }

    private static List<BlockPos> shelters(ServerLevel level, BlockPos origin) {
        var choices = new ArrayList<BlockPos>();
        for (var pos : BlockPos.withinManhattan(origin, 7, 2, 7)) {
            if (!level.isPositionEntityTicking(pos) || level.canSeeSky(pos.above())
                    || level.isRainingAt(pos) || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)
                    || !level.getBlockState(pos).getCollisionShape(level,pos).isEmpty()
                    || !level.getBlockState(pos.above()).getCollisionShape(level,pos.above()).isEmpty()
                    || !level.getFluidState(pos).isEmpty()) continue;
            choices.add(pos.immutable());
            if (choices.size() == 40) break;
        }
        return choices;
    }
    static BlockPos gathering(Tengu tengu, TenguResidentData.Resident self, ServerLevel level) {
        var seat = TenguWork.meetingPlace(level, tengu);
        if (seat != null || self.slot().role() == TenguResidentData.Role.TAVERN) return seat;
        var state = level.getDataStorage().get(TenguResidentData.TYPE);
        if (state == null) return null;
        return state.residents().values().stream().filter(r -> !r.deceased() && !r.entity().equals(tengu.getUUID()))
                .filter(r -> r.slot().role() == TenguResidentData.Role.TAVERN || r.slot().role() == TenguResidentData.Role.RESIDENT)
                .filter(r -> level.getEntity(r.entity()) instanceof Tengu other && other.isAlive() && !other.isTame())
                .filter(r -> self.slot().home().distSqr(r.slot().walk()) <= 24*24
                        && tengu.blockPosition().distSqr(r.slot().walk()) <= 24*24 && level.isPositionEntityTicking(r.slot().walk()))
                .sorted(Comparator.<TenguResidentData.Resident>comparingInt(r -> r.slot().role() == TenguResidentData.Role.TAVERN ? 0 : 1)
                        .thenComparingDouble(r -> tengu.blockPosition().distSqr(r.slot().walk())).thenComparing(TenguResidentData.Resident::entity))
                .map(r -> r.slot().walk()).findFirst().orElse(null);
    }
    @Override public boolean canContinueToUse() {
        var resident = TenguResidents.resident(tengu);
        return tengu.level() instanceof ServerLevel level && resident != null && !tengu.isTame() && tengu.isAlive()
                && !tengu.isPassenger() && !tengu.isLeashed() && !tengu.isSleeping() && tengu.getTarget() == null
                && !tengu.settlementTradeSession().isActive() && level.isPositionEntityTicking(destination)
                && level.getGameTime() < until && (evacuating ? TenguSecurity.nearbyAlert(tengu)
                : !TenguSecurity.nearbyAlert(tengu) && !tengu.isOnFire() && tengu.hurtTime == 0
                && (changingWatch ? overlap(level.getOverworldClockTime())
                    : sheltering ? level.isRaining() && !level.canSeeSky(destination.above())
                    : TenguLife.socialTime(level.getOverworldClockTime()) && !level.isRainingAt(tengu.blockPosition())));
    }
    @Override public void start() {
        until = tengu.level().getGameTime() + (evacuating || sheltering ? 600 : 300);
        nextAttempt = tengu.level().getGameTime();
        ((SettlementGroundNavigation) tengu.getNavigation()).beginPilotControl();
    }
    @Override public void tick() {
        if (!(tengu.level() instanceof ServerLevel level)) return;
        long now = level.getGameTime();
        var navigation = (SettlementGroundNavigation) tengu.getNavigation();
        if (sheltering ? level.isRainingAt(tengu.blockPosition())
                : tengu.position().distanceToSqr(Vec3.atBottomCenterOf(destination)) > 2.25) {
            if (navigation.isDone() && now >= nextAttempt) {
                // One bounded search can choose a reachable eave even when the closest one is behind a wall.
                var result = navigation.startPilotPath(level, sheltering ? shelters : List.of(destination),
                        SettlementPilotData.getOrCreate(level));
                if (sheltering && result == SettlementGroundNavigation.StartResult.STARTED && navigation.getPath() != null)
                    destination = navigation.getPath().getTarget();
                nextAttempt = now + (result == SettlementGroundNavigation.StartResult.BUDGET_EXHAUSTED ? 3 : 30);
                if (result == SettlementGroundNavigation.StartResult.UNAVAILABLE) until = now;
            }
            return;
        }
        navigation.stopPilotPath();
        if (evacuating || sheltering) return;
        if (changingWatch) {
            var self = TenguResidents.resident(tengu);
            long shift = Math.floorDiv(level.getOverworldClockTime(), 12000L);
            if (self == null || lastSalute == shift) return;
            for (var other : level.getEntitiesOfClass(Tengu.class, tengu.getBoundingBox().inflate(3))) {
                var partner = TenguResidents.resident(other);
                if (other == tengu || partner == null || other.isSleeping() || other.isTame()
                        || partner.slot().role() != TenguResidentData.Role.GUARD
                        || !self.slot().building().equals(partner.slot().building()) || !tengu.hasLineOfSight(other)) continue;
                lastSalute = shift;
                tengu.getLookControl().setLookAt(other, 45, 35);
                tengu.swing(InteractionHand.MAIN_HAND);
                return;
            }
            return;
        }
        var peer = level.getEntitiesOfClass(Tengu.class, tengu.getBoundingBox().inflate(4),
                        t -> t != tengu && t.isAlive() && !t.isTame() && t.getTarget() == null && !t.isSleeping()
                                && TenguResidents.resident(t) != null && tengu.hasLineOfSight(t)).stream()
                .min(Comparator.<Tengu>comparingDouble(tengu::distanceToSqr).thenComparing(Tengu::getUUID)).orElse(null);
        if (peer == null) return;
        tengu.getLookControl().setLookAt(peer, 30, 30);
        if (now < nextSpeech || tengu.getUUID().compareTo(peer.getUUID()) >= 0) return;
        nextSpeech = now + 1200;
        for (var player : level.players())
            if (player.distanceToSqr(tengu) <= 64 && !TenguSecurity.refuses(tengu, player))
                NPCSpeech.sayTo(tengu, player, Component.translatable("reverie_dreams.tengu.talk.social"));
    }
    @Override public void stop() {
        shelters = List.of();
        if (tengu.getNavigation() instanceof SettlementGroundNavigation navigation) navigation.endPilotControl();
        nextAttempt = tengu.level().getGameTime() + 200;
    }
}
