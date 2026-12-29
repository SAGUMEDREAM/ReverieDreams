package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/** Real stairs remain usable; windows and one-way drops never become commute shortcuts. */
final class HumanWalkNodeEvaluator extends WalkNodeEvaluator {
    @Nullable BlockPos searchStart;
    private final java.util.Map<BlockPos, java.util.List<AABB>> supportBoxes = new java.util.HashMap<>();
    private final java.util.Map<BlockPos, java.util.List<AABB>> passageBoxes = new java.util.HashMap<>();
    private final java.util.Set<BlockPos> blockedBodies = new java.util.HashSet<>();
    private final java.util.Map<BlockPos, Float> clearanceCosts = new java.util.HashMap<>();

    @Override
    public void done() {
        this.supportBoxes.clear();
        this.passageBoxes.clear();
        this.blockedBodies.clear();
        this.clearanceCosts.clear();
        super.done();
    }

    @Override
    public Node getStart() {
        if (this.searchStart != null) return this.getStartNode(this.searchStart);
        BlockPos feet = this.mob.blockPosition();
        // Vanilla rounds low futons down into the mattress once the resident is on the ground.
        if (this.currentContext.getBlockState(feet).getBlock() instanceof net.minecraft.world.level.block.BedBlock)
            return this.getStartNode(feet.above());
        return super.getStart();
    }

    @Override
    public PathType getPathType(PathfindingContext context, int x, int y, int z) {
        PathType type = super.getPathType(context, x, y, z);
        if ((type == PathType.DOOR_WOOD_CLOSED || type == PathType.DOOR_OPEN)
                && !HumanDoorPassage.isPassage(context.level(), new BlockPos(x, y, z))) return PathType.BLOCKED;
        return type;
    }

    @Override
    public PathType getPathTypeOfMob(PathfindingContext context, int x, int y, int z, Mob mob) {
        var support = context.getBlockState(new BlockPos(x, y - 1, z));
        if (support.getBlock() instanceof net.minecraft.world.level.block.TrapDoorBlock
                && support.getValue(net.minecraft.world.level.block.TrapDoorBlock.OPEN)) return PathType.BLOCKED;
        PathType type = super.getPathTypeOfMob(context, x, y, z, mob);
        // A shallow irrigation ditch borders the walking surface one block below
        // the feet. Keep vanilla costs for water itself, flooded banks and drops.
        if (type == PathType.WATER_BORDER && support.is(Blocks.GRASS_BLOCK)
                && GensokyoWorlds.isGensokyo(mob.level()) && isDryCanalBank(context, new BlockPos(x, y, z)))
            return PathType.WALKABLE;
        if (type == PathType.WALKABLE && !Double.isFinite(HumanDoorPassage.supportSurface(context.level(), new BlockPos(x, y - 1, z))))
            return PathType.BLOCKED;
        if (type != PathType.BLOCKED && type != PathType.TRAPDOOR && type != PathType.OPEN) return type;
        BlockPos feet = new BlockPos(x, y, z);
        var floor = context.getBlockState(feet.below()).getCollisionShape(context.level(), feet.below());
        if (floor.isEmpty() || floor.max(net.minecraft.core.Direction.Axis.Y) > 1
                || !Double.isFinite(HumanDoorPassage.supportSurface(context.level(), feet.below()))) return type;
        // The vanilla whole-cell clearance test rejects some low slabs and vertical rail decorations.
        // Keep all real collisions and unsafe doors; only admit an actual standing body on support.
        double surface = this.getFloorLevel(feet), half = mob.getBbWidth() / 2.0;
        AABB body = new AABB(x + .5 - half, surface + .001, z + .5 - half,
                x + .5 + half, surface + mob.getBbHeight(), z + .5 + half);
        for (int yy = (int) Math.floor(surface); yy <= (int) Math.floor(body.maxY); yy++) {
            BlockPos pos = new BlockPos(x, yy, z);
            if (context.getBlockState(pos).getBlock() instanceof net.minecraft.world.level.block.DoorBlock
                    && !HumanDoorPassage.isPassage(context.level(), pos)) return type;
            if (!context.getBlockState(pos).getFluidState().isEmpty()) return type;
        }
        return context.level().noCollision(mob, body) ? PathType.WALKABLE : type;
    }

