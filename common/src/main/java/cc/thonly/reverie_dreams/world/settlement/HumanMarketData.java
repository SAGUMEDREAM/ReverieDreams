package cc.thonly.reverie_dreams.world.settlement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.Set;

/** Player-only daily supply. Both purchases and buyback quotas persist across menus and reloads. */
public final class HumanMarketData extends SavedData {
    public record Day(long day, HumanEconomyData.Profession profession, String rare, Map<String, Integer> uses, Set<UUID> deliveries) {
        public Day(long day, HumanEconomyData.Profession profession, String rare, Map<String, Integer> uses) {
            this(day, profession, rare, uses, Set.of());
        }
        public static final Codec<Day> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.LONG.fieldOf("day").forGetter(Day::day),
                HumanEconomyData.Profession.CODEC.fieldOf("profession").forGetter(Day::profession),
                Codec.STRING.fieldOf("rare").forGetter(Day::rare),
                Codec.unboundedMap(Codec.STRING, Codec.intRange(0, 64)).fieldOf("uses").forGetter(Day::uses),
                UUIDUtil.STRING_CODEC.listOf().xmap(Set::copyOf, ids -> ids.stream().sorted().toList())
                        .optionalFieldOf("deliveries", Set.of()).forGetter(Day::deliveries)
        ).apply(i, Day::new));
        public Day { uses = Map.copyOf(uses); deliveries = Set.copyOf(deliveries); }
        public int used(HumanMarketCatalog.Offer offer) { return uses.getOrDefault(offer.id(), 0); }
        public List<HumanMarketCatalog.Offer> offers() { return HumanMarketCatalog.offers(profession, rare); }
    }
    public static final Codec<HumanMarketData> CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC, Day.CODEC)
            .xmap(HumanMarketData::new, data -> data.days);
    public static final SavedDataType<HumanMarketData> TYPE = new SavedDataType<>(
            Identifier.parse("reverie_dreams:human_player_market"), HumanMarketData::new, CODEC, DataFixTypes.LEVEL);
    private final Map<UUID, Day> days = new LinkedHashMap<>();
    public HumanMarketData() {}
    private HumanMarketData(Map<UUID, Day> days) { this.days.putAll(days); }
    public Day current(UUID resident) { return days.get(resident); }

    public Day open(UUID resident, HumanEconomyData.Profession profession, long day, long seed) {
        var previous = days.get(resident);
        // Going backwards in time never replenishes a day already visited.
        if (previous != null && previous.day() >= day) return previous;
        var random = new Random(seed ^ resident.getMostSignificantBits() ^ Long.rotateLeft(resident.getLeastSignificantBits(), 23)
                ^ day * 0x9E3779B97F4A7C15L);
        String rare = random.nextInt(10) == 0
                ? HumanMarketCatalog.RARE.get(random.nextInt(HumanMarketCatalog.RARE.size())).id() : "";
        var current = new Day(day, profession, rare, Map.of());
        days.put(resident, current); setDirty(); return current;
    }

    public boolean canTake(UUID resident, Day expected, String offerId) {
        if (days.get(resident) != expected) return false;
        return expected.offers().stream().anyMatch(o -> o.id().equals(offerId) && expected.used(o) < o.dailyLimit());
    }
    /** The expected daily snapshot is a one-use revision token; concurrent stale menus cannot replay. */
    public boolean complete(UUID resident, Day expected, String offerId) {
        if (!canTake(resident, expected, offerId)) return false;
        var uses = new LinkedHashMap<>(expected.uses()); uses.merge(offerId, 1, Integer::sum);
        days.put(resident, new Day(expected.day(), expected.profession(), expected.rare(), uses, expected.deliveries()));
        setDirty(); return true;
    }

    /** A delivery replaces the snapshot, invalidating any open quote against the previous stock. */
    public boolean restock(UUID resident, long day, String product, int batches, UUID receipt) {
        var expected = current(resident);
        if (expected == null || expected.day() != day || batches <= 0 || expected.deliveries().contains(receipt)
                || expected.offers().stream().noneMatch(o -> !o.buying() && o.id().equals(product))) return false;
        int sold = expected.uses().getOrDefault(product, 0);
        if (sold <= 0) return false;
        var uses = new LinkedHashMap<>(expected.uses());
        uses.put(product, Math.max(0, sold - batches));
        var receipts = new HashSet<>(expected.deliveries());
        receipts.add(receipt);
        days.put(resident, new Day(day, expected.profession(), expected.rare(), uses, receipts));
        setDirty();
        return true;
    }
}
