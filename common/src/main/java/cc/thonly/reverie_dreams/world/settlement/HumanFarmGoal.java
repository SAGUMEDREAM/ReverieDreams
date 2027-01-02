package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.block.base.AbstractCropBlock;
import cc.thonly.reverie_dreams.entity.HumanEntity;
import cc.thonly.reverie_dreams.entity.ai.goal.work.NPCFarmGoal;
import cc.thonly.reverie_dreams.entity.ai.work.FarmTransaction;
import cc.thonly.reverie_dreams.entity.ai.work.WorkClaims;
import cc.thonly.reverie_dreams.inventory.NPCWorkInventory;
import cc.thonly.reverie_dreams.inventory.storage.StorageTransfer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import cc.thonly.reverie_dreams.registry.content.block.RDCropBlocks;
import cc.thonly.reverie_dreams.registry.content.item.RDIngredientItems;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoFarmField;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Real crop work with roster allocation, distinct work areas and short-lived task claims. */
public final class HumanFarmGoal extends Goal {
    private static final int SEARCH_RADIUS = 12;
    private final HumanEntity human;
    private GensokyoFarmField field;
    private BlockPos cropTarget;
    private BlockPos cropStand;
    private long cropSelectedAt;
    private long nextClaimRenewal;
    private BlockPos workArea;
    private boolean enteredArea;
    private long nextAreaAt;
    private long areaSelectedAt;
    private List<BlockPos> workAreas = List.of();
    private int workSlot;
    private int fieldWorkers = 1;
    private final HumanFarmTasks tasks = new HumanFarmTasks();
    private ItemEntity pickupTarget;
    private List<ItemStack> harvestProducts = List.of();
    private long nextPickupScan;
    private long pickupUntil;
    private long nextPath;
    private long nextCropScan;
    private long progressAt;
    private long nextCheck;
    private boolean lastWorking;
    private Vec3 progress;
    private boolean returning;
    private int routeFailures;
    private long workUntil;
    private HumanFarmRoute.Search routeSearch;
    private List<BlockPos> route = List.of();
    private BlockPos routeDestination;
    private int routeIndex;
    private int scheduledIndex;
    private BlockPos scheduledStand;
    private int legLookahead = 24;
    private final Map<Long,Long> blockedRoads = new HashMap<>();
    private final Map<BlockPos, Long> unavailable = new HashMap<>();

    public HumanFarmGoal(HumanEntity human) {
        this.human = human;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (this.human.isChild() || !(this.human.level() instanceof ServerLevel level) || this.human.residenceBed() == null
                || this.human.isTame() || !this.human.isAlive() || SettlementPilotData.hasAssignment(this.human)
                || SettlementDutyGoal.isInterrupted(this.human) || this.human.settlementTradeSession().isActive()
                || this.human.economy().visit() != null
                || !(level.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator generator))
            return false;
        boolean working = HumanResidenceGoal.routine(this.human).isWorking(level.getOverworldClockTime());
        if (working == this.lastWorking && level.getGameTime() < this.nextCheck) return false;
        this.lastWorking = working;
        this.nextCheck = level.getGameTime() + 100 + Math.floorMod(this.human.getUUID().hashCode(), 40);
        var data = HumanEconomy.existing(level);
        var account = data == null ? null : data.account(this.human.getUUID());
        if (account == null || account.retired() || !agricultural(account.profession())) return false;
        boolean resuming = this.human.residenceActivity().startsWith("farm_")
                && !this.human.residenceActivity().equals("farm_returned");
        if (!working && !resuming)
            return false;
        var prepared = generator.prepareAuthoredStructures(level);
        if (!prepared.isDone() || prepared.isCompletedExceptionally()) return false;
        var assignment = HumanFarmAssignments.get(level, prepared.join(), this.human);
        this.field = assignment == null ? null : assignment.field();
        if (this.field == null) {
            this.human.setFarmParcel(-1);
            if (this.human.residenceActivity().startsWith("farm_"))
                this.human.setResidenceActivity("at_home");
            return false;
        }
        // Replace legacy overcrowded ordinary assignments; authored families keep their shared field.
        if (this.human.farmHousehold() != null) {
            var saved = prepared.join().humanFarmField(this.human.farmHousehold().parcel()).orElse(null);
            if (saved != null && matches(account.profession(), saved.crop())) this.field = saved;
        }
        this.human.setFarmParcel(this.field.parcel());
        this.workSlot = assignment.slot();
        this.fieldWorkers = assignment.workers();
        this.workAreas = prepared.join().humanFarmWorkAreas(this.field.parcel());
        this.returning = !working;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        if (this.human.isChild() || !(this.human.level() instanceof ServerLevel level) || this.field == null
                || this.human.residenceBed() == null || this.human.economy().visit() != null
                || !this.human.isAlive() || this.human.isTame() || SettlementPilotData.hasAssignment(this.human))
            return false;
        if(SettlementDutyGoal.isInterrupted(this.human)||this.human.settlementTradeSession().isActive())return false;
        return true;
    }

