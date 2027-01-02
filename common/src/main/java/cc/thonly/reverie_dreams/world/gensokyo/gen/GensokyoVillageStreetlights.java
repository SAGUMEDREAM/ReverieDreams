package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.region.Polygon2D;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Sparse roadside fixtures reuse existing blocks, the yard reservation plan and atomic placement. */
final class GensokyoVillageStreetlights {
    private record Site(BlockPos foot, Direction towardRoad, long order) {}

    static List<GensokyoVillageDecorations.Group> plan(GensokyoMapData map, Polygon2D village,
            List<GensokyoMapData.Anchor> houses, Map<Identifier, BoundingBox> bounds,
            Set<Long> occupied, Set<Long> passages, long seed) {
        if (houses.isEmpty()) return List.of();
        var boxes = houses.stream().map(a -> bounds.get(a.id())).filter(Objects::nonNull).toList();
        if (boxes.isEmpty()) return List.of();
        int minX = boxes.stream().mapToInt(BoundingBox::minX).min().orElseThrow() - 24;
        int maxX = boxes.stream().mapToInt(BoundingBox::maxX).max().orElseThrow() + 24;
        int minZ = boxes.stream().mapToInt(BoundingBox::minZ).min().orElseThrow() - 24;
        int maxZ = boxes.stream().mapToInt(BoundingBox::maxZ).max().orElseThrow() + 24;
        int y = GensokyoVillageHeight.ground(map) + 1;
        var candidates = new ArrayList<Site>();
        for (int x = minX; x <= maxX; x++) for (int z = minZ; z <= maxZ; z++) {
            var foot = new BlockPos(x, y, z);
            if (!clear(map, village, foot, occupied, passages)) continue;
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                var head = foot.relative(direction);
                if (!clear(map, village, head, occupied, passages)) continue;
                // Both columns stay outside the carriageway; light faces actual paving, not road metadata alone.
                var road = foot.relative(direction, 2);
                if (!GensokyoVillageRoads.ordinaryRoad(map, village, road.getX(), road.getZ())) continue;
                long order = Mth.getSeed(GensokyoVillageHeight.seedPosition(map, foot)) ^ seed;
                candidates.add(new Site(foot, direction, order));
                break;
            }
        }
        candidates.sort(Comparator.comparingLong(Site::order).thenComparingInt(s -> s.foot().getX())
                .thenComparingInt(s -> s.foot().getZ()));
        var result = new ArrayList<GensokyoVillageDecorations.Group>();
        var selected = new ArrayList<BlockPos>();
        for (var site : candidates) {
            // A stable seed gives irregular spacing without random isolated lamps in fields.
            if (selected.stream().anyMatch(p -> p.distSqr(site.foot()) < 16 * 16)) continue;
            var group = fixture(site.foot(), site.towardRoad());
            result.add(group);
            selected.add(site.foot());
        }
        return List.copyOf(result);
    }

    private static boolean clear(GensokyoMapData map, Polygon2D village, BlockPos p,
                                 Set<Long> occupied, Set<Long> passages) {
        if (!village.contains(p.getX(), p.getZ()) || map.heightAt(p.getX(), p.getZ()) != p.getY() - 1
                || !map.surfaceStateAt(p.getX(), p.getZ()).is(Blocks.GRASS_BLOCK)) return false;
        // Whole fixtures stay in one chunk, so availability and writes are atomic and order independent.
        if ((p.getX() & 15) == 0 || (p.getX() & 15) == 15 || (p.getZ() & 15) == 0 || (p.getZ() & 15) == 15)
            return false;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            long key = BlockPos.asLong(p.getX() + dx, 0, p.getZ() + dz);
            if (occupied.contains(key) || passages.contains(key)) return false;
        }
        return true;
    }

    static GensokyoVillageDecorations.Group fixture(BlockPos foot, Direction towardRoad) {
        var props = new ArrayList<GensokyoVillageDecorations.Prop>();
        props.add(new GensokyoVillageDecorations.Prop(foot, Blocks.COBBLESTONE_WALL.defaultBlockState()));
        props.add(new GensokyoVillageDecorations.Prop(foot.above(), Blocks.SPRUCE_FENCE.defaultBlockState()));
        props.add(new GensokyoVillageDecorations.Prop(foot.above(2), Blocks.SPRUCE_FENCE.defaultBlockState()));
        props.add(new GensokyoVillageDecorations.Prop(foot.above(3), Blocks.SPRUCE_SLAB.defaultBlockState()));
        props.add(new GensokyoVillageDecorations.Prop(foot.above(3).east(), Blocks.SPRUCE_SLAB.defaultBlockState()));
        props.add(new GensokyoVillageDecorations.Prop(foot.above(2).east(),
                RDBlocks.CHOCHIN.asBlock().defaultBlockState().setValue(LanternBlock.HANGING, true)));
        // orient() rotates about the positive 2x1 footprint; translate back to the selected pole cell.
        var origin = towardRoad == Direction.WEST ? foot.west() : towardRoad == Direction.NORTH ? foot.north() : foot;
        var local = props.stream().map(p -> new GensokyoVillageDecorations.Prop(
                p.pos().offset(origin.subtract(foot)), p.state())).toList();
        Direction rotation = switch (towardRoad) {
            case SOUTH -> Direction.EAST;
            case WEST -> Direction.SOUTH;
            case NORTH -> Direction.WEST;
            default -> Direction.NORTH;
        };
        return GensokyoVillageDecorations.orient(Identifier.parse("reverie_dreams:human_village_streetlights"),
                "street_lantern", origin, local, 2, 1, rotation, false);
    }
}
