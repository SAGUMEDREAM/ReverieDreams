package cc.thonly.reverie_dreams.world.settlement.tengu;

import cc.thonly.reverie_dreams.entity.CrowTengu;
import cc.thonly.reverie_dreams.entity.Tengu;
import cc.thonly.reverie_dreams.registry.content.block.RDKitchenBlocks;
import cc.thonly.reverie_dreams.registry.content.item.RDBeverageItems;
import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.registry.content.item.RDTenguItems;
import cc.thonly.reverie_dreams.world.settlement.TenguLife;
import cc.thonly.reverie_dreams.world.settlement.TenguMarketData;
import cc.thonly.reverie_dreams.world.settlement.TenguResidentData;
import cc.thonly.reverie_dreams.world.settlement.TenguResidents;
import cc.thonly.reverie_dreams.world.settlement.TenguSecurity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import static cc.thonly.reverie_dreams.world.settlement.tengu.TenguStation.Job.DRY;
import static cc.thonly.reverie_dreams.world.settlement.tengu.TenguStation.Job.NEWSSTAND;
import static cc.thonly.reverie_dreams.world.settlement.tengu.TenguStation.Job.POST;
import static cc.thonly.reverie_dreams.world.settlement.tengu.TenguStation.Job.PRINT;
import static cc.thonly.reverie_dreams.world.settlement.tengu.TenguStation.Job.PULP;
import static cc.thonly.reverie_dreams.world.settlement.tengu.TenguStation.Job.SHOGI;

/** Settlement jobs only inspect loaded public workstations. A player's boxes never feed the market. */
public final class TenguWork {
    private TenguWork() {}