    private static boolean isDryCanalBank(PathfindingContext context, BlockPos feet) {
        if (!HumanDoorPassage.standable(context.level(), feet)) return false;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (!context.getBlockState(feet.relative(side)).getFluidState().isEmpty()) return false;
        }
        BlockPos ground = feet.below();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos canal = ground.relative(side);
            if (!context.getBlockState(canal).is(Blocks.WATER)
                    || !context.getBlockState(canal.below()).is(Blocks.CLAY)
                    || !context.getBlockState(canal.above()).isAir()) continue;
            // A level grass strip with a solid inland shoulder, not a lone tile
            // between two ditches. The regular traversal checks still apply.
            if (!context.getBlockState(ground.relative(side.getClockWise())).is(Blocks.GRASS_BLOCK)
                    || !context.getBlockState(ground.relative(side.getCounterClockWise())).is(Blocks.GRASS_BLOCK))
                continue;
            BlockPos inland = ground.relative(side.getOpposite());
            if (context.getBlockState(inland).is(Blocks.GRASS_BLOCK)
                    || context.getBlockState(inland.above()).is(Blocks.GRASS_BLOCK)) return true;
        }
        return false;
    }

    @Override
    protected double getFloorLevel(BlockPos pos) {
        return HumanDoorPassage.floorLevel(this.currentContext.level(), pos);
    }

    @Override
    public int getNeighbors(Node[] neighbors, Node current) {
        int count = super.getNeighbors(neighbors, current), accepted = 0;
        double floor = this.getFloorLevel(new BlockPos(current.x, current.y, current.z));
        for (int i = 0; i < count; i++) {
            Node next = neighbors[i];
            double nextFloor = this.getFloorLevel(new BlockPos(next.x, next.y, next.z));
            if (Math.abs(nextFloor - floor) <= 1.125 && this.canTraverse(current, next, floor, nextFloor)) {
                this.applyClearanceCost(next, nextFloor);
                neighbors[accepted++] = next;
            }
        }
        // A low slab landing can be physically clear while vanilla's whole-cell jump box clips its ceiling.
        for (Direction side : Direction.Plane.HORIZONTAL) for (int dy = -1; dy <= 1; dy++) {
            BlockPos pos = new BlockPos(current.x + side.getStepX(), current.y + dy, current.z + side.getStepZ());
            BlockPos standing = HumanDoorPassage.standingNode(this.currentContext.level(), pos);
            if (standing == null) continue;
            Node next = this.getNode(standing);
            if (next.closed) continue;
            boolean exists = false;
            for (int i = 0; i < accepted; i++) if (neighbors[i] == next) { exists = true; break; }
            if (exists) continue;
            PathType type = this.getCachedPathType(next.x, next.y, next.z);
            float cost = this.mob.getPathfindingMalus(type);
            if (cost < 0 || type == PathType.OPEN) continue;
            double nextFloor = this.getFloorLevel(standing);
            if (Math.abs(nextFloor - floor) > 1.125 || !this.canTraverse(current, next, floor, nextFloor)) continue;
            next.type = type;
            next.costMalus = Math.max(next.costMalus, cost);
            this.applyClearanceCost(next, nextFloor);
            neighbors[accepted++] = next;
        }
        return accepted;
    }

    /** Prefer room beside the body, while leaving narrow stairs and doorways available. */
    private void applyClearanceCost(Node node, double floor) {
        BlockPos pos = new BlockPos(node.x, node.y, node.z);
        float penalty = this.clearanceCosts.computeIfAbsent(pos, key -> {
            // Keep the bounded indoor stair search focused; street clearance is a preference outdoors.
            if (!this.mob.level().canSeeSky(key)) return 0F;
            double margin = this.mob.getBbWidth() / 2.0 + .35;
            AABB shoulders = new AABB(node.x + .5 - margin, floor + .7, node.z + .5 - margin,
                    node.x + .5 + margin, floor + Math.min(1.5, this.mob.getBbHeight()), node.z + .5 + margin);
            for (BlockPos near : BlockPos.betweenClosed((int) Math.floor(shoulders.minX), (int) Math.floor(shoulders.minY), (int) Math.floor(shoulders.minZ),
                    (int) Math.floor(shoulders.maxX), (int) Math.floor(shoulders.maxY), (int) Math.floor(shoulders.maxZ))) {
                for (AABB box : this.boxes(near, true)) if (box.intersects(shoulders)) return .5F;
            }
            return 0F;
        });
        node.costMalus = Math.max(node.costMalus, this.mob.getPathfindingMalus(node.type) + penalty);
    }

    private boolean canTraverse(Node from, Node to, double fromFloor, double toFloor) {
        var level = this.currentContext.level();
        // The authored spawn is on the mattress. Allow leaving a low bed alcove even when a standing
        // head initially overlaps its ceiling; all subsequent nodes retain collision checks.
        if (fromFloor > toFloor && level.getBlockState(new BlockPos(from.x, from.y - 1, from.z)).getBlock()
                instanceof net.minecraft.world.level.block.BedBlock) return true;
        if (Math.abs(fromFloor - toFloor) > .001 && (from.x == to.x || from.z == to.z)) {
            Direction.Axis travel = from.x == to.x ? Direction.Axis.Z : Direction.Axis.X;
            for (Node node : new Node[]{from, to}) {
                var support = level.getBlockState(new BlockPos(node.x, node.y - 1, node.z));
                if (support.getBlock() instanceof net.minecraft.world.level.block.StairBlock
                        && support.getValue(net.minecraft.world.level.block.StairBlock.FACING).getAxis() == travel)
                    return true;
            }
        }
        double half = this.mob.getBbWidth() / 2.0;
        for (int step = 0; step <= 4; step++) {
            double fraction = step / 4.0;
            double x = from.x + .5 + (to.x - from.x) * fraction;
            double z = from.z + .5 + (to.z - from.z) * fraction;
            double surface = Math.min(fromFloor, toFloor);
            // Follow the actual support under the feet across stair halves, rather than moving
            // the entire segment horizontally at the higher end and inventing ceiling collisions.
            for (BlockPos pos : BlockPos.betweenClosed((int) Math.floor(x - half), (int) Math.floor(surface) - 1, (int) Math.floor(z - half),
                    (int) Math.floor(x + half), (int) Math.floor(Math.max(fromFloor, toFloor)), (int) Math.floor(z + half))) {
                for (AABB box : this.boxes(pos, false)) {
                    if (box.maxY <= Math.max(fromFloor, toFloor) + .001 && box.maxX > x - half && box.minX < x + half
                            && box.maxZ > z - half && box.minZ < z + half) surface = Math.max(surface, box.maxY);
                }
            }
            if (!this.clearBody(new AABB(x - half, surface + .001, z - half,
                    x + half, surface + this.mob.getBbHeight(), z + half))) return false;
        }
        return true;
    }

    private java.util.List<AABB> boxes(BlockPos pos, boolean openingDoors) {
        var cache = openingDoors ? this.passageBoxes : this.supportBoxes;
        var known = cache.get(pos);
        if (known != null) return known;
        BlockPos key = pos.immutable();
        var level = this.currentContext.level();
        var state = level.getBlockState(key);
        if (openingDoors) {
            if (!state.getFluidState().isEmpty() || state.getBlock() instanceof DoorBlock && !HumanDoorPassage.isPassage(level, key))
                this.blockedBodies.add(key);
            if (state.getBlock() instanceof DoorBlock) state = state.setValue(DoorBlock.OPEN, true);
        }
        var boxes = state.getCollisionShape(level, key).toAabbs().stream().map(box -> box.move(key)).toList();
        cache.put(key, boxes);
        return boxes;
    }

    private boolean clearBody(AABB body) {
        for (BlockPos pos : BlockPos.betweenClosed((int) Math.floor(body.minX), (int) Math.floor(body.minY), (int) Math.floor(body.minZ),
                (int) Math.floor(body.maxX), (int) Math.floor(body.maxY), (int) Math.floor(body.maxZ))) {
            var boxes = this.boxes(pos, true);
            if (this.blockedBodies.contains(pos)) return false;
            for (AABB box : boxes) if (box.intersects(body)) return false;
        }
        return true;
    }
}
