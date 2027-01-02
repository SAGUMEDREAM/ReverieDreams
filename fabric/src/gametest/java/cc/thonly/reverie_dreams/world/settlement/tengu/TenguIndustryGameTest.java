package cc.thonly.reverie_dreams.world.settlement.tengu;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.block.entity.BrewingBarrelBlockEntity;
import cc.thonly.reverie_dreams.entity.CrowTengu;
import cc.thonly.reverie_dreams.entity.WashiKite;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDBeverageItems;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.registry.content.item.RDTenguItems;
import cc.thonly.reverie_dreams.registry.delegate.BlockDelegate;
import cc.thonly.reverie_dreams.world.settlement.TenguMarketData;
import cc.thonly.reverie_dreams.world.settlement.TenguResidentData;
import cc.thonly.reverie_dreams.world.settlement.TenguResidents;
import eu.pb4.trinkets.api.DefaultTrinketSlots;
import eu.pb4.trinkets.api.TrinketsApi;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static cc.thonly.reverie_dreams.registry.content.block.RDTenguBlocks.BELL;
import static cc.thonly.reverie_dreams.registry.content.block.RDTenguBlocks.MAIL;
import static cc.thonly.reverie_dreams.registry.content.block.RDTenguBlocks.NEWSSTAND;
import static cc.thonly.reverie_dreams.registry.content.block.RDTenguBlocks.PRESS;
import static cc.thonly.reverie_dreams.registry.content.block.RDTenguBlocks.RACK;
import static cc.thonly.reverie_dreams.registry.content.block.RDTenguBlocks.SHOGI;
import static cc.thonly.reverie_dreams.registry.content.block.RDTenguBlocks.VAT;
import static cc.thonly.reverie_dreams.registry.content.block.RDTenguBlocks.VENT;

public final class TenguIndustryGameTest {
    private static TenguStationEntity place(GameTestHelper test, BlockDelegate block, int x) {
        var pos = new BlockPos(x, 1, 2);
        test.setBlock(pos, block.asBlock());
        return test.getBlockEntity(pos, TenguStationEntity.class);
    }
    private static void cycles(GameTestHelper test, TenguStationEntity machine, int count) {
        for (int i = 0; i < count; i++) machine.work(test.getLevel());
    }

    @GameTest(padding = 12)
    public void paperLine(GameTestHelper test) {
        var vat = place(test, VAT, 1);
        var rack = place(test, RACK, 3);
        test.setBlock(1, 1, 1, Blocks.WATER_CAULDRON);
        vat.setItem(0, new ItemStack(Items.BAMBOO, 3));
        cycles(test, vat, 10);
        test.assertTrue(vat.getItem(0).getCount() == 1 && vat.getItem(18).getCount() == 4, "two batches of wet paper");
        test.assertTrue(!vat.canTakeItemThroughFace(0, vat.getItem(0), Direction.DOWN)
                && vat.canTakeItemThroughFace(18, vat.getItem(18), Direction.DOWN), "hopper only extracts products");
        test.assertTrue(vat.transfer(18, 4, rack, false), "rack accepts wet paper");
        test.setBlock(3, 3, 2, Blocks.STONE);
        cycles(test, rack, 30);
        test.assertTrue(rack.getItem(18).is(Items.PAPER) && rack.getItem(18).getCount() == 2
                && rack.getItem(0).getCount() == 2, "sheltered rack dries slowly, input " + rack.getItem(0) + ", output " + rack.getItem(18));
        test.succeed();
    }

