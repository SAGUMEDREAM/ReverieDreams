package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.HumanEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;

import java.util.ArrayDeque;
import java.util.EnumSet;
import java.util.HashSet;

/** Short, collision-driven recovery from a canal; never a replacement for a commute path. */
public final class HumanWaterEscapeGoal extends Goal {
    private static final int MAX_SWIM_STEPS = 12;
    private static final int MAX_VISITED = 96;
    private static final double SWIM_SPEED = .15;
    private final HumanEntity human;
    private final ArrayDeque<BlockPos> route = new ArrayDeque<>();
    private int ticks;
    private long nextSearch;

    private record Step(BlockPos pos, Step previous, int distance) {}

    public HumanWaterEscapeGoal(HumanEntity human) {
        this.human = human;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!this.human.isInWater() || this.human.isPassenger() || this.human.isSleeping()) return false;
        var level = this.human.level();
        if (level.getGameTime() < this.nextSearch) return false;
        this.route.clear();
        BlockPos start = surface(level, this.human.blockPosition());
        if (start != null && findBank(level, start)) return true;
        this.nextSearch = level.getGameTime() + 10;
        return false;
    }

    // A one-block change in water level can put the far bank two blocks above the
    // original canal bed. Approach it through the higher water, one column at a time.
    private boolean findBank(Level level, BlockPos start) {
        var queue = new ArrayDeque<Step>();
        var visited = new HashSet<BlockPos>();
        queue.add(new Step(start, null, 0));
        visited.add(start);
        Step lowerExit = null;
        while (!queue.isEmpty()) {
            Step step = queue.removeFirst();
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos next = step.pos().relative(side);
                if (!level.hasChunkAt(next)) continue;
                BlockPos water = surface(level, next);
                if (water != null) {
                    if (step.distance() < MAX_SWIM_STEPS && visited.size() < MAX_VISITED && visited.add(water))
                        queue.addLast(new Step(water, step, step.distance() + 1));
                    continue;
                }
                for (int dy = 1; dy >= 0; --dy) {
                    var bank = HumanDoorPassage.standingNode(level, next.above(dy));
                    if (bank == null) continue;
                    double floor = HumanDoorPassage.floorLevel(level, bank);
                    if (floor > step.pos().getY() + 1.125 || floor < step.pos().getY() - .5) continue;
                    Step exit = new Step(bank, step, step.distance() + 1);
                    if (floor >= start.getY() + .875) return setRoute(exit);
                    if (lowerExit == null) lowerExit = exit;
                }
            }
        }
        return lowerExit != null && setRoute(lowerExit);
    }

    private static BlockPos surface(Level level, BlockPos pos) {
        for (int dy = 1; dy >= -1; dy--) {
            BlockPos water = pos.above(dy);
            if (!level.getFluidState(water).is(FluidTags.WATER)) continue;
            if (level.getFluidState(water.above()).isEmpty()
                    && level.getBlockState(water).getCollisionShape(level, water).isEmpty()
                    && level.getBlockState(water.above()).getCollisionShape(level, water.above()).isEmpty()
                    && level.getBlockState(water.above(2)).getCollisionShape(level, water.above(2)).isEmpty())
                return water;
        }
        return null;
    }

    private boolean setRoute(Step exit) {
        for (Step step = exit; step.previous() != null; step = step.previous())
            this.route.addFirst(step.pos());
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        if (this.ticks >= 60 || this.route.isEmpty() || this.human.isPassenger() || this.human.isSleeping()) return false;
        var level = this.human.level();
        var bank = this.route.getLast();
        if (!level.hasChunkAt(bank) || !HumanDoorPassage.standable(level, bank)) return false;
        return this.human.isInWater() || !this.human.onGround() || !centered(bank);
    }

    private boolean centered(BlockPos pos) {
        return Math.abs(this.human.getX() - pos.getX() - .5) < .25
                && Math.abs(this.human.getZ() - pos.getZ() - .5) < .25;
    }

    @Override
    public void start() {
        this.ticks = 0;
        this.human.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        this.ticks++;
        BlockPos target = this.route.getFirst();
        if (this.route.size() > 1 && centered(target) && this.human.getY() >= target.getY() - .1) {
            this.route.removeFirst();
            this.ticks = 0;
            target = this.route.getFirst();
        }
        double y = this.route.size() == 1 ? HumanDoorPassage.floorLevel(this.human.level(), target) : target.getY() + .5;
        this.human.getMoveControl().setWantedPosition(target.getX() + .5, y, target.getZ() + .5, .8);
        if (this.route.size() > 1 && this.human.isInWater()) swimTowards(target);
        if (this.human.horizontalCollision) this.human.getJumpControl().jump();
    }

    // A current flowing down a one-block drop can cancel normal walking input.
    // Give only the missing forward speed to the next water cell. FloatGoal and
    // collision handling still control the climb and the final step onto land.
    private void swimTowards(BlockPos water) {
        double dx = water.getX() + .5 - this.human.getX();
        double dz = water.getZ() + .5 - this.human.getZ();
        double distance = Math.hypot(dx, dz);
        if (distance < .2) return;
        var velocity = this.human.getDeltaMovement();
        double forward = (velocity.x * dx + velocity.z * dz) / distance;
        if (forward >= SWIM_SPEED) return;
        double stroke = Math.min(SWIM_SPEED, SWIM_SPEED - forward) / distance;
        this.human.setDeltaMovement(velocity.add(dx * stroke, 0, dz * stroke));
    }

    @Override
    public void stop() {
        this.human.getMoveControl().setWantedPosition(this.human.getX(), this.human.getY(), this.human.getZ(), 0);
        this.route.clear();
    }
}