    @Override
    public boolean requiresUpdateEveryTick() { return true; }

    @Override
    public void start() {
        var navigation = (SettlementGroundNavigation) this.human.getNavigation();
        navigation.beginPilotControl();
        this.human.showFarmTool(!this.returning);
        this.progress = this.human.position();
        this.progressAt = this.human.level().getGameTime();
        this.nextPath = 0;
        this.routeFailures = 0;
        this.workUntil = 0;
        this.nextCropScan = 0;
        WorkClaims.of(this.human.level()).release(this.human.getUUID());
        this.tasks.reset();
        this.pickupTarget = null;
        this.harvestProducts = List.of();
        this.cropTarget = null;
        this.cropStand = null;
        this.workArea = null;
        this.nextAreaAt = 0;
        this.routeSearch = null;
        this.routeDestination = null;
        this.route = List.of();
        this.human.setResidenceActivity(this.returning ? "farm_returning" : "farm_commuting");
    }

    @Override
    public void stop() {
        // Preserve the return commute without advertising production after an interruption.
        if ("farm_working".equals(this.human.residenceActivity()))
            this.human.setResidenceActivity("farm_commuting");
        WorkClaims.of(this.human.level()).release(this.human.getUUID());
        this.tasks.reset();
        this.harvestProducts = List.of();
        this.human.showFarmTool(false);
        this.nextCheck = 0;
        ((SettlementGroundNavigation) this.human.getNavigation()).endPilotControl();
        if (this.human.level() instanceof ServerLevel level) {
            SettlementPilotData.getOrCreate(level).withdrawPathRequest(this.human.getUUID());
            HumanFarmRoute.withdraw(level,this.human.getUUID());
        }
        this.field = null;
        this.pickupTarget = null;
        this.cropTarget = null;
        this.cropStand = null;
        this.workArea = null;
    }

