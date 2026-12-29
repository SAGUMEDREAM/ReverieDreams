package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.LunarRabbit;
import cc.thonly.reverie_dreams.entity.Lunarian;
import cc.thonly.reverie_dreams.entity.variant.RabbitUnitAction;
import cc.thonly.reverie_dreams.world.moon.lunarcity.LunarLife;
import cc.thonly.reverie_dreams.world.moon.lunarcity.LunarResident;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.gamerules.GameRules;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.EnumSet;

/** Short trips around one assigned post. No path or area searches while the resident is idle. */
public final class LunarRoutineGoal extends Goal {
    private final PathfinderMob mob;
    private final LunarResident local;
    private int nextAction;
    private int nextBedCheck;
    private int nextHarvest;
    private @Nullable BlockPos crop;
    private @Nullable BlockPos bed;

    public <T extends PathfinderMob & LunarResident> LunarRoutineGoal(T mob) {
        this.mob = mob;
        this.local = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override public boolean canUse() {
        return mob.isAlive() && !mob.isPassenger() && mob.getTarget() == null && !mob.isOnFire() && !mob.isInWater()
                && (local.post() != null || local.life().listening() || local.life().alarmed());
    }

    @Override public void stop() {
        mob.getNavigation().stop();
        crop = null;
    }

    @Override public void tick() {
        if (!(mob.level() instanceof ServerLevel level) || mob.isSleeping()) return;
        LunarLife life = local.life();
        if (life.listening()) { mob.getNavigation().stop(); return; }
        if (mob.tickCount < nextAction) return;
        nextAction = mob.tickCount + 30 + mob.getRandom().nextInt(25);
        if (life.alarmed() && life.danger() != null && !armed()) {
            var escape = DefaultRandomPos.getPosAway(mob, 6, 2, life.danger().position());
            if (escape != null && level.hasChunkAt(BlockPos.containing(escape)))
                mob.getNavigation().moveTo(escape.x, escape.y, escape.z, 1.15);
            return;
        }
        var post = local.post();
        if (post == null || !level.hasChunkAt(post)) return;
        if (life.shift() == LunarLife.Shift.REST) {
            rest(level, post);
            return;
        }
        bed = null;
        if (life.shift() == LunarLife.Shift.LEISURE) {
            if (mob.getNavigation().isDone()) mingle(level, post);
            return;
        }
        if (mob instanceof LunarRabbit rabbit) {
            switch (rabbit.duty()) {
                case GUARD -> patrol(level, post, 3);
                case HONOUR_GUARD, VENDOR -> returnTo(post);
                case FARMER -> farm(level, post);
                case STROLLER -> mingle(level, post);
                case HIDER -> { if (mob.getRandom().nextBoolean()) mingle(level, post); }
                case SWEEPER -> {
                    if (mob.getNavigation().isDone()) {
                        workMotion(rabbit);
                        level.sendParticles(ParticleTypes.POOF, mob.getX(), mob.getY() + .1, mob.getZ(), 2, .22, .02, .22, .005);
                        patrol(level, post, 7);
                    }
                }
                case POUNDER -> {
                    if (returnTo(post)) {
                        workMotion(rabbit);
                        level.playSound(null, post, SoundEvents.WOOD_HIT, SoundSource.NEUTRAL, .34f, .74f);
                    }
                }
            }
        } else if (mob instanceof Lunarian citizen) {
            if (citizen.profession() == Lunarian.Profession.CITIZEN) mingle(level, post);
            else if (returnTo(post)) {
                mob.getLookControl().setLookAt(mob.getX() + 2, mob.getEyeY() +
                        (citizen.profession() == Lunarian.Profession.ASTRONOMER ? 3 : -1), mob.getZ());
                if (mob.getRandom().nextInt(3) == 0) mob.swing(InteractionHand.MAIN_HAND);
            }
        }
    }

    private boolean armed() {
        return mob instanceof LunarRabbit rabbit && rabbit.duty().armed();
    }

    private void workMotion(LunarRabbit rabbit) {
        rabbit.swing(InteractionHand.MAIN_HAND);
        rabbit.setCombatAction(RabbitUnitAction.MELEE, 9, true);
    }

    private boolean returnTo(BlockPos post) {
        if (post.closerToCenterThan(mob.position(), 2)) return true;
        if (mob.getNavigation().isDone()) move(post, .9);
        return false;
    }

    private boolean move(BlockPos pos, double speed) {
        return mob.level().hasChunkAt(pos) && mob.getNavigation().moveTo(
                pos.getX() + .5, pos.getY(), pos.getZ() + .5, speed);
    }

    private void patrol(ServerLevel level, BlockPos post, int radius) {
        if (!mob.getNavigation().isDone()) return;
        var target = post.offset(mob.getRandom().nextIntBetweenInclusive(-radius, radius),
                0, mob.getRandom().nextIntBetweenInclusive(-radius, radius));
        if (level.hasChunkAt(target) && level.isEmptyBlock(target) && level.isEmptyBlock(target.above())
                && level.getBlockState(target.below()).blocksMotion()) move(target, .75);
    }

    private void mingle(ServerLevel level, BlockPos post) {
        if (!mob.getNavigation().isDone()) return;
        if (mob.getRandom().nextBoolean()) {
            var friend = level.getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(6, 2, 6),
                    other -> other != mob && other instanceof LunarResident neighbour && other.isAlive()
                            && !other.isSleeping() && !neighbour.life().alarmed() && !neighbour.life().listening()
                            && post.closerToCenterThan(other.position(), 7)).stream()
                    .min(Comparator.comparingDouble(mob::distanceToSqr)).orElse(null);
            if (friend != null) {
                mob.getLookControl().setLookAt(friend, 30, 30);
                if (mob.distanceToSqr(friend) > 7) move(friend.blockPosition(), .75);
                else mob.getNavigation().stop();
                return;
            }
        }
        patrol(level, post, 6);
    }

