package cc.thonly.reverie_dreams.fabric.gametest;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.block.entity.RestaurantBlockEntity;
import cc.thonly.reverie_dreams.entity.SeatEntity;
import cc.thonly.reverie_dreams.entity.ai.YoukaiRelations;
import cc.thonly.reverie_dreams.entity.npc.CompanionRelations;
import cc.thonly.reverie_dreams.entity.npc.NPCCompanionEntity;
import cc.thonly.reverie_dreams.entity.npc.NPCLikeInteractionEvents;
import cc.thonly.reverie_dreams.entity.npc.NPCSimpleEntity;
import cc.thonly.reverie_dreams.registry.content.NPCRoleTypes;
import cc.thonly.reverie_dreams.registry.content.NPCStates;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.component.RDDataComponentTypes;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDBeverageItems;
import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.restaurant.RestaurantService;
import cc.thonly.reverie_dreams.restaurant.RestaurantTicket;
import cc.thonly.reverie_dreams.server.player.FactionReputationComponent.Faction;
import cc.thonly.reverie_dreams.world.settlement.TenguRelationsData;
import cc.thonly.reverie_dreams.world.settlement.TenguResidentData;
import cc.thonly.reverie_dreams.world.settlement.TenguResidents;
import cc.thonly.reverie_dreams.world.settlement.TenguSecurity;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

import java.util.Objects;

public final class AffectionGameTest {
    private static ServerPlayer player(GameTestHelper h) {
        var player = h.makeMockServerPlayerInLevel(); player.setGameMode(GameType.SURVIVAL); return player;
    }
    private static NPCSimpleEntity npc(GameTestHelper h, ServerPlayer player) {
        var npc = new NPCCompanionEntity(RDEntityTypes.NPC_SIMPLE_ENTITY.value(), h.getLevel());
        npc.setPos(h.absolutePos(new BlockPos(2, 2, 2)).getCenter());
        npc.setOwner(player); npc.setNPCState(NPCStates.NORMAL); npc.setRoleType(NPCRoleTypes.REIMU);
        h.getLevel().addFreshEntity(npc); return npc;
    }
    private static void feed(GameTestHelper h, ServerPlayer p, NPCSimpleEntity npc, ItemStack item) {
        p.setItemInHand(InteractionHand.MAIN_HAND, item);
        NPCLikeInteractionEvents.emit(h.getLevel(), p, InteractionHand.MAIN_HAND, npc);
    }
    private static int bottles(ServerPlayer p) {
        int n = 0;
        for (int slot = 0; slot < p.getInventory().getContainerSize(); slot++)
            if (p.getInventory().getItem(slot).is(Items.GLASS_BOTTLE)) n += p.getInventory().getItem(slot).getCount();
        return n;
    }

    @GameTest(maxTicks = 20)
    public void cakeCostsOneAndAllCompanionsShareTheRewardCap(GameTestHelper h) {
        var p = player(h); var first = npc(h, p); var second = npc(h, p);
        for (int i = 0; i < 4; i++) {
            feed(h, p, first, new ItemStack(Items.CAKE));
            h.assertTrue(p.getMainHandItem().isEmpty(), "a placed cake must cost one actual item");
        }
        h.assertTrue(first.getFavorabilityContainer().get(p.getUUID()) > 50, "actual gifts increased personal affection");
        feed(h, p, second, new ItemStack(Items.CAKE));
        h.assertTrue(p.getMainHandItem().isEmpty() && second.getFavorabilityContainer().get(p.getUUID()) == 50,
                "changing companions cannot reset the player reward quota");
        h.assertTrue(YoukaiRelations.reputation(p).getHuman() == 4, "real servings advance the mapped faction");
        var restored = (NPCSimpleEntity) first.toArchiveComponent().respawn(h.getLevel(), h.absolutePos(BlockPos.ZERO), h.getLevel().registryAccess());
        double before = restored.getFavorabilityContainer().get(p.getUUID());
        feed(h, p, restored, new ItemStack(Items.CAKE));
        h.assertTrue(restored.getFavorabilityContainer().get(p.getUUID()) == before, "archive restoration cannot reset quota");
        p.setGameMode(GameType.CREATIVE);
        var creative = player(h); creative.setGameMode(GameType.CREATIVE);
        var partner = npc(h, creative); feed(h, creative, partner, new ItemStack(Items.CAKE));
        h.assertTrue(creative.getMainHandItem().getCount() == 1 && partner.getFavorabilityContainer().get(creative.getUUID()) == 50,
                "creative items do not create survival relationship rewards");
        h.assertTrue(CompanionRelations.faction(NPCRoleTypes.CIRNO) == Faction.FAIRY
                && CompanionRelations.faction(NPCRoleTypes.YASAKA_KANAKO) == Faction.DEITY
                && CompanionRelations.faction(NPCRoleTypes.SUIKA) == Faction.ONI, "previously blocked factions have actual role sources");
        first.discard(); second.discard(); restored.discard(); partner.discard(); h.succeed();
    }

