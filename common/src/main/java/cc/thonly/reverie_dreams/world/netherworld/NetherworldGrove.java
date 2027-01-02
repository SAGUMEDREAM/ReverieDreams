package cc.thonly.reverie_dreams.world.netherworld;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BambooLeaves;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

import static cc.thonly.reverie_dreams.world.netherworld.NetherworldTerrain.CORE_RADIUS;
import static cc.thonly.reverie_dreams.world.netherworld.NetherworldTerrain.Column;
import static cc.thonly.reverie_dreams.world.netherworld.NetherworldTerrain.GARDEN_SEED;
import static cc.thonly.reverie_dreams.world.netherworld.NetherworldTerrain.Region;
import static cc.thonly.reverie_dreams.world.netherworld.NetherworldTerrain.SEA;
import static cc.thonly.reverie_dreams.world.netherworld.NetherworldTerrain.distance;
import static cc.thonly.reverie_dreams.world.netherworld.NetherworldTerrain.hash;
import static cc.thonly.reverie_dreams.world.netherworld.NetherworldTerrain.sample;

/** A plant belongs to its world-space cell. Neighbours evaluate the same root and clip its crown locally. */
final class NetherworldGrove {
    private static final int STEP = 10;
    private static final int SPREAD = 8;
    private static final Rotation[] TURNS = Rotation.values();
    private static final Direction[] FACES = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
    private record Specimen(String name, Rotation turn) {}
    private record Part(BlockPos offset, BlockState state) {}
    private final ConcurrentHashMap<Specimen, List<Part>> models = new ConcurrentHashMap<>();

    void decorate(ServerLevel level, long seed, ChunkAccess chunk) {
        var cp = chunk.getPos();
        // Always traverse the candidate cells in the same order, even on negative chunk boundaries.
        for (int u = Math.floorDiv(cp.getMinBlockX() - SPREAD, STEP);
             u <= Math.floorDiv(cp.getMaxBlockX() + SPREAD, STEP); u++) {
            for (int v = Math.floorDiv(cp.getMinBlockZ() - SPREAD, STEP);
                 v <= Math.floorDiv(cp.getMaxBlockZ() + SPREAD, STEP); v++) {
                plant(level, chunk, seed, u, v);
            }
        }
        var cursor = new BlockPos.MutableBlockPos();
        for (int x = cp.getMinBlockX(); x <= cp.getMaxBlockX(); x++) {
            for (int z = cp.getMinBlockZ(); z <= cp.getMaxBlockZ(); z++) {
                // The fixed garden already has its own ground cover. Keep wild plants on the outer slopes.
                long bits = hash(seed, x, z);
                if ((bits & 3) != 0 || distance(x, z) <= CORE_RADIUS) continue;
                Column col = sample(seed, x, z);
                carpet(chunk, cursor, x, z, col, bits >>> 2);
            }
        }
    }

    private static boolean reserved(int x, int z, int spread) {
        return Math.abs(x) <= 94 + spread && z >= -164 - spread && z <= 144 + spread
                || Math.abs(x) <= 16 + spread && z >= 144 - spread && z <= 282 + spread;
    }

