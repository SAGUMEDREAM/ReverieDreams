package cc.thonly.reverie_dreams.world.settlement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Population reservations survive entity/chunk unloads. Only a confirmed death opens a vacancy. */
public final class TenguResidentData extends SavedData {
    public static final int MAX_POPULATION = 48;
    public static final long REPLACEMENT_DELAY = 24_000;

    public enum Role implements StringRepresentable {
        GUARD("guard"), TAVERN("tavern"), REPORTER("reporter"), SHOPKEEPER("shopkeeper"), RESIDENT("resident");

        public static final Codec<Role> CODEC = StringRepresentable.fromEnum(Role::values);
        private final String name;
        Role(String name) { this.name = name; }
        @Override public String getSerializedName() { return this.name; }
        public String translationKey() { return "reverie_dreams.tengu.role." + this.name; }
        public boolean merchant() { return this == TAVERN || this == SHOPKEEPER; }
        public SettlementPilotData.Routine routine(Identifier home) {
            return switch (this) {
                case TAVERN -> new SettlementPilotData.Routine(6_000, 22_000, home);
                case GUARD -> new SettlementPilotData.Routine(0, 13_000, home);
                default -> new SettlementPilotData.Routine(1_000, 12_000, home);
            };
        }
    }

    public record Slot(Identifier id, Identifier building, Role role, boolean crow, BlockPos home,
                       BlockPos post, BlockPos walk) {
        public static final Codec<Slot> CODEC = RecordCodecBuilder.create(i -> i.group(
                Identifier.CODEC.fieldOf("id").forGetter(Slot::id),
                Identifier.CODEC.fieldOf("building").forGetter(Slot::building),
                Role.CODEC.fieldOf("role").forGetter(Slot::role),
                Codec.BOOL.fieldOf("crow").forGetter(Slot::crow),
                BlockPos.CODEC.fieldOf("home").forGetter(Slot::home),
                BlockPos.CODEC.fieldOf("post").forGetter(Slot::post),
                BlockPos.CODEC.fieldOf("walk").forGetter(Slot::walk)).apply(i, Slot::new));
        public Slot {
            home = home.immutable(); post = post.immutable(); walk = walk.immutable();
        }
    }

    public record Resident(Slot slot, UUID entity, long replaceAt, long stockedDay) {
        public static final Codec<Resident> CODEC = RecordCodecBuilder.create(i -> i.group(
                Slot.CODEC.fieldOf("slot").forGetter(Resident::slot),
                UUIDUtil.STRING_CODEC.fieldOf("entity").forGetter(Resident::entity),
                Codec.LONG.optionalFieldOf("replace_at", -1L).forGetter(Resident::replaceAt),
                Codec.LONG.optionalFieldOf("stocked_day", Long.MIN_VALUE).forGetter(Resident::stockedDay)
        ).apply(i, Resident::new));
        public boolean deceased() { return this.replaceAt >= 0; }
    }

    public static final Codec<TenguResidentData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(1, 1).optionalFieldOf("version", 1).forGetter(s -> 1),
            Resident.CODEC.listOf().optionalFieldOf("residents", java.util.List.of())
                    .forGetter(s -> java.util.List.copyOf(s.residents.values()))
    ).apply(i, (version, residents) -> new TenguResidentData(residents)));
    public static final SavedDataType<TenguResidentData> TYPE = new SavedDataType<>(
            Identifier.parse("reverie_dreams:tengu_residents"), TenguResidentData::new, CODEC, DataFixTypes.LEVEL);

    private final Map<Identifier, Resident> residents = new LinkedHashMap<>();

    public TenguResidentData() {}
    private TenguResidentData(java.util.List<Resident> residents) {
        for (var resident : residents) {
            if (this.residents.size() >= MAX_POPULATION || this.residents.containsKey(resident.slot.id())
                    || this.residents.values().stream().anyMatch(r -> r.entity.equals(resident.entity))) {
                throw new IllegalArgumentException("Duplicate or excessive tengu population reservation");
            }
            this.residents.put(resident.slot.id(), resident);
        }
    }

    public Map<Identifier, Resident> residents() { return Map.copyOf(this.residents); }
    public @Nullable Resident resident(Identifier slot) { return this.residents.get(slot); }
    public @Nullable Resident resident(UUID entity) {
        return this.residents.values().stream().filter(r -> r.entity.equals(entity)).findFirst().orElse(null);
    }
    public boolean canSpawn(Identifier slot, long now) {
        var resident = this.resident(slot);
        return resident == null ? this.residents.size() < MAX_POPULATION
                : resident.deceased() && now >= resident.replaceAt;
    }
    public boolean claim(Slot slot, UUID entity, long now) {
        var old = this.resident(slot.id);
        if (old != null && old.entity.equals(entity)) return !old.deceased();
        if (!this.canSpawn(slot.id, now) || this.resident(entity) != null) return false;
        this.residents.put(slot.id, new Resident(slot, entity, -1, Long.MIN_VALUE));
        this.setDirty();
        return true;
    }
    public void died(UUID entity, long now) {
        var old = this.resident(entity);
        if (old == null || old.deceased()) return;
        this.residents.put(old.slot.id, new Resident(old.slot, entity, now + REPLACEMENT_DELAY, old.stockedDay));
        this.setDirty();
    }
    public void stocked(UUID entity, long day) {
        var old = this.resident(entity);
        if (old == null || old.deceased() || day <= old.stockedDay) return;
        this.residents.put(old.slot.id, new Resident(old.slot, entity, old.replaceAt, day));
        this.setDirty();
    }
}
