package cc.thonly.reverie_dreams.world.gensokyo.gen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkAccess;

import java.util.List;

/** The east drift and west assay loop. All elevations are solid floor blocks, not feet. */
public final class RainbowMine {
    private RainbowMine() {}

    record Room(int x, int z, int floor, int rx, int rz, int high) {}
    static final Room MOUTH = new Room(4368, 6048, 825, 0, 2, 5);
    static final Room BEND = new Room(4352, 6048, 817, 2, 2, 5);
    static final Room FORK = new Room(4352, 6020, 809, 7, 7, 7);
    static final Room SAMPLES = new Room(4324, 6020, 805, 9, 7, 7);
    static final Room STOPE = new Room(4324, 5988, 801, 14, 12, 12);
    static final Room FAN = new Room(4352, 5988, 805, 6, 6, 6);
    static final Room WEST = new Room(4296, 6020, 807, 1, 1, 4);
    static final Room ASSAY = new Room(4296, 6004, 807, 5, 4, 6);
    static final Room NORTH = new Room(4296, 5988, 807, 1, 1, 4);
    static final List<Room> ROOMS = List.of(MOUTH, BEND, FORK, SAMPLES, STOPE, FAN, WEST, ASSAY, NORTH);

    record Drift(Room from, Room to, int radius) {
        boolean alongX() { return from.z == to.z; }
        int length() { return Math.abs(from.x - to.x) + Math.abs(from.z - to.z); }
        int start() { return alongX() ? from.rx : from.rz; }
        int end() { return length() - (alongX() ? to.rx : to.rz); }
        int floor(int i) {
            int run = end() - start();
            int step = Math.clamp(i - start(), 0, run);
            // A body stepping up is still partly under the iron lintel. Keep a full
            // landing on each side of the east door, with two steps at either end.
            if (from == STOPE && to == FAN) {
                return from.floor + Math.min(step, 2) + Math.max(0, step - (run - 2));
            }
            return from.floor + (int) Math.rint((double) (to.floor - from.floor) * step / run);
        }
        int x(int i, int w) { return from.x + (alongX() ? Integer.signum(to.x - from.x) * i : w); }
        int z(int i, int w) { return from.z + (alongX() ? w : Integer.signum(to.z - from.z) * i); }
        Direction uphill() {
            if (alongX()) return (to.floor > from.floor) == (to.x > from.x) ? Direction.EAST : Direction.WEST;
            return (to.floor > from.floor) == (to.z > from.z) ? Direction.SOUTH : Direction.NORTH;
        }
    }

    static final List<Drift> DRIFTS = List.of(new Drift(MOUTH, BEND, 2), new Drift(BEND, FORK, 2),
            new Drift(FORK, SAMPLES, 2), new Drift(SAMPLES, STOPE, 2), new Drift(STOPE, FAN, 2),
            new Drift(FAN, FORK, 2), new Drift(SAMPLES, WEST, 1), new Drift(WEST, ASSAY, 1),
            new Drift(ASSAY, NORTH, 1), new Drift(NORTH, STOPE, 1));

    private static final class Layout {
        static final CavePlan PLAN = build();
    }

    public static boolean reserves(WorldGenLevel level, BlockPos pos) {
        return pos.getX() >= 4357 && pos.getX() <= 4380 && pos.getZ() >= 6041 && pos.getZ() <= 6055
                && pos.getY() >= 820 && pos.getY() <= 837 && level instanceof WorldGenRegion region
                && region.getLevel().getChunkSource().getGenerator() instanceof GensokyoChunkGenerator generator
                && GensokyoChunkGenerator.DEFAULT_MAP.equals(generator.mapId());
    }

    static void generate(WorldGenLevel level, ChunkAccess chunk) {
        var cp = chunk.getPos();
        if (cp.x() < 268 || cp.x() > 273 || cp.z() < 373 || cp.z() > 378) return;
        Layout.PLAN.place(chunk, entity -> {
            if (entity instanceof SignBlockEntity sign) {
                var prop = new GensokyoVillageDecorations.Prop(sign.getBlockPos(), sign.getBlockState(),
                        MineFittings.signText(sign.getBlockPos()));
                GensokyoVillageDecorations.inscribe(sign, prop, level.registryAccess());
            }
        });
    }

