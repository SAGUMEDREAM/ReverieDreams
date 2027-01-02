package cc.thonly.reverie_dreams.world.settlement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.component.DataComponents;
import cc.thonly.reverie_dreams.registry.content.item.RDTenguItems;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Set;

/** Daily snapshot tokens prevent reopen, reload, clock rollback and stale-menu stock replay. */
public final class TenguMarketData extends SavedData {
    public static final int NEWS_PRICE = 2;
    private static final int SHELVES = 6;
    static final String NEWS = "press/";

    public record Day(long day, TenguResidentData.Role role, Map<String, Integer> uses, Set<UUID> deliveries,
                      List<ItemStack> issues) {
        public Day(long day, TenguResidentData.Role role, Map<String, Integer> uses, Set<UUID> deliveries) {
            this(day, role, uses, deliveries, List.of());
        }
        public Day(long day, TenguResidentData.Role role, Map<String, Integer> uses) {
            this(day, role, uses, Set.of());
        }
        public static final Codec<Day> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.LONG.fieldOf("day").forGetter(Day::day),
                TenguResidentData.Role.CODEC.fieldOf("role").forGetter(Day::role),
                Codec.unboundedMap(Codec.STRING, Codec.intRange(0, 64)).fieldOf("uses").forGetter(Day::uses),
                UUIDUtil.STRING_CODEC.listOf().xmap(Set::copyOf, ids -> ids.stream().sorted().toList())
                        .optionalFieldOf("deliveries", Set.of()).forGetter(Day::deliveries),
                ItemStack.CODEC.listOf(0, SHELVES).optionalFieldOf("issues", List.of()).forGetter(Day::issues)
        ).apply(i, Day::new));
        public Day {
            uses = Map.copyOf(uses);
            deliveries = Set.copyOf(deliveries);
            issues = issues.stream().map(ItemStack::copy).toList();
        }
        @Override public List<ItemStack> issues() { return issues.stream().map(ItemStack::copy).toList(); }
        public List<TenguMarketCatalog.Offer> offers() {
            var list = new ArrayList<>(TenguMarketCatalog.offers(role));
            for (int i = 0; i < issues.size(); i++) {
                list.add(new TenguMarketCatalog.Offer(NEWS+i, () -> RDTenguItems.NEWSPAPER.asItem(), 1, NEWS_PRICE,
                        issues.get(i).getCount(), false));
            }
            return List.copyOf(list);
        }
        public ItemStack result(TenguMarketCatalog.Offer offer) {
            return offer.id().startsWith(NEWS)
                    ? issues.get(Integer.parseInt(offer.id().substring(NEWS.length()))).copyWithCount(1)
                    : offer.result();
        }
        // Discard sold copies, not unsold issues. Shelf order may only change with a fresh menu.
        private List<ItemStack> remaining() {
            var kept = new ArrayList<ItemStack>();
            for (int i = 0; i < issues.size(); i++) {
                var batch = issues.get(i);
                int left = batch.getCount() - uses.getOrDefault(NEWS+i, 0);
                if (left > 0) kept.add(batch.copyWithCount(left));
            }
            return kept;
        }
        public int used(TenguMarketCatalog.Offer offer) { return uses.getOrDefault(offer.id(), 0); }
    }
    public static final Codec<TenguMarketData> CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC, Day.CODEC)
            .xmap(TenguMarketData::new, s -> s.days);
    public static final SavedDataType<TenguMarketData> TYPE = new SavedDataType<>(
            Identifier.parse("reverie_dreams:tengu_market"), TenguMarketData::new, CODEC, DataFixTypes.LEVEL);
    private final Map<UUID, Day> days = new LinkedHashMap<>();
    public TenguMarketData() {}
    private TenguMarketData(Map<UUID, Day> days) { this.days.putAll(days); }
    public Day current(UUID resident) { return days.get(resident); }

    public Day open(UUID resident, TenguResidentData.Role role, long day, long legacyDay, int legacyUses) {
        if (!role.merchant()) throw new IllegalArgumentException("Not a tengu merchant: " + role);
        var previous = days.get(resident);
        if (previous != null && previous.day() >= day) return previous;
        // Upgrade the former single quote without refilling an exhausted legacy shop.
        var uses = previous == null && legacyDay >= day && legacyUses > 0
                ? Map.of(role == TenguResidentData.Role.TAVERN ? "tengu_dance" : "paper", Math.min(64, legacyUses))
                : Map.<String, Integer>of();
        var current = new Day(previous == null ? Math.max(day, legacyDay) : day, role, uses, Set.of(),
                previous == null ? List.of() : previous.remaining());
        days.put(resident, current); setDirty(); return current;
    }
    public boolean canTake(UUID resident, Day expected, String id) {
        return expected != null && days.get(resident) == expected && expected.offers().stream()
                .anyMatch(o -> o.id().equals(id) && expected.used(o) < o.dailyLimit());
    }
    public boolean complete(UUID resident, Day expected, String id) {
        if (!canTake(resident, expected, id)) return false;
        var uses = new LinkedHashMap<>(expected.uses()); uses.merge(id, 1, Integer::sum);
        days.put(resident, new Day(expected.day(), expected.role(), uses, expected.deliveries(), expected.issues));
        setDirty(); return true;
    }

    /** Intake is a server-thread transaction. The caller removes the batch only on acceptance. */
    public boolean receiveNews(UUID resident, Day expected, ItemStack batch) {
        if (expected == null || current(resident) != expected || expected.role() != TenguResidentData.Role.SHOPKEEPER
                || !batch.is(RDTenguItems.NEWSPAPER.asItem()) || !batch.has(DataComponents.WRITTEN_BOOK_CONTENT)
                || batch.getCount() > batch.getMaxStackSize()) return false;
        var stock = expected.remaining();
        if (stock.size() >= SHELVES) return false;
        stock.addFirst(batch.copy());
        var uses = new LinkedHashMap<>(expected.uses());
        uses.keySet().removeIf(k -> k.startsWith(NEWS));
        days.put(resident, new Day(expected.day(), expected.role(), uses, expected.deliveries(), stock));
        setDirty();
        return true;
    }

    /** A delivery replaces the snapshot, invalidating any open quote against the previous stock. */
    public boolean restock(UUID resident, long day, String product, int batches, UUID receipt) {
        var expected = current(resident);
        if (expected == null || expected.day() != day || batches <= 0 || product.startsWith(NEWS) || expected.deliveries().contains(receipt)
                || expected.offers().stream().noneMatch(o -> !o.buying() && o.id().equals(product))) return false;
        int sold = expected.uses().getOrDefault(product, 0);
        if (sold <= 0) return false;
        var uses = new LinkedHashMap<>(expected.uses());
        uses.put(product, Math.max(0, sold - batches));
        var receipts = new HashSet<>(expected.deliveries());
        receipts.add(receipt);
        days.put(resident, new Day(day, expected.role(), uses, receipts, expected.issues));
        setDirty();
        return true;
    }
}
