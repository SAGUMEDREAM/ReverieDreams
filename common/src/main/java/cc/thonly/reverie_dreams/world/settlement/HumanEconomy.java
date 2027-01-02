package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.HumanEntity;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/** Loaded residents only: constant-size decisions, local seller index, no all-pairs or forced chunks. */
public final class HumanEconomy {
    private static final List<HumanCommodity> FOODS = List.of(HumanCommodity.TOFU, HumanCommodity.FISH,
            HumanCommodity.BREAD, HumanCommodity.CARROT, HumanCommodity.RICE, HumanCommodity.SOYBEAN);
    public static final int DECISIONS_PER_TICK = 8;
    public static final int SEARCH_RADIUS = SettlementGroundNavigation.RESIDENCE_RANGE;
    private static final int DAY_TICKS = 24_000;
    private static final Map<ServerLevel, Village> VILLAGES = new WeakHashMap<>();
    private final HumanEntity human;
    private long nextDecision, nextRegistration, lastBiology = -1;
    private Visit visit;
    private int sellerChecks;
    private String activity = "尚未登记";

    record Visit(HumanEconomyData.Quote quote, UUID walker, UUID partner) {
        boolean current(Visit mine, Visit theirs, long now) {
            // A later appointment can have identical terms but owns a different trip.
            return mine == this && theirs == this && now <= quote.expires();
        }
    }
    record Presence(BlockPos position, long seen) {}
    private static final class Village {
        HumanEconomyData data;
        long tick = -1;
        int decisions;
        final Map<UUID, Presence> active = new HashMap<>();
        final Map<Long, EnumMap<HumanCommodity, LinkedHashSet<UUID>>> offers = new HashMap<>();
        final Map<UUID, Long> indexedSector = new HashMap<>();
        boolean take(long now) {
            if (this.tick != now) { this.tick = now; this.decisions = 0; }
            if (this.decisions == DECISIONS_PER_TICK) return false;
            this.decisions++; return true;
        }
        void forget(UUID id) {
            Long old = this.indexedSector.remove(id);
            if (old != null) {
                var previous = this.offers.get(old);
                if (previous != null) {
                    previous.values().forEach(ids -> ids.remove(id));
                    if (previous.values().stream().allMatch(Set::isEmpty)) this.offers.remove(old);
                }
            }
            this.active.remove(id);
        }
        void observe(HumanEntity human, HumanEconomyData.Account account, BlockPos post, long now) {
            UUID id = human.getUUID();
            this.forget(id);
            if (post == null || !ready(human) || !working(human) || human.position().distanceToSqr(Vec3.atBottomCenterOf(post)) > 2.25) return;
            this.active.put(id, new Presence(post, now));
            long sector = sector(post.getX() >> 5, post.getZ() >> 5);
            this.indexedSector.put(id, sector);
            var local = this.offers.computeIfAbsent(sector, unused -> new EnumMap<>(HumanCommodity.class));
            for (var good : HumanCommodity.values()) if (account.forSale(good) > 0)
                local.computeIfAbsent(good, unused -> new LinkedHashSet<>()).add(id);
        }
        List<UUID> sellers(BlockPos position, HumanCommodity good) {
            var result = new ArrayList<UUID>();
            int sx = position.getX() >> 5, sz = position.getZ() >> 5;
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
                var local = this.offers.get(sector(sx + dx, sz + dz));
                var ids = local == null ? null : local.get(good);
                if (ids == null || ids.isEmpty()) continue;
                var iterator = ids.iterator();
                UUID rotate = iterator.next(); iterator.remove(); ids.add(rotate);
                for (UUID id : ids) { result.add(id); if (result.size() == 32) return result; }
            }
            return result;
        }
    }

    public HumanEconomy(HumanEntity human) { this.human = human; }
    public String activity() { return this.activity; }
    /** Only show props on the way to a job or at the post, including outdoor jobs. */
    public Item workTool() {
        if (this.human.isChild()) return Items.AIR;
        if (!(this.human.level() instanceof ServerLevel level) || this.visit != null
                || this.human.residenceBed() == null || this.human.residenceLeisure() != null
                || this.human.isTame() || !this.human.isAlive()) return Items.AIR;
        var post = post(this.human);
        if (this.human.residenceActivity().startsWith("job_") && ready(this.human) && working(this.human)) {
            var jobData = existing(level);
            var worker = jobData == null ? null : jobData.account(this.human.getUUID());
            if (worker != null && !worker.retired()) return toolFor(worker.profession(), this.human.getUUID());
        }
        if (post == null) return Items.AIR;
        boolean onDuty = switch (this.human.residenceActivity()) {
            case "going_to_post" -> true;
            case "at_workstation", "daytime_activity" ->
                    this.human.position().distanceToSqr(Vec3.atBottomCenterOf(post)) <= 2.25;
            default -> false;
        };
        if (!onDuty || !ready(this.human) || !working(this.human)) return Items.AIR;
        var data = existing(level);
        var account = data == null ? null : data.account(this.human.getUUID());
        if (account == null || account.retired() || HumanFarmGoal.agricultural(account.profession())) return Items.AIR;
        return toolFor(account.profession(), this.human.getUUID());
    }

    /** Stable across reloads. Pick variants independently of the profession assignment. */
    public static Item toolFor(HumanEconomyData.Profession profession, UUID id) {
        int variant = Integer.rotateRight(id.hashCode(), 8);
        boolean alternate = (variant & 1) != 0;
        return switch (profession) {
            case GROWER, FARMER, RICE_GROWER, BEAN_GROWER -> switch (Math.floorMod(id.hashCode(), 3)) {
                case 0 -> Items.WOODEN_HOE;
                case 1 -> Items.STONE_HOE;
                default -> Items.IRON_HOE;
            };
            case FORESTER -> alternate ? Items.IRON_AXE : Items.STONE_AXE;
            case BAMBOO_CUTTER -> alternate ? Items.STONE_AXE : Items.WOODEN_AXE;
            case FISHER -> Items.FISHING_ROD;
            case HUNTER -> alternate ? Items.BOW : Items.CROSSBOW;
            case SHEPHERD -> Items.SHEARS;
            case SPINNER -> alternate ? Items.STRING : Items.SHEARS;
            case TANNER -> alternate ? Items.BRUSH : Items.SHEARS;
            case SCRIBE -> alternate ? Items.FEATHER : Items.WRITABLE_BOOK;
            case PAPERMAKER -> alternate ? Items.BRUSH : Items.PAPER;
            case BAKER -> alternate ? Items.WHEAT : Items.BOWL;
            case TOFU_MAKER -> alternate ? Items.WATER_BUCKET : Items.BOWL;
            case CHARCOAL_BURNER -> alternate ? Items.IRON_SHOVEL : Items.FLINT_AND_STEEL;
        };
    }

    public boolean enrolled() {
        if (this.human.isChild()) return false;
        if (!(this.human.level() instanceof ServerLevel level)) return false;
        var data = existing(level);
        var account = data == null ? null : data.account(this.human.getUUID());
        return account != null && !account.retired();
    }
    public static HumanEconomyData existing(ServerLevel level) { return level.getDataStorage().get(HumanEconomyData.TYPE); }
    public static boolean participates(HumanEntity human) { return human.economy().enrolled(); }
    private static long sector(int x, int z) { return ((long) x << 32) ^ (z & 0xffffffffL); }

    public void tick() {
        if (this.human.isChild()) { this.cancelVisit(); this.unload(); return; }
        if (!(this.human.level() instanceof ServerLevel level) || this.human.residenceBed() == null
                || !this.human.isAlive() || this.human.isTame()) return;
        long now = level.getGameTime();
        if (now < this.nextDecision) return;
        var data = existing(level);
        var account = data == null ? null : data.account(this.human.getUUID());
        if (account == null) {
            if (now < this.nextRegistration) return;
            this.nextRegistration = now + 200 + Math.floorMod(this.human.getUUID().hashCode(), 100);
            if (!(level.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator generator)) return;
            var structures = generator.prepareAuthoredStructures(level);
            if (!structures.isDone() || structures.isCompletedExceptionally()
                    || !structures.join().humanResidenceAt(this.human.residenceBed())) return;
            data = level.getDataStorage().computeIfAbsent(HumanEconomyData.TYPE);
            account = data.enroll(this.human.getUUID(), this.human.residenceBed(), now);
        }
        if (account.retired() || !account.home().equals(this.human.residenceBed())) return;
        Village village = VILLAGES.computeIfAbsent(level, unused -> new Village());
        if (village.data != data) {
            village.data = data; village.offers.clear(); village.active.clear(); village.indexedSector.clear();
            this.cancelVisit();
        }
        if (!village.take(now)) return;
        this.nextDecision = now + 80 + Math.floorMod(this.human.getUUID().hashCode(), 40);
        this.sellerChecks = 32;
        this.biology(level, data, now);
        if (!ready(this.human)) { this.cancelVisit(); village.observe(this.human, account, null, now); return; }
        BlockPos post = post(this.human);
        village.observe(this.human, account, post, now);
        if (this.visit != null) {
            if (now > this.visit.quote().expires() || !working(this.human)) this.cancelVisit();
            else return;
        }
        int nutrition = this.human.getFoodData().getNutrition();
        if (nutrition <= 6) data.relief(this.human.getUUID(), now);
        if (!working(this.human)) { this.activity = "休息"; return; }
        boolean farmRoutine = this.human.residenceActivity().startsWith("farm_");
        boolean physicalFarmWork = this.human.residenceActivity().equals("farm_working");
        boolean professionRoutine = this.human.residenceActivity().startsWith("job_");
        boolean atWork = physicalFarmWork || !farmRoutine
                && !professionRoutine
                && post != null && this.human.position().distanceToSqr(Vec3.atBottomCenterOf(post)) < 2.25;
        // Dedicated goals now own production. Merely standing by a post cannot create goods.
        if (physicalFarmWork && nutrition > 3 && data.work(this.human.getUUID(), now, false)) {
            this.human.getFoodData().setExhaustionLevel(this.human.getFoodData().getExhaustionLevel() + .5f);
            this.activity = "生产" + account.profession().product().label;
        }
        if (atWork) {
            // Rotate the social sample; a larger goods catalog must not multiply neighborhood scans.
            var goods = HumanCommodity.values();
            for (var good : List.of(goods[Math.floorMod(now / 100 + this.human.getUUID().hashCode(), goods.length)])) {
                var candidates = village.sellers(post, good);
                for (UUID other : candidates) {
                    var presence = village.active.get(other);
                    if (!other.equals(this.human.getUUID()) && presence != null && now - presence.seen() < 300
                            && post.distSqr(presence.position()) <= 9) { data.meet(this.human.getUUID(), other, now); break; }
                }
            }
        }
        List<HumanCommodity> needs = new ArrayList<>();
        if (FOODS.stream().mapToInt(account::stock).sum() < 3) {
            int offset = Math.floorMod(now / 100 + this.human.getUUID().hashCode(), FOODS.size());
            for (int i = 0; i < FOODS.size(); i++) needs.add(FOODS.get((offset + i) % FOODS.size()));
        }
        // Stable enum order, bounded by the commodity catalog; no extra entity searches per tick.
        for (var good : HumanCommodity.values()) {
            int input = account.profession().inputs().getOrDefault(good, 0);
            if (input > 0 && account.stock(good) < input * 2) needs.add(good);
        }
        if (nutrition >= 12 && account.coins() > 12) {
            var goods = HumanCommodity.values();
            int offset = Math.floorMod(now / 100 + this.human.getUUID().hashCode(), goods.length);
            for (int i = 0; i < goods.length; i++) {
                var good = goods[(offset + i) % goods.length];
                if (good.householdInterval() > 0 && account.stock(good) <= account.profession().inputs().getOrDefault(good, 0)) {
                    needs.add(good); break;
                }
            }
        }
        for (var good : needs) if (this.findSeller(level, data, village, good, nutrition, now)) return;
        if (nutrition <= 8 && needs.stream().anyMatch(good -> good.nutrition > 0)) this.activity = "寻找可达且有余粮的卖家";
        else if (atWork) this.activity = "在岗，等待采购或顾客";
    }

    /** Deterministic per-resident daily meal: different food and time each game day, reload-safe. */
    static HumanCommodity dailyFood(UUID id, long day) {
        int mixed = id.hashCode() ^ (int) (day * 0x9E3779B1L) ^ (int) (day >>> 32);
        return FOODS.get(Math.floorMod(mixed, FOODS.size()));
    }

    static int dailyMealTime(UUID id, long day) {
        int mixed = id.hashCode() * 31 + (int) day * 17;
        return Math.floorMod(mixed, DAY_TICKS);
    }

    private void dailyRation(HumanEconomyData data, long now) {
        long day = Math.floorDiv(now, (long) DAY_TICKS);
        int time = (int) Math.floorMod(now, (long) DAY_TICKS);
        if (time < dailyMealTime(this.human.getUUID(), day)) return;
        var good = dailyFood(this.human.getUUID(), day);
        var properties = new ItemStack(good.item()).get(DataComponents.FOOD);
        if (properties == null || !data.ration(this.human.getUUID(), day)) return;
        this.human.getFoodData().eat(properties);
        this.human.swing(InteractionHand.MAIN_HAND);
        this.activity = "领取今日口粮：" + good.label;
    }

    private void biology(ServerLevel level, HumanEconomyData data, long now) {
        long elapsed = this.lastBiology < 0 ? 0 : Math.clamp(now - this.lastBiology, 0, 200);
        this.lastBiology = now;
        var food = this.human.getFoodData();
        this.dailyRation(data, now);
        food.setExhaustionLevel(food.getExhaustionLevel() + elapsed * (this.human.isSleeping() ? .001f : .003f));
        if (food.getNutrition() <= 14) {
            for (var good : FOODS) {
                var properties = new ItemStack(good.item()).get(DataComponents.FOOD);
                if (properties != null && data.consume(this.human.getUUID(), good, now)) {
                    food.eat(properties); this.human.swing(InteractionHand.MAIN_HAND);
                    this.activity = "吃" + good.label; break;
                }
            }
        }
        if (food.getNutrition() >= 12 && data.consume(this.human.getUUID(), HumanCommodity.BOOK, now)) this.activity = "读书";
        if (food.getNutrition() >= 12) for (var good : HumanCommodity.values())
            if (good != HumanCommodity.BOOK && good.householdInterval() > 0)
                data.consume(this.human.getUUID(), good, now);
        if (food.getNutrition() == 0) {
            float minimumHealth = switch (level.getDifficulty()) { case HARD -> 0; case NORMAL -> 1; default -> 10; };
            if (level.getDifficulty() != Difficulty.PEACEFUL && this.human.getHealth() > minimumHealth)
                this.human.hurtServer(level, this.human.damageSources().starve(), Math.min(1, this.human.getHealth() - minimumHealth));
        }
    }

    private boolean findSeller(ServerLevel level, HumanEconomyData data, Village village, HumanCommodity good, int nutrition, long now) {
        HumanEntity best = null;
        HumanEconomyData.Quote quote = null;
        double score = Double.MAX_VALUE;
        int checked = 0;
        boolean fixedBuyer = SettlementPilotData.hasAssignment(this.human);
        for (UUID id : village.sellers(this.human.blockPosition(), good)) {
            var presence = village.active.get(id);
            if (presence == null || now - presence.seen() > 300 || this.human.getUUID().equals(id)
                    || !withinSearchRange(this.human.blockPosition(), presence.position())) continue;
            if (++checked > 8 || this.sellerChecks-- <= 0) break;
            if (!(level.getEntity(id) instanceof HumanEntity seller) || !ready(seller)
                    || seller.economy().visit != null || !working(seller)
                    || !withinSearchRange(this.human.blockPosition(), seller.blockPosition())
                    || fixedBuyer && SettlementPilotData.hasAssignment(seller) && !canHandoff(this.human, seller)) continue;
            var candidate = data.quote(id, this.human.getUUID(), good, nutrition, now);
            if (candidate == null) continue;
            var buyerAccount = data.account(this.human.getUUID());
            boolean gift = good.nutrition > 0 && nutrition <= 6 && buyerAccount.coins() < candidate.price()
                    && data.account(id).trust(this.human.getUUID()) >= 10;
            if (candidate.price() > buyerAccount.coins() && !gift) continue;
            double rating = candidate.price() * 4 + this.human.distanceToSqr(seller) / 64 - buyerAccount.trust(id) * .1;
            if (rating < score) { best = seller; quote = candidate; score = rating; }
        }
        if (best == null) return false;
        if (canHandoff(this.human, best)) {
            this.settle(level, best, quote, now); return true;
        }
        HumanEntity walker = this.human;
        HumanEntity partner = best;
        if (fixedBuyer) {
            walker = best; partner = this.human;
        }
        this.beginVisit(new Visit(quote, walker.getUUID(), partner.getUUID()), best);
        this.activity = "采购" + good.label; best.economy().activity = "接待居民采购";
        return true;
    }

    static boolean withinSearchRange(BlockPos buyer, BlockPos seller) {
        return buyer.distSqr(seller) <= SEARCH_RADIUS * SEARCH_RADIUS;
    }

    void beginVisit(Visit visit, HumanEntity partner) {
        this.visit = visit;
        partner.economy().visit = visit;
    }

    void complete(ServerLevel level, HumanEntity partner, HumanEconomyData.Quote quote, long now) {
        if (this.visit == null || this.visit.quote() != quote
                || !this.visit.current(this.visit, partner.economy().visit, now)) return;
        this.settle(level, partner, quote, now);
    }

    private void settle(ServerLevel level, HumanEntity partner, HumanEconomyData.Quote quote, long now) {
        var data = existing(level);
        if (data == null || !ready(this.human) || !ready(partner) || !working(this.human) || !working(partner)
                || !canHandoff(this.human, partner)) return;
        var buyer = data.account(quote.buyer());
        var buyerEntity = level.getEntity(quote.buyer());
        int nutrition = buyerEntity instanceof HumanEntity human ? human.getFoodData().getNutrition() : 20;
        var currentQuote = data.quote(quote.seller(), quote.buyer(), quote.good(), nutrition, now);
        if (currentQuote == null) {
            this.cancelVisit();
            this.activity = "采购取消：库存或余额已变化";
            return;
        }
        boolean starving = buyerEntity instanceof HumanEntity human && human.getFoodData().getNutrition() <= 6;
        boolean completed;
        if (buyer != null && buyer.coins() < currentQuote.price() && starving)
            completed = data.help(currentQuote.seller(), currentQuote.buyer(), currentQuote.good(), now);
        else
            completed = data.trade(currentQuote, now);
        this.cancelVisit();
        this.activity = completed ? "采购完成" : "采购取消：交易条件已变化";
    }

    Visit visit() { return this.visit; }
    public void cancelVisit() {
        var old = this.visit; this.visit = null;
        if (old == null || !(this.human.level() instanceof ServerLevel level)) return;
        UUID other = this.human.getUUID().equals(old.walker()) ? old.partner() : old.walker();
        if (level.getEntity(other) instanceof HumanEntity partner && partner.economy().visit == old) partner.economy().visit = null;
    }
    public void die() {
        this.cancelVisit();
        if (this.human.level() instanceof ServerLevel level) { var data = existing(level); if (data != null) data.retire(this.human.getUUID()); }
    }
    public void unload() {
        this.cancelVisit();
        if (this.human.level() instanceof ServerLevel level) {
            var village = VILLAGES.get(level);
            if (village != null) village.forget(this.human.getUUID());
        }
    }
    static boolean ready(HumanEntity human) {
        if (human.isChild()) return false;
        var pilot = SettlementPilotData.existingFor(human);
        if (pilot != null && pilot.haul(human.getUUID()) != null) return false;
        var damage = human.getLastDamageSource();
        boolean injured = human.hurtTime > 0 && (damage == null || !damage.is(DamageTypes.STARVE));
        return !SettlementDutyGoal.isInterrupted(human) && !human.isOnFire() && !injured
                && !human.settlementTradeSession().isActive();
    }
    static boolean canHandoff(HumanEntity first, HumanEntity second) {
        return first.distanceToSqr(second) <= 9 && Math.abs(first.getY() - second.getY()) < 1.5
                && first.hasLineOfSight(second);
    }
    static boolean working(HumanEntity human) {
        var data = SettlementPilotData.existingFor(human);
        var member = data == null ? null : data.member(human.getUUID());
        var layout = data == null ? null : data.layoutFor(member);
        var routine = layout == null ? null : layout.routines().get(member.role());
        return (routine == null ? HumanResidenceGoal.routine(human) : routine).isWorking(((ServerLevel) human.level()).getOverworldClockTime());
    }
    static BlockPos post(HumanEntity human) {
        if(human.residenceActivity().equals("farm_working"))return human.blockPosition();
        var data = SettlementPilotData.existingFor(human);
        var trade = data == null ? null : data.trade(human.getUUID());
        return trade == null ? human.residencePost() : trade.position();
    }
}