    @Override
    public void tick() {
        if (this.human.isChild() || !(this.human.level() instanceof ServerLevel level) || this.field == null
                || this.human.residenceBed() == null || this.human.economy().visit() != null) return;
        long now = level.getGameTime();
        var navigation = (SettlementGroundNavigation) this.human.getNavigation();
        var routine = HumanResidenceGoal.routine(this.human);
        boolean goHome = !routine.isWorking(level.getOverworldClockTime());
        if (this.returning != goHome) {
            HumanFarmRoute.withdraw(level, this.human.getUUID());
            SettlementPilotData.getOrCreate(level).withdrawPathRequest(this.human.getUUID());
            this.returning = goHome;
            this.start();
        }
        if (this.human.position().distanceToSqr(this.progress) >= .25) {
            this.progress = this.human.position();
            this.progressAt = now;
            this.areaSelectedAt = now;
        } else if (!navigation.isDone() && now - this.progressAt > 120) {
            navigation.stopPilotPath();
            if (this.cropTarget != null) this.unavailable.put(this.cropTarget, now + 1200);
            this.clearCrop(level);
            if (this.pickupTarget != null) this.rejectPickup(level, now);
            if (this.workArea != null) this.unavailable.put(this.workArea, now + 1200);
            this.workArea = null;
            this.nextPath = now + 100;
        }

        if (this.returning) {
            this.human.setResidenceActivity("farm_returning");
            // Hand off to the local gathering goal once back in the home neighbourhood.
            boolean gather = HumanResidenceGoal.isGatheringTime(routine, level.getOverworldClockTime())
                    && this.human.blockPosition().distSqr(this.human.residenceBed()) <= 16 * 16;
            if (gather || nearAny(level, this.human, SettlementBed.humanApproaches(level, this.human.residenceBed()))) {
                navigation.stopPilotPath();
                this.human.setResidenceActivity(gather ? "gathering" : "at_home");
                this.human.showFarmTool(false);
                this.returning = false;
                this.field = null;
                return;
            }
            if (now >= this.nextPath && navigation.isDone())
                this.moveToward(level, navigation, this.human.residenceBed(), now);
            return;
        }

        // Finish the current harvesting action before selecting another crop or patrol leg.
        // This is real work time, and must not be misreported as a new commute on the next tick.
        if (now < this.workUntil) {
            navigation.stopPilotPath();
            this.areaSelectedAt = now;
            this.human.setResidenceActivity("farm_working");
            return;
        }
        // Another worker/player may have harvested and replanted this crop while we were walking.
        // Never keep walking to (or renewing a claim on) a young plant.
        if (this.cropTarget != null && !this.validCropTarget(level, now)) {
            navigation.stopPilotPath();
            this.clearCrop(level);
            this.nextCropScan = now;
            this.nextPath = 0;
        }
        if (this.collectHarvest(level, navigation, now)) {
            this.areaSelectedAt = now;
            return;
        }
        if (this.workArea == null && now >= this.nextAreaAt) this.selectWorkArea(level, now);
        if (!this.enteredArea && HumanFarmTasks.inWorkArea(this.human.blockPosition(), this.workArea)) {
            this.enteredArea = true;
            // Commute time is not an empty-area inspection. Always scan after arrival.
            this.nextCropScan = now;
            this.nextAreaAt = now + 100;
        }
        if (this.cropTarget == null && now >= this.nextCropScan)
            this.cropTarget = this.findCrop(level, now);
        if (this.cropTarget != null) {
            if (nearCrop(this.human, this.cropTarget)) {
                this.human.setResidenceActivity("farm_working");
                navigation.stopPilotPath();
                this.harvest(level, this.cropTarget, now);
                return;
            }
            this.human.setResidenceActivity("farm_going_to_crop");
            if (now >= this.nextPath && navigation.isDone())
                this.moveToCrop(level, navigation, this.cropTarget, now);
            return;
        }

        if (this.workArea == null) {
            navigation.stopPilotPath();
            this.human.setResidenceActivity("farm_waiting_for_chunks");
            return;
        }
        if (near(this.human, this.workArea)) {
            navigation.stopPilotPath();
            this.human.setResidenceActivity("farm_waiting_for_crops");
            if (now >= this.nextAreaAt) this.selectWorkArea(level, now);
        } else {
            this.human.setResidenceActivity("farm_commuting");
            if (now >= this.nextPath && navigation.isDone()) {
                if (this.human.blockPosition().distSqr(this.workArea) <= 32 * 32)
                    this.moveWithinField(level, navigation, now);
                else this.moveToward(level, navigation, this.workArea, now);
            }
        }
    }

    private void moveToCrop(ServerLevel level, SettlementGroundNavigation navigation, BlockPos crop, long now) {
        var result = navigation.findResidencePath(level, List.of(this.cropStand), null);
        this.nextPath = now + 2;
        if (result.result() == SettlementGroundNavigation.StartResult.STARTED) {
            navigation.followFarmPath(result.path());
            this.progressAt = now;
            this.progress = this.human.position();
        } else if (result.result() == SettlementGroundNavigation.StartResult.BUDGET_EXHAUSTED) {
            this.nextPath = now + 2 + Math.floorMod(this.human.getUUID().hashCode(), 3);
        } else {
            this.unavailable.put(crop.immutable(), now + 1200);
            this.clearCrop(level);
            this.nextCropScan = now + 100;
        }
    }

