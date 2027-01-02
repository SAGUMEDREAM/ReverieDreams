package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.HumanEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Ordinary ground navigation except while it owns a short, budgeted pilot path.
 */
public final class SettlementGroundNavigation extends GroundPathNavigation {
    private static final int MAX_LEG = 10;
    static final int MAX_LEG_SQR = MAX_LEG * MAX_LEG;
    static final int RESIDENCE_RANGE = 48;
    private static final int SEARCH_DISTANCE = 12;
    private static final int SEARCH_PADDING = 8;
    private static final int FOLLOW_PADDING = 2;
    private Path pilotPath;
    private boolean pilotControl;
    private final Map<BlockPos, Long> openedDoors = new LinkedHashMap<>();

    public record ResidenceSearch(StartResult result, @Nullable Path path) {}

    public enum StartResult {STARTED, UNAVAILABLE, BUDGET_EXHAUSTED}

    public SettlementGroundNavigation(Mob mob, Level level) {
        super(mob, level);
    }

    @Override
    protected PathFinder createPathFinder(int maxVisitedNodes) {
        if (!(this.mob instanceof HumanEntity)) return super.createPathFinder(maxVisitedNodes);
        this.nodeEvaluator = new HumanWalkNodeEvaluator();
        this.nodeEvaluator.setCanPassDoors(true);
        this.nodeEvaluator.setCanOpenDoors(this.mob instanceof HumanEntity);
        return new PathFinder(this.nodeEvaluator, maxVisitedNodes);
    }

    /** At most one residence search per tick, sharing the existing per-dimension two-search budget. */
    public ResidenceSearch findResidencePath(ServerLevel level, Collection<BlockPos> destinations, @Nullable BlockPos from) {
        if (!(this.nodeEvaluator instanceof HumanWalkNodeEvaluator evaluator))
            throw new IllegalStateException("Residence navigation requires a human");
        BlockPos start = from == null ? this.mob.blockPosition() : from;
        Set<BlockPos> targets = new HashSet<>();
        int minX = Math.min(start.getX(), this.mob.getBlockX()), maxX = Math.max(start.getX(), this.mob.getBlockX());
        int minY = Math.min(start.getY(), this.mob.getBlockY()), maxY = Math.max(start.getY(), this.mob.getBlockY());
        int minZ = Math.min(start.getZ(), this.mob.getBlockZ()), maxZ = Math.max(start.getZ(), this.mob.getBlockZ());
        for (BlockPos destination : destinations) {
            if (start.distSqr(destination) > RESIDENCE_RANGE * RESIDENCE_RANGE || !level.isPositionEntityTicking(destination)) continue;
            targets.add(destination.immutable());
            minX = Math.min(minX, destination.getX()); maxX = Math.max(maxX, destination.getX());
            minY = Math.min(minY, destination.getY()); maxY = Math.max(maxY, destination.getY());
            minZ = Math.min(minZ, destination.getZ()); maxZ = Math.max(maxZ, destination.getZ());
        }
        SettlementPilotData data = SettlementPilotData.getOrCreate(level);
        BlockPos min = new BlockPos(minX - 8, minY - 8, minZ - 8), max = new BlockPos(maxX + 8, maxY + 8, maxZ + 8);
        if (targets.isEmpty() || !regionLoaded(level, min, max, 0)) {
            data.withdrawPathRequest(this.mob.getUUID());
            return new ResidenceSearch(StartResult.UNAVAILABLE, null);
        }
        if (!data.takeResidencePathBudget(level.getGameTime(), this.mob.getUUID()))
            return new ResidenceSearch(StartResult.BUDGET_EXHAUSTED, null);
        Path candidate;
        evaluator.searchStart = from;
        try {
            candidate = new PathFinder(evaluator, 512).findPath(new PathNavigationRegion(level, min, max), this.mob, targets, 64, 0, 1);
        } finally {
            evaluator.searchStart = null;
        }
        if (candidate == null || !candidate.canReach()) return new ResidenceSearch(StartResult.UNAVAILABLE, candidate);
        for (int i = 0; i < candidate.getNodeCount(); i++)
            if (!level.isPositionEntityTicking(candidate.getNodePos(i))) return new ResidenceSearch(StartResult.UNAVAILABLE, null);
        return new ResidenceSearch(StartResult.STARTED, candidate);
    }

    void followResidencePath(Path path) {
        this.followResidencePath(path, .8);
    }

    void followFarmPath(Path path) {
        // Mob.setSpeed sets both acceleration and forward input. Match the walking player's
        // 0.1 ground acceleration with the resident's default 0.25 movement attribute.
        this.followResidencePath(path, Math.sqrt(.1) / .25);
    }

