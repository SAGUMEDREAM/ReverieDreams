package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.mixin.accessor.StructureTemplateAccessor;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Authored street parcels; native jigsaw chooses and fits a seeded home inside each one. */
final class GensokyoVillageInfill {
    private record Parcel(String id, int minX, int minZ, int maxX, int maxZ, Rotation rotation) {}

    // These parcels exclude every original lot reservation, including its spare yard.
    private static final List<Parcel> PARCELS = List.of(
            new Parcel("west_0", 6837, 5130, 6849, 5139, Rotation.NONE),
            new Parcel("west_1", 6849, 5053, 6858, 5065, Rotation.CLOCKWISE_90),
            new Parcel("west_2", 6849, 5078, 6857, 5085, Rotation.NONE),
            new Parcel("west_4", 6850, 5104, 6858, 5111, Rotation.NONE),
            new Parcel("west_5", 6850, 5119, 6858, 5126, Rotation.CLOCKWISE_180),
            new Parcel("west_6", 6885, 5066, 6892, 5074, Rotation.COUNTERCLOCKWISE_90),
            new Parcel("south_0", 6862, 5332, 6869, 5340, Rotation.COUNTERCLOCKWISE_90),
            new Parcel("south_1", 6874, 5281, 6882, 5288, Rotation.CLOCKWISE_180),
            new Parcel("south_2", 6927, 5333, 6935, 5340, Rotation.CLOCKWISE_180),
            new Parcel("east_0", 7146, 5240, 7154, 5247, Rotation.NONE),
            new Parcel("east_1", 7146, 5255, 7154, 5262, Rotation.CLOCKWISE_180),
            new Parcel("east_2", 7172, 5177, 7180, 5184, Rotation.CLOCKWISE_180),
            new Parcel("east_4", 7172, 5203, 7180, 5210, Rotation.CLOCKWISE_180),
            new Parcel("east_5", 7172, 5214, 7180, 5221, Rotation.NONE),
            new Parcel("east_6", 7172, 5229, 7180, 5236, Rotation.CLOCKWISE_180),
            new Parcel("east_7", 7172, 5240, 7180, 5247, Rotation.NONE),
            new Parcel("east_8", 7172, 5266, 7180, 5273, Rotation.NONE));

    private static final Identifier POOL = Identifier.parse("reverie_dreams:gensokyo/human_village/courtyard_homes/start");

    // Measured street edges around the trial quarter; each still has to fit the actual seeded neighbors.
    private static final List<Parcel> QUARTER_EDGES = List.of(
            new Parcel("quarter_north_west",7021,5201,7041,5210,Rotation.CLOCKWISE_180),
            new Parcel("quarter_north_middle",7047,5202,7067,5210,Rotation.CLOCKWISE_180),
            new Parcel("quarter_north_east",7102,5201,7110,5210,Rotation.CLOCKWISE_180),
            new Parcel("quarter_west",6983,5240,6993,5256,Rotation.NONE),
            new Parcel("quarter_east",7115,5228,7135,5236,Rotation.CLOCKWISE_180),
            new Parcel("quarter_south",7014,5280,7034,5288,Rotation.CLOCKWISE_180),
            new Parcel("quarter_south_west",6976,5305,6996,5314,Rotation.CLOCKWISE_180));

    private GensokyoVillageInfill() {}

    static List<GensokyoMapData.Anchor> arrange(ServerLevel level, GensokyoMapData map,
            List<GensokyoMapData.Anchor> houses, Set<Long> fixed, long seed) {
        return arrange(level,map,houses,fixed,seed,PARCELS);
    }

    static List<GensokyoMapData.Anchor> completeQuarterEdges(ServerLevel level,GensokyoMapData map,
            List<GensokyoMapData.Anchor> houses,Set<Long> fixed,long seed) {
        return arrange(level,map,houses,fixed,seed,QUARTER_EDGES);
    }

