package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.world.gensokyo.gen.ReactorAxis;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;

import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** All geometry is drawn in the original palace frame, with the checkerboard at Y=0. */
final class ChireidenHallTemplate {
    private static final BlockPos WELL = ReactorAxis.SKYLIGHT_FLOOR;
    private static final int DOOR_X = 110, FRONT = 40, LANDING = 56;
    // Lower, north-west corner of the separately placed basement selection, in palace coordinates.
    private static final BlockPos BASEMENT = new BlockPos(93, -17, FRONT + 1);
    private final Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();

    private void set(int x, int y, int z, Block block) {
        blocks.put(new BlockPos(x, y, z), block.defaultBlockState());
    }

    private void step(int x, int y, int z, Block block, Direction uphill) {
        blocks.put(new BlockPos(x, y, z), block.defaultBlockState().setValue(StairBlock.FACING, uphill));
    }

    private void lightWell() {
        for (int dx = -8; dx <= 8; dx++) for (int dz = -8; dz <= 8; dz++) {
            int x = WELL.getX() + dx, z = WELL.getZ() + dz;
            int radius = Math.max(Math.abs(dx), Math.abs(dz)), diamond = Math.abs(dx) + Math.abs(dz);
            Block floor = (x + z) % 2 == 1 ? Blocks.POLISHED_DIORITE : Blocks.POLISHED_BLACKSTONE;
            if (radius == 1 || diamond == 0) floor = diamond == 0 ? Blocks.GLASS : Blocks.YELLOW_STAINED_GLASS;
            else if (radius == 2 && diamond <= 3) floor = Blocks.WAXED_CUT_COPPER;
            else if (radius == 2 || radius == 3 && diamond <= 4) floor = Blocks.POLISHED_BLACKSTONE_BRICKS;
            set(x, 0, z, floor);
            if (radius == 2 && diamond <= 3) set(x, 1, z, Blocks.WAXED_CUT_COPPER_SLAB);
            if (radius == 2 && diamond == 4) {
                var lens = Blocks.WAXED_COPPER_BULB.defaultBlockState()
                        .setValue(BlockStateProperties.LIT, true);
                blocks.put(new BlockPos(x, 0, z), lens);
            }
        }
    }

    private void vestibule() {
        // A pitched copper canopy runs the length of the stair, with a stone archivolt at each end.
        for (int z = FRONT; z <= FRONT + 7; z++) {
            boolean gable = z == FRONT || z == FRONT + 7;
            boolean rib = gable || z == FRONT + 4;
            for (int side : new int[]{-1, 1}) {
                int x = DOOR_X + side * 2;
                Direction inward = side < 0 ? Direction.EAST : Direction.WEST;
                set(x, 1, z, Blocks.POLISHED_BLACKSTONE_BRICKS);
                set(x, 2, z, rib ? Blocks.QUARTZ_PILLAR : Blocks.WAXED_COPPER_GRATE);
                set(x, 3, z, rib ? Blocks.POLISHED_DIORITE : Blocks.WAXED_COPPER_GRATE);
                set(x, 4, z, Blocks.CHISELED_QUARTZ_BLOCK);
                step(x + side, 4, z, Blocks.WAXED_EXPOSED_CUT_COPPER_STAIRS, inward);
                step(x, 5, z, Blocks.WAXED_CUT_COPPER_STAIRS, inward);
                step(x - side, 6, z, Blocks.WAXED_CUT_COPPER_STAIRS, inward);
                if (gable) {
                    set(x - side, 5, z, Blocks.SMOOTH_QUARTZ);
                    blocks.put(new BlockPos(x - side, 4, z), Blocks.QUARTZ_STAIRS.defaultBlockState()
                            .setValue(StairBlock.HALF, Half.TOP)
                            .setValue(StairBlock.FACING, inward.getOpposite()));
                }
                if (z == FRONT) {
                    set(x + side, 1, z, Blocks.CHISELED_POLISHED_BLACKSTONE);
                    blocks.put(new BlockPos(x + side, 3, z), Blocks.LANTERN.defaultBlockState()
                            .setValue(BlockStateProperties.HANGING, true));
                }
            }
            set(DOOR_X, 6, z, gable ? Blocks.CHISELED_QUARTZ_BLOCK : Blocks.WAXED_CUT_COPPER);
            set(DOOR_X, 7, z, Blocks.WAXED_CUT_COPPER_SLAB);
            if (gable) set(DOOR_X, 5, z, Blocks.WAXED_COPPER_GRATE);
            if (z == FRONT + 7) {
                for (int dx = -1; dx <= 1; dx++) {
                    set(DOOR_X + dx, 1, z, Blocks.POLISHED_BLACKSTONE_BRICKS);
                    for (int y = 2; y <= 3; y++) set(DOOR_X + dx, y, z, Blocks.WAXED_COPPER_GRATE);
                }
                set(DOOR_X, 4, z, Blocks.WAXED_COPPER_GRATE);
            }
        }
        // An amber light inside the hood picks out the first treads when seen from the hall.
        blocks.put(new BlockPos(DOOR_X, 5, FRONT + 2), Blocks.LANTERN.defaultBlockState()
                .setValue(BlockStateProperties.HANGING, true));
    }

