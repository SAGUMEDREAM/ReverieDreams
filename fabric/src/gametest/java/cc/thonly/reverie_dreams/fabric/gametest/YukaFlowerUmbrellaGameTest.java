package cc.thonly.reverie_dreams.fabric.gametest;

import cc.thonly.reverie_dreams.data.danmaku.stg.motion.DanmakuMotion;
import cc.thonly.reverie_dreams.entity.misc.DanmakuEntity;
import cc.thonly.reverie_dreams.event.CommonEventHandlers;
import cc.thonly.reverie_dreams.registry.content.ItemColor;
import cc.thonly.reverie_dreams.registry.content.component.RDDataComponentTypes;
import cc.thonly.reverie_dreams.registry.content.danmaku.DanmakuTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public final class YukaFlowerUmbrellaGameTest {
    @GameTest
    public void guardAndBloom(GameTestHelper test) {
        var level = test.getLevel();
        var player = test.makeMockServerPlayerInLevel();
        player.setNoGravity(true);
        player.snapTo(test.absoluteVec(new Vec3(1.5, 12, 1.5)), 0, 0);
        test.setTime(6000);
        var stack = RDItems.YUKA_FLOWER_UMBRELLA.createStack();
        var charge = RDDataComponentTypes.FLOWER_CHARGE.value();
        test.assertTrue(stack.has(DataComponents.PIERCING_WEAPON), "retains melee thrust");
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.setShiftKeyDown(true);
        test.assertTrue(stack.use(level, player, InteractionHand.MAIN_HAND) == InteractionResult.FAIL
                && !player.getCooldowns().isOnCooldown(stack), "no charge, no spell or cooldown");
        player.setShiftKeyDown(false);
        stack.use(level, player, InteractionHand.MAIN_HAND);
        var front = incoming(player, 2, -0.35);
        var rear = incoming(player, -2, 0.35);
        var departing = incoming(player, 2, 0.35);
        var own = incoming(player, 2, -0.35);
        own.setOwner(player);
        CommonEventHandlers.onUseYukaFlowerUmbrella(player);
        test.assertTrue(front.isRemoved() && rear.isAlive() && departing.isAlive() && own.isAlive(),
                "only incoming frontal enemy shots qualify");
        test.assertTrue(stack.getOrDefault(charge, 0) == 1, "one charge");
        List.of(rear, departing, own).forEach(Entity::discard);
        var reflected = owned(player);
        test.assertTrue(reflected.size() == 1 && reflected.getFirst().getDanmakuProperties().damage() == 5
                && reflected.getFirst().getDanmakuMotion().velocity().z() > 0, "perfect return with 25% bonus");
        reflected.getFirst().discard();
        var arrow = new Arrow(level, player.getX(), player.getEyeY(), player.getZ() + 2,
                new ItemStack(Items.ARROW), null);
        arrow.setDeltaMovement(0, 0, -0.5);
        level.addFreshEntity(arrow);
        incoming(player, 2, -0.35);
        CommonEventHandlers.onUseYukaFlowerUmbrella(player);
        test.assertTrue(arrow.getOwner() == player && arrow.getDeltaMovement().z() > 0
                && stack.getOrDefault(charge, 0) == 3, "arrow reflected and charge reaches three");
        arrow.discard();
        owned(player).forEach(Entity::discard);
        incoming(player, 2, -0.35);
        CommonEventHandlers.onUseYukaFlowerUmbrella(player);
        test.assertTrue(owned(player).getFirst().getDanmakuProperties().damage() == 7, "empowered reflection");
        owned(player).forEach(Entity::discard);

        // The mock player's embedded connection does not advance vanilla use time.
        for (int i = 0; i < 6; i++) player.doTick();
        test.runAfterDelay(1, () -> {
            test.assertTrue(player.isUsingItem() && player.getTicksUsingItem() > 5,
                    "guard remains active, elapsed " + player.getTicksUsingItem());
            for (int i = 0; i < 4; i++) incoming(player, 2, -0.35);
            CommonEventHandlers.onUseYukaFlowerUmbrella(player);
            test.assertTrue(owned(player).isEmpty() && stack.getOrDefault(charge, 0) == 6,
                    "late guard absorbs and caps at six");
            player.stopUsingItem();
            test.assertTrue(player.getCooldowns().isOnCooldown(stack), "guard cooldown");
            player.getCooldowns().removeCooldown(player.getCooldowns().getCooldownGroup(stack));
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player.setItemInHand(InteractionHand.OFF_HAND, stack);
            player.setShiftKeyDown(true);
            stack.use(level, player, InteractionHand.OFF_HAND);
            test.assertTrue(!stack.has(charge) && player.getCooldowns().isOnCooldown(stack)
                    && owned(player).size() == 24, "offhand cast consumes all six and starts first ring");
            player.stopUsingItem();
            player.setShiftKeyDown(false);
            var first = owned(player).getFirst();
            var velocity = first.getDeltaMovement();
            test.runAfterDelay(8, () -> {
                test.assertTrue(owned(player).size() == 48 && first.getDeltaMovement().dot(velocity.normalize())
                        < velocity.length() - 0.001, "second ring and curved trajectories");
            });
            test.runAfterDelay(15, () -> {
                test.assertTrue(owned(player).size() == 72, "third ring after release");
                owned(player).forEach(Entity::discard);
                checkSunlight(test, player, stack);
            });
        });
    }

    private static void checkSunlight(GameTestHelper test, ServerPlayer player, ItemStack stack) {
        var level = test.getLevel();
        var sky = player.blockPosition().above();
        var roof = sky.above(2);
        var original = level.getBlockState(roof);
        stack.setDamageValue(5);
        // canSeeSky reads the skylight layer, which updates after the block change.
        level.setBlockAndUpdate(roof, Blocks.STONE.defaultBlockState());
        test.startSequence()
                .thenWaitUntil(() -> test.assertTrue(!level.canSeeSky(sky), "roof casts shade"))
                .thenExecute(() -> {
                    try {
                        repairTick(player, stack);
                        test.assertTrue(stack.getDamageValue() == 5, "no repair under roof");
                    } finally {
                        level.setBlockAndUpdate(roof, original);
                    }
                })
                .thenWaitUntil(() -> test.assertTrue(level.canSeeSky(sky), "sunlight reaches player"))
                .thenExecute(() -> {
                    repairTick(player, stack);
                    test.assertTrue(stack.getDamageValue() == 4, "sunlight repairs one durability");
                }).thenSucceed();
    }

    private static void repairTick(ServerPlayer player, ItemStack stack) {
        int ticks = player.tickCount;
        try {
            player.tickCount = 200;
            stack.getItem().inventoryTick(stack, player.level(), player, EquipmentSlot.OFFHAND);
        } finally {
            player.tickCount = ticks;
        }
    }

    private static DanmakuEntity incoming(ServerPlayer player, double z, double speed) {
        var point = player.getEyePosition().add(0, 0, z);
        var bullet = new DanmakuEntity(point.x, point.y, point.z, player.level(),
                DanmakuTypes.withColor(DanmakuTypes.RICE, ItemColor.YELLOW).create());
        bullet.setDanmakuProperties(bullet.getDanmakuProperties().withDamage(4));
        bullet.setDeltaMovement(0, 0, speed);
        bullet.setDanmakuMotion(DanmakuMotion.straight(bullet.getDeltaMovement()));
        player.level().addFreshEntity(bullet);
        return bullet;
    }

    private static List<DanmakuEntity> owned(ServerPlayer player) {
        return player.level().getEntitiesOfClass(DanmakuEntity.class, player.getBoundingBox().inflate(25),
                shot -> shot.isAlive() && shot.getOwner() == player);
    }
}
