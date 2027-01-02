package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.mixin.accessor.StructureTemplateAccessor;
import cc.thonly.reverie_dreams.world.gen.HumanVillagePools;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.alias.PoolAliasLookup;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;

import java.util.Collections;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import java.util.Comparator;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Resolve native jigsaw pieces without placing across unloaded chunk boundaries. */
public final class GensokyoVillageJigsaw {
    private GensokyoVillageJigsaw() {}

    static boolean hasVillageLots(List<GensokyoMapData.Anchor> houses) {
        // General street filling must survive replacing an individual lot with a landmark.
        return houses.stream().anyMatch(a -> a.id().getNamespace().equals("reverie_dreams")
                && a.id().getPath().startsWith("human_village_lot_"));
    }

    public static List<GensokyoMapData.Anchor> resolve(ServerLevel level, List<GensokyoMapData.Anchor> anchors) {
        return resolve(level, anchors, level.getSeed());
    }

    static List<GensokyoMapData.Anchor> resolve(ServerLevel level, List<GensokyoMapData.Anchor> anchors, long worldSeed) {
        List<GensokyoMapData.Anchor> result = new ArrayList<>();
        var map = ((GensokyoChunkGenerator) level.getChunkSource().getGenerator()).mapData();
        Set<Long> fixed = fixedColumns(level, anchors, map);
        List<BoundingBox> placed = new ArrayList<>();
        // Process large reservations first; stable IDs make planning independent of input order.
        var streets = anchors.stream().filter(a -> "jigsaw".equalsIgnoreCase(a.type()))
                .sorted(Comparator.<GensokyoMapData.Anchor>comparingInt(a -> {
                    var lot = HumanVillagePools.lot(ResourceKey.create(Registries.TEMPLATE_POOL, a.structure()));
                    return -(lot.maxX()-lot.minX()+1)*lot.depth();
                }).thenComparing(a -> a.id().toString())).toList();
        for (var anchor : streets) {
            if (anchor.structure() == null || anchor.scale() != 1 || anchor.integrity() != 1 || !"NONE".equalsIgnoreCase(anchor.mirror()))
                throw new IllegalArgumentException("Jigsaw lot must have a pool, unit scale/integrity and no mirror: " + anchor.id());
            var key = ResourceKey.create(Registries.TEMPLATE_POOL, anchor.structure());
            var lot = HumanVillagePools.lot(key);
            BoundingBox reservation = envelope(anchor, lot);
            GensokyoMapData.Anchor selected = null;
            BoundingBox selectedBox = null;
            int bestScore = Integer.MIN_VALUE;
            long seed = worldSeed ^ Mth.getSeed(GensokyoVillageHeight.seedPosition(map, anchor.pos())) ^ anchor.id().hashCode();
            // Native pools provide weighted candidates. Pack their actual sizes into the frontage,
            // rather than retaining the source socket as the final building coordinate.
            for (int choice = 0; choice < 16; choice++) {
                if (selected != null && choice >= 4) break;
                var house = choose(level, anchor, seed + choice * 0x632BE59BD9B4E019L);
                var template = level.getStructureManager().getOrCreate(house.template());
                var box = template.getBoundingBox(new StructurePlaceSettings().setRotation(Rotation.valueOf(house.rotation())), house.pos());
                int minX = reservation.minX()-box.minX(), maxX = reservation.maxX()-box.maxX();
                int minZ = reservation.minZ()-box.minZ(), maxZ = reservation.maxZ()-box.maxZ();
                // Keep a dense street frontage. Spare depth becomes a rear yard, rather
                // than allowing a shallow house to retreat to the back of a deep plot.
                switch (Rotation.valueOf(anchor.rotation().toUpperCase(Locale.ROOT))) {
                    case NONE -> maxZ = Math.min(maxZ, minZ+2);
                    case CLOCKWISE_180 -> minZ = Math.max(minZ, maxZ-2);
                    case CLOCKWISE_90 -> minX = Math.max(minX, maxX-2);
                    case COUNTERCLOCKWISE_90 -> maxX = Math.min(maxX, minX+2);
                }
                var offsets = new ArrayList<BlockPos>();
                for (int x = minX; x <= maxX; x++) for (int z = minZ; z <= maxZ; z++) offsets.add(new BlockPos(x,0,z));
                Collections.shuffle(offsets, new Random(seed ^ (choice * 0x9E3779B97F4A7C15L)));
                for (var offset : offsets) {
                    var candidate = box.moved(offset.getX(),0,offset.getZ());
                    if (placed.stream().anyMatch(other -> other.intersects(candidate))) continue;
                    boolean blocked = false;
                    for (int x = candidate.minX(); x <= candidate.maxX() && !blocked; x++)
                        for (int z = candidate.minZ(); z <= candidate.maxZ(); z++) {
                            if (fixed.contains(BlockPos.asLong(x,0,z)) || map.heightAt(x,z) != anchor.pos().getY()-1
                                    || !map.surfaceStateAt(x,z).getFluidState().isEmpty()
                                    || map.roads().pavementY(x,z) != GensokyoMapData.NO_SURFACE) { blocked=true; break; }
                        }
                    if (blocked) continue;
                    if (house.template().getPath().endsWith("human_village_boat_house")) {
                        // A template's own water trough is not evidence of a riverbank.
                        var outlet = StructureTemplate.transform(new BlockPos(template.getSize().getX()/2, 0,
                                template.getSize().getZ()+1), Mirror.NONE, Rotation.valueOf(house.rotation()), BlockPos.ZERO)
                                .offset(house.pos()).offset(offset);
                        if (map.surfaceStateAt(outlet.getX(), outlet.getZ()).getFluidState().isEmpty()) continue;
                    }
                    var candidateHouse = new GensokyoMapData.Anchor(house.id(), "template", house.template(), null,
                            house.pos().offset(offset), house.rotation(), "NONE", 1, 1);
                    int score = GensokyoVillageRenewal.preference(house.template(), candidateHouse.pos(), result);
                    if (score > bestScore) {
                        selected = candidateHouse;
                        selectedBox = candidate;
                        bestScore = score;
                    }
                    break;
                }
            }
            if (selected == null) throw new IllegalStateException("Could not pack village frontage: " + anchor.id());
            result.add(selected);
            placed.add(selectedBox);
        }
        var courtyard = GensokyoVillageBlock.arrange(level, map, result, fixed, worldSeed);
        var infill = GensokyoVillageInfill.arrange(level, map, courtyard, fixed, worldSeed);
        var quarter=GensokyoVillageQuarter.arrange(level, map, infill, fixed, worldSeed);
        var edges=GensokyoVillageInfill.completeQuarterEdges(level,map,quarter,fixed,worldSeed);
        return GensokyoVillageStreetPacking.arrange(level,map,edges,fixed,worldSeed);
    }

