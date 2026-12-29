package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.HumanEntity;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementLife;
import com.mojang.serialization.JsonOps;
import eu.pb4.sgui.impl.virtual.merchant.VirtualMerchantScreenHandler;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.HashedStack;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundSelectTradePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public final class HumanMarketGameTest {
    @GameTest(setupTicks = 1, maxTicks = 160)
    public void realMultiOfferPurchasesBuybackRareReloadAndClosingTimeStayIsolated(GameTestHelper helper) {
        var level = helper.getLevel(); var clock = level.dimensionType().defaultClock().orElseThrow();
        long originalTime = level.getOverworldClockTime();
        for (int x = 0; x < 8; x++) for (int z = 0; z < 8; z++) helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        var home = helper.absolutePos(new BlockPos(3, 1, 3));
        var resident = RDEntityTypes.HUMAN.get().create(level, EntitySpawnReason.STRUCTURE);
        var customer = player(helper, home.west());
        var id = resident.getUUID();
        var economy = level.getDataStorage().computeIfAbsent(HumanEconomyData.TYPE);
        economy.enroll(id, home, level.getGameTime(), HumanEconomyData.Profession.FARMER);
        resident.setResidenceBed(home);
        resident.setResidencePost(home, false);
        resident.snapTo(Vec3.atBottomCenterOf(home));
        long openingDay = regularDayWithRareOffer(resident, customer);
        long opening = openingDay * 24000 + 6000;
        level.addFreshEntity(resident);
        var before = HumanEconomyData.CODEC.encodeStart(JsonOps.INSTANCE, economy).getOrThrow();
        var second = player(helper, home.north());
        helper.assertTrue(resident.settlementTradeSession().interact(resident, customer), "ordinary resident opens the shared merchant entrance");
        var menu = merchant(customer);
        helper.assertFalse(resident.settlementTradeSession().open(resident, second), "one resident only serves one buyer at a time");
        var market = level.getDataStorage().get(HumanMarketData.TYPE); var day = market.current(id);
        helper.assertTrue(day.offers().size() >= 6, "profession goods, household sundries and visible rare listing coexist");
        int wheat = index(day, "wheat");
        var wheatEntry = day.offers().get(wheat);
        for (int i = 0; i < wheatEntry.dailyLimit(); i++) {
            purchase(helper, customer, menu, wheat, wheatEntry.payment(), wheatEntry.result());
        }
        customer.connection.handleSelectTrade(new ServerboundSelectTradePacket(wheat));
        menu.getSlot(0).setByPlayer(wheatEntry.payment()); click(customer, menu);
        helper.assertTrue(menu.getCarried().isEmpty() && ItemStack.matches(menu.getSlot(0).getItem(), wheatEntry.payment()),
                "sold-out normal goods neither charge nor deliver");
        int buyback = index(day, "buy/wheat"); var buyEntry = day.offers().get(buyback);
        customer.connection.handleSelectTrade(new ServerboundSelectTradePacket(buyback));
        menu.getSlot(0).setByPlayer(buyEntry.payment());
        helper.assertTrue(ItemStack.matches(menu.getSlot(2).getItem(), buyEntry.result()), "ready before delivery");
        helper.assertTrue(market.restock(id, openingDay, "wheat", 1, UUID.randomUUID()), "restock replaces the catalog");
        var delivered = market.current(id);
        click(customer, menu);
        helper.assertTrue(menu.getCarried().isEmpty() && ItemStack.matches(menu.getSlot(0).getItem(), buyEntry.payment())
                && market.current(id) == delivered, "old buyback cannot settle against a restocked catalog");
        resident.settlementTradeSession().close();
        helper.assertTrue(resident.settlementTradeSession().open(resident, customer), "reopen after delivery");
        menu = merchant(customer);
        purchase(helper, customer, menu, wheat, wheatEntry.payment(), wheatEntry.result());
        helper.assertTrue(market.current(id).used(wheatEntry) == wheatEntry.dailyLimit(), "one delivered batch sold once");
        purchase(helper, customer, menu, buyback, buyEntry.payment(), buyEntry.result());
        helper.assertTrue(market.current(id).uses().get("buy/wheat") == 1, "selling to resident consumes an independent persisted buyback quota");
        int rareIndex = index(day, day.rare()); var rare = day.offers().get(rareIndex);
        purchase(helper, customer, menu, rareIndex, rare.payment(), rare.result());
        helper.assertTrue(market.current(id).uses().get(day.rare()) == 1, "the displayed rare item sells exactly once");
        var saved = HumanMarketData.CODEC.encodeStart(JsonOps.INSTANCE, market).getOrThrow();
        var loaded = HumanMarketData.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();
        level.getDataStorage().set(HumanMarketData.TYPE, loaded);
        menu.getSlot(0).setByPlayer(rare.payment()); click(customer, menu);
        helper.assertTrue(menu.getCarried().isEmpty() && ItemStack.matches(menu.getSlot(0).getItem(), rare.payment()), "reloaded storage invalidates an old menu before payment");
        resident.settlementTradeSession().close();
        helper.assertTrue(resident.settlementTradeSession().open(resident, second), "next customer can open a new session");
        var secondMenu = merchant(second);
        second.connection.handleSelectTrade(new ServerboundSelectTradePacket(rareIndex));
        secondMenu.getSlot(0).setByPlayer(rare.payment()); click(second, secondMenu);
        helper.assertTrue(secondMenu.getCarried().isEmpty() && ItemStack.matches(secondMenu.getSlot(0).getItem(), rare.payment()), "second buyer cannot duplicate the rare sale after reload");
        helper.assertTrue(loaded.current(id).rare().equals(day.rare()), "reopening does not reroll rare goods");
        helper.assertTrue(before.equals(HumanEconomyData.CODEC.encodeStart(JsonOps.INSTANCE, economy).getOrThrow()),
                "normal sales, buyback and rare sales never change NPC money, stocks, relations or treasury");
        int riceIndex = index(day, "rice"); var rice = day.offers().get(riceIndex);
        second.connection.handleSelectTrade(new ServerboundSelectTradePacket(riceIndex));
        secondMenu.getSlot(0).setByPlayer(rice.payment());
        level.getServer().clockManager().setTotalTicks(clock, opening + 24000);
        click(second, secondMenu);
        helper.assertTrue(secondMenu.getCarried().isEmpty() && ItemStack.matches(secondMenu.getSlot(0).getItem(), rice.payment()),
                "an earlier day's visible output cannot charge after the next day starts");
        resident.settlementTradeSession().close();
        helper.assertTrue(resident.settlementTradeSession().open(resident, second), "a fresh menu opens on the next working day");
        var finalMenu = merchant(second);
        helper.assertTrue(loaded.current(id).day() == openingDay + 1 && loaded.current(id).uses().isEmpty(), "normal quotas refresh once on the next day");
        var stayedAt = resident.position();
        helper.startSequence().thenIdle(20).thenExecute(() -> {
            helper.assertTrue(resident.position().distanceToSqr(stayedAt) < .25 && resident.getNavigation().isDone(), "resident remains still during a normal player session");
            second.connection.handleSelectTrade(new ServerboundSelectTradePacket(riceIndex));
            finalMenu.getSlot(0).setByPlayer(rice.payment());
            level.getServer().clockManager().setTotalTicks(clock, opening + 31000);
            click(second, finalMenu);
            helper.assertTrue(finalMenu.getCarried().isEmpty() && ItemStack.matches(finalMenu.getSlot(0).getItem(), rice.payment()), "closing time refuses a ready output before the next menu tick");
        }).thenIdle(2).thenExecute(() -> {
            helper.assertFalse(resident.settlementTradeSession().isActive(), "closing time releases the session");
            resident.discard(); level.getServer().clockManager().setTotalTicks(clock, originalTime);
        }).thenSucceed();
    }

    private static long regularDayWithRareOffer(HumanEntity resident, ServerPlayer customer) {
        var level = customer.level();
        var clock = level.dimensionType().defaultClock().orElseThrow();
        // Preview successive days off-ledger. Varying UUIDs in fixed strides can miss every rare roll.
        var preview = new HumanMarketData();
        for (long day = 0; day < 500; day++) {
            var stock = preview.open(resident.getUUID(), HumanEconomyData.Profession.FARMER, day, level.getSeed());
            if (stock.rare().isEmpty()) continue;
            level.getServer().clockManager().setTotalTicks(clock, day * 24000 + 6000);
            if (!SettlementLife.discount(customer, resident)) return day;
        }
        throw new AssertionError("No regular trading day with a rare offer for " + resident.getUUID());
    }

    private static int index(HumanMarketData.Day day, String id) {
        for (int i = 0; i < day.offers().size(); i++) if (day.offers().get(i).id().equals(id)) return i;
        throw new AssertionError("Missing offer " + id);
    }
    private static ServerPlayer player(GameTestHelper helper, BlockPos at) {
        var player = helper.makeMockServerPlayerInLevel(); player.snapTo(Vec3.atBottomCenterOf(at)); return player;
    }
    private static VirtualMerchantScreenHandler merchant(ServerPlayer player) {
        if (player.containerMenu instanceof VirtualMerchantScreenHandler menu) return menu;
        throw new AssertionError("No native merchant menu opened");
    }
    private static void purchase(GameTestHelper helper, ServerPlayer player, VirtualMerchantScreenHandler menu,
                                 int index, ItemStack payment, ItemStack result) {
        player.connection.handleSelectTrade(new ServerboundSelectTradePacket(index));
        menu.getSlot(0).setByPlayer(payment.copy());
        helper.assertTrue(ItemStack.matches(menu.getSlot(2).getItem(), result), "selected offer displays exact goods and price");
        click(player, menu);
        helper.assertTrue(ItemStack.matches(menu.getCarried(), result) && menu.getSlot(0).getItem().isEmpty(), "one real click pays and delivers the selected batch exactly once");
        menu.setCarried(ItemStack.EMPTY);
    }
    private static void click(ServerPlayer player, AbstractContainerMenu menu) {
        try {
            var map = ServerboundContainerClickPacket.class.getMethod("changedSlots").getReturnType();
            var maps = Class.forName(map.getName() + "s", true, map.getClassLoader());
            var packet = ServerboundContainerClickPacket.class.getConstructor(int.class, int.class, short.class,
                    byte.class, ContainerInput.class, map, HashedStack.class);
            player.connection.handleContainerClick(packet.newInstance(menu.containerId, menu.getStateId(), (short) 2,
                    (byte) 0, ContainerInput.PICKUP, maps.getMethod("emptyMap").invoke(null), HashedStack.EMPTY));
        } catch (ReflectiveOperationException e) { throw new AssertionError("Cannot construct native click packet", e); }
    }
}
