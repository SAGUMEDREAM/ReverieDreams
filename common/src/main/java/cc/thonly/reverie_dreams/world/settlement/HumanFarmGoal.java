package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.HumanEntity;
import cc.thonly.reverie_dreams.entity.ai.goal.work.NPCFarmGoal;
import cc.thonly.reverie_dreams.entity.ai.work.FarmTransaction;
import cc.thonly.reverie_dreams.inventory.NPCWorkInventory;
import cc.thonly.reverie_dreams.inventory.storage.StorageTransfer;
import net.minecraft.world.entity.item.ItemEntity;
import cc.thonly.reverie_dreams.registry.content.block.RDCropBlocks;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoFarmField;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoStructureGeneration;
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
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Real crop work on the resident's deterministically assigned authored field. */
public final class HumanFarmGoal extends Goal {
    private static final int SEARCH_RADIUS = 12;
    private final HumanEntity human;
    private GensokyoFarmField field;
    private BlockPos cropTarget;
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
        this.field = assignedField(prepared.join(), this.human, account.profession());
        if (this.field == null) {
            this.human.setFarmParcel(-1);
            if (this.human.residenceActivity().startsWith("farm_"))
                this.human.setResidenceActivity("at_home");
            return false;
        }
        this.returning = !working;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        if (this.human.isChild() || !(this.human.level() instanceof ServerLevel level) || this.field == null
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
        this.cropTarget = null;
        this.routeSearch = null;
        this.routeDestination = null;
        this.route = List.of();
        this.human.setResidenceActivity(this.returning ? "farm_returning" : "farm_commuting");
    }

    @Override
    public void stop() {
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
    }

    @Override
    public void tick() {
        if (this.human.isChild() || !(this.human.level() instanceof ServerLevel level) || this.field == null) return;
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
        } else if (!navigation.isDone() && now - this.progressAt > 120) {
            navigation.stopPilotPath();
            if (this.cropTarget != null) this.unavailable.put(this.cropTarget, now + 1200);
            this.cropTarget = null;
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

        // Finish the current harvesting action before selecting another crop or field-centre leg.
        // This is real work time, and must not be misreported as a new commute on the next tick.
        if(now<this.workUntil){navigation.stopPilotPath();this.human.setResidenceActivity("farm_working");return;}
        if (this.collectHarvest(level, navigation, now)) return;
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

        if (near(this.human, this.field.center())) {
            navigation.stopPilotPath();
            this.human.setResidenceActivity("farm_waiting_for_crops");
            return;
        }
        this.human.setResidenceActivity("farm_commuting");
        if (now >= this.nextPath && navigation.isDone())
            this.moveToward(level, navigation, this.field.center(), now);
    }

    private void moveToCrop(ServerLevel level, SettlementGroundNavigation navigation, BlockPos crop, long now) {
        var approaches = List.of(Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST).stream().map(crop::relative)
                .filter(pos -> level.isPositionEntityTicking(pos) && HumanDoorPassage.standable(level, pos)).toList();
        var result = navigation.findResidencePath(level, approaches, null);
        this.nextPath = now + 2;
        if (result.result() == SettlementGroundNavigation.StartResult.STARTED) {
            navigation.followFarmPath(result.path());
            this.progressAt = now;
            this.progress = this.human.position();
        } else if (result.result() == SettlementGroundNavigation.StartResult.BUDGET_EXHAUSTED) {
            this.nextPath = now + 2 + Math.floorMod(this.human.getUUID().hashCode(), 3);
        } else {
            this.unavailable.put(crop.immutable(), now + 1200);
            this.cropTarget = null;
            this.nextCropScan = now + 100;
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
        var generator = (GensokyoChunkGenerator) level.getChunkSource().getGenerator();
        var structures = generator.prepareAuthoredStructures(level);
        if (!structures.isDone() || structures.isCompletedExceptionally()) return null;
        return structures.join().humanFarmWorkPositions(this.field.parcel(), this.human.blockPosition(), SEARCH_RADIUS)
                .stream().filter(pos -> {
                    if (!level.isPositionEntityTicking(pos) || !level.hasChunkAt(pos)
                            || this.isUnavailable(pos, now)) return false;
                    BlockState state = level.getBlockState(pos);
                    return state.is(this.field.crop()) && NPCFarmGoal.isCrop(pos, level);
                }).min(Comparator.comparingDouble(this.human.blockPosition()::distSqr)).orElse(null);
    }

    private boolean isUnavailable(BlockPos pos, long now) {
        Long until = this.unavailable.get(pos);
        if (until == null) return false;
        if (until > now) return true;
        this.unavailable.remove(pos);
        return false;
    }

    private void harvest(ServerLevel level, BlockPos pos, long now) {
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
        BlockState young = mature.getBlock() instanceof cc.thonly.reverie_dreams.block.base.AbstractCropBlock crop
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
            this.human.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            this.human.workSounds().harvested();
            this.harvestProducts = drops.stream().map(ItemStack::copy).toList();
            this.nextPickupScan = now + 40;
            this.workUntil = now + 40;
        } else if (result == FarmTransaction.Result.NO_SEED || result == FarmTransaction.Result.REFUSED) {
            this.unavailable.put(pos.immutable(), now + 1200);
        }
        this.cropTarget = null;
        this.nextCropScan = now + 40;
    }

