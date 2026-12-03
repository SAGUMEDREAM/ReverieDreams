package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopKind;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseSet2Blocks;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.region.Polygon2D;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.*;

/** Small trading nodes reserve both the customer apron and the open vendor aisle. */
final class GensokyoVillageStalls {
    record Offer(String goods, String style) {}
    record Candidate(GensokyoVillageDecorations.Group group, Direction facing, int distance) {}

    static List<GensokyoVillageDecorations.Group> plan(GensokyoMapData map, Polygon2D village,
            Map<Identifier, BoundingBox> bounds, Set<Long> occupied, Set<Long> passages, Set<BlockPos> authored,
            GensokyoVillageRiverStreet street) {
        var result = new ArrayList<GensokyoVillageDecorations.Group>();
        var nodes = Map.of(
                "human_village_mystia_restaurant", List.of(new Offer("food", "cloth"), new Offer("produce", "cart")),
                "human_village_yuuka_florist", List.of(new Offer("flowers", "cloth"), new Offer("produce", "table")),
                "human_village_suzunaan", List.of(new Offer("books", "cloth"), new Offer("stationery", "table")),
                "human_village_terakoya", List.of(new Offer("stationery", "table")),
                "human_village_carpenter", List.of(new Offer("tools", "wood"), new Offer("housewares", "cart")),
                "human_village_kogasa_smithy", List.of(new Offer("tools", "wood")),
                "human_village_rice_granary", List.of(new Offer("produce", "cloth"), new Offer("housewares", "table")));
        for (var node : new TreeMap<>(nodes).entrySet()) {
            var id = Identifier.fromNamespaceAndPath("reverie_dreams", node.getKey());
            var box = bounds.get(id);
            if (box == null) continue;
            for (var offer : node.getValue()) {
                var candidates = new ArrayList<Candidate>();
                for (int x = box.minX() - 26; x <= box.maxX() + 26; x++)
                    for (int z = box.minZ() - 26; z <= box.maxZ() + 26; z++) {
                        if (occupied.contains(BlockPos.asLong(x, 0, z))) continue;
                        for (var facing : Direction.Plane.HORIZONTAL) {
                            boolean turn = facing.getAxis() == Direction.Axis.X;
                            var g = new GensokyoVillageDecorations.Group(id, "candidate", new BlockPos(x, (GensokyoVillageHeight.ground(map)+1), z),
                                    turn ? 6 : 5, turn ? 5 : 6, List.of());
                            if (!GensokyoVillageFrontages.clear(map, village, occupied, g)) continue;
                            if (result.stream().anyMatch(other -> other.origin().distManhattan(g.origin()) < 12)) continue;
                            if (!approach(map, village, occupied, g, facing)) continue;
                            boolean blocked = false;
                            for (int xx = 0; xx < g.width() && !blocked; xx++)
                                for (int zz = 0; zz < g.depth() && !blocked; zz++)
                                    for (int y = (GensokyoVillageHeight.ground(map)+1); y <= (GensokyoVillageHeight.ground(map)+4); y++)
                                        if (authored.contains(g.origin().offset(xx, y - (GensokyoVillageHeight.ground(map)+1), zz))) { blocked = true; break; }
                            if (blocked) continue;
                            int dx = Math.max(0, Math.max(box.minX() - x, x - box.maxX()));
                            int dz = Math.max(0, Math.max(box.minZ() - z, z - box.maxZ()));
                            candidates.add(new Candidate(g, facing, dx * dx + dz * dz));
                        }
                    }
                candidates.sort(Comparator.comparingInt(Candidate::distance)
                        .thenComparingLong(c -> c.group().origin().asLong()));
                if (candidates.isEmpty()) continue;
                var selected = candidates.getFirst();
                var g = scene(id, offer, selected.group().origin(), selected.facing());
                result.add(street.labelBookStall(g, selected.facing()));
                GensokyoVillageFrontages.reserve(occupied, g);
                for (int lane = 1; lane <= 3; lane++) {
                    var front = transform(g, selected.facing(), lane, 0);
                    for (int step = 1; step <= 5; step++) {
                        var p = front.relative(selected.facing(), step);
                        occupied.add(BlockPos.asLong(p.getX(), 0, p.getZ()));
                        passages.add(BlockPos.asLong(p.getX(), 0, p.getZ()));
                        if (map.roads().pavementY(p.getX(), p.getZ()) == GensokyoVillageHeight.ground(map)) break;
                    }
                }
            }
        }
        return List.copyOf(result);
    }

    private static boolean approach(GensokyoMapData map, Polygon2D village, Set<Long> occupied,
                                    GensokyoVillageDecorations.Group g, Direction facing) {
        // Two customer lanes must reach the street without borrowing a protected doorway.
        for (int lane = 1; lane <= 3; lane++) {
            var front = transform(g, facing, lane, 0);
            boolean road = false;
            for (int step = 1; step <= 5; step++) {
                var p = front.relative(facing, step);
                if (!village.contains(p.getX(), p.getZ()) || map.heightAt(p.getX(), p.getZ()) != GensokyoVillageHeight.ground(map)
                        || occupied.contains(BlockPos.asLong(p.getX(), 0, p.getZ()))
                        || !map.surfaceStateAt(p.getX(), p.getZ()).getFluidState().isEmpty()) return false;
                if (map.roads().pavementY(p.getX(), p.getZ()) == GensokyoVillageHeight.ground(map)) { road = true; break; }
            }
            if (!road) return false;
        }
        return true;
    }

