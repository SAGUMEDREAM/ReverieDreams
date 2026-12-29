package cc.thonly.reverie_dreams.fabric.gametest;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.data.npc.NPCRoleType;
import cc.thonly.reverie_dreams.entity.npc.NPCCompanionEntity;
import cc.thonly.reverie_dreams.entity.npc.NPCSimpleRedirectEntity;
import cc.thonly.reverie_dreams.registry.content.NPCRoleTypes;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public final class KonpakuSpawnGameTest {
    @GameTest
    public void konpakuEggsAndSummonsKeepDistinctSkins(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        var level = helper.getLevel();
        var sequence = helper.startSequence();
        for (var role : new NPCRoleType[]{NPCRoleTypes.YOUKI, NPCRoleTypes.YOUMU}) {
            String name = role == NPCRoleTypes.YOUKI ? "youki" : "youmu";
            int x = role == NPCRoleTypes.YOUKI ? 1 : 3;
            var egg = role.getEgg().createStack();
            helper.assertTrue(BuiltInRegistries.ITEM.getKey(egg.getItem()).equals(
                    ReverieDreams.id("redirecting/" + name + "_spawn_egg")), "Wrong egg for " + name);
            var floor = helper.absolutePos(new BlockPos(x, 0, 1));
            level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
            player.setItemInHand(InteractionHand.MAIN_HAND, egg);
            var hit = new BlockHitResult(Vec3.atBottomCenterOf(floor.above()), Direction.UP, floor, false);
            egg.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
            UUID fromEgg = redirect(helper, floor.above(), role);

            var pos = helper.absolutePos(new BlockPos(x, 1, 3));
            var source = level.getServer().createCommandSourceStack().withLevel(level)
                    .withPosition(Vec3.atBottomCenterOf(pos));
            level.getServer().getCommands().performPrefixedCommand(source, "summon reverie_dreams:redirecting/" + name);
            UUID fromCommand = redirect(helper, pos, role);

            sequence.thenExecuteAfter(3, () -> {
                checkCompanion(helper, fromEgg, role, name, "egg");
                checkCompanion(helper, fromCommand, role, name, "summon");
            });
        }
        sequence.thenSucceed();
    }

    private static UUID redirect(GameTestHelper helper, BlockPos pos, NPCRoleType role) {
        var found = helper.getLevel().getEntitiesOfClass(NPCSimpleRedirectEntity.class, new AABB(pos));
        helper.assertTrue(found.size() == 1 && found.getFirst().getType() == role.getEntityType().value(),
                "Missing or incorrect redirect for " + role.getId() + " at " + pos);
        return found.getFirst().getUUID();
    }

    private static void checkCompanion(GameTestHelper helper, UUID uuid, NPCRoleType role, String name, String method) {
        var id = ReverieDreams.id(name);
        helper.assertTrue(helper.getLevel().getEntity(uuid) instanceof NPCCompanionEntity npc
                        && npc.getRoleType() == role && role.getId().equals(id)
                        && npc.getSkinType() == role.getSkinType() && npc.getSkinType().getId().equals(id),
                method + " did not create the expected companion and skin for " + name);
    }
}
