package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.mixin.accessor.StructureTemplateAccessor;
import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.world.settlement.tengu.StreetLamp;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import cc.thonly.reverie_dreams.registry.content.block.RDJapaneseLivingBlocks;
import cc.thonly.reverie_dreams.world.gensokyo.adventure.ScarletAdventure;
import cc.thonly.reverie_dreams.world.gensokyo.adventure.ScarletDisplayRewards;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapInstallState;
import cc.thonly.reverie_dreams.world.gensokyo.update.StructureBlueprint;
import cc.thonly.reverie_dreams.world.gensokyo.update.StructureRevision;
import cc.thonly.reverie_dreams.world.gensokyo.update.StructureUpdateService;
import cc.thonly.reverie_dreams.world.gensokyo.update.StructureUpdateTargets;
import com.google.common.hash.Hashing;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.BlockAttachedEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Fixed authored blocks finish in FEATURES, before lighting/FULL/client publication.
 */
public final class GensokyoStructureGeneration implements StructureUpdateTargets {
    private static final Identifier SCARLET_MANSION_TEMPLATE = Identifier.parse("reverie_dreams:gensokyo/scarlet_devil_mansion");
    private static final Set<String> VILLAGE_PUBLIC_INFRASTRUCTURE = Set.of(
            "gensokyo/human_village_public_realm", "gensokyo/human_village_waterfront_realm",
            "gensokyo/human_village_wall", "gensokyo/human_village_canalworks",
            "gensokyo/human_village_bridge", "gensokyo/human_village_gate",
            "gensokyo/human_village_dock_landing", "gensokyo/human_village_dragon_statue");
    private final ServerLevel level;
    private final List<Plan> plans = new ArrayList<>();
    private final GensokyoMapData mapData;
    private GensokyoChunkIndex<Plan> chunkPlans;
    private final ArrayDeque<Finalization> finalization = new ArrayDeque<>();
    private final Map<Plan, Integer> unfinished = new IdentityHashMap<>();
    private final Map<TemplateKey, TemplateBlocks> templateBlocks = new ConcurrentHashMap<>();
    private record Finalization(Plan plan, int x, int z) {}
    private final Map<TemplateKey, Integer> templateUseCounts = new HashMap<>();
    private record TemplateKey(Identifier id, String revision, float scale, Mirror mirror, Rotation rotation) {}
    private record TemplateBlocks(List<StructureTemplate.StructureBlockInfo> blocks,
                                  List<StructureTemplate.StructureEntityInfo> entities) {}
    private GensokyoVillageDecorations villageDecorations;
    private GensokyoVillageDryingYard dryingYard;
    private GensokyoFarmlands farmlands;
    private ScarletAdventure adventure;
    private StructureUpdateService updates;

    public StructureUpdateService updates() {
        if (updates == null)
            updates = new StructureUpdateService(level, this);
        return updates;
    }

    public CompletableFuture<StructureBlueprint> blueprint(Identifier id) {
        Plan plan = plans.stream().filter(p -> p.anchor.id().equals(id)).findFirst().orElseThrow(() -> new IllegalArgumentException("Unknown structure landmark: " + id));
        return plan.prepare().thenApply(plan::blueprint);
    }

    public Optional<CompletableFuture<StructureBlueprint>> preparedBlueprint(Identifier id) {
        Plan plan = plans.stream().filter(p -> p.anchor.id().equals(id)).findFirst().orElseThrow();
        var preparation = plan.prepared;
        return preparation == null ? Optional.empty() : Optional.of(preparation.future().thenApply(plan::blueprint));
    }

