package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.ropeway.RopewayPath;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.storage.TagValueInput;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The fixed line is built once during decoration. No station repair or clearing on chunk load. */
public final class RopewayWorks {
    private RopewayWorks() {}

    // The feet are surveyed independently on each hillside. The lintels follow the cable saddles.
    private record Footing(int north, int south) {}
    private static final List<Footing> FEET = List.of(
            new Footing(722, 714), new Footing(740, 735),
            new Footing(788, 786), new Footing(813, 812));

    private static final class Layout {
        static final CavePlan PLAN = new CavePlan();
        static final Map<BlockPos, List<String>> SIGNS = new HashMap<>();
        static final List<BlockPos> MARKERS = build();

        private static List<BlockPos> build() {
            RopewayTerminals.lower(PLAN);
            RopewayTerminals.upper(PLAN);
            List<BlockPos> markers = new ArrayList<>();
            for (int i = 0; i < FEET.size(); i++) {
                BlockPos saddle = BlockPos.containing(RopewayPath.towers().get(i));
                Footing foot = FEET.get(i);
                int x = saddle.getX(), y = saddle.getY(), z = saddle.getZ();
                portal(PLAN, x, y, z, foot.north, foot.south, false);
                markers.add(saddle.above(2));
            }
            turn(PLAN);
            markers.add(new BlockPos(5613, 845, 4875));
            for (BlockPos pos : markers) {
                PLAN.put(pos.getX(), pos.getY(), pos.getZ(), Blocks.WAXED_CHISELED_COPPER);
            }
            return List.copyOf(markers);
        }
    }

    public static List<BlockPos> checkpoints() {
        return Layout.MARKERS;
    }

    public static boolean present(ServerLevel level, BlockPos pos) {
        return level.hasChunkAt(pos) && level.getBlockState(pos).is(Blocks.WAXED_CHISELED_COPPER);
    }

    static CavePlan plan() {
        return Layout.PLAN;
    }

    public static void place(WorldGenLevel level, ChunkAccess chunk) {
        int x = chunk.getPos().getMinBlockX(), z = chunk.getPos().getMinBlockZ();
        if (x + 15 < 5568 || x > 6770 || z + 15 < 4810 || z > 5149) return;
        plan().place(chunk, entity -> {
            if (entity instanceof SignBlockEntity sign) writeSign(sign, level.registryAccess());
        });
    }

    /** Includes air inside portals, eaves and the three-block path to the west gate. */
    public static boolean reserves(BlockPos pos) {
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        if (x < 5567 || x > 6774 || z < 4805 || z > 5153 || y < 663 || y > 851) return false;
        if (y <= 704) {
            return x >= 6384 && x <= 6415 && z >= 5089 && z <= 5111
                    || x > 6415 && x <= 6421 && z >= 5097 && z <= 5105 && y <= 690
                    || x >= 6768 && x <= 6772 && z >= 5146 && z <= 5151 && y <= 672;
        }
        if (x < 5634) {
            return x >= 5604 && x <= 5627 && z >= 4871 && z <= 4894 && y >= 817
                    || x >= 5605 && x <= 5627 && z >= 4844 && z <= 4858 && y >= 812 && y <= 828
                    || x >= 5613 && x <= 5627 && z >= 4859 && z <= 4867 && y >= 816 && y <= 829
                    || x >= 5619 && x <= 5626 && z >= 4825 && z < 4844 && y >= 812 && y <= 825
                    || x <= 5575 && z <= 4832 && y >= 811 && y <= 822
                    || x <= 5624 && z >= 4823 && z <= 4832 && y >= 811 && y <= 826;
        }
        for (var saddle : RopewayPath.towers()) {
            if (Math.abs(x + .5 - saddle.x) <= 4 && Math.abs(z + .5 - saddle.z) <= 10
                    && y >= saddle.y - 33 && y <= saddle.y + 6) return true;
        }
        return false;
    }

