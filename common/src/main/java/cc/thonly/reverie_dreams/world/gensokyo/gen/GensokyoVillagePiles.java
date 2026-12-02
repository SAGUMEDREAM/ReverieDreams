package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.region.Polygon2D;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.*;

/** Stock belongs beside its trade, with a clear loading face and supported upper tiers. */
final class GensokyoVillagePiles {
    private record Site(BlockPos origin, Direction facing, int distance) {}

    static List<GensokyoVillageDecorations.Group> plan(GensokyoMapData map, Polygon2D village,
            Map<Identifier, BoundingBox> bounds, Set<Long> occupied, Set<Long> passages) {
        var nodes = Map.ofEntries(
                Map.entry("human_village_carpenter", List.of("oak", "spruce", "birch", "dark_oak")),
                Map.entry("human_village_river_boat_house", List.of("oak", "barrels")),
                Map.entry("human_village_riverside_warehouse", List.of("crates", "barrels")),
                Map.entry("human_village_rice_granary", List.of("hay", "hay", "crates")),
                Map.entry("human_village_sake_brewery", List.of("barrels", "crates")),
                Map.entry("human_village_miso_workshop", List.of("barrels")),
                Map.entry("human_village_mystia_restaurant", List.of("melons", "pumpkins")),
                Map.entry("human_village_yuuka_florist", List.of("melons", "pumpkins")));
        var result = new ArrayList<GensokyoVillageDecorations.Group>();
        for (var node : new TreeMap<>(nodes).entrySet()) {
            var owner = Identifier.fromNamespaceAndPath("reverie_dreams", node.getKey());
            var box = bounds.get(owner);
            if (box == null) continue;
            for (var kind : node.getValue()) {
                Site best = null;
                for (int x = box.minX() - 28; x <= box.maxX() + 28; x++)
                    for (int z = box.minZ() - 28; z <= box.maxZ() + 28; z++) {
                        var origin = new BlockPos(x, (GensokyoVillageHeight.ground(map)+1), z);
                        if (result.stream().anyMatch(g -> g.origin().distManhattan(origin) < 9)) continue;
                        for (var facing : Direction.Plane.HORIZONTAL) {
                            boolean turn = facing.getAxis() == Direction.Axis.X;
                            var footprint = new GensokyoVillageDecorations.Group(owner, "candidate", origin,
                                    turn ? 3 : 4, turn ? 4 : 3, List.of());
                            if (!GensokyoVillageFrontages.clear(map, village, occupied, footprint)
                                    || !access(map, village, occupied, footprint, facing)) continue;
                            int dx = Math.max(0, Math.max(box.minX() - x, x - box.maxX()));
                            int dz = Math.max(0, Math.max(box.minZ() - z, z - box.maxZ()));
                            int distance = dx * dx + dz * dz;
                            if (best == null || distance < best.distance()) best = new Site(origin, facing, distance);
                        }
                    }
                if (best == null) continue;
                var group = scene(owner, kind, best.origin(), best.facing());
                result.add(group);
                GensokyoVillageFrontages.reserve(occupied, group);
                for (int lane = 1; lane <= 2; lane++) {
                    var front = transform(group, best.facing(), lane, 0);
                    for (int step = 1; step <= 5; step++) {
                        var p = front.relative(best.facing(), step);
                        occupied.add(BlockPos.asLong(p.getX(), 0, p.getZ()));
                        passages.add(BlockPos.asLong(p.getX(), 0, p.getZ()));
                        if (map.roads().pavementY(p.getX(), p.getZ()) == GensokyoVillageHeight.ground(map)) break;
                    }
                }
            }
        }
        return List.copyOf(result);
    }

    private static boolean access(GensokyoMapData map, Polygon2D village, Set<Long> occupied,
                                  GensokyoVillageDecorations.Group group, Direction facing) {
        for (int lane = 1; lane <= 2; lane++) {
            var front = transform(group, facing, lane, 0);
            boolean road = false;
            for (int step = 1; step <= 5; step++) {
                var p = front.relative(facing, step);
                if (!village.contains(p.getX(), p.getZ()) || map.heightAt(p.getX(), p.getZ()) != GensokyoVillageHeight.ground(map)
                        || !map.surfaceStateAt(p.getX(), p.getZ()).getFluidState().isEmpty()
                        || occupied.contains(BlockPos.asLong(p.getX(), 0, p.getZ()))) return false;
                if (map.roads().pavementY(p.getX(), p.getZ()) == GensokyoVillageHeight.ground(map)) { road = true; break; }
            }
            if (!road) return false;
        }
        return true;
    }

    static BlockPos transform(GensokyoVillageDecorations.Group group, Direction facing, int x, int z) {
        return group.origin().offset(switch (facing) {
            case EAST -> 2 - z; case SOUTH -> 3 - x; case WEST -> z; default -> x;
        }, 0, switch (facing) {
            case EAST -> x; case SOUTH -> 2 - z; case WEST -> 3 - x; default -> z;
        });
    }

    private static GensokyoVillageDecorations.Group scene(Identifier owner, String kind, BlockPos origin, Direction facing) {
        var b = new LinkedHashMap<BlockPos, BlockState>();
        for (int x = 0; x < 4; x++) for (int z = 0; z < 3; z++)
            b.put(new BlockPos(x, -1, z), Blocks.GRAVEL.defaultBlockState());
        BlockState stock = switch (kind) {
            case "oak" -> Blocks.OAK_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z);
            case "spruce" -> Blocks.SPRUCE_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z);
            case "birch" -> Blocks.BIRCH_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z);
            case "dark_oak" -> Blocks.DARK_OAK_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z);
            case "barrels" -> Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.NORTH);
            case "crates" -> RDBlocks.WOODEN_BOX.chestBlock().asBlock().defaultBlockState();
            case "hay" -> Blocks.HAY_BLOCK.defaultBlockState();
            case "melons" -> Blocks.MELON.defaultBlockState();
            case "pumpkins" -> Blocks.PUMPKIN.defaultBlockState();
            default -> throw new IllegalArgumentException(kind);
        };
        boolean timber = Set.of("oak", "spruce", "birch", "dark_oak").contains(kind);
        if (timber || kind.equals("hay")) {
            for (int x = 0; x < 3; x++) for (int z = 1; z <= 2; z++) {
                b.put(new BlockPos(x, 0, z), stock);
                if (x == 1) b.put(new BlockPos(x, 1, z), stock);
            }
        } else {
            for (int x = 0; x < 3; x++) b.put(new BlockPos(x, 0, 2), stock);
            b.put(new BlockPos(0, 0, 1), stock);
            b.put(new BlockPos(1, 1, 2), stock);
            if (kind.equals("barrels") || kind.equals("crates")) b.put(new BlockPos(0, 1, 2), stock);
        }
        b.put(new BlockPos(3, 0, 2), RDBlocks.ANDON.asBlock().defaultBlockState());
        var props = b.entrySet().stream().map(e -> new GensokyoVillageDecorations.Prop(origin.offset(e.getKey()), e.getValue())).toList();
        return GensokyoVillageDecorations.orient(owner, "pile_" + kind, origin, props, 4, 3, facing, false);
    }
}
