package cc.thonly.reverie_dreams.fabric.gametest;

import cc.thonly.reverie_dreams.block.entity.PlacedOfudaBlockEntity;
import cc.thonly.reverie_dreams.block.props.PlacedOfudaBlock;
import cc.thonly.reverie_dreams.item.prop.GuidanceOfudaItem;
import cc.thonly.reverie_dreams.item.prop.OfudaEffects;
import cc.thonly.reverie_dreams.registry.content.effect.RDStatusEffects;
import cc.thonly.reverie_dreams.registry.content.item.RDOfudaItems;
import cc.thonly.reverie_dreams.registry.delegate.BlockDelegate;
import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import java.util.List;

public final class OfudaGameTest {
    private ServerPlayer player(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(new Vec3(1, 2, 1)));
        return player;
    }
    private PlacedOfudaBlockEntity paper(GameTestHelper helper, BlockPos relative,
            BlockDelegate type, ServerPlayer owner) {
        helper.setBlock(relative.below(), Blocks.STONE);
        helper.setBlock(relative, type.defaultBlockState());
        var entity = (PlacedOfudaBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(relative));
        entity.initialize(owner.getUUID(), owner.getUUID());
        return entity;
    }
    private static void use(ServerPlayer player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        stack.getItem().use(player.level(), player, InteractionHand.MAIN_HAND);
    }

    @GameTest
    public void purificationConsumptionAndFriendlyUse(GameTestHelper helper) {
        var player = player(helper);
        var stack = RDOfudaItems.PURIFYING_OFUDA.toStack(3);
        use(player, stack);
        helper.assertTrue(stack.getCount() == 3, "clean player does not waste a paper");
        player.addEffect(new MobEffectInstance(MobEffects.POISON, 500));
        player.addEffect(new MobEffectInstance(MobEffects.SPEED, 500));
        player.addEffect(new MobEffectInstance(MobEffects.BAD_OMEN, 500));
        use(player, stack);
        helper.assertTrue(stack.getCount() == 2 && !player.hasEffect(MobEffects.POISON), "purifies and consumes exactly one");
        helper.assertTrue(player.hasEffect(MobEffects.SPEED) && player.hasEffect(MobEffects.BAD_OMEN), "positive and unlisted effects survive");
        player.addEffect(new MobEffectInstance(MobEffects.POISON, 500));
        use(player, stack);
        helper.assertTrue(stack.getCount() == 2 && player.hasEffect(MobEffects.POISON), "cooldown prevents repeat use");
        var owner = player(helper);
        var pet = helper.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(1, 2, 1));
        pet.tame(owner);
        pet.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100));
        var petPaper = RDOfudaItems.PURIFYING_OFUDA.toStack(2);
        petPaper.getItem().interactLivingEntity(petPaper, owner, pet, InteractionHand.MAIN_HAND);
        helper.assertTrue(petPaper.getCount() == 1 && !pet.hasEffect(MobEffects.WEAKNESS), "owned companion can be purified");
        owner.setGameMode(GameType.CREATIVE);
        owner.addEffect(new MobEffectInstance(MobEffects.WITHER, 100));
        var creative = RDOfudaItems.PURIFYING_OFUDA.toStack(2);
        var creativeOwner = player(helper);
        creativeOwner.setGameMode(GameType.CREATIVE);
        creativeOwner.addEffect(new MobEffectInstance(MobEffects.WITHER, 100));
        use(creativeOwner, creative);
        helper.assertTrue(creative.getCount() == 2 && !creativeOwner.hasEffect(MobEffects.WITHER), "creative preserves papers");
        helper.succeed();
    }

    @GameTest
    public void sealBreaksOnDamageAndProtectsFriends(GameTestHelper helper) {
        var owner = player(helper);
        var zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 2, 1));
        zombie.setNoGravity(true);
        float health = zombie.getHealth();
        helper.assertTrue(OfudaEffects.seal(helper.getLevel(), zombie, owner), "ordinary enemy sealed");
        helper.assertTrue(zombie.getHealth() == health, "seal inflicts no damage");
        Vec3 before = zombie.position();
        zombie.setDeltaMovement(1, 0, 0);
        zombie.travel(new Vec3(1, 0, 0));
        helper.assertTrue(zombie.position().equals(before) && zombie.getDeltaMovement().equals(Vec3.ZERO), "actual travel mixin immobilizes");
        helper.assertTrue(!zombie.randomTeleport(before.x + 1, before.y, before.z, false), "random teleport is blocked");
        zombie.hurtServer(helper.getLevel(), helper.getLevel().damageSources().magic(), 1);
        helper.assertTrue(!zombie.hasEffect(RDStatusEffects.SEALED.builtInHolder()), "actual successful damage breaks seal");
        helper.assertTrue(!OfudaEffects.seal(helper.getLevel(), zombie, owner), "resistance prevents immediate reseal");
        helper.assertTrue(!OfudaEffects.seal(helper.getLevel(), owner, owner), "players protected");
        var pet = helper.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(2, 2, 1)); pet.tame(owner);
        helper.assertTrue(!OfudaEffects.seal(helper.getLevel(), pet, owner), "tamed companion protected");
        var boss = helper.spawnWithNoFreeWill(EntityType.WITHER, new BlockPos(1, 2, 2));
        helper.assertTrue(!OfudaEffects.seal(helper.getLevel(), boss, owner), "vanilla Wither effect immunity is respected");
        helper.assertTrue(!boss.hasEffect(RDStatusEffects.SEALED.builtInHolder()) && !boss.hasEffect(MobEffects.SLOWNESS), "immune boss receives no forced effects");
        boss.discard();
        var ops = helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
        var effect = new MobEffectInstance(RDStatusEffects.SEALED.builtInHolder(), 60);
        var serialized = MobEffectInstance.CODEC.encodeStart(ops, effect).getOrThrow();
        helper.assertTrue(MobEffectInstance.CODEC.parse(ops, serialized).getOrThrow().is(RDStatusEffects.SEALED.builtInHolder()), "formal registered effect survives serialization");
        helper.succeed();
    }

    @GameTest(maxTicks = 120)
    public void thrownSealHitsAndConsumes(GameTestHelper helper) {
        var owner = player(helper);
        owner.setYRot(0); owner.setXRot(0);
        owner.setPos(helper.absoluteVec(new Vec3(1.5, 2, 0.25)));
        var target = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 2, 2));
        target.setNoGravity(true);
        var stack = RDOfudaItems.SEALING_OFUDA.toStack(2);
        use(owner, stack);
        helper.assertTrue(stack.getCount() == 1, "throw consumes one paper");
        helper.succeedWhen(() -> helper.assertTrue(target.hasEffect(RDStatusEffects.SEALED.builtInHolder()), "physical projectile reaches and seals target"));
    }

    @GameTest
    public void revealingFiltersAndNoOp(GameTestHelper helper) {
        var owner = player(helper);
        owner.setPos(helper.absoluteVec(new Vec3(1, 100, 1)));
        var stack = RDOfudaItems.REVEALING_OFUDA.toStack(2);
        use(owner, stack);
        helper.assertTrue(stack.getCount() == 2, "no supernatural target does not consume");
        var zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 100, 1));
        zombie.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 500));
        var pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(2, 100, 1));
        var far = helper.spawnWithNoFreeWill(EntityType.SKELETON, new BlockPos(1, 123, 1));
        far.setNoGravity(true);
        use(owner, stack);
        helper.assertTrue(stack.getCount() == 1 && zombie.hasEffect(MobEffects.GLOWING) && zombie.hasEffect(MobEffects.INVISIBILITY), "reveals without removing invisibility");
        helper.assertTrue(!pig.hasEffect(MobEffects.GLOWING) && !far.hasEffect(MobEffects.GLOWING), "normal animals and out-of-range targets excluded");
        far.discard(); helper.succeed();
    }

    @GameTest
    public void wardStopsAggressionAndSavesLifetime(GameTestHelper helper) {
        var owner = player(helper);
        var zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 2, 1));
        var villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(1, 2, 1));
        zombie.setTarget(villager);
        helper.assertTrue(zombie.getTarget() == villager, "normal target acquisition works before ward");
        var marker = paper(helper, new BlockPos(1, 2, 1), RDOfudaItems.WARD_OFUDA, owner);
        zombie.setTarget(null);
        zombie.setTarget(villager);
        helper.assertTrue(zombie.getTarget() == null && PlacedOfudaBlockEntity.protects(zombie, villager), "ward blocks actual target acquisition");
        var nbt = marker.saveWithoutMetadata(helper.getLevel().registryAccess());
        helper.assertTrue(nbt.getLongOr("ExpiresAt", 0) == marker.expiresAt() && nbt.getStringOr("Owner", "").equals(owner.getUUID().toString()), "absolute expiry and owner persisted");
        helper.getLevel().removeBlock(marker.getBlockPos(), false);
        zombie.setTarget(villager);
        helper.assertTrue(zombie.getTarget() == villager, "removing ward restores target acquisition");
        helper.succeed();
    }

    @GameTest(maxTicks = 80)
    public void alarmPulseBurnsAfterOneSecond(GameTestHelper helper) {
        var owner = player(helper);
        var marker = paper(helper, new BlockPos(1, 2, 1), RDOfudaItems.ALARM_OFUDA, owner);
        var zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 2, 1));
        zombie.setNoGravity(true);
        helper.runAfterDelay(12, () -> {
            var state = marker.getBlockState();
            helper.assertTrue(state.getValue(PlacedOfudaBlock.POWERED), "enemy triggers alarm");
            helper.assertTrue(helper.getLevel().getSignal(marker.getBlockPos(), Direction.UP) == 15, "actual redstone output is fifteen");
        });
        helper.runAfterDelay(35, () -> {
            helper.assertTrue(helper.getLevel().getBlockState(marker.getBlockPos()).isAir(), "paper burns after one-second pulse");
            helper.assertTrue(helper.getLevel().getSignal(marker.getBlockPos(), Direction.UP) == 0, "redstone output cleared");
            helper.succeed();
        });
    }

    @GameTest
    public void routeGroupsOrderAndNoConsumption(GameTestHelper helper) {
        var owner = player(helper);
        var first = paper(helper, new BlockPos(0, 2, 0), RDOfudaItems.GUIDANCE_OFUDA, owner);
        var second = paper(helper, new BlockPos(2, 2, 0), RDOfudaItems.GUIDANCE_OFUDA, owner);
        var foreignOwner = player(helper);
        paper(helper, new BlockPos(0, 2, 2), RDOfudaItems.GUIDANCE_OFUDA, foreignOwner);
        var list = GuidanceOfudaItem.markers(helper.getLevel(), owner.blockPosition(), owner.getUUID());
        helper.assertTrue(list.size() == 2, "route search respects channel");
        var ordered = List.of(first, second);
        helper.assertTrue(GuidanceOfudaItem.destination(ordered, Vec3.atCenterOf(first.getBlockPos()), false) == second, "forward follows next placed marker");
        helper.assertTrue(GuidanceOfudaItem.destination(ordered, Vec3.atCenterOf(second.getBlockPos()), true) == first, "reverse follows previous marker");
        var stack = RDOfudaItems.GUIDANCE_OFUDA.toStack(4);
        GuidanceOfudaItem.bind(stack, owner.getUUID());
        helper.assertTrue(GuidanceOfudaItem.channel(stack.copy(), foreignOwner.getUUID()).equals(owner.getUUID()), "bound stack copies retain shared route");
        use(owner, stack);
        helper.assertTrue(stack.getCount() == 4, "guidance does not consume");
        helper.succeed();
    }

    @GameTest
    public void allFacesAttachAndRemovalDoesNotRefund(GameTestHelper helper) {
        var owner = player(helper);
        var support = helper.absolutePos(new BlockPos(1, 3, 1));
        helper.getLevel().setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());
        for (Direction face : Direction.values()) {
            var stack = RDOfudaItems.WARD_OFUDA.toStack(2);
            owner.setItemInHand(InteractionHand.MAIN_HAND, stack);
            var hit = new BlockHitResult(Vec3.atCenterOf(support).add(Vec3.atLowerCornerOf(face.getUnitVec3i()).scale(0.5)), face, support, false);
            var context = new UseOnContext(owner, InteractionHand.MAIN_HAND, hit);
            stack.getItem().useOn(context);
            var pos = support.relative(face);
            var state = helper.getLevel().getBlockState(pos);
            helper.assertTrue(state.is(RDOfudaItems.WARD_OFUDA.asBlock()) && state.getValue(PlacedOfudaBlock.FACING) == face, "attaches on " + face);
            helper.assertTrue(stack.getCount() == 1 && state.getCollisionShape(helper.getLevel(), pos).isEmpty(), "consumes one and has no collision");
            helper.getLevel().removeBlock(pos, false);
        }
        helper.succeed();
    }
}