    private void stairs() {
        for (int z = FRONT + 1; z <= LANDING; z++) {
            int floor = FRONT + 1 - z;
            for (int dx = -2; dx <= 2; dx++) {
                int x = DOOR_X + dx;
                set(x, floor - 1, z, Blocks.POLISHED_BLACKSTONE_BRICKS);
                if (Math.abs(dx) == 2) {
                    for (int y = floor; y <= Math.min(-1, floor + 4); y++)
                        set(x, y, z, (z - FRONT) % 5 == 0 ? Blocks.POLISHED_BASALT : Blocks.STONE_BRICKS);
                    if ((z - FRONT) % 5 == 0 && floor + 2 < 0) set(x, floor + 2, z, Blocks.OCHRE_FROGLIGHT);
                } else {
                    step(x, floor, z, Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Direction.NORTH);
                    for (int y = floor + 1; y <= Math.min(0, floor + 4); y++) set(x, y, z, Blocks.AIR);
                }
                if (floor + 5 < 0) set(x, floor + 5, z, Blocks.STONE_BRICKS);
            }
        }
        // A three-wide return landing opens sideways onto the retained suspended flight.
        int floor = FRONT + 1 - LANDING;
        for (int x = WELL.getX() + 2; x <= DOOR_X + 2; x++) for (int z = LANDING - 1; z <= LANDING + 3; z++) {
            boolean enter = x >= DOOR_X - 1 && x <= DOOR_X + 1 && z <= LANDING;
            if (enter) continue;
            boolean side = z == LANDING - 1 || z == LANDING + 3 || x == DOOR_X + 2;
            set(x, floor - 1, z, Blocks.POLISHED_BLACKSTONE_BRICKS);
            set(x, floor, z, Blocks.POLISHED_ANDESITE);
            for (int y = 1; y <= 4; y++) set(x, floor + y, z,
                    !side ? Blocks.AIR : y == 3 && (x - WELL.getX()) % 6 == 0 ? Blocks.OCHRE_FROGLIGHT : Blocks.DEEPSLATE_BRICKS);
            set(x, floor + 5, z, Blocks.DEEPSLATE_TILES);
        }
    }