    private void followResidencePath(Path path, double speed) {
        this.stop();
        this.hasDelayedRecomputation = false;
        if (this.moveTo(path, speed)) {
            // Residence searches bypass createPath(), which normally resets these
            // trackers. Time spent on an abandoned route must not expire this one.
            this.timeoutCachedNode = BlockPos.ZERO;
            this.timeoutTimer = 0L;
            this.timeoutLimit = 0.0;
            this.lastTimeoutCheck = this.level.getGameTime();
            this.pilotPath = path;
        }
    }

    @Override
    public boolean canCutCorner(PathType type) {
        return !(this.mob instanceof HumanEntity && this.pilotControl) && super.canCutCorner(type);
    }

    @Override
    protected void followThePath() {
        if (!(this.mob instanceof HumanEntity) || !this.pilotControl) { super.followThePath(); return; }
        this.maxDistanceToWaypoint = .2F;
        BlockPos node = this.path.getNextNodePos();
        // A replacement path starts in the cell the resident already occupies. In a crowd,
        // pushing can keep them just off its exact centre and repeatedly restart node zero.
        // Skip only that initial cell, only for a clear, flat, cardinal move from the actual body.
        if(this.path.getNextNodeIndex()==0&&this.path.getNodeCount()>1
                &&node.getX()==this.mob.getBlockX()&&node.getZ()==this.mob.getBlockZ()){
            var next=this.path.getNodePos(1);double nextFloor=HumanDoorPassage.floorLevel(this.level,next);
            if(Math.abs(next.getX()-node.getX())+Math.abs(next.getZ()-node.getZ())==1
                    &&Math.abs(nextFloor-this.mob.getY())<.1){
                var sweep=this.mob.getBoundingBox().expandTowards(next.getX()+.5-this.mob.getX(),
                        nextFloor-this.mob.getY(),next.getZ()+.5-this.mob.getZ()).deflate(.001);
                if(this.level.noCollision(this.mob,sweep)){this.path.advance();node=this.path.getNextNodePos();}
            }
        }
        double floor = HumanDoorPassage.floorLevel(this.level, node);
        if (Math.abs(this.mob.getX() - node.getX() - .5) < .2
                && Math.abs(this.mob.getZ() - node.getZ() - .5) < .2
                && Math.abs(this.mob.getY() - floor) < .6) this.path.advance();
        this.doStuckDetection(this.getTempMobPos());
    }

    @Override
    protected double getGroundY(Vec3 target) {
        return this.mob instanceof HumanEntity ? HumanDoorPassage.floorLevel(this.level, BlockPos.containing(target)) : super.getGroundY(target);
    }

