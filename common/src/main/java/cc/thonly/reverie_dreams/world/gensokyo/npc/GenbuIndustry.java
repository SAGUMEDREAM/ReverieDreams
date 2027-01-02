package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.item.prop.GenbuDevice.Type;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/** Independent from the v1 slot map. A missing file starts with the guild's opening inventory. */
final class GenbuIndustry extends SavedData {
    static final int RANGE = 1, SCAN = 2;
    static final int LIMIT = 24;

    record Member(int tier, int trials, Type order, long filled) {
        static final Member NEW = new Member(0, 0, Type.KIT, Long.MIN_VALUE);
        static final Codec<Member> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.intRange(0, 2).fieldOf("research").forGetter(Member::tier),
                Codec.intRange(0, 3).fieldOf("trials").forGetter(Member::trials),
                Codec.STRING.comapFlatMap(id -> {
                    for (Type type : Type.values()) if (id.equals(type.id())) return DataResult.success(type);
                    return DataResult.<Type>error(() -> "Unknown Genbu device " + id);
                }, Type::id).fieldOf("order").forGetter(Member::order),
                Codec.LONG.fieldOf("filled").forGetter(Member::filled)).apply(i, Member::new));

        Member next() {
            var all = Type.values();
            return new Member(tier, trials, all[(order.ordinal() + 1) % all.length], filled);
        }

        Member tested(int trial) { return new Member(tier, trials | trial, order, filled); }
        Member delivered(long day) { return new Member(tier, trials, order, day); }
        int standingNeeded() { return tier == 0 ? 3 : 8; }

        Member study(int standing) {
            if (tier >= 2 || standing < standingNeeded() || (trials & RANGE) == 0
                    || tier == 1 && (trials & SCAN) == 0) return this;
            return new Member(tier + 1, trials, order, filled);
        }
    }

    // Every machine consumes only the previous stage's output. Full buffers apply back pressure.
    record Stock(int salvage, int parts, int assembled, int checked, int goods, int meals, int condition) {
        private static final Codec<Integer> COUNT = Codec.intRange(0, LIMIT);
        static final Codec<Stock> CODEC = RecordCodecBuilder.create(i -> i.group(
                COUNT.fieldOf("salvage").forGetter(Stock::salvage),
                COUNT.fieldOf("parts").forGetter(Stock::parts),
                COUNT.fieldOf("assembled").forGetter(Stock::assembled),
                COUNT.fieldOf("checked").forGetter(Stock::checked),
                COUNT.fieldOf("goods").forGetter(Stock::goods),
                COUNT.fieldOf("meals").forGetter(Stock::meals),
                Codec.intRange(0,100).fieldOf("condition").forGetter(Stock::condition)).apply(i, Stock::new));
        static final Stock OPENING = new Stock(4, 2, 1, 0, 6, 6, 100);

        Stock shift(boolean wetCrew, boolean engineer, boolean optical, boolean guard, boolean power,
                    boolean food, boolean cargo, Occasion event) {
            int supply = salvage, spares = parts, builds = assembled, tested = checked;
            int stock = goods, lunch = meals, health = condition;
            if (cargo && tested > 0 && stock < LIMIT) {
                tested--;
                stock++;
            }
            if (food && lunch < LIMIT) lunch++;
            if (power && optical && guard && builds > 0 && tested < LIMIT) {
                builds--;
                tested++;
            }
            if (engineer && health < 30 && supply > 0) {
                supply--;
                health += 45;
            } else if (power && engineer && health > 0 && event != Occasion.JAM) {
                if (spares > 0 && lunch > 0 && builds < LIMIT) {
                    spares--;
                    lunch--;
                    builds++;
                    health = Math.max(0, health - (event == Occasion.LEAK ? 12 : 3));
                }
                if (supply > 0 && spares < LIMIT) {
                    supply--;
                    spares++;
                }
            }
            if (wetCrew) supply = Math.min(LIMIT, supply + (event == Occasion.SALVAGE ? 3 : 1));
            return new Stock(supply, spares, builds, tested, stock, lunch, health);
        }

        Stock sold() {
            if (goods <= 0) throw new IllegalStateException("Empty guild inventory");
            return new Stock(salvage, parts, assembled, checked, goods-1, meals, condition);
        }
        Stock feed(int count) {
            return new Stock(salvage, parts, assembled, checked, goods, Math.min(LIMIT, meals+count), condition);
        }
        Stock serviced() { return new Stock(salvage, parts, assembled, checked, goods, meals, 100); }
    }

    enum Occasion {
        QUIET, SHORTAGE, LEAK, SALVAGE, EXHIBITION, SALUTE, GLITCH, JAM, MIDNIGHT;
        private static final Occasion[] DAY = {SHORTAGE, LEAK, SALVAGE, EXHIBITION, SALUTE, GLITCH, JAM};

        static Occasion at(long seed, long clock) {
            int t = Math.floorMod(clock, 24000);
            if (t >= 18000 && t < 19200) return MIDNIGHT;
            if (t < 1000 || t >= 13000 || (t-1000) % 4000 >= 1200) return QUIET;
            long window = Math.floorDiv(clock, 24000) * 3 + (t-1000)/4000;
            return DAY[new Random(seed ^ window * 0x9e3779b97f4a7c15L).nextInt(DAY.length)];
        }

        int price(Type order) { return order.price - (this == EXHIBITION ? 2 : 0); }
        int reward() { return this == SHORTAGE ? 8 : 4; }
    }

    static final Codec<GenbuIndustry> CODEC = RecordCodecBuilder.create(i -> i.group(
            Stock.CODEC.fieldOf("stock").forGetter(GenbuIndustry::stock),
            Codec.unboundedMap(UUIDUtil.STRING_CODEC, Member.CODEC).fieldOf("members")
                    .forGetter(data -> Map.copyOf(data.members))).apply(i, GenbuIndustry::new));
    private static final SavedDataType<GenbuIndustry> TYPE = new SavedDataType<>(
            ReverieDreams.id("genbu_industry"), () -> new GenbuIndustry(Stock.OPENING, Map.of()), CODEC, DataFixTypes.LEVEL);
    private final Map<UUID, Member> members;
    private Stock stock;

    GenbuIndustry(Stock stock, Map<UUID, Member> members) {
        this.stock = stock;
        this.members = new HashMap<>(members);
    }

    static GenbuIndustry get(ServerLevel level) { return level.getDataStorage().computeIfAbsent(TYPE); }
    Stock stock() { return stock; }
    void update(Stock next) {
        if (!stock.equals(next)) {
            stock = next;
            setDirty();
        }
    }
    Member member(UUID id) { return members.getOrDefault(id, Member.NEW); }
    void save(UUID id, Member member) {
        if (!member(id).equals(member)) {
            members.put(id, member);
            setDirty();
        }
    }
}
