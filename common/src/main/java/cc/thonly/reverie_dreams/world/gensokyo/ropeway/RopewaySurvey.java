package cc.thonly.reverie_dreams.world.gensokyo.ropeway;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Bounded, read-only checks for player-built lines. An unloaded corridor is never surveyed as air. */
public final class RopewaySurvey {
    private static final double STEP = .25;

    private RopewaySurvey() {}

    public static String geometry(List<BlockPos> nodes) {
        if (nodes.size() < 2 || nodes.size() > 10) return "线路需要 2 至 10 个点，包含起点和终点。";
        double total = 0;
        double lastX = 0, lastZ = 0;
        for (int i = 0; i < nodes.size(); i++) {
            BlockPos point = nodes.get(i);
            if (!valid(point)) return "第 " + (i + 1) + " 个点坐标越界。";
            if (i == 0) continue;
            if (nodes.subList(0, i).contains(point)) return "第 " + (i + 1) + " 个点与先前的选点重合。";
            BlockPos previous = nodes.get(i - 1);
            double dx = point.getX() - previous.getX();
            double dz = point.getZ() - previous.getZ();
            double dy = point.getY() - previous.getY();
            double horizontal = Math.hypot(dx, dz);
            double length = Math.sqrt(point.distSqr(previous));
            if (horizontal < 8 || length > 96) return "第 " + i + " 跨水平距离须至少 8 格，斜长不能超过 96 格。";
            if (Math.abs(dy) * 2 > horizontal) return "第 " + i + " 跨太陡，每水平 2 格最多升降 1 格。";
            if (i > 1 && dx * lastX + dz * lastZ < horizontal * .5 - 1e-8)
                return "第 " + i + " 个点转弯超过 60°，请增加缓弯点。";
            total += length;
            if (total > 256) return "各跨斜长合计不能超过 256 格。";
            lastX = dx / horizontal;
            lastZ = dz / horizontal;
        }
        return null;
    }

    private static boolean valid(BlockPos point) {
        return Math.abs((long) point.getX()) < 30_000_000 && Math.abs((long) point.getZ()) < 30_000_000
                && BlockPos.of(point.asLong()).equals(point);
    }

    public static String stations(List<BlockPos> nodes, BlockPos start, BlockPos end) {
        return stations(nodes, start, end, List.of());
    }

    /** Validate the same anchor contract on placement and when decoding a saved line. */
    public static String stations(List<BlockPos> nodes, BlockPos start, BlockPos end, List<BlockPos> supports) {
        String error = geometry(nodes);
        if (error != null) return error;
        if (!valid(start) || !valid(end) || start.equals(end)) return "两端铜块坐标越界或重合。";
        if (!beside(start, nodes.getFirst(), nodes.get(1))) return "起点铜块应在车位侧方 4 格、低 1 格，不能沿线路纵向设置。";
        if (!beside(end, nodes.getLast(), nodes.get(nodes.size() - 2))) return "终点铜块应在车位侧方 4 格、低 1 格，不能沿线路纵向设置。";
        // Older saves stored just the floor nodes. Never infer blocks or claim land on their behalf.
        if (supports.isEmpty()) return null;
        if (supports.size() != nodes.size() - 2) return "每个转向点都需要一个独立的砂轮。";
        for (int i = 0; i < supports.size(); i++) {
            var support = supports.get(i);
            if (!valid(support) || support.equals(start) || support.equals(end) || supports.subList(0, i).contains(support))
                return "第 " + (i + 1) + " 个砂轮坐标越界或与其他施工点重合。";
            if (facing(support, nodes.get(i + 1)) == null)
                return "第 " + (i + 1) + " 个砂轮应与对应转向点水平相隔 4 格、低 1 格。";
        }
        return null;
    }

