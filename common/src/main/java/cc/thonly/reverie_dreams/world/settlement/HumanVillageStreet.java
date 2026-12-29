package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.HumanEntity;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Six persistent home slots around the generated shop; arrivals fill confirmed death vacancies only. */
public final class HumanVillageStreet {
    static final Identifier ROUTE = Identifier.parse("reverie_dreams:human_village_book_route");
    static final Identifier CARRIER = Identifier.parse("reverie_dreams:resident_book_carrier");
    private static final Identifier SOURCE = Identifier.parse("reverie_dreams:book_supply");
    private static final Identifier DESTINATION = Identifier.parse("reverie_dreams:book_delivery");
    private static final Identifier HOME = Identifier.parse("reverie_dreams:carrier_home");
    private static final Identifier POST = Identifier.parse("reverie_dreams:carrier_post");

    public record Resident(UUID id, BlockPos home, int slot, @Nullable BlockPos post, boolean deceased) {
        static final Codec<Resident> CODEC = RecordCodecBuilder.create(i -> i.group(
                UUIDUtil.STRING_CODEC.fieldOf("id").forGetter(Resident::id),
                BlockPos.CODEC.fieldOf("home").forGetter(Resident::home),
                Codec.intRange(0, 5).fieldOf("slot").forGetter(Resident::slot),
                BlockPos.CODEC.optionalFieldOf("post").forGetter(r -> Optional.ofNullable(r.post)),
                Codec.BOOL.optionalFieldOf("deceased", false).forGetter(Resident::deceased)
        ).apply(i, (id, home, slot, post, deceased) -> new Resident(id, home, slot, post.orElse(null), deceased)));
    }

