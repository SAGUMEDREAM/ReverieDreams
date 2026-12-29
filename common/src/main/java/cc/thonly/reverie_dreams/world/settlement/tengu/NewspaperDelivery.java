package cc.thonly.reverie_dreams.world.settlement.tengu;

import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.world.settlement.TenguMarketData;
import cc.thonly.reverie_dreams.world.settlement.TenguResidentData;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

/** A courier holds a shop quote, never a second copy of the paper or payment. */
record NewspaperDelivery(UUID subscriber, UUID merchant, TenguMarketData.Day quote, String offer, long day) {
    static boolean coin(ItemStack stack) {
        return ItemStack.isSameItemSameComponents(stack, RDItems.COPPER_COIN.createStack());
    }

    private static boolean ready(TenguStationEntity box, long day) {
        if (!box.subscribed || box.owner() == null || box.receivedDay >= day || box.isRemoved()) return false;
        int remaining = TenguMarketData.NEWS_PRICE;
        for (int i = 0; i < 18; i++) {
            var stack = box.getItem(i);
            if (coin(stack)) remaining -= stack.getCount();
            if (remaining <= 0) return true;
        }
        return false;
    }

    static void request(ServerLevel level, TenguStationEntity box) {
        long day = Newsroom.day(level);
        if (!ready(box, day)) return;
        var market = level.getDataStorage().computeIfAbsent(TenguMarketData.TYPE);
        for (var depot : TenguWork.stations(level, box.getBlockPos(), 128)) {
            if (depot.job != TenguStation.Job.POST || depot.destination() != null || depot.tavern()
                    || depot.reserved(level.getGameTime())) continue;
            for (var shop : TenguWork.traders(level, depot)) {
                if (!shop.isAlive() || shop.isTame()) continue;
                var id = shop.getUUID();
                var stock = market.current(id);
                if (stock == null || stock.role() != TenguResidentData.Role.SHOPKEEPER || stock.day() != day) continue;
                for (var offer : stock.offers()) {
                    if (!offer.id().startsWith("press/") || !market.canTake(id, stock, offer.id())) continue;
                    var paper = stock.result(offer);
                    var book = paper.get(DataComponents.WRITTEN_BOOK_CONTENT);
                    if (book == null || !Newsroom.title(day).equals(book.title().raw()) || box.space(true, paper) < 0) continue;
                    var order = new NewspaperDelivery(box.owner(), id, stock, offer.id(), day);
                    if (TenguPost.send(level, depot, box, -1, order)) return;
                    break;
                }
            }
        }
    }

    boolean valid(TenguStationEntity box) {
        return box.subscribed && subscriber.equals(box.owner()) && box.receivedDay < day;
    }

    boolean deliver(ServerLevel level, TenguStationEntity box) {
        if (!valid(box) || Newsroom.day(level) != day || !ready(box, day)) return false;
        var market = level.getDataStorage().computeIfAbsent(TenguMarketData.TYPE);
        if (market.current(merchant) != quote) return false;
        var listing = quote.offers().stream().filter(o -> o.id().equals(offer)).findFirst().orElseThrow();
        var paper = quote.result(listing);
        int slot = box.space(true, paper);
        // All checks and writes run together on the server thread. A competing sale
        // replaces the Day object, so a stale flight cannot debit the subscriber.
        if (slot < 0 || !market.complete(merchant, quote, offer)) return false;
        box.receivedDay = day;
        int fee = listing.coins();
        for (int i = 0; i < 18 && fee > 0; i++) {
            if (coin(box.getItem(i))) fee -= box.removeItem(i, fee).getCount();
        }
        box.setItem(slot, paper.copyWithCount(box.getItem(slot).getCount() + 1));
        box.setChanged();
        return true;
    }
}
