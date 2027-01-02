package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.gensokyo.tenjo.TenjoHouse;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/** Three old houses on the grass shelf above Secret Heaven Cliff. No edits to the mine or summit. */
public final class TenjoPlateau {
    private TenjoPlateau() {}

    private static final class Layout {
        static final CavePlan HALLS = build();

        private static CavePlan build() {
            CavePlan halls = new CavePlan();
            for (TenjoHouse house : TenjoHouse.values()) {
                Plan plan = new Plan(halls, house);
                plan.box(-14, 1, -10, 14, 17, 10, Blocks.AIR);
                plan.box(-2, 1, 11, 2, 5, 14, Blocks.AIR);
                TenjoHalls.build(plan, house);
            }
            return halls;
        }
    }

    /** Reject whole natural trees near eaves, including trees rooted in the next chunk. */
    public static boolean reserves(WorldGenLevel level, BlockPos pos) {
        if (pos.getX() < 4063 || pos.getX() > 4205 || pos.getZ() < 6115 || pos.getZ() > 6199
                || pos.getY() < 811 || pos.getY() > 836 || !(level instanceof WorldGenRegion region)) return false;
        if (!(region.getLevel().getChunkSource().getGenerator() instanceof GensokyoChunkGenerator generator)
                || !GensokyoChunkGenerator.DEFAULT_MAP.equals(generator.mapId())) return false;
        return nearHouse(pos.getX(), pos.getZ());
    }

    private static boolean nearHouse(int x, int z) {
        for (TenjoHouse house : TenjoHouse.values()) {
            BlockPos center = house.pos(0, 0, 0);
            if (Math.abs(x - center.getX()) <= 17 && z >= center.getZ() - 13 && z <= center.getZ() + 17) return true;
        }
        return false;
    }

    static void generate(WorldGenLevel level, GensokyoMapData map, ChunkAccess chunk) {
        int startX = chunk.getPos().getMinBlockX(), startZ = chunk.getPos().getMinBlockZ();
        if (startX + 15 < 4010 || startX > 4260 || startZ + 15 < 6078 || startZ > 6370) return;
        for (int z = Math.max(6078, startZ); z <= Math.min(startZ + 15, 6370); z++) {
            for (int x = Math.max(4010, startX); x <= Math.min(startX + 15, 4260); x++) {
                if (!nearHouse(x, z)) meadow(chunk, x, map.heightAt(x, z), z);
            }
        }
        Layout.HALLS.place(chunk, entity -> TenjoHalls.stock(entity, level.registryAccess()));
    }

    /** A house-local view over the same chunk writer as the other mountain landmarks. */
    record Plan(CavePlan blocks, TenjoHouse house) {
        void put(int x, int y, int z, BlockState state) {
            BlockPos p = house.pos(x, y, z);
            blocks.put(p.getX(), p.getY(), p.getZ(), state);
        }

        void put(int x, int y, int z, Block block) {
            put(x, y, z, block.defaultBlockState());
        }

        void box(int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
            box(x0, y0, z0, x1, y1, z1, block.defaultBlockState());
        }

        void box(int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
            BlockPos p = house.pos(x0, y0, z0);
            BlockPos q = house.pos(x1, y1, z1);
            blocks.box(p.getX(), p.getY(), p.getZ(), q.getX(), q.getY(), q.getZ(), state);
        }

        BlockState at(int x, int y, int z) {
            BlockPos p = house.pos(x, y, z);
            return blocks.at(p.getX(), p.getY(), p.getZ());
        }
    }

    // Low glacial rubble only at the edges. Keep the open centre and approach free of raised blocks.
    private record Outcrop(int x, int z, int width, int depth, double lean, boolean snow) {
        double distance(int px, int pz) {
            double dz = pz - z;
            double dx = (px - x - lean * dz) / width;
            return dx * dx + dz * dz / (depth * depth);
        }
    }

    private static final Outcrop[] ROCKS = {
            new Outcrop(4048, 6106, 13, 6, -.7, true),
            new Outcrop(4064, 6098, 8, 4, -.6, true),
            new Outcrop(4115, 6097, 12, 5, .9, true),
            new Outcrop(4129, 6103, 7, 3, .6, false),
            new Outcrop(4162, 6093, 8, 4, -.5, true),
            new Outcrop(4223, 6110, 6, 10, -.65, false),
            new Outcrop(4220, 6167, 7, 12, .5, false),
            new Outcrop(4036, 6185, 7, 9, -.2, false),
            new Outcrop(4205, 6248, 6, 8, .45, false)
    };

    private static void meadow(ChunkAccess chunk, int x, int y, int z) {
        BlockPos ground = new BlockPos(x, y, z);
        if (!chunk.getBlockState(ground).is(Blocks.GRASS_BLOCK)) return;
        BlockPos above = ground.above();
        BlockState cover = chunk.getBlockState(above);
        if (!cover.isAir() && !cover.is(Blocks.SHORT_GRASS)) return;
        int speck = Math.floorMod(ground.hashCode() * 0x9e3779b9 ^ x * 734287 ^ z * 912931, 100);
        for (Outcrop rock : ROCKS) {
            double d = rock.distance(x, z);
            if (d > .72 + speck / 130.0) continue;
            Block slab = speck < 20 ? Blocks.MOSSY_COBBLESTONE : speck < 63 ? Blocks.ANDESITE : Blocks.STONE;
            chunk.setBlockState(ground, slab.defaultBlockState(), Block.UPDATE_NONE);
            if (d < .36 && rock.snow && z < rock.z + 1) {
                chunk.setBlockState(above, Blocks.SNOW.defaultBlockState(), Block.UPDATE_NONE);
            } else if (d < .12 || d < .42 && speck < 32) {
                chunk.setBlockState(above, slab.defaultBlockState(), Block.UPDATE_NONE);
            } else if (!cover.isAir()) {
                chunk.setBlockState(above, Blocks.AIR.defaultBlockState(), Block.UPDATE_NONE);
            }
            return;
        }
        if (speck >= 19) return;
        // Small drifts of a single flower species, fading out towards the fringe.
        int cellX = x / 19, cellZ = z / 19;
        int seed = cellX * 734287 ^ cellZ * 912931;
        int dx = x % 19 - 5 - Math.floorMod(seed, 9);
        int dz = z % 19 - 5 - Math.floorMod(seed >> 8, 9);
        if (dx * dx + 2 * dz * dz > 23 || Math.floorMod(seed, 5) > 2) return;
        Block flower = switch (Math.floorMod(seed >> 12, 4)) {
            case 0 -> Blocks.ALLIUM;
            case 1 -> Blocks.CORNFLOWER;
            case 2 -> Blocks.DANDELION;
            default -> Blocks.OXEYE_DAISY;
        };
        chunk.setBlockState(above, flower.defaultBlockState(), Block.UPDATE_NONE);
    }
}
