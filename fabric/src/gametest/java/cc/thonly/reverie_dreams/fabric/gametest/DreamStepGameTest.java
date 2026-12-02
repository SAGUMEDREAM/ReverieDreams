package cc.thonly.reverie_dreams.fabric.gametest;

import cc.thonly.reverie_dreams.item.prop.DreamStepItem;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.world.dream.DreamStepState;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

public final class DreamStepGameTest {
    @GameTest(maxTicks = 200)
    public void singleImpulsePersistsAndRecoversOnlyOnLand(GameTestHelper h) {
        var level = h.getLevel();
        var player = h.makeMockServerPlayerInLevel();
        var other = h.makeMockServerPlayerInLevel();
        var loaded = h.makeMockServerPlayerInLevel();
        var copied = h.makeMockServerPlayerInLevel();
        BlockPos air = h.absolutePos(new BlockPos(3, 10, 3));
        player.setGameMode(GameType.SURVIVAL);
        player.noPhysics = false;
        player.setPos(air.getX() + 0.5, air.getY(), air.getZ() + 0.5);
        player.setOnGround(false);
        player.setDeltaMovement(0, -0.8, 0);
        player.fallDistance = 19;
        ItemStack first = RDItems.DREAM_STEP.toStack();
        player.setItemInHand(InteractionHand.MAIN_HAND, first);
        h.assertTrue(use(player, InteractionHand.MAIN_HAND) == InteractionResult.SUCCESS_SERVER, "airborne impulse succeeds outside dream");
        h.assertTrue(player.getDeltaMovement().y == 0.42 && player.getDeltaMovement().horizontalDistance() <= 0.7,
                "bounded forward/upward motion replaces descent");
        h.assertTrue(player.fallDistance == 19 && first.getDamageValue() == 1, "impulse keeps real fall distance and consumes one durability");
        h.assertTrue(state(player).reverie_dreams$hasUsedDreamStep() && !state(other).reverie_dreams$hasUsedDreamStep(), "usage belongs to the player");
        h.assertTrue(use(player, InteractionHand.MAIN_HAND) == InteractionResult.FAIL, "cooldown rejects repeated use");
        clearCooldown(player, first);
        player.setItemInHand(InteractionHand.OFF_HAND, RDItems.DREAM_STEP.toStack());
        h.assertTrue(use(player, InteractionHand.OFF_HAND) == InteractionResult.FAIL, "switching hands cannot refresh airborne usage");
        player.setItemInHand(InteractionHand.MAIN_HAND, RDItems.DREAM_STEP.toStack());
        h.assertTrue(use(player, InteractionHand.MAIN_HAND) == InteractionResult.FAIL, "switching stacks cannot refresh airborne usage");

        var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        player.saveWithoutId(output);
        loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), output.buildResult()));
        loaded.setOnGround(false);
        h.assertTrue(state(loaded).reverie_dreams$hasUsedDreamStep(), "actual player save/load keeps the spent airborne use");
        loaded.setItemInHand(InteractionHand.MAIN_HAND, RDItems.DREAM_STEP.toStack());
        h.assertTrue(use(loaded, InteractionHand.MAIN_HAND) == InteractionResult.FAIL, "rejoin cannot renew airborne impulse");
        copied.restoreFrom(player, true);
        h.assertTrue(state(copied).reverie_dreams$hasUsedDreamStep(), "player replacement copies airborne usage");

        player.setOnGround(true);
        DreamStepItem.recoverOnLanding(player);
        h.assertTrue(state(player).reverie_dreams$hasUsedDreamStep(), "an onGround flag over empty air cannot restore the use");
        level.setBlock(air.below(), Blocks.STONE.defaultBlockState(), 3);
        DreamStepItem.recoverOnLanding(player);
        h.assertTrue(!state(player).reverie_dreams$hasUsedDreamStep(), "a supported ordinary landing restores one use");
        h.assertTrue(use(player, InteractionHand.MAIN_HAND) == InteractionResult.FAIL, "standing on ground cannot start the impulse");
        player.setOnGround(false);
        player.getAbilities().flying = true;
        h.assertTrue(use(player, InteractionHand.MAIN_HAND) == InteractionResult.FAIL, "flight cannot stack an impulse");
        player.getAbilities().flying = false;
        player.startFallFlying();
        h.assertTrue(use(player, InteractionHand.MAIN_HAND) == InteractionResult.FAIL, "elytra glide cannot stack an impulse");
        player.stopFallFlying();
        player.noPhysics = true;
        h.assertTrue(use(player, InteractionHand.MAIN_HAND) == InteractionResult.FAIL, "non-physical movement cannot use the impulse");
        player.noPhysics = false;
        player.setDeltaMovement(new Vec3(5, 5, 5));
        h.assertTrue(use(player, InteractionHand.MAIN_HAND) == InteractionResult.SUCCESS_SERVER
                && player.getDeltaMovement().y <= 0.6 && player.getDeltaMovement().horizontalDistance() <= 0.700001,
                "existing fast motion still respects the impulse caps");
        h.succeed();
    }

    private static DreamStepState state(ServerPlayer player) {
        return (DreamStepState) player;
    }

    private static InteractionResult use(ServerPlayer player, InteractionHand hand) {
        return player.getItemInHand(hand).getItem().use(player.level(), player, hand);
    }

    private static void clearCooldown(ServerPlayer player, ItemStack stack) {
        player.getCooldowns().removeCooldown(player.getCooldowns().getCooldownGroup(stack));
    }
}