    private void clearCrop(ServerLevel level) {
        WorkClaims.of(level).release(this.human.getUUID());
        this.cropTarget = null;
        this.cropStand = null;
    }

    private boolean validCropTarget(ServerLevel level, long now) {
        boolean loaded = level.isPositionEntityTicking(this.cropTarget) && level.hasChunkAt(this.cropTarget);
        boolean valid = HumanFarmTasks.validCrop(loaded,
                loaded && level.getBlockState(this.cropTarget).is(this.field.crop()),
                loaded && NPCFarmGoal.isCrop(this.cropTarget, level), this.cropSelectedAt, now);
        if (!valid) {
            if (now - this.cropSelectedAt >= HumanFarmTasks.TARGET_TIMEOUT)
                this.unavailable.put(this.cropTarget, now + 200);
            return false;
        }
        if (now < this.nextClaimRenewal) return true;
        this.nextClaimRenewal = now + 40;
        return WorkClaims.of(level).take(List.of(this.cropTarget, new HumanFarmTasks.Stand(this.cropStand)),
                this.human.getUUID(), now);
    }

    private void selectWorkArea(ServerLevel level, long now) {
        this.workArea = null;
        this.enteredArea = false;
        // Bounded metadata scan; unloaded tiles are skipped, never force-loaded.
        for (int checked = 0; checked < this.workAreas.size(); checked++) {
            var next = this.tasks.nextArea(this.workAreas, this.workSlot, this.fieldWorkers);
            if (this.isUnavailable(next, now) || !level.isPositionEntityTicking(next)) continue;
            this.workArea = next;
            break;
        }
        this.areaSelectedAt = now;
        this.nextAreaAt = now + 100;
        this.nextCropScan = now;
        this.nextPath = now;
        // Also prevent a failed last route leg from being reused for another work tile.
        this.routeDestination = null;
        this.route = List.of();
        this.routeSearch = null;
        HumanFarmRoute.withdraw(level, this.human.getUUID());
    }

    private void moveWithinField(ServerLevel level, SettlementGroundNavigation navigation, long now) {
        if (now - this.areaSelectedAt > 240) {
            this.unavailable.put(this.workArea, now + 1200);
            this.selectWorkArea(level, now);
            return;
        }
        var result = navigation.findResidencePath(level, List.of(this.workArea), null);
        this.nextPath = now + 2;
        if (result.result() == SettlementGroundNavigation.StartResult.STARTED) {
            navigation.followFarmPath(result.path());
            this.progressAt = now;
            this.progress = this.human.position();
        } else if (result.result() == SettlementGroundNavigation.StartResult.UNAVAILABLE) {
            this.unavailable.put(this.workArea, now + 1200);
            this.selectWorkArea(level, now);
            this.nextPath = now + 20;
        }
    }

