package cc.thonly.reverie_dreams.world.heaven;

import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDWoodBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkAccess;

/** Both sites sit flush with the meadow. Only the decorating chunk receives writes. */
final class HeavenSites {
    private HeavenSites() {}

    static void place(ChunkAccess chunk) {
        var cp = chunk.getPos();
        if (cp.getMinBlockX() <= 45 && cp.getMaxBlockX() >= 35 && cp.getMinBlockZ() <= 141 && cp.getMaxBlockZ() >= 131)
            new Plot(chunk, 40, 136).pavilion();
        if (cp.getMinBlockX() <= -36 && cp.getMaxBlockX() >= -44 && cp.getMinBlockZ() <= 116 && cp.getMaxBlockZ() >= 108)
            new Plot(chunk, -40, 112).court();
    }

    private record Plot(ChunkAccess chunk, int cx, int cz) {
        void put(int x, int rise, int z, Block block) {
            put(x, rise, z, block.defaultBlockState());
        }

        void put(int x, int rise, int z, BlockState state) {
            var p = new BlockPos(cx + x, HeavenTerrain.MEADOW + rise, cz + z);
            if ((p.getX() >> 4) != chunk.getPos().x() || (p.getZ() >> 4) != chunk.getPos().z()) return;
            chunk.setBlockState(p, state, Block.UPDATE_NONE);
            if (state.getBlock() instanceof EntityBlock block) {
                var entity = block.newBlockEntity(p, state);
                if (entity != null) chunk.setBlockEntity(entity);
            }
        }

        void pavilion() {
            var decking = RDWoodBlocks.PEACH_BUNDLE.planks().defaultBlockState();
            for (int x = -5; x <= 5; x++) {
                for (int z = -5; z <= 5; z++) {
                    int ax = Math.abs(x), az = Math.abs(z);
                    int ring = Math.max(ax, az);
                    if (ring == 4 && ax + az < 8) put(x, 0, z, Blocks.POLISHED_ANDESITE);
                    if (ring <= 3) {
                        put(x, 0, z, ring < 3 ? decking : beam(ax, az));
                        put(x, 5, z, ring < 3 ? decking : beam(ax, az));
                    }
                    if (ring == 3) put(x, 4, z, beam(ax, az));
                    if (ax == 3 && az == 3) {
                        put(x, 1, z, Blocks.CHISELED_STONE_BRICKS);
                        for (int y = 2; y <= 4; y++) put(x, y, z, Blocks.STRIPPED_MANGROVE_LOG);
                        put(x, 5, z, Blocks.DARK_OAK_WOOD);
                    }
                    if (ax == 2 && az == 2) put(x, 4, z, Blocks.LANTERN.defaultBlockState()
                            .setValue(LanternBlock.HANGING, true));
                    if (ring == 3 && Math.min(ax, az) == 2) {
                        Direction facing = ax == 3 ? (z < 0 ? Direction.NORTH : Direction.SOUTH)
                                : x < 0 ? Direction.WEST : Direction.EAST;
                        put(x, 3, z, Blocks.DARK_OAK_STAIRS.defaultBlockState()
                                .setValue(StairBlock.HALF, Half.TOP).setValue(StairBlock.FACING, facing));
                    }
                    roof(x, z, ax, az, ring);
                }
            }
        }

        BlockState beam(int ax, int az) {
            return Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState()
                    .setValue(RotatedPillarBlock.AXIS, ax > az ? Direction.Axis.Z : Direction.Axis.X);
        }

        void roof(int x, int z, int ax, int az, int ring) {
            // Wide, low eaves with a raised tile at each hip. The dark ridge runs into the finial.
            if (ring == 5) {
                put(x, 5, z, Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState()
                        .setValue(SlabBlock.TYPE, SlabType.TOP));
                if (ax == az) put(x, 6, z, Blocks.DARK_PRISMARINE_SLAB);
                return;
            }
            if (ring == 4) put(x, 5, z, Blocks.DARK_PRISMARINE);
            if (ring == 4 && Math.min(ax, az) >= 3) put(x, 6, z, Blocks.DARK_PRISMARINE_SLAB);
            if (ring <= 3) {
                Direction inward = ax > az ? (x < 0 ? Direction.EAST : Direction.WEST)
                        : z < 0 ? Direction.SOUTH : Direction.NORTH;
                if (ring < 3) put(x, 6, z, Blocks.DEEPSLATE_TILES);
                if (ring == 0) {
                    put(0, 7, 0, Blocks.DARK_PRISMARINE);
                    put(0, 8, 0, Blocks.CHISELED_STONE_BRICKS);
                    put(0, 9, 0, Blocks.POLISHED_BLACKSTONE_BRICK_SLAB);
                } else if (ring == 3 || ring == 1) {
                    put(x, ring == 3 ? 6 : 7, z, ax == az ? Blocks.DARK_PRISMARINE.defaultBlockState()
                            : Blocks.DEEPSLATE_TILE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, inward));
                } else if (ax == az) {
                    put(x, 7, z, Blocks.DARK_PRISMARINE_SLAB);
                }
            }
        }

        void court() {
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    int d = Math.abs(x) + Math.abs(z);
                    if (d < 4) put(x, 0, z, d < 2 ? Blocks.SMOOTH_STONE : Blocks.POLISHED_ANDESITE);
                }
            }
            for (int side : new int[]{-1, 1}) {
                put(side * 2, 1, 0, RDWoodBlocks.PEACH_BUNDLE.slab().defaultBlockState());
                put(side * 3, 1, -side * 3, Blocks.CHISELED_STONE_BRICKS);
                put(side * 3, 2, -side * 3, Blocks.LANTERN);
                put(side * 3, 1, side * 2, Blocks.FLOWERING_AZALEA);
                put(side * 2, 1, side * 3, Blocks.AZALEA);
            }
            put(0, 1, 0, Blocks.STRIPPED_DARK_OAK_LOG);
            put(0, 2, 0, RDBlocks.GO_BOARD.defaultBlockState());
        }
    }
}
