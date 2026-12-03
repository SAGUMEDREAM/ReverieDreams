package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.region.Polygon2D;
import com.google.gson.Gson;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoVillageDecorations.Group;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoVillageDecorations.Prop;

/** Small fixtures for the authored river walk. Each uses the first available doorstep or verge. */
record GensokyoVillageRiverStreet(Verge clearVerge, String shop, List<String> bookSign, List<Verge> approach, List<Stop> stops) {
    record Verge(int minX, int maxX, int minZ, int maxZ) {
        boolean overlaps(Group group) {
            return group.origin().getX() <= maxX && group.origin().getX() + group.width() > minX
                    && group.origin().getZ() <= maxZ && group.origin().getZ() + group.depth() > minZ;
        }
    }

    record Stop(String anchor, Direction facing, int preferredX, int preferredZ, Verge search, List<String> inscription) {
        List<BlockPos> candidatePosts(BlockPos origin) {
            var candidates = new ArrayList<BlockPos>();
            for (int dx = search.minX(); dx <= search.maxX(); dx++) {
                for (int dz = search.minZ(); dz <= search.maxZ(); dz++)
                    candidates.add(origin.offset(dx, 0, dz));
            }
            var preferred = origin.offset(preferredX, 0, preferredZ);
            candidates.sort(Comparator.comparingInt(preferred::distManhattan));
            return candidates;
        }

        Group fixture(Identifier owner, BlockPos post) {
            var props = new ArrayList<Prop>();
            var sign = post.relative(facing).above();
            props.add(new Prop(post, Blocks.POLISHED_ANDESITE.defaultBlockState()));
            props.add(new Prop(post.above(), Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState()));
            props.add(new Prop(post.above(2), RDBlocks.ANDON.asBlock().defaultBlockState()));
            props.add(new Prop(sign, Blocks.BIRCH_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, facing), inscription));
            var box = BoundingBox.encapsulatingPositions(props.stream().map(Prop::pos).toList()).orElseThrow();
            return new Group(owner, "river_guide",
                    new BlockPos(box.minX(), post.getY(), box.minZ()), box.getXSpan(), box.getZSpan(), props);
        }
    }

    Group labelBookStall(Group stall, Direction facing) {
        if (!stall.house().toString().equals(shop) || !stall.theme().equals("stall_books_cloth")) return stall;
        // Centre of the existing wool canopy's street-facing edge, above the customer apron.
        var face = GensokyoVillageStalls.transform(stall, facing, 2, 1).above(3);
        var props = new ArrayList<>(stall.props());
        props.add(new Prop(face, Blocks.BIRCH_WALL_SIGN.defaultBlockState()
                .setValue(WallSignBlock.FACING, facing), bookSign));
        return new Group(stall.house(), stall.theme(), stall.origin(), stall.width(), stall.depth(), props);
    }

    void reserveApproach(GensokyoMapData map, Map<Identifier, BoundingBox> bounds,
                         Set<Long> columns, Set<Long> passages) {
        var storefront = map.anchors().stream().filter(a -> a.id().toString().equals(shop)).findFirst();
        if (storefront.isEmpty()) return;
        var origin = storefront.get().pos();
        var buildings = new ArrayList<BoundingBox>();
        var overlays = new HashSet<Identifier>();
        for (var a : map.anchors())
            if (a.template() != null && a.id().getPath().startsWith("human_village_")
                    && !GensokyoVillageStreetPacking.isProtectedBuilding(a)) overlays.add(a.id());
        for (var entry : bounds.entrySet()) {
            // The canal, wall and public-space templates are sparse overlays covering entire streets.
            // Only real buildings are excluded by their whole bounding rectangles.
            if (!overlays.contains(entry.getKey()))
                buildings.add(entry.getValue());
        }
        for (var strip : approach) {
            for (int dx = strip.minX(); dx <= strip.maxX(); dx++) {
                for (int dz = strip.minZ(); dz <= strip.maxZ(); dz++) {
                    int x = origin.getX() + dx, z = origin.getZ() + dz;
                    if (map.heightAt(x,z) != GensokyoVillageHeight.ground(map)
                            || !map.surfaceStateAt(x,z).is(Blocks.GRASS_BLOCK)
                            || map.roads().pavementY(x,z) != GensokyoMapData.NO_SURFACE
                            || buildings.stream().anyMatch(b -> x >= b.minX() && x <= b.maxX() && z >= b.minZ() && z <= b.maxZ())) continue;
                    long column = BlockPos.asLong(x,0,z);
                    columns.add(column);
                    passages.add(column);
                }
            }
        }
    }

    static GensokyoVillageRiverStreet load(ServerLevel level) {
        var file = Identifier.parse("reverie_dreams:gensokyo/human-village-river-street.json");
        try (var reader = level.getServer().getResourceManager().getResourceOrThrow(file).openAsReader()) {
            return new Gson().fromJson(reader, GensokyoVillageRiverStreet.class);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot load river street " + file, e);
        }
    }

    void arrange(GensokyoMapData map, Polygon2D village, Set<Long> occupied, List<Group> groups) {
        // Keep the old reservations so releasing this walking strip cannot reshuffle other streets.
        groups.removeIf(group -> group.theme().startsWith("front_") && clearVerge.overlaps(group));
        for (int x = clearVerge.minX(); x <= clearVerge.maxX(); x++)
            for (int z = clearVerge.minZ(); z <= clearVerge.maxZ(); z++)
                occupied.add(BlockPos.asLong(x, 0, z));

        for (var stop : stops) {
            var owner = Identifier.parse(stop.anchor());
            var anchor = map.anchors().stream().filter(a -> a.id().equals(owner)).findFirst();
            if (anchor.isEmpty()) continue;
            var origin = anchor.get().pos().atY(GensokyoVillageHeight.ground(map) + 1);
            for (var post : stop.candidatePosts(origin)) {
                var group = stop.fixture(owner, post);
                if (!GensokyoVillageFrontages.clear(map, village, occupied, group)) continue;
                groups.add(group);
                GensokyoVillageFrontages.reserve(occupied, group);
                break;
            }
        }
    }
}