    @GameTest(maxTicks = 20)
    public void foodAndDrinksConsumeOneAndReturnExactlyOneContainer(GameTestHelper h) {
        var p = player(h); var npc = npc(h, p);
        npc.getFoodData().setNutrition(0); npc.getFoodData().setSaturation(0);
        feed(h, p, npc, new ItemStack(Items.APPLE, 3));
        h.assertTrue(p.getMainHandItem().getCount() == 2 && npc.getFoodData().getNutrition() > 0, "one food portion nourishes the NPC");
        feed(h, p, npc, new ItemStack(RDBeverageItems.GREEN_TEA.asItem(), 3));
        h.assertTrue(p.getMainHandItem().getCount() == 2 && bottles(p) == 1, "stacked beverage returns one bottle");
        feed(h, p, npc, new ItemStack(RDBeverageItems.GREEN_TEA.asItem()));
        h.assertTrue(p.getMainHandItem().is(Items.GLASS_BOTTLE) && bottles(p) == 2, "last beverage becomes one bottle");
        npc.discard(); h.succeed();
    }

    @GameTest(maxTicks = 20)
    public void acceptedFirstCourseDoesNotFallThroughToOrdinaryFeeding(GameTestHelper h) {
        var p = player(h);
        var bp = new BlockPos(1, 1, 1); var mp = new BlockPos(1, 1, 2);
        h.setBlock(bp, RDBlocks.MYSTIA_BELL.asBlock().defaultBlockState());
        h.setBlock(mp, RDBlocks.MENU_BOOK.asBlock().defaultBlockState());
        var bell = h.getBlockEntity(bp, RestaurantBlockEntity.class); var menu = h.getBlockEntity(mp, RestaurantBlockEntity.class);
        bell.claim(p); menu.claim(p);
        menu.menu().toggle(false, BuiltInRegistries.ITEM.getKey(RDCuisineItems.SEAFOOD_MISO_SOUP.asItem()));
        menu.menu().toggle(true, BuiltInRegistries.ITEM.getKey(RDBeverageItems.GREEN_TEA.asItem()));
        h.assertTrue(bell.bind(menu, p), "restaurant pair binds");
        for (boolean drinkFirst : new boolean[]{false, true}) {
            var npc = npc(h, p); var seat = new SeatEntity(h.getLevel());
            seat.setPos(npc.position()); h.getLevel().addFreshEntity(seat);
            h.assertTrue(npc.startRiding(seat, true, true), "guest seated");
            var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, h.getLevel().registryAccess());
            RestaurantTicket.of(new RestaurantService.Shop(bell, menu)).save(out);
            npc.getCustomerContainer().readAdditionalSaveData(TagValueInput.create(ProblemReporter.DISCARDING,
                    h.getLevel().registryAccess(), out.buildResult()));
            var item = drinkFirst ? RDBeverageItems.GREEN_TEA.asItem() : RDCuisineItems.SEAFOOD_MISO_SOUP.asItem();
            feed(h, p, npc, new ItemStack(item, 3));
            h.assertTrue(p.getMainHandItem().getCount() == 2, "first course takes exactly one item");
            h.assertTrue(npc.getFavorabilityContainer().get(p.getUUID()) == 50, "incomplete order must not also feed the companion");
            NPCLikeInteractionEvents.emit(h.getLevel(), p, InteractionHand.MAIN_HAND, npc);
            h.assertTrue(p.getMainHandItem().getCount() == 2, "duplicate course cannot fall through");
            feed(h, p, npc, new ItemStack(Items.APPLE, 3));
            h.assertTrue(p.getMainHandItem().getCount() == 3 && npc.getFavorabilityContainer().get(p.getUUID()) == 50,
                    "ordinary food outside the menu must not bypass the restaurant");
            feed(h, p, npc, RDItems.SOUL_CARD.createStack());
            h.assertTrue(npc.isRemoved() && p.getMainHandItem().has(RDDataComponentTypes.ROLE_FOLLOWER_ARCHIVE.value()),
                    "non-food interactions remain available while dining");
            seat.discard();
        }
        h.succeed();
    }

    @GameTest(maxTicks = 20)
    public void rejectedDamageDoesNotChargeAndLethalPenaltySurvivesArchive(GameTestHelper h) {
        var p = player(h); var npc = npc(h, p); var damage = h.getLevel().damageSources().playerAttack(p);
        npc.hurtServer(h.getLevel(), damage, 0);
        h.assertTrue(npc.getFavorabilityContainer().get(p.getUUID()) == 50, "zero damage cannot charge affection");
        npc.invulnerableTime = 0;
        h.assertTrue(npc.hurtServer(h.getLevel(), damage, 1), "first actual hit accepted");
        double after = npc.getFavorabilityContainer().get(p.getUUID());
        h.assertTrue(after < 50, "actual damage charged");
        npc.hurtServer(h.getLevel(), damage, 1);
        h.assertTrue(npc.getFavorabilityContainer().get(p.getUUID()) == after, "rejected repeated hit cannot charge again");
        npc.invulnerableTime = 0; npc.setHealth(1);
        h.assertTrue(npc.hurtServer(h.getLevel(), damage, 1000), "lethal damage accepted");
        h.assertTrue(npc.getFavorabilityContainer().get(p.getUUID()) < after, "lethal damage charged even inside cooldown");
        var archive = h.getLevel().getEntitiesOfClass(ItemEntity.class, npc.getBoundingBox().inflate(2)).stream()
                .map(ItemEntity::getItem).map(s -> s.get(RDDataComponentTypes.ROLE_FOLLOWER_ARCHIVE.value()))
                .filter(Objects::nonNull).findFirst().orElseThrow();
        var restored = (NPCSimpleEntity) archive.respawn(h.getLevel(), h.absolutePos(BlockPos.ZERO), h.getLevel().registryAccess());
        h.assertTrue(restored.getFavorabilityContainer().get(p.getUUID()) == npc.getFavorabilityContainer().get(p.getUUID()),
                "death archive contains the accepted lethal penalty");
        restored.discard(); h.succeed();
    }

    @GameTest(maxTicks = 20)
    public void distrustStillRefusesRetailButAllowsPeacefulRecoveryRequests(GameTestHelper h) {
        var p = player(h); var level = h.getLevel();
        var tengu = h.spawn(RDEntityTypes.CROW_TENGU.value(), new BlockPos(2, 1, 2));
        var home = tengu.blockPosition(); var id = ReverieDreams.id("affection_test_reporter");
        h.assertTrue(TenguResidents.bind(tengu, new TenguResidentData.Slot(id, id, TenguResidentData.Role.REPORTER, true, home, home, home)), "reporter binds");
        var relations = level.getDataStorage().computeIfAbsent(TenguRelationsData.TYPE);
        relations.hurt(p.getUUID(), level.getGameTime(), true);
        h.assertTrue(TenguSecurity.refuses(tengu, p) && TenguSecurity.canTalk(tengu, p), "distrust permits repair while retaining retail refusal");
        relations.report(p.getUUID(), home, level.getGameTime());
        h.assertTrue(!TenguSecurity.canTalk(tengu, p), "active alarm still blocks all dialogue");
        relations.clear(p.getUUID());
        h.assertTrue(TenguSecurity.canTalk(tengu, p), "alarm resolution reopens help dialogue");
        tengu.discard(); h.succeed();
    }
}
