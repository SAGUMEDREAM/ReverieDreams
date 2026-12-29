package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.HumanEntity;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GensokyoChunkGenerator;
import cc.thonly.reverie_dreams.world.gensokyo.gen.HumanResidenceSpawns;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** One shop in a generated resident home, using the existing survey/path budgets. */
public final class HumanVillageShop {
    public static final Identifier SHOP = Identifier.parse("reverie_dreams:human_village_resident_shop");
    private static final Identifier LEGACY_SHOP = Identifier.parse("reverie_dreams:human_village_curio_shop");
    private static final Identifier SHOP_TEMPLATE = Identifier.parse("reverie_dreams:gensokyo/human_village_b_corner_goods");
    static final Identifier ROLE = Identifier.parse("reverie_dreams:resident_bookseller");
    private static final Identifier POST = Identifier.parse("reverie_dreams:shop_counter");
    private static final Identifier HOME = Identifier.parse("reverie_dreams:shop_home");
    private final HumanEntity human;
    private long nextAttempt;
    private Locations pending;
    private boolean outboundVerified;
    private boolean finished;

    public record Locations(BlockPos post, BlockPos goods, BlockPos till) {
        private static final Codec<Locations> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockPos.CODEC.fieldOf("post").forGetter(Locations::post),
                BlockPos.CODEC.fieldOf("goods").forGetter(Locations::goods),
                BlockPos.CODEC.fieldOf("till").forGetter(Locations::till)).apply(i, Locations::new));
    }

    public record Binding(UUID resident, Locations locations) {
        private static final Codec<Binding> CODEC = RecordCodecBuilder.create(i -> i.group(
                UUIDUtil.STRING_CODEC.fieldOf("resident").forGetter(Binding::resident),
                Locations.CODEC.fieldOf("locations").forGetter(Binding::locations)).apply(i, Binding::new));
    }

    /** Keeps the premises and last quote when an owner dies; succession never seeds stock. */
    public static final class State extends SavedData {
        public static final Codec<State> CODEC = RecordCodecBuilder.create(i -> i.group(
                Binding.CODEC.optionalFieldOf("binding").forGetter(s -> Optional.ofNullable(s.binding)),
                SettlementTrade.CODEC.optionalFieldOf("departed_offer").forGetter(s -> Optional.ofNullable(s.departedOffer))
        ).apply(i, State::new));
        public static final SavedDataType<State> TYPE = new SavedDataType<>(
                Identifier.parse("reverie_dreams:human_village_shop"), () -> new State(Optional.empty(), Optional.empty()), CODEC, DataFixTypes.LEVEL);
        private Binding binding;
        private SettlementTrade departedOffer;
        private State(Optional<Binding> binding, Optional<SettlementTrade> departedOffer) {
            this.binding = binding.orElse(null); this.departedOffer = departedOffer.orElse(null);
        }
        public Binding binding() { return this.binding; }
    }

    public HumanVillageShop(HumanEntity human) { this.human = human; }

    static void rememberDepartedOffer(HumanEntity human) {
        var level = (ServerLevel) human.level();
        var state = level.getDataStorage().get(State.TYPE);
        var data = level.getDataStorage().get(SettlementPilotData.TYPE);
        if (state != null && state.binding != null && state.binding.resident.equals(human.getUUID())) {
            state.departedOffer = data == null ? null : data.trade(human.getUUID());
            state.setDirty();
        }
    }

    /** Called only for the street's confirmed deceased owner. Reuses boxes, layout and quote without initialization. */
    static boolean replaceOwner(ServerLevel level, HumanEntity human, UUID departed) {
        var state = level.getDataStorage().get(State.TYPE);
        var street = HumanVillageStreet.existing(level);
        var old = street == null ? null : street.resident(departed);
        if (!level.getServer().isSameThread() || state == null || state.binding == null
                || !state.binding.resident.equals(departed) || old == null || !old.deceased() || old.slot() != 0
                || !old.home().equals(human.residenceBed()) || !human.isAlive() || human.isTame()) return false;
        var locations = state.binding.locations;
        var data = SettlementPilotData.getOrCreate(level);
        var layout = data.layout(SHOP);
        if (layout == null || !locations.post.equals(layout.sites().get(POST))
                || !old.home().equals(layout.sites().get(HOME)) || data.member(human.getUUID()) != null
                || !SettlementChestInventory.isAvailable(level, locations.goods)
                || !SettlementChestInventory.isAvailable(level, locations.till)) return false;
        var quote = state.departedOffer;
        if (quote != null && (!quote.isValid() || !SHOP.equals(quote.settlement()) || !ROLE.equals(quote.role())
                || !POST.equals(quote.site()) || !locations.post.equals(quote.position())
                || !quote.stockroom().equals(Optional.of(new SettlementTrade.Stockroom(locations.goods, locations.till))))) return false;
        if (!SettlementPilotData.assign(human, SHOP, ROLE, human.residenceBed())) return false;
        if (!SettlementPilotData.registerStockTrade(human, POST,
                quote == null ? new ItemStack(RDItems.COPPER_COIN.asItem(), HumanMarketCatalog.BOOK_PRICE) : quote.payment(),
                quote == null ? new ItemStack(Items.BOOK) : quote.result(), locations.goods, locations.till)) {
            SettlementPilotData.unassign(human); return false;
        }
        human.setResidencePost(locations.post, true);
        human.setCustomName(Component.translatable("shop.reverie_dreams.bookseller"));
        human.setCustomNameVisible(true);
        state.binding = new Binding(human.getUUID(), locations);
        state.departedOffer = null;
        state.setDirty();
        return true;
    }

    /** Upgrade only the exact built-in three-copper offer; inventories and custom quotes stay owned by their author. */
    static void migrateDefaultPrice(HumanEntity human) {
        if (!(human.level() instanceof ServerLevel level) || !level.getServer().isSameThread()) return;
        State state = level.getDataStorage().get(State.TYPE);
        if (state == null || state.binding == null || !state.binding.resident().equals(human.getUUID())) return;
        var data = SettlementPilotData.existingFor(human);
        var trade = data == null ? null : data.trade(human.getUUID());
        var locations = state.binding.locations();
        if (trade == null || !SHOP.equals(trade.settlement()) || !ROLE.equals(trade.role()) || !POST.equals(trade.site())
                || !locations.post().equals(trade.position()) || trade.stockroom().isEmpty()
                || !new SettlementTrade.Stockroom(locations.goods(), locations.till()).equals(trade.stockroom().get())
                || !ItemStack.matches(trade.payment(), new ItemStack(RDItems.COPPER_COIN.asItem(), 3))
                || !ItemStack.matches(trade.result(), new ItemStack(Items.BOOK))) return;
        if (data.repriceTrade(human.getUUID(), trade, new ItemStack(RDItems.COPPER_COIN.asItem(), HumanMarketCatalog.BOOK_PRICE)))
            human.settlementTradeSession().close();
    }

    public static Optional<Locations> locations(GensokyoMapData.Anchor anchor) {
        if (!HumanResidenceSpawns.allowsResidence(anchor) || !SHOP_TEMPLATE.equals(anchor.template())
                || anchor.scale() != 1 || anchor.integrity() != 1) return Optional.empty();
        Mirror mirror = Mirror.valueOf(anchor.mirror());
        Rotation rotation = Rotation.valueOf(anchor.rotation());
        return Optional.of(new Locations(
                StructureTemplate.transform(new BlockPos(5, 1, 6), mirror, rotation, BlockPos.ZERO).offset(anchor.pos()),
                StructureTemplate.transform(new BlockPos(6, 1, 5), mirror, rotation, BlockPos.ZERO).offset(anchor.pos()),
                StructureTemplate.transform(new BlockPos(6, 1, 6), mirror, rotation, BlockPos.ZERO).offset(anchor.pos())));
    }

    /** Remove only the earlier accidental fixed-landmark job; keep its residents and all stored items. */
    static void retireLegacyShop(ServerLevel level) {
        var data = level.getDataStorage().get(SettlementPilotData.TYPE);
        if (data == null || data.layout(LEGACY_SHOP) == null) return;
        State state = level.getDataStorage().computeIfAbsent(State.TYPE);
        if (state.binding != null && level.getEntity(state.binding.resident()) instanceof HumanEntity owner) {
            var member = data.member(owner.getUUID());
            if (member != null && LEGACY_SHOP.equals(member.settlement())) {
                SettlementPilotData.unassign(owner);
                owner.getNavigation().stop();
                if (Component.translatable("shop.reverie_dreams.bookseller").equals(owner.getCustomName())) {
                    owner.setCustomName(null);
                    owner.setCustomNameVisible(false);
                }
            }
        }
        data.removeLayout(LEGACY_SHOP);
        state.binding = null;
        state.setDirty();
    }

    public void tick() {
        if (this.human.isChild()) return;
        if (this.finished || !(this.human.level() instanceof ServerLevel level) || this.human.residenceBed() == null
                || level.getGameTime() < this.nextAttempt) return;
        this.nextAttempt = level.getGameTime() + 40 + Math.floorMod(this.human.getUUID().hashCode(), 20);
        retireLegacyShop(level);
        if (this.human.isTame() || !this.human.isAlive() || SettlementPilotData.hasAssignment(this.human)) return;
        if (!(level.getChunkSource().getGenerator() instanceof GensokyoChunkGenerator generator)) { this.finished = true; return; }
        var structures = generator.prepareAuthoredStructures(level);
        if (!structures.isDone() || structures.isCompletedExceptionally()) return;
        if (!structures.join().humanResidenceAt(this.human.residenceBed())) { this.finished = true; return; }
        State state = level.getDataStorage().computeIfAbsent(State.TYPE);
        if (state.binding != null) { this.finished = true; return; }
        if (this.pending == null) {
            this.pending = structures.join().humanResidence(this.human.residenceBed()).flatMap(HumanVillageShop::locations).orElse(null);
            if (this.pending == null) { this.finished = true; return; }
        }
        this.survey(level, this.pending);
    }

    void survey(ServerLevel level, Locations locations) {
        if (level.getDataStorage().computeIfAbsent(State.TYPE).binding != null
                || SettlementPilotData.hasAssignment(this.human)
                || SettlementBed.status(this.human, level, this.human.residenceBed()) != SettlementBed.Status.AVAILABLE) return;
        this.pending = locations;
        var data = SettlementPilotData.getOrCreate(level);
        if (this.human.residenceBed().distSqr(this.pending.post()) > 48 * 48) { this.nextAttempt += 1200; return; }
        if (!data.takeResidenceSurveyBudget(level.getGameTime())
                || !SettlementChestInventory.isAvailable(level, this.pending.goods())
                || !SettlementChestInventory.isAvailable(level, this.pending.till())) return;
        var navigation = (SettlementGroundNavigation) this.human.getNavigation();
        var search = this.outboundVerified
                ? navigation.findResidencePath(level, SettlementBed.humanApproaches(level, this.human.residenceBed()), this.pending.post())
                : navigation.findResidencePath(level, List.of(this.pending.post()),
                        HumanDoorPassage.standingNode(level, this.human.residenceBed()));
        if (search.result() == SettlementGroundNavigation.StartResult.BUDGET_EXHAUSTED) return;
        if (search.result() != SettlementGroundNavigation.StartResult.STARTED) {
            this.outboundVerified = false;
            this.nextAttempt = level.getGameTime() + 400;
            return;
        }
        if (!this.outboundVerified) { this.outboundVerified = true; return; }
        install(level, this.human, this.pending);
    }

    /** Registers once, seeds only an untouched empty shop, and never resets live inventories. */
    public static boolean install(ServerLevel level, HumanEntity human, Locations locations) {
        if (human.isChild()) return false;
        if (!level.getServer().isSameThread() || human.level() != level || human.residenceBed() == null
                || human.isTame() || !human.isAlive()) return false;
        State state = level.getDataStorage().computeIfAbsent(State.TYPE);
        if (state.binding != null) {
            migrateDefaultPrice(human);
            return state.binding.resident().equals(human.getUUID());
        }
        var data = SettlementPilotData.getOrCreate(level);
        if (data.member(human.getUUID()) != null || data.layout(SHOP) != null
                || !new SettlementTrade.Stockroom(locations.goods(), locations.till()).isValid(locations.post())
                || !SettlementChestInventory.isAvailable(level, locations.goods())
                || !SettlementChestInventory.isAvailable(level, locations.till())) return false;
        data.putLayout(SHOP, new SettlementPilotData.Layout(Map.of(POST, locations.post(), HOME, human.residenceBed()),
                Map.of(ROLE, new SettlementPilotData.Duty(SettlementPilotData.Behavior.HOLD_POST, List.of(POST))),
                Map.of(ROLE, new SettlementPilotData.Routine(1000, 12000, HOME))));
        if (!SettlementPilotData.assign(human, SHOP, ROLE, human.residenceBed())
                || !SettlementPilotData.registerStockTrade(human, POST, new ItemStack(RDItems.COPPER_COIN.asItem(), HumanMarketCatalog.BOOK_PRICE),
                new ItemStack(Items.BOOK), locations.goods(), locations.till())) {
            SettlementPilotData.unassign(human);
            data.removeLayout(SHOP);
            return false;
        }
        var goods = (RandomizableContainerBlockEntity) level.getBlockEntity(locations.goods());
        var till = (RandomizableContainerBlockEntity) level.getBlockEntity(locations.till());
        if (goods.isEmpty() && till.isEmpty()) {
            goods.setItem(0, new ItemStack(Items.BOOK, 8));
            goods.setChanged();
        }
        state.binding = new Binding(human.getUUID(), locations);
        state.setDirty();
        human.setCustomName(Component.translatable("shop.reverie_dreams.bookseller"));
        human.setCustomNameVisible(true);
        return true;
    }
}
