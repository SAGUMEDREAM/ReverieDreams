package cc.thonly.reverie_dreams.fabric.gametest;

import cc.thonly.reverie_dreams.block.props.WheelChairBlock;
import cc.thonly.reverie_dreams.entity.misc.MagicBroom;
import cc.thonly.reverie_dreams.entity.misc.Wheelchair;
import cc.thonly.reverie_dreams.item.IngredientStack;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.state.SixteenDirection;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class RideableVehicleGameTest {
    @GameTest
    public void broomWearAndFlight(GameTestHelper test) {
        var level = test.getLevel();
        var rider = new EffectConnection().join(level, "BroomPilot");
        try {
            rider.setGameMode(GameType.SURVIVAL);
            var broom = new MagicBroom(RDEntityTypes.MAGIC_BROOM.value(), level);
            broom.setItemStack(IngredientStack.empty());
            test.assertTrue(!broom.getName().getString().isBlank(), "empty stack name fallback");
            var stack = RDItems.MAGIC_BROOM.createStack();
            stack.set(DataComponents.CUSTOM_NAME, Component.literal("Test broom"));
            stack.setDamageValue(stack.getMaxDamage() - 2);
            broom.setItemStack(IngredientStack.of(stack));
            broom.setOwner(rider.getUUID());
            broom.setPos(Vec3.atCenterOf(test.absolutePos(new BlockPos(1, 4, 1))));
            test.assertTrue(rider.startRiding(broom), "mount broom");
            rider.setXRot(0);
            broom.travel(new Vec3(0, 0, 1));
            test.assertTrue(broom.getDeltaMovement().y == 0, "level flight");
            rider.setXRot(60);
            broom.travel(new Vec3(0, 0, -0.25));
            test.assertTrue(broom.getDeltaMovement().y == 0, "reverse stays level");
            broom.travel(new Vec3(0, 0, 1));
            test.assertTrue(broom.getDeltaMovement().y < 0, "dive");
            broom.travel(new Vec3(0, 1, 0));
            test.assertTrue(broom.getDeltaMovement().y > 0, "jump climbs");
            for (int i = 0; i < 53; i++) broom.tick();
            rider.stopRiding();
            test.assertTrue(!broom.isNoGravity(), "gravity restored");
            var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
            broom.saveWithoutId(out);
            var restored = new MagicBroom(RDEntityTypes.MAGIC_BROOM.value(), level);
            restored.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), out.buildResult()));
            test.assertTrue(restored.getIngredientStack().build().nextDamageWillBreak()
                    && restored.getName().getString().equals("Test broom") && rider.getUUID().equals(restored.getOwner()),
                    "saved wear, components and owner");
            test.assertTrue(rider.startRiding(restored, true, true), "remount");
            for (int i = 0; i < 26; i++) restored.tick();
            test.assertTrue(restored.isAlive(), "partial interval preserved");
            restored.tick();
            test.assertTrue(restored.isRemoved() && !rider.isPassenger(), "last use dismounts without an empty vehicle");
            var drops = level.getEntitiesOfClass(ItemEntity.class, restored.getBoundingBox().inflate(1),
                    item -> item.getItem().is(RDItems.MAGIC_BROOM.asItem()));
            test.assertTrue(drops.isEmpty() && restored.getIngredientStack().build().isEmpty(), "no item after break");
            test.succeed();
        } finally {
            level.getServer().getPlayerList().remove(rider);
        }
    }

    @GameTest
    public void chairServerInput(GameTestHelper test) {
        var level = test.getLevel();
        var rider = new EffectConnection().join(level, "ChairPilot");
        try {
            // Exercise the server-controlled path without installing a proxy on the native test server.
            var chair = new Wheelchair(RDEntityTypes.WHEEL_CHAIR.value(), level) {
                @Override public boolean isClientAuthoritative() { return false; }
            };
            var floor = test.absolutePos(new BlockPos(1, 1, 1));
            level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
            var start = Vec3.atBottomCenterOf(floor.above());
            chair.setPos(start);
            test.assertTrue(rider.startRiding(chair), "chair pilot");
            var pressed = new Input(false, false, false, false, true, false, false);
            rider.setLastClientInput(pressed);
            chair.setOnGround(true);
            chair.travelRidden(rider, Vec3.ZERO);
            test.assertTrue(chair.getDeltaMovement().y > 0 && !chair.isNoGravity(), "first jump");
            // Land on the same floor before simulating a held key.
            chair.setPos(start);
            chair.setDeltaMovement(Vec3.ZERO);
            chair.setOnGround(true);
            chair.travelRidden(rider, Vec3.ZERO);
            test.assertTrue(chair.getDeltaMovement().y < 0, "held jump does not retrigger, gravity applies");
            rider.setLastClientInput(Input.EMPTY);
            chair.travelRidden(rider, Vec3.ZERO);
            rider.setLastClientInput(pressed);
            chair.setOnGround(true);
            chair.travelRidden(rider, Vec3.ZERO);
            test.assertTrue(chair.getDeltaMovement().y > 0, "second press at " + chair.position()
                    + " velocity " + chair.getDeltaMovement() + " vertical collision " + chair.verticalCollision);
            rider.stopRiding();
            test.succeed();
        } finally {
            level.getServer().getPlayerList().remove(rider);
        }
    }

    @GameTest
    public void chairOwnershipAndRecovery(GameTestHelper test) {
        var level = test.getLevel();
        var owner = new EffectConnection().join(level, "ChairOwner");
        var other = new EffectConnection().join(level, "ChairGuest");
        try {
            var pos = test.absolutePos(new BlockPos(1, 2, 1));
            var box = new AABB(pos);
            var block = (WheelChairBlock) RDBlocks.WHEEL_CHAIR.asBlock();
            var state = block.defaultBlockState().setValue(WheelChairBlock.FACING_16, SixteenDirection.WEST);
            level.setBlockAndUpdate(pos, state);
            owner.setShiftKeyDown(true);
            block.useWithoutItem(state, level, pos, owner, null);
            var chair = level.getEntitiesOfClass(Wheelchair.class, box).getFirst();
            test.assertTrue(level.getBlockState(pos).isAir() && chair.getYRot() == 90, "converted with yaw");
            test.assertTrue(chair.mobInteract(other, InteractionHand.MAIN_HAND) == InteractionResult.FAIL
                    && !chair.hurtServer(level, other.damageSources().playerAttack(other), 100), "reject guest");
            chair.setNoGravity(true);
            chair.getAttribute(Attributes.SCALE).setBaseValue(0.25);
            var out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
            chair.saveWithoutId(out);
            var restored = new Wheelchair(RDEntityTypes.WHEEL_CHAIR.value(), level);
            restored.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), out.buildResult()));
            test.assertTrue(!restored.isNoGravity() && restored.getBbWidth() > 0.7
                    && owner.getUUID().equals(restored.getOwner()), "legacy chair migration");
            owner.setShiftKeyDown(false);
            test.assertTrue(chair.mobInteract(owner, InteractionHand.MAIN_HAND).consumesAction()
                    && owner.getVehicle() == chair, "owner mounted");
            owner.stopRiding();
            test.assertTrue(!chair.isNoGravity(), "chair dismount resets gravity");
            owner.setShiftKeyDown(true);
            var hit = owner.damageSources().playerAttack(owner);
            test.assertTrue(chair.hurtServer(level, hit, 1) && chair.isRemoved(), "owner recovery");
            chair.die(hit);
            test.assertTrue(level.getEntitiesOfClass(ItemEntity.class, box,
                    item -> item.getItem().is(RDBlocks.WHEEL_CHAIR.asItem())).size() == 1, "single recovery");
            test.succeed();
        } finally {
            level.getServer().getPlayerList().remove(other);
            level.getServer().getPlayerList().remove(owner);
        }
    }
}