    @GameTest(padding = 12)
    public void pressPreservesMasterAndStopsWhenFull(GameTestHelper test) {
        var press = place(test, PRESS, 1);
        var photo = new ItemStack(Items.FILLED_MAP);
        photo.set(DataComponents.MAP_ID, new MapId(315));
        press.setItem(0, photo);
        press.setItem(1, new ItemStack(Items.INK_SAC, 5));
        press.setItem(2, RDItems.EMPTY_PHOTO.toStack(3));
        for (int i = 18; i < 27; i++) press.setItem(i, new ItemStack(Items.STONE, 64));
        cycles(test, press, 5);
        test.assertTrue(press.getItem(1).getCount() == 5 && press.getItem(2).getCount() == 3, "blocked press did not charge");
        press.setItem(18, ItemStack.EMPTY);
        cycles(test, press, 4);
        test.assertTrue(press.getItem(18).getCount() == 2 && new MapId(315).equals(press.getItem(18).get(DataComponents.MAP_ID))
                && press.getItem(0).getCount() == 1 && press.getItem(1).getCount() == 3, "two map copies");
        var master = new ItemStack(Items.WRITTEN_BOOK);
        master.set(DataComponents.WRITTEN_BOOK_CONTENT, WrittenBookContent.EMPTY.craftCopy());
        press.setItem(0, master);
        press.setItem(2, new ItemStack(Items.WRITABLE_BOOK));
        press.setItem(18, ItemStack.EMPTY);
        cycles(test, press, 3);
        var last = press.getItem(18);
        test.assertTrue(last.is(Items.WRITTEN_BOOK) && last.get(DataComponents.WRITTEN_BOOK_CONTENT).generation() == 2,
                "no generation laundering");
        test.assertTrue(!press.canPlaceItem(0,last), "last generation rejected");
        test.succeed();
    }

    @GameTest(padding = 12)
    public void automaticBrewing(GameTestHelper test) {
        var feed = place(test, MAIL, 1);
        feed.setOwner(UUID.randomUUID());
        var pos = new BlockPos(1, 2, 2);
        test.setBlock(pos, RDBlocks.BREWING_BARREL.asBlock());
        var barrel = test.getBlockEntity(pos, BrewingBarrelBlockEntity.class);
        feed.setItem(0, new ItemStack(Items.RABBIT_FOOT));
        feed.setItem(1, new ItemStack(Items.RED_MUSHROOM));
        feed.setItem(2, new ItemStack(Items.QUARTZ));
        feed.setItem(3, new ItemStack(Items.STONE));
        feed.setItem(4, new ItemStack(Items.GLASS_BOTTLE));
        cycles(test, feed, 1);
        test.assertTrue(!barrel.isBrewing() && !feed.getItem(0).isEmpty() && barrel.getInventory().isEmpty(), "no partial recipe");
        feed.setItem(3,ItemStack.EMPTY);
        cycles(test, feed, 1);
        test.assertTrue(barrel.isBrewing() && feed.getItem(0).isEmpty(), "started real barrel");
        for (int i = 0; i < 1400 && barrel.isBrewing(); i++)
            BrewingBarrelBlockEntity.onBlockEntityTick(test.getLevel(), barrel.getBlockPos(), barrel.getBlockState(), barrel);
        int servings = barrel.getCount();
        cycles(test, feed, 3);
        test.assertTrue(servings > 0 && barrel.getCount() == servings-1 && feed.getItem(4).isEmpty()
                && feed.getItem(18).is(RDBeverageItems.TENGU_DANCE.asItem()), "exactly one serving bottled");
        test.succeed();
    }

    @GameTest(padding = 16)
    public void reporterPhotograph(GameTestHelper test) {
        var level = test.getLevel();
        byte[] pixels = new byte[128 * 128];
        test.assertTrue(!ReporterCamera.validImage(pixels) && !ReporterCamera.validImage(new byte[4]), "blank and incomplete exposures rejected");
        for (int i = 0; i < pixels.length; i++) pixels[i] = (byte)(4 + (i % 211));
        var photo = ReporterCamera.createPrint(level, pixels, Component.literal("Subject"));
        var id = photo.get(DataComponents.MAP_ID);
        var data = level.getMapData(id);
        test.assertTrue(data != null && data.locked && Arrays.equals(data.colors, pixels)
                && photo.getHoverName().getString().contains("Subject"), "map preserves the reporter's exposure");
        pixels[0] = 0;
        test.assertTrue(data.colors[0] == 4, "map owns an independent copy");
        var press = place(test, PRESS, 1);
        press.setItem(0, photo);
        press.setItem(1, new ItemStack(Items.INK_SAC));
        press.setItem(2, RDItems.EMPTY_PHOTO.createStack());
        cycles(test, press, 3);
        var copy = press.getItem(18);
        test.assertTrue(ItemStack.isSameItemSameComponents(photo, copy), "photo reprint retains ID and caption");
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        var album = RDTenguItems.ALBUM.createStack();
        player.setItemInHand(InteractionHand.MAIN_HAND, album);
        player.setItemInHand(InteractionHand.OFF_HAND, press.removeItem(18, 1));
        album.getItem().use(level, player, InteractionHand.MAIN_HAND);
        test.assertTrue(album.get(DataComponents.CONTAINER).nonEmptyItemCopyStream()
                .anyMatch(p -> ItemStack.isSameItemSameComponents(p, photo)), "album holds the reprint");
        test.succeed();
    }

