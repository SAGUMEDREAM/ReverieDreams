package cc.thonly.reverie_dreams.world.gensokyo.gen;

import net.minecraft.world.level.block.Blocks;
import cc.thonly.reverie_dreams.registry.content.block.RDCropBlocks;
import cc.thonly.reverie_dreams.world.settlement.HumanEconomyData;
import cc.thonly.reverie_dreams.world.settlement.FarmHousehold;
import cc.thonly.reverie_dreams.world.settlement.SettlementBed;
import cc.thonly.reverie_dreams.entity.HumanEntity;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.registry.content.skin.MobSkinTypes;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Generated homes and explicitly residential authored plots. Guest beds stay unassigned. */
public final class HumanResidenceSpawns {
    private HumanResidenceSpawns() {}

    public static boolean allowsResidence(GensokyoMapData.Anchor anchor) {
        if (!anchor.id().getNamespace().equals("reverie_dreams") || anchor.template() == null
                || !anchor.template().getNamespace().equals("reverie_dreams")
                || !anchor.template().getPath().startsWith("gensokyo/human_village_")) return false;
        if (isFarmhouse(anchor)) return true;
        String id = anchor.id().getPath();
        // These landmarks retain living quarters for the households on the original plots.
        switch (id) {
            case "human_village_indigo_works", "human_village_gentouza",
                 "human_village_apothecary", "human_village_festival_square",
                 "human_village_wagasa", "human_village_bell_tower" -> {
                return anchor.template().getPath().equals("gensokyo/" + id);
            }
        }
        return id.startsWith("human_village_lot_") || id.startsWith("human_village_infill_")
                || id.startsWith("human_village_quarter_");
    }

    public static List<Bed> beds(GensokyoMapData.Anchor anchor, List<StructureTemplate.StructureBlockInfo> blocks) {
        if (!allowsResidence(anchor)) return List.of();
        var beds = beds(anchor.template(), blocks, anchor.pos());

        var family = new ArrayList<Bed>();
        for (int i=0; i<beds.size(); i++) {
            var bed=beds.get(i);
            int children = Math.floorMod(anchor.id().hashCode(), 3) == 0
                    ? (Math.floorMod(anchor.id().hashCode() >>> 8, 5) == 0 ? 2 : 1) : 0;
            var childPlan = i == 0 && children > 0 ? new HumanResidenceChildren.Plan(beds.getFirst().head(),
                    beds.stream().limit(2).map(Bed::head).toList(), children) : null;
            family.add(new Bed(bed.head(), bed.foot(), bed.facing(),
                    isFarmhouse(anchor) ? new Farmhouse(anchor.id(), anchor.pos(), i, beds.size()) : null, childPlan));
        }
        return List.copyOf(family);
    }

    public static boolean isFarmhouse(GensokyoMapData.Anchor anchor) {
        return anchor.id().getNamespace().equals("reverie_dreams")
                && anchor.id().getPath().matches("farmstead_[0-9]+")
                && anchor.template() != null && anchor.template().getNamespace().equals("reverie_dreams")
                && anchor.template().getPath().matches("gensokyo/human_village_farm_f[1-4]");
    }

    public record Farmhouse(Identifier anchor, BlockPos home, int member, int size) {}

    public static UUID residentId(long seed, Identifier dimension, BlockPos head) {
        String marker = "human_residence_v1:" + head.getX() + "," + head.getY() + "," + head.getZ();
        return UUID.nameUUIDFromBytes((seed + "|" + dimension + "|" + marker).getBytes(StandardCharsets.UTF_8));
    }

    public static boolean done(LevelChunk owner, Bed bed) {
        return GensokyoStructureChunkState.has(owner, bed.marker()) && HumanResidenceChildren.done(owner, bed);
    }

    public record Bed(BlockPos head, BlockPos foot, Direction facing, Farmhouse farmhouse, HumanResidenceChildren.Plan children) {
        public Bed(BlockPos head, BlockPos foot, Direction facing, Farmhouse farmhouse) { this(head,foot,facing,farmhouse,null); }
        public Bed(BlockPos head, BlockPos foot, Direction facing) { this(head,foot,facing,null); }
        public String marker() {
            // Independent of blueprint versions, so upgrades cannot repopulate dead/moved residents.
            return "human_residence_v1:" + head.getX() + "," + head.getY() + "," + head.getZ();
        }
        public UUID residentId(long seed, Identifier dimension) {
            return HumanResidenceSpawns.residentId(seed, dimension, head);
        }
    }

    /** Geometry inspection only; automatic placement must use the anchor overload to check plot provenance. */
    public static List<Bed> beds(Identifier template, List<StructureTemplate.StructureBlockInfo> blocks, BlockPos origin) {
        if (!template.getNamespace().equals("reverie_dreams") || !template.getPath().startsWith("gensokyo/human_village_"))
            return List.of();
        Map<BlockPos, BlockState> states = new HashMap<>();
        for (var block : blocks) if (block.state().getBlock() instanceof BedBlock) states.put(block.pos(), block.state());
        List<Bed> result = new ArrayList<>();
        for (var entry : states.entrySet()) {
            BlockState head = entry.getValue();
            if (head.getValue(BedBlock.PART) != BedPart.HEAD) continue;
            Direction facing = head.getValue(BedBlock.FACING);
            BlockPos footPos = entry.getKey().relative(facing.getOpposite());
            if (!matches(head, states.get(footPos))) continue;
            result.add(new Bed(entry.getKey().offset(origin), footPos.offset(origin), facing));
        }
        result.sort(Comparator.comparingInt((Bed b) -> b.head().getY()).thenComparingInt(b -> b.head().getZ()).thenComparingInt(b -> b.head().getX()));
        return List.copyOf(result);
    }