    private void moveToward(ServerLevel level, SettlementGroundNavigation navigation, BlockPos destination, long now) {
        var roads=((GensokyoChunkGenerator)level.getChunkSource().getGenerator()).mapData().roads();
        if(!destination.equals(this.routeDestination)){
            this.routeDestination=destination.immutable();this.route=List.of();this.routeSearch=null;
            this.routeIndex=0;this.legLookahead=24;this.routeFailures=0;
        }
        this.nextPath=now+1;
        if(this.route.isEmpty()){
            if(this.routeSearch==null){
                this.blockedRoads.values().removeIf(until->until<=now);
                this.routeSearch=new HumanFarmRoute.Search((x,z)->this.blockedRoads.containsKey(BlockPos.asLong(x,0,z))
                        ?Short.MIN_VALUE:roads.pavementY(x,z),this.human.blockPosition(),destination);
            }
            if(!this.routeSearch.done()&&HumanFarmRoute.takeBudget(level,this.human.getUUID()))this.routeSearch.advance(256);
            if(!this.routeSearch.done()){this.human.setResidenceActivity(this.returning?"farm_returning":"farm_planning_route");return;}
            HumanFarmRoute.withdraw(level,this.human.getUUID());
            this.route=this.routeSearch.route();this.routeSearch=null;
            this.scheduledIndex = 0;
            this.scheduledStand = null;
            if(this.route.isEmpty()){this.human.setResidenceActivity("farm_route_blocked");this.nextPath=now+600;return;}
        }
        if (this.scheduledStand != null && near(this.human, this.scheduledStand)) {
            this.routeIndex = this.scheduledIndex;
            this.legLookahead = 24;
            this.routeFailures = 0;
        } else if (this.scheduledStand != null) {
            this.legLookahead = Math.max(1, this.legLookahead / 2);
        }
        this.scheduledStand = null;
        this.routeIndex = HumanFarmRoute.resumeIndex(this.route, this.routeIndex,
                Math.max(this.routeIndex, this.scheduledIndex), this.human.blockPosition());
        List<BlockPos> targets = List.of();
        int selected = this.routeIndex;
        boolean loadedOption = false;
        for(int index=Math.min(this.route.size()-1,this.routeIndex+this.legLookahead);index>=this.routeIndex;index--){
            var planned=this.route.get(index);
            if(planned.distSqr(this.human.blockPosition())>40*40||!loadedLeg(level,this.human.blockPosition(),planned))continue;
            loadedOption=true;
            if (this.returning && index == this.route.size() - 1) {
                var approaches = SettlementBed.humanApproaches(level, destination);
                if (!approaches.isEmpty()) {
                    targets = approaches;
                    selected = index;
                    break;
                }
                continue;
            }
            var stand = standingNear(level, planned);
            if (stand != null && !stand.equals(this.human.blockPosition())) {
                targets = List.of(stand);
                selected = index;
                break;
            }
        }
        if (targets.isEmpty()) {
            if(loadedOption){
                var bad=this.route.get(this.routeIndex);this.blockedRoads.put(BlockPos.asLong(bad.getX(),0,bad.getZ()),now+1200);
                this.route=List.of();this.routeIndex=0;this.legLookahead=24;
                this.human.setResidenceActivity("farm_route_blocked");this.nextPath=now+200;
            }else{
                this.human.setResidenceActivity(this.returning?"farm_return_waiting_for_chunks":"farm_waiting_for_chunks");this.nextPath=now+40;
            }return;
        }
        var search = navigation.findResidencePath(level, targets, null);
        if (search.result() == SettlementGroundNavigation.StartResult.STARTED) {
            navigation.followFarmPath(search.path());
            this.scheduledIndex = selected;
            this.scheduledStand = search.path().getTarget();
            this.nextPath = now + 2;
            this.progressAt = now;
            this.progress = this.human.position();
        } else if (search.result() == SettlementGroundNavigation.StartResult.BUDGET_EXHAUSTED) {
            this.nextPath = now + 2 + Math.floorMod(this.human.getUUID().hashCode(), 3);
        } else {
            this.nextPath=now+10;
            if(this.legLookahead>1){this.legLookahead=Math.max(1,this.legLookahead/2);return;}
            if(++this.routeFailures>=3){
                var bad=this.route.get(this.routeIndex);
                this.blockedRoads.put(BlockPos.asLong(bad.getX(),0,bad.getZ()),now+1200);
                this.route=List.of();this.routeIndex=0;this.legLookahead=24;this.routeFailures=0;
                this.human.setResidenceActivity("farm_route_blocked");this.nextPath=now+200;
            }
        }
    }

