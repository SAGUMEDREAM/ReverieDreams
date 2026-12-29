package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.HumanEntity;
import cc.thonly.reverie_dreams.entity.NPCFishingHook;
import cc.thonly.reverie_dreams.entity.ai.work.WorkClaims;
import cc.thonly.reverie_dreams.inventory.NPCWorkInventory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Local loaded shores only. Real projectile, vanilla-style bite timer and fishing loot table. */
public final class HumanFishingGoal extends Goal {
    static final int RADIUS = 24;
    private static final int WIDTH = RADIUS * 2 + 1;
    private static final Map<ServerLevel, Long> SURVEYS = new WeakHashMap<>();
    private record Shore(BlockPos stand, BlockPos water) {}
    private record FishingStand(BlockPos position) {}
    private final HumanEntity human;
    private Shore shore;
    private BlockPos departure;
    private int cursor;
    private long nextCheck, until, nextPath, castAt, nextCast, lastWetAt;
    private boolean active;
    private boolean returnVerified;

    public HumanFishingGoal(HumanEntity human) {
        this.human = human;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override public boolean canUse() {
        if (!HumanProfessionWork.ready(this.human) || this.human.level().getGameTime() < this.nextCheck
                || HumanProfessionWork.account(this.human).profession() != HumanEconomyData.Profession.FISHER
                || HumanProfessionWork.fishCount(this.human) > 0 || !this.cargoSpace()) return false;
        var level = (ServerLevel) this.human.level();
        long now = level.getGameTime();
        if (SURVEYS.getOrDefault(level, -1L) == now) return false;
        SURVEYS.put(level, now);
        this.nextCheck = now + 20;
        this.shore = this.findShore(level, now);
        return this.shore != null;
    }

    private boolean cargoSpace() {
        for (int i = 0; i < NPCWorkInventory.CARGO_SIZE; i++)
            if (this.human.getInventory().getItem(i).isEmpty()) return true;
        return false;
    }

    private Shore findShore(ServerLevel level, long now) {
        BlockPos home = this.human.residenceBed();
        // Incremental scan: at most 192 columns per allocation, one worker per dimension/tick.
        for (int checked = 0; checked < 192; checked++) {
            int index = Math.floorMod(this.cursor++ + this.human.getUUID().hashCode(), WIDTH * WIDTH);
            int x = home.getX() + index % WIDTH - RADIUS, z = home.getZ() + index / WIDTH - RADIUS;
            var chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
            if (chunk != null) {
                int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15);
                BlockPos water = new BlockPos(x, y, z);
                if (Math.abs(y - home.getY()) <= 12 && fishable(level, water)) {
                    for (Direction side : Direction.Plane.HORIZONTAL) for (int distance = 2; distance <= 4; distance++)
                        for (int dy = 0; dy <= 2; dy++) {
                            BlockPos stand = water.relative(side, distance).above(dy);
                            var standChunk = level.getChunkSource().getChunkNow(stand.getX() >> 4, stand.getZ() >> 4);
                            if (standChunk == null || !level.isPositionEntityTicking(stand)
                                    || !HumanDoorPassage.standable(standChunk, stand)
                                    || !level.getFluidState(stand).isEmpty() || !level.getFluidState(stand.below()).isEmpty()
                                    || this.human.blockPosition().distSqr(stand) > 40 * 40
                                    || !WorkClaims.of(level).available(new FishingStand(stand), this.human.getUUID(), now))
                                continue;
                            Vec3 eye = Vec3.atBottomCenterOf(stand).add(0, this.human.getEyeHeight(), 0);
                            if (level.clip(new ClipContext(eye, Vec3.atCenterOf(water.above()),
                                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this.human)).getType() != HitResult.Type.MISS)
                                continue;
                            return new Shore(stand.immutable(), water.immutable());
                        }
                }
            }
            if (this.cursor >= WIDTH * WIDTH) {
                this.cursor = 0;
                this.nextCheck = now + 1200;
                break;
            }
        }
        return null;
    }

