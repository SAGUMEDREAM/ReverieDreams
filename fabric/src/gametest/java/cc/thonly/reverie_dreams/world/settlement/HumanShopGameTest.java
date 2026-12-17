package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.HumanEntity;
import cc.thonly.reverie_dreams.world.gensokyo.data.GensokyoMapData;
import cc.thonly.reverie_dreams.mixin.accessor.StructureTemplateAccessor;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import eu.pb4.sgui.impl.virtual.merchant.VirtualMerchantScreenHandler;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.HashedStack;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Real packets and authored shop geometry exercise the complete first-shop path. */
public final class HumanShopGameTest {
    @GameTest(setupTicks = 10, maxTicks = 1600)
    public void generatedShopConservesMoneyStockAndOwnershipAcrossCustomersReloadAndNight(GameTestHelper helper) {
        var level = helper.getLevel();
        var origin = helper.absolutePos(new BlockPos(0, 60, 0));
        for (int x = (origin.getX() - 32) >> 4; x <= (origin.getX() + 48) >> 4; x++)
            for (int z = (origin.getZ() - 32) >> 4; z <= (origin.getZ() + 48) >> 4; z++) {
                level.setChunkForced(x, z, true);
                level.getChunk(x, z);
            }
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        for (int x = -12; x < 24; x++) for (int z = -4; z < 26; z++)
            level.setBlock(origin.offset(x, 0, z), Blocks.STONE.defaultBlockState(), flags);
        var template = level.getStructureManager().get(Identifier.parse("reverie_dreams:gensokyo/human_village_b_corner_goods")).orElseThrow();
        for (var info : ((StructureTemplateAccessor) template).reverie$getPalettes().getFirst().blocks())
            level.setBlock(origin.offset(info.pos()), info.state(), flags);
        var anchor = new GensokyoMapData.Anchor(Identifier.parse("reverie_dreams:human_village_lot_502"), "template",
                Identifier.parse("reverie_dreams:gensokyo/human_village_b_corner_goods"), null, origin, "NONE", "NONE", 1, 1);
        var locations = HumanVillageShop.locations(anchor).orElseThrow();
        var goods = (RandomizableContainerBlockEntity) level.getBlockEntity(locations.goods());
        var till = (RandomizableContainerBlockEntity) level.getBlockEntity(locations.till());
        helper.assertTrue(goods != null && till != null, "reuse two original barrels in the generated corner-goods home");
        var head = origin.offset(6, 1, 10);
        var human = RDEntityTypes.HUMAN.get().create(level, EntitySpawnReason.STRUCTURE);
        human.setResidenceBed(head);
        human.snapTo(Vec3.atBottomCenterOf(origin.offset(5, 1, 8)));
        level.addFreshEntity(human);
        var clock = level.dimensionType().defaultClock().orElseThrow();
        long originalTime = level.getOverworldClockTime();
        level.getServer().clockManager().setTotalTicks(clock, 6000);
        var initializer = new HumanVillageShop(human);
        helper.startSequence().thenWaitUntil(() -> {
            initializer.survey(level, locations);
            helper.assertTrue(SettlementPilotData.hasAssignment(human), "budgeted home-to-shop and return survey automatically registers a shopkeeper");
        }).thenExecute(() -> {
            helper.assertTrue(goods.getItem(0).getCount() == 8 && goods.getItem(0).is(Items.BOOK), "seed eight books once");
        }).thenWaitUntil(() -> helper.assertTrue(human.position().distanceToSqr(Vec3.atBottomCenterOf(locations.post())) < .4,
                "shopkeeper physically reaches the post: " + human.position()))
                .thenExecute(() -> {
                    ServerPlayer first = player(helper, locations.post().west());
                    ServerPlayer second = player(helper, locations.post().north());
                    helper.assertTrue(human.settlementTradeSession().open(human, first), "daytime purchase opens existing merchant GUI");
                    helper.assertFalse(human.settlementTradeSession().open(human, second), "second player cannot replace active customer");
                    helper.assertTrue(human.settlementTradeSession().status(human, second) == SettlementTradeSession.Status.BUSY, "busy feedback is explicit");
                    var menu = (VirtualMerchantScreenHandler) first.containerMenu;
                    menu.getSlot(0).setByPlayer(coins(2 * HumanMarketCatalog.BOOK_PRICE));
                    goods.setItem(0, ItemStack.EMPTY);
                    click(first, menu);
                    helper.assertTrue(menu.getCarried().isEmpty() && menu.getSlot(0).getItem().getCount() == 2 * HumanMarketCatalog.BOOK_PRICE && till.isEmpty(), "stale sold-out click takes no money");
                    helper.assertTrue(human.settlementTradeSession().status(human, first) == SettlementTradeSession.Status.SOLD_OUT, "sold-out feedback is explicit");
                    goods.setItem(0, new ItemStack(Items.BOOK, 2));
                    for (int i = 0; i < till.getContainerSize(); i++) till.setItem(i, new ItemStack(Items.STONE, 64));
                    click(first, menu);
                    helper.assertTrue(menu.getCarried().isEmpty() && menu.getSlot(0).getItem().getCount() == 2 * HumanMarketCatalog.BOOK_PRICE && goods.getItem(0).getCount() == 2, "full till leaves payment and goods unchanged");
                    till.clearContent();
                    click(first, menu);
                    helper.assertTrue(menu.getCarried().is(Items.BOOK) && menu.getCarried().getCount() == 1
                            && menu.getSlot(0).getItem().getCount() == 1 * HumanMarketCatalog.BOOK_PRICE && goods.getItem(0).getCount() == 1
                            && till.getItem(0).getCount() == 1 * HumanMarketCatalog.BOOK_PRICE, "first actual packet conserves one book and its full price");
                    first.getInventory().add(menu.getCarried().copy());
                    menu.setCarried(ItemStack.EMPTY);
                    click(first, menu);
                    helper.assertTrue(menu.getCarried().is(Items.BOOK) && menu.getSlot(0).getItem().isEmpty()
                            && goods.isEmpty() && till.getItem(0).getCount() == 2 * HumanMarketCatalog.BOOK_PRICE, "same menu buys the second batch from actual remaining stock");
                    first.getInventory().add(menu.getCarried().copy());
                    menu.setCarried(ItemStack.EMPTY);
                    menu.getSlot(0).setByPlayer(coins(HumanMarketCatalog.BOOK_PRICE));
                    click(first, menu);
                    helper.assertTrue(menu.getCarried().isEmpty() && menu.getSlot(0).getItem().getCount() == 1 * HumanMarketCatalog.BOOK_PRICE && till.getItem(0).getCount() == 2 * HumanMarketCatalog.BOOK_PRICE, "repeated packet after final stock takes no payment");
                    var pilotTag = SettlementPilotData.CODEC.encodeStart(NbtOps.INSTANCE, SettlementPilotData.getOrCreate(level)).getOrThrow();
                    var ownerTag = HumanVillageShop.State.CODEC.encodeStart(NbtOps.INSTANCE, level.getDataStorage().get(HumanVillageShop.State.TYPE)).getOrThrow();
                    var goodsTag = goods.saveWithFullMetadata(level.registryAccess());
                    var tillTag = till.saveWithFullMetadata(level.registryAccess());
                    goods.clearContent(); till.clearContent();
                    goods.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), goodsTag));
                    till.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tillTag));
                    level.getDataStorage().set(SettlementPilotData.TYPE, SettlementPilotData.CODEC.parse(NbtOps.INSTANCE, pilotTag).getOrThrow());
                    level.getDataStorage().set(HumanVillageShop.State.TYPE, HumanVillageShop.State.CODEC.parse(NbtOps.INSTANCE, ownerTag).getOrThrow());
                    click(first, menu);
                    helper.assertTrue(menu.getCarried().isEmpty() && menu.getSlot(0).getItem().getCount() == 1 * HumanMarketCatalog.BOOK_PRICE && till.getItem(0).getCount() == 2 * HumanMarketCatalog.BOOK_PRICE,
                            "old menu after saved-data replacement cannot replay a sale or consume payment");
                    human.settlementTradeSession().close();
                    helper.assertFalse(human.settlementTradeSession().open(human, second), "second shopper cannot buy the already sold last book after reload");
                    helper.assertTrue(HumanVillageShop.install(level, human, locations) && goods.isEmpty() && till.getItem(0).getCount() == 2 * HumanMarketCatalog.BOOK_PRICE,
                            "normal save/reload never seeds again or replays a completed sale");
                    var replacement = RDEntityTypes.HUMAN.get().create(level, EntitySpawnReason.STRUCTURE);
                    replacement.setResidenceBed(head);
                    helper.assertFalse(HumanVillageShop.install(level, replacement, locations), "ownership prevents a second shopkeeper");
                    goods.setItem(0, new ItemStack(Items.BOOK));
                    helper.assertTrue(human.settlementTradeSession().open(human, second), "physical replenishment reopens sales");
                    var secondMenu = (VirtualMerchantScreenHandler) second.containerMenu;
                    secondMenu.getSlot(0).setByPlayer(coins(HumanMarketCatalog.BOOK_PRICE));
                    click(second, secondMenu);
                    helper.assertTrue(secondMenu.getCarried().is(Items.BOOK) && goods.isEmpty() && till.getItem(0).getCount() == 3 * HumanMarketCatalog.BOOK_PRICE, "second buyer receives precisely one restocked book");
                    second.getInventory().add(secondMenu.getCarried().copy());
                    secondMenu.setCarried(ItemStack.EMPTY);
                    goods.setItem(0, new ItemStack(Items.BOOK));
                }).thenIdle(80).thenExecute(() -> {
                    helper.assertTrue(human.settlementTradeSession().isActive()
                            && human.position().distanceToSqr(Vec3.atBottomCenterOf(locations.post())) < .5
                            && human.getNavigation().isDone(), "active trade holds the post for eighty ticks");
                    level.getServer().clockManager().setTotalTicks(clock, 13000);
                }).thenIdle(3).thenExecute(() -> {
                    helper.assertFalse(human.settlementTradeSession().isActive(), "closing time releases and closes the active menu");
                    ServerPlayer late = player(helper, human.blockPosition().west());
                    helper.assertTrue(human.settlementTradeSession().status(human, late) == SettlementTradeSession.Status.CLOSED, "closing-time feedback is explicit");
                    helper.assertFalse(human.settlementTradeSession().open(human, late), "nighttime refuses trade without consuming anything");
                    helper.assertTrue(till.getItem(0).getCount() == 3 * HumanMarketCatalog.BOOK_PRICE && goods.getItem(0).getCount() == 1, "closed shop inventories unchanged");
                }).thenWaitUntil(() -> helper.assertTrue(human.isSleeping(), "shopkeeper returns and sleeps at assigned home"))
                .thenExecute(() -> level.getServer().clockManager().setTotalTicks(clock, 6000))
                .thenWaitUntil(() -> helper.assertTrue(!human.isSleeping() && human.position().distanceToSqr(Vec3.atBottomCenterOf(locations.post())) < .5,
                        "next day shopkeeper physically returns to the shop"))
                .thenExecute(() -> {
                    human.settlementTradeSession().close();
                    var data = SettlementPilotData.getOrCreate(level);
                    var layout = data.layout(HumanVillageShop.SHOP);
                    data.removeLayout(HumanVillageShop.SHOP);
                    var legacy = Identifier.parse("reverie_dreams:human_village_curio_shop");
                    data.putLayout(legacy, layout);
                    helper.assertTrue(SettlementPilotData.assign(human, legacy, HumanVillageShop.ROLE, head), "recreate only the earlier erroneous fixed-building job");
                    HumanVillageShop.retireLegacyShop(level);
                    helper.assertTrue(data.layout(legacy) == null && !SettlementPilotData.hasAssignment(human)
                            && level.getDataStorage().get(HumanVillageShop.State.TYPE).binding() == null,
                            "retire the fixed-building job and release the shop binding");
                    helper.assertTrue(human.isAlive() && till.getItem(0).getCount() == 3 * HumanMarketCatalog.BOOK_PRICE && goods.getItem(0).getCount() == 1,
                            "retiring a legacy job preserves its resident and every stored item");
                    human.discard();
                    level.getServer().clockManager().setTotalTicks(clock, originalTime);
                }).thenSucceed();
    }

    @GameTest
    public void onlyGeneratedCornerShopsQualifyAndAllTransformsUseTheOriginalBarrels(GameTestHelper helper) {
        var template = Identifier.parse("reverie_dreams:gensokyo/human_village_b_corner_goods");
        var origin = new BlockPos(100, 640, 200);
        for (var mirror : Mirror.values()) for (var rotation : Rotation.values()) {
            var plot = new GensokyoMapData.Anchor(Identifier.parse("reverie_dreams:human_village_lot_502"), "template",
                    template, null, origin, rotation.name(), mirror.name(), 1, 1);
            var locations = HumanVillageShop.locations(plot).orElseThrow();
            helper.assertTrue(locations.goods().equals(StructureTemplate.transform(new BlockPos(6, 1, 5), mirror, rotation, BlockPos.ZERO).offset(origin)),
                    "stock barrel follows resolved plot mirror and rotation");
            helper.assertTrue(locations.till().equals(StructureTemplate.transform(new BlockPos(6, 1, 6), mirror, rotation, BlockPos.ZERO).offset(origin)),
                    "till barrel follows resolved plot mirror and rotation");
            helper.assertTrue(locations.post().equals(StructureTemplate.transform(new BlockPos(5, 1, 6), mirror, rotation, BlockPos.ZERO).offset(origin)),
                    "counter post follows resolved plot mirror and rotation");
        }
        for (String id : List.of("human_village_curio_shop", "human_village_seiran_ringo", "human_village_suzunaan", "human_village_fixed_house")) {
            var fixed = new GensokyoMapData.Anchor(Identifier.parse("reverie_dreams:" + id), "template", template,
                    null, origin, "NONE", "NONE", 1, 1);
            helper.assertTrue(HumanVillageShop.locations(fixed).isEmpty(), "fixed landmarks never qualify even with the same shop template: " + id);
        }
        helper.succeed();
    }

    private static ItemStack coins(int count) { return new ItemStack(RDItems.COPPER_COIN.asItem(), count); }
    private static ServerPlayer player(GameTestHelper helper, BlockPos pos) {
        var player = helper.makeMockServerPlayerInLevel();
        player.snapTo(Vec3.atBottomCenterOf(pos));
        return player;
    }
    private static void click(ServerPlayer player, AbstractContainerMenu menu) {
        try {
            var map = ServerboundContainerClickPacket.class.getMethod("changedSlots").getReturnType();
            var maps = Class.forName(map.getName() + "s", true, map.getClassLoader());
            var constructor = ServerboundContainerClickPacket.class.getConstructor(int.class, int.class, short.class,
                    byte.class, ContainerInput.class, map, HashedStack.class);
            player.connection.handleContainerClick(constructor.newInstance(menu.containerId, menu.getStateId(),
                    (short) 2, (byte) 0, ContainerInput.PICKUP, maps.getMethod("emptyMap").invoke(null), HashedStack.EMPTY));
        } catch (ReflectiveOperationException exception) { throw new AssertionError(exception); }
    }
}
