package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.HumanEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

/** Short, staggered childhood routines; adult work, money and bed ownership remain separate. */
public final class HumanChildGoal extends Goal {
    private enum Activity { WATCH, PLAY, WANDER }
    private final HumanEntity child;
    private BlockPos fallbackHome;
    private Activity activity = Activity.WANDER;
    private long chooseAt, pathAt, destinationAt;
    private @Nullable BlockPos destination;
    private @Nullable HumanEntity playmate;
    private boolean returning;
    private Vec3 progress;
    private long progressAt;

    public HumanChildGoal(HumanEntity child) {
        this.child = child;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override public boolean canUse() {
        return child.isChild() && child.isAlive() && !child.isTame() && !child.isPassenger()
                && !child.isLeashed() && !child.isOrderedToSit() && child.getSleepingPos().isEmpty()
                && !child.isOnFire() && child.hurtTime == 0 && child.level() instanceof ServerLevel level
                && level.isPositionEntityTicking(child.blockPosition());
    }
    @Override public boolean canContinueToUse() { return canUse(); }
    @Override public boolean requiresUpdateEveryTick() { return true; }
    @Override public void start() {
        if (fallbackHome == null) fallbackHome = child.blockPosition().immutable();
        ((SettlementGroundNavigation) child.getNavigation()).beginPilotControl();
        progress = child.position(); progressAt = child.level().getGameTime();
        pathAt = 0;
    }
    @Override public void stop() {
        clearRest();
        destination = null;
        playmate = null;
        chooseAt = destinationAt = 0;
        ((SettlementGroundNavigation) child.getNavigation()).endPilotControl();
        if (child.level() instanceof ServerLevel level) {
            SettlementPilotData.getOrCreate(level).withdrawPathRequest(child.getUUID());
        }
    }

    private BlockPos home() { return child.family() == null ? fallbackHome : child.family().home(); }

    private @Nullable HumanEntity guardian(ServerLevel level) {
        if (child.family() == null) return null;
        return child.family().guardians().stream().map(level::getEntity)
                .filter(e -> e instanceof HumanEntity human && human.isAlive() && !human.isChild()
                        && !human.isTame() && !human.isOnFire() && !human.isInWater()
                        && human.blockPosition().distSqr(home()) <= 96 * 96)
                .map(e -> (HumanEntity) e).min(Comparator.comparingDouble(child::distanceToSqr)).orElse(null);
    }

    @Override public void tick() {
        if (!(child.level() instanceof ServerLevel level)) return;
        long now = level.getGameTime();
        int clock = Math.floorMod(level.getOverworldClockTime(), 24000);
        var navigation = (SettlementGroundNavigation) child.getNavigation();
        boolean goingHome = clock >= 11000 || clock < 1000 || level.isRaining()
                || child.blockPosition().distSqr(home()) > 96 * 96;
        if (goingHome != returning) {
            returning = goingHome;
            navigation.stopPilotPath();
            SettlementPilotData.getOrCreate(level).withdrawPathRequest(child.getUUID());
            destination = null;
            chooseAt = destinationAt = pathAt = 0;
        }
        if (goingHome) {
            playmate = null;
            if (now >= destinationAt || destination != null && !safe(level, destination)) {
                List<BlockPos> approaches = child.family() == null ? List.of(home())
                        : SettlementBed.humanApproaches(level, home());
                destination = approaches.stream().filter(p -> safe(level, p))
                        .min(Comparator.comparingDouble(p -> child.position().distanceToSqr(Vec3.atBottomCenterOf(p))))
                        .orElseGet(() -> around(level, home(), 3, 8));
                destinationAt = now + 100;
            }
            BlockPos nearby = destination;
            if (nearby != null && child.position().distanceToSqr(Vec3.atBottomCenterOf(nearby)) < 2.25) {
                navigation.stopPilotPath();
                if ((clock >= 14000 || clock < 700) && HumanStreetRestGoal.safeGround(child, level)) {
                    child.setPose(Pose.SLEEPING);
                    child.setResidenceActivity("child_sleeping");
                } else {
                    clearRest(); child.setResidenceActivity("child_resting");
                }
            } else {
                clearRest(); child.setResidenceActivity("child_returning_home");
                if (nearby != null) move(level, nearby, now);
                else navigation.stopPilotPath();
            }
            return;
        }
        clearRest();
        HumanEntity parent = guardian(level);
        if (now >= chooseAt) {
            navigation.stopPilotPath();
            int roll = child.getRandom().nextInt(100);
            activity = parent != null && roll < 45 ? Activity.WATCH : roll < 78 ? Activity.PLAY : Activity.WANDER;
            chooseAt = now + 200 + child.getRandom().nextInt(401);
            destination = null; playmate = null; destinationAt = 0;
            if (activity == Activity.PLAY) {
                var peers = level.getEntitiesOfClass(HumanEntity.class, child.getBoundingBox().inflate(12, 3, 12),
                        other -> other != child && other.isChild() && other.isAlive() && !other.isSleeping()
                                && other.blockPosition().distSqr(home()) <= 16 * 16);
                if (!peers.isEmpty()) playmate = peers.get(child.getRandom().nextInt(Math.min(8, peers.size())));
            }
        }
        if (activity == Activity.WATCH && parent != null) {
            double distance = child.distanceToSqr(parent);
            child.getLookControl().setLookAt(parent, 30, 30);
            if (distance <= 25 && distance >= 6.25) {
                navigation.stopPilotPath();
                child.setResidenceActivity("child_watching");
                if (child.tickCount % 100 == Math.floorMod(child.getUUID().hashCode(), 100))
                    parent.getLookControl().setLookAt(child, 20, 20);
                return;
            }
            child.setResidenceActivity("child_following");
            if (now >= destinationAt) {
                destination = null;
                for (int attempt = 0; attempt < 4 && destination == null; attempt++) {
                    var spot = around(level, parent.blockPosition(), 3, 96);
                    if (spot != null && parent.position().distanceToSqr(Vec3.atBottomCenterOf(spot)) >= 6.25) destination = spot;
                }
                destinationAt = now + 60;
            }
        } else {
            child.setResidenceActivity(activity == Activity.PLAY ? "child_playing" : "child_wandering");
            if (playmate != null && playmate.isAlive() && child.distanceToSqr(playmate) < 100)
                child.getLookControl().setLookAt(playmate, 25, 25);
            if (now >= destinationAt) {
                BlockPos centre = playmate != null && playmate.isAlive()
                        && playmate.blockPosition().distSqr(home()) <= 12 * 12 ? playmate.blockPosition() : home();
                destination = around(level, centre, activity == Activity.PLAY ? 5 : 9, 16);
                destinationAt = now + 80 + child.getRandom().nextInt(121);
            }
            if (activity == Activity.PLAY && child.tickCount % 80 == Math.floorMod(child.getUUID().hashCode(), 80)
                    && child.getRandom().nextInt(4) == 0 && HumanStreetRestGoal.safeGround(child, level))
                child.getJumpControl().jump();
        }
        if (destination != null) move(level, destination, now);
    }

    private void clearRest() {
        if (child.getPose() == Pose.SLEEPING && child.getSleepingPos().isEmpty()) child.setPose(Pose.STANDING);
    }

    private @Nullable BlockPos around(ServerLevel level, BlockPos centre, int radius, int homeRadius) {
        for (int attempt = 0; attempt < 8; attempt++) {
            int dx = child.getRandom().nextInt(-radius, radius + 1), dz = child.getRandom().nextInt(-radius, radius + 1);
            for (int dy : new int[]{0, -1, 1, -2, 2}) {
                BlockPos at = centre.offset(dx, dy, dz);
                if (at.distSqr(home()) > homeRadius * homeRadius || !level.isPositionEntityTicking(at)) continue;
                BlockPos node = HumanDoorPassage.standingNode(level, at);
                if (node != null && safe(level, node)) return node;
            }
        }
        return null;
    }

    private boolean safe(ServerLevel level, BlockPos node) {
        if (!level.isPositionEntityTicking(node) || !level.hasChunkAt(node.below())
                || Math.abs(node.getY() - home().getY()) > 8) return false;
        var floor = level.getBlockState(node.below());
        var feet = level.getBlockState(node);
        if (floor.is(Blocks.FARMLAND) || floor.is(Blocks.MAGMA_BLOCK) || floor.is(Blocks.CACTUS)
                || floor.is(Blocks.CAMPFIRE) || floor.is(Blocks.SOUL_CAMPFIRE)
                || feet.getBlock() instanceof CropBlock || feet.is(Blocks.SWEET_BERRY_BUSH)
                || !level.getFluidState(node).isEmpty() || !level.getFluidState(node.below()).isEmpty()) return false;
        return HumanDoorPassage.standingNode(level, node) != null;
    }

    private void move(ServerLevel level, BlockPos target, long now) {
        var navigation = (SettlementGroundNavigation) child.getNavigation();
        if (child.position().distanceToSqr(progress) > .25) { progress = child.position(); progressAt = now; }
        if (!navigation.isDone() && now - progressAt > 120) {
            navigation.stopPilotPath(); destination = null; pathAt = now + 80; progressAt = now; return;
        }
        if (now < pathAt || !navigation.isDone()) return;
        pathAt = now + 40 + Math.floorMod(child.getUUID().hashCode(), 40);
        Vec3 delta = Vec3.atBottomCenterOf(target).subtract(child.position());
        BlockPos next = delta.lengthSqr() > 100 ? BlockPos.containing(child.position().add(delta.normalize().scale(8))) : target;
        var choices = new ArrayList<BlockPos>();
        for (BlockPos p : BlockPos.betweenClosed(next.offset(-1, -2, -1), next.offset(1, 2, 1))) {
            if (!level.isPositionEntityTicking(p)) continue;
            var node = HumanDoorPassage.standingNode(level, p);
            if (node != null && safe(level, node) && !choices.contains(node)) choices.add(node);
        }
        if (choices.isEmpty()) return;
        var search = navigation.findResidencePath(level, choices, null);
        if (search.result() == SettlementGroundNavigation.StartResult.BUDGET_EXHAUSTED) { pathAt = now + 5; return; }
        var path = search.path();
        if (search.result() != SettlementGroundNavigation.StartResult.STARTED || path == null) return;
        for (int i = 1; i < path.getNodeCount(); i++) if (!safe(level, path.getNodePos(i))) return;
        navigation.followResidencePath(path); progressAt = now; progress = child.position();
    }
}
