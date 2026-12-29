package cc.thonly.reverie_dreams.block.props;

import cc.thonly.reverie_dreams.block.entity.GensokyoAltarBlockEntity;
import cc.thonly.reverie_dreams.fabric.gametest.EffectConnection;
import cc.thonly.reverie_dreams.registry.content.block.RDBlocks;
import cc.thonly.reverie_dreams.registry.content.item.WingAccessory;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;

public final class AltarEffectGameTest {
    @GameTest
    public void ritualIdsRemainCompatible(GameTestHelper test) {
        var original = List.of(WingAccessory.FLANDRE, WingAccessory.REMILIA, WingAccessory.NUE,
                WingAccessory.CROW_TENGU, WingAccessory.CIRNO, WingAccessory.DAIYOUSEI, WingAccessory.LILY_WHITE,
                WingAccessory.MYSTIA, WingAccessory.UTSUHO, WingAccessory.CLOWNPIECE, WingAccessory.HATATE, WingAccessory.LARVA);
        for (int id = 0; id < original.size(); id++) {
            var wing = original.get(id);
            test.assertTrue(wing.ritualId() == id && WingAccessory.fromRitualId(id) == wing, "ritual ID " + id);
        }
        var pos = test.absolutePos(new BlockPos(1, 1, 1));
        var level = test.getLevel();
        level.setBlockAndUpdate(pos, RDBlocks.GENSOKYO_ALTAR.asBlock().defaultBlockState());
        var altar = (GensokyoAltarBlockEntity) level.getBlockEntity(pos);
        for (int invalid : List.of(-1, 12, 255, Integer.MAX_VALUE)) {
            test.assertTrue(WingAccessory.fromRitualId(invalid) == null
                    && !altar.triggerEvent(GensokyoAltarBlockEntity.WING_RITUAL, invalid), "unknown ritual ID " + invalid);
        }
        test.succeed();
    }

    @GameTest
    public void altarUsesWorldCoordinatesAndSeparateWingEvent(GameTestHelper test) {
        var level = test.getLevel();
        var altar = (GensokyoAltarBlock) RDBlocks.GENSOKYO_ALTAR.asBlock();
        var connection = new EffectConnection();
        var player = connection.join(level, "AltarViewer");
        var pos = test.absolutePos(new BlockPos(1, 1, 1));
        for (var center : List.of(new BlockPos(100, 70, 200), new BlockPos(-300, 64, -160))) {
            player.snapTo(Vec3.atBottomCenterOf(center));
            connection.particles.clear();
            altar.playCraftEffect(level, center, new ItemStack(Items.STICK));
            var expected = new HashSet<BlockPos>();
            for (var offset : GensokyoAltarBlock.OFFSETS) expected.add(center.offset(offset[0], 0, offset[1]));
            int count = 0;
            for (var packet : connection.particles) {
                test.assertTrue(!packet.isOverrideLimiter(), "ordinary particles respect viewing distance");
                count += packet.getCount();
                if (packet.getParticle() != ParticleTypes.PORTAL) continue;
                var point = BlockPos.containing(packet.getX(), packet.getY(), packet.getZ());
                test.assertTrue(expected.remove(point) && packet.getX() == point.getX() + .5
                        && packet.getZ() == point.getZ() + .5 && packet.getY() == center.getY(), "unique pillar or center");
            }
            test.assertTrue(expected.isEmpty() && connection.particles.size() == 11 && count == 536, "nine portal bursts and two center bursts");
            connection.particles.clear();
            altar.playCraftEffect(level, center.east(64), new ItemStack(Items.STICK));
            test.assertTrue(connection.particles.isEmpty(), "outside normal particle range");
        }
        player.snapTo(Vec3.atBottomCenterOf(pos.above()));
        level.setBlockAndUpdate(pos, altar.defaultBlockState());
        var wing = WingAccessory.ALL.getFirst();
        altar.playCraftEffect(level, pos, new ItemStack(wing.item().asItem()));
        test.assertTrue(connection.particles.isEmpty(), "wing craft does not also use ordinary effects");
        test.runAfterDelay(3, () -> {
            try {
                test.assertTrue(connection.events.stream().filter(p -> pos.equals(p.getPos())
                        && p.getB0() == GensokyoAltarBlockEntity.WING_RITUAL && p.getB1() == wing.ritualId()).count() == 1,
                        "one wing event");
                test.succeed();
            } finally {
                level.getServer().getPlayerList().remove(player);
            }
        });
    }
}
