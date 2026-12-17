package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.HumanEntity;
import cc.thonly.reverie_dreams.entity.ai.goal.work.NPCFarmGoal;
import cc.thonly.reverie_dreams.entity.ai.work.FarmTransaction;
import cc.thonly.reverie_dreams.inventory.NPCWorkInventory;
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
    private static final int[][] ROAD_OFFSETS = {{0, 0}, {-2, 0}, {2, 0}, {0, -2}, {0, 2}};
    private final HumanEntity human;
    private GensokyoFarmField field;
    private BlockPos cropTarget;
    private long nextPath;
    private long nextCropScan;
    private long progressAt;
    private long nextCheck;
    private Vec3 progress;
    private boolean returning;
    private int routeFailures;
    private final Map<BlockPos, Long> unavailable = new HashMap<>();

    public HumanFarmGoal(HumanEntity human) {
        this.human = human;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (this.human.level().getGameTime() < this.nextCheck) return false;
        this.nextCheck = this.human.level().getGameTime() + 100 + Math.floorMod(this.human.getUUID().hashCode(), 40);
        if (!(this.human.level() instanceof ServerLevel level) || this.human.residenceBed() == null
                || this.human.isTame() || !this.human.isAlive() || SettlementPilotData.hasAssignment(this.human)
                || !(level.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator generator))
            return false;
        var data = HumanEconomy.existing(level);
        var account = data == null ? null : data.account(this.human.getUUID());
        if (account == null || !agricultural(account.profession())) return false;
        boolean resuming = this.human.residenceActivity().startsWith("farm_")
                && !this.human.residenceActivity().equals("farm_returned");
        if (!HumanResidenceGoal.routine(this.human).isWorking(level.getOverworldClockTime()) && !resuming)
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
        this.returning = !HumanResidenceGoal.routine(this.human).isWorking(level.getOverworldClockTime())
                || this.human.residenceActivity().equals("farm_returning");
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        if (!(this.human.level() instanceof ServerLevel level) || this.field == null
                || !this.human.isAlive() || this.human.isTame() || SettlementPilotData.hasAssignment(this.human))
            return false;
        return this.returning || HumanResidenceGoal.routine(this.human).isWorking(level.getOverworldClockTime());
    }

    @Override
    public boolean requiresUpdateEveryTick() { return true; }

    @Override
    public void start() {
        var navigation = (SettlementGroundNavigation) this.human.getNavigation();
        navigation.beginPilotControl();
        this.progress = this.human.position();
        this.progressAt = this.human.level().getGameTime();
        this.nextPath = 0;
        this.routeFailures = 0;
        this.cropTarget = null;
        this.human.setResidenceActivity(this.returning ? "farm_returning" : "farm_commuting");
    }

    @Override
    public void stop() {
        ((SettlementGroundNavigation) this.human.getNavigation()).endPilotControl();
        if (this.human.level() instanceof ServerLevel level)
            SettlementPilotData.getOrCreate(level).withdrawPathRequest(this.human.getUUID());
        this.field = null;
        this.cropTarget = null;
    }

    @Override
    public void tick() {
        if (!(this.human.level() instanceof ServerLevel level) || this.field == null) return;
        long now = level.getGameTime();
        if (!HumanResidenceGoal.routine(this.human).isWorking(level.getOverworldClockTime()))
            this.returning = true;
        var navigation = (SettlementGroundNavigation) this.human.getNavigation();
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
            if (nearAny(level, this.human, SettlementBed.humanApproaches(level, this.human.residenceBed()))) {
                navigation.stopPilotPath();
                this.human.setResidenceActivity("at_home");
                this.returning = false;
                this.field = null;
                return;
            }
            if (now >= this.nextPath && navigation.isDone())
                this.moveToward(level, navigation, this.human.residenceBed(), now);
            return;
        }

        if (this.cropTarget == null && now >= this.nextCropScan)
            this.cropTarget = this.findCrop(level, now);
        if (this.cropTarget != null) {
            this.human.setResidenceActivity("farm_working");
            if (nearCrop(this.human, this.cropTarget)) {
                navigation.stopPilotPath();
                this.harvest(level, this.cropTarget, now);
                return;
            }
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
        this.nextPath = now + 40;
        if (result.result() == SettlementGroundNavigation.StartResult.STARTED) {
            navigation.followResidencePath(result.path());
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
        BlockPos next = null;
        if (destination.distSqr(this.human.blockPosition()) <= 48 * 48
                && level.isPositionEntityTicking(destination) && HumanDoorPassage.standable(level, destination))
            next = destination;
        if (next == null) next = roadWaypoint(level, this.human.blockPosition(), destination);
        this.nextPath = now + 100;
        if (next == null) {
            if (++this.routeFailures >= 3 && !this.returning) {
                this.returning = true;
                this.cropTarget = null;
            }
            return;
        }
        var search = navigation.findResidencePath(level, List.of(next), null);
        if (search.result() == SettlementGroundNavigation.StartResult.STARTED) {
            navigation.followResidencePath(search.path());
            this.routeFailures = 0;
            this.nextPath = now + 40;
            this.progressAt = now;
            this.progress = this.human.position();
        } else if (search.result() == SettlementGroundNavigation.StartResult.BUDGET_EXHAUSTED) {
            this.nextPath = now + 2 + Math.floorMod(this.human.getUUID().hashCode(), 3);
        } else if (++this.routeFailures >= 3 && !this.returning) {
            this.returning = true;
            this.cropTarget = null;
        }
    }

    private BlockPos roadWaypoint(ServerLevel level, BlockPos from, BlockPos destination) {
        if (!(level.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator generator)) return null;
        var roads = generator.mapData().roads();
        double dx = destination.getX() - from.getX(), dz = destination.getZ() - from.getZ();
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length < 1) return null;
        BlockPos best = null;
        double bestProgress = 0;
        for (int distance = Math.min(40, (int) length); distance >= 8; distance -= 4) {
            int x = (int) Math.round(from.getX() + dx * distance / length);
            int z = (int) Math.round(from.getZ() + dz * distance / length);
            for (int[] side : ROAD_OFFSETS) {
                    int roadX = x + side[0], roadZ = z + side[1];
                    int y = roads.pavementY(roadX, roadZ);
                    if (y == Short.MIN_VALUE) continue;
                    BlockPos candidate = new BlockPos(roadX, y + 1, roadZ);
                    if (!level.isPositionEntityTicking(candidate)
                            || level.getChunkSource().getChunkNow(roadX >> 4, roadZ >> 4) == null
                            || !HumanDoorPassage.standable(level, candidate)
                            || candidate.distSqr(from) > 48 * 48) continue;
                    double progress = (roadX - from.getX()) * dx + (roadZ - from.getZ()) * dz;
                    if (progress > bestProgress) {
                        best = candidate;
                        bestProgress = progress;
                    }
            }
        }
        return best;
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
                stack -> {
                    NPCWorkInventory.insert(this.human.getInventory(), stack);
                    if (!stack.isEmpty()) Block.popResource(level, pos, stack);
                });
        if (result == FarmTransaction.Result.SUCCESS) {
            level.levelEvent(2001, pos, Block.getId(mature));
            level.gameEvent(this.human, GameEvent.BLOCK_CHANGE, pos);
            this.human.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        } else if (result == FarmTransaction.Result.NO_SEED || result == FarmTransaction.Result.REFUSED) {
            this.unavailable.put(pos.immutable(), now + 1200);
        }
        this.cropTarget = null;
        this.nextCropScan = now + 40;
    }

    private static GensokyoFarmField assignedField(GensokyoStructureGeneration structures, HumanEntity human,
                                                    HumanEconomyData.Profession profession) {
        if (human.farmParcel() >= 0) {
            var saved = structures.humanFarmField(human.farmParcel()).orElse(null);
            if (saved != null && matches(profession, saved.crop())) return saved;
        }
        List<GensokyoFarmField> fields = structures.humanFarmFields().stream()
                .filter(field -> matches(profession, field.crop())).toList();
        if (fields.isEmpty()) return null;
        GensokyoFarmField chosen = fields.get(Math.floorMod(human.getUUID().hashCode(), fields.size()));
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