    public boolean hasLegacyBlocks(Identifier id) {
        Plan plan = plans.stream().filter(p -> p.anchor.id().equals(id)).findFirst().orElseThrow();
        for (int x = plan.bounds.minX() >> 4; x <= plan.bounds.maxX() >> 4; x++)
            for (int z = plan.bounds.minZ() >> 4; z <= plan.bounds.maxZ() >> 4; z++) {
                var chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk != null && GensokyoStructureChunkState.has(chunk, plan.blocksKey()))
                    return true;
            }
        return false;
    }

    public boolean freshRevision(Identifier id) {
        Plan plan = plans.stream().filter(p -> p.anchor.id().equals(id)).findFirst().orElseThrow();
        var preparation = plan.prepared;
        if (preparation == null || !preparation.future().isDone() || preparation.future().isCompletedExceptionally())
            return false;
        for (long key : preparation.future().join().keySet()) {
            var chunk = level.getChunkSource().getChunkNow((int) key, (int) (key >> 32));
            if (chunk == null || !GensokyoStructureChunkState.has(chunk, plan.revision.marker(id.toString())))
                return false;
        }
        return true;
    }

    public void markUpdated(Identifier id, StructureBlueprint revision) {
        Plan plan = plans.stream().filter(p -> p.anchor.id().equals(id)).findFirst().orElseThrow();
        Set<Long> affected = new HashSet<>();
        if (revision != null)
            affected.addAll(revision.chunks().keySet());
        else
            for (int x = plan.bounds.minX() >> 4; x <= plan.bounds.maxX() >> 4; x++)
                for (int z = plan.bounds.minZ() >> 4; z <= plan.bounds.maxZ() >> 4; z++)
                    affected.add(chunkKey(x, z));
        for (long key : affected) {
            var c = level.getChunkSource().getChunkNow((int) key, (int) (key >> 32));
            if (c != null) {
                if (revision == null) {
                    GensokyoStructureChunkState.markers(c).remove(plan.blocksKey());
                    GensokyoStructureChunkState.markers(c).remove(plan.entitiesKey());
                    c.markUnsaved();
                } else {
                    GensokyoStructureChunkState.mark(c, plan.blocksKey());
                    GensokyoStructureChunkState.mark(c, plan.entitiesKey());
                }
            }
        }
        resetFinalization();
    }

    public void tickAdventure() {
        if (adventure == null)
            adventure = new ScarletAdventure(level, mapData);
        if (!updates().paused("reverie_dreams:scarlet_devil_mansion"))
            adventure.tick();
    }

    public void adventureDeath(LivingEntity entity) {
        if (adventure != null)
            adventure.death(entity);
    }

    public boolean readyForAdventure(BlockPos pos, boolean needsNeighborSupport) {
        int chunkX = pos.getX() >> 4, chunkZ = pos.getZ() >> 4;
        LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
        if (chunk == null || !level.areEntitiesLoaded(chunk.getPos().pack()))
            return false;
        for (Plan plan : chunkPlans.at(chunkX, chunkZ)) {
            if (plan.bounds.isInside(pos) && GensokyoStructureChunkState.has(chunk, plan.blocksKey()))
                return !needsNeighborSupport || neighborsReady(plan, chunkX, chunkZ);
        }
        return false;
    }

    public GensokyoStructureGeneration(ServerLevel level, GensokyoMapData map) {
        this.level = level;
        this.mapData = map;
        for (var anchor : map.anchors())
            if ("template".equalsIgnoreCase(anchor.type()) && anchor.template() != null)
                plans.add(new Plan(anchor));
        var houses = GensokyoVillageJigsaw.resolve(level, map.anchors());
        for (var anchor : houses)
            plans.add(new Plan(anchor));
        villageDecorations = new GensokyoVillageDecorations(level, map, houses, bounds());
        farmlands = new GensokyoFarmlands(level, map, bounds().values());
        for (var anchor : farmlands.anchors()) plans.add(new Plan(anchor));
        dryingYard = new GensokyoVillageDryingYard(level, map, bounds(), farmlands);
        templateUseCounts.clear();
        for (Plan plan : plans) templateUseCounts.merge(plan.templateKey(), 1, Integer::sum);
        chunkPlans = new GensokyoChunkIndex<>(plans, plan -> plan.bounds);
        resetFinalization();
    }

    public boolean reserved(BlockPos pos) {
        if (dryingYard != null && dryingYard.reserved(pos)) return true;
        if(GensokyoOldHellTerrain.reserved(mapData,pos)) return true;
        if(farmlands!=null && farmlands.reserved(pos)) return true;
        if(villageDecorations!=null && villageDecorations.reserved(pos)) return true;
        for (Plan p : chunkPlans.at(pos.getX() >> 4, pos.getZ() >> 4))
            if (p.bounds.isInside(pos))
                return true;
        return false;
    }

    /** Query a single transformed footprint without rebuilding the entire catalogue's bounds. */
    public Optional<BoundingBox> boundsInColumn(Identifier anchorId, int x, int z) {
        for (Plan plan : chunkPlans.at(x >> 4, z >> 4))
            if (plan.anchor.id().equals(anchorId) && plan.bounds.intersects(x, z, x, z))
                return Optional.of(plan.bounds);
        return Optional.empty();
    }

    public boolean humanResidenceAt(BlockPos pos) {
        return humanResidence(pos).isPresent();
    }

    public Optional<GensokyoMapData.Anchor> humanResidence(BlockPos pos) {
        for (Plan plan : chunkPlans.at(pos.getX() >> 4, pos.getZ() >> 4))
            if (plan.humanResidence() && plan.bounds.isInside(pos)) return Optional.of(plan.anchor);
        return Optional.empty();
    }

    public Map<BlockPos, BlockPos> marketPosts() {
        if (villageDecorations == null || villageDecorations.frontages() == null) return Map.of();
        return villageDecorations.marketPosts();
    }

    public Map<BlockPos, BlockPos> villageVisits() {
        return villageDecorations == null ? Map.of() : villageDecorations.visits();
    }

    public List<GensokyoVillageCourtyards.Site> villageCourtyards(){return villageDecorations==null?List.of():villageDecorations.courtyards();}
    public List<GensokyoVillageLivestock.Site> villageLivestock(){return villageDecorations==null?List.of():villageDecorations.livestock();}
    public void tickLivestock(){if(villageDecorations!=null)villageDecorations.tickLivestock();}
    public void tickTenguSettlementResidents() { TenguSettlementResidents.tick(level, mapData); }
    public boolean livestockPenAt(BlockPos p){return villageDecorations!=null&&villageDecorations.livestockPenAt(p);}
    public void livestockDoorOpened(BlockPos p){if(villageDecorations!=null)villageDecorations.livestockDoorOpened(p);}
    public List<GensokyoVillageWallMarkets.Site> villageWallMarkets(){return villageDecorations==null?List.of():villageDecorations.wallMarkets();}
    public Map<BlockPos,BlockPos> householdVisits(BlockPos bed){return villageDecorations==null?Map.of():villageDecorations.householdVisits(bed);}

    public List<GensokyoVillageCommons.Site> villageCommons() {
        return villageDecorations == null ? List.of() : villageDecorations.commons();
    }

    /** Read-only planned pole positions; generation still verifies each entire fixture before writing. */
    public List<BlockPos> villageStreetlights() {
        return villageDecorations == null ? List.of() : villageDecorations.streetlights();
    }

    public List<GensokyoFarmField> humanFarmFields() {
        return farmlands == null ? List.of() : farmlands.farmFields();
    }

    public Optional<GensokyoFarmField> humanFarmField(int parcel) {
        return this.humanFarmFields().stream().filter(field -> field.parcel() == parcel).findFirst();
    }

    public boolean humanFarmFieldAt(BlockPos pos, int parcel) {
        return farmlands != null && farmlands.isField(pos, parcel);
    }

    public List<BlockPos> humanFarmWorkPositions(int parcel, BlockPos around, int radius) {
        return farmlands == null ? List.of() : farmlands.fieldWorkPositions(parcel, around, radius);
    }

    public List<BlockPos> humanFarmWorkAreas(int parcel) {
        return farmlands == null ? List.of() : farmlands.fieldWorkAreas(parcel);
    }

    public boolean fixedHumanBuildingAt(BlockPos pos) {
        for (Plan plan : chunkPlans.at(pos.getX() >> 4, pos.getZ() >> 4))
            if (plan.anchor.id().getNamespace().equals("reverie_dreams")
                    && plan.anchor.id().getPath().startsWith("human_village_")
                    && !VILLAGE_PUBLIC_INFRASTRUCTURE.contains(plan.anchor.template().getPath())
                    && !plan.humanResidence() && plan.bounds.isInside(pos)) return true;
        return false;
    }

    public void generate(ChunkAccess chunk) {
        farmlands.generate(chunk);
        for (Plan plan : chunkPlans.at(chunk.getPos().x(), chunk.getPos().z())) {
            if (!plan.intersects(chunk.getPos()) || GensokyoStructureChunkState.has(chunk, plan.blocksKey()))
                continue;
            // Complete queued preparation on this worker before FEATURES finishes.
            // Never publish an incomplete building or repaint a loaded legacy chunk.
            Piece piece = plan.preparation().join().get(chunk.getPos().pack());
            if (piece != null)
                piece.write(chunk, false, RopewayEngineHouse.applies(mapData.id(), plan.anchor));
            GensokyoStructureChunkState.mark(chunk, plan.blocksKey());
            GensokyoStructureChunkState.mark(chunk, plan.revision.marker(plan.anchor.id().toString()));
        }
        villageDecorations.generate(chunk);
        dryingYard.generate(chunk);
    }

    /**
     * Main-thread decoration pass. Never loads a chunk, and never writes its structural blocks.
     */
    private void resetFinalization() {
        finalization.clear();
        unfinished.clear();
        for (Plan plan : plans) {
            int count = 0;
            for (int x = plan.bounds.minX() >> 4; x <= plan.bounds.maxX() >> 4; x++)
                for (int z = plan.bounds.minZ() >> 4; z <= plan.bounds.maxZ() >> 4; z++) {
                    finalization.addLast(new Finalization(plan, x, z));
                    count++;
                }
            unfinished.put(plan, count);
        }
    }

    public boolean finishReady(long deadline) {
        // Each deferred chunk is visited at most once per call; keep progress across ticks.
        int residentAttempts = 0;
        int remaining = finalization.size();
        while (remaining-- > 0 && System.nanoTime() < deadline) {
            Finalization task = finalization.removeFirst();
            Plan plan = task.plan();
            LevelChunk chunk = level.getChunkSource().getChunkNow(task.x(), task.z());
            boolean done = false;
            if (!updates().paused(plan.anchor.id().toString()) && chunk != null
                    && GensokyoStructureChunkState.has(chunk, plan.blocksKey())) {
                boolean decorationsDone = GensokyoStructureChunkState.has(chunk, plan.entitiesKey());
                boolean residentsDone = !plan.humanResidence() || GensokyoStructureChunkState.has(chunk, plan.residentsKey());
                done = decorationsDone && residentsDone;
                if (!done && neighborsReady(plan, task.x(), task.z())) {
                    var future = plan.prepare();
                    if (future.isDone()) {
                        Piece piece = future.join().get(chunk.getPos().pack());
                        if (!decorationsDone) {
                            decorationsDone = piece == null || piece.spawnEntities(level, plan);
                            if (decorationsDone) GensokyoStructureChunkState.mark(chunk, plan.entitiesKey());
                        }
                        if (!residentsDone && decorationsDone && plan.residenceRevisionReady()) {
                            residentsDone = true;
                            if (piece != null) for (var bed : piece.beds) {
                                if (HumanResidenceSpawns.done(chunk, bed)) continue;
                                if (level.getGameTime() < plan.residentRetryAt.getOrDefault(bed.head(), 0L)) { residentsDone = false; continue; }
                                if (residentAttempts >= 4 || System.nanoTime() >= deadline) { residentsDone = false; break; }
                                residentAttempts++;
                                if (!HumanResidenceSpawns.place(level, chunk, bed)) {
                                    residentsDone = false;
                                    plan.residentRetryAt.put(bed.head(), level.getGameTime() + 100);
                                } else plan.residentRetryAt.remove(bed.head());
                            }
                            if (residentsDone) GensokyoStructureChunkState.mark(chunk, plan.residentsKey());
                        }
                        done = decorationsDone && residentsDone;
                    }
                }
            }
            if (!done) finalization.addLast(task);
            else if (unfinished.compute(plan, (ignored, count) -> count - 1) == 0)
                level.getDataStorage().computeIfAbsent(GensokyoMapInstallState.TYPE)
                        .markInstalled(plan.anchor.id().toString());
        }
        return finalization.isEmpty();
    }

    private boolean neighborsReady(Plan plan, int cx, int cz) {
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                LevelChunk neighbor = level.getChunkSource().getChunkNow(cx + dx, cz + dz);
                if (neighbor == null || !level.areEntitiesLoaded(neighbor.getPos().pack()))
                    return false;
                for (Plan other : chunkPlans.at(cx + dx, cz + dz))
                    if (other.intersects(neighbor.getPos()) && !GensokyoStructureChunkState.has(neighbor, other.blocksKey()))
                        return false;
            }
        return true;
    }

    /**
     * Explicit repair of loaded legacy chunks. Normal loading never repaints an edited old building.
     */
    public List<Identifier> anchors() {
        return plans.stream().map(p -> p.anchor.id()).toList();
    }

    public Map<Identifier, BoundingBox> bounds() {
        Map<Identifier, BoundingBox> result = new HashMap<>();
        for (Plan p : plans)
            result.put(p.anchor.id(), p.bounds);
        return Map.copyOf(result);
    }

    public void reloadCatalogue() {
        templateBlocks.clear();
        plans.clear();
        for (var anchor : mapData.anchors())
            if ("template".equalsIgnoreCase(anchor.type()) && anchor.template() != null)
                plans.add(new Plan(anchor));
        var houses = GensokyoVillageJigsaw.resolve(level, mapData.anchors());
        for (var anchor : houses)
            plans.add(new Plan(anchor));
        villageDecorations = new GensokyoVillageDecorations(level, mapData, houses, bounds());
        farmlands = new GensokyoFarmlands(level, mapData, bounds().values());
        for (var anchor : farmlands.anchors()) plans.add(new Plan(anchor));
        dryingYard = new GensokyoVillageDryingYard(level, mapData, bounds(), farmlands);
        templateUseCounts.clear();
        for (Plan plan : plans) templateUseCounts.merge(plan.templateKey(), 1, Integer::sum);
        chunkPlans = new GensokyoChunkIndex<>(plans, plan -> plan.bounds);
        resetFinalization();
        adventure = null;
    }

    private final class Plan {
        final GensokyoMapData.Anchor anchor;
        final Mirror mirror;
        final Rotation rotation;
        final BoundingBox bounds;
        final String key;
        final StructureRevision revision;
        private volatile GensokyoPreparation<Map<Long, Piece>> prepared;

        Plan(GensokyoMapData.Anchor anchor) {
            this.anchor = anchor;
            mirror = parseMirror(anchor.mirror());
            rotation = parseRotation(anchor.rotation());
            int[] size = metadataSize(anchor.template());
            if (size == null) {
                var template = level.getStructureManager().get(anchor.template()).orElseThrow(() -> new IllegalStateException("Missing fixed template " + anchor.template()));
                size = new int[]{template.getSize().getX(), template.getSize().getY(), template.getSize().getZ()};
            }
            float scale = Math.max(.25f, Math.min(4f, anchor.scale()));
            double effective = Math.abs(scale - 1) < 1e-5 ? 1 : Math.min(scale, Math.max(.1, Math.cbrt(1_500_000.0 / ((long) size[0] * size[1] * size[2]))));
            for (int k = 0; k < 3; k++)
                size[k] = Math.max(1, (int) Math.round(size[k] * effective));
            int x0 = Integer.MAX_VALUE, y0 = Integer.MAX_VALUE, z0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, y1 = Integer.MIN_VALUE, z1 = Integer.MIN_VALUE;
            for (int x : new int[]{0, size[0] - 1})
                for (int y : new int[]{0, size[1] - 1})
                    for (int z : new int[]{0, size[2] - 1}) {
                        BlockPos p = transform(new BlockPos(x, y, z));
                        x0 = Math.min(x0, p.getX());
                        x1 = Math.max(x1, p.getX());
                        y0 = Math.min(y0, p.getY());
                        y1 = Math.max(y1, p.getY());
                        z0 = Math.min(z0, p.getZ());
                        z1 = Math.max(z1, p.getZ());
                    }
            bounds = new BoundingBox(x0, y0, z0, x1, y1, z1);
            key = "fixed-v2:" + UUID.nameUUIDFromBytes((anchor.id() + "|" + anchor.template() + "|" + anchor.pos() + "|" + rotation + "|" + mirror + "|" + scale + "|" + anchor.integrity()).getBytes(StandardCharsets.UTF_8));
            var sourceRevision = StructureRevision.load(level, anchor.template());
            String hash = Hashing.sha256().hashString(sourceRevision.hash() + "|" + key, StandardCharsets.UTF_8).toString();
            revision = new StructureRevision(sourceRevision.version(), hash, sourceRevision.metadata());
        }

        StructureBlueprint blueprint(Map<Long, Piece> pieces) {
            Map<Long, StructureBlueprint.Slice> chunks = new LinkedHashMap<>();
            List<StructureBlueprint.Actor> actors = new ArrayList<>();
            for (var entry : pieces.entrySet()) {
                Piece p = entry.getValue();
                chunks.put(entry.getKey(), new StructureBlueprint.Slice(p.positions, p.states, p.blockEntities, p.terrainRepairs));
                for (Decoration d : p.entities) {
                    CompoundTag tag = d.tag.copy();
                    tag.putString("reverie_structure_rotation", rotation.name());
                    tag.putString("reverie_structure_mirror", mirror.name());
                    actors.add(new StructureBlueprint.Actor(d.id, d.kind, d.pos, tag, d.uuid, d.legacyUuid));
                }
            }
            Map<String, BlockPos> points = new HashMap<>(ScarletAdventure.maintenancePoints(level, anchor));
            for (var point : revision.metadata().functionPoints()) {
                points.put(point.id(), transform(point.pos()));
            }
            return new StructureBlueprint(anchor.id().toString(), revision.version(), revision.hash(), bounds, Map.copyOf(chunks), List.copyOf(actors), Map.copyOf(points));
        }

        BlockPos transform(BlockPos local) {
            return StructureTemplate.transform(local, mirror, rotation, BlockPos.ZERO).offset(anchor.pos());
        }

        Vec3 transform(Vec3 local) {
            return StructureTemplate.transform(local, mirror, rotation, BlockPos.ZERO).add(anchor.pos().getX(), anchor.pos().getY(), anchor.pos().getZ());
        }

        String blocksKey() {
            return key + ":blocks";
        }

        StructureUpdateService updates() {
            return GensokyoStructureGeneration.this.updates();
        }

        String entitiesKey() {
            return key + ":entities";
        }

        boolean humanResidence() {
            return HumanResidenceSpawns.allowsResidence(anchor);
        }

        final Map<BlockPos, Long> residentRetryAt = new HashMap<>();

        String residentsKey() {
            // Revisit new blueprint beds, retaining the independent per-bed death/move markers.
            return key + (HumanResidenceSpawns.isFarmhouse(anchor)
                    ? ":farm_household_residents_v1:" + revision.hash() + ":children_v1" : ":human_residents_v1:children_v1");
        }

        /** Do not consume the new beds' permanent population markers in legacy carpet-only rooms. */
        boolean residenceRevisionReady() {
            // Uses actual blueprint slices, including both sides of a cross-chunk bed.
            return !HumanResidenceSpawns.isFarmhouse(anchor)
                    || GensokyoStructureGeneration.this.freshRevision(anchor.id());
        }

        boolean supportsReady(Entity entity) {
            AABB box = entity.getBoundingBox().inflate(1);
            for (int cx = ((int) Math.floor(box.minX)) >> 4; cx <= ((int) Math.floor(box.maxX)) >> 4; cx++)
                for (int cz = ((int) Math.floor(box.minZ)) >> 4; cz <= ((int) Math.floor(box.maxZ)) >> 4; cz++) {
                    LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                    if (chunk == null)
                        return false;
                    for (Plan other : chunkPlans.at(cx, cz))
                        if (other.intersects(chunk.getPos()) && !GensokyoStructureChunkState.has(chunk, other.blocksKey()))
                            return false;
                }
            return true;
        }

        boolean intersects(ChunkPos c) {
            return c.getMinBlockX() <= bounds.maxX() && c.getMaxBlockX() >= bounds.minX() && c.getMinBlockZ() <= bounds.maxZ() && c.getMaxBlockZ() >= bounds.minZ();
        }

        GensokyoPreparation<Map<Long, Piece>> preparation() {
            var preparation = prepared;
            if (preparation != null)
                return preparation;
            synchronized (this) {
                if (prepared == null)
                    prepared = new GensokyoPreparation<>(this::compile);
                return prepared;
            }
        }

        CompletableFuture<Map<Long, Piece>> prepare() {
            return preparation().start(Util.backgroundExecutor().forName("gensokyo_structure"));
        }

        private TemplateKey templateKey() {
            return new TemplateKey(anchor.template(), revision.metadata().contentSha256(), anchor.scale(), mirror, rotation);
        }

        Map<Long, Piece> compile() {
            TemplateKey templateKey = templateKey();
            TemplateBlocks base = templateUseCounts.getOrDefault(templateKey, 0) > 1
                    ? templateBlocks.computeIfAbsent(templateKey, ignored -> compileTemplate()) : compileTemplate();
            Map<Long, Builder> builders = new HashMap<>();
            var addedChests = ScarletAdventure.newTreasurePositions(level, anchor);
            for (var info : base.blocks()) {
                BlockPos pos = info.pos().offset(anchor.pos());
                if (anchor.integrity() < 1 && RandomSource.create(Mth.getSeed(pos) ^ level.getSeed()).nextFloat() > anchor.integrity())
                    continue;
                long chunk = chunkKey(pos.getX() >> 4, pos.getZ() >> 4);
                Builder builder = builders.computeIfAbsent(chunk, k -> new Builder());
                int packed = (pos.getY() << 8) | ((pos.getZ() & 15) << 4) | (pos.getX() & 15);
                builder.positions.add(packed);
                CompoundTag sourceTag = info.nbt();
                BlockState state = addedChests.contains(pos) ? Blocks.CHEST.defaultBlockState().mirror(mirror).rotate(rotation) : info.state();
                builder.states.add(state);
                if (addedChests.contains(pos)) {
                    sourceTag = new CompoundTag();
                    sourceTag.putString("id", "minecraft:chest");
                }
                if (sourceTag != null) {
                    CompoundTag tag = sourceTag.copy();
                    tag.putInt("x", pos.getX()); tag.putInt("y", pos.getY()); tag.putInt("z", pos.getZ());
                    builder.blockEntities.put(packed, tag);
                }
            }
            addExteriorTerrainRepairs(builders);
            for (var bed : HumanResidenceSpawns.beds(anchor, base.blocks())) {
                builders.computeIfAbsent(chunkKey(bed.head().getX() >> 4, bed.head().getZ() >> 4), k -> new Builder()).beds.add(bed);
            }
            boolean scarletMansion = anchor.template().equals(SCARLET_MANSION_TEMPLATE);
            int index = 0;
            for (var source : base.entities()) {
                Vec3 pos = transform(source.pos);
                BlockPos blockPos = transform(source.blockPos);
                CompoundTag tag = source.nbt.copy();
                ListTag coordinates = new ListTag();
                coordinates.add(DoubleTag.valueOf(pos.x));
                coordinates.add(DoubleTag.valueOf(pos.y));
                coordinates.add(DoubleTag.valueOf(pos.z));
                tag.put("Pos", coordinates);
                tag.putIntArray("block_pos", new int[]{blockPos.getX(), blockPos.getY(), blockPos.getZ()});
                tag.putInt("TileX", blockPos.getX());
                tag.putInt("TileY", blockPos.getY());
                tag.putInt("TileZ", blockPos.getZ());
                UUID legacyId = UUID.nameUUIDFromBytes((level.getSeed() + "|" + key + "|entity|" + index++).getBytes(StandardCharsets.UTF_8));
                tag.remove("UUID");
                String actorId = tag.getStringOr("reverie_structure_id", "");
                if (actorId.isBlank())
                    throw new IllegalStateException("Structure entity missing stable ID");
                if (scarletMansion) {
                    ScarletDisplayRewards.configure(tag, actorId, level.getSeed() ^ actorId.hashCode());
                }
                UUID id = UUID.nameUUIDFromBytes((level.getSeed() + "|" + level.dimension().identifier() + "|" + anchor.id() + "|actor|" + actorId).getBytes(StandardCharsets.UTF_8));
                builders.computeIfAbsent(chunkKey(blockPos.getX() >> 4, blockPos.getZ() >> 4), k -> new Builder()).entities.add(new Decoration(pos, tag, id, legacyId, actorId, tag.getStringOr("reverie_structure_kind", "decoration")));
            }
            Map<Long, Piece> result = new HashMap<>();
            builders.forEach((chunk, b) -> result.put(chunk, new Piece(chunk, b.positions.toIntArray(), b.states.toArray(BlockState[]::new),
                    Map.copyOf(b.blockEntities), List.copyOf(b.entities), Set.copyOf(b.terrainRepairs), List.copyOf(b.beds))));
            // The compact per-chunk representation owns copied NBT; retain no giant template object.
            return Map.copyOf(result);
        }

        private TemplateBlocks compileTemplate() {
            var manager = level.getStructureManager();
            var template = manager.get(anchor.template()).orElseThrow(() -> new IllegalStateException("Missing fixed template " + anchor.template()));
            if (Math.abs(anchor.scale() - 1) > 1e-5) template = GensokyoMapInstaller.scaledTemplate(level, template, anchor.scale());
            if (template == null) throw new IllegalStateException("Could not scale fixed template " + anchor.template());
            var access = (StructureTemplateAccessor) (Object) template;
            if (access.reverie$getPalettes().size() != 1) throw new IllegalStateException("Fixed templates require a deterministic single palette");
            var blocks = new ArrayList<StructureTemplate.StructureBlockInfo>();
            var states = new IdentityHashMap<BlockState, BlockState>();
            for (var info : access.reverie$getPalettes().getFirst().blocks()) {
                BlockState state = info.state();
                CompoundTag tag = info.nbt();
                if (tag == null && anchor.scale() == 1 && anchor.template().getPath().startsWith("gensokyo/tengu_"))
                    state = TenguWorkshops.bench(anchor.template(), info.pos(), state);
                if (state.is(Blocks.JIGSAW)) {
                    if (tag == null) throw new IllegalStateException("Jigsaw without final_state: " + anchor.template());
                    try {
                        state = BlockStateParser.parseForBlock(
                                level.registryAccess().lookupOrThrow(Registries.BLOCK),
                                tag.getStringOr("final_state", "minecraft:air"), false).blockState();
                    } catch (CommandSyntaxException failure) {
                        throw new IllegalStateException("Invalid jigsaw final_state in " + anchor.template(), failure);
                    }
                    tag = null;
                }
                blocks.add(new StructureTemplate.StructureBlockInfo(
                        StructureTemplate.transform(info.pos(), mirror, rotation, BlockPos.ZERO),
                        states.computeIfAbsent(state, value -> value.mirror(mirror).rotate(rotation)), tag == null ? null : tag.copy()));
            }
            if (anchor.scale() == 1 && anchor.template().equals(ReverieDreams.id("gensokyo/tengu_press"))) {
                // Hang under the exterior beam, never displace authored furniture.
                BlockPos hook = StructureTemplate.transform(new BlockPos(9, 10, 1), mirror, rotation, BlockPos.ZERO);
                if (blocks.stream().noneMatch(b -> b.pos().equals(hook))
                        && blocks.stream().anyMatch(b -> b.pos().equals(hook.above())
                        && b.state().is(Blocks.STRIPPED_DARK_OAK_LOG))) {
                    var chime = RDJapaneseLivingBlocks.WIND_CHIME.asBlock().defaultBlockState();
                    blocks.add(new StructureTemplate.StructureBlockInfo(hook, chime.mirror(mirror).rotate(rotation), null));
                }
            }
            var entities = access.reverie$getEntities().stream().map(entity ->
                    new StructureTemplate.StructureEntityInfo(entity.pos, entity.blockPos, entity.nbt.copy())).toList();
            manager.remove(anchor.template());
            return new TemplateBlocks(List.copyOf(blocks), entities);
        }

        private void addExteriorTerrainRepairs(Map<Long, Builder> builders) {
            var metadata = revision.metadata();
            if (metadata.exteriorGroundColumns().isEmpty() || Math.abs(anchor.scale() - 1) > 1e-5)
                return;
            int width = metadata.size().getX();
            int y = metadata.exteriorGroundY();
            for (var column : metadata.exteriorGroundColumns()) {
                int index = column;
                BlockPos pos = transform(new BlockPos(index % width, y, index / width));
                int x = pos.getX(), z = pos.getZ();
                if (mapData.heightAt(x, z) != pos.getY())
                    continue;
                BlockState state = mapData.surfaceStateAt(x, z);
                if (state.isAir())
                    continue;
                Builder builder = builders.computeIfAbsent(chunkKey(x >> 4, z >> 4), key -> new Builder());
                int packed = (pos.getY() << 8) | ((z & 15) << 4) | (x & 15);
                builder.positions.add(packed);
                builder.states.add(state);
                builder.terrainRepairs.add(packed);
            }
        }
    }

    private int[] metadataSize(Identifier template) {
        return BuiltInRegistryProviders.GENSOKYO_STRUCTURE_METADATA.get(template)
                .map(entry -> entry.value().size())
                .map(size -> new int[]{size.getX(), size.getY(), size.getZ()})
                .orElse(null);
    }

    private static final class Builder {
        final IntArrayList positions = new IntArrayList();
        final List<BlockState> states = new ArrayList<>();
        final Map<Integer, CompoundTag> blockEntities = new HashMap<>();
        final List<Decoration> entities = new ArrayList<>();
        final List<HumanResidenceSpawns.Bed> beds = new ArrayList<>();
        final Set<Integer> terrainRepairs = new HashSet<>();
    }

    private record Decoration(Vec3 pos, CompoundTag tag, UUID uuid, UUID legacyUuid, String id, String kind) {
    }

    private record Piece(long chunkKey, int[] positions, BlockState[] states, Map<Integer, CompoundTag> blockEntities,
                         List<Decoration> entities, Set<Integer> terrainRepairs, List<HumanResidenceSpawns.Bed> beds) {
        void write(ChunkAccess chunk, boolean repair, boolean engineHouse) {
            ChunkPos cp = chunk.getPos();
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int i = 0; i < positions.length; i++) {
                int packed = positions[i], y = packed >> 8;
                if (terrainRepairs.contains(packed))
                    continue;
                pos.set(cp.getMinBlockX() + (packed & 15), y, cp.getMinBlockZ() + ((packed >> 4) & 15));
                if (y < chunk.getMinY() || y >= chunk.getMinY() + chunk.getHeight())
                    throw new IllegalStateException("Fixed template outside dimension height");
                BlockState old = chunk.getBlockState(pos), state = states[i];
                CompoundTag nbt = blockEntities.get(packed);
                // Only adapt new terrain. The cached template and its versioned archive stay intact.
                if (engineHouse && !repair && nbt == null)
                    state = RopewayEngineHouse.fit(pos, state);
                // Keep existing containers' inventories during an explicit repair.
                if (repair && old.getBlock() == state.getBlock() && old.hasBlockEntity() && chunk.getBlockEntity(pos) != null)
                    continue;
                if (!old.equals(state)) {
                    chunk.removeBlockEntity(pos);
                    if (repair && chunk instanceof LevelChunk full)
                        full.getLevel().setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
                    else
                        chunk.setBlockState(pos, state, Block.UPDATE_NONE);
                }
                if (state.getBlock() instanceof StreetLamp && state.getValue(StreetLamp.AUTOMATIC)
                        || state.is(RDJapaneseLivingBlocks.WIND_CHIME.asBlock()))
                    StreetLamp.schedule(chunk, pos, state);
                if (nbt != null) {
                    if (repair && chunk instanceof LevelChunk full) {
                        var entity = BlockEntity.loadStatic(pos, state, nbt.copy(), full.getLevel().registryAccess());
                        if (entity == null)
                            throw new IllegalStateException("Invalid authored block entity at " + pos);
                        chunk.setBlockEntity(entity);
                    } else
                        chunk.setBlockEntityNbt(nbt.copy());
                } else if (state.hasBlockEntity() && chunk.getBlockEntity(pos) == null) {
                    // ProtoChunk stores states only; create optional defaults for rendering.
                    // Multi-block decorations may return null for their non-controller cells.
                    var entity = ((EntityBlock) state.getBlock()).newBlockEntity(pos, state);
                    if (entity != null)
                        chunk.setBlockEntity(entity);
                }
            }
            chunk.markUnsaved();
        }

        boolean spawnEntities(ServerLevel level, Plan plan) {
            boolean ready = true;
            for (Decoration data : entities) {
                Entity previous = level.getEntity(data.uuid);
                if (previous == null)
                    previous = level.getEntity(data.legacyUuid);
                if (previous != null) {
                    plan.updates().claim(plan.anchor.id().toString(), data.id, previous);
                    continue;
                }
                if (!plan.updates().maySpawn(plan.anchor.id().toString(), data.id))
                    continue;
                Optional<Entity> value = EntityType.create(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), data.tag.copy()), level, EntitySpawnReason.STRUCTURE);
                if (value.isEmpty())
                    throw new IllegalStateException("Could not deserialize fixed decoration " + data.tag.getStringOr("id", ""));
                Entity entity = value.get();
                float yaw = entity.rotate(plan.rotation);
                yaw += entity.mirror(plan.mirror) - entity.getYRot();
                // Hanging entities already use the transformed attachment block from NBT.
                // Snapping to the visual center moves multi-block paintings off that support.
                if (!(entity instanceof BlockAttachedEntity))
                    entity.snapTo(data.pos.x, data.pos.y, data.pos.z, yaw, entity.getXRot());
                entity.setYBodyRot(yaw);
                entity.setYHeadRot(yaw);
                entity.setUUID(data.uuid);
                boolean existing = level.getEntities(entity, entity.getBoundingBox().inflate(.02), e -> e.getType() == entity.getType() && e.position().distanceToSqr(entity.position()) < .0001).stream().findAny().isPresent();
                if (existing)
                    continue;
                if (entity instanceof BlockAttachedEntity attached && (!plan.supportsReady(entity) || !attached.survives())) {
                    ready = false;
                    continue;
                }
                if (entity instanceof Mob mob)
                    mob.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(data.pos)), EntitySpawnReason.STRUCTURE, null);
                level.addFreshEntityWithPassengers(entity);
                plan.updates().claim(plan.anchor.id().toString(), data.id, entity);
            }
            return ready;
        }
    }

    static Rotation parseRotation(String text) {
        try {
            return "180".equals(text) ? Rotation.CLOCKWISE_180 : Rotation.valueOf(text.toUpperCase(Locale.ROOT));
        } catch (Exception e) {
            return Rotation.NONE;
        }
    }

    private static long chunkKey(int x, int z) {
        return (x & 0xffffffffL) | ((z & 0xffffffffL) << 32);
    }

    static Mirror parseMirror(String text) {
        try {
            return Mirror.valueOf(text.toUpperCase(Locale.ROOT));
        } catch (Exception e) {
            return Mirror.NONE;
        }
    }
}