    static boolean matches(BlockState head, BlockState foot) {
        return foot != null && head.getBlock() instanceof BedBlock && foot.is(head.getBlock())
                && head.getValue(BedBlock.PART) == BedPart.HEAD && foot.getValue(BedBlock.PART) == BedPart.FOOT
                && head.getValue(BedBlock.FACING) == foot.getValue(BedBlock.FACING);
    }

    /** Called only after the structure and neighboring entity chunks are ready, on the server thread. */
    public static boolean place(ServerLevel level, LevelChunk owner, Bed bed) {
        if (!level.getServer().isSameThread()) throw new IllegalStateException("Resident placement must run on the server thread");
        if (GensokyoStructureChunkState.has(owner, bed.marker())) return HumanResidenceChildren.place(level, owner, bed);
        var footChunk = level.getChunkSource().getChunkNow(bed.foot().getX() >> 4, bed.foot().getZ() >> 4);
        if (footChunk == null || !level.areEntitiesLoaded(owner.getPos().pack()) || !level.areEntitiesLoaded(footChunk.getPos().pack())) return false;
        BlockState head = owner.getBlockState(bed.head());
        // An authored bed removed/replaced by the player is not a request to create a new resident.
        if (!matches(head, footChunk.getBlockState(bed.foot())) || head.getValue(BedBlock.FACING) != bed.facing()) {
            GensokyoStructureChunkState.mark(owner, bed.marker());
            return HumanResidenceChildren.place(level, owner, bed);
        }
        GensokyoFarmField familyField = null;
        if (bed.farmhouse() != null) {
            var generator = level.getChunkSource().getGenerator();
            if (!(generator instanceof GensokyoChunkGenerator gensokyo)) return false;
            var structures = gensokyo.prepareAuthoredStructures(level);
            if (!structures.isDone() || structures.isCompletedExceptionally()) return false;
            familyField = FarmHousehold.nearestField(
                    structures.join().humanFarmFields(), bed.farmhouse().home());
            if (familyField == null) return false;
        }
        UUID id = bed.residentId(level.getSeed(), level.dimension().identifier());
        if (level.getEntity(id) != null) {
            GensokyoStructureChunkState.mark(owner, bed.marker());
            return HumanResidenceChildren.place(level, owner, bed);
        }
        HumanEntity resident = RDEntityTypes.HUMAN.get().create(level, EntitySpawnReason.STRUCTURE);
        if (resident == null) throw new IllegalStateException("Could not create HumanEntity at " + bed.head());
        resident.setUUID(id);
        resident.setVariant(Math.floorMod(id.hashCode(), MobSkinTypes.HUMAN_VARIANTS.size()));
        resident.setResidenceBed(bed.head());
        if (bed.farmhouse() != null) {
            var home=bed.farmhouse();
            var familyId=FarmHousehold.identity(
                    level.getSeed(),level.dimension().identifier(),home.anchor(),home.home());
            resident.setFarmHousehold(new FarmHousehold(
                    familyId,home.home(),home.member(),home.size(),familyField.parcel()));
            var skin=home.member()%2==0 ? MobSkinTypes.HUMAN_RESIDENT_10_FIELD_MAN : MobSkinTypes.HUMAN_RESIDENT_20_LOWTAIL_FARMER_WOMAN;
            resident.setVariant(MobSkinTypes.HUMAN_VARIANTS.indexOf(skin));
        }
        // Stand on the bed's actual collision surface; never bury a standing body inside its mattress.
        double surface = head.getCollisionShape(level, bed.head()).max(Direction.Axis.Y);
        resident.snapTo(bed.head().getX() + .5, bed.head().getY() + surface, bed.head().getZ() + .5,
                bed.facing().toYRot(), 0);
        if (bed.farmhouse() != null) {
            // A futon pillow has a higher edge than its centre: begin on a validated floor approach.
            boolean placed = false;
            for (BlockPos stand : SettlementBed.humanApproaches(level, bed.head())) {
                if (stand.getY() != bed.head().getY() || !level.getBlockState(stand).isAir()) continue;
                resident.snapTo(stand.getX() + .5, stand.getY(), stand.getZ() + .5, bed.facing().toYRot(), 0);
                if (level.noCollision(resident)) { placed = true; break; }
            }
            if (!placed) return false;
        }
        if (!level.noCollision(resident)) return false;
        resident.finalizeSpawn(level, level.getCurrentDifficultyAt(bed.head()), EntitySpawnReason.STRUCTURE, null);
        if (!level.addFreshEntity(resident)) return false;
        if (familyField != null) {
            var crop=familyField.crop();
            var job = crop == Blocks.WHEAT
                    ? HumanEconomyData.Profession.FARMER
                    : crop == Blocks.CARROTS
                    ? HumanEconomyData.Profession.GROWER
                    : crop == RDCropBlocks.RICE.getCropBlock().asBlock()
                    ? HumanEconomyData.Profession.RICE_GROWER
                    : HumanEconomyData.Profession.BEAN_GROWER;
            level.getDataStorage().computeIfAbsent(HumanEconomyData.TYPE)
                    .enroll(id,bed.head(),level.getGameTime(),job);
        }
        GensokyoStructureChunkState.mark(owner, bed.marker());
        return HumanResidenceChildren.place(level, owner, bed);
    }
}