    private static List<GensokyoMapData.Anchor> arrange(ServerLevel level,GensokyoMapData map,
            List<GensokyoMapData.Anchor> houses,Set<Long> fixed,long seed,List<Parcel> parcels) {
        // Empty/other maps must not acquire this village's authored parcels.
        if (!GensokyoVillageJigsaw.hasVillageLots(houses)) return houses;
        var result = new ArrayList<>(houses);
        var occupied = houses.stream().map(a -> bounds(level, a)).collect(Collectors.toCollection(ArrayList::new));
        var protectedColumns = new HashSet<>(fixed);
        var landmarks = new ArrayList<BoundingBox>();
        for (var a : map.anchors()) {
            // Courtyards contain deliberate air as well as blocks. Protect the whole imported plot.
            if (GensokyoVillageStreetPacking.isProtectedBuilding(a))
                landmarks.add(bounds(level, a));
        }
        for (var a : houses) {
            var rotation = Rotation.valueOf(a.rotation());
            var template = level.getStructureManager().getOrCreate(a.template());
            var palette = ((StructureTemplateAccessor) template).reverie$getPalettes().getFirst();
            for (var b : palette.blocks()) {
                if (!(b.state().getBlock() instanceof DoorBlock) || b.state().getValue(DoorBlock.HALF) != DoubleBlockHalf.LOWER) continue;
                var p = StructureTemplate.transform(b.pos(), Mirror.NONE, rotation, BlockPos.ZERO).offset(a.pos());
                if (p.getY() > map.heightAt(p.getX(), p.getZ()) + 2) continue;
                var facing = b.state().rotate(rotation).getValue(DoorBlock.FACING);
                for (int step = 1; step <= 2; step++) {
                    var approach = p.relative(facing, step);
                    protectedColumns.add(BlockPos.asLong(approach.getX(), 0, approach.getZ()));
                }
            }
        }
        for (var plot : parcels) {
            int y = map.heightAt(plot.minX, plot.minZ);
            var random = RandomSource.create(seed ^ Mth.getSeed(GensokyoVillageHeight.seedPosition(map, new BlockPos(plot.minX, y, plot.minZ))) ^ plot.id.hashCode());
            var id = Identifier.parse("reverie_dreams:human_village_infill_" + plot.id);
            var socket = new GensokyoMapData.Anchor(id, "jigsaw", null, POOL,
                    new BlockPos(plot.minX, y + 1, plot.minZ), plot.rotation.name(), "NONE", 1, 1);
            GensokyoMapData.Anchor selected = null;
            int bestScore = Integer.MIN_VALUE, valid = 0;
            for (int attempt = 0; attempt < 256; attempt++) {
                var candidate = GensokyoVillageJigsaw.choose(level, socket, random.nextLong());
                var box = bounds(level, candidate);
                int slackX = plot.maxX - plot.minX - (box.maxX() - box.minX());
                int slackZ = plot.maxZ - plot.minZ - (box.maxZ() - box.minZ());
                if (slackX < 0 || slackZ < 0) continue;
                int dx = switch (plot.rotation) {
                    case CLOCKWISE_90 -> slackX;
                    case COUNTERCLOCKWISE_90 -> 0;
                    default -> random.nextInt(slackX + 1);
                };
                int dz = switch (plot.rotation) {
                    case NONE -> 0;
                    case CLOCKWISE_180 -> slackZ;
                    default -> random.nextInt(slackZ + 1);
                };
                var moved = new GensokyoMapData.Anchor(id, "template", candidate.template(), null,
                        candidate.pos().offset(plot.minX + dx - box.minX(), y - box.minY(), plot.minZ + dz - box.minZ()),
                        candidate.rotation(), "NONE", 1, 1);
                var target = bounds(level, moved);
                if (occupied.stream().anyMatch(other -> near(target, other, 1))
                        || landmarks.stream().anyMatch(other -> near(target, other, 2))) continue;
                boolean blocked = false;
                for (int x = target.minX(); x <= target.maxX() && !blocked; x++) for (int z = target.minZ(); z <= target.maxZ(); z++) {
                    if (protectedColumns.contains(BlockPos.asLong(x, 0, z)) || GensokyoVillageBlock.courtyardPath(x, z)
                            || map.heightAt(x, z) != y || !map.surfaceStateAt(x, z).getFluidState().isEmpty()
                            || map.roads().pavementY(x, z) != GensokyoMapData.NO_SURFACE) { blocked = true; break; }
                }
                if (blocked || !entryMeetsRoad(level, map, moved, y)) continue;
                int score = GensokyoVillageRenewal.preference(moved.template(), moved.pos(), result);
                if (score > bestScore) { selected = moved; bestScore = score; }
                if (++valid == 4) break;
            }
            // Infill is optional: a future template/terrain change must not break chunk generation.
            if (selected != null) {
                result.add(selected);
                occupied.add(bounds(level, selected));
            }
        }
        return List.copyOf(result);
    }

    private static boolean entryMeetsRoad(ServerLevel level, GensokyoMapData map, GensokyoMapData.Anchor a, int y) {
        var template = level.getStructureManager().getOrCreate(a.template());
        var rotation = Rotation.valueOf(a.rotation());
        var palette = ((StructureTemplateAccessor) template).reverie$getPalettes().getFirst();
        // The socket's final-state air sits above the front step, just outside the front door.
        var connector = palette.blocks().stream().filter(b -> b.state().is(Blocks.JIGSAW)).findFirst().orElseThrow();
        var step = StructureTemplate.transform(connector.pos(), Mirror.NONE, rotation, BlockPos.ZERO).offset(a.pos());
        var facing=rotation.rotate(Direction.NORTH);
        for(int distance=1;distance<=4;distance++) {
            var road=step.relative(facing,distance);
            if(map.roads().pavementY(road.getX(),road.getZ())==y) return true;
            if(map.heightAt(road.getX(),road.getZ())!=y || !map.surfaceStateAt(road.getX(),road.getZ()).getFluidState().isEmpty()) return false;
        }
        return false;
    }

    private static boolean near(BoundingBox a, BoundingBox b, int gap) {
        return a.minX() <= b.maxX() + gap && a.maxX() + gap >= b.minX()
                && a.minZ() <= b.maxZ() + gap && a.maxZ() + gap >= b.minZ();
    }

    private static BoundingBox bounds(ServerLevel level, GensokyoMapData.Anchor a) {
        return level.getStructureManager().getOrCreate(a.template()).getBoundingBox(
                new StructurePlaceSettings().setRotation(Rotation.valueOf(a.rotation()))
                        .setMirror(Mirror.valueOf(a.mirror())), a.pos());
    }
}