    private static boolean loadedLeg(ServerLevel level,BlockPos from,BlockPos to){
        if(!level.isPositionEntityTicking(to))return false;
        for(int x=(Math.min(from.getX(),to.getX())-8)>>4;x<=(Math.max(from.getX(),to.getX())+8)>>4;x++)
            for(int z=(Math.min(from.getZ(),to.getZ())-8)>>4;z<=(Math.max(from.getZ(),to.getZ())+8)>>4;z++)
                if(level.getChunkSource().getChunkNow(x,z)==null)return false;
        return true;
    }
    private static BlockPos standingNear(ServerLevel level,BlockPos planned){
        for(int distance=0;distance<=2;distance++)for(int dx=-distance;dx<=distance;dx++)for(int dz=-distance;dz<=distance;dz++){
            if(Math.max(Math.abs(dx),Math.abs(dz))!=distance)continue;
            for(int dy:new int[]{0,1,-1,2,-2,3,-3,4,-4}){
                var p=planned.offset(dx,dy,dz);var chunk=level.getChunkSource().getChunkNow(p.getX()>>4,p.getZ()>>4);
                if(chunk==null||!level.isPositionEntityTicking(p))continue;
                var node=HumanDoorPassage.standingNode(chunk,p);if(node!=null)return node;
            }
        }return null;
    }

    private BlockPos findCrop(ServerLevel level, long now) {
        this.nextCropScan = now + 60 + Math.floorMod(this.human.getUUID().hashCode(), 20);
        // Reach the assigned work zone first, rather than everybody harvesting at the same entrance.
        if (!HumanFarmTasks.inWorkArea(this.human.blockPosition(), this.workArea)) return null;
        var generator = (GensokyoChunkGenerator) level.getChunkSource().getGenerator();
        var structures = generator.prepareAuthoredStructures(level);
        if (!structures.isDone() || structures.isCompletedExceptionally()) return null;
        var candidates = structures.join().humanFarmWorkPositions(this.field.parcel(), this.human.blockPosition(), SEARCH_RADIUS)
                .stream().filter(pos -> {
                    if (!level.isPositionEntityTicking(pos) || !level.hasChunkAt(pos)
                            || this.isUnavailable(pos, now)) return false;
                    BlockState state = level.getBlockState(pos);
                    return state.is(this.field.crop()) && NPCFarmGoal.isCrop(pos, level);
                }).sorted(Comparator.comparingDouble((BlockPos pos) ->
                        this.human.blockPosition().distSqr(pos)
                                + (this.workArea == null ? 0 : this.workArea.distSqr(pos) * 2))).toList();
        var claims = WorkClaims.of(level);
        for (var pos : candidates) {
            if (!claims.available(pos, this.human.getUUID(), now)) continue;
            var stands = Direction.Plane.HORIZONTAL.stream().map(pos::relative)
                    .filter(stand -> level.isPositionEntityTicking(stand) && HumanDoorPassage.standable(level, stand))
                    .sorted(Comparator.comparingDouble(this.human.blockPosition()::distSqr)).toList();
            for (var stand : stands) {
                var standing = new HumanFarmTasks.Stand(stand);
                if (!claims.available(standing, this.human.getUUID(), now)
                        || !claims.take(List.of(pos, standing), this.human.getUUID(), now)) continue;
                this.cropStand = stand;
                this.cropSelectedAt = now;
                this.nextClaimRenewal = now + 40;
                // Cancel an old commute/patrol path before following the newly selected crop.
                ((SettlementGroundNavigation) this.human.getNavigation()).stopPilotPath();
                this.nextPath = now;
                return pos;
            }
        }
        return null;
    }

    private boolean isUnavailable(BlockPos pos, long now) {
        Long until = this.unavailable.get(pos);
        if (until == null) return false;
        if (until > now) return true;
        this.unavailable.remove(pos);
        return false;
    }

    private void harvest(ServerLevel level, BlockPos pos, long now) {
        try {
            this.harvestCrop(level, pos, now);
        } finally {
            this.clearCrop(level);
        }
    }