    static BlockPos transform(GensokyoVillageDecorations.Group g, Direction facing, int x, int z) {
        int xx = switch (facing) { case EAST -> 5-z; case SOUTH -> 4-x; case WEST -> z; default -> x; };
        int zz = switch (facing) { case EAST -> x; case SOUTH -> 5-z; case WEST -> 4-x; default -> z; };
        return g.origin().offset(xx, 0, zz);
    }

    static GensokyoVillageDecorations.Group scene(Identifier owner, Offer offer, BlockPos origin, Direction facing) {
        var b = new LinkedHashMap<BlockPos, BlockState>();
        for (int x = 0; x < 5; x++) for (int z = 0; z < 6; z++) put(b, x, -1, z, Blocks.GRAVEL.defaultBlockState());
        boolean cart = offer.style().equals("cart");
        boolean table = offer.style().equals("table");
        for (int x = 1; x <= 3; x++) {
            put(b, x, 0, 2, work(WorkshopKind.CONNECTED_COUNTER));
            if (cart) put(b, x, 0, 3, Blocks.SPRUCE_PLANKS.defaultBlockState());
        }
        put(b, 0, 0, 5, Blocks.BARREL.defaultBlockState());
        put(b, 4, 0, 5, RDBlocks.ANDON.asBlock().defaultBlockState());
        switch (offer.goods()) {
            case "produce" -> {
                put(b, 1, 1, 2, Blocks.MELON.defaultBlockState());
                put(b, 2, 1, 2, work(WorkshopKind.INGREDIENT_BASKET));
                put(b, 3, 1, 2, Blocks.PUMPKIN.defaultBlockState());
            }
            case "food" -> {
                put(b, 1, 1, 2, work(WorkshopKind.INGREDIENT_BASKET));
                put(b, 2, 1, 2, Blocks.CAKE.defaultBlockState());
                put(b, 3, 1, 2, work(WorkshopKind.INGREDIENT_BASKET));
            }
            case "books", "stationery" -> {
                put(b, 1, 1, 2, work(WorkshopKind.BOOK_STACK));
                put(b, 2, 1, 2, work(offer.goods().equals("books") ? WorkshopKind.BOOK_BOX : WorkshopKind.SUZURI));
                put(b, 3, 1, 2, work(WorkshopKind.BOOK_STACK));
            }
            case "flowers" -> {
                put(b, 1, 1, 2, Blocks.POTTED_POPPY.defaultBlockState());
                put(b, 2, 1, 2, work(WorkshopKind.FLOWER_VASE));
                put(b, 3, 1, 2, Blocks.POTTED_DANDELION.defaultBlockState());
            }
            case "tools" -> {
                put(b, 1, 1, 2, Blocks.ANVIL.defaultBlockState());
                put(b, 2, 1, 2, Blocks.GRINDSTONE.defaultBlockState());
                put(b, 3, 1, 2, work(WorkshopKind.INGREDIENT_BASKET));
            }
            default -> {
                put(b, 1, 1, 2, Blocks.POTTED_FERN.defaultBlockState());
                put(b, 2, 1, 2, work(WorkshopKind.FLOWER_VASE));
                put(b, 3, 1, 2, work(WorkshopKind.INGREDIENT_BASKET));
            }
        }
        if (!table && !cart) {
            for (int x : new int[]{0, 4}) for (int z : new int[]{2, 4})
                for (int y = 0; y < 3; y++) put(b, x, y, z, Blocks.SPRUCE_FENCE.defaultBlockState());
            for (int x = 0; x < 5; x++) for (int z = 2; z <= 4; z++) {
                var roof = offer.style().equals("wood") ? Blocks.SPRUCE_SLAB.defaultBlockState()
                        : (x % 2 == 0 ? (offer.goods().equals("flowers") || offer.goods().equals("produce")
                        ? Blocks.GREEN_WOOL : Blocks.BLUE_WOOL) : Blocks.WHITE_WOOL).defaultBlockState();
                put(b, x, 3, z, roof);
            }
        }
        if (cart) {
            // Exposed end-mounted grindstones read as a transverse axle and its two wheels.
            for (int x : new int[]{0, 4}) put(b, x, 0, 3, Blocks.GRINDSTONE.defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, x == 0 ? Direction.WEST : Direction.EAST));
            put(b, 2, 0, 4, Blocks.SPRUCE_FENCE.defaultBlockState());
        }
        var props = b.entrySet().stream().map(e -> new GensokyoVillageDecorations.Prop(origin.offset(e.getKey()), e.getValue())).toList();
        return GensokyoVillageDecorations.orient(owner, "stall_" + offer.goods() + "_" + offer.style(),
                origin, props, 5, 6, facing, false);
    }

    private static BlockState work(WorkshopKind kind) { return RDJapaneseSet2Blocks.get(kind).asBlock().defaultBlockState(); }
    private static void put(Map<BlockPos, BlockState> b, int x, int y, int z, BlockState s) { b.put(new BlockPos(x, y, z), s); }
}
