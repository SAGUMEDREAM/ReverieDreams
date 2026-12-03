package cc.thonly.reverie_dreams.item.weapon;

import cc.thonly.reverie_dreams.entity.misc.DanmakuEntity;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.ReverieDreams;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.component.UseCooldown;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class PapilioFanGameTest {
    @GameTest(structure = "reverie_dreams:player_trajectory_test_range", padding = 7)
    public void raycastFormationAndAirborneCast(GameTestHelper h) {
        var player = h.makeMockServerPlayerInLevel();
        var origin = h.absolutePos(new BlockPos(2, 12, 2));
        player.setPos(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5);
        verify(player);
        h.succeed();
    }

    /** The caller supplies a clear, ticking 32-block corridor toward +Z. */
    public static void verify(ServerPlayer player) {
        var level = player.level();
        var hand = player.getMainHandItem();
        float yaw = player.getYRot(), pitch = player.getXRot();
        var movement = player.getDeltaMovement();
        double fall = player.fallDistance;
        var wall = BlockPos.containing(player.getEyePosition().add(0, 0, 4));
        var originalBlock = level.getBlockState(wall);
        check(originalBlock.isAir(), "fixture needs air at its temporary wall");
        var fan = RDItems.PAPILIO_PATTERN_FAN.toStack();
        var cooldownGroup = ReverieDreams.id("gametest/papilio_fan");
        fan.set(DataComponents.USE_COOLDOWN, new UseCooldown(3f, Optional.of(cooldownGroup)));
        var nearby = player.getBoundingBox().inflate(2);
        check(level.getEntitiesOfClass(DanmakuEntity.class, nearby, e -> e.getOwner() == player).isEmpty(),
                "fixture needs a clear projectile origin");
        List<Entity> created = new ArrayList<>();
        try {
            player.setYRot(0);
            player.setXRot(0);
            Vec3 eye = player.getEyePosition();
            Vec3 end = eye.add(0, 0, 32);
            check(PapilioPatternFan.aim(level, player, eye).distanceTo(end) < 0.001, "clear sky aims 32 blocks ahead");

            var enemy = spawn(player, created, EntityType.HUSK, eye.add(0.85, 0, 14));
            Vec3 assisted = PapilioPatternFan.aim(level, player, eye);
            check(assisted.distanceTo(enemy.getBoundingBox().getCenter()) < 0.001, "visible off-axis hostile acquired");
            level.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
            check(PapilioPatternFan.aim(level, player, eye).distanceTo(eye) < 4.1, "wall blocks assisted target");
            level.setBlockAndUpdate(wall, originalBlock);
            var direct = spawn(player, created, EntityType.COW, eye.add(0, 0, 5));
            check(PapilioPatternFan.aim(level, player, eye).distanceTo(eye) < 6, "direct hit wins over assistance");
            enemy.discard();
            direct.discard();
            var pet = spawn(player, created, EntityType.WOLF, eye.add(0, 0, 3));
            pet.setTame(true, true);
            pet.setOwner(player);
            float petHealth = pet.getHealth();
            check(PapilioPatternFan.aim(level, player, eye).distanceTo(end) < 0.001, "caster's pet cannot steal aim");

            player.setItemInHand(InteractionHand.MAIN_HAND, fan);
            Vec3 velocity = new Vec3(0.2, -0.55, 0.3);
            player.setDeltaMovement(velocity);
            player.fallDistance = 14;
            check(fan.getItem().use(level, player, InteractionHand.MAIN_HAND) == InteractionResult.SUCCESS_SERVER, "fan casts in midair");
            check(player.getDeltaMovement().equals(velocity) && player.fallDistance == 14, "cast preserves momentum and fall distance");
            check(fan.getItem().use(level, player, InteractionHand.MAIN_HAND) == InteractionResult.FAIL, "cooldown blocks duplicate casts");
            var shots = level.getEntitiesOfClass(DanmakuEntity.class, player.getBoundingBox().inflate(2), e -> e.getOwner() == player);
            created.addAll(shots);
            check(shots.size() == 7, "one use creates seven butterfly projectiles");
            check(shots.stream().map(e -> e.getItemStack().get(DataComponents.DYED_COLOR)).distinct().count() == 7,
                    "each butterfly carries a distinct dye");
            double minX = eye.x, maxX = eye.x;
            for (var shot : shots) {
                Vec3 start = shot.position();
                int lifetime = 23;
                for (int i = 0; i < lifetime / 2; i++) level.tickNonPassenger(shot);
                minX = Math.min(minX, shot.getX());
                maxX = Math.max(maxX, shot.getX());
                for (int i = lifetime / 2; i < lifetime; i++) level.tickNonPassenger(shot);
                check(shot.position().distanceTo(end) < 0.075 && shot.isRemoved(), "each wing converges and expires");
                check(start.distanceTo(eye) < 0.001, "shots originate at the caster");
            }
            check(maxX - minX > 7, "fan opens at midflight");
            check(pet.getHealth() == petHealth, "pet in the flight path takes no damage");
        } finally {
            // Also cover a partial cast that failed before its results were collected.
            level.getEntitiesOfClass(DanmakuEntity.class, nearby, e -> e.getOwner() == player).forEach(Entity::discard);
            created.stream().filter(e -> !e.isRemoved()).forEach(Entity::discard);
            level.setBlockAndUpdate(wall, originalBlock);
            player.getCooldowns().removeCooldown(cooldownGroup);
            player.setItemInHand(InteractionHand.MAIN_HAND, hand);
            player.setYRot(yaw);
            player.setXRot(pitch);
            player.setDeltaMovement(movement);
            player.fallDistance = fall;
        }
    }

    private static <T extends Mob> T spawn(ServerPlayer player, List<Entity> created, EntityType<T> type, Vec3 center) {
        T mob = type.create(player.level(), EntitySpawnReason.TRIGGERED);
        if (mob == null) throw new IllegalStateException("Could not create " + type);
        created.add(mob);
        mob.setNoAi(true);
        mob.setPos(center.x, center.y - mob.getBbHeight() / 2, center.z);
        check(player.level().addFreshEntity(mob), "could not spawn test target");
        return mob;
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }
}
