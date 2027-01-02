package cc.thonly.reverie_dreams.item.prop;

import cc.thonly.reverie_dreams.entity.villager.AbstractSeller;
import cc.thonly.reverie_dreams.entity.villager.FumoSeller;
import cc.thonly.reverie_dreams.entity.villager.TavernVillager;
import cc.thonly.reverie_dreams.item.IngredientStack;
import cc.thonly.reverie_dreams.networking.ServerNetworkingHandlers;
import cc.thonly.reverie_dreams.networking.payload.ScreenshotMapPacket;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public final class PreflightPhotoSellerGameTest {
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;

    private static ServerPlayer player(GameTestHelper test) {
        var player = test.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.snapTo(Vec3.atBottomCenterOf(test.absolutePos(new BlockPos(1, 1, 1))));
        return player;
    }

    @GameTest
    public void flashUsesLastDurability(GameTestHelper test) {
        var player = player(test);
        var phone = RDItems.HIMEKAIDOU_HATATES_PHONE.createStack();
        phone.setDamageValue(phone.getMaxDamage() - 2);
        player.setItemInHand(HAND, phone);
        check(phone.getItem().use(player.level(), player, HAND).consumesAction(), "first flash");
        check(phone.getDamageValue() == phone.getMaxDamage() - 1, "one use remaining");
        check(phone.getItem().use(player.level(), player, HAND) == InteractionResult.FAIL, "cooldown");
        player.getCooldowns().removeCooldown(player.getCooldowns().getCooldownGroup(phone));
        check(phone.getItem().use(player.level(), player, HAND).consumesAction(), "last flash");
        check(player.getMainHandItem().isEmpty(), "phone breaks");
        test.succeed();
    }

    @GameTest
    public void printOnceWithSameCamera(GameTestHelper test) {
        var player = player(test);
        var camera = RDItems.TENGU_CAMERA.createStack();
        player.setItemInHand(HAND, camera);
        check(TenguCameraItem.beginExposure(player, HAND) == null, "requires paper");
        var paper = RDItems.EMPTY_PHOTO.toStack(2);
        player.getInventory().setItem(5, paper);
        var pixels = new byte[128 * 128];
        pixels[0] = 12;
        var first = TenguCameraItem.beginExposure(player, HAND);
        check(first != null && TenguCameraItem.beginExposure(player, HAND) == null, "shutter cooldown");
        reply(player, UUID.randomUUID(), pixels);
        check(paper.getCount() == 2 && camera.getDamageValue() == 0, "foreign reply");
        reply(player, first, pixels);
        reply(player, first, pixels);
        check(paper.getCount() == 1 && camera.getDamageValue() == 1
                && player.getInventory().countItem(Items.FILLED_MAP) == 1, "print costs one sheet and one durability");
        var invalid = nextShot(player);
        reply(player, invalid, new byte[1]);
        reply(player, invalid, pixels);
        var swapped = nextShot(player);
        player.setItemInHand(HAND, camera.copy());
        reply(player, swapped, pixels);
        player.setItemInHand(HAND, camera);
        var missing = nextShot(player);
        player.getInventory().setItem(5, ItemStack.EMPTY);
        reply(player, missing, pixels);
        check(camera.getDamageValue() == 1 && paper.getCount() == 1
                && player.getInventory().countItem(Items.FILLED_MAP) == 1, "failed prints are free and produce nothing");
        player.setGameMode(GameType.CREATIVE);
        reply(player, nextShot(player), pixels);
        check(camera.getDamageValue() == 1 && player.getInventory().countItem(Items.FILLED_MAP) == 2, "creative print");
        test.succeed();
    }

    private static UUID nextShot(ServerPlayer player) {
        var cooldowns = player.getCooldowns();
        cooldowns.removeCooldown(cooldowns.getCooldownGroup(player.getMainHandItem()));
        UUID token = TenguCameraItem.beginExposure(player, HAND);
        check(token != null, "new exposure accepted");
        return token;
    }

    private static void reply(ServerPlayer player, UUID token, byte[] pixels) {
        ServerNetworkingHandlers.onReceiveScreenshotMapPacket(player, new ScreenshotMapPacket(token, pixels));
    }

    @GameTest
    public void villagerSurvivesBothConversions(GameTestHelper test) {
        var player = player(test);
        roundTrip(player, RDItems.FUMO_LICENSE.createStack(), FumoSeller.class);
        roundTrip(player, new ItemStack(Items.BARREL), TavernVillager.class);
        test.succeed();
    }

    private static void roundTrip(ServerPlayer player, ItemStack fee, Class<? extends AbstractSeller> type) {
        var world = player.level();
        var original = new Villager(EntityType.VILLAGER, world);
        original.snapTo(player.position().add(1, 0, 0));
        var name = Component.literal("Test trader");
        original.setCustomName(name);
        original.setCustomNameVisible(true);
        var profession = original.getVillagerData().withProfession(world.registryAccess(), VillagerProfession.FARMER).withLevel(2);
        original.setVillagerData(profession);
        original.setVillagerXp(32);
        var offers = new MerchantOffers();
        offers.add(new MerchantOffer(new ItemCost(Items.WHEAT, 12), new ItemStack(Items.EMERALD), 9, 8, .08F));
        offers.getFirst().increaseUses();
        original.setOffers(offers);
        original.getInventory().setItem(0, new ItemStack(Items.BREAD, 3));
        original.setAge(-1200);
        check(world.addFreshEntity(original), "original villager");
        player.setItemInHand(HAND, fee);
        player.interactOn(original, HAND, Vec3.ZERO);
        check(!original.isRemoved() && fee.getCount() == 1, "do not age up children");
        original.setAge(1200);
        original.setTradingPlayer(player);
        player.interactOn(original, HAND, Vec3.ZERO);
        check(!original.isRemoved() && fee.getCount() == 1, "do not interrupt trading");
        original.setTradingPlayer(null);
        player.interactOn(original, HAND, Vec3.ZERO);
        check(original.isRemoved() && fee.isEmpty(), "conversion paid exactly once");
        var seller = world.getEntitiesOfClass(type, player.getBoundingBox().inflate(3)).getFirst();
        check(name.equals(seller.getCustomName()) && seller.isCustomNameVisible(), "seller keeps name");
        var sold = IngredientStack.of(Items.APPLE);
        seller.trade(sold);
        int xp = seller.getExp();
        check(xp > 0 && xp < AbstractSeller.EXPS[0], "partial level");
        var problems = new ProblemReporter.Collector();
        var save = TagValueOutput.createWithContext(problems, world.registryAccess());
        seller.saveWithoutId(save);
        var restored = type.cast(seller.getType().create(world, EntitySpawnReason.LOAD));
        seller.discard();
        restored.load(TagValueInput.create(problems, world.registryAccess(), save.buildResult()));
        check(problems.isEmpty(), problems.getReport());
        check(world.addFreshEntity(restored), "seller reload");
        check(restored.getExp() == xp && restored.getSellInfo().getSellArchive(restored.getVillagerSeed(), sold) == 1,
                "experience and stock survive reload");
        player.setShiftKeyDown(true);
        var shovel = new ItemStack(Items.IRON_SHOVEL);
        player.setItemInHand(HAND, shovel);
        player.interactOn(restored, HAND, Vec3.ZERO);
        player.setShiftKeyDown(false);
        check(restored.isRemoved() && shovel.getDamageValue() == 1, "return villager once");
        var returned = (Villager) world.getEntity(original.getUUID());
        check(returned != null && returned.getAge() == 1200 && name.equals(returned.getCustomName())
                && returned.isCustomNameVisible() && returned.getVillagerData().equals(profession), "identity and age");
        check(returned.getVillagerXp() == 32 && returned.getInventory().countItem(Items.BREAD) == 3, "XP and inventory");
        check(returned.getOffers().size() == 1 && returned.getOffers().getFirst().getUses() == 1
                && returned.getOffers().getFirst().getCostA().getCount() == 12, "original trades");
        returned.discard();
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