    private static Direction facing(BlockPos anchor, BlockPos floor) {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            if (RopewayLine.dock(anchor, facing).equals(floor)) return facing;
        }
        return null;
    }

    private static boolean beside(BlockPos copper, BlockPos floor, BlockPos adjacent) {
        Direction facing = facing(copper, floor);
        if (facing == null) return false;
        int dx = Math.abs(adjacent.getX() - floor.getX());
        int dz = Math.abs(adjacent.getZ() - floor.getZ());
        return facing.getStepX() == 0 ? dx >= dz : dz >= dx;
    }

    static boolean isPlatform(BlockState state) {
        return state.is(Blocks.CHISELED_COPPER) || state.is(Blocks.WAXED_CHISELED_COPPER)
                || state.is(Blocks.EXPOSED_CHISELED_COPPER) || state.is(Blocks.WAXED_EXPOSED_CHISELED_COPPER)
                || state.is(Blocks.WEATHERED_CHISELED_COPPER) || state.is(Blocks.WAXED_WEATHERED_CHISELED_COPPER)
                || state.is(Blocks.OXIDIZED_CHISELED_COPPER) || state.is(Blocks.WAXED_OXIDIZED_CHISELED_COPPER);
    }

    private static LevelChunk loadedChunk(ServerLevel level, BlockPos anchor) {
        if (level.isOutsideBuildHeight(anchor) || !level.getWorldBorder().isWithinBounds(anchor)) return null;
        return level.getChunkSource().getChunkNow(anchor.getX() >> 4, anchor.getZ() >> 4);
    }

    public static boolean installed(ServerLevel level, BlockPos button) {
        var chunk = loadedChunk(level, button);
        return chunk != null && !level.isOutsideBuildHeight(button.above(2)) && isPlatform(chunk.getBlockState(button))
                && chunk.getBlockState(button.above()).isAir() && chunk.getBlockState(button.above(2)).isAir();
    }

    static boolean isSupport(BlockState state) {
        return state.is(Blocks.GRINDSTONE);
    }

    public static boolean supportInstalled(ServerLevel level, BlockPos support) {
        var chunk = loadedChunk(level, support);
        return chunk != null && isSupport(chunk.getBlockState(support));
    }

    public static String check(ServerLevel level, ServerPlayer player, RopewayLine line, RopewayPath path,
                               List<RopewayPath> other, List<BlockPos> exits) {
        if (line.id() < 2 || !player.getUUID().equals(line.owner()) || player.level() != level
                || !player.isAlive() || player.isSpectator() || !player.mayBuild()) return "没有权限在这里修建索道。";
        String error = line.anchorError();
        if (error != null) return error;
        if (path.towerCount() != line.nodes().size() - 2) return "线路与选点数量不符。";
        for (int i = 0; i < line.nodes().size(); i++) {
            double s = i == 0 ? 0 : i == line.nodes().size() - 1 ? path.length() : path.towerDistance(i - 1);
            if (path.floor(s).distanceToSqr(Vec3.atBottomCenterOf(line.nodes().get(i))) > 1e-8)
                return "线路未经过第 " + (i + 1) + " 个选点。";
        }
        for (BlockPos button : List.of(line.start(), line.end())) {
            if (!installed(level, button))
                return "请确认站台已加载、在世界范围内，使用錾制铜块并在上方留空两格。位置 " + button.toShortString();
            for (int y = 0; y <= 2; y++) {
                if (!player.mayInteract(level, button.above(y))) return "没有站台施工权限。位置 " + button.toShortString();
            }
        }
        for (BlockPos support : line.supports()) {
            if (!supportInstalled(level, support))
                return "请确认支点所在区块已加载、在世界范围内，并放有砂轮。位置 " + support.toShortString();
            if (!player.mayInteract(level, support)) return "没有砂轮支点施工权限。位置 " + support.toShortString();
        }
        var cells = sweep(path, 0, path.length());
        error = crossing(cells, line, other, exits);
        if (error != null) return error;
        return clearance(level, player, cells);
    }

    private static String clearance(ServerLevel level, ServerPlayer player, List<AABB> cells) {
        var checked = new LongOpenHashSet();
        // A tick can start between two samples and cross more than one sample boundary.
        int lookahead = (int) Math.ceil(RopewayPath.CUSTOM_SPEED / STEP);
        for (int i = 0; i < cells.size(); i++) {
            var box = cells.get(i);
            for (int j = 1; j <= lookahead && i + j < cells.size(); j++) box = box.minmax(cells.get(i + j));
            if (box.minY < level.getMinY() || box.maxY > level.getMaxY() + 1 || !level.getWorldBorder().isWithinBounds(box))
                return "车厢或挂架超出世界边界。位置 " + location(box);
            // Vanilla collision queries can read shapes protruding from adjacent blocks.
            for (int x = chunk(box.minX - 1); x <= chunk(box.maxX + 1); x++) {
                for (int z = chunk(box.minZ - 1); z <= chunk(box.maxZ + 1); z++) {
                    if (level.getChunkSource().getChunkNow(x, z) == null)
                        return "线路经过未加载区块，请靠近后再检查。区块 " + x + ", " + z;
                }
            }
            var min = BlockPos.containing(box.minX, box.minY, box.minZ);
            var max = BlockPos.containing(Math.nextDown(box.maxX), Math.nextDown(box.maxY), Math.nextDown(box.maxZ));
            for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
                if (checked.add(pos.asLong()) && !player.mayInteract(level, pos))
                    return "没有沿线施工权限。位置 " + pos.toShortString();
            }
            if (!level.noBlockCollision(null, box)) return "车厢、挂架或缆绳受阻，请清理或调整选点。位置 " + location(box);
        }
        return null;
    }

    static boolean intrudes(List<AABB> cells, BlockPos feet) {
        return intersects(cells, new AABB(feet).expandTowards(0, 1, 0));
    }

    private static boolean intersects(List<AABB> boxes, AABB space) {
        for (var box : boxes) {
            if (space.intersects(box)) return true;
        }
        return false;
    }

    private static int chunk(double coordinate) {
        return (int) Math.floor(coordinate) >> 4;
    }

    private static String location(AABB box) {
        return BlockPos.containing(box.getCenter()).toShortString();
    }

    static List<AABB> sweep(RopewayPath path, double from, double to) {
        var cells = new ArrayList<AABB>();
        var previous = path.bounds(from);
        for (double s = from; s < to; s += STEP) {
            var next = path.bounds(Math.min(s + STEP, to));
            cells.add(previous.minmax(next));
            previous = next;
        }
        return cells;
    }

    static String crossing(List<AABB> cells, RopewayLine line, List<RopewayPath> others) {
        return crossing(cells, line, others, List.of());
    }

    static String crossing(List<AABB> cells, RopewayLine line, List<RopewayPath> others, List<BlockPos> exits) {
        var start = new AABB(line.start()).minmax(new AABB(line.start().above(2)));
        var end = new AABB(line.end()).minmax(new AABB(line.end().above(2)));
        var anchors = new ArrayList<AABB>(line.supports().size() + 2);
        anchors.add(start);
        anchors.add(end);
        AABB extent = start.minmax(end);
        for (var support : line.supports()) {
            var block = new AABB(support);
            anchors.add(block);
            extent = extent.minmax(block);
        }
        for (var exit : exits) {
            if (intrudes(anchors, exit) || intrudes(cells, exit))
                return "线路、站台或砂轮占用了其他站台的下车位置。位置 " + exit.toShortString();
        }
        for (int i = 0; i < cells.size(); i++) {
            var box = cells.get(i);
            extent = extent.minmax(box);
            if (box.intersects(start) || box.intersects(end)) return "车厢紧贴站台，请改换铜块朝向。位置 " + location(box);
            // Adjacent slices of one track overlap by design. Compare non-local returns.
            for (int j = 0; j <= i - 8 / STEP; j++) {
                if (box.intersects(cells.get(j))) return "线路折回并与自身相交。位置 " + location(box);
            }
        }
        for (var other : others) {
            for (double s = 0; s < other.length(); s += 8) {
                double to = Math.min(s + 8, other.length());
                // The midpoint is at most four blocks of arc length from either end.
                Vec3 center = other.floor((s + to) / 2);
                var reach = new AABB(center, center).inflate(6.1, 9.1, 6.1);
                if (!extent.intersects(reach)) continue;
                var nearby = cells.stream().filter(reach::intersects).toList();
                if (nearby.isEmpty() && !intersects(anchors, reach)) continue;
                for (var box : sweep(other, s, to)) {
                    if (intersects(anchors, box)) return "站台或砂轮侵入已有线路。位置 " + location(box);
                    if (intersects(nearby, box)) return "与已有索道相交，请增加间距或高差。位置 " + location(box);
                }
            }
        }
        return null;
    }
}