    private void rest(ServerLevel level, BlockPos post) {
        if (bed == null && mob.tickCount >= nextBedCheck) {
            nextBedCheck = mob.tickCount + 1000 + mob.getRandom().nextInt(200);
            for (var pos : BlockPos.withinManhattan(post, 6, 2, 6)) {
                if (level.hasChunkAt(pos) && level.getBlockState(pos).getBlock() instanceof BedBlock
                        && SettlementBed.status(mob, level, pos) == SettlementBed.Status.AVAILABLE) {
                    bed = pos.immutable();
                    break;
                }
            }
        }
        if (bed != null && SettlementBed.status(mob, level, bed) == SettlementBed.Status.AVAILABLE) {
            if (bed.closerToCenterThan(mob.position(), 2) && mob.onGround()) {
                if (SettlementBed.trySleep(mob, level, bed)) mob.getNavigation().stop();
                return;
            }
            if (!mob.getNavigation().isDone()) return;
            for (var approach : SettlementBed.approaches(level, bed))
                if (move(approach, .8)) return;
        }
        bed = null;
        if (returnTo(post)) mob.getNavigation().stop();
    }

    public static void checkSleep(Mob mob, ServerLevel level, LunarLife life) {
        if (life.shift() != LunarLife.Shift.REST || life.alarmed() || mob.hurtTime > 0 || mob.isOnFire()
                || mob.getSleepingPos().filter(p -> level.hasChunkAt(p)
                && level.getBlockState(p).getBlock() instanceof BedBlock).isEmpty()) SettlementBed.wake(mob, level);
    }

    private void farm(ServerLevel level, BlockPos post) {
        if (mob.tickCount < nextHarvest || !level.getGameRules().get(GameRules.MOB_GRIEFING)) {
            patrol(level, post, 5);
            return;
        }
        if (crop == null) {
            for (var pos : BlockPos.withinManhattan(post, 6, 1, 6)) {
                if (!level.hasChunkAt(pos)) continue;
                var state = level.getBlockState(pos);
                if ((state.is(Blocks.WHEAT) || state.is(Blocks.BEETROOTS) || state.is(Blocks.CARROTS))
                        && ((CropBlock) state.getBlock()).isMaxAge(state)) {
                    crop = pos.immutable();
                    break;
                }
            }
        }
        if (crop == null) {
            nextHarvest = mob.tickCount + 240;
            patrol(level, post, 5);
        } else if (crop.closerToCenterThan(mob.position(), 2.4)) {
            if (harvest(level, mob, crop)) workMotion((LunarRabbit) mob);
            crop = null;
            nextHarvest = mob.tickCount + 600;
        } else if (mob.getNavigation().isDone() && !move(crop, .75)) {
            crop = null;
            nextHarvest = mob.tickCount + 200;
        }
    }

    static boolean harvest(ServerLevel level, Mob worker, BlockPos pos) {
        if (!level.getGameRules().get(GameRules.MOB_GRIEFING) || !level.hasChunkAt(pos)) return false;
        var state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof CropBlock plant) || !plant.isMaxAge(state)
                || !level.getBlockState(pos.below()).is(Blocks.FARMLAND)) return false;
        var seed = state.is(Blocks.WHEAT) ? Items.WHEAT_SEEDS : state.is(Blocks.CARROTS) ? Items.CARROT
                : state.is(Blocks.BEETROOTS) ? Items.BEETROOT_SEEDS : null;
        if (seed == null) return false;
        var drops = Block.getDrops(state, level, pos, null, worker, worker.getMainHandItem());
        var replant = drops.stream().filter(stack -> stack.is(seed)).findFirst();
        if (replant.isEmpty() || !level.setBlockAndUpdate(pos, plant.getStateForAge(0))) return false;
        replant.get().shrink(1);
        for (var stack : drops) if (!stack.isEmpty()) Block.popResource(level, pos, stack);
        return true;
    }
}
