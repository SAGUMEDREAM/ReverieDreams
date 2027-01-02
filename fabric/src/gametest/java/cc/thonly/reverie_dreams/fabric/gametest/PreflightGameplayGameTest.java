package cc.thonly.reverie_dreams.fabric.gametest;

import cc.thonly.reverie_dreams.api.player.PlayerComponentManager;
import cc.thonly.reverie_dreams.block.entity.CustomChestBlockEntity;
import cc.thonly.reverie_dreams.block.props.CashBoxBlock;
import cc.thonly.reverie_dreams.entity.misc.GapPortalEntity;
import cc.thonly.reverie_dreams.entity.npc.NPCCompanionEntity;
import cc.thonly.reverie_dreams.entity.npc.NPCLikeInteractionEvents;
import cc.thonly.reverie_dreams.registry.content.NPCRoleTypes;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.component.RDDataComponentTypes;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.server.player.FaithComponent;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class PreflightGameplayGameTest {
    private static ServerPlayer player(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.getAbilities().instabuild = false;
        player.noPhysics = false;
        return player;
    }

    private static InteractionResult useCard(ServerPlayer player, ItemStack card, BlockPos pos) {
        player.setItemInHand(InteractionHand.MAIN_HAND, card);
        var hit = new BlockHitResult(Vec3.atBottomCenterOf(pos), Direction.UP, pos.below(), false);
        return card.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
    }

    @GameTest
    public void companionCardsAndEquipment(GameTestHelper h) {
        var level = h.getLevel();
        var owner = player(h);
        var visitor = player(h);
        var pos = h.absolutePos(new BlockPos(2, 2, 2));
        var npc = new NPCCompanionEntity(RDEntityTypes.NPC_SIMPLE_ENTITY.value(), level);
        npc.setPos(Vec3.atBottomCenterOf(pos));
        npc.setOwner(owner);
        npc.setRoleType(NPCRoleTypes.REIMU);
        npc.setHealth(3.5f);
        var sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamageValue(11);
        npc.getInventory().setMainHand(sword.copy());
        h.assertTrue(level.addFreshEntity(npc), "spawn companion");
        try {
            var gourd = RDItems.IBUKIHO.createStack();
            owner.setItemInHand(InteractionHand.MAIN_HAND, gourd);
            NPCLikeInteractionEvents.emit(level, owner, InteractionHand.MAIN_HAND, npc);
            h.assertTrue(ItemStack.matches(npc.getMainHandItem(), sword)
                    && ItemStack.matches(owner.getMainHandItem(), RDItems.IBUKIHO.createStack()),
                    "feeding a reusable weapon preserves both held items and durability");

            var soul = RDItems.SOUL_CARD.createStack();
            owner.setItemInHand(InteractionHand.MAIN_HAND, soul);
            NPCLikeInteractionEvents.emit(level, owner, InteractionHand.MAIN_HAND, npc);
            var data = RDDataComponentTypes.ROLE_FOLLOWER_ARCHIVE.value();
            h.assertTrue(npc.isRemoved() && soul.has(data), "capture living companion");
            owner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            h.assertTrue(useCard(visitor, soul, pos) == InteractionResult.FAIL && soul.has(data),
                    "another player cannot release or take ownership");
            visitor.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            level.setBlock(pos, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
            h.assertTrue(useCard(owner, soul, pos) == InteractionResult.FAIL && soul.has(data),
                    "failed placement must retain a filled soul card");
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            h.assertTrue(useCard(owner, soul, pos) == InteractionResult.SUCCESS_SERVER && !soul.has(data)
                    && soul.getCount() == 1, "successful release leaves one reusable empty card");
            var nearby = level.getEntitiesOfClass(NPCCompanionEntity.class, new AABB(pos), entity -> entity.isOwnedBy(owner));
            h.assertTrue(nearby.size() == 1, "exactly one companion released");
            var released = nearby.getFirst();
            h.assertTrue(released.getHealth() == 3.5f && ItemStack.matches(released.getMainHandItem(), sword),
                    "release preserves wounds and held equipment");

            released.setHealth(0);
            var archive = released.toArchive();
            released.discard();
            h.assertTrue(useCard(owner, archive, pos) == InteractionResult.PASS && !archive.isEmpty(),
                    "unrepaired death archive cannot revive the companion");
            archive.set(RDDataComponentTypes.ROLE_CAN_RESPAWN.value(), true);
            level.setBlock(pos, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
            h.assertTrue(useCard(owner, archive, pos) == InteractionResult.FAIL && archive.getCount() == 1,
                    "failed placement must retain the repaired archive");
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            h.assertTrue(useCard(owner, archive, pos) == InteractionResult.SUCCESS_SERVER && archive.isEmpty(),
                    "successful revival consumes the repaired archive");
            var revived = level.getEntitiesOfClass(NPCCompanionEntity.class, new AABB(pos), entity -> entity.isOwnedBy(owner));
            h.assertTrue(revived.size() == 1 && revived.getFirst().getHealth() == revived.getFirst().getMaxHealth(),
                    "only revival restores full health");
            revived.getFirst().discard();
            h.succeed();
        } finally {
            level.getServer().getPlayerList().remove(visitor);
            level.getServer().getPlayerList().remove(owner);
        }
    }

    @GameTest
    public void prayerSettlement(GameTestHelper h) {
        var level = h.getLevel();
        var player = player(h);
        try {
            var cash = (CashBoxBlock) RDBlocks.CASH_BOX_BLOCK.asBlock();
            var pos = h.absolutePos(new BlockPos(1, 1, 1));
            level.setBlock(pos, cash.defaultBlockState(), Block.UPDATE_ALL);
            var hit = new BlockHitResult(pos.getCenter(), Direction.UP, pos, false);
            var faith = PlayerComponentManager.serverAccess().getOrCreatePlayerComponent(player, FaithComponent.class).get();
            long day = level.getGameTime() / 24000;
            for (var coin : new ItemStack[]{RDItems.COPPER_COIN.createStack(), RDItems.SILVER_COIN.createStack(),
                    RDItems.GOLD_COIN.createStack()}) {
                for (int start = 198; start <= 200; start++) {
                    faith.setFaithValue(start);
                    faith.setDateOfLastPrayer(day - 1);
                    var coins = coin.copyWithCount(6);
                    player.setItemInHand(InteractionHand.MAIN_HAND, coins);
                    cash.useWithoutItem(level.getBlockState(pos), level, pos, player, hit);
                    if (start == 200) {
                        h.assertTrue(coins.getCount() == 6 && faith.getDateOfLastPrayer() == day - 1
                                && faith.getFaithValue() == 200, "full faith costs no coins or daily use");
                    } else {
                        h.assertTrue(coins.getCount() >= 3 && coins.getCount() <= 5 && faith.getDateOfLastPrayer() == day
                                && faith.getFaithValue() > start && faith.getFaithValue() <= 200,
                                "near-cap offering credits faith and charges once: " + coin + " at " + start);
                        int remaining = coins.getCount();
                        faith.setFaithValue(100);
                        cash.useWithoutItem(level.getBlockState(pos), level, pos, player, hit);
                        h.assertTrue(coins.getCount() == remaining && faith.getFaithValue() == 100,
                                "same-day retry cannot take coins or grant faith");
                    }
                }
            }
            h.succeed();
        } finally {
            level.getServer().getPlayerList().remove(player);
        }
    }

    @GameTest
    public void chestDropsOnce(GameTestHelper h) {
        var level = h.getLevel();
        var player = player(h);
        try {
            var relative = new BlockPos(2, 1, 2);
            var pos = h.absolutePos(relative);
            player.setPos(Vec3.atBottomCenterOf(pos.east()));
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
            for (var block : new Block[]{RDBlocks.CASH_BOX_BLOCK.asBlock(),
                    RDBlocks.SILVER_CHEST_BLOCK.chestBlock().asBlock(), RDBlocks.WOODEN_BOX.chestBlock().asBlock()}) {
                h.setBlock(relative, block.defaultBlockState());
                var chest = h.getBlockEntity(relative, CustomChestBlockEntity.class);
                h.assertTrue(chest.getContainerSize() == 27 && chest.getInventory().getContainerSize() == 27,
                        "container and backing inventory cover all slots for " + block);
                chest.setItem(0, new ItemStack(RDItems.COPPER_COIN.asItem(), 37));
                chest.setItem(26, new ItemStack(RDItems.GOLD_COIN.asItem(), 4));
                h.assertTrue(player.gameMode.destroyBlock(pos) && level.getBlockState(pos).isAir(),
                        "survival player breaks " + block);
                var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(0.5));
                h.assertTrue(chest.isEmpty() && drops.stream().noneMatch(drop -> drop.getItem().isEmpty()),
                        "removed inventory is empty and every drop is nonempty for " + block);
                int copper = drops.stream().map(ItemEntity::getItem).filter(stack -> stack.is(RDItems.COPPER_COIN.asItem()))
                        .mapToInt(ItemStack::getCount).sum();
                int gold = drops.stream().map(ItemEntity::getItem).filter(stack -> stack.is(RDItems.GOLD_COIN.asItem()))
                        .mapToInt(ItemStack::getCount).sum();
                h.assertTrue(copper == 37 && gold == 4, "exactly one payout for " + block + ", got " + copper + " copper and " + gold + " gold");
                drops.forEach(ItemEntity::discard);
            }
            h.succeed();
        } finally {
            level.getServer().getPlayerList().remove(player);
        }
    }

    @GameTest
    public void gapLanding(GameTestHelper h) {
        var level = h.getLevel();
        var traveler = player(h);
        var start = h.absolutePos(new BlockPos(2, 1, 2));
        var target = start.above(24);
        var floorBefore = level.getBlockState(target.below());
        var headBefore = level.getBlockState(target.above());
        var portal = new GapPortalEntity(level, level.dimension(), target, "test");
        try {
            traveler.setPos(Vec3.atBottomCenterOf(start));
            traveler.setPortalCooldown(0);
            portal.setPos(traveler.position());
            for (int i = 0; i < 12; i++) portal.tick();
            h.assertTrue(traveler.blockPosition().equals(start), "empty space cannot be a destination");
            level.setBlock(target.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(target.above(), Blocks.LAVA.defaultBlockState(), Block.UPDATE_ALL);
            portal.tick();
            h.assertTrue(traveler.blockPosition().equals(start), "reject liquid at head height");
            level.setBlock(target.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            portal.tick();
            h.assertTrue(traveler.blockPosition().equals(target), "land on the sole supported block, not in mid-air");
            h.succeed();
        } finally {
            level.setBlock(target.above(), headBefore, Block.UPDATE_ALL);
            level.setBlock(target.below(), floorBefore, Block.UPDATE_ALL);
            level.getServer().getPlayerList().remove(traveler);
        }
    }
}