    @GameTest(padding = 16)
    public void equipmentAlbumAndShogi(GameTestHelper test) {
        var actor = test.makeMockPlayer(GameType.SURVIVAL);
        var back = TrinketsApi.getAttachment(actor).getSlotAccess(DefaultTrinketSlots.CHEST_BACK, 0);
        test.assertTrue(back != null && back.set(RDTenguItems.MANTLE.createStack()) && MountainWind.wearing(actor),
                "back slot activates without equipping an elytra");
        actor.setItemInHand(InteractionHand.MAIN_HAND, RDTenguItems.SCOPE.createStack());
        actor.startUsingItem(InteractionHand.MAIN_HAND);
        test.assertTrue(actor.isScoping(), "spyglass zoom");
        actor.stopUsingItem();
        var album = RDTenguItems.ALBUM.createStack();
        actor.setItemInHand(InteractionHand.MAIN_HAND, album);
        var photo = new ItemStack(Items.FILLED_MAP);
        photo.set(DataComponents.MAP_ID, new MapId(31));
        actor.setItemInHand(InteractionHand.OFF_HAND, photo);
        album.getItem().use(test.getLevel(), actor, InteractionHand.MAIN_HAND);
        test.assertTrue(photo.isEmpty() && album.get(DataComponents.CONTAINER).nonEmptyItemCopyStream().count() == 1, "album stores map");
        actor.setShiftKeyDown(true);
        album.getItem().use(test.getLevel(), actor, InteractionHand.MAIN_HAND);
        test.assertTrue(actor.getInventory().countItem(Items.FILLED_MAP) == 1 && album.get(DataComponents.CONTAINER)
                .nonEmptyItemCopyStream().findAny().isEmpty(), "album returns exactly one");
        var board = place(test, SHOGI, 2).table();
        test.assertTrue(board.play(54,18) && board.play(81,54) && board.play(54,97)
                && !board.play(81,55) && !board.play(-1,9), "capture, drop, promote and no duplicate drop");
        test.succeed();
    }

    @GameTest(padding = 16, maxTicks = 60)
    public void windAndSentrySignal(GameTestHelper test) {
        test.setBlock(1,1,1, VENT.asBlock().defaultBlockState().setValue(DirectionalBlock.FACING, Direction.UP));
        test.setBlock(1,1,0, Blocks.REDSTONE_BLOCK);
        test.setBlock(3,1,3, BELL.asBlock());
        var enemy = test.spawn(EntityType.ZOMBIE, new BlockPos(3,2,3));
        var item = test.spawnItem(Items.PAPER, 1.5f, 2.1f, 1.5f);
        var start = item.getY();
        test.runAfterDelay(8, () -> {
            test.assertTrue(item.getY() > start + .5, "redstone lifts drops");
            test.assertTrue(test.getBlockState(new BlockPos(3,1,3)).getValue(BlockStateProperties.POWERED), "enemy detected");
            enemy.discard();
        });
        test.runAfterDelay(35, () -> {
            test.assertTrue(!test.getBlockState(new BlockPos(3,1,3)).getValue(BlockStateProperties.POWERED), "alarm cleared");
            test.succeed();
        });
    }

