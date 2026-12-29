package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.Tengu;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.properties.BedPart;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Objects;

/** Uses existing beds only; never loads a chunk, places a bed, or teleports a resident to one. */
public final class TenguLife {
    private TenguLife() {}
    public static boolean socialTime(long clock) {
        int time = Math.floorMod(clock, 24000);
        return time >= 10000 && time < 12000;
    }
    public static void tick(Tengu tengu, TenguResidentData.Resident resident) {
        if (!(tengu.level() instanceof ServerLevel level)) return;
        var life = level.getDataStorage().computeIfAbsent(TenguLifeData.TYPE);
        if (tengu.isTame()) { life.release(tengu.getUUID()); return; }
        if (Math.floorMod(level.getGameTime() + tengu.getUUID().hashCode(), 80) != 0) return;
        var bed = life.bed(tengu.getUUID());
        if (bed != null && SettlementBed.status(tengu, level, bed) == SettlementBed.Status.INVALID) {
            life.release(tengu.getUUID()); bed = null;
        }
        if (bed == null && life.survey(tengu.getUUID(), level.getGameTime())) {
            var candidates = new ArrayList<BlockPos>();
            var home = resident.slot().home();
            var population = level.getDataStorage().get(TenguResidentData.TYPE);
            for (var pos : BlockPos.betweenClosed(home.offset(-6, -4, -6), home.offset(6, 4, 6))) {
                if (pos.distSqr(home) > 100 || !level.isPositionEntityTicking(pos)) continue;
                var chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
                if (chunk == null) continue;
                var state = chunk.getBlockState(pos);
                if (state.getBlock() instanceof BedBlock && state.getValue(BedBlock.PART) == BedPart.HEAD
                        && population != null && belongsToBuilding(population.residents().values(), resident, pos)
                        && SettlementBed.status(tengu, level, pos) == SettlementBed.Status.AVAILABLE)
                    candidates.add(pos.immutable());
            }
            candidates.sort(Comparator.<BlockPos>comparingDouble(p -> p.distSqr(home)).thenComparingLong(BlockPos::asLong));
            for (var candidate : candidates) if (life.claim(tengu.getUUID(), candidate)) { bed = candidate; break; }
        }
        var pilot = SettlementPilotData.existingFor(tengu);
        var member = pilot == null ? null : pilot.member(tengu.getUUID());
        if (member != null && !Objects.equals(member.bedHead(), bed))
            SettlementPilotData.assign(tengu, member.settlement(), member.role(), bed);
    }
    /** Adjacent shops cannot claim a closer household's beds. Occupants of one building share its pool. */
    static boolean belongsToBuilding(Collection<TenguResidentData.Resident> residents,
                                     TenguResidentData.Resident self, BlockPos bed) {
        var nearest = residents.stream().filter(r -> !r.deceased())
                .min(Comparator.<TenguResidentData.Resident>comparingDouble(r -> r.slot().home().distSqr(bed))
                        .thenComparing(r -> r.slot().building()).thenComparing(r -> r.slot().id())).orElse(null);
        return nearest != null && nearest.slot().building().equals(self.slot().building());
    }
    public static void release(Tengu tengu) {
        if (tengu.level() instanceof ServerLevel level) {
            var life = level.getDataStorage().get(TenguLifeData.TYPE);
            if (life != null) life.release(tengu.getUUID());
        }
    }
}