    private void harvestCrop(ServerLevel level, BlockPos pos, long now) {
        BlockState mature = level.getBlockState(pos);
        if (!mature.is(this.field.crop()) || !NPCFarmGoal.isCrop(pos, level)) {
            this.cropTarget = null;
            this.nextCropScan = now + 60;
            return;
        }
        var seed = mature.getCloneItemStack(level, pos, false);
        if (!(seed.getItem() instanceof BlockItem item) || item.getBlock() != mature.getBlock()) {
            this.unavailable.put(pos.immutable(), now + 1200);
            this.cropTarget = null;
            return;
        }
        BlockState young = mature.getBlock() instanceof AbstractCropBlock crop
                ? mature.setValue(crop.getAgeProperty(), 0)
                : ((CropBlock) mature.getBlock()).getStateForAge(0);
        if (!young.canSurvive(level, pos)) {
            this.unavailable.put(pos.immutable(), now + 1200);
            this.cropTarget = null;
            return;
        }
        var drops = Block.getDrops(mature, level, pos, level.getBlockEntity(pos), this.human, ItemStack.EMPTY);
        var result = FarmTransaction.harvest(mature, young, seed, this.human.getInventory(), drops,
                (old, next) -> level.isPositionEntityTicking(pos) && level.getBlockState(pos) == old
                        && next.canSurvive(level, pos) && level.setBlockAndUpdate(pos, next),
                stack -> Block.popResource(level, pos, stack));
        if (result == FarmTransaction.Result.SUCCESS) {
            level.levelEvent(2001, pos, Block.getId(mature));
            level.gameEvent(this.human, GameEvent.BLOCK_CHANGE, pos);
            this.human.swing(InteractionHand.MAIN_HAND);
            this.human.workSounds().harvested();
            this.creditHarvest(level, drops, seed);
            this.harvestProducts = drops.stream().map(ItemStack::copy).toList();
            this.nextPickupScan = now + 40;
            this.workUntil = now + 40;
            this.tasks.harvested(now);
        } else if (result == FarmTransaction.Result.NO_SEED || result == FarmTransaction.Result.REFUSED) {
            this.unavailable.put(pos.immutable(), now + 1200);
        }
        this.cropTarget = null;
        this.nextCropScan = now + 40;
    }

    /** Real harvested crops feed the household ledger; the replanted seed is not counted twice. */
    private void creditHarvest(ServerLevel level, List<ItemStack> drops, ItemStack seed) {
        var data = HumanEconomy.existing(level);
        var account = data == null ? null : data.account(this.human.getUUID());
        if (account == null || account.retired()) return;
        var product = account.profession().product();
        boolean seedIsProduct = ledgerGood(seed) == product;
        boolean seedRemoved = false;
        for (var stack : drops) {
            var good = ledgerGood(stack);
            if (good == null || good != product) continue;
            int count = stack.getCount();
            if (!seedRemoved && seedIsProduct && ItemStack.isSameItemSameComponents(stack, seed)) {
                count--; seedRemoved = true;
            }
            if (count > 0) data.deposit(this.human.getUUID(), good, count);
        }
    }

    private static HumanCommodity ledgerGood(ItemStack stack) {
        if (stack.is(Items.CARROT)) return HumanCommodity.CARROT;
        if (stack.is(Items.WHEAT)) return HumanCommodity.WHEAT;
        if (stack.is(RDIngredientItems.RICE.asItem())) return HumanCommodity.RICE;
        if (stack.is(RDIngredientItems.SOYBEAN.asItem())) return HumanCommodity.SOYBEAN;
        return null;
    }

