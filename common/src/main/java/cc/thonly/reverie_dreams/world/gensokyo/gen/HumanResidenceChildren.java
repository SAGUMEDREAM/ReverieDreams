package cc.thonly.reverie_dreams.world.gensokyo.gen;

import cc.thonly.reverie_dreams.entity.HumanEntity;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.registry.content.skin.MobSkinTypes;
import cc.thonly.reverie_dreams.world.settlement.HumanEconomy;
import cc.thonly.reverie_dreams.world.settlement.HumanFamily;
import cc.thonly.reverie_dreams.world.settlement.SettlementBed;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/** Birth markers are independent of structure revisions and of each adult's original bed marker. */
public final class HumanResidenceChildren {
    private HumanResidenceChildren() {}

    public record Plan(BlockPos home, List<BlockPos> guardians, int count) {
        public Plan {
            home = home.immutable(); guardians = List.copyOf(guardians);
            if (count < 1 || count > 2 || guardians.isEmpty() || guardians.size() > 2)
                throw new IllegalArgumentException("Invalid child household plan");
        }
        String marker(int child) { return "human_child_v1:" + home.getX() + "," + home.getY() + "," + home.getZ() + ":" + child; }
        public UUID familyId(long seed, Identifier dimension) {
            return UUID.nameUUIDFromBytes((seed + "|" + dimension + "|human_family|" + home.asLong()).getBytes(StandardCharsets.UTF_8));
        }
        public UUID childId(long seed, Identifier dimension, int index) {
            return UUID.nameUUIDFromBytes((familyId(seed, dimension) + "|child|" + index).getBytes(StandardCharsets.UTF_8));
        }
    }

    public static boolean done(LevelChunk owner, HumanResidenceSpawns.Bed bed) {
        var plan = bed.children();
        if (plan == null) return true;
        for (int i = 0; i < plan.count(); i++) if (!GensokyoStructureChunkState.has(owner, plan.marker(i))) return false;
        return true;
    }

    static boolean place(ServerLevel level, LevelChunk owner, HumanResidenceSpawns.Bed bed) {
        var plan = bed.children();
        if (plan == null || done(owner, bed)) return true;
        var footChunk = level.getChunkSource().getChunkNow(bed.foot().getX() >> 4, bed.foot().getZ() >> 4);
        if (footChunk == null || !level.areEntitiesLoaded(owner.getPos().pack())
                || !level.areEntitiesLoaded(footChunk.getPos().pack())) return false;
        if (!HumanResidenceSpawns.matches(owner.getBlockState(bed.head()), footChunk.getBlockState(bed.foot()))
                || owner.getBlockState(bed.head()).getValue(BedBlock.FACING) != bed.facing()) {
            finish(owner, plan); return true;
        }
        var guardians = plan.guardians().stream()
                .map(head -> HumanResidenceSpawns.residentId(level.getSeed(), level.dimension().identifier(), head)).toList();
        boolean parentHere = false;
        boolean allGuardiansGone = true;
        var economy = HumanEconomy.existing(level);
        for (int i = 0; i < guardians.size(); i++) {
            var entity = level.getEntity(guardians.get(i));
            if (entity instanceof HumanEntity parent) {
                boolean belongs = parent.isAlive() && !parent.isChild() && !parent.isTame()
                        && plan.guardians().get(i).equals(parent.residenceBed());
                parentHere |= belongs;
                if (belongs) allGuardiansGone = false;
            } else if (economy == null || economy.account(guardians.get(i)) == null
                    || !economy.account(guardians.get(i)).retired()) allGuardiansGone = false;
        }
        if (!parentHere) {
            // Death, taming or moving a guardian is not permission to repopulate the old house.
            if (allGuardiansGone) {
                finish(owner, plan); return true;
            }
            return false;
        }
        for (int i = 0; i < plan.count(); i++) {
            if (GensokyoStructureChunkState.has(owner, plan.marker(i))) continue;
            UUID id = plan.childId(level.getSeed(), level.dimension().identifier(), i);
            if (level.getEntity(id) != null) { GensokyoStructureChunkState.mark(owner, plan.marker(i)); continue; }
            HumanEntity child = RDEntityTypes.HUMAN.get().create(level, EntitySpawnReason.STRUCTURE);
            if (child == null) throw new IllegalStateException("Could not create resident child");
            child.setUUID(id);
            child.setChild(true);
            child.setFamily(new HumanFamily(plan.familyId(level.getSeed(), level.dimension().identifier()), plan.home(), guardians));
            child.setVariant(Math.floorMod(id.hashCode(), MobSkinTypes.HUMAN_VARIANTS.size()));
            boolean placed = false;
            var approaches = SettlementBed.humanApproaches(level, plan.home());
            for (int j = 0; j < approaches.size(); j++) {
                BlockPos at = approaches.get((i + j) % approaches.size());
                if (!level.isPositionEntityTicking(at) || !level.getFluidState(at).isEmpty()) continue;
                double floor = WalkNodeEvaluator.getFloorLevel(level, at);
                child.snapTo(at.getX() + .5, floor, at.getZ() + .5, bed.facing().toYRot(), 0);
                if (!level.noCollision(child) || !level.getEntities(child, child.getBoundingBox()).isEmpty()) continue;
                placed = true; break;
            }
            if (!placed) return false;
            child.finalizeSpawn(level, level.getCurrentDifficultyAt(plan.home()), EntitySpawnReason.STRUCTURE, null);
            if (!level.addFreshEntity(child)) return false;
            GensokyoStructureChunkState.mark(owner, plan.marker(i));
        }
        return true;
    }

    private static void finish(LevelChunk owner, Plan plan) {
        for (int i = 0; i < plan.count(); i++) GensokyoStructureChunkState.mark(owner, plan.marker(i));
    }
}