    static void sign(CavePlan p, int x, int y, int z, Direction face, String... lines) {
        BlockPos pos = new BlockPos(x, y, z);
        Layout.SIGNS.put(pos, List.of(lines));
        p.put(x, y, z, Blocks.BIRCH_WALL_SIGN.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, face));
    }

    private static void writeSign(SignBlockEntity sign, HolderLookup.Provider registries) {
        var lines = Layout.SIGNS.get(sign.getBlockPos());
        SignText text = new SignText();
        for (int i = 0; i < lines.size(); i++) {
            String key = lines.get(i);
            Component row = key.isEmpty() || key.startsWith("<") || key.endsWith(">")
                    ? Component.literal(key) : Component.translatable("block.reverie_dreams.ropeway_sign." + key);
            text = text.setMessage(i, row);
        }
        // Generated signs are unattached until CavePlan finishes this callback.
        CompoundTag tag = new CompoundTag();
        tag.put("front_text", SignText.DIRECT_CODEC.encodeStart(
                registries.createSerializationContext(NbtOps.INSTANCE), text).getOrThrow());
        tag.putBoolean("is_waxed", true);
        sign.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, registries, tag));
    }

    /** Two timber bents on masonry shoes, braced below the car and tied above its grip. */
    private static void portal(CavePlan p, int x, int y, int z, int leftY, int rightY, boolean acrossX) {
        int dx = acrossX ? 1 : 0, dz = 1 - dx;
        BlockState tie = timber(acrossX ? Direction.Axis.X : Direction.Axis.Z);
        for (int side : new int[]{-1, 1}) {
            int u = x + 6 * side * dx, v = z + 6 * side * dz;
            int ground = side < 0 ? leftY : rightY;
            p.box(u - 1, ground - 2, v - 1, u + 1, ground + 1, v + 1, Blocks.STONE_BRICKS);
            p.box(u - 1, ground + 2, v - 1, u + 1, ground + 2, v + 1, Blocks.POLISHED_ANDESITE);
            for (int edge = -1; edge <= 1; edge++) {
                int a = u + edge * dz, b = v + edge * dx;
                p.box(a, ground + 3, b, a, y + 2, b, edge == 0 ? Blocks.POLISHED_DEEPSLATE : Blocks.STRIPPED_DARK_OAK_LOG);
                for (int ring : new int[]{ground + 3, y - 10, y - 3, y + 2}) {
                    p.put(a, ring, b, edge == 0 ? Blocks.WAXED_CHISELED_COPPER : Blocks.WAXED_CUT_COPPER);
                }
                if (edge != 0) p.put(a, y + 3, b, Blocks.DEEPSLATE_TILE_SLAB);
            }
            p.put(u, y + 3, v, Blocks.CHISELED_STONE_BRICKS);
            p.put(u, y + 4, v, Blocks.LANTERN);
            // The diagonal trolley clips inboard braces. Support the ends of the lintel from outside.
            p.box(u + dx * side, y - 1, v + dz * side, u + dx * side, y + 1, v + dz * side,
                    Blocks.STRIPPED_SPRUCE_LOG);
            for (int step = 1; step <= 5; step++) {
                int a = x + side * step * dx, b = z + side * step * dz;
                p.box(a, y - 11 - step, b, a, y - 10 - step, b, Blocks.STRIPPED_SPRUCE_LOG);
            }
        }
        for (int i = -7; i <= 7; i++) {
            int a = x + i * dx, b = z + i * dz;
            // The four rollers are offset along X on the diagonal spans.
            int span = Math.abs(i) < 6 ? 1 : 0;
            p.box(a - dz * span, y + 2, b - dx * span, a + dz * span, y + 2, b + dx * span, tie);
            if (Math.abs(i) < 6) p.put(a, y - 10, b, tie);
            if (Math.abs(i) != 6) p.put(a, y + 3, b, Blocks.DEEPSLATE_TILE_SLAB);
        }
    }

    static BlockState timber(Direction.Axis axis) {
        return Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS, axis);
    }

    private static void turn(CavePlan p) {
        // Offset the bent north of the tangent to clear the inside lane as it turns.
        portal(p, 5622, 843, 4884, 824, 822, false);
        portal(p, 5613, 843, 4875, 822, 822, true);
        // Curved service gantry carried by both lintels. Stitch adjacent raster rows so
        // diagonal courses are face-connected even at the inside of the turn.
        var inside = RopewayPath.of(0);
        var outside = RopewayPath.of(1);
        int segments = (int) Math.ceil((outside.bendEnd() - outside.bendStart()) * 4);
        BlockPos last = new BlockPos(5622, 845, 4885);
        for (int i = 0; i <= segments; i++) {
            double fraction = (double) i / segments;
            var a = inside.cable(inside.bendStart() + fraction * (inside.bendEnd() - inside.bendStart()));
            var b = outside.cable(outside.bendStart() + fraction * (outside.bendEnd() - outside.bendStart()));
            BlockPos next = BlockPos.containing(a.lerp(b, .5)).above(2);
            join(p, last, next);
            last = next;
        }
        join(p, last, new BlockPos(5613, 845, 4875));
    }

    private static void join(CavePlan p, BlockPos a, BlockPos b) {
        int x = Math.min(a.getX(), b.getX()), z = Math.min(a.getZ(), b.getZ());
        int u = Math.max(a.getX(), b.getX()), v = Math.max(a.getZ(), b.getZ());
        p.box(x, 845, z, u, 845, v, Blocks.POLISHED_DEEPSLATE);
        p.box(x, 846, z, u, 846, v, Blocks.WAXED_CUT_COPPER_SLAB);
    }
}
