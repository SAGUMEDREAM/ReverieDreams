package cc.thonly.reverie_dreams.world.gensokyo.gen;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.state.properties.BellAttachType;

import java.util.List;

import static cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoOldHellTerrain.Span;

/** North bridge landing. All coordinates are relative to street grade, including the taproom floor. */
final class OldCapitalQuayside {
    private OldCapitalQuayside() {}

    static void column(List<Span> spans, int x, int z, int y) {
        if (x < 3704 || x > 3748 || z < 7759 || z > 7788) return;
        int dx = x - 3718, dz = z - 7771;
        int tx = x - 3734, tz = z - 7773;
        boolean hall = Math.abs(dx) <= 8 && Math.abs(dz) <= 6;
        boolean tower = Math.abs(tx) <= 4 && Math.abs(tz) <= 4;
        // The five-wide street bends south at the bridge. Grade the shoulder from
        // the nearest edge of either leg, including the otherwise steep inside bend.
        double laneDistance = Math.min(distance(x, z, 3716, 7780, 3742, 7784),
                distance(x, z, 3738, 7784, 3742, 7788));
        boolean lane = laneDistance == 0;
        double apron = Math.min(laneDistance, distance(x, z, 3710, 7765, 3739, 7780));
        if (apron > 0) {
            if (apron < 7 && (z < 7785 || x >= 3723) && GensokyoOldCapitalLandscape.riverMargin(x,z) > 0) {
                int top = y - (int) Math.ceil(apron);
                // Only fill air below grade, preserving existing rock and plantings.
                for (int i = spans.size() - 1; i >= 0; i--) {
                    Span span = spans.get(i);
                    if (span.bottom() > top || span.top() <= top) continue;
                    if (span.state().isAir()) {
                        spans.add(new Span(y - 24, top - 1, Blocks.STONE.defaultBlockState()));
                        spans.add(new Span(top - 1, top + 1, Blocks.TUFF.defaultBlockState()));
                    }
                    break;
                }
            }
            return;
        }

        // Key the whole platform into the rock below the landscaped river bank.
        spans.add(new Span(y - 24, y - 2, Blocks.STONE.defaultBlockState()));
        spans.add(new Span(y - 2, y, Blocks.TUFF_BRICKS.defaultBlockState()));
        spans.add(new Span(y + 1, y + 14, Blocks.AIR.defaultBlockState()));
        boolean curb = lane && (z == 7784 && x < 3738 || z == 7780 && Math.abs(dx) > 4 && Math.abs(tx) > 3);
        Block paving = curb ? (x % 6 == 0 ? Blocks.OCHRE_FROGLIGHT : Blocks.POLISHED_BASALT)
                : lane ? Blocks.STONE_BRICKS : Blocks.POLISHED_TUFF;
        put(spans, y, paving);
        if (x == 3728 && (z == 7767 || z == 7776)) {
            put(spans, y + 1, Blocks.CHISELED_TUFF_BRICKS);
            put(spans, y + 2, Blocks.LANTERN);
        }
        if (x == 3728 && z >= 7768 && z <= 7770) put(spans, y + 1, Blocks.DARK_OAK_SLAB);
        if (hall) taproom(spans, y, dx, dz);
        if (tower) bellTower(spans, y, tx, tz);
        if (z == 7784 && (x == 3717 || x == 3727 || x == 3736)) {
            put(spans, y + 1, Blocks.CHISELED_TUFF_BRICKS);
            put(spans, y + 2, Blocks.LANTERN);
        }
    }

    // Terrain can already be present from fillFromNoise, in which case apply()
    // skips the identical block state. The bell still needs its renderer and the
    // storage row needs its inventories when a protochunk becomes a level chunk.
    static void initializeFixtures(ChunkAccess chunk, int y) {
        var pos = chunk.getPos();
        if (pos.getMaxBlockX() < 3713 || pos.getMinBlockX() > 3734
                || pos.getMaxBlockZ() < 7767 || pos.getMinBlockZ() > 7773) return;
        fixture(chunk, new BlockPos(3734, y + 3, 7773), Blocks.BELL);
        for (int x = -5; x <= 5; x++) {
            fixture(chunk, new BlockPos(3718 + x, y + 1, 7767), Blocks.BARREL);
            if (Math.abs(x) >= 3) fixture(chunk, new BlockPos(3718 + x, y + 2, 7767), Blocks.BARREL);
        }
    }

    private static void fixture(ChunkAccess chunk, BlockPos pos, Block expected) {
        if (!chunk.getPos().equals(ChunkPos.containing(pos))) return;
        var state = chunk.getBlockState(pos);
        if (state.is(expected) && chunk.getBlockEntity(pos) == null && expected instanceof EntityBlock provider) {
            var entity = provider.newBlockEntity(pos, state);
            if (entity != null) chunk.setBlockEntity(entity);
        }
    }

