package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.Tengu;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.registry.content.item.RDBeverageItems;
import cc.thonly.reverie_dreams.server.dialog.NPCSpeech;
import cc.thonly.reverie_dreams.world.gensokyo.npc.ResidentPrototype;
import cc.thonly.reverie_dreams.world.settlement.tengu.TenguWork;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

/** Connects persistent population identities to the existing duty and merchant systems. */
public final class TenguResidents {
    public static final String SLOT_TAG = "rd_tengu_resident:";
    private static final Identifier HOME = id("home"), POST = id("post"), WALK = id("walk"), DUTY = id("duty");
    private TenguResidents() {}
    private static Identifier id(String path) { return Identifier.fromNamespaceAndPath("reverie_dreams", path); }

    public static @Nullable TenguResidentData.Resident resident(Tengu tengu) {
        if (!(tengu.level() instanceof ServerLevel level) || slot(tengu) == null) return null;
        var state = level.getDataStorage().get(TenguResidentData.TYPE);
        var resident = state == null ? null : state.resident(tengu.getUUID());
        return resident != null && !resident.deceased() ? resident : null;
    }

    public static @Nullable Identifier slot(Tengu tengu) {
        for (String tag : tengu.entityTags())
            if (tag.startsWith(SLOT_TAG)) return Identifier.tryParse(tag.substring(SLOT_TAG.length()));
        return null;
    }

    public static boolean bind(Tengu tengu, TenguResidentData.Slot slot) {
        if (!(tengu.level() instanceof ServerLevel level) || !tengu.isAlive() || tengu.isTame()) return false;
        var data = level.getDataStorage().computeIfAbsent(TenguResidentData.TYPE);
        if (!data.claim(slot, tengu.getUUID(), level.getGameTime())) return false;
        tengu.addTag(SLOT_TAG + slot.id());
        tengu.setPersistenceRequired();
        tengu.enableSettlementWalking();
        tengu.setSettlementOutfit(slot.role().getSerializedName());
        installDuty(tengu, slot);
        return true;
    }

    public static SettlementPilotData.Layout layout(TenguResidentData.Slot slot) {
        var moving = !slot.role().merchant() && !slot.post().equals(slot.walk())
                && slot.post().distSqr(slot.walk()) <= 100;
        return new SettlementPilotData.Layout(Map.of(HOME, slot.home(), POST, slot.post(), WALK, slot.walk()),
                Map.of(DUTY, new SettlementPilotData.Duty(moving ? SettlementPilotData.Behavior.INSPECT_ROUTE
                        : SettlementPilotData.Behavior.HOLD_POST, moving ? List.of(POST, WALK) : List.of(POST))),
                Map.of(DUTY, nightWatch(slot)
                        ? new SettlementPilotData.Routine(12000, 1000, HOME) : slot.role().routine(HOME)));
    }

    public static boolean nightWatch(TenguResidentData.Slot slot) {
        if (slot.role() != TenguResidentData.Role.GUARD) return false;
        String building = slot.building().getPath();
        boolean firstAtNight = building.contains("watchtower") || building.contains("guardhouse");
        return firstAtNight != slot.id().getPath().endsWith("/1");
    }

    private static void installDuty(Tengu tengu, TenguResidentData.Slot slot) {
        var data = SettlementPilotData.getOrCreate((ServerLevel) tengu.level());
        data.putLayout(slot.id(), layout(slot));
        var life = ((ServerLevel) tengu.level()).getDataStorage().get(TenguLifeData.TYPE);
        SettlementPilotData.assign(tengu, slot.id(), DUTY, life == null ? null : life.bed(tengu.getUUID()));
        tengu.setPost(slot.post());
    }

    /** Entity-driven reconciliation also works when an old resident walks outside the settlement bounds. */
    public static void tick(Tengu tengu) {
        if (!(tengu.level() instanceof ServerLevel level) || !tengu.isAlive()) return;
        var resident = resident(tengu);
        if (resident == null) return;
        TenguLife.tick(tengu, resident);
        if (tengu.isTame()) return;
        TenguSecurity.tick(tengu, resident);
        TenguWork.tick(level, tengu, resident);
        tengu.enableSettlementWalking();
        tengu.setSettlementOutfit(resident.slot().role().getSerializedName());
        if (Math.floorMod(level.getGameTime() + tengu.getUUID().hashCode(), 40) != 0) return;
        if (!SettlementPilotData.hasAssignment(tengu)) installDuty(tengu, resident.slot());
        if (resident.slot().role().merchant()) stock(tengu, resident);
    }

    private static void stock(Tengu tengu, TenguResidentData.Resident resident) {
        var level = (ServerLevel) tengu.level();
        var state = level.getDataStorage().get(TenguResidentData.TYPE);
        var data = SettlementPilotData.getOrCreate(level);
        long day = Math.floorDiv(level.getOverworldClockTime(), 24_000L);
        if (data.trade(tengu.getUUID()) != null && day <= resident.stockedDay()) return;
        if (tengu.settlementTradeSession().isActive()) return;
        ItemStack goods = resident.slot().role() == TenguResidentData.Role.TAVERN
                ? new ItemStack(RDBeverageItems.TENGU_DANCE.asItem()) : new ItemStack(Items.PAPER, 8);
        // Initial stock and at most one refill per forward-moving world day; reopening cannot refill.
        if (data.trade(tengu.getUUID()) == null) {
            if (SettlementPilotData.registerTrade(tengu, POST,
                    new ItemStack(RDItems.COPPER_COIN.asItem(), resident.slot().role() == TenguResidentData.Role.TAVERN ? 3 : 1), goods, 12))
                state.stocked(tengu.getUUID(), day);
        } else if (day > resident.stockedDay() && data.restockTrade(tengu.getUUID())) {
            state.stocked(tengu.getUUID(), day);
        }
    }

    public static boolean interact(Tengu tengu, ServerPlayer player) {
        var resident = resident(tengu);
        if (resident == null) return false;
        if (!TenguSecurity.canTalk(tengu, player)) {
            TenguSecurity.feedback(player, "refused");
            return true;
        }
        return ResidentPrototype.talk(player, tengu,
                Component.translatable("reverie_dreams.tengu.talk." + resident.slot().role().getSerializedName()));
    }

    public static void chat(Tengu tengu, ServerPlayer player) {
        var resident = resident(tengu);
        if (resident == null || !TenguSecurity.canTalk(tengu, player)) return;
        NPCSpeech.sayTo(tengu, player,
                Component.translatable(resident.slot().role().translationKey()).append(" · ")
                         .append(Component.translatable("reverie_dreams.tengu.talk." + resident.slot().role().getSerializedName())));
        if (resident.slot().role() == TenguResidentData.Role.GUARD)
            TenguSecurity.feedback(player, "standing", TenguSecurity.data((ServerLevel) tengu.level()).standing(player.getUUID()).value());
        if (resident.slot().role() == TenguResidentData.Role.REPORTER && tengu.action() == 0) tengu.beginAction(4);
    }

    public static void died(Tengu tengu) {
        if (!(tengu.level() instanceof ServerLevel level)) return;
        var state = level.getDataStorage().get(TenguResidentData.TYPE);
        if (state != null) state.died(tengu.getUUID(), level.getGameTime());
        TenguLife.release(tengu);
        tengu.settlementTradeSession().close();
        SettlementPilotData.unassign(tengu);
    }
}
