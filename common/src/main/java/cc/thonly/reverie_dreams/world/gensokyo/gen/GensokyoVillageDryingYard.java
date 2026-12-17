package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.mixin.accessor.StructureTemplateAccessor;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import com.google.gson.Gson;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The farm court and orchard lanes outside the southeast curtain wall. */
final class GensokyoVillageDryingYard {
    private static final Identifier PLAN = Identifier.parse("reverie_dreams:gensokyo/human-village-drying-yard.json");
    private static final Identifier WALL = Identifier.parse("reverie_dreams:human_village_wall");
    private static final String MARKER = "human-village-drying-yard-v1";
    private record Entrance(int x, int z, Direction side, int width) {}
    private record Plan(int x, int z, List<Entrance> entrances, Map<String, List<String>> palette, List<String> rows) {}
    private record Tile(BlockPos floor, List<BlockState> stack) {}
    private final Map<Long, List<Tile>> chunks = new HashMap<>();
    private final Set<Long> columns = new HashSet<>();
    private BoundingBox extent;

    GensokyoVillageDryingYard(ServerLevel level, GensokyoMapData map,
                             Map<Identifier, BoundingBox> bounds, GensokyoFarmlands farm) {
        var wall = map.anchors().stream().filter(a -> a.id().equals(WALL)).findFirst();
        if (wall.isEmpty() || !"NONE".equals(wall.get().rotation()) || !"NONE".equals(wall.get().mirror())
                || wall.get().scale() != 1 || wall.get().template() == null) return;

        Plan plan;
        var palette = new HashMap<String, List<BlockState>>();
        try (var reader = level.getServer().getResourceManager().getResourceOrThrow(PLAN).openAsReader()) {
            plan = new Gson().fromJson(reader, Plan.class);
            var blocks = level.registryAccess().lookupOrThrow(Registries.BLOCK);
            for (var entry : plan.palette().entrySet()) {
                var stack = new ArrayList<BlockState>();
                for (String name : entry.getValue())
                    stack.add(BlockStateParser.parseForBlock(blocks, name, false).blockState());
                palette.put(entry.getKey(), List.copyOf(stack));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (CommandSyntaxException e) {
            throw new IllegalStateException("Invalid block in " + PLAN, e);
        }

        // Keep every other authored building's complete footprint. For the enclosing wall,
        // test its real columns, including the foundations, across all occupied heights.
        var tiles = new ArrayList<Tile>();
        var entryPavement = new HashSet<BlockPos>();
        var buffered = new HashSet<Long>();
        var wallBox = bounds.get(WALL);
        for (int dz = 0; dz < plan.rows().size(); dz++) {
            String row = plan.rows().get(dz);
            for (int dx = 0; dx < row.length(); dx++) {
                char symbol = row.charAt(dx);
                if (symbol == '.') continue;
                var stack = palette.get(String.valueOf(symbol));
                if (stack == null || stack.isEmpty()) throw new IllegalStateException("Unknown or empty yard tile " + symbol);
                int x = plan.x() + dx, z = plan.z() + dz;
                if (!map.contains(x, z) || !wallBox.intersects(x - 2, z - 2, x + 2, z + 2)) return;
                var floor = new BlockPos(x, map.heightAt(x, z), z);
                if (!tiles.isEmpty() && tiles.getFirst().floor().getY() != floor.getY()) return;
                if (!map.surfaceStateAt(x, z).is(Blocks.GRASS_BLOCK) || farm.reserved(floor)
                        || map.roads().pavementY(x, z) != Short.MIN_VALUE) return;
                if (stack.size() == 1 && stack.getFirst().is(Blocks.DIRT_PATH)) entryPavement.add(floor);
                tiles.add(new Tile(floor, stack));
                for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++)
                    buffered.add(BlockPos.asLong(x + i, 0, z + j));
            }
        }
        int grade = tiles.getFirst().floor().getY();
        for (var entrance : plan.entrances()) {
            var edge = new BlockPos(entrance.x(), grade, entrance.z());
            for (int i = 0; i < entrance.width(); i++) {
                var end = entrance.side().getAxis() == Direction.Axis.Z ? edge.east(i) : edge.south(i);
                if (!entryPavement.contains(end) || !farm.fieldPathAtGrade(end.relative(entrance.side()))) return;
            }
        }
        var site = BoundingBox.encapsulatingPositions(tiles.stream()
                .map(tile -> tile.floor().above(tile.stack().size() - 1)).toList()).orElseThrow();
        for (var entry : bounds.entrySet()) {
            if (entry.getKey().equals(WALL)) continue;
            var box = entry.getValue();
            if (!box.intersects(site.minX() - 2, site.minZ() - 2, site.maxX() + 2, site.maxZ() + 2)) continue;
            for (var tile : tiles) {
                var p = tile.floor();
                if (box.intersects(p.getX() - 2, p.getZ() - 2, p.getX() + 2, p.getZ() + 2)
                        && box.maxY() >= p.getY() - 2 && box.minY() <= p.getY() + tile.stack().size() + 2) return;
            }
        }
        var template = level.getStructureManager().getOrCreate(wall.get().template());
        var origin = wall.get().pos();
        for (var info : ((StructureTemplateAccessor) template).reverie$getPalettes().getFirst().blocks()) {
            if (!info.state().isAir() && buffered.contains(BlockPos.asLong(origin.getX() + info.pos().getX(), 0,
                    origin.getZ() + info.pos().getZ()))) return;
        }
        extent = new BoundingBox(site.minX(), grade, site.minZ(), site.maxX(), site.maxY(), site.maxZ());
        for (var tile : tiles) {
            var p = tile.floor();
            chunks.computeIfAbsent(ChunkPos.containing(p).pack(), key -> new ArrayList<>()).add(tile);
            columns.add(BlockPos.asLong(p.getX(), 0, p.getZ()));
        }
    }

    boolean reserved(BlockPos pos) {
        if (extent == null || !extent.intersects(pos.getX(), pos.getZ(), pos.getX(), pos.getZ())) return false;
        return pos.getY() >= extent.minY() && pos.getY() <= extent.maxY()
                && columns.contains(BlockPos.asLong(pos.getX(), 0, pos.getZ()));
    }

    void generate(ChunkAccess chunk) {
        var tiles = chunks.get(chunk.getPos().pack());
        if (tiles == null || GensokyoStructureChunkState.has(chunk, MARKER)) return;
        // Inspect the entire slice before writing its ground and above-ground blocks.
        for (var tile : tiles) {
            if (!chunk.getBlockState(tile.floor()).is(Blocks.GRASS_BLOCK)) return;
            for (int dy = 1; dy <= Math.max(2, tile.stack().size() - 1); dy++) {
                var state = chunk.getBlockState(tile.floor().above(dy));
                if (!state.isAir() && !state.is(Blocks.SHORT_GRASS)) return;
            }
        }
        for (var tile : tiles) {
            var p = tile.floor();
            if (chunk.getBlockState(p.above()).is(Blocks.SHORT_GRASS))
                chunk.setBlockState(p.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_NONE);
            for (int dy = 0; dy < tile.stack().size(); dy++) {
                var state = tile.stack().get(dy);
                if (state.isAir()) continue;
                var pos = p.above(dy);
                chunk.setBlockState(pos, state, Block.UPDATE_NONE);
            }
        }
        // Bulk placement skips neighbor updates. Resolve the rack after its bundles are in place.
        for (var tile : tiles) {
            for (int dy = 1; dy < tile.stack().size(); dy++) {
                var state = tile.stack().get(dy);
                if (!(state.getBlock() instanceof FenceBlock fence)) continue;
                var pos = tile.floor().above(dy);
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    var neighbor = pos.relative(side);
                    if (!chunk.getPos().equals(ChunkPos.containing(neighbor))) {
                        if (chunk instanceof ProtoChunk) chunk.markPosForPostprocessing(pos);
                        continue;
                    }
                    var next = chunk.getBlockState(neighbor);
                    var face = side.getOpposite();
                    state = state.setValue(CrossCollisionBlock.PROPERTY_BY_DIRECTION.get(side),
                            fence.connectsTo(next, next.isFaceSturdy(chunk, neighbor, face), face));
                }
                chunk.setBlockState(pos, state, Block.UPDATE_NONE);
            }
        }
        GensokyoStructureChunkState.mark(chunk, MARKER);
        chunk.markUnsaved();
    }
}