    static boolean fishable(ServerLevel level, BlockPos water) {
        // Keep villagers out of tiny decorative basins, flowing drains and roofed indoor water.
        if (!level.isPositionEntityTicking(water) || !level.canSeeSky(water.above())) return false;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            BlockPos pos = water.offset(dx, 0, dz);
            if (!level.hasChunkAt(pos) || !level.getFluidState(pos).is(FluidTags.WATER)
                    || !level.getFluidState(pos).isSource() || !level.getBlockState(pos.above()).isAir()
                    || !level.getFluidState(pos.below()).is(FluidTags.WATER)) return false;
        }
        return true;
    }

    @Override public boolean canContinueToUse() {
        return this.active && HumanProfessionWork.ready(this.human)
                && HumanProfessionWork.account(this.human).profession() == HumanEconomyData.Profession.FISHER
                && this.human.level().getGameTime() < this.until && this.cargoSpace()
                && HumanProfessionWork.fishCount(this.human) < 8;
    }

    @Override public void start() {
        long now = this.human.level().getGameTime();
        this.active = WorkClaims.of(this.human.level()).take(List.of(new FishingStand(this.shore.stand)),
                this.human.getUUID(), now);
        this.until = now + 2400;
        this.departure = this.human.blockPosition().immutable();
        this.returnVerified = false;
        this.nextPath = 0;
        this.nextCast = 0;
        ((SettlementGroundNavigation) this.human.getNavigation()).beginPilotControl();
        this.human.setResidenceActivity("job_going_fishing");
    }

    @Override public boolean requiresUpdateEveryTick() { return true; }

    @Override public void tick() {
        if (!this.active) return;
        var level = (ServerLevel) this.human.level();
        long now = level.getGameTime();
        var navigation = (SettlementGroundNavigation) this.human.getNavigation();
        if (now % 20 == 0 && (!fishable(level, this.shore.water)
                || !WorkClaims.of(level).take(List.of(new FishingStand(this.shore.stand)), this.human.getUUID(), now))) {
            this.active = false; return;
        }
        if (!this.returnVerified) {
            var reverse = navigation.findResidencePath(level, List.of(this.departure), this.shore.stand);
            if (reverse.result() == SettlementGroundNavigation.StartResult.STARTED) this.returnVerified = true;
            else if (reverse.result() == SettlementGroundNavigation.StartResult.UNAVAILABLE) this.active = false;
            return;
        }
        if (this.human.distanceToSqr(Vec3.atBottomCenterOf(this.shore.stand)) > 1) {
            this.human.setResidenceActivity("job_going_fishing");
            if (now < this.nextPath || !navigation.isDone()) return;
            this.nextPath = now + 20;
            var result = navigation.findResidencePath(level, List.of(this.shore.stand), null);
            if (result.result() == SettlementGroundNavigation.StartResult.STARTED)
                navigation.followFarmPath(result.path());
            else if (result.result() == SettlementGroundNavigation.StartResult.UNAVAILABLE) this.active = false;
            return;
        }
        navigation.stopPilotPath();
        this.human.setResidenceActivity("job_fishing");
        Vec3 target = Vec3.atCenterOf(this.shore.water).add(0, .25, 0);
        this.human.getLookControl().setLookAt(target.x, target.y, target.z, 30, 30);
        NPCFishingHook hook = this.human.fishing;
        if (hook != null && hook.isRemoved()) { this.human.fishing = null; hook = null; }
        if (hook != null) {
            if (level.getFluidState(hook.blockPosition()).is(FluidTags.WATER) || hook.isInWater()) this.lastWetAt = now;
            if (hook.getHookedIn() != null) {
                hook.discard(); this.nextCast = now + 60;
            } else if (hook.isBiting()) {
                hook.retrieve(Items.FISHING_ROD.getDefaultInstance());
                this.human.swing(InteractionHand.MAIN_HAND);
                level.playSound(null, this.human.blockPosition(), SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.NEUTRAL, .5f, 1);
                this.nextCast = now + 40;
            } else if (missedCast(this.castAt, this.lastWetAt, now)) {
                // Missed casts do not award anything. Never reel in other entities or player items.
                // A healthy bobber oscillates across the surface; one dry frame is not a miss.
                hook.discard(); this.nextCast = now + 60;
            }
            return;
        }
        if (now < this.nextCast) return;
        hook = new NPCFishingHook(this.human, level, 0, 0);
        Vec3 start = this.human.getEyePosition();
        hook.setPos(start);
        // Solve the same gravity/drag recurrence as the existing projectile, rather than
        // spawning a stationary bobber in the destination water.
        double drag = .92, steps = 12, sum = (1 - Math.pow(drag, steps)) / (1 - drag);
        double gravity = .03 * (steps - sum) / (1 - drag);
        Vec3 delta = target.subtract(start);
        hook.setDeltaMovement(delta.x / sum, (delta.y + gravity) / sum, delta.z / sum);
        if (!level.addFreshEntity(hook)) hook.discard();
        this.castAt = now;
        this.lastWetAt = now;
        this.human.swing(InteractionHand.MAIN_HAND);
        level.playSound(null, this.human.blockPosition(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.NEUTRAL, .5f, 1);
    }

    public static void clearHook(HumanEntity human) {
        if (human.fishing != null) { human.fishing.discard(); human.fishing = null; }
    }

    static boolean missedCast(long castAt, long lastWetAt, long now) {
        return now - castAt > 1200 || now - castAt > 60 && now - lastWetAt > 60;
    }

    @Override public void stop() {
        clearHook(this.human);
        WorkClaims.of(this.human.level()).release(this.human.getUUID());
        ((SettlementGroundNavigation) this.human.getNavigation()).endPilotControl();
        SettlementPilotData.getOrCreate((ServerLevel) this.human.level()).withdrawPathRequest(this.human.getUUID());
        this.active = false;
        this.shore = null;
        this.nextCheck = this.human.level().getGameTime() + 400;
        if (this.human.residenceActivity().startsWith("job_")) this.human.setResidenceActivity("at_home");
    }
}
