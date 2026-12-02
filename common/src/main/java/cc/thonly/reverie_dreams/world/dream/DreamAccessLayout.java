package cc.thonly.reverie_dreams.world.dream;

import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.ScaffoldingBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/** Two starter connections; the rest of the archipelago remains open exploration. */
public final class DreamAccessLayout {
    public static final int GRID_Y = 64;

    public record Access(String id, BlockPos port, BlockPos top, Direction outward) {
        public BlockPos foot() {
            return new BlockPos(top.getX(), GRID_Y, top.getZ());
        }

        public BlockPos gridLanding() {
            int x = Math.round(top.getX() / 16.0f) * 16;
            int z = Math.round(top.getZ() / 16.0f) * 16;
            return Math.abs(x - top.getX()) <= Math.abs(z - top.getZ())
                    ? new BlockPos(x, GRID_Y, top.getZ()) : new BlockPos(top.getX(), GRID_Y, z);
        }
    }

    private record Plan(List<Access> accesses, Map<BlockPos, BlockState> blocks) { }
    private static final Map<Long, Plan> PLANS = new LinkedHashMap<>(8, .75f, true);

    public static List<Access> accesses(long seed) {
        return plan(seed).accesses();
    }

    public static Map<BlockPos, BlockState> blocks(long seed) {
        return plan(seed).blocks();
    }

    public static void forEachBlockInChunk(long seed, int chunkX, int chunkZ,
                                           BiConsumer<BlockPos, BlockState> sink) {
        if (chunkX < -16 || chunkX >= 16 || chunkZ < -16 || chunkZ >= 16)
            return;
        blocks(seed).forEach((pos, state) -> {
            if (Math.floorDiv(pos.getX(), 16) == chunkX && Math.floorDiv(pos.getZ(), 16) == chunkZ)
                sink.accept(pos, state);
        });
    }

    private static synchronized Plan plan(long seed) {
        Plan cached = PLANS.get(seed);
        if (cached != null)
            return cached;
        var island = DreamArchipelagoLayout.modules(seed, 0, 0).stream()
                .filter(module -> module.id().startsWith("wild_0_")).findFirst().orElseThrow();
        var exit = island.scene().exits().entrySet().iterator().next();
        BlockPos port = island.origin().offset(exit.getValue());
        List<Access> accesses = List.of(
                new Access("station", new BlockPos(-32, 128, 0), new BlockPos(-32, 128, -2), Direction.NORTH),
                new Access("first_island", port, port.relative(exit.getKey(), 8), exit.getKey()));
        Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
        for (Access access : accesses)
            build(blocks, access);
        Plan result = new Plan(accesses, Map.copyOf(blocks));
        if (PLANS.size() >= 8)
            PLANS.remove(PLANS.keySet().iterator().next());
        PLANS.put(seed, result);
        return result;
    }

    private static void build(Map<BlockPos, BlockState> blocks, Access access) {
        Direction side = access.outward().getClockWise();
        int length = access.port().distManhattan(access.top());
        BlockState floor = RDBlocks.DREAM_STONE_BRICK.block().defaultBlockState();
        BlockState rail = Blocks.BAMBOO_FENCE.defaultBlockState()
                .setValue(FenceBlock.NORTH, access.outward().getAxis() == Direction.Axis.Z)
                .setValue(FenceBlock.SOUTH, access.outward().getAxis() == Direction.Axis.Z)
                .setValue(FenceBlock.EAST, access.outward().getAxis() == Direction.Axis.X)
                .setValue(FenceBlock.WEST, access.outward().getAxis() == Direction.Axis.X);
        for (int step = 0; step <= length; step++) {
            BlockPos center = access.port().relative(access.outward(), step);
            for (int offset = -2; offset <= 2; offset++) {
                BlockPos pos = center.relative(side, offset);
                blocks.put(pos, floor);
                for (int dy = 1; dy <= 3; dy++)
                    blocks.put(pos.above(dy), Blocks.AIR.defaultBlockState());
                // Leave the existing east/west bridge's three walking lanes open at the T-junction.
                if (Math.abs(offset) == 2 && (!access.id().equals("station") || step >= 2))
                    blocks.put(pos.above(), step == length ? Blocks.SEA_LANTERN.defaultBlockState() : rail);
            }
        }
        for (int offset = -2; offset <= 2; offset++) {
            BlockPos end = access.top().relative(access.outward()).relative(side, offset);
            blocks.put(end, floor);
            blocks.put(end.above(), Blocks.BAMBOO_FENCE.defaultBlockState()
                    .setValue(side == Direction.EAST || side == Direction.WEST ? FenceBlock.EAST : FenceBlock.NORTH, true)
                    .setValue(side == Direction.EAST || side == Direction.WEST ? FenceBlock.WEST : FenceBlock.SOUTH, true));
        }
        // A three-wide lower landing meets the nearest existing blue line, at most eight blocks away.
        BlockPos foot = access.foot(), landing = access.gridLanding();
        Direction toward = foot.getX() != landing.getX()
                ? (landing.getX() > foot.getX() ? Direction.EAST : Direction.WEST)
                : (landing.getZ() > foot.getZ() ? Direction.SOUTH : Direction.NORTH);
        for (int step = 0; step <= foot.distManhattan(landing); step++) {
            BlockPos center = foot.relative(toward, step);
            for (int offset = -1; offset <= 1; offset++) {
                BlockPos pos = center.relative(toward.getClockWise(), offset);
                blocks.put(pos, floor);
                for (int dy = 1; dy <= 3; dy++)
                    blocks.put(pos.above(dy), Blocks.AIR.defaultBlockState());
            }
        }
        blocks.put(foot.relative(side), Blocks.SEA_LANTERN.defaultBlockState());
        for (int y = GRID_Y + 1; y <= access.top().getY(); y++) {
            blocks.put(new BlockPos(foot.getX(), y, foot.getZ()), Blocks.SCAFFOLDING.defaultBlockState()
                    .setValue(ScaffoldingBlock.DISTANCE, 0));
        }
    }

    private DreamAccessLayout() { }
}