    public static void tick(ServerLevel level, Tengu actor, TenguResidentData.Resident resident) {
        if (Math.floorMod(level.getGameTime() + actor.getUUID().hashCode(), 100) != 0
                || actor.getTarget() != null || actor.isSleeping() || actor.isLeashed() || actor.isPassenger()
                || actor.settlementTradeSession().isActive() || TenguSecurity.nearbyAlert(actor)
                || actor instanceof CrowTengu crow && crow.postFlight().inFlight()) return;
        var slot = resident.slot();
        long clock = level.getOverworldClockTime();
        int time = Math.floorMod(clock, 24000);
        switch (slot.role()) {
            case REPORTER -> {
                if (time < 1000 || time >= 12000 || !(actor instanceof CrowTengu crow)
                        || !actor.getMainHandItem().is(RDItems.TENGU_CAMERA.asItem())) return;
                var press = nearest(stations(level, slot.post(), 30), PRINT);
                if (press != null && (actor.blockPosition().distSqr(press.getBlockPos()) <= 64
                        || actor.blockPosition().distSqr(slot.post()) <= 9)) {
                    if (crow.reporterCamera().fileAt(level, press)) handle(actor, press);
                    publish(level, crow, press);
                }
                if (actor.action() == 0) crow.reporterCamera().assignment(level, crow);
            }
            case GUARD -> {
                if (time < 11500 || time > 13500) return;
                var board = nearest(stations(level, actor.blockPosition(), 10), SHOGI);
                if (board != null && board.table().opening()) {
                    board.setChanged();
                    handle(actor, board);
                    level.playSound(null, board.getBlockPos(), SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, .4f, 1.4f);
                }
            }
            case SHOPKEEPER -> {
                if (time < 1000 || time >= 12000) return;
                var local = stations(level, slot.post(), 18);
                var box = nearest(local, POST);
                if (box != null && box.destination() != null && slot.building().getPath().startsWith("tengu_kura")) {
                    int paper = box.find(true, s -> s.is(Items.PAPER));
                    if (paper >= 0) {
                        int count = Math.min(8, box.getItem(paper).getCount());
                        if (box.insert(false, box.getItem(paper).copyWithCount(count))) {
                            box.removeItem(paper, count);
                            box.setChanged();
                            handle(actor, box);
                        }
                    }
                }
                if (box != null) supply(level, box);
                var vat = nearest(local, PULP);
                var rack = nearest(local, DRY);
                if (vat != null && rack != null && slot.building().getPath().startsWith("tengu_paper"))
                    makePaper(level, actor, vat, rack, box);
            }
            case RESIDENT, TAVERN -> {
                if (slot.role() == TenguResidentData.Role.RESIDENT && !TenguLife.socialTime(clock)) return;
                var table = stations(level, actor.blockPosition(), 16).stream()
                        .filter(b -> b.job == POST && (b.tavern() || slot.role() == TenguResidentData.Role.TAVERN
                                && b.destination() == null && level.getBlockState(b.getBlockPos().above())
                                .is(RDKitchenBlocks.CUTTING_BOARD.asBlock())))
                        .findFirst().orElse(null);
                if (table != null && !table.tavern())
                    table.initializeDepot(null, true, false);
                if (table == null || !table.tavern()) return;
                supply(level, table);
                if (!TenguLife.socialTime(clock) || actor.blockPosition().distSqr(table.getBlockPos()) > 36
                        || actor.getRandom().nextInt(5) != 0) return;
                int portion = actor.getRandom().nextBoolean()
                        ? table.find(true, s -> s.is(RDBeverageItems.TENGU_DANCE.asItem())) : -1;
                if (portion < 0) portion = table.find(true, s -> s.is(RDCuisineItems.RICE_BALL.asItem())
                        || s.is(RDBeverageItems.TENGU_DANCE.asItem()));
                if (portion < 0 && slot.role() == TenguResidentData.Role.TAVERN) {
                    var stock = level.getDataStorage().computeIfAbsent(TenguMarketData.TYPE);
                    var day = stock.open(actor.getUUID(), slot.role(), Newsroom.day(level), resident.stockedDay(), 0);
                    for (var offer : day.offers()) {
                        if ((offer.id().equals("rice_ball") || offer.id().equals("tengu_dance"))
                                && stock.canTake(actor.getUUID(), day, offer.id()) && table.insert(true, offer.result())) {
                            stock.complete(actor.getUUID(), day, offer.id());
                            break;
                        }
                    }
                }
                if (portion < 0) return;
                var food = table.removeItem(portion, 1);
                table.setChanged();
                boolean drink = food.is(RDBeverageItems.TENGU_DANCE.asItem());
                handle(actor, table);
                actor.heal(drink ? 1 : 2);
                level.playSound(null, actor.blockPosition(), drink ? SoundEvents.GENERIC_DRINK.value() : SoundEvents.GENERIC_EAT.value(),
                        SoundSource.NEUTRAL, .7f, 1);
                level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, food.getItem()),
                        actor.getX(), actor.getEyeY() - .2, actor.getZ(), 5, .15, .1, .15, .03);
            }
        }
    }

    public static BlockPos meetingPlace(ServerLevel level, Tengu actor) {
        for (var table : stations(level, actor.blockPosition(), 22)) {
            if (!table.tavern()) continue;
            var choices = new ArrayList<BlockPos>();
            for (var p : BlockPos.withinManhattan(table.getBlockPos(), 3, 1, 3)) {
                if (p.getY() > table.getBlockPos().getY() || p.distSqr(table.getBlockPos()) > 10
                        || !level.isPositionEntityTicking(p)
                        || !level.getBlockState(p.below()).isFaceSturdy(level,p.below(),Direction.UP)
                        || !level.getBlockState(p).getCollisionShape(level,p).isEmpty()
                        || !level.getBlockState(p.above()).getCollisionShape(level,p.above()).isEmpty()
                        || !level.getFluidState(p).isEmpty()) continue;
                choices.add(p.immutable());
            }
            if (!choices.isEmpty()) return choices.get(Math.floorMod(actor.getUUID().hashCode(), choices.size()));
        }
        return null;
    }

    private static void handle(Tengu actor, TenguStationEntity station) {
        var pos = station.getBlockPos();
        actor.getLookControl().setLookAt(pos.getX()+.5, pos.getY()+.5, pos.getZ()+.5);
        actor.swing(InteractionHand.MAIN_HAND);
    }

    static List<TenguStationEntity> stations(ServerLevel level, BlockPos pos, int range) {
        List<TenguStationEntity> found = new ArrayList<>();
        for (int x = (pos.getX()-range)>>4; x <= (pos.getX()+range)>>4; x++)
            for (int z = (pos.getZ()-range)>>4; z <= (pos.getZ()+range)>>4; z++) {
                var chunk = level.getChunkSource().getChunkNow(x,z);
                if (chunk == null) continue;
                for (var be : chunk.getBlockEntities().values())
                    if (be instanceof TenguStationEntity station && !be.isRemoved() && station.owner() == null
                            && pos.distSqr(be.getBlockPos()) <= range * range && level.isPositionEntityTicking(be.getBlockPos()))
                        found.add(station);
            }
        found.sort(Comparator.comparingDouble((TenguStationEntity s) -> s.getBlockPos().distSqr(pos))
                .thenComparing(TenguStationEntity::getBlockPos));
        return found;
    }

    private static TenguStationEntity nearest(List<TenguStationEntity> stations, TenguStation.Job job) {
        for (var station : stations) if (station.job == job) return station;
        return null;
    }

    private static void makePaper(ServerLevel level, Tengu actor, TenguStationEntity vat,
                                  TenguStationEntity rack, TenguStationEntity box) {
        int wet = vat.find(true, s -> s.is(RDTenguItems.WET_PAPER.asItem()));
        if (wet >= 0 && vat.transfer(wet, Math.min(8, vat.getItem(wet).getCount()), rack, false)) handle(actor, rack);
        int dry = rack.find(true, s -> s.is(Items.PAPER));
        if (box != null && dry >= 0 && rack.transfer(dry, Math.min(8, rack.getItem(dry).getCount()), box, false))
            handle(actor, box);
        if (vat.find(false, s -> true) >= 0) return;
        var center = vat.getBlockPos();
        for (ItemEntity drop : level.getEntitiesOfClass(ItemEntity.class, new AABB(center).inflate(5),
                e -> e.isAlive() && !e.hasPickUpDelay() && e.getItem().is(Items.BAMBOO))) {
            if (!level.getGameRules().get(GameRules.MOB_GRIEFING)) return;
            int count = Math.min(4, drop.getItem().getCount());
            if (vat.insert(false, drop.getItem().copyWithCount(count))) {
                drop.getItem().shrink(count);
                if (drop.getItem().isEmpty()) drop.discard();
                else drop.setItem(drop.getItem().copy());
                handle(actor, vat);
            }
            return;
        }
        if (box == null) return;
        int stems = box.find(true, s -> s.is(Items.BAMBOO) || s.is(Items.SUGAR_CANE));
        if (stems >= 0 && box.transfer(stems, Math.min(4, box.getItem(stems).getCount()), vat, false)) {
            handle(actor, vat);
            return;
        }
        // Harvest one mature culm from the public garden. Keep the lowest two segments alive.
        if (!level.getGameRules().get(GameRules.MOB_GRIEFING) || box.garden() == null) return;
        BlockPos root = box.garden();
        if (!level.hasChunkAt(root) || !level.getBlockState(root).is(Blocks.BAMBOO)) return;
        BlockPos tip = root;
        while (tip.getY() < root.getY()+16 && level.getBlockState(tip.above()).is(Blocks.BAMBOO)) tip = tip.above();
        if (tip.getY() >= root.getY()+2 && level.destroyBlock(tip, false, actor)) {
            vat.insert(false, new ItemStack(Items.BAMBOO));
            handle(actor, vat);
        }
    }

    // The press and neighbouring shop share a street mailbox. Raw paper reaches that
    // inbox by flight. Ink is debited from the shop's ordinary sale quota.
    static void publish(ServerLevel level, CrowTengu reporter, TenguStationEntity press) {
        if (press.owner() != null || press.news == null || press.find(false, s ->
                s.is(Items.WRITTEN_BOOK) || s.is(Items.FILLED_MAP) || s.is(RDTenguItems.NEWSPAPER.asItem())) >= 0) return;
        long today = Newsroom.day(level);
        var boxes = stations(level, press.getBlockPos(), 32).stream()
                .filter(b -> b.job == POST && !b.tavern() && b.destination() == null).toList();
        if (boxes.isEmpty()) return;
        var depot = boxes.getFirst();
        for (var box : boxes) {
            if (box.find(true, s -> s.is(Items.PAPER)) >= 0) { depot = box; break; }
        }
        if (!press.news.published(today)) {
            int shipment = depot.find(true, s -> s.is(Items.PAPER));
            // A courier may arrive with a single sheet long before the photo is ready.
            // Top up that first shipment until the day's run is full.
            int tray = press.find(false, s -> s.is(Items.PAPER));
            int needed = Newsroom.RUN_SIZE - (tray < 0 ? 0 : press.getItem(tray).getCount());
            if (shipment >= 0 && needed > 0)
                depot.transfer(shipment, Math.min(needed, depot.getItem(shipment).getCount()), press, false);
            if (press.find(false, s -> s.is(Items.PAPER)) >= 0 && press.find(false, s -> s.is(Items.INK_SAC)) < 0)
                buyInk(level, depot, press);
            if (press.news.printDaily(level, press)) {
                // Leave the last copy for the shop. Only a public street rack receives the
                // complimentary reading copy, and only in the actual print transaction.
                var stand = nearest(stations(level, press.getBlockPos(), 32), NEWSSTAND);
                if (stand != null) {
                    int slot = press.find(true, stack -> stack.getCount() > 1 && stack.is(RDTenguItems.NEWSPAPER.asItem())
                            && stack.has(DataComponents.WRITTEN_BOOK_CONTENT)
                            && Newsroom.title(today).equals(stack.get(DataComponents.WRITTEN_BOOK_CONTENT).title().raw()));
                    if (slot >= 0 && Newsstand.file(stand, press.getItem(slot))) {
                        press.removeItem(slot, 1);
                        press.setChanged();
                    }
                }
                handle(reporter, press);
                level.playSound(null, press.getBlockPos(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT,
                        SoundSource.BLOCKS, .6f, 1);
            }
        }
        int copies = press.find(true, s -> s.is(RDTenguItems.NEWSPAPER.asItem()));
        if (copies >= 0 && press.transfer(copies, press.getItem(copies).getCount(), depot, true)) supply(level, depot);
    }

    private static void buyInk(ServerLevel level, TenguStationEntity depot, TenguStationEntity press) {
        var market = level.getDataStorage().computeIfAbsent(TenguMarketData.TYPE);
        for (var shop : traders(level, depot)) {
            var member = TenguResidents.resident(shop);
            if (member == null || member.slot().role() != TenguResidentData.Role.SHOPKEEPER
                    || shop.isTame() || shop.settlementTradeSession().isActive()) continue;
            var stock = market.open(shop.getUUID(), member.slot().role(), Newsroom.day(level), member.stockedDay(), 0);
            var ink = stock.offers().stream().filter(o -> o.id().equals("ink")).findFirst().orElse(null);
            if (ink != null && market.canTake(shop.getUUID(), stock, ink.id()) && press.insert(false, ink.result())) {
                market.complete(shop.getUUID(), stock, ink.id());
                return;
            }
        }
    }

    static List<Tengu> traders(ServerLevel level, TenguStationEntity box) {
        var traders = level.getEntitiesOfClass(Tengu.class, new AABB(box.getBlockPos()).inflate(18));
        traders.sort(Comparator.comparing((Tengu m) -> {
            var resident = TenguResidents.resident(m);
            return resident == null || !resident.slot().building().getPath().startsWith("tengu_store");
        }).thenComparingDouble(m -> m.blockPosition().distSqr(box.getBlockPos())));
        return traders;
    }

    /** Consume a complete paid-out batch only after the market accepts the replacement. */
    static void supply(ServerLevel level, TenguStationEntity box) {
        if (box.owner() != null) return;
        int news = box.find(true, s -> s.is(RDTenguItems.NEWSPAPER.asItem()));
        var market = level.getDataStorage().computeIfAbsent(TenguMarketData.TYPE);
        long day = Math.floorDiv(level.getOverworldClockTime(), 24000L);
        for (var merchant : traders(level, box)) {
            var resident = TenguResidents.resident(merchant);
            if (merchant.isTame() || resident == null || !resident.slot().role().merchant()
                    || merchant.settlementTradeSession().isActive()) continue;
            var stock = market.current(merchant.getUUID());
            if (news >= 0 && resident.slot().role() == TenguResidentData.Role.SHOPKEEPER) {
                stock = market.open(merchant.getUUID(), resident.slot().role(), day, resident.stockedDay(), 0);
                if (stock.day() == day && market.receiveNews(merchant.getUUID(), stock, box.getItem(news))) {
                    box.removeItemNoUpdate(news);
                    box.setChanged();
                    return;
                }
            }
            if (stock == null || stock.day() != day) continue;
            for (var offer : stock.offers()) {
                if (offer.buying() || offer.id().startsWith("press/") || stock.used(offer) == 0) continue;
                int i = box.find(true, s -> s.getCount() >= offer.count() && ItemStack.isSameItemSameComponents(s, offer.result()));
                if (i >= 0 && market.restock(merchant.getUUID(), day, offer.id(), 1, UUID.randomUUID())) {
                    box.removeItem(i, offer.count());
                    box.setChanged();
                    return;
                }
            }
        }
    }
}
