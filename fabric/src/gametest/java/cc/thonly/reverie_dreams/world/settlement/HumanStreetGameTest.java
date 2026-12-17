package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.entity.HumanEntity;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import eu.pb4.sgui.impl.virtual.merchant.VirtualMerchantScreenHandler;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.HashedStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class HumanStreetGameTest {
    @GameTest(setupTicks = 10, maxTicks = 6000)
    public void sixResidentsKeepActivitiesAndPhysicalBooksSurviveFullChestUnloadDeathAndReload(GameTestHelper helper) {
        var level = helper.getLevel();
        var clock = level.dimensionType().defaultClock().orElseThrow();
        long originalClock = level.getOverworldClockTime();
        level.getServer().clockManager().setTotalTicks(clock, 6000);
        for (int x = 0; x < 36; x++) for (int z = 0; z < 26; z++) helper.setBlock(new BlockPos(x, 40, z), Blocks.STONE);
        BlockPos origin = helper.absolutePos(new BlockPos(0, 41, 0));
        for (int x = (origin.getX() - 24) >> 4; x <= (origin.getX() + 60) >> 4; x++)
            for (int z = (origin.getZ() - 24) >> 4; z <= (origin.getZ() + 50) >> 4; z++) {
                level.setChunkForced(x, z, true); level.getChunk(x, z);
            }
        var residents = new ArrayList<HumanEntity>();
        for (int i = 0; i < 6; i++) {
            BlockPos foot = new BlockPos(2 + i * 5, 41, 3);
            var state = Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH);
            helper.setBlock(foot, state.setValue(BedBlock.PART, BedPart.FOOT));
            helper.setBlock(foot.south(), state.setValue(BedBlock.PART, BedPart.HEAD));
            var human = helper.spawn(RDEntityTypes.HUMAN.get(), new BlockPos(3 + i * 5, 41, 5));
            human.setResidenceBed(helper.absolutePos(foot.south()));
            human.setResidencePost(origin.offset(3 + i * 5, 0, 14), true);
            helper.setBlock(new BlockPos(4 + i * 5, 41, 14), Blocks.CRAFTING_TABLE);
            human.setNoAi(true);
            residents.add(human);
        }
        var owner = residents.getFirst();
        var locations = new HumanVillageShop.Locations(origin.offset(6, 0, 8), origin.offset(8, 0, 8), origin.offset(8, 0, 9));
        level.setBlockAndUpdate(locations.goods(), Blocks.BARREL.defaultBlockState());
        level.setBlockAndUpdate(locations.till(), Blocks.BARREL.defaultBlockState());
        helper.assertTrue(HumanVillageShop.install(level, owner, locations), "generated-home shop fixture installs");
        owner.snapTo(Vec3.atBottomCenterOf(locations.post()));
        var goods = (RandomizableContainerBlockEntity) level.getBlockEntity(locations.goods());
        var till = (RandomizableContainerBlockEntity) level.getBlockEntity(locations.till());
        BlockPos supply = origin.offset(5, 0, 20), supplyStand = supply.east();
        level.setBlockAndUpdate(supply, Blocks.CHEST.defaultBlockState());
        var source = (RandomizableContainerBlockEntity) level.getBlockEntity(supply);
        var named = new ItemStack(Items.BOOK, 9);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("private books - not stock"));
        source.setItem(0, named.copy());
        source.setItem(1, new ItemStack(Items.BOOK, 8));
        HumanEntity[] carrier = {residents.get(1)};
        CompoundTag[] savedEntity = {null};
        BlockPos[] pausePoint = {null};
        long[] activityEnd = {0};

        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(HumanVillageStreet.existing(level) != null
                                && HumanVillageStreet.existing(level).resident(owner.getUUID()) != null,
                        "the existing shopkeeper enrols without creating another entity"))
                .thenExecute(() -> {
                    var street = HumanVillageStreet.existing(level);
                    for (int i = 1; i < residents.size(); i++) helper.assertTrue(HumanVillageStreet.register(street, residents.get(i)), "register neighbour " + i);
                    helper.assertTrue(street.residents().size() == 6 && street.residents().stream().map(HumanVillageStreet.Resident::home).distinct().count() == 6,
                            "exactly six stable identities have six distinct real beds");
                    helper.assertFalse(HumanVillageStreet.register(street, carrier[0]), "repeated registration never duplicates a person");
                    for (var human : residents) human.setNoAi(false);
                })
                .thenWaitUntil(() -> {
                    for (int i = 1; i < residents.size(); i++) helper.assertTrue(residents.get(i).residencePost() != null
                                    && near(residents.get(i), residents.get(i).residencePost()),
                            "neighbour reaches a verified separate daytime place " + i + " " + residents.get(i).residenceActivity());
                })
                .thenExecute(() -> {
                    var human = residents.get(4);
                    BlockPos target = human.residencePost().south(3);
                    human.planResidenceLeisure(target, 0, level.getGameTime() + 1500);
                })
                .thenWaitUntil(() -> helper.assertTrue("resting_outside".equals(residents.get(4).residenceActivity()), "one neighbour walks out and then stays at leisure"))
                .thenExecute(() -> {
                    pausePoint[0] = residents.get(4).residenceLeisure(); activityEnd[0] = residents.get(4).residenceLeisureUntil();
                    helper.assertTrue(activityEnd[0] > level.getGameTime() + 600, "leisure has a real duration after arrival");
                    reloadData(level);
                    helper.assertTrue(HumanVillageStreet.existing(level).residents().size() == 6, "six identities survive SavedData serialization");
                })
                .thenIdle(100)
                .thenExecute(() -> {
                    helper.assertTrue(near(residents.get(4), pausePoint[0]) && residents.get(4).residenceLeisureUntil() == activityEnd[0], "resident holds the same activity for 100 ticks");
                    helper.assertTrue(near(owner, locations.post()), "the shopkeeper remains at the predictable counter");
                    var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
                    residents.get(4).save(out);
                    var restoredLeisure = RDEntityTypes.HUMAN.get().create(level, EntitySpawnReason.LOAD);
                    restoredLeisure.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), out.buildResult()));
                    helper.assertTrue(pausePoint[0].equals(restoredLeisure.residenceLeisure()) && restoredLeisure.residenceLeisureUntil() == activityEnd[0], "resident save retains its chosen activity and remaining duration");
                    level.getServer().clockManager().setTotalTicks(clock, 14000);
                })
                .thenWaitUntil(() -> {
                    for (var human : residents) helper.assertTrue(human.isSleeping() && human.getSleepingPos().filter(human.residenceBed()::equals).isPresent(), "every resident actually returns to its own bed: " + human.getUUID() + " " + human.residenceActivity());
                })
                .thenExecute(() -> level.getServer().clockManager().setTotalTicks(clock, 2000))
                .thenWaitUntil(() -> helper.assertTrue(!owner.isSleeping() && near(owner, locations.post())
                        && !residents.get(1).isSleeping() && !residents.get(2).isSleeping()
                        && residents.get(3).isSleeping() && residents.get(4).isSleeping() && residents.get(5).isSleeping(), "early workers are out while the three late neighbours remain in their own beds"))
                .thenExecute(() -> level.getServer().clockManager().setTotalTicks(clock, 6000))
                .thenWaitUntil(() -> helper.assertTrue(residents.stream().noneMatch(HumanEntity::isSleeping), "later neighbours wake at their separate work times"))
                .thenExecute(() -> {
                    goods.clearContent();
                    helper.assertFalse(HumanVillageStreet.bindSupply(level, locations.goods(), locations.goods().west()), "shop stock cannot become its own supply");
                    helper.assertTrue(HumanVillageStreet.bindSupply(level, supply, supplyStand), "explicit supply chest binding is accepted");
                    for (int slot = 0; slot < goods.getContainerSize(); slot++) goods.setItem(slot, new ItemStack(Items.STONE, 64));
                })
                .thenWaitUntil(() -> {
                    var haul = data(level).haul(carrier[0].getUUID());
                    helper.assertTrue(haul != null && haul.cargo().getCount() == 8, "the resident actually reaches supply and carries eight books: " + HumanVillageStreet.existing(level).status());
                    helper.assertTrue(source.getItem(1).isEmpty() && ItemStack.matches(source.getItem(0), named), "ordinary stock leaves the real supply; named books stay untouched");
                    helper.assertFalse(HumanEconomy.ready(carrier[0]), "NPC shopping cannot interrupt an outstanding haul");
                })
                .thenExecute(() -> {
                    HumanVillageStreet.pause(level, true);
                    var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
                    helper.assertTrue(carrier[0].save(out), "carrier saves while carrying");
                    savedEntity[0] = out.buildResult();
                    carrier[0].remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
                    reloadData(level);
                    helper.assertTrue(data(level).haul(carrier[0].getUUID()).cargo().getCount() == 8, "unload and dimension reload preserve exactly one cargo owner");
                })
                .thenIdle(5)
                .thenExecute(() -> {
                    carrier[0] = RDEntityTypes.HUMAN.get().create(level, EntitySpawnReason.LOAD);
                    carrier[0].load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), savedEntity[0]));
                    level.addFreshEntity(carrier[0]); residents.set(1, carrier[0]);
                })
                .thenWaitUntil(() -> {
                    var haul = data(level).haul(carrier[0].getUUID());
                    helper.assertTrue(haul != null && near(carrier[0], haul.destination().approach()), "reloaded carrier physically reaches the delivery station");
                })
                .thenIdle(70)
                .thenExecute(() -> {
                    helper.assertTrue(data(level).haul(carrier[0].getUUID()).cargo().getCount() == 8, "a full destination keeps all eight in transit");
                    goods.setItem(0, new ItemStack(Items.BOOK, 62));
                })
                .thenIdle(70)
                .thenExecute(() -> {
                    helper.assertTrue(goods.getItem(0).getCount() == 62 && data(level).haul(carrier[0].getUUID()).cargo().getCount() == 8,
                            "room for two never partially deposits or duplicates a batch of eight");
                    goods.setItem(0, ItemStack.EMPTY);
                })
                .thenWaitUntil(() -> helper.assertTrue(data(level).haul(carrier[0].getUUID()) == null && goods.getItem(0).getCount() == 8, "all eight books enter the real shop stock once"))
                .thenExecute(() -> {
                    var player = helper.makeMockServerPlayerInLevel(); player.snapTo(Vec3.atBottomCenterOf(locations.post().west()));
                    helper.assertTrue(owner.settlementTradeSession().open(owner, player), "a player can buy the delivered stock");
                    var menu = (VirtualMerchantScreenHandler) player.containerMenu;
                    menu.getSlot(0).setByPlayer(new ItemStack(RDItems.COPPER_COIN.asItem(), HumanMarketCatalog.BOOK_PRICE));
                    click(player, menu);
                    helper.assertTrue(menu.getCarried().is(Items.BOOK) && goods.getItem(0).getCount() == 7
                            && till.getItem(0).getCount() == HumanMarketCatalog.BOOK_PRICE, "one delivered book sells for an actual payment into the till");
                    click(player, menu);
                    helper.assertTrue(menu.getCarried().getCount() == 1 && goods.getItem(0).getCount() == 7, "repeated click cannot repeat that sale");
                    player.getInventory().add(menu.getCarried().copy()); menu.setCarried(ItemStack.EMPTY); owner.settlementTradeSession().close();
                    goods.clearContent();
                    HumanVillageStreet.pause(level, false);
                })
                .thenIdle(240)
                .thenExecute(() -> {
                    helper.assertTrue(data(level).haul(carrier[0].getUUID()) == null && goods.isEmpty()
                                    && ItemStack.matches(source.getItem(0), named),
                            "an empty ordinary supply neither creates stock nor steals named books");
                    source.setItem(1, new ItemStack(Items.BOOK, 3));
                })
                .thenWaitUntil(() -> helper.assertTrue(data(level).haul(carrier[0].getUUID()) != null
                        && data(level).haul(carrier[0].getUUID()).cargo().getCount() == 3, "a second real shipment takes only the three available ordinary books"))
                .thenExecute(() -> {
                    carrier[0].hurtServer(level, level.damageSources().generic(), 10000);
                    helper.assertFalse(carrier[0].isAlive(), "carrier really dies in transit");
                    helper.assertTrue(data(level).haul(carrier[0].getUUID()).cargo().getCount() == 3, "death preserves three books in dimension escrow");
                    helper.assertTrue(HumanVillageStreet.existing(level).carrier().deceased(), "death is distinct from unloading; the slot is never silently respawned");
                    reloadData(level);
                    for (int slot = 0; slot < source.getContainerSize(); slot++) source.setItem(slot, new ItemStack(Items.STONE, 64));
                    helper.assertFalse(HumanVillageStreet.recover(level), "full source cannot accept recovery and cannot erase cargo");
                    helper.assertTrue(data(level).haul(carrier[0].getUUID()).cargo().getCount() == 3, "failed recovery keeps all cargo after reload");
                    source.setItem(1, ItemStack.EMPTY);
                    helper.assertTrue(HumanVillageStreet.recover(level), "administrator returns the deceased carrier's exact batch to its original source");
                    helper.assertFalse(HumanVillageStreet.recover(level), "repeating recovery cannot create another batch");
                    helper.assertTrue(source.getItem(1).getCount() == 3 && data(level).haul(carrier[0].getUUID()) == null, "all three returned books have one final owner");
                    helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, carrier[0].getBoundingBox().inflate(4), e -> e.getItem().is(Items.BOOK)).isEmpty(), "cargo is not also dropped from the dead NPC inventory/archive");
                    var actions = data(level).haulReceipts().stream().map(SettlementPilotData.HaulReceipt::action).toList();
                    helper.assertTrue(actions.containsAll(List.of("queued", "picked_up", "delivered", "carrier_unloaded_cargo_retained", "carrier_died", "returned_to_source")), "saved audit covers each transfer and interruption: " + actions);
                    System.out.println("STREET_HAUL_PROOF residents=6 first=8 sold=1 second=3 recovered=3 receipts=" + actions);
                    for (var human : residents) { human.settlementTradeSession().close(); human.discard(); }
                    level.getServer().clockManager().setTotalTicks(clock, originalClock);
                }).thenSucceed();
    }

    @GameTest(setupTicks = 1)
    public void sixSchedulesHaveDifferentBoundariesAndShopHoursStayFixed(GameTestHelper helper) {
        var routines = new ArrayList<SettlementPilotData.Routine>();
        for (int slot = 0; slot < 6; slot++) routines.add(HumanVillageStreet.routine(new HumanVillageStreet.Resident(UUID.randomUUID(), BlockPos.ZERO, slot, null, false)));
        helper.assertTrue(routines.stream().map(SettlementPilotData.Routine::workStart).distinct().count() == 6
                && routines.stream().map(SettlementPilotData.Routine::workEnd).distinct().count() == 6, "departures and returns have six separate stable boundaries");
        helper.assertFalse(routines.getFirst().isWorking(999), "shop has not opened early");
        helper.assertTrue(routines.getFirst().isWorking(1000) && routines.getFirst().isWorking(11999), "shop hours are predictable");
        helper.assertFalse(routines.getFirst().isWorking(12000), "closing time remains fixed");
        helper.assertTrue(routines.stream().anyMatch(r -> r.isWorking(2000)) && routines.stream().anyMatch(r -> !r.isWorking(2000)), "some are out while others are still home");
        helper.succeed();
    }

    private static SettlementPilotData data(ServerLevel level) { return SettlementPilotData.getOrCreate(level); }
    private static boolean near(HumanEntity human, BlockPos pos) {
        return Math.abs(human.getX() - pos.getX() - .5) < .9 && Math.abs(human.getZ() - pos.getZ() - .5) < .9 && Math.abs(human.getY() - pos.getY()) < .8;
    }
    private static void reloadData(ServerLevel level) {
        level.getDataStorage().set(SettlementPilotData.TYPE, SettlementPilotData.CODEC.parse(NbtOps.INSTANCE,
                SettlementPilotData.CODEC.encodeStart(NbtOps.INSTANCE, data(level)).getOrThrow()).getOrThrow());
        var street = HumanVillageStreet.existing(level);
        level.getDataStorage().set(HumanVillageStreet.State.TYPE, HumanVillageStreet.State.CODEC.parse(NbtOps.INSTANCE,
                HumanVillageStreet.State.CODEC.encodeStart(NbtOps.INSTANCE, street).getOrThrow()).getOrThrow());
    }
    private static void click(ServerPlayer player, AbstractContainerMenu menu) {
        try {
            var map = ServerboundContainerClickPacket.class.getMethod("changedSlots").getReturnType();
            var maps = Class.forName(map.getName() + "s", true, map.getClassLoader());
            var packet = ServerboundContainerClickPacket.class.getConstructor(int.class, int.class, short.class,
                    byte.class, ContainerInput.class, map, HashedStack.class);
            player.connection.handleContainerClick(packet.newInstance(menu.containerId, menu.getStateId(), (short) 2,
                    (byte) 0, ContainerInput.PICKUP, maps.getMethod("emptyMap").invoke(null), HashedStack.EMPTY));
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }
}
