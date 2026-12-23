package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData.Anchor;
import cc.thonly.reverie_dreams.world.gensokyo.gen.TenguSettlementPlan.Role;
import cc.thonly.reverie_dreams.world.gensokyo.gen.TenguSettlementPlan.Template;
import cc.thonly.reverie_dreams.world.gensokyo.road.GensokyoRoadNetwork;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Fits the tengu settlement to one world seed. The map gains graded ground, roads and building anchors in a
 * private view; the exact paving, retaining walls and roadside lamps are written per chunk by {@link #generate}.
 */
final class TenguSettlement {
    static final Map<Role, List<String>> TEMPLATES = Map.of(
            Role.FIXED, List.of("tengu_gate", "tengu_hall"),
            Role.PUBLIC, List.of("tengu_office", "tengu_press", "tengu_guardhouse", "tengu_watchtower", "tengu_tavern", "tengu_sutra", "tengu_dojo", "tengu_smithy", "tengu_stage", "tengu_brewery", "tengu_studio", "tengu_observatory", "tengu_cedar", "tengu_iizuna", "tengu_bath", "tengu_drum"),
            Role.HOME, List.of("tengu_house_a", "tengu_house_b", "tengu_house_c", "tengu_house_d", "tengu_house_e", "tengu_row_a", "tengu_row_b", "tengu_house_f", "tengu_house_g"),
            Role.CLIFF, List.of("tengu_cliff_a", "tengu_cliff_b", "tengu_cliff_c", "tengu_teahouse"),
            Role.SHOP, List.of("tengu_paper_a", "tengu_paper_b", "tengu_store_a", "tengu_store_b", "tengu_papermill", "tengu_kura"),
            Role.LANDING, List.of("tengu_landing_a", "tengu_landing_b", "tengu_terrace"),
            Role.YARD, List.of("tengu_board", "tengu_well", "tengu_hokora", "tengu_woodpile", "tengu_newsrack", "tengu_shogi", "tengu_roost", "tengu_stall_a", "tengu_stall_b", "tengu_maple", "tengu_pond", "tengu_garden"),
            Role.PART, List.of("tengu_lantern", "tengu_walkway", "tengu_bridge", "tengu_stockade"));
    private static final String[] ROTATIONS = {"NONE", "CLOCKWISE_90", "CLOCKWISE_180", "COUNTERCLOCKWISE_90"};

    private final GensokyoMapData map;
    private final Long2ObjectMap<List<Detail>> details;

    private record Detail(BlockPos pos, BlockState state) {}

    private TenguSettlement(GensokyoMapData map, Long2ObjectMap<List<Detail>> details) {
        this.map = map;
        this.details = details;
    }

    /** The settled map, or the given one when it has no room for the settlement. */
    GensokyoMapData map() { return map; }

    static TenguSettlement resolve(GensokyoMapData map, long seed) {
        if (map.id().equals(GensokyoChunkGenerator.DEFAULT_MAP)
                && map.contains(TenguSettlementPlan.MIN_X, TenguSettlementPlan.MIN_Z)
                && map.contains(TenguSettlementPlan.MIN_X + TenguSettlementPlan.WIDTH - 1, TenguSettlementPlan.MIN_Z + TenguSettlementPlan.DEPTH - 1)) {
            try {
                return settle(map, new TenguSettlementPlan(seed, ground(map), templates()));
            } catch (IllegalStateException failure) {
                // An edited map may leave no walkable line for the fixed roads. The rest of Gensokyo stays usable.
                ReverieDreams.LOGGER.error("The tengu settlement does not fit map {} version {}", map.id(), map.mapVersion(), failure);
            }
        }
        return new TenguSettlement(map, new Long2ObjectOpenHashMap<>());
    }

    static TenguSettlementPlan.Ground ground(GensokyoMapData map) {
        return new TenguSettlementPlan.Ground() {
            @Override
            public int height(int x, int z) { return map.heightAt(x, z); }

            @Override
            public boolean water(int x, int z) { return map.surfaceStateAt(x, z).is(Blocks.WATER); }

            @Override
            public int road(int x, int z) {
                // The network also lists cleared verges, which are still grass.
                return map.surfaceStateAt(x, z).is(Blocks.GRASS_BLOCK) ? TenguSettlementPlan.NONE : map.roads().pavementY(x, z);
            }
        };
    }

    private static Map<String, Template> templates() {
        var result = new HashMap<String, Template>();
        TEMPLATES.forEach((role, names) -> names.forEach(name -> {
            var metadata = BuiltInRegistryProviders.GENSOKYO_STRUCTURE_METADATA.get(ReverieDreams.id("gensokyo/" + name))
                    .orElseThrow(() -> new IllegalStateException("Missing tengu settlement template " + name)).value();
            var points = new HashMap<String, BlockPos>();
            for (var point : metadata.functionPoints()) points.put(point.id(), point.pos());
            BlockPos size = metadata.size(), door = points.get("entrance"), min = points.get("body_min"), max = points.get("body_max");
            if (door == null || min == null || max == null) throw new IllegalStateException("Unmeasured tengu settlement template " + name);
            result.put(name, new Template(name, role, size.getX(), size.getY(), size.getZ(), door.getX(), door.getY(), door.getZ(),
                    min.getX(), min.getZ(), max.getX(), max.getZ(), min.getY()));
        }));
        return result;
    }

    private static TenguSettlement settle(GensokyoMapData map, TenguSettlementPlan plan) {
        int width = TenguSettlementPlan.WIDTH;
        short[] heights = new short[plan.height.length], surfaces = new short[heights.length];
        Arrays.fill(heights, (short) GensokyoMapData.NO_SURFACE);
        Arrays.fill(surfaces, (short) GensokyoMapData.NO_SURFACE);
        var base = new int[TenguSettlementPlan.SLAB + 1];
        for (byte code = 1; code < base.length; code++) {
            base[code] = map.surfacePalette().indexOf(distant(code));
            if (base[code] < 0) throw new IllegalStateException("The map has no surface for " + distant(code));
        }
        var roads = new ArrayList<GensokyoRoadNetwork.Column>();
        var details = new Long2ObjectOpenHashMap<List<Detail>>();
        for (int k = 0; k < heights.length; k++) {
            int x = TenguSettlementPlan.MIN_X + k % width, z = TenguSettlementPlan.MIN_Z + k / width, y = plan.height[k];
            byte use = plan.use[k], surface = plan.surface[k];
            if (plan.changed(k)) heights[k] = (short) y;
            if (surface != TenguSettlementPlan.KEEP) {
                surfaces[k] = (short) base[surface];
                put(details, new BlockPos(x, y, z), pick(paving(surface), x, y, z));
            }
            if (use != TenguSettlementPlan.FREE) {
                int pavement = use == TenguSettlementPlan.DECK ? plan.level[k] : y;
                roads.add(new GensokyoRoadNetwork.Column(x, z, pavement, pavement + 1, Math.max(pavement + 1, plan.clear[k])));
            }
        }
        for (var wall : plan.walls)
            for (int y = wall.y0(); y <= wall.y1(); y++)
                put(details, new BlockPos(wall.x(), y, wall.z()), pick(MASONRY, wall.x(), y, wall.z()));
        for (var lamp : plan.lamps)
            put(details, new BlockPos(lamp.x(), lamp.y(), lamp.z()), RDBlocks.STONE_LANTERN.asBlock().defaultBlockState()
                    .setValue(HorizontalDirectionalBlock.FACING, Direction.from2DDataValue(lamp.turns() + 2)));

        var anchors = new ArrayList<>(map.anchors());
        for (var lot : plan.placed)
            anchors.add(new Anchor(ReverieDreams.id(lot.id()), "template", ReverieDreams.id("gensokyo/" + lot.template().name()), null,
                    new BlockPos(lot.x(), lot.y(), lot.z()), ROTATIONS[lot.turns()], "NONE", 1, 1));
        int x = TenguSettlementPlan.MIN_X - map.originX(), z = TenguSettlementPlan.MIN_Z - map.originZ();
        return new TenguSettlement(new GensokyoMapData(map.formatVersion(), map.mapVersion(), map.id(), map.width(), map.depth(),
                map.originX(), map.originZ(), map.minY(), map.worldHeight(), map.seaLevel(), map.dirtDepth(),
                map.biomeTransition(), map.spawn(), map.biomePalette(), map.surfacePalette(),
                map.heightLayer().patched(x, z, width, heights), map.biomeLayer(), map.surfaceLayer().patched(x, z, width, surfaces),
                List.copyOf(anchors), map.underground(), map.roads().with(roads)), details);
    }

    private static void put(Long2ObjectMap<List<Detail>> details, BlockPos pos, BlockState state) {
        details.computeIfAbsent(ChunkPos.pack(pos.getX() >> 4, pos.getZ() >> 4), key -> new ArrayList<>()).add(new Detail(pos, state));
    }

    /** Runs after the headroom is cleared and before the buildings are written. */
    void generate(ChunkAccess chunk) {
        var list = details.get(chunk.getPos().pack());
        if (list == null) return;
        for (var detail : list) chunk.setBlockState(detail.pos, detail.state, Block.UPDATE_NONE);
    }

    // ---------------------------------------------------------------- materials

    private static final WeightedList<BlockState> MASONRY = WeightedList.<BlockState>builder()
            .add(Blocks.STONE_BRICKS.defaultBlockState(), 45)
            .add(Blocks.COBBLESTONE.defaultBlockState(), 25)
            .add(Blocks.ANDESITE.defaultBlockState(), 15)
            .add(Blocks.MOSSY_STONE_BRICKS.defaultBlockState(), 9)
            .add(Blocks.MOSSY_COBBLESTONE.defaultBlockState(), 6).build();
    private static final WeightedList<BlockState> STREET = WeightedList.<BlockState>builder()
            .add(Blocks.STONE_BRICKS.defaultBlockState(), 37)
            .add(Blocks.COBBLESTONE.defaultBlockState(), 20)
            .add(Blocks.ANDESITE.defaultBlockState(), 13)
            .add(Blocks.POLISHED_ANDESITE.defaultBlockState(), 12)
            .add(Blocks.MOSSY_STONE_BRICKS.defaultBlockState(), 7)
            .add(Blocks.GRAVEL.defaultBlockState(), 6)
            .add(Blocks.MOSSY_COBBLESTONE.defaultBlockState(), 5).build();
    private static final WeightedList<BlockState> LANE = WeightedList.<BlockState>builder()
            .add(Blocks.COBBLESTONE.defaultBlockState(), 34)
            .add(Blocks.GRAVEL.defaultBlockState(), 21)
            .add(Blocks.ANDESITE.defaultBlockState(), 17)
            .add(Blocks.STONE_BRICKS.defaultBlockState(), 14)
            .add(Blocks.MOSSY_COBBLESTONE.defaultBlockState(), 14).build();
    private static final WeightedList<BlockState> TRAIL = WeightedList.<BlockState>builder()
            .add(Blocks.GRAVEL.defaultBlockState(), 32)
            .add(Blocks.COARSE_DIRT.defaultBlockState(), 30)
            .add(Blocks.COBBLESTONE.defaultBlockState(), 17)
            .add(Blocks.PACKED_MUD.defaultBlockState(), 13)
            .add(Blocks.MOSSY_COBBLESTONE.defaultBlockState(), 8).build();
    private static final WeightedList<BlockState> EARTH = WeightedList.<BlockState>builder()
            .add(Blocks.COARSE_DIRT.defaultBlockState(), 7)
            .add(Blocks.GRAVEL.defaultBlockState(), 3).build();
    private static final Map<Direction, WeightedList<BlockState>> STEPS = Map.of(
            Direction.NORTH, steps(Direction.NORTH), Direction.EAST, steps(Direction.EAST),
            Direction.SOUTH, steps(Direction.SOUTH), Direction.WEST, steps(Direction.WEST));

    private static WeightedList<BlockState> steps(Direction facing) {
        return WeightedList.<BlockState>builder()
                .add(Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, facing), 4)
                .add(Blocks.MOSSY_STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, facing), 1).build();
    }

    private static final WeightedList<BlockState> HALF_STEPS = WeightedList.<BlockState>builder()
            .add(Blocks.STONE_BRICK_SLAB.defaultBlockState(), 4)
            .add(Blocks.MOSSY_STONE_BRICK_SLAB.defaultBlockState(), 1).build();

    private static BlockState pick(WeightedList<BlockState> mix, int x, int y, int z) {
        return mix.getRandomOrThrow(RandomSource.create(Mth.getSeed(x, y, z)));
    }

    private static WeightedList<BlockState> paving(byte surface) {
        return switch (surface) {
            case TenguSettlementPlan.STONE -> STREET;
            case TenguSettlementPlan.LANE -> LANE;
            case TenguSettlementPlan.TRAIL -> TRAIL;
            case TenguSettlementPlan.RUBBLE -> MASONRY;
            case TenguSettlementPlan.EARTH -> EARTH;
            case TenguSettlementPlan.SLAB -> HALF_STEPS;
            default -> STEPS.get(climb(surface));
        };
    }

    /** The map's own surface for a column, as seen in distant terrain. The palette is part of the farm survey and stays as it is. */
    private static BlockState distant(byte surface) {
        return switch (surface) {
            case TenguSettlementPlan.STONE, TenguSettlementPlan.RUBBLE, TenguSettlementPlan.SLAB -> Blocks.STONE_BRICKS.defaultBlockState();
            case TenguSettlementPlan.LANE -> Blocks.ANDESITE.defaultBlockState();
            case TenguSettlementPlan.TRAIL, TenguSettlementPlan.EARTH -> Blocks.COARSE_DIRT.defaultBlockState();
            default -> Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, climb(surface));
        };
    }

    private static Direction climb(byte surface) {
        return switch (surface) {
            case TenguSettlementPlan.STAIR_N -> Direction.NORTH;
            case TenguSettlementPlan.STAIR_E -> Direction.EAST;
            case TenguSettlementPlan.STAIR_S -> Direction.SOUTH;
            case TenguSettlementPlan.STAIR_W -> Direction.WEST;
            default -> throw new IllegalArgumentException("Not a stair: " + surface);
        };
    }
}