    private void plant(ServerLevel level, ChunkAccess chunk, long seed, int u, int v) {
        double r = distance(u * STEP + 5, v * STEP + 5);
        // Include the whole jittered crown in the seed-independent zone.
        long world = r <= CORE_RADIUS + 12 + 5 ? GARDEN_SEED : seed;
        long bits = hash(world + 304, u, v);
        int x = u * STEP + 2 + (int) ((bits >>> 2) % 6);
        int z = v * STEP + 2 + (int) ((bits >>> 9) % 6);
        if (reserved(x, z, SPREAD)) return;
        Column c = sample(seed, x, z);
        if (c.wet() || c.floor() <= SEA + 1 && r > CORE_RADIUS) return;
        int pick = (int) (bits >>> 16) & 255;
        String name = switch (c.region()) {
            case CHERRY -> pick < 21 ? null : pick < 98 ? "sakura_arch" : pick < 178 ? "sakura_fan" : "sakura_low";
            case MIST -> pick < 102 && c.floor() < 182 ? "pine" : null;
            case MEADOW -> pick < 13 ? "sakura_low" : null;
            case MAPLE -> pick < 30 ? null : pick < 137 ? "iroha" : "itaya";
            case BUTTERFLY -> pick < 77 ? "weeping" : pick < 116 ? "sakura_arch" : null;
            case GRAVES -> pick < 38 ? "pine" : pick < 88 ? "memorial" : null;
            case BAMBOO -> pick < 14 ? "iroha" : null;
            case LAKE -> null;
        };
        if (name == null) return;
        if (name.equals("memorial")) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (sample(seed, x + dx, z + dz).floor() != c.floor()) return;
                }
            }
        }
        var model = new Specimen(name, TURNS[(int) bits & 3]);
        var pos = new BlockPos.MutableBlockPos();
        var cp = chunk.getPos();
        for (Part part : models.computeIfAbsent(model, key -> load(level, key))) {
            int px = x + part.offset.getX();
            int pz = z + part.offset.getZ();
            if (px >> 4 != cp.x() || pz >> 4 != cp.z()) continue;
            pos.set(px, c.floor() + 1 + part.offset.getY(), pz);
            var state = chunk.getBlockState(pos);
            if (state.isAir() || state.is(BlockTags.LEAVES)) {
                chunk.setBlockState(pos, part.state, Block.UPDATE_NONE);
            }
        }
    }

    private static List<Part> load(ServerLevel level, Specimen key) {
        return NetherworldGardens.blocks(level, "grove/" + key.name).stream().map(info -> {
            var delta = info.pos().offset(-SPREAD, 0, -SPREAD);
            if (Math.abs(delta.getX()) > SPREAD || Math.abs(delta.getZ()) > SPREAD || info.state().hasBlockEntity()) {
                throw new IllegalStateException("Invalid grove part in " + key + " at " + delta);
            }
            return new Part(StructureTemplate.transform(delta, Mirror.NONE, key.turn, BlockPos.ZERO),
                    info.state().rotate(key.turn));
        }).toList();
    }

    private static void carpet(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int x, int z, Column col, long bits) {
        int y = col.surface() + 1;
        if (!chunk.getBlockState(pos.set(x, y, z)).isAir()) return;
        int variant = (int) bits & 15;
        if (col.wet()) {
            if (variant == 0 && col.surface() - col.floor() <= 3) {
                chunk.setBlockState(pos, Blocks.LILY_PAD.defaultBlockState(), Block.UPDATE_NONE);
            }
            return;
        }
        var soil = chunk.getBlockState(pos.set(x, y - 1, z));
        // In 26.1 grass blocks, podzol and moss are vegetation substrates outside the dirt tag.
        // Keep the bare sand/gravel shoreline, even where bamboo would survive on it.
        if (!soil.is(BlockTags.SUPPORTS_VEGETATION)) return;
        if (col.region() == Region.BAMBOO && variant < 8) {
            if (!soil.is(BlockTags.SUPPORTS_BAMBOO)) return;
            int height = 6 + (int) (bits >>> 9 & 7);
            for (int i = 1; i < height; ++i) if (!chunk.getBlockState(pos.set(x, y + i, z)).isAir()) return;
            for (int i = 0; i < height; ++i) {
                var leaves = i >= height - 2 ? BambooLeaves.LARGE : i == height - 3 ? BambooLeaves.SMALL : BambooLeaves.NONE;
                chunk.setBlockState(pos.set(x, y + i, z), Blocks.BAMBOO.defaultBlockState()
                        .setValue(BambooStalkBlock.AGE, 1).setValue(BambooStalkBlock.LEAVES, leaves)
                        .setValue(BambooStalkBlock.STAGE, i == height - 1 ? 1 : 0), Block.UPDATE_NONE);
            }
            return;
        }
        Block block = switch (col.region()) {
            case CHERRY -> variant < 5 ? Blocks.PINK_PETALS : variant < 8 ? Blocks.SHORT_GRASS : null;
            case MIST -> variant < 7 ? Blocks.FERN : null;
            case MEADOW -> variant < 4 ? Blocks.WILDFLOWERS : variant == 5 ? Blocks.AZURE_BLUET : Blocks.SHORT_GRASS;
            case BUTTERFLY -> variant < 3 ? Blocks.FIREFLY_BUSH : variant < 7 ? Blocks.CORNFLOWER
                    : variant < 10 ? Blocks.ALLIUM : Blocks.SHORT_GRASS;
            case GRAVES -> variant < 2 ? Blocks.CLOSED_EYEBLOSSOM : variant < 5 ? Blocks.SHORT_GRASS : null;
            case BAMBOO, MAPLE -> variant < 6 ? Blocks.FERN : variant < 11 ? Blocks.LEAF_LITTER : null;
            case LAKE -> null;
        };
        if (block == null) return;
        BlockState state = block.defaultBlockState();
        if (state.hasProperty(BlockStateProperties.FLOWER_AMOUNT)) {
            state = state.setValue(BlockStateProperties.FLOWER_AMOUNT, 1 + (int) ((bits >>> 4) & 3))
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, FACES[(int) (bits >>> 6) & 3]);
        }
        chunk.setBlockState(pos.set(x, y, z), state, Block.UPDATE_NONE);
    }
}
