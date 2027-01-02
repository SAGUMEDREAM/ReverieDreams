package cc.thonly.reverie_dreams.world.gensokyo.ropeway;

import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.world.gensokyo.GensokyoWorlds;
import dev.architectury.event.EventResult;
import eu.pb4.sgui.api.gui.MerchantGui;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;

import java.util.Optional;
import java.util.UUID;

import static cc.thonly.reverie_dreams.world.gensokyo.ropeway.RopewayStations.STALL;

/** A single staffed counter, using the same payment and output slots as other local markets. */
final class RopewayMarket extends MerchantGui {
    private static final UUID KEEPER = UUID.fromString("a9a05871-32ec-4ede-b14b-b8585dc28667");
    private final ServerPlayer customer;

    private RopewayMarket(ServerPlayer player) {
        super(player, false);
        customer = player;
        setTitle(RopewayStations.text("stall"));
        ItemStack bun = new ItemStack(RDCuisineItems.MOCHI.asItem());
        bun.set(DataComponents.CUSTOM_NAME, RopewayStations.text("bun"));
        addTrade(new MerchantOffer(new ItemCost(RDItems.COPPER_COIN, 2), Optional.empty(), bun, 64, 0, 0));
        addTrade(new MerchantOffer(new ItemCost(RDItems.COPPER_COIN, 5), Optional.empty(), charm(), 64, 0, 0));
        // The workshop buys copper for maintenance. No free reward for reopening the window.
        addTrade(new MerchantOffer(new ItemCost(Items.COPPER_INGOT, 2), Optional.empty(),
                new ItemStack(RDItems.COPPER_COIN.asItem()), 64, 0, 0));
    }

    static void staff(MinecraftServer server) {
        if (server.getTickCount() % 80 != 0) return;
        var level = GensokyoWorlds.getLevel(server);
        if (level == null || !level.isPositionEntityTicking(STALL) || !level.areEntitiesLoaded(ChunkPos.pack(STALL))
                || level.getEntity(KEEPER) != null || !RopewayStations.installed(level, false)
                || !level.getBlockState(STALL).is(Blocks.WAXED_CUT_COPPER)) return;
        var vendor = EntityType.VILLAGER.create(level, EntitySpawnReason.STRUCTURE);
        if (vendor == null) return;
        vendor.setUUID(KEEPER);
        vendor.snapTo(STALL.getX() + .5, STALL.getY(), STALL.getZ() + 1.5, 180, 0);
        vendor.setYHeadRot(180);
        vendor.setYBodyRot(180);
        vendor.setCustomName(RopewayStations.text("stall"));
        vendor.setNoAi(true);
        vendor.setPersistenceRequired();
        if (level.noCollision(vendor)) level.addFreshEntity(vendor);
    }

    private static ItemStack charm() {
        ItemStack charm = new ItemStack(Items.PAPER);
        charm.set(DataComponents.CUSTOM_NAME, RopewayStations.text("charm"));
        charm.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return charm;
    }

    static void souvenir(ServerPlayer player) {
        ItemStack gift = charm();
        if (!player.getInventory().add(gift)) player.drop(gift, false);
    }

    static EventResult talk(Player player, Entity target, InteractionHand hand) {
        if (!KEEPER.equals(target.getUUID()) || hand != InteractionHand.MAIN_HAND) return EventResult.pass();
        if (player instanceof ServerPlayer visitor && target.isAlive()) open(visitor);
        return EventResult.interruptTrue();
    }

    static boolean open(ServerPlayer player) {
        return player.containerMenu == player.inventoryMenu && canShop(player) && new RopewayMarket(player).open();
    }

    private static boolean canShop(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.isPassenger() && !player.hasDisconnected()
                && STALL.closerToCenterThan(player.position(), 6) && RopewayStations.installed(player.level(), false)
                && player.level().getBlockState(STALL).is(Blocks.WAXED_CUT_COPPER);
    }

    @Override public boolean onTrade(MerchantOffer offer) {
        return canShop(customer) && super.onTrade(offer);
    }

    @Override public void onTick() {
        if (canShop(customer)) super.onTick();
        else close();
    }
}
