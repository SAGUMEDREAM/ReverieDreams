package cc.thonly.reverie_dreams.world.gensokyo.gen;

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
import java.util.*;

/** Generated residential plots only: fixed landmarks never receive automatic residents. */
public final class HumanResidenceSpawns {
    private HumanResidenceSpawns() {}

    public static boolean allowsResidence(GensokyoMapData.Anchor anchor) {
        if (!anchor.id().getNamespace().equals("reverie_dreams") || anchor.template() == null
                || !anchor.template().getNamespace().equals("reverie_dreams")
                || !anchor.template().getPath().startsWith("gensokyo/human_village_")) return false;
        String id = anchor.id().getPath();
        return id.startsWith("human_village_lot_") || id.startsWith("human_village_infill_")
                || id.startsWith("human_village_quarter_");
    }

    public static List<Bed> beds(GensokyoMapData.Anchor anchor, List<StructureTemplate.StructureBlockInfo> blocks) {
        return allowsResidence(anchor) ? beds(anchor.template(), blocks, anchor.pos()) : List.of();
    }

    public record Bed(BlockPos head, BlockPos foot, Direction facing) {
        public String marker() {
            // Independent of blueprint versions, so upgrades cannot repopulate dead/moved residents.
            return "human_residence_v1:" + head.getX() + "," + head.getY() + "," + head.getZ();
        }
        public UUID residentId(long seed, Identifier dimension) {
            return UUID.nameUUIDFromBytes((seed + "|" + dimension + "|" + marker()).getBytes(StandardCharsets.UTF_8));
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

    private static boolean matches(BlockState head, BlockState foot) {
        return foot != null && head.getBlock() instanceof BedBlock && foot.is(head.getBlock())
                && head.getValue(BedBlock.PART) == BedPart.HEAD && foot.getValue(BedBlock.PART) == BedPart.FOOT
                && head.getValue(BedBlock.FACING) == foot.getValue(BedBlock.FACING);
    }

    /** Called only after the structure and neighboring entity chunks are ready, on the server thread. */
    public static boolean place(ServerLevel level, LevelChunk owner, Bed bed) {
        if (!level.getServer().isSameThread()) throw new IllegalStateException("Resident placement must run on the server thread");
        if (GensokyoStructureChunkState.has(owner, bed.marker())) return true;
        var footChunk = level.getChunkSource().getChunkNow(bed.foot().getX() >> 4, bed.foot().getZ() >> 4);
        if (footChunk == null || !level.areEntitiesLoaded(owner.getPos().pack()) || !level.areEntitiesLoaded(footChunk.getPos().pack())) return false;
        BlockState head = owner.getBlockState(bed.head());
        // An authored bed removed/replaced by the player is not a request to create a new resident.
        if (!matches(head, footChunk.getBlockState(bed.foot())) || head.getValue(BedBlock.FACING) != bed.facing()) {
            GensokyoStructureChunkState.mark(owner, bed.marker());
            return true;
        }
        UUID id = bed.residentId(level.getSeed(), level.dimension().identifier());
        if (level.getEntity(id) != null) {
            GensokyoStructureChunkState.mark(owner, bed.marker());
            return true;
        }
        HumanEntity resident = RDEntityTypes.HUMAN.get().create(level, EntitySpawnReason.STRUCTURE);
        if (resident == null) throw new IllegalStateException("Could not create HumanEntity at " + bed.head());
        resident.setUUID(id);
        resident.setVariant(Math.floorMod(id.hashCode(), MobSkinTypes.HUMAN_VARIANTS.size()));
        resident.setResidenceBed(bed.head());
        // Stand on the bed's actual collision surface; never bury a standing body inside its mattress.
        double surface = head.getCollisionShape(level, bed.head()).max(Direction.Axis.Y);
        resident.snapTo(bed.head().getX() + .5, bed.head().getY() + surface, bed.head().getZ() + .5,
                bed.facing().toYRot(), 0);
        if (!level.noCollision(resident)) return false;
        resident.finalizeSpawn(level, level.getCurrentDifficultyAt(bed.head()), EntitySpawnReason.STRUCTURE, null);
        if (!level.addFreshEntity(resident)) return false;
        GensokyoStructureChunkState.mark(owner, bed.marker());
        return true;
    }
}
