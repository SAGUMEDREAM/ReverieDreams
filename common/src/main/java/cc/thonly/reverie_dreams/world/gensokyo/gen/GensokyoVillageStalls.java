package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.block.decor.workshop.WorkshopKind;
import cc.thonly.reverie_dreams.mixin.accessor.StructureTemplateAccessor;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseSet2Blocks;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.region.Polygon2D;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Small trading nodes reserve both the customer apron and the open vendor aisle. */
final class GensokyoVillageStalls {
    record Offer(String goods, String style) {}
    record Candidate(GensokyoVillageDecorations.Group group, Direction facing, int distance) {}

    private record Pitch(Identifier owner, Offer offer, Identifier template, BlockPos station) {
        BlockPos workBlock(GensokyoVillageDecorations.Group group, Direction facing) {
            return transform(group, facing, station.getX(), station.getZ()).above(station.getY() - 1);
        }
    }

    static List<GensokyoVillageDecorations.Group> plan(ServerLevel level, GensokyoMapData map, Polygon2D village,
            Map<Identifier, BoundingBox> bounds, Set<Long> occupied, Set<Long> passages, Set<BlockPos> authored,
            List<BlockPos> homes, Map<BlockPos,BlockPos> marketPosts) {
        var result = new ArrayList<GensokyoVillageDecorations.Group>();
        var nodes = Map.of(
                "human_village_mystia_restaurant", List.of(new Offer("food", "wood")),
                "human_village_rice_granary", List.of(new Offer("produce", "cart")));
        var pitches = new ArrayList<Pitch>();
        new TreeMap<>(nodes).forEach((name, offers) -> offers.forEach(offer ->
                pitches.add(new Pitch(Identifier.fromNamespaceAndPath("reverie_dreams", name), offer, null, null))));
        // Each market point names its host landmark
        // and marks the work block in the north-facing template (floor at y=0).
        BuiltInRegistryProviders.GENSOKYO_STRUCTURE_METADATA.streamIdToValue().sorted(Map.Entry.comparingByKey())
                .forEach(entry -> {
                    for (var point : entry.getValue().functionPoints()) {
                        if (!point.id().startsWith("market/")) continue;
                        var host = Identifier.parse(point.id().substring("market/".length()));
                        pitches.add(new Pitch(host, null, entry.getKey(), point.pos()));
                    }
                });
        pitches.sort(Comparator.comparing(pitch -> pitch.station()==null));
        for (var pitch : pitches) {
            var id = pitch.owner();
            var box = bounds.get(id);
            if (box == null) continue;
            int radius = pitch.template() == null ? 26 : 40;
            var candidates = new ArrayList<Candidate>();
            for (int x = box.minX() - radius; x <= box.maxX() + radius; x++)
                for (int z = box.minZ() - radius; z <= box.maxZ() + radius; z++) {
                    if (occupied.contains(BlockPos.asLong(x, 0, z))) continue;
                    for (var facing : Direction.Plane.HORIZONTAL) {
                        boolean turn = facing.getAxis() == Direction.Axis.X;
                        var g = new GensokyoVillageDecorations.Group(id, "candidate", new BlockPos(x, (GensokyoVillageHeight.ground(map)+1), z),
                                turn ? 6 : 5, turn ? 5 : 6, List.of());
                        if (!GensokyoVillageFrontages.clear(map, village, occupied, g)) continue;
                        if (result.stream().anyMatch(other -> other.origin().distManhattan(g.origin()) < 12)) continue;
                        if (!approach(map, village, occupied, g, facing)) continue;
                        if (pitch.station() != null) {
                            var station = pitch.workBlock(g, facing);
                            if (homes.stream().noneMatch(bed -> Math.abs(bed.getX() - station.getX()) <= 16
                                    && Math.abs(bed.getZ() - station.getZ()) <= 16
                                    && station.getY() >= bed.getY() - 16 && station.getY() <= bed.getY() + 3)) continue;
                        }
                        boolean blocked = false;
                        for (int xx = 0; xx < g.width() && !blocked; xx++)
                            for (int zz = 0; zz < g.depth() && !blocked; zz++)
                                for (int dy = 0; dy < (pitch.template() == null ? 4 : 5); dy++)
                                    if (authored.contains(g.origin().offset(xx, dy, zz))) { blocked = true; break; }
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
            var g = pitch.template() == null ? scene(id, pitch.offer(), selected.group().origin(), selected.facing())
                    : workshop(level, pitch, selected.group().origin(), selected.facing());
            result.add(g);
            if (pitch.station() != null) {
                var station = pitch.workBlock(g, selected.facing());
                marketPosts.put(station, station.relative(selected.facing().getOpposite()).atY(g.origin().getY()));
            }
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
        return List.copyOf(result);
    }

    private static GensokyoVillageDecorations.Group workshop(ServerLevel level, Pitch pitch, BlockPos origin, Direction facing) {
        var template = level.getStructureManager().get(pitch.template()).orElseThrow(
                () -> new IllegalArgumentException("Missing market template " + pitch.template()));
        var size = template.getSize();
        var source = (StructureTemplateAccessor) template;
        if (size.getX() != 5 || size.getZ() != 6 || size.getY() > 6
                || source.reverie$getPalettes().size() != 1 || !source.reverie$getEntities().isEmpty())
            throw new IllegalArgumentException("Expected single-palette 5x6 market without entities: " + pitch.template());
        var props = new ArrayList<GensokyoVillageDecorations.Prop>();
        for (var block : source.reverie$getPalettes().getFirst().blocks()) {
            var p = block.pos();
            if (block.nbt() != null || p.getX() < 0 || p.getX() >= 5 || p.getZ() < 0 || p.getZ() >= 6
                    || p.getY() < 0 || p.getY() >= size.getY())
                throw new IllegalArgumentException("Invalid market block or custom payload " + pitch.template() + " at " + p);
            if (!block.state().isAir()) props.add(new GensokyoVillageDecorations.Prop(origin.below().offset(p), block.state()));
        }
        if (props.stream().noneMatch(p -> p.pos().equals(origin.below().offset(pitch.station()))))
            throw new IllegalArgumentException("Empty market station " + pitch.template() + " at " + pitch.station());
        return GensokyoVillageDecorations.orient(pitch.owner(), "market/" + pitch.template(), origin, props, 5, 6, facing, false);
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
            default -> throw new IllegalArgumentException(offer.goods());
        }
        if (!cart) {
            for (int x : new int[]{0, 4}) for (int z : new int[]{2, 4})
                for (int y = 0; y < 3; y++) put(b, x, y, z, Blocks.SPRUCE_FENCE.defaultBlockState());
            for (int x = 0; x < 5; x++) for (int z = 2; z <= 4; z++) {
                put(b, x, 3, z, Blocks.SPRUCE_SLAB.defaultBlockState());
            }
            for (int x : new int[]{1,3}) put(b,x,2,2,RDBlocks.NOREN_BROWN.asBlock().defaultBlockState());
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