    static Set<Long> fixedColumns(ServerLevel level, List<GensokyoMapData.Anchor> anchors, GensokyoMapData map) {
        Set<Long> result = new HashSet<>();
        for (var anchor : anchors) {
            if (anchor.template() == null || !anchor.id().getPath().startsWith("human_village_")) continue;
            var template = level.getStructureManager().getOrCreate(anchor.template());
            var rotation = Rotation.valueOf(anchor.rotation().toUpperCase(Locale.ROOT));
            var mirror = Mirror.valueOf(anchor.mirror().toUpperCase(Locale.ROOT));
            if (GensokyoVillageRenewal.fullProtectedPlot(anchor)) {
                var box = template.getBoundingBox(new StructurePlaceSettings().setRotation(rotation).setMirror(mirror), anchor.pos());
                for (int x = box.minX(); x <= box.maxX(); x++)
                    for (int z = box.minZ(); z <= box.maxZ(); z++) result.add(BlockPos.asLong(x, 0, z));
            }
            var palettes = ((StructureTemplateAccessor) template).reverie$getPalettes();
            if (palettes.isEmpty()) continue;
            for (var info : palettes.getFirst().blocks()) {
                if (info.state().isAir()) continue;
                var p = StructureTemplate.transform(info.pos(), mirror, rotation, BlockPos.ZERO).offset(anchor.pos());
                if (p.getY() > map.heightAt(p.getX(),p.getZ())) result.add(BlockPos.asLong(p.getX(),0,p.getZ()));
            }
        }
        return result;
    }