    /** Residents disable general loot pickup; collect only nearby products of their current crop. */
    private boolean collectHarvest(ServerLevel level, SettlementGroundNavigation navigation, long now) {
        if (this.pickupTarget != null && (this.pickupTarget.isRemoved() || this.pickupTarget.hasPickUpDelay()
                || now >= this.pickupUntil || !this.canCollect(this.pickupTarget))) {
            this.pickupTarget = null;
            navigation.stopPilotPath();
            this.nextPickupScan = now + 20;
            this.nextPath = 0;
        }
        if (this.pickupTarget == null && now >= this.nextPickupScan) {
            this.nextPickupScan = now + 20;
            this.pickupTarget = level.getEntitiesOfClass(ItemEntity.class,
                            this.human.getBoundingBox().inflate(4, 2, 4),
                            item -> !item.isRemoved() && !item.hasPickUpDelay() && this.canCollect(item))
                    .stream().min(Comparator.comparingDouble(this.human::distanceToSqr)).orElse(null);
            if (this.pickupTarget != null) {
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
            this.nextPath = 0;
        } else if (now >= this.nextPath && navigation.isDone()) {
            var pos = this.pickupTarget.blockPosition();
            var approaches = new java.util.ArrayList<BlockPos>();
            approaches.add(pos);
            for (Direction side : Direction.Plane.HORIZONTAL) approaches.add(pos.relative(side));
            var stands = approaches.stream().filter(p -> level.isPositionEntityTicking(p)
                    && HumanDoorPassage.standable(level, p)).toList();
            var result = navigation.findResidencePath(level, stands, null);
            this.nextPath = now + 2;
            if (result.result() == SettlementGroundNavigation.StartResult.STARTED)
                navigation.followFarmPath(result.path());
            else if (result.result() == SettlementGroundNavigation.StartResult.UNAVAILABLE) {
                this.pickupTarget = null;
                this.nextPickupScan = now + 100;
            }
        }
        return true;
    }

    private boolean canCollect(ItemEntity item) {
        var stack = item.getItem();
        return !stack.isEmpty() && this.harvestProducts.stream()
                .anyMatch(product -> ItemStack.isSameItemSameComponents(product, stack))
                && StorageTransfer.capacity(this.human.getInventory(), stack, NPCWorkInventory.CARGO_SIZE) > 0;
    }

    private static GensokyoFarmField assignedField(GensokyoStructureGeneration structures, HumanEntity human,
                                                    HumanEconomyData.Profession profession) {
        List<GensokyoFarmField> fields = structures.humanFarmFields().stream()
                .filter(field -> matches(profession, field.crop()))
                .sorted(Comparator.comparingDouble(field->field.center().distSqr(human.residenceBed()))).toList();
        if (fields.isEmpty()) return null;
        double nearby=Math.sqrt(fields.getFirst().center().distSqr(human.residenceBed()));
        if(human.farmParcel()>=0){
            var saved=structures.humanFarmField(human.farmParcel()).orElse(null);
            if(saved!=null&&matches(profession,saved.crop())&&Math.sqrt(saved.center().distSqr(human.residenceBed()))<=nearby+96)return saved;
        }
        var local=fields.stream().filter(field->Math.sqrt(field.center().distSqr(human.residenceBed()))<=nearby+48).limit(4).toList();
        GensokyoFarmField chosen = local.get(Math.floorMod(human.getUUID().hashCode(), local.size()));
        human.setFarmParcel(chosen.parcel());
        return chosen;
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
