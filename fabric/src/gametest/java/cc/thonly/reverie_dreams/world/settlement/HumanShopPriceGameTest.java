package cc.thonly.reverie_dreams.world.settlement;

import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import eu.pb4.sgui.impl.virtual.merchant.VirtualMerchantScreenHandler;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.HashedStack;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.phys.Vec3;

public final class HumanShopPriceGameTest {
    @GameTest(setupTicks = 1)
    public void builtInLegacyPriceMigratesOnceWithoutTouchingStockTillOrCustomQuotes(GameTestHelper helper) {
        var level = helper.getLevel();
        var clock = level.dimensionType().defaultClock().orElseThrow();
        long time = level.getOverworldClockTime();
        level.getServer().clockManager().setTotalTicks(clock, 6000);
        var post = helper.absolutePos(new BlockPos(3, 1, 3));
        for (int x = 0; x < 8; x++) for (int z = 0; z < 8; z++) helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        helper.setBlock(new BlockPos(5, 1, 3), Blocks.BARREL);
        helper.setBlock(new BlockPos(5, 1, 4), Blocks.BARREL);
        var locations = new HumanVillageShop.Locations(post, post.offset(2, 0, 0), post.offset(2, 0, 1));
        var resident = RDEntityTypes.HUMAN.get().create(level, EntitySpawnReason.STRUCTURE);
        resident.setResidenceBed(post.south()); resident.snapTo(Vec3.atBottomCenterOf(post)); level.addFreshEntity(resident);
        try {
            helper.assertTrue(HumanVillageShop.install(level, resident, locations), "new generated shop installs");
            var data = SettlementPilotData.getOrCreate(level);
            helper.assertTrue(data.trade(resident.getUUID()).payment().getCount() == HumanMarketCatalog.BOOK_PRICE,
                    "new physical shop shares ordinary book retail");
            var goods = (RandomizableContainerBlockEntity) level.getBlockEntity(locations.goods());
            var till = (RandomizableContainerBlockEntity) level.getBlockEntity(locations.till());
            goods.setItem(0, new ItemStack(Items.BOOK, 5));
            till.setItem(0, new ItemStack(RDItems.COPPER_COIN.asItem(), 7));
            helper.assertTrue(data.repriceTrade(resident.getUUID(), data.trade(resident.getUUID()),
                    new ItemStack(RDItems.COPPER_COIN.asItem(), 3)), "fixture restores an old built-in quote");
            var saved = SettlementPilotData.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow();
            data = SettlementPilotData.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
            level.getDataStorage().set(SettlementPilotData.TYPE, data);
            var player = helper.makeMockServerPlayerInLevel(); player.snapTo(Vec3.atBottomCenterOf(post.west()));
            helper.assertTrue(resident.settlementTradeSession().open(resident, player), "normal interaction migrates before opening");
            var migrated = data.trade(resident.getUUID());
            helper.assertTrue(migrated.payment().getCount() == HumanMarketCatalog.BOOK_PRICE
                    && goods.getItem(0).getCount() == 5 && till.getItem(0).getCount() == 7,
                    "upgrade changes only the old default quote");
            var menu = (VirtualMerchantScreenHandler) player.containerMenu;
            menu.getSlot(0).setByPlayer(new ItemStack(RDItems.COPPER_COIN.asItem(), 3));
            helper.assertTrue(menu.getSlot(2).getItem().isEmpty(), "the old three-copper payment no longer buys a book");
            menu.getSlot(0).setByPlayer(new ItemStack(RDItems.COPPER_COIN.asItem(), HumanMarketCatalog.BOOK_PRICE));
            click(player, menu);
            helper.assertTrue(menu.getCarried().is(Items.BOOK) && menu.getSlot(0).getItem().isEmpty()
                    && goods.getItem(0).getCount() == 4 && till.getItem(0).getCount() == 7 + HumanMarketCatalog.BOOK_PRICE,
                    "new price is really charged into the original till for exactly one book");
            player.getInventory().add(menu.getCarried().copy()); menu.setCarried(ItemStack.EMPTY);
            resident.settlementTradeSession().close();
            HumanVillageShop.migrateDefaultPrice(resident);
            helper.assertTrue(data.trade(resident.getUUID()) == migrated, "migration is idempotent");
            data.repriceTrade(resident.getUUID(), migrated, new ItemStack(RDItems.COPPER_COIN.asItem(), 9));
            var custom = data.trade(resident.getUUID());
            HumanVillageShop.migrateDefaultPrice(resident);
            helper.assertTrue(data.trade(resident.getUUID()) == custom && goods.getItem(0).getCount() == 4
                    && till.getItem(0).getCount() == 7 + HumanMarketCatalog.BOOK_PRICE,
                    "custom quote, stock and till remain unchanged");
            helper.succeed();
        } finally {
            resident.settlementTradeSession().close();
            level.getServer().clockManager().setTotalTicks(clock, time);
        }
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
