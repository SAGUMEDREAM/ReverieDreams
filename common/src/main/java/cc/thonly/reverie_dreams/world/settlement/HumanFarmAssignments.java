package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.HumanEntity;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoFarmField;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoStructureGeneration;
import cc.thonly.reverie_dreams.world.gensokyo.gen.HumanResidenceSpawns;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.ToIntFunction;

/** Stable roster-based allocation, including unloaded residents. Server thread only. */
final class HumanFarmAssignments {
    private static final Map<ServerLevel, HumanFarmAssignments> LEVELS = new WeakHashMap<>();
    record Worker(UUID id, BlockPos home, HumanEconomyData.Profession profession, int familyParcel) {}
    record Assignment(GensokyoFarmField field, int slot, int workers) {}
    private record Snapshot(long day, HumanEconomyData economy, long rosterRevision,
                            List<GensokyoFarmField> fields, Map<UUID, Assignment> assignments) {}
    private @Nullable Snapshot snapshot;

    static @Nullable Assignment get(ServerLevel level, GensokyoStructureGeneration structures, HumanEntity human) {
        var data = HumanEconomy.existing(level);
        if (data == null) {
            return null;
        }
        var state = LEVELS.computeIfAbsent(level, ignored -> new HumanFarmAssignments());
        var fields = structures.humanFarmFields();
        return state.lookup(human.getUUID(), Math.floorDiv(level.getGameTime(), 24_000), data, fields, home -> {
            var farmhouse = structures.humanResidence(home).filter(HumanResidenceSpawns::isFarmhouse).orElse(null);
            var familyField = farmhouse == null ? null : FarmHousehold.nearestField(fields, farmhouse.pos());
            return familyField == null ? -1 : familyField.parcel();
        });
    }

    @Nullable Assignment lookup(UUID id, long day, HumanEconomyData data, List<GensokyoFarmField> fields,
                                ToIntFunction<BlockPos> familyParcel) {
        // GensokyoFarmlands publishes one immutable list per generation. An absent UUID is
        // a complete answer until that list, the roster (including reloads), or the day changes.
        if (snapshot == null || snapshot.day() != day || snapshot.economy() != data
                || snapshot.rosterRevision() != data.rosterRevision() || snapshot.fields() != fields) {
            var workers = new ArrayList<Worker>();
            for (var entry : data.accounts().entrySet()) {
                var account = entry.getValue();
                if (account.retired() || !HumanFarmGoal.agricultural(account.profession())) continue;
                workers.add(new Worker(entry.getKey(), account.home(), account.profession(),
                        familyParcel.applyAsInt(account.home())));
            }
            snapshot = new Snapshot(day, data, data.rosterRevision(), fields, allocate(fields, workers));
        }
        return snapshot.assignments().get(id);
    }

    static Map<UUID, Assignment> allocate(List<GensokyoFarmField> fields, List<Worker> roster) {
        var chosen = new LinkedHashMap<UUID, GensokyoFarmField>();
        var loads = new HashMap<Integer, Integer>();
        var ordered = roster.stream().sorted(Comparator
                .comparingInt((Worker worker) -> worker.familyParcel() >= 0 ? 0 : 1)
                .thenComparing(Worker::id)).toList();
        for (var worker : ordered) {
            var options = fields.stream().filter(field -> HumanFarmGoal.matches(worker.profession(), field.crop())).toList();
            if (options.isEmpty()) continue;
            var family = options.stream().filter(field -> field.parcel() == worker.familyParcel()).findFirst();
            double nearest = options.stream().mapToDouble(field -> distance(worker, field)).min().orElseThrow();
            var field = family.orElseGet(() -> options.stream()
                    .filter(candidate -> distance(worker, candidate) <= nearest + 160)
                    .min(Comparator.comparingDouble((GensokyoFarmField candidate) ->
                                    distance(worker, candidate) + 128.0 * loads.getOrDefault(candidate.parcel(), 0)
                                            / Math.clamp((candidate.area() + 255) / 256, 1, 6))
                            .thenComparingInt(GensokyoFarmField::parcel)).orElseThrow());
            chosen.put(worker.id(), field);
            loads.merge(field.parcel(), 1, Integer::sum);
        }
        var slots = new HashMap<Integer, Integer>();
        var result = new HashMap<UUID, Assignment>();
        chosen.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry -> {
            int parcel = entry.getValue().parcel();
            int slot = slots.getOrDefault(parcel, 0);
            slots.put(parcel, slot + 1);
            result.put(entry.getKey(), new Assignment(entry.getValue(), slot, loads.get(parcel)));
        });
        return Map.copyOf(result);
    }

    private static double distance(Worker worker, GensokyoFarmField field) {
        return Math.sqrt(worker.home().distSqr(field.center()));
    }
}