    @GameTest(padding = 16)
    public void newspaperRetainsPhotoAndUnsoldCopies(GameTestHelper test) {
        var level = test.getLevel();
        var press = place(test, PRESS, 1);
        var story = new ItemStack(Items.WRITTEN_BOOK);
        var title = Filterable.passThrough("Field notes");
        var text = Component.literal("A bamboo shoot");
        story.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(title,"Dev",0,
                List.of(Filterable.passThrough(text)),true));
        byte[] pixels = new byte[16384];
        for (int i = 0; i < pixels.length; i++) pixels[i] = (byte)(4 + i % 209);
        var photo = ReporterCamera.createPrint(level, pixels, text);
        press.setItem(0, story);
        press.setItem(1, photo);
        press.setItem(2, new ItemStack(Items.PAPER, 2));
        press.setItem(3, new ItemStack(Items.INK_SAC, 2));
        for (int i = 18; i < 27; i++) press.setItem(i, new ItemStack(Items.STONE, 64));
        cycles(test, press, 4);
        test.assertTrue(press.getItem(2).getCount()==2 && press.getItem(3).getCount()==2, "blocked output");
        press.setItem(18, ItemStack.EMPTY);
        cycles(test, press, 6);
        var issue = press.getItem(18);
        test.assertTrue(issue.is(RDTenguItems.NEWSPAPER.asItem()) && issue.getCount()==2
                && issue.get(DataComponents.WRITTEN_BOOK_CONTENT).pages().getLast().raw().getString().equals(text.getString())
                && photo.get(DataComponents.MAP_ID).equals(issue.get(DataComponents.MAP_ID))
                && press.getItem(0).getCount()==1 && press.getItem(1).getCount()==1
                && press.getItem(2).isEmpty() && press.getItem(3).isEmpty(), "originals, text, image and cost");
        var market = new TenguMarketData();
        var store = UUID.randomUUID();
        var role = TenguResidentData.Role.SHOPKEEPER;
        test.assertTrue(market.receiveNews(store,market.open(store,role,1,-1,0),issue), "shipment");
        var open = market.current(store);
        test.assertTrue(ItemStack.isSameItemSameComponents(open.result(open.offers().getLast()),issue)
                && market.complete(store,open,"press/0") && !market.complete(store,open,"press/0"), "exact sale, stale quote rejected");
        var ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        var saved = TenguMarketData.CODEC.encodeStart(ops, market).getOrThrow();
        var restored = TenguMarketData.CODEC.parse(ops, saved).getOrThrow();
        var next = restored.open(store,role,2,-1,0);
        test.assertTrue(next.issues().getFirst().getCount()==1 && restored.complete(store,next,"press/0")
                && restored.open(store,role,3,-1,0).issues().isEmpty(), "only unsold copies survive reload and day change");
        test.succeed();
    }

    @GameTest(padding = 38, maxTicks = 49000, skyAccess = true)
    public void unattendedPressForTwoDays(GameTestHelper test) {
        var level = test.getLevel();
        test.setTime(0);
        var lamp = RDBlocks.STONE_LANTERN.asBlock();
        var automatic = new BlockPos(1,1,6);
        var crafted = new BlockPos(2,1,6);
        test.setBlock(automatic, lamp.defaultBlockState().setValue(StreetLamp.AUTOMATIC,true));
        test.setBlock(crafted, lamp);
        level.scheduleTick(test.absolutePos(automatic),lamp,1);
        test.runAfterDelay(3000, () -> test.assertTrue(!test.getBlockState(automatic).getValue(StreetLamp.LIT)
                && test.getBlockState(crafted).getValue(StreetLamp.LIT), "only the street lamp turns off"));
        test.runAfterDelay(14000, () -> test.assertTrue(test.getBlockState(automatic).getValue(StreetLamp.LIT),
                "automatic light after sunset"));
        var source = place(test, MAIL, 1);
        var vat = place(test, VAT, 2);
        test.setBlock(2,1,1,Blocks.WATER_CAULDRON);
        place(test, RACK, 3);
        var press = place(test, PRESS, 4);
        var depot = place(test, MAIL, 6);
        var stand = place(test, NEWSSTAND, 5);
        source.address(depot.getBlockPos());
        source.initializeDepot(null,false,true);
        record Worker(String name, TenguResidentData.Role role, int x) {}
        var staff = new ArrayList<CrowTengu>();
        for (var worker : List.of(
                new Worker("tengu_paper_test",TenguResidentData.Role.SHOPKEEPER,2),
                new Worker("tengu_flight_test",TenguResidentData.Role.RESIDENT,1),
                new Worker("tengu_press_test",TenguResidentData.Role.REPORTER,4),
                new Worker("tengu_store_test",TenguResidentData.Role.SHOPKEEPER,6))) {
            String name = worker.name();
            var role = worker.role();
            int x = worker.x();
            var local = new BlockPos(x,1,3);
            var crow = test.spawn(RDEntityTypes.CROW_TENGU.get(), local);
            var p = test.absolutePos(local);
            var key = ReverieDreams.id(name);
            test.assertTrue(TenguResidents.bind(crow,new TenguResidentData.Slot(key,key,role,true,p,p,p)),name);
            staff.add(crow);
            if (role == TenguResidentData.Role.REPORTER)
                crow.setItemInHand(InteractionHand.MAIN_HAND,RDItems.TENGU_CAMERA.createStack());
        }
        var store = staff.getLast().getUUID();
        var market = level.getDataStorage().computeIfAbsent(TenguMarketData.TYPE);
        test.runAfterDelay(48000, () -> {
            var day = market.current(store);
            test.assertTrue(day != null && day.issues().size()==2 && press.news.published(1)
                    && source.find(true,s -> s.is(Items.BAMBOO)) < 0 && level.getOverworldClockTime() >= 47900,
                    "two days, tick " + level.getOverworldClockTime() + ", stock " + day
                    + ", vat " + vat.getItem(0) + ", out " + source.getItem(0) + ", in " + depot.getItem(18)
                    + ", press " + press.getItem(0) + "/" + press.getItem(1) + ", workers "
                    + staff.stream().map(c -> c.blockPosition().subtract(source.getBlockPos()) + " "
                    + c.isAlive() + "/" + c.postFlight().inFlight() + "/" + c.getMainHandItem()).toList());
            var issues = day.issues();
            int printed = issues.stream().mapToInt(ItemStack::getCount).sum();
            test.assertTrue(stand.countItem(RDTenguItems.NEWSPAPER.asItem()) == 2
                    && ItemStack.isSameItemSameComponents(stand.getItem(0), issues.getFirst())
                    && ItemStack.isSameItemSameComponents(stand.getItem(1), issues.getLast()), "two days of physical back issues, shop "
                    + issues + ", archive " + stand.getItem(0) + "/" + stand.getItem(1));
            test.assertTrue(printed + stand.countItem(RDTenguItems.NEWSPAPER.asItem()) + depot.countItem(Items.PAPER) + press.countItem(Items.PAPER) == 24
                    && press.countItem(Items.INK_SAC)==0, "24 sheets accounted for, two ink sacs consumed");
            test.assertTrue(!ItemStack.isSameItemSameComponents(issues.getFirst(),issues.getLast())
                    && issues.stream().noneMatch(s->s.has(DataComponents.MAP_ID)), "distinct text issues without simulated photos");
            test.succeed();
        });
    }

    @GameTest(padding = 24, maxTicks = 200, skyAccess = true)
    public void subscriptionRequiresTouchdownAndPayment(GameTestHelper test) {
        var depot = place(test, MAIL, 1);
        var box = place(test, MAIL, 5);
        box.setOwner(UUID.randomUUID());
        box.subscribed = true;
        var level = test.getLevel();
        var courier = test.spawn(RDEntityTypes.CROW_TENGU.get(), new BlockPos(1,2,2));
        var keeper = test.spawn(RDEntityTypes.CROW_TENGU.get(), new BlockPos(1,1,3));
        var start = depot.getBlockPos().above();
        var shop = depot.getBlockPos().south();
        var route = ReverieDreams.id("subscriber_route");
        var store = ReverieDreams.id("tengu_store_subscriptions");
        test.assertTrue(TenguResidents.bind(courier, new TenguResidentData.Slot(route, route,
                TenguResidentData.Role.RESIDENT, true, start, start, start)), "bind courier");
        test.assertTrue(TenguResidents.bind(keeper, new TenguResidentData.Slot(store, store,
                TenguResidentData.Role.SHOPKEEPER, true, shop, shop, shop)), "bind shop");
        long today = Newsroom.day(level);
        var paper = new Newsroom().compose(level, ItemStack.EMPTY, ItemStack.EMPTY, false);
        var market = level.getDataStorage().computeIfAbsent(TenguMarketData.TYPE);
        var id = keeper.getUUID();
        test.assertTrue(market.receiveNews(id, market.open(id, TenguResidentData.Role.SHOPKEEPER, today, -1, 0),
                paper.copyWithCount(3)), "three real copies");
        var quote = market.current(id);
        var order = new NewspaperDelivery(box.owner(), id, quote, "press/0", today);
        box.setItem(0, RDItems.COPPER_COIN.createStack());
        test.assertTrue(!order.deliver(level, box), "underfunded");
        box.setItem(17, RDItems.COPPER_COIN.createStack());
        for (int i = 18; i < 27; i++) box.setItem(i, new ItemStack(Items.STONE,64));
        test.assertTrue(!order.deliver(level, box), "full inbox");
        box.setItem(21, ItemStack.EMPTY);
        box.subscribed = false;
        test.assertTrue(!order.deliver(level, box), "cancelled in flight");
        box.subscribed = true;
        test.assertTrue(market.current(id) == quote && market.complete(id,quote,"press/0")
                && !order.deliver(level,box), "new shelf invalidates an old flight");
        NewspaperDelivery.request(level, box);
        test.assertTrue(depot.assigned(courier.getUUID()) && box.getItem(21).isEmpty()
                && box.countItem(RDItems.COPPER_COIN.asItem()) == 2, "no early charge");
        test.runAfterDelay(12, () -> test.assertTrue(courier.postFlight().inFlight(), "newspaper in flight"));
        test.runAfterDelay(130, () -> {
            test.assertTrue(ItemStack.matches(box.getItem(21), paper) && box.receivedDay == today
                    && box.countItem(RDItems.COPPER_COIN.asItem()) == 0 && market.current(id).uses().get("press/0") == 2,
                    "one dated issue delivered for two copper");
            box.setItem(0, RDItems.COPPER_COIN.createStack().copyWithCount(2));
            var repeat = new NewspaperDelivery(box.owner(), id, market.current(id), "press/0", today);
            test.assertTrue(!repeat.deliver(level,box) && box.getItem(0).getCount() == 2, "no repeat charge");
            test.succeed();
        });
    }

    @GameTest(padding = 16)
    public void newsstandKeepsOriginals(GameTestHelper test) {
        var stand = place(test, NEWSSTAND, 2);
        var level = test.getLevel();
        var desk = new Newsroom();
        var first = desk.compose(level, ItemStack.EMPTY, ItemStack.EMPTY, false);
        var pixels = new byte[16384];
        for (int i = 0; i < pixels.length; i++) pixels[i] = (byte)(4 + (i % 200));
        var photo = ReporterCamera.createPrint(level, pixels, Component.literal("Street"));
        var second = desk.compose(level, ItemStack.EMPTY, photo, false);
        test.assertTrue(!Newsstand.file(stand, new ItemStack(Items.PAPER)) && Newsstand.file(stand, first)
                && Newsstand.file(stand, second), "post real issues");
        stand.work(level);
        test.assertTrue(stand.stand.number() == Newsroom.day(level) + 1
                && stand.stand.photo() == photo.get(DataComponents.MAP_ID).id()
                && ItemStack.matches(stand.getItem(1), first), "cover, photo and archive");
        for (int i = 2; i < 27; i++) stand.setItem(i, first.copy());
        test.assertTrue(!Newsstand.file(stand,first) && ItemStack.matches(stand.getItem(0), second)
                && stand.countItem(RDTenguItems.NEWSPAPER.asItem()) == 27, "full archive refuses without loss");
        stand.removeItemNoUpdate(0);
        stand.work(level);
        test.assertTrue(stand.stand.photo() == -1 && stand.stand.number() == -1, "stale cover cleared");
        test.succeed();
    }

    @GameTest(padding = 16, skyAccess = true)
    public void kiteCatchesWindAndReelsIn(GameTestHelper test) {
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        var level = test.getLevel();
        player.setPos(Vec3.atBottomCenterOf(test.absolutePos(new BlockPos(3,1,1))));
        player.setYRot(0);
        var spool = RDTenguItems.KITE.createStack();
        player.setItemInHand(InteractionHand.MAIN_HAND, spool);
        spool.getItem().use(level, player, InteractionHand.MAIN_HAND);
        var kites = level.getEntitiesOfClass(WashiKite.class,
                player.getBoundingBox().inflate(4), k -> k.owner() == player);
        test.assertTrue(kites.size() == 1 && player.isUsingItem(), "one tethered kite");
        var kite = kites.getFirst();
        MountainWind.jet(level, kite.blockPosition().below(), Direction.UP);
        test.assertTrue(kite.getDeltaMovement().y > .2, "vent lifts kite");
        player.stopUsingItem();
        kite.tick();
        test.assertTrue(kite.isRemoved() && player.getMainHandItem().getCount() == 1, "release returns the sole kite");
        test.succeed();
    }

    @GameTest(padding = 20, maxTicks = 200, skyAccess = true)
    public void courierRestocksShopAfterLanding(GameTestHelper test) {
        var source = place(test, MAIL, 1);
        var destination = place(test, MAIL, 5);
        source.address(destination.getBlockPos());
        source.setItem(0, new ItemStack(Items.PAPER, 8));
        var level = test.getLevel();
        var crow = test.spawn(RDEntityTypes.CROW_TENGU.get(), new BlockPos(1, 2, 2));
        var keeper = test.spawn(RDEntityTypes.CROW_TENGU.get(), new BlockPos(5, 1, 3));
        var sender = source.getBlockPos().above();
        var receiver = destination.getBlockPos().south();
        var id = ReverieDreams.id("courier_test");
        var store = ReverieDreams.id("courier_test_shop");
        test.assertTrue(TenguResidents.bind(crow, new TenguResidentData.Slot(id, id, TenguResidentData.Role.RESIDENT, true,
                sender,sender,sender)), "courier assigned");
        test.assertTrue(TenguResidents.bind(keeper, new TenguResidentData.Slot(store, store, TenguResidentData.Role.SHOPKEEPER, true,
                receiver,receiver,receiver)), "keeper assigned");
        var market = level.getDataStorage().computeIfAbsent(TenguMarketData.TYPE);
        var uuid = keeper.getUUID();
        var opening = market.open(uuid, TenguResidentData.Role.SHOPKEEPER, Math.floorDiv(level.getOverworldClockTime(),24000L), -1,0);
        test.assertTrue(market.complete(uuid, opening, "paper"), "one sale");
        var sold = market.current(uuid);
        source.work(level);
        test.assertTrue(source.getItem(0).getCount() == 8 && destination.isEmpty(), "goods remain at source until landing");
        test.assertTrue(source.assigned(crow.getUUID()), "the nearby courier accepts the parcel");
        test.runAfterDelay(10, () -> test.assertTrue(crow.postFlight().inFlight() && crow.getY() > sender.getY(),
                "courier took off, position " + crow.position() + " from " + sender));
        test.runAfterDelay(110, () -> {
            test.assertTrue(source.isEmpty() && destination.isEmpty() && market.current(uuid).uses().get("paper") == 0
                    && market.current(uuid).deliveries().size() == 1 && !market.canTake(uuid, sold, "paper"),
                    "flight stock, out " + source.getItem(0) + ", in " + destination.getItem(18) + ", position " + crow.position()
                            + ", shop " + market.current(uuid));
            test.succeed();
        });
    }
}