    private static void taproom(List<Span> spans, int y, int x, int z) {
        int u = Math.abs(x), v = Math.abs(z);
        if (u <= 7 && v <= 5) {
            put(spans, y, Blocks.SPRUCE_PLANKS);
            boolean post = v == 5 && (u == 7 || u == 3) || u == 7 && z == 0;
            boolean wall = u == 7 || z == -5 || z == 5 && u > 3;
            if (post) {
                put(spans, y + 1, Blocks.CHISELED_TUFF_BRICKS);
                spans.add(new Span(y + 2, y + 6, Blocks.STRIPPED_MANGROVE_LOG.defaultBlockState()));
            } else if (wall) {
                put(spans, y + 1, Blocks.DARK_OAK_PLANKS);
                boolean window = u == 7 ? v == 2 || v == 3 : u == 1 || u == 5 || u == 6;
                spans.add(new Span(y + 2, y + 4, (window ? Blocks.ORANGE_STAINED_GLASS
                        : Blocks.WHITE_TERRACOTTA).defaultBlockState()));
                put(spans, y + 4, Blocks.WHITE_TERRACOTTA);
            }
            if (wall || v == 5 || u == 3) put(spans, y + 5, Blocks.DARK_OAK_PLANKS);
            if (u == 7 && v <= 4) {
                spans.add(new Span(y + 6, y + 10 - v, Blocks.WHITE_TERRACOTTA.defaultBlockState()));
                if (v == 0) spans.add(new Span(y + 6, y + 10, Blocks.DARK_OAK_LOG.defaultBlockState()));
            }
            if (z == -4 && u <= 5) {
                put(spans, y + 1, Blocks.BARREL);
                if (u >= 3) put(spans, y + 2, Blocks.BARREL);
            }
            if (z == -2 && u <= 4) put(spans, y + 1, Blocks.STRIPPED_DARK_OAK_LOG);
            if ((z == 1 || z == 3) && u >= 4 && u <= 5) put(spans, y + 1, Blocks.SPRUCE_SLAB);
            if (z == 2 && u >= 4 && u <= 5) put(spans, y + 1, Blocks.DARK_OAK_PLANKS);
            if (u == 3 && (z == -2 || z == 2)) hangingLamp(spans, y + 4);
            if (z == 5 && u <= 2) put(spans, y + 4, x == 0 ? Blocks.WHITE_WOOL : Blocks.RED_WOOL);
        }
        // Continuous stepped tile courses and a projecting capped ridge.
        int roof = y + 6 + Math.max(0, 4 - v);
        if (v < 4) put(spans, roof - 1, Blocks.DEEPSLATE_TILES);
        put(spans, roof, Blocks.DEEPSLATE_TILES);
        if (v == 0 || u == 8 && v >= 5) put(spans, roof + 1, Blocks.DEEPSLATE_TILE_SLAB);
        if (v == 6 && u == 5) hangingLamp(spans, roof - 1);
    }

    private static void bellTower(List<Span> spans, int y, int x, int z) {
        int u = Math.abs(x), v = Math.abs(z), edge = Math.max(u, v);
        if (u == 2 && v == 2) {
            put(spans, y + 1, Blocks.CHISELED_TUFF_BRICKS);
            spans.add(new Span(y + 2, y + 7, Blocks.STRIPPED_MANGROVE_LOG.defaultBlockState()));
        }
        if (edge <= 3 && (u == 2 || v == 2 || x == 0)) put(spans, y + 6, Blocks.DARK_OAK_PLANKS);
        if (z == 0 && u <= 2) put(spans, y + 4, Blocks.DARK_OAK_PLANKS);
        if (v == 1 && u == 2) put(spans, y + 4, Blocks.DARK_OAK_PLANKS);
        if (edge == 0) {
            spans.add(new Span(y + 3, y + 4, Blocks.BELL.defaultBlockState()
                    .setValue(BellBlock.ATTACHMENT, BellAttachType.CEILING)));
        }
        if (u == 2 && v == 3) hangingLamp(spans, y + 5);
        int roof = y + 7 + Math.max(0, 3 - edge);
        spans.add(new Span(roof - (edge < 3 ? 1 : 0), roof + 1, Blocks.DEEPSLATE_TILES.defaultBlockState()));
        if (u == 4 && v == 4) put(spans, roof + 1, Blocks.DEEPSLATE_TILE_SLAB);
        if (edge == 0) {
            put(spans, roof + 1, Blocks.CHISELED_POLISHED_BLACKSTONE);
            put(spans, roof + 2, Blocks.LANTERN);
        }
    }

    private static void put(List<Span> spans, int y, Block block) {
        spans.add(new Span(y, y + 1, block.defaultBlockState()));
    }

    private static double distance(int x, int z, int west, int north, int east, int south) {
        return Math.hypot(x - Math.clamp(x, west, east), z - Math.clamp(z, north, south));
    }

    private static void hangingLamp(List<Span> spans, int y) {
        spans.add(new Span(y, y + 1, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true)));
    }
}