    /** Residents disable general loot pickup; collect only nearby products of their current crop. */
    private boolean collectHarvest(ServerLevel level, SettlementGroundNavigation navigation, long now) {
        if (this.pickupTarget != null && (this.pickupTarget.isRemoved() || this.pickupTarget.hasPickUpDelay()
                || now >= this.pickupUntil || !this.canCollect(this.pickupTarget)
                || !WorkClaims.of(level).available(this.pickupTarget.getUUID(), this.human.getUUID(), now))) {
            this.rejectPickup(level, now);
            navigation.stopPilotPath();
            this.nextPickupScan = now + 20;
            this.nextPath = 0;
        }
        if (this.cropTarget == null && this.pickupTarget == null && now >= this.nextPickupScan) {
            this.nextPickupScan = now + 20;
            this.pickupTarget = level.getEntitiesOfClass(ItemEntity.class,
                            this.human.getBoundingBox().inflate(4, 2, 4),
                             item -> !item.isRemoved() && !item.hasPickUpDelay() && this.canCollect(item)
                                     && WorkClaims.of(level).available(item.getUUID(), this.human.getUUID(), now))
                    .stream().min(Comparator.comparingDouble(this.human::distanceToSqr)).orElse(null);
            if (this.pickupTarget != null) {
                WorkClaims.of(level).take(List.of(this.pickupTarget.getUUID()), this.human.getUUID(), now);
                this.pickupUntil = now + 100;
                navigation.stopPilotPath();
                this.nextPath = 0;
            }
        }
        if (this.pickupTarget == null) return false;
        this.human.setResidenceActivity("farm_working");
        if (this.human.distanceToSqr(this.pickupTarget) <= 2.25) {
            navigation.stopPilotPath();
            var stack = this.pickupTarget.getItem();
            int moved = NPCWorkInventory.insert(this.human.getInventory(), stack);
            if (moved > 0) {
                this.human.take(this.pickupTarget, moved);
                if (stack.isEmpty()) this.pickupTarget.discard();
                else this.pickupTarget.setItem(stack);
            }
            this.pickupTarget = null;
            WorkClaims.of(level).release(this.human.getUUID());
            this.nextPath = 0;
        } else if (now >= this.nextPath && navigation.isDone()) {
            var pos = this.pickupTarget.blockPosition();
            var approaches = new ArrayList<BlockPos>();
            approaches.add(pos);
            for (Direction side : Direction.Plane.HORIZONTAL) approaches.add(pos.relative(side));
            var stands = approaches.stream().filter(p -> level.isPositionEntityTicking(p)
                    && HumanDoorPassage.standable(level, p)).toList();
            var result = navigation.findResidencePath(level, stands, null);
            this.nextPath = now + 2;
            if (result.result() == SettlementGroundNavigation.StartResult.STARTED)
                navigation.followFarmPath(result.path());
            else if (result.result() == SettlementGroundNavigation.StartResult.UNAVAILABLE) {
                this.rejectPickup(level, now);
                this.nextPickupScan = now + 100;
            }
        }
        return true;
    }

    private boolean canCollect(ItemEntity item) {
        var stack = item.getItem();
        return this.tasks.canPickUp(item.getUUID(), this.human.level().getGameTime())
                && !stack.isEmpty() && this.harvestProducts.stream()
                .anyMatch(product -> ItemStack.isSameItemSameComponents(product, stack))
                && StorageTransfer.capacity(this.human.getInventory(), stack, NPCWorkInventory.CARGO_SIZE) > 0;
    }

    private void rejectPickup(ServerLevel level, long now) {
        if (this.pickupTarget != null) this.tasks.rejectItem(this.pickupTarget.getUUID(), now);
        this.pickupTarget = null;
        WorkClaims.of(level).release(this.human.getUUID());
        this.nextPath = now;
    }

    static boolean matches(HumanEconomyData.Profession profession, Block crop) {
        return switch (profession) {
            case GROWER -> crop == Blocks.CARROTS;
            case FARMER -> crop == Blocks.WHEAT;
            case RICE_GROWER -> crop == RDCropBlocks.RICE.getCropBlock().asBlock();
            case BEAN_GROWER -> crop == RDCropBlocks.SOY_BEANS.getCropBlock().asBlock();
            default -> false;
        };
    }

    public static boolean agricultural(HumanEconomyData.Profession profession) {
        return profession == HumanEconomyData.Profession.GROWER || profession == HumanEconomyData.Profession.FARMER
                || profession == HumanEconomyData.Profession.RICE_GROWER
                || profession == HumanEconomyData.Profession.BEAN_GROWER;
    }

    private static boolean near(HumanEntity human, BlockPos target) {
        return human.blockPosition().distSqr(target) <= 4;
    }

    private static boolean nearCrop(HumanEntity human, BlockPos crop) {
        return human.distanceToSqr(Vec3.atCenterOf(crop)) <= 6.25;
    }

    private static boolean nearAny(ServerLevel level, HumanEntity human, List<BlockPos> targets) {
        return targets.stream().anyMatch(pos -> level.isPositionEntityTicking(pos)
                && human.distanceToSqr(Vec3.atBottomCenterOf(pos)) <= 2.25);
    }
}