    static CavePlan build() {
        CavePlan p = new CavePlan();
        for (Room r : ROOMS) excavate(p, r);
        for (Drift d : DRIFTS) drift(p, d);
        MineFittings.build(p);
        return p;
    }

    private static Block stratum(int x, int y, int z) {
        int band = Math.floorMod(y + Math.floorDiv(x - z, 5) + Math.floorDiv(z, 7), 15);
        return band < 3 ? Blocks.TUFF : band < 5 ? Blocks.ANDESITE : band == 8 ? Blocks.CALCITE : Blocks.STONE;
    }

    private static void excavate(CavePlan p, Room r) {
        for (int dx = -r.rx; dx <= r.rx; dx++) for (int dz = -r.rz; dz <= r.rz; dz++) {
            int x = r.x + dx, z = r.z + dz;
            int a = r.rx - Math.abs(dx), b = r.rz - Math.abs(dz);
            int rim = Math.min(a, b);
            int edge = r == STOPE ? 5 : 2;
            int shoulder = r.rx < 3 ? 0 : Math.max(0, edge - rim);
            int head = r.high - shoulder;
            boolean corner = r.rx > 3 && a + b < edge + Math.floorMod((x / 2) + z / 3, 2);
            boolean strip = Math.abs(dx) <= 1 || Math.abs(dz) <= 1;
            Block deck = strip ? Blocks.POLISHED_ANDESITE : rim == 0 ? Blocks.TUFF_BRICKS : Blocks.ANDESITE;
            if (r == STOPE && !strip) deck = rim < 3 ? Blocks.TUFF : Blocks.STONE;
            p.put(x, r.floor, z, deck);
            for (int j = 1; j <= r.high + 1; j++) {
                boolean rock = j > head || corner && !strip && (a + b < edge - 1 || j < 3 || j >= head - 1);
                p.put(x, r.floor + j, z, rock ? stratum(x, r.floor + j, z) : Blocks.AIR);
            }
        }
    }

    private static void drift(CavePlan p, Drift d) {
        boolean slim = d.radius == 1;
        int height = slim ? 4 : 5;
        for (int i = d.start(); i <= d.end(); i++) {
            int y = d.floor(i);
            boolean stair = d.floor(i - 1) > y || d.floor(i + 1) > y;
            boolean frame = (i - d.start()) % (slim ? 6 : 7) == 3;
            for (int w = -d.radius; w <= d.radius; w++) {
                int x = d.x(i, w), z = d.z(i, w);
                // A steep final step can occupy the lower room's threshold. Preserve its vault.
                if (i == d.start() || i == d.end()) {
                    if (stair) p.put(x, y + 1, z, facing(Blocks.POLISHED_ANDESITE_STAIRS, d.uphill()));
                    continue;
                }
                boolean verge = !slim && Math.abs(w) == d.radius;
                p.put(x, y, z, verge ? Blocks.TUFF_BRICKS : w == 0 ? Blocks.POLISHED_ANDESITE : Blocks.ANDESITE);
                p.box(x, y + 1, z, x, y + height, z, Blocks.AIR);
                p.put(x, y + height + 1, z, stratum(x, y + height, z));
                if (stair) p.put(x, y + 1, z, facing(Blocks.POLISHED_ANDESITE_STAIRS, d.uphill()));
                if (frame) {
                    if (verge) {
                        p.put(x, y + 1, z, Blocks.POLISHED_TUFF);
                        p.box(x, y + 2, z, x, y + height - 1, z, Blocks.STRIPPED_SPRUCE_LOG);
                    }
                    p.put(x, y + height, z, beam(!d.alongX()));
                    if (w == 0) {
                        if (slim) p.put(x, y + height, z, Blocks.SEA_LANTERN);
                        else p.put(x, y + height - 1, z, lamp(false));
                    }
                } else if (verge) {
                    p.put(x, y + height, z, stratum(x, y + height, z));
                }
            }
        }
    }

    static BlockState facing(Block b, Direction face) {
        return b.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, face);
    }

    static BlockState beam(boolean x) {
        return Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState()
                .setValue(BlockStateProperties.AXIS, x ? Direction.Axis.X : Direction.Axis.Z);
    }

    static BlockState lamp(boolean cool) {
        return (cool ? Blocks.SOUL_LANTERN : Blocks.LANTERN).defaultBlockState()
                .setValue(BlockStateProperties.HANGING, true);
    }
}