    static void refit(CompoundTag palace) {
        var plan = new ChireidenHallTemplate();
        plan.lightWell();
        plan.vestibule();
        plan.stairs();
        plan.blocks.keySet().removeIf(p -> p.getY() < 0);
        var palette = palace.getListOrEmpty("palette");
        var indices = paletteIndex(palette);
        // Endcaps on the two west galleries and the aisle ends of the copper vault.
        var stores = new HashSet<>(List.of(
                xyz(9, 19, 14), xyz(9, 19, 74), xyz(9, 23, 25), xyz(9, 23, 67),
                xyz(130, 20, 61), xyz(142, 20, 73), xyz(158, 22, 61), xyz(170, 22, 73)));
        for (var raw : palace.getListOrEmpty("blocks")) {
            var entry = (CompoundTag) raw;
            var pos = entry.getListOrEmpty("pos");
            int y = pos.getIntOr(1, -1);
            if (entry.contains("nbt") && stores.remove(pos)) {
                var container = entry.getCompoundOrEmpty("nbt");
                String expected = pos.getIntOr(0, -1) == 9 ? "minecraft:barrel" : "minecraft:chest";
                if (!expected.equals(container.getStringOr("id", "")) || container.contains("LootTable")
                        || !container.getListOrEmpty("Items").isEmpty()) {
                    throw new IllegalStateException("Occupied palace store " + pos);
                }
                container.remove("Items");
                container.putString("LootTable", OldHellSupplyLoot.PALACE_STORES.identifier().toString());
            }
            if (y < 0 || y > 7) continue;
            var target = new BlockPos(pos.getIntOr(0, -1), y, pos.getIntOr(2, -1));
            var replacement = plan.blocks.remove(target);
            if (replacement == null) continue;
            if (entry.contains("nbt")) throw new IllegalStateException("Occupied palace fixture " + target);
            entry.putInt("state", index(palette, indices, replacement));
        }
        if (!plan.blocks.isEmpty()) throw new IllegalStateException("Hall changes outside authored selection");
        if (!stores.isEmpty()) throw new IllegalStateException("Missing palace stores " + stores);
        palace.getCompoundOrEmpty("reverie_structure_metadata").putInt("content_version", 6);
    }

    static CompoundTag servicePassage() throws IOException {
        var plan = new ChireidenHallTemplate();
        plan.stairs();
        var palette = new ListTag();
        var indices = paletteIndex(palette);
        var entries = new ListTag();
        int width = 0, height = 0, depth = 0;
        for (var entry : plan.blocks.entrySet()) {
            if (entry.getKey().getY() >= 0) continue;
            var local = entry.getKey().subtract(BASEMENT);
            if (Math.min(local.getX(), Math.min(local.getY(), local.getZ())) < 0)
                throw new IllegalStateException("Passage outside selection " + local);
            width = Math.max(width, local.getX() + 1);
            height = Math.max(height, local.getY() + 1);
            depth = Math.max(depth, local.getZ() + 1);
            var block = new CompoundTag();
            block.put("pos", xyz(local.getX(), local.getY(), local.getZ()));
            block.putInt("state", index(palette, indices, entry.getValue()));
            entries.add(block);
        }
        var template = new CompoundTag();
        template.putInt("DataVersion", SharedConstants.getCurrentVersion().dataVersion().version());
        template.put("palette", palette);
        template.put("size", xyz(width, height, depth));
        template.put("blocks", entries);
        template.put("entities", new ListTag());
        var metadata = new CompoundTag();
        metadata.putInt("version", 1);
        metadata.putInt("content_version", 1);
        metadata.putInt("actors_version", 1);
        metadata.putIntArray("size", new int[]{width, height, depth});
        metadata.putString("source_sha256", GensokyoTemplateSources.fingerprint(template));
        template.put("reverie_structure_metadata", metadata);
        return template;
    }

    private static Map<CompoundTag, Integer> paletteIndex(ListTag palette) {
        var indices = new HashMap<CompoundTag, Integer>();
        for (int i = 0; i < palette.size(); i++) indices.put(palette.getCompoundOrEmpty(i), i);
        return indices;
    }

    private static int index(ListTag palette, Map<CompoundTag, Integer> indices, BlockState state) {
        return indices.computeIfAbsent(NbtUtils.writeBlockState(state), key -> {
            int next = palette.size();
            palette.add(key);
            return next;
        });
    }

    private static ListTag xyz(int x, int y, int z) {
        var list = new ListTag();
        for (int value : new int[]{x, y, z}) list.add(IntTag.valueOf(value));
        return list;
    }
}
