package cc.thonly.reverie_dreams.fabric.gametest;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.ai.npc.NPCPersonas;
import cc.thonly.reverie_dreams.item.base.RoleCard;
import cc.thonly.reverie_dreams.item.template.RoleCardItem;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import cc.thonly.reverie_dreams.registry.content.RoleCards;
import cc.thonly.reverie_dreams.registry.content.component.RDDataComponentTypes;
import cc.thonly.reverie_dreams.registry.tag.RDEntityTypeTags;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;

public final class RoleCardGameTest {
    @GameTest
    public void everyBuiltInRoleCanBeSelectedFromItsCard(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        var pos = helper.absolutePos(new BlockPos(1, 1, 1));
        var free = new RoleCardItem.UsingData(player, helper.getLevel(), pos,
                RoleCards.PROTAGONIST_GROUP.getTemplate().create(), RoleCards.PROTAGONIST_GROUP, true);
        var roles = BuiltInRegistryProviders.NPC_ROLE_TYPE.values().stream()
                .filter(role -> ReverieDreams.MOD_ID.equals(role.getId().getNamespace())).toList();
        helper.assertTrue(!roles.isEmpty(), "Missing built-in roles");
        for (var role : roles) {
            var id = role.getId();
            var card = RoleCard.findRoleCard(role);
            helper.assertTrue(card != null, "No role card for " + id);
            var stack = card.getTemplate().create();
            helper.assertTrue(card.getId().equals(stack.get(RDDataComponentTypes.ROLE_CARD_ID.value())),
                    "Incorrect role card component for " + id);
            var selection = new RoleCardItem.UsingData(player, helper.getLevel(), pos, stack, card);
            helper.assertTrue(selection.getId2Role().get(id) == role && free.getId2Role().get(id) == role,
                    "Missing role in grouped or free selection: " + id);
            helper.assertTrue(role.isPresent() && role.getEgg() != null
                    && role.getEntityType().value().builtInRegistryHolder().is(RDEntityTypeTags.NPC_ROLE),
                    "Missing entity, spawn egg or role tag for " + id);
            helper.assertTrue(role.getSkinType() != null && NPCPersonas.behavior(id).configured(),
                    "Missing skin or companion profile for " + id);
        }
        helper.succeed();
    }
}
