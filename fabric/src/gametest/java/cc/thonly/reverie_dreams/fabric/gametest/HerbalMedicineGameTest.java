package cc.thonly.reverie_dreams.fabric.gametest;

import cc.thonly.reverie_dreams.item.medicine.HerbalMedicineItem;
import cc.thonly.reverie_dreams.registry.content.item.RDMedicineItems;
import cc.thonly.reverie_dreams.registry.content.effect.RDMedicineEffects;
import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

import java.util.List;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class HerbalMedicineGameTest {
    @GameTest(maxTicks = 200)
    public void recoveryAndConsumption(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.getFoodData().setFoodLevel(0);
        player.setHealth(10);
        var stack = new ItemStack(RDMedicineItems.HERBAL_SALVE.asItem(), 2);
        var medicine = (HerbalMedicineItem) stack.getItem();
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        medicine.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        player.stopUsingItem();
        helper.assertTrue(stack.getCount() == 2, "cancel does not consume");
        medicine.finishUsingItem(stack, helper.getLevel(), player);
        helper.assertTrue(stack.getCount() == 1 && player.hasEffect(RDMedicineEffects.HERBAL_RECOVERY.builtInHolder()), "one consumed, recovery applied");
        medicine.finishUsingItem(stack, helper.getLevel(), player);
        helper.assertTrue(stack.getCount() == 1, "recovery cannot stack or waste another dose");
        // Tick only the effect, isolating recovery from starvation and natural regeneration.
        player.removeEffect(RDMedicineEffects.HERBAL_RECOVERY.builtInHolder());
        for (int duration = 160; duration > 0; duration--) {
            var effect = RDMedicineEffects.HERBAL_RECOVERY.value();
            if (effect.shouldApplyEffectTickThisTick(duration, 0)) effect.applyEffectTick(helper.getLevel(), player, 0);
        }
        helper.assertTrue(player.getHealth() == 14, "exactly four health restored without food");
        player.setHealth(player.getMaxHealth());
        medicine.finishUsingItem(stack, helper.getLevel(), player);
        helper.assertTrue(stack.getCount() == 1, "full health does not consume");
        player.setGameMode(GameType.CREATIVE);
        var antidote = new ItemStack(RDMedicineItems.ANTIDOTE_POWDER.asItem(), 2);
        antidote.getItem().finishUsingItem(antidote, helper.getLevel(), player);
        helper.assertTrue(antidote.getCount() == 2, "creative dose preserved");
        var ops = helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
        for (var effect : RDMedicineEffects.ALL) {
            var instance = new MobEffectInstance(effect.builtInHolder(), 100);
            var encoded = MobEffectInstance.CODEC.encodeStart(ops, instance).getOrThrow();
            var decoded = MobEffectInstance.CODEC.parse(ops, encoded).getOrThrow();
            helper.assertTrue(decoded.getDuration() == 100 && decoded.is(effect.builtInHolder()), "effect holder survives registry codec roundtrip");
        }
        helper.succeed();
    }

    @GameTest
    public void remediesAndProtection(GameTestHelper helper) {
        var mob = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(1, 2, 1));
        mob.addEffect(new MobEffectInstance(MobEffects.SPEED, 600));
        mob.addEffect(new MobEffectInstance(MobEffects.POISON, 100));
        var antidote = new ItemStack(RDMedicineItems.ANTIDOTE_POWDER.asItem());
        antidote.getItem().finishUsingItem(antidote, helper.getLevel(), mob);
        helper.assertTrue(!mob.hasEffect(MobEffects.POISON) && mob.hasEffect(MobEffects.SPEED), "antidote preserves positive effects");
        helper.assertTrue(!mob.addEffect(new MobEffectInstance(MobEffects.POISON, 100)), "new poison rejected by actual mixin");
        mob.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100));
        mob.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100));
        mob.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 100));
        mob.addEffect(new MobEffectInstance(MobEffects.WITHER, 100));
        var clarity = new ItemStack(RDMedicineItems.CLARITY_PILL.asItem());
        clarity.getItem().finishUsingItem(clarity, helper.getLevel(), mob);
        helper.assertTrue(!mob.hasEffect(MobEffects.BLINDNESS) && !mob.hasEffect(MobEffects.DARKNESS) && !mob.hasEffect(MobEffects.NAUSEA), "clarity clears precisely three effects");
        helper.assertTrue(mob.hasEffect(MobEffects.WITHER) && mob.hasEffect(MobEffects.SPEED), "unrelated effects preserved");
        mob.setTicksFrozen(120);
        var warming = new ItemStack(RDMedicineItems.WARMING_MEDICINE.asItem());
        warming.getItem().finishUsingItem(warming, helper.getLevel(), mob);
        helper.assertTrue(mob.getTicksFrozen() == 0 && !mob.canFreeze(), "frozen state cleared and actual freezing blocked");
        mob.setRemainingFireTicks(160);
        var cooling = new ItemStack(RDMedicineItems.COOLING_SALVE.asItem());
        cooling.getItem().finishUsingItem(cooling, helper.getLevel(), mob);
        helper.assertTrue(mob.getRemainingFireTicks() <= 0 && !mob.hasEffect(MobEffects.FIRE_RESISTANCE), "cooling extinguishes without fire resistance");
        mob.setRemainingFireTicks(160);
        mob.tick();
        helper.assertTrue(mob.getRemainingFireTicks() <= 40, "subsequent burning capped at two seconds");
        var diving = new ItemStack(RDMedicineItems.DIVING_PILL.asItem());
        diving.getItem().finishUsingItem(diving, helper.getLevel(), mob);
        helper.assertTrue(mob.hasEffect(RDMedicineEffects.BREATH_RESERVE.builtInHolder()) && !mob.hasEffect(MobEffects.WATER_BREATHING), "diving uses limited breath reserve");
        for (var item : RDMedicineItems.ALL) helper.assertTrue(item.asItem().getDefaultMaxStackSize() == 16, "medicine stack limit");
        for (var source : List.of(helper.getLevel().damageSources().onFire(), helper.getLevel().damageSources().lava())) {
            var exposed = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(2, 2, 1));
            var salve = new ItemStack(RDMedicineItems.COOLING_SALVE.asItem());
            salve.getItem().finishUsingItem(salve, helper.getLevel(), exposed);
            float health = exposed.getHealth();
            exposed.hurtServer(helper.getLevel(), source, 4.0F);
            helper.assertTrue(exposed.getHealth() < health, "cooling preserves actual fire and lava damage");
        }
        helper.succeed();
    }
    @GameTest(maxTicks = 160)
    public void heldUseAndUnderwaterAir(GameTestHelper helper) {
        var mob = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(1, 2, 1));
        mob.setNoGravity(true);
        var dose = new ItemStack(RDMedicineItems.DIVING_PILL.asItem(), 2);
        mob.setItemInHand(InteractionHand.MAIN_HAND, dose);
        mob.startUsingItem(InteractionHand.MAIN_HAND);
        helper.runAfterDelay(20, () -> helper.assertTrue(dose.getCount() == 2 && !mob.hasEffect(RDMedicineEffects.BREATH_RESERVE.builtInHolder()), "held use waits for duration"));
        helper.runAfterDelay(45, () -> {
            helper.assertTrue(dose.getCount() == 1 && mob.hasEffect(RDMedicineEffects.BREATH_RESERVE.builtInHolder()), "actual world use ticks complete and consume once");
            for (int x = 0; x < 3; x++) for (int y = 1; y < 5; y++) for (int z = 0; z < 3; z++)
                helper.setBlock(x, y, z, Blocks.WATER);
            mob.setPos(helper.absoluteVec(new Vec3(1.5, 2, 1.5)));
        });
        helper.runAfterDelay(50, () -> mob.setAirSupply(200));
        helper.runAfterDelay(90, () -> {
            helper.assertTrue(mob.getAirSupply() == 180, "forty actual underwater world ticks consume twenty air");
            mob.removeEffect(RDMedicineEffects.BREATH_RESERVE.builtInHolder());
        });
        helper.runAfterDelay(130, () -> {
            helper.assertTrue(mob.getAirSupply() == 140, "normal air consumption resumes after effect removal");
            helper.succeed();
        });
    }
}
