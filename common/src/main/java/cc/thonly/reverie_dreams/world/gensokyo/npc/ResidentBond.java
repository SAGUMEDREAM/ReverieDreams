package cc.thonly.reverie_dreams.world.gensokyo.npc;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.StringRepresentable;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/** Per-player, per-character relationship. Entity UUIDs and transient visits never own this state. */
record ResidentBond(int points, long talkedDay, long giftDay, long serviceDay, Set<Memory> memories) {
    static final ResidentBond EMPTY = new ResidentBond(0, Long.MIN_VALUE, Long.MIN_VALUE, Long.MIN_VALUE, Set.of());
    enum Memory implements StringRepresentable {
        MEETING(20), CONFIDENCE(120), FRIENDSHIP(180);
        final int required;
        Memory(int required) { this.required = required; }
        @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
        static final Codec<Memory> CODEC = StringRepresentable.fromEnum(Memory::values);
    }
    static final Codec<ResidentBond> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(0, 200).optionalFieldOf("points", 0).forGetter(ResidentBond::points),
            Codec.LONG.optionalFieldOf("talked_day", Long.MIN_VALUE).forGetter(ResidentBond::talkedDay),
            Codec.LONG.optionalFieldOf("gift_day", Long.MIN_VALUE).forGetter(ResidentBond::giftDay),
            Codec.LONG.optionalFieldOf("service_day", Long.MIN_VALUE).forGetter(ResidentBond::serviceDay),
            Memory.CODEC.listOf(0, 3).xmap(Set::copyOf, s -> s.stream().sorted().toList())
                    .optionalFieldOf("memories", Set.of()).forGetter(ResidentBond::memories)
    ).apply(i, ResidentBond::new));

    ResidentBond { memories = Set.copyOf(memories); }
    int rank() { return points >= 180 ? 4 : points >= 120 ? 3 : points >= 60 ? 2 : points >= 20 ? 1 : 0; }
    int nextRank() { return new int[]{20, 60, 120, 180, 200}[rank()]; }
    boolean available(long last, long day) {
        return day > last && day >= Math.max(talkedDay, Math.max(giftDay, serviceDay));
    }
    Optional<ResidentBond> talk(long day) {
        return available(talkedDay, day) ? Optional.of(new ResidentBond(Math.min(200, points + 2), day, giftDay, serviceDay, memories)) : Optional.empty();
    }
    Optional<ResidentBond> gift(long day, int value) {
        if (value != 4 && value != 1 && value != -3) return Optional.empty();
        return available(giftDay, day) ? Optional.of(new ResidentBond(Math.clamp(points + value, 0, 200), talkedDay, day, serviceDay, memories)) : Optional.empty();
    }
    Optional<Memory> nextMemory() {
        return Arrays.stream(Memory.values()).filter(m -> points >= m.required && !memories.contains(m)).findFirst();
    }
    Optional<ResidentBond> remember(Memory memory) {
        if (points < memory.required || memories.contains(memory)) return Optional.empty();
        var changed = new HashSet<>(memories); changed.add(memory);
        return Optional.of(new ResidentBond(Math.min(200, points + 5), talkedDay, giftDay, serviceDay, changed));
    }
    Optional<ResidentBond> service(long day) {
        return points >= 60 && available(serviceDay, day)
                ? Optional.of(new ResidentBond(points, talkedDay, giftDay, day, memories)) : Optional.empty();
    }
}
