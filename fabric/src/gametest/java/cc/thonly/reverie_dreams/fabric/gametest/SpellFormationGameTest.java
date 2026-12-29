package cc.thonly.reverie_dreams.fabric.gametest;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.data.danmaku.stg.DanmakuMath;
import cc.thonly.reverie_dreams.data.danmaku.stg.runtime.DanmakuDirector;
import cc.thonly.reverie_dreams.data.danmaku.stg.runtime.DanmakuPatternRuntime;
import cc.thonly.reverie_dreams.data.danmaku.stg.runtime.SpellCover;
import cc.thonly.reverie_dreams.entity.misc.DanmakuEntity;
import cc.thonly.reverie_dreams.entity.misc.DanmakuLaserEntity;
import cc.thonly.reverie_dreams.item.danmaku.SpellcardItem;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public final class SpellFormationGameTest {
    // The default eight-block template is enclosed by barriers. Use the existing 25 x 16 x 37 range.
    private static final String RANGE = "reverie_dreams:player_trajectory_test_range";
    private static final String ICICLES = "touhou/th06/s02_003_normal";

    @GameTest(structure = RANGE, padding = 7, maxTicks = 60)
    public void elevatedCasterCanHitAcrossTenBlocks(GameTestHelper test) {
        var source = stand(test, 10);
        var target = test.spawn(EntityType.HUSK, new BlockPos(12, 6, 16));
        target.setNoGravity(true);
        target.setNoAi(true);
        Vec3 end = target.getBoundingBox().getCenter();
        test.assertTrue(SpellCover.clearDistance(test.getLevel(), source.getEyePosition(), end)
                >= source.getEyePosition().distanceTo(end) - 1e-5, "unobstructed firing lane");
        float before = target.getHealth();
        var cast = DanmakuPatternRuntime.castPhase(test.getLevel(), source, source.getEyePosition(), target,
                ReverieDreams.id(ICICLES));
        test.assertTrue(cast != null && cast.usesSpellFormation(), "built-in phase");
        cast.tick();
        Vec3 aim = end.subtract(source.getEyePosition()).normalize();
        var shots = bullets(cast);
        test.assertTrue(shots.size() == 11, "two speed stacks and five fan lanes");
        var center = shots.stream().filter(b -> b.getDanmakuMotion().velocity().normalize().dot(aim) > .99999)
                .findFirst().orElseThrow(() -> new AssertionError("missing centre shot"));
        var start = center.position();
        test.runAfterDelay(35, () -> {
            try {
                test.assertTrue(target.getHealth() < before, "centre shot missed at age " + center.tickCount
                        + ", travel=" + center.position().subtract(start) + ", velocity=" + center.getDanmakuMotion().velocity()
                        + ", target=" + target.getBoundingBox().getCenter().subtract(start)
                        + ", removed=" + center.getRemovalReason() + "/" + target.getRemovalReason());
            } finally {
                cast.stopAndClear();
                target.discard();
                source.discard();
            }
            test.assertTrue(bullets(cast).isEmpty(), "no leftover phase bullets");
            test.succeed();
        });
    }

    @GameTest(structure = RANGE, padding = 7)
    public void heldCardUsesViewAndNeverAcquiresItsOwner(GameTestHelper test) {
        var player = test.makeMockServerPlayerInLevel();
        player.snapTo(Vec3.atBottomCenterOf(test.absolutePos(new BlockPos(12, 8, 6))));
        player.setYRot(90);
        player.setXRot(-35);
        var card = SpellcardItem.createCard(ReverieDreams.id(ICICLES));
        player.setItemInHand(InteractionHand.MAIN_HAND, card);
        card.use(test.getLevel(), player, InteractionHand.MAIN_HAND);
        var cast = DanmakuDirector.view().stream().filter(c -> c.getCaster() == player).findFirst().orElseThrow();
        try {
            cast.tick();
            Vec3 aim = DanmakuMath.direction(-35, 90);
            test.assertTrue(cast.usesSpellFormation() && cast.targetPosition() == null, "free aim");
            test.assertTrue(bullets(cast).stream().anyMatch(b ->
                    b.getDanmakuMotion().velocity().normalize().dot(aim) > .99999), "upward aim");
            test.assertTrue(player.getCooldowns().isOnCooldown(card), "same card cooldown");
        } finally {
            cast.stopAndClear();
        }
        test.succeed();
    }

    @GameTest(structure = RANGE, padding = 7)
    public void beamWarningStaysPutAndCoverClipsDamage(GameTestHelper test) {
        var world = test.getLevel();
        var source = stand(test, 10);
        var target = stand(test, 14);
        target.setPos(target.position().add(0, 0, 9));
        var cast = DanmakuPatternRuntime.castPhase(world, source, source.getEyePosition(), target,
                ReverieDreams.id("touhou/th06/s01_000_hard"));
        test.assertTrue(cast != null, "phase cast");
        try {
            for (int i = 0; i <= 40; i++) cast.tick();
            var beams = world.getEntitiesOfClass(DanmakuLaserEntity.class, source.getBoundingBox().inflate(3),
                    b -> b.resolveOwner() == source);
            test.assertTrue(beams.size() == 2, "two sweeping beams");
            var beam = beams.getFirst();
            Vec3 start = beam.position();
            Vec3 direction = beam.beamDirection();
            test.assertTrue(direction.y > .05 && beam.getWarnTicks() >= 12, "uphill warning");
            BlockPos wall = BlockPos.containing(start.add(direction.scale(3)));
            var saved = world.getBlockState(wall);
            var behind = net.minecraft.world.phys.AABB.ofSize(start.add(direction.scale(6)), .5, .5, .5);
            try {
                world.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
                source.setPos(source.position().add(1, 0, 1));
                // The level advances entity age before each tick. Step this beam in isolation.
                for (int i = 0; i < beam.getWarnTicks(); i++) {
                    beam.tickCount++;
                    beam.tick();
                }
                test.assertTrue(beam.position().equals(start) && beam.getState() == DanmakuLaserEntity.STATE_ACTIVE,
                        "telegraph and active origin agree");
                test.assertTrue(beam.getBeamLength() <= 3.01 && !beam.beamVolume().intersects(behind), "stone blocks beam");
            } finally {
                world.setBlockAndUpdate(wall, saved);
            }
            beam.tickCount++;
            beam.tick();
            test.assertTrue(beam.getBeamLength() > 6 && beam.beamVolume().intersects(behind), "sweep clears cover");
        } finally {
            cast.stopAndClear();
            source.discard();
            target.discard();
        }
        test.succeed();
    }

    private static ArmorStand stand(GameTestHelper test, int height) {
        var stand = test.spawn(EntityType.ARMOR_STAND, new BlockPos(12, height, 6));
        stand.setNoGravity(true);
        return stand;
    }

    private static List<DanmakuEntity> bullets(DanmakuPatternRuntime cast) {
        return cast.getWorld().getEntitiesOfClass(DanmakuEntity.class,
                net.minecraft.world.phys.AABB.ofSize(cast.getOrigin(), 48, 48, 48), b -> b.getSpellRuntime() == cast);
    }
}