    public record Supply(BlockPos chest, BlockPos approach) {
        private static final Codec<Supply> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockPos.CODEC.fieldOf("chest").forGetter(Supply::chest),
                BlockPos.CODEC.fieldOf("approach").forGetter(Supply::approach)).apply(i, Supply::new));
    }

    public static final class State extends SavedData {
        public static final Codec<State> CODEC = RecordCodecBuilder.create(i -> i.group(
                Resident.CODEC.listOf().optionalFieldOf("residents", List.of()).forGetter(s -> s.residents),
                Supply.CODEC.optionalFieldOf("supply").forGetter(s -> Optional.ofNullable(s.supply)),
                Codec.BOOL.optionalFieldOf("paused", false).forGetter(s -> s.paused)
        ).apply(i, State::new));
        public static final SavedDataType<State> TYPE = new SavedDataType<>(
                Identifier.parse("reverie_dreams:human_village_street"), () -> new State(List.of(), Optional.empty(), false),
                CODEC, DataFixTypes.LEVEL);
        private final List<Resident> residents = new ArrayList<>();
        private Supply supply;
        private boolean paused;
        private long nextRoute;
        private int routeStep;
        private int entrance;
        private boolean routeVerified;
        private UUID carrierCandidate;
        private long carrierCandidateUntil;
        private String status = "未指定供货箱";

        private State(List<Resident> residents, Optional<Supply> supply, boolean paused) {
            this.residents.addAll(residents);
            this.supply = supply.orElse(null);
            this.paused = paused;
        }
        public List<Resident> residents() { return List.copyOf(this.residents); }
        public @Nullable Supply supply() { return this.supply; }
        public String status() { return this.paused ? "已暂停自动补货；在途货物保留" : this.status; }
        public boolean paused() { return this.paused; }
        public @Nullable Resident resident(UUID id) { return this.residents.stream().filter(r -> r.id.equals(id)).findFirst().orElse(null); }
        public @Nullable Resident carrier() { return this.residents.stream().filter(r -> r.slot == 1).findFirst().orElse(null); }
    }

    private HumanVillageStreet() {}
    public static @Nullable State existing(ServerLevel level) { return level.getDataStorage().get(State.TYPE); }

    static @Nullable Resident resident(HumanEntity human) {
        if (!(human.level() instanceof ServerLevel level)) return null;
        var state = existing(level);
        return state == null ? null : state.resident(human.getUUID());
    }

    /** Shop hours remain fixed. The other five have stable, visibly different departures/returns. */
    static SettlementPilotData.Routine routine(Resident resident) {
        return switch (resident.slot) {
            case 0 -> new SettlementPilotData.Routine(1000, 12000, null);
            case 1 -> new SettlementPilotData.Routine(600, 12500, null);
            case 2 -> new SettlementPilotData.Routine(700, 10800, null);
            case 3 -> new SettlementPilotData.Routine(800, 11600, null);
            case 4 -> new SettlementPilotData.Routine(850, 12800, null);
            case 5 -> new SettlementPilotData.Routine(950, 13600, null);
            default -> throw new IllegalArgumentException("Street slot outside [0,5]");
        };
    }

    /** Called on a staggered entity timer. One candidate may enrol; the six slots survive unload/death. */
    public static void tick(HumanEntity human) {
        if (!(human.level() instanceof ServerLevel level) || human.residenceBed() == null
                || human.isTame() || !human.isAlive()) return;
        long now = level.getGameTime();
        if (Math.floorMod(now + human.getUUID().hashCode(), 60) != 0) return;
        var shopState = level.getDataStorage().get(HumanVillageShop.State.TYPE);
        var shop = shopState == null ? null : shopState.binding();
        if (shop == null) return;
        var state = level.getDataStorage().computeIfAbsent(State.TYPE);
        enrol(level, state, human, shop);
        var member = state.resident(human.getUUID());
        if (member != null && member.slot == 1 && !member.deceased) tickRoute(level, state, human, shop, now);
    }

    private static void enrol(ServerLevel level, State state, HumanEntity human, HumanVillageShop.Binding shop) {
        if (state.resident(human.getUUID()) != null) return;
        boolean owner = human.getUUID().equals(shop.resident());
        if (owner) {
            state.residents.add(new Resident(human.getUUID(), human.residenceBed(), 0, shop.locations().post(), false));
            state.setDirty();
        } else if (state.residents.size() < 6 && state.residents.stream().anyMatch(r -> r.slot == 0)
                && !SettlementPilotData.hasAssignment(human)
                && human.residenceBed().distSqr(shop.locations().post()) <= 40 * 40
                && state.residents.stream().noneMatch(r -> r.home.equals(human.residenceBed()))
                && level.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator generator) {
            var structures = generator.prepareAuthoredStructures(level);
            if (structures.isDone() && !structures.isCompletedExceptionally() && structures.join().humanResidenceAt(human.residenceBed())
                    && (state.carrier() != null || reachableCarrier(level, state, human, shop))) register(state, human);
        }
    }

    /** Reserve the first carrier slot only after both directions to this shop have been checked. */
    private static boolean reachableCarrier(ServerLevel level, State state, HumanEntity human, HumanVillageShop.Binding shop) {
        long now = level.getGameTime();
        if (now >= state.carrierCandidateUntil) state.carrierCandidate = null;
        if (state.carrierCandidate != null && !state.carrierCandidate.equals(human.getUUID())) return false;
        boolean returning = state.carrierCandidate != null;
        BlockPos from = returning ? shop.locations().post() : HumanDoorPassage.standingNode(level, human.residenceBed());
        if (from == null) return false;
        var targets = returning ? SettlementBed.humanApproaches(level, human.residenceBed()) : List.of(shop.locations().post());
        var search = ((SettlementGroundNavigation) human.getNavigation()).findResidencePath(level, targets, from);
        if (search.result() == SettlementGroundNavigation.StartResult.BUDGET_EXHAUSTED) return false;
        if (search.result() != SettlementGroundNavigation.StartResult.STARTED) { state.carrierCandidate = null; return false; }
        if (!returning) {
            state.carrierCandidate = human.getUUID(); state.carrierCandidateUntil = now + 240;
            return false;
        }
        state.carrierCandidate = null;
        return true;
    }

    /** Also used by native fixtures after they supply actual independent beds. */
    static boolean register(State state, HumanEntity human) {
        if (state.residents.size() >= 6 || human.residenceBed() == null || !human.isAlive() || human.isTame()
                || SettlementPilotData.hasAssignment(human) || state.resident(human.getUUID()) != null
                || state.residents.stream().anyMatch(r -> r.home.equals(human.residenceBed()))) return false;
        int slot = 1;
        var occupied = state.residents.stream().map(Resident::slot).toList();
        while (occupied.contains(slot)) slot++;
        state.residents.add(new Resident(human.getUUID(), human.residenceBed(), slot, human.residencePost(), false));
        state.setDirty();
        return true;
    }

    static void rememberPost(HumanEntity human, BlockPos post) {
        if (!(human.level() instanceof ServerLevel level)) return;
        var state = existing(level);
        var old = state == null ? null : state.resident(human.getUUID());
        if (old == null || post.equals(old.post)) return;
        state.residents.set(state.residents.indexOf(old), new Resident(old.id, old.home, old.slot, post, old.deceased));
        state.setDirty();
    }

    static boolean reserved(ServerLevel level, UUID self, BlockPos position) {
        var state = existing(level);
        return state != null && state.residents.stream().anyMatch(r -> !r.id.equals(self) && !r.deceased
                && r.post != null && r.post.distSqr(position) < 4);
    }

    public static boolean bindSupply(ServerLevel level, BlockPos chest, BlockPos approach) {
        var state = existing(level);
        var shopState = level.getDataStorage().get(HumanVillageShop.State.TYPE);
        var shop = shopState == null ? null : shopState.binding();
        var data = level.getDataStorage().get(SettlementPilotData.TYPE);
        var carrier = state == null ? null : state.carrier();
        if (!level.getServer().isSameThread() || carrier == null || carrier.deceased || shop == null
                || data != null && data.haul(carrier.id) != null
                || chest.equals(shop.locations().goods()) || chest.equals(shop.locations().till())
                || chest.getY() != approach.getY() || chest.distManhattan(approach) != 1
                || !SettlementChestInventory.isAvailable(level, chest)
                || !HumanResidenceGoal.loadedStand(level, approach)
                || !HumanResidenceGoal.allowedActivitySite(level, chest)
                || approach.distSqr(shop.locations().post()) > 40 * 40) return false;
        var old = state.supply;
        var pilot = level.getDataStorage().get(SettlementPilotData.TYPE);
        if (old != null && !old.equals(new Supply(chest, approach)) && pilot != null && pilot.layout(ROUTE) != null) {
            if (level.getEntity(carrier.id) instanceof HumanEntity human) SettlementPilotData.unassign(human);
            else return false;
            pilot.removeLayout(ROUTE);
        }
        state.supply = new Supply(chest.immutable(), approach.immutable());
        state.routeVerified = false; state.routeStep = 0; state.entrance = 0; state.nextRoute = 0;
        state.status = "待搬运者验证住处→供货箱→商店→住处";
        state.setDirty();
        return true;
    }

    public static boolean pause(ServerLevel level, boolean paused) {
        var state = existing(level);
        if (state == null) return false;
        state.paused = paused; state.setDirty();
        return true;
    }

    public static boolean recover(ServerLevel level) {
        var state = existing(level);
        var carrier = state == null ? null : state.carrier();
        if (carrier == null) return false;
        state.paused = true; state.setDirty();
        return SettlementPilotData.cancelHaul(level, carrier.id);
    }

    static void replace(State state, Resident departed, HumanEntity newcomer) {
        state.residents.set(state.residents.indexOf(departed), new Resident(newcomer.getUUID(), departed.home,
                departed.slot, newcomer.residencePost(), false));
        if (departed.slot == 1) {
            state.routeVerified = false; state.routeStep = 0; state.entrance = 0; state.nextRoute = 0;
        }
        state.setDirty();
    }

    public static void died(HumanEntity human) {
        if (!(human.level() instanceof ServerLevel level)) return;
        var state = existing(level);
        var member = state == null ? null : state.resident(human.getUUID());
        if (member == null || member.deceased) return;
        state.residents.set(state.residents.indexOf(member), new Resident(member.id, member.home, member.slot, member.post, true));
        state.setDirty();
        if (member.slot == 0) HumanVillageShop.rememberDepartedOffer(human);
        HumanStreetArrivals.noteDeath(level);
    }

    private static void tickRoute(ServerLevel level, State state, HumanEntity human, HumanVillageShop.Binding shop, long now) {
        var data = SettlementPilotData.getOrCreate(level);
        var haul = data.haul(human.getUUID());
        if (haul != null) { state.status = haul.cargo().isEmpty() ? "补货已安排，前往取货" : "货物在途/等待商品箱空间"; return; }
        if (state.paused || state.supply == null || now < state.nextRoute) return;
        state.nextRoute = now + 60;
        if (!SettlementChestInventory.isAvailable(level, state.supply.chest)
                || !SettlementChestInventory.isAvailable(level, shop.locations().goods())) { state.status = "供货箱或商品箱未加载/不可用，等待"; return; }
        if (!state.routeVerified) {
            validateRoute(level, state, human, shop, now);
            return;
        }
        if (!routine(state.carrier()).isWorking(level.getOverworldClockTime())) { state.status = "搬运者休息"; return; }
        if (SettlementChestInventory.count(level, shop.locations().goods(), new ItemStack(Items.BOOK)) > 0) { state.status = "商店有货，等待售罄"; return; }
        int amount = Math.min(8, SettlementChestInventory.count(level, state.supply.chest, new ItemStack(Items.BOOK)));
        if (amount == 0) { state.status = "供货箱缺少普通书，未取货"; state.nextRoute = now + 200; return; }
        if (SettlementPilotData.queueHaul(human, SOURCE, state.supply.chest, DESTINATION, shop.locations().goods(), new ItemStack(Items.BOOK, amount))) {
            human.economy().cancelVisit();
            state.status = "已安排取书 " + amount + " 本";
        } else state.status = "岗位被更改，补货暂停等待检查";
    }

    private static void validateRoute(ServerLevel level, State state, HumanEntity human, HumanVillageShop.Binding shop, long now) {
        var approaches = Direction.Plane.HORIZONTAL.stream().map(shop.locations().goods()::relative)
                .filter(pos -> !pos.equals(shop.locations().till()) && HumanResidenceGoal.loadedStand(level, pos)).toList();
        if (state.entrance >= approaches.size()) { state.status = "补货路线不可达；等待调整箱位/道路"; state.entrance = 0; state.routeStep = 0; state.nextRoute = now + 600; return; }
        BlockPos destination = approaches.get(state.entrance);
        BlockPos home = HumanDoorPassage.standingNode(level, human.residenceBed());
        if (home == null) { state.status = "搬运者床边不可站立"; state.nextRoute = now + 600; return; }
        BlockPos from = state.routeStep == 0 ? home : state.routeStep == 1 ? state.supply.approach : destination;
        List<BlockPos> targets = state.routeStep == 0 ? List.of(state.supply.approach)
                : state.routeStep == 1 ? List.of(destination) : SettlementBed.humanApproaches(level, human.residenceBed());
        var search = ((SettlementGroundNavigation) human.getNavigation()).findResidencePath(level, targets, from);
        if (search.result() == SettlementGroundNavigation.StartResult.BUDGET_EXHAUSTED) { state.nextRoute = now; return; }
        if (search.result() != SettlementGroundNavigation.StartResult.STARTED) {
            state.entrance++; state.routeStep = 0; state.status = "检查下一处交货站位"; return;
        }
        if (++state.routeStep < 3) { state.status = "往返路线已检查 " + state.routeStep + "/3 段"; return; }
        var data = SettlementPilotData.getOrCreate(level);
        var old = data.member(human.getUUID());
        if (old != null && !ROUTE.equals(old.settlement())) { state.status = "搬运者已有其他岗位"; return; }
        BlockPos post = human.residencePost();
        if (post == null || !HumanResidenceGoal.loadedStand(level, post)) { state.status = "等待搬运者找到日间去处"; state.routeStep = 0; return; }
        var sites = new LinkedHashMap<Identifier, BlockPos>();
        sites.put(SOURCE, state.supply.approach); sites.put(DESTINATION, destination); sites.put(HOME, human.residenceBed()); sites.put(POST, post);
        var work = routine(state.carrier());
        data.putLayout(ROUTE, new SettlementPilotData.Layout(sites,
                Map.of(CARRIER, new SettlementPilotData.Duty(SettlementPilotData.Behavior.HOLD_POST, List.of(POST))),
                Map.of(CARRIER, new SettlementPilotData.Routine(work.workStart(), work.workEnd(), HOME))));
        if (SettlementPilotData.assign(human, ROUTE, CARRIER, human.residenceBed())) {
            human.economy().cancelVisit();
            state.routeVerified = true; state.status = "路线就绪";
        }
    }
}
