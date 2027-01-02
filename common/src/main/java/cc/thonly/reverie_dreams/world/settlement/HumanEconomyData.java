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

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** One authoritative save contains both sides of each transfer, inventory and the village treasury. */
public final class HumanEconomyData extends SavedData {
    public static final long INITIAL_MONEY = 100_000;
    public static final int MAX_RELATIONS = 12;
    public static final int MAX_STOCK = 64;
    public static final int WORK_INTERVAL = 2400;
    public static final int WAGE = 4;

    public enum Profession implements StringRepresentable {
        GROWER("grower", "菜农"), FARMER("farmer", "粮农"), BAKER("baker", "面包师"),
        FORESTER("forester", "樵夫"), PAPERMAKER("papermaker", "造纸工"), SCRIBE("scribe", "书匠"),
        RICE_GROWER("rice_grower", "稻农"), BEAN_GROWER("bean_grower", "豆农"),
        TOFU_MAKER("tofu_maker", "豆腐匠"), BAMBOO_CUTTER("bamboo_cutter", "竹工"),
        CHARCOAL_BURNER("charcoal_burner", "炭烧工"), HUNTER("hunter", "猎户"),
        TANNER("tanner", "皮匠"), SHEPHERD("shepherd", "牧羊人"),
        SPINNER("spinner", "纺线工"), FISHER("fisher", "渔户");
        static final Codec<Profession> CODEC = StringRepresentable.fromEnum(Profession::values);
        private final String id;
        public final String label;
        Profession(String id, String label) { this.id = id; this.label = label; }
        @Override public String getSerializedName() { return this.id; }
        public HumanCommodity product() {
            return switch (this) {
                case GROWER -> HumanCommodity.CARROT; case FARMER -> HumanCommodity.WHEAT;
                case BAKER -> HumanCommodity.BREAD; case FORESTER -> HumanCommodity.TIMBER;
                case PAPERMAKER -> HumanCommodity.PAPER; case SCRIBE -> HumanCommodity.BOOK;
                case RICE_GROWER -> HumanCommodity.RICE; case BEAN_GROWER -> HumanCommodity.SOYBEAN;
                case TOFU_MAKER -> HumanCommodity.TOFU; case BAMBOO_CUTTER -> HumanCommodity.BAMBOO;
                case CHARCOAL_BURNER -> HumanCommodity.CHARCOAL; case HUNTER -> HumanCommodity.HIDE;
                case TANNER -> HumanCommodity.LEATHER; case SHEPHERD -> HumanCommodity.WOOL;
                case SPINNER -> HumanCommodity.THREAD; case FISHER -> HumanCommodity.FISH;
            };
        }
        public HumanCommodity input() {
            return switch (this) { case FISHER -> HumanCommodity.CHARCOAL;
                case BAKER -> HumanCommodity.WHEAT; case PAPERMAKER -> HumanCommodity.TIMBER;
                case SCRIBE -> HumanCommodity.PAPER; case TOFU_MAKER -> HumanCommodity.SOYBEAN;
                case CHARCOAL_BURNER -> HumanCommodity.TIMBER; case TANNER -> HumanCommodity.HIDE;
                case SPINNER -> HumanCommodity.WOOL; default -> null; };
        }
        public int inputCount() { return switch (this) { case BAKER, SCRIBE -> 3;
            case TOFU_MAKER, TANNER -> 2; default -> this.input() == null ? 0 : 1; }; }
        public Map<HumanCommodity, Integer> inputs() {
            if (this == SCRIBE) return Map.of(HumanCommodity.PAPER, 3, HumanCommodity.THREAD, 1);
            return this.input() == null ? Map.of() : Map.of(this.input(), this.inputCount());
        }
        public int outputCount() { return switch (this) {
            case GROWER, FARMER, RICE_GROWER, BEAN_GROWER, BAMBOO_CUTTER -> 3;
            case PAPERMAKER, SPINNER -> 4; case TOFU_MAKER, HUNTER, SHEPHERD -> 2; default -> 1;
        }; }
    }