    static GensokyoMapData.Anchor choose(ServerLevel level, GensokyoMapData.Anchor anchor, long seed) {
        var generator = level.getChunkSource().getGenerator();
        var key = ResourceKey.create(Registries.TEMPLATE_POOL, anchor.structure());
        var pool = level.registryAccess().lookupOrThrow(Registries.TEMPLATE_POOL).getOrThrow(key);
        Rotation facing = Rotation.valueOf(anchor.rotation().toUpperCase(Locale.ROOT));
        Structure.GenerationContext context = null;
        for (int attempt = 0; attempt < 256; attempt++) {
            long candidate = seed + attempt * 0x9E3779B97F4A7C15L;
            var probe = new Structure.GenerationContext(level.registryAccess(), generator, generator.getBiomeSource(),
                    level.getChunkSource().randomState(), level.getStructureManager(), candidate, ChunkPos.containing(anchor.pos()), level, biome -> true);
            if (Rotation.getRandom(probe.random()) == facing) {
                context = new Structure.GenerationContext(level.registryAccess(), generator, generator.getBiomeSource(),
                        level.getChunkSource().randomState(), level.getStructureManager(), candidate, ChunkPos.containing(anchor.pos()), level, biome -> true);
                break;
            }
        }
        if (context == null) throw new IllegalStateException("Could not select fixed jigsaw facing: " + anchor.id());
        // All instances on a server share the manager's templates. Vanilla lazily fills the
        // unsynchronized Palette.blocks cache during both addPieces and getPiecesBuilder.
        synchronized (level.getStructureManager()) {
            var stub = JigsawPlacement.addPieces(context, pool, Optional.empty(), 1, anchor.pos().above(), false,
                    Optional.empty(), new JigsawStructure.MaxDistance(64), PoolAliasLookup.EMPTY,
                    JigsawStructure.DEFAULT_DIMENSION_PADDING, JigsawStructure.DEFAULT_LIQUID_SETTINGS)
                    .orElseThrow(() -> new IllegalStateException("Missing jigsaw start: " + anchor.id()));
            var pieces = stub.getPiecesBuilder().build().pieces();
            if (pieces.size() != 2) throw new IllegalStateException("Expected socket and building: " + anchor.id());
            var piece = (PoolElementStructurePiece) pieces.get(1);
            if (!(piece.getElement() instanceof SinglePoolElement single)) throw new IllegalStateException("Village pool requires a single template");
            return new GensokyoMapData.Anchor(anchor.id(), "template", single.getTemplateLocation(), null,
                    piece.getPosition(), piece.getRotation().name(), "NONE", 1, 1);
        }
    }

    public static BoundingBox envelope(GensokyoMapData.Anchor anchor, HumanVillagePools.Lot lot) {
        var rotation = Rotation.valueOf(anchor.rotation().toUpperCase(Locale.ROOT));
        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, minZ = Integer.MAX_VALUE, maxZ = Integer.MIN_VALUE;
        for (int x : new int[]{lot.minX(), lot.maxX()}) for (int z : new int[]{1, lot.depth()}) {
            var p = StructureTemplate.transform(new BlockPos(x, 0, z), Mirror.NONE, rotation, BlockPos.ZERO).offset(anchor.pos());
            minX = Math.min(minX, p.getX()); maxX = Math.max(maxX, p.getX()); minZ = Math.min(minZ, p.getZ()); maxZ = Math.max(maxZ, p.getZ());
        }
        return new BoundingBox(minX, anchor.pos().getY()-1, minZ, maxX, anchor.pos().getY()+48, maxZ);
    }
}