    /** Only close doors this navigator opened, after everybody has cleared the doorway. */
    public void tickResidenceDoors() {
        if (!(this.level instanceof ServerLevel server) || this.openedDoors.isEmpty()) return;
        long now = server.getGameTime();
        var iterator = this.openedDoors.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            BlockPos pos = entry.getKey();
            var chunk = server.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
            if (chunk == null) { iterator.remove(); continue; }
            var state = chunk.getBlockState(pos);
            if (!(state.getBlock() instanceof DoorBlock door) || !state.getValue(DoorBlock.OPEN)
                    || state.getValue(DoorBlock.POWERED)) { iterator.remove(); continue; }
            if (now - entry.getValue() < 20 || this.mob.distanceToSqr(pos.getX() + .5, pos.getY(), pos.getZ() + .5) < 4) continue;
            if (server.getEntitiesOfClass(LivingEntity.class, new AABB(pos).expandTowards(0, 1, 0).inflate(.5), LivingEntity::isAlive).isEmpty()) {
                door.setOpen(this.mob, server, state, pos, false);
                iterator.remove();
            }
        }
    }

    private void openPathDoors() {
        if (!(this.mob instanceof HumanEntity) || !(this.level instanceof ServerLevel server)) return;
        Path path = this.getPath();
        if (path == null || path.isDone()) return;
        for (int i = path.getNextNodeIndex(); i < Math.min(path.getNodeCount(), path.getNextNodeIndex() + 3); i++) {
            BlockPos pos = path.getNodePos(i);
            if (this.mob.distanceToSqr(pos.getX() + .5, pos.getY(), pos.getZ() + .5) > 6.25) continue;
            var state = server.getBlockState(pos);
            if (!(state.getBlock() instanceof DoorBlock)) continue;
            pos = HumanDoorPassage.lower(pos, state);
            if (!HumanDoorPassage.isPassage(server, pos)) { this.stopPilotPath(); return; }
            state = server.getBlockState(pos);
            if (!state.getValue(DoorBlock.OPEN)) {
                ((DoorBlock) state.getBlock()).setOpen(this.mob, server, state, pos, true);
                this.openedDoors.put(pos.immutable(), server.getGameTime());
            }
        }
    }

    void beginPilotControl() {
        this.stop();
        this.hasDelayedRecomputation = false;
        this.pilotControl = true;
    }

    void endPilotControl() {
        this.stopPilotPath();
        this.pilotControl = false;
    }

    StartResult startPilotPath(ServerLevel level, BlockPos destination, SettlementPilotData data) {
        return this.startPilotPath(level, List.of(destination), data);
    }

    StartResult startPilotPath(ServerLevel level, Collection<BlockPos> destinations, SettlementPilotData data) {
        BlockPos from = this.mob.blockPosition();
        Set<BlockPos> reachableTargets = new HashSet<>();
        for (BlockPos destination : destinations) {
            if (from.distSqr(destination) > MAX_LEG_SQR || !level.isPositionEntityTicking(destination))
                continue;
            var chunk = level.getChunkSource().getChunkNow(destination.getX() >> 4, destination.getZ() >> 4);
            // A station is a feet position. Reject solid targets before vanilla attempts a partial approach.
            if (chunk != null && !chunk.getBlockState(destination).isSolidRender()
                    && !chunk.getBlockState(destination.above()).isSolidRender()) {
                reachableTargets.add(destination);
            }
        }
        if (reachableTargets.isEmpty() || !regionLoaded(level, from, from, SEARCH_DISTANCE + SEARCH_PADDING)) {
            data.withdrawPathRequest(this.mob.getUUID());
            return StartResult.UNAVAILABLE;
        }
        if (!data.takePathBudget(level.getGameTime(), this.mob.getUUID())) {
            return StartResult.BUDGET_EXHAUSTED;
        }

        // Bypass the vanilla target-height search and set an explicit range; sites are feet positions.
        this.stop();
        this.hasDelayedRecomputation = false;
        Path candidate = super.createPath(reachableTargets, SEARCH_PADDING, false, 0, SEARCH_DISTANCE);
        if (candidate == null || !candidate.canReach()) {
            return StartResult.UNAVAILABLE;
        }
        for (int i = 0; i < candidate.getNodeCount(); i++) {
            if (!level.isPositionEntityTicking(candidate.getNodePos(i))) {
                return StartResult.UNAVAILABLE;
            }
        }
        if (!this.moveTo(candidate, 0.9)) {
            return StartResult.UNAVAILABLE;
        }
        this.pilotPath = candidate;
        return StartResult.STARTED;
    }

    @Override
    public void tick() {
        if (this.pilotPath != null && this.getPath() == this.pilotPath) {
            if (!(this.level instanceof ServerLevel server) || SettlementDutyGoal.isInterrupted(this.mob)) {
                this.stopPilotPath();
                return;
            }
            if (!this.pilotPath.isDone()) {
                int index = this.pilotPath.getNextNodeIndex();
                BlockPos from = this.mob.blockPosition();
                // Vanilla may advance past the current node in this tick, so cover the following node too.
                for (int i = index; i <= index + 1 && i < this.pilotPath.getNodeCount(); i++) {
                    BlockPos next = this.pilotPath.getNodePos(i);
                    if (from.distSqr(next) > 16 || !server.isPositionEntityTicking(next)
                            || !regionLoaded(server, from, next, FOLLOW_PADDING)) {
                        this.stopPilotPath();
                        return;
                    }
                }
            }
        }
        this.openPathDoors();
        super.tick();
    }

    @Override
    public void recomputePath() {
        if (!this.pilotControl) {
            super.recomputePath();
        }
        // Pilot paths never bypass the per-dimension budget via vanilla's block-update callback.
    }

    void stopPilotPath() {
        if (this.pilotPath != null && this.getPath() == this.pilotPath) {
            this.stop();
            this.hasDelayedRecomputation = false;
        }
        this.pilotPath = null;
    }

    private static boolean regionLoaded(ServerLevel level, BlockPos a, BlockPos b, int padding) {
        int minX = (Math.min(a.getX(), b.getX()) - padding) >> 4;
        int maxX = (Math.max(a.getX(), b.getX()) + padding) >> 4;
        int minZ = (Math.min(a.getZ(), b.getZ()) - padding) >> 4;
        int maxZ = (Math.max(a.getZ(), b.getZ()) + padding) >> 4;
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                if (level.getChunkSource().getChunkNow(x, z) == null) {
                    return false;
                }
            }
        }
        return true;
    }
}