    public record Relation(UUID other, int trust, int familiarity, int trades, int help, long lastContact) {
        static final Codec<Relation> CODEC = RecordCodecBuilder.create(i -> i.group(
                UUIDUtil.STRING_CODEC.fieldOf("other").forGetter(Relation::other),
                Codec.intRange(-100, 100).fieldOf("trust").forGetter(Relation::trust),
                Codec.intRange(0, 100).fieldOf("familiarity").forGetter(Relation::familiarity),
                Codec.intRange(0, Integer.MAX_VALUE).fieldOf("trades").forGetter(Relation::trades),
                Codec.intRange(0, Integer.MAX_VALUE).fieldOf("help").forGetter(Relation::help),
                Codec.LONG.fieldOf("last_contact").forGetter(Relation::lastContact)).apply(i, Relation::new));
    }

    public static final class Account {
        public static final Codec<Account> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockPos.CODEC.fieldOf("home").forGetter(a -> a.home),
                Profession.CODEC.fieldOf("profession").forGetter(a -> a.profession),
                Codec.intRange(0, (int) INITIAL_MONEY).fieldOf("coins").forGetter(a -> a.coins),
                Codec.unboundedMap(HumanCommodity.CODEC, Codec.intRange(0, MAX_STOCK)).fieldOf("stock").forGetter(a -> a.stock),
                Relation.CODEC.listOf(0, MAX_RELATIONS).fieldOf("relations").forGetter(a -> a.relations()),
                Codec.LONG.fieldOf("last_work").forGetter(a -> a.lastWork),
                Codec.LONG.fieldOf("last_aid").forGetter(a -> a.lastAid),
                Codec.LONG.fieldOf("last_read").forGetter(a -> a.lastRead),
                Codec.LONG.fieldOf("revision").forGetter(a -> a.revision),
                Codec.BOOL.fieldOf("retired").forGetter(a -> a.retired),
                Codec.unboundedMap(HumanCommodity.CODEC, Codec.LONG).optionalFieldOf("household_use", Map.of()).forGetter(a -> a.householdUse),
                Codec.LONG.optionalFieldOf("last_ration_day", -1L).forGetter(a -> a.lastRationDay)
        ).apply(i, Account::new));
        final BlockPos home;
        final Profession profession;
        int coins;
        final EnumMap<HumanCommodity, Integer> stock = new EnumMap<>(HumanCommodity.class);
        final LinkedHashMap<UUID, Relation> relations = new LinkedHashMap<>();
        long lastWork, lastAid, lastRead, revision, lastRationDay;
        boolean retired;
        final Map<HumanCommodity, Long> householdUse = new EnumMap<>(HumanCommodity.class);

        private Account(BlockPos home, Profession profession, int coins, Map<HumanCommodity, Integer> stock,
                        List<Relation> relations, long lastWork, long lastAid, long lastRead, long revision, boolean retired,
                        Map<HumanCommodity, Long> householdUse, long lastRationDay) {
            this.home = home.immutable(); this.profession = profession; this.coins = coins;
            this.stock.putAll(stock); relations.forEach(r -> this.relations.put(r.other(), r));
            this.lastWork = lastWork; this.lastAid = lastAid; this.lastRead = lastRead;
            this.revision = revision; this.retired = retired;
            this.householdUse.putAll(householdUse); this.lastRationDay = lastRationDay;
        }
        public BlockPos home() { return this.home; }
        public Profession profession() { return this.profession; }
        public int coins() { return this.coins; }
        public int stock(HumanCommodity good) { return this.stock.getOrDefault(good, 0); }
        public Map<HumanCommodity, Integer> stock() { return Map.copyOf(this.stock); }
        public List<Relation> relations() { return List.copyOf(this.relations.values()); }
        public boolean retired() { return this.retired; }
        public long lastRationDay() { return this.lastRationDay; }
        public int trust(UUID other) { var r = this.relations.get(other); return r == null ? 0 : r.trust(); }
        int reserve(HumanCommodity good) {
            return Math.max(good.nutrition > 0 ? 2 : 0, this.profession.inputs().getOrDefault(good, 0));
        }
        public int forSale(HumanCommodity good) { return Math.max(0, this.stock(good) - this.reserve(good)); }
        private void contact(UUID other, int trust, boolean sale, boolean help, long now) {
            var old = this.relations.remove(other);
            if (old == null) old = new Relation(other, 0, 0, 0, 0, now);
            this.relations.put(other, new Relation(other, Math.clamp(old.trust() + trust, -100, 100),
                    Math.min(100, old.familiarity() + 2), old.trades() + (sale ? 1 : 0), old.help() + (help ? 1 : 0), now));
            if (this.relations.size() > MAX_RELATIONS) this.relations.remove(this.relations.keySet().iterator().next());
        }
    }

    public record Quote(UUID seller, UUID buyer, HumanCommodity good, int price, long sellerRevision,
                        long buyerRevision, long expires) {}
    public record Receipt(long sequence, UUID seller, UUID buyer, HumanCommodity good, int price, int tax, long tick) {
        static final Codec<Receipt> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.LONG.fieldOf("sequence").forGetter(Receipt::sequence),
                UUIDUtil.STRING_CODEC.fieldOf("seller").forGetter(Receipt::seller),
                UUIDUtil.STRING_CODEC.fieldOf("buyer").forGetter(Receipt::buyer),
                HumanCommodity.CODEC.fieldOf("good").forGetter(Receipt::good),
                Codec.INT.fieldOf("price").forGetter(Receipt::price), Codec.INT.fieldOf("tax").forGetter(Receipt::tax),
                Codec.LONG.fieldOf("tick").forGetter(Receipt::tick)).apply(i, Receipt::new));
    }

    public static final Codec<HumanEconomyData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(1, 1).fieldOf("version").forGetter(d -> 1),
            Codec.intRange(0, (int) INITIAL_MONEY).xmap(Integer::longValue, Long::intValue).fieldOf("treasury").forGetter(d -> d.treasury),
            Codec.unboundedMap(UUIDUtil.STRING_CODEC, Account.CODEC).fieldOf("residents").forGetter(d -> d.accounts),
            Codec.LONG.fieldOf("sequence").forGetter(d -> d.sequence),
            Receipt.CODEC.listOf(0, 64).fieldOf("receipts").forGetter(d -> d.receipts)
    ).apply(i, HumanEconomyData::new));
    public static final SavedDataType<HumanEconomyData> TYPE = new SavedDataType<>(
            Identifier.parse("reverie_dreams:human_village_economy"), HumanEconomyData::new, CODEC, DataFixTypes.LEVEL);
    private long treasury = INITIAL_MONEY;
    private long sequence;
    // Runtime only. Price, stock and social changes do not change the farm roster.
    private long rosterRevision;
    private final Map<UUID, Account> accounts = new LinkedHashMap<>();
    private final List<Receipt> receipts = new ArrayList<>();

    public HumanEconomyData() {}
    private HumanEconomyData(int version, long treasury, Map<UUID, Account> accounts, long sequence, List<Receipt> receipts) {
        this.treasury = treasury; this.accounts.putAll(accounts); this.sequence = sequence; this.receipts.addAll(receipts);
        if (this.totalMoney() != INITIAL_MONEY) throw new IllegalArgumentException("Village economy money does not balance");
    }
    public Account account(UUID id) { return this.accounts.get(id); }
    long rosterRevision() { return this.rosterRevision; }
    public Map<UUID, Account> accounts() { return Map.copyOf(this.accounts); }
    public List<Receipt> receipts() { return List.copyOf(this.receipts); }
    public long treasury() { return this.treasury; }
    public long sequence() { return this.sequence; }
    public long totalMoney() { return this.treasury + this.accounts.values().stream().mapToLong(a -> a.coins).sum(); }

    /** A finite treasury funds each stable UUID once, even after death or unloaded reload. */
    public Account enroll(UUID id, BlockPos home, long now) {
        return this.enroll(id, home, now, Profession.values()[Math.floorMod(id.hashCode(), Profession.values().length)]);
    }

    /** Authored farm families choose a crop job once; re-enrolment never changes an existing estate. */
    public Account enroll(UUID id, BlockPos home, long now, Profession job) {
        Objects.requireNonNull(job);
        var existing = this.accounts.get(id);
        if (existing != null) return existing;
        int grant = (int) Math.min(24, this.treasury);
        var a = new Account(home, job, grant, Map.of(HumanCommodity.BREAD, 2), List.of(), now, now - 24000, now, 0, false, Map.of(), -1L);
        this.treasury -= grant;
        this.accounts.put(id, a);
        this.rosterRevision++;
        this.setDirty();
        return a;
    }

    public boolean work(UUID id, long now) {
        return work(id, now, true);
    }

    public boolean work(UUID id, long now, boolean produceGoods) {
        var a = this.account(id);
        if (a == null || a.retired || now - a.lastWork < WORK_INTERVAL) return false;
        var job = a.profession; var product = job.product();
        if (produceGoods && job == Profession.FISHER) return false;
        if (produceGoods && (a.stock(product) + job.outputCount() > MAX_STOCK
                || job.inputs().entrySet().stream().anyMatch(e -> a.stock(e.getKey()) < e.getValue()))) return false;
        if (produceGoods) {
            job.inputs().forEach((good, count) -> a.stock.put(good, a.stock(good) - count));
            a.stock.put(product, a.stock(product) + job.outputCount());
        }
        int wage = (int) Math.min(WAGE, this.treasury);
        this.treasury -= wage; a.coins += wage; a.lastWork = now; a.revision++; this.setDirty(); return true;
    }

    /** Deposit real harvested crops into the household ledger without minting money. */
    public int deposit(UUID id, HumanCommodity good, int count) {
        var a = this.account(id);
        if (a == null || a.retired || count <= 0) return 0;
        int added = Math.min(MAX_STOCK - a.stock(good), count);
        if (added <= 0) return 0;
        a.stock.put(good, a.stock(good) + added); a.revision++; this.setDirty(); return added;
    }

    /** Called only after real raw fish has arrived at a stove. One charcoal cooks up to eight. */
    public int cookFish(UUID id, int rawCount) {
        var a = this.account(id);
        if (a == null || a.retired || a.profession != Profession.FISHER || rawCount <= 0
                || a.stock(HumanCommodity.CHARCOAL) < 1) return 0;
        int cooked = Math.min(Math.min(rawCount, 8), MAX_STOCK - a.stock(HumanCommodity.FISH));
        if (cooked <= 0) return 0;
        a.stock.put(HumanCommodity.CHARCOAL, a.stock(HumanCommodity.CHARCOAL) - 1);
        a.stock.put(HumanCommodity.FISH, a.stock(HumanCommodity.FISH) + cooked);
        a.revision++; this.setDirty(); return cooked;
    }

    /** Daily village ration: one authoritative claim per resident per game day. */
    public boolean ration(UUID id, long day) {
        var a = this.account(id);
        if (a == null || a.retired || a.lastRationDay >= day) return false;
        a.lastRationDay = day; a.revision++; this.setDirty(); return true;
    }

    public void conflict(UUID injured, UUID attacker, long now) {
        var victim = this.account(injured); var source = this.account(attacker);
        if (victim == null || source == null || victim == source || victim.retired || source.retired) return;
        victim.contact(attacker, -20, false, false, now);
        source.contact(injured, -5, false, false, now); this.setDirty();
    }

    /** Supplies are consumed only here; the runtime applies the matching existing food component. */
    public boolean consume(UUID id, HumanCommodity good, long now) {
        var a = this.account(id);
        if (a == null || a.retired || a.stock(good) < 1) return false;
        if (good.nutrition == 0) {
            long interval = good.householdInterval();
            long previous = good == HumanCommodity.BOOK ? a.lastRead : a.householdUse.getOrDefault(good, 0L);
            if (interval == 0 || now - previous < interval || (good != HumanCommodity.BOOK && a.forSale(good) < 1)) return false;
            a.householdUse.put(good, now);
        }
        a.stock.put(good, a.stock(good) - 1); a.revision++;
        if (good == HumanCommodity.BOOK) a.lastRead = now;
        this.setDirty(); return true;
    }

    public Quote quote(UUID seller, UUID buyer, HumanCommodity good, int nutrition, long now) {
        var s = this.account(seller); var b = this.account(buyer);
        if (s == null || b == null || seller.equals(buyer) || s.retired || b.retired || s.forSale(good) < 1) return null;
        int surplus = s.forSale(good);
        int scarcity = surplus < 3 ? 150 : surplus > 12 ? 70 : 100;
        int urgency = good.nutrition > 0 && nutrition <= 6 ? 130 : 100;
        int friendship = 100 - Math.clamp(s.trust(buyer), -50, 50) / 2;
        int price = Math.clamp((good.basePrice * scarcity * urgency * friendship + 999999) / 1_000_000, 1, good.basePrice * 4);
        return new Quote(seller, buyer, good, price, s.revision, b.revision, now + 600);
    }

    /** Both wallets, both stocks, tax and receipt change on the server thread in one SavedData mutation. */
    public boolean trade(Quote quote, long now) {
        if (quote == null || now > quote.expires()) return false;
        var s = this.account(quote.seller()); var b = this.account(quote.buyer());
        if (s == null || b == null || s == b || s.retired || b.retired || quote.price() <= 0
                || s.revision != quote.sellerRevision() || b.revision != quote.buyerRevision()
                || s.forSale(quote.good()) < 1 || b.stock(quote.good()) >= MAX_STOCK || b.coins < quote.price()) return false;
        int tax = quote.price() >= 3 ? Math.max(1, quote.price() / 10) : 0;
        b.coins -= quote.price(); s.coins += quote.price() - tax; this.treasury += tax;
        s.stock.put(quote.good(), s.stock(quote.good()) - 1); b.stock.put(quote.good(), b.stock(quote.good()) + 1);
        s.contact(quote.buyer(), 2, true, false, now); b.contact(quote.seller(), 2, true, false, now);
        s.revision++; b.revision++;
        this.receipts.add(new Receipt(++this.sequence, quote.seller(), quote.buyer(), quote.good(), quote.price(), tax, now));
        if (this.receipts.size() > 64) this.receipts.removeFirst();
        this.setDirty(); return true;
    }

    public void meet(UUID first, UUID second, long now) {
        var a = this.account(first); var b = this.account(second);
        if (a == null || b == null || a == b || a.retired || b.retired) return;
        var old = a.relations.get(second);
        if (old != null && now - old.lastContact() < 1200) return;
        a.contact(second, 1, false, false, now); b.contact(first, 1, false, false, now); this.setDirty();
    }

    public boolean help(UUID donor, UUID recipient, HumanCommodity food, long now) {
        var a = this.account(donor); var b = this.account(recipient);
        if (a == null || b == null || a == b || a.retired || b.retired || food.nutrition == 0
                || a.trust(recipient) < 10 || a.forSale(food) < 1 || b.stock(food) >= MAX_STOCK
                || now - b.lastAid < 24000) return false;
        a.stock.put(food, a.stock(food) - 1); b.stock.put(food, b.stock(food) + 1);
        a.contact(recipient, 3, false, true, now); b.contact(donor, 6, false, true, now);
        b.lastAid = now; a.revision++; b.revision++; this.setDirty(); return true;
    }

    public boolean relief(UUID id, long now) {
        var a = this.account(id);
        if (a == null || a.retired || a.coins >= 4 || this.treasury == 0 || now - a.lastAid < 24000) return false;
        int amount = (int) Math.min(6, this.treasury);
        this.treasury -= amount; a.coins += amount; a.lastAid = now; a.revision++; this.setDirty(); return true;
    }

    /** Deceased residents retain an estate, including coins, so death cannot destroy or reissue money. */
    public void retire(UUID id) {
        var a = this.account(id);
        if (a != null && !a.retired) {
            a.retired = true;
            a.revision++;
            this.rosterRevision++;
            this.setDirty();
        }
    }
}
