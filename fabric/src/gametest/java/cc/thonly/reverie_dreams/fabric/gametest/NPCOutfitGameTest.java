package cc.thonly.reverie_dreams.fabric.gametest;

import cc.thonly.reverie_dreams.data.skin.SkinType;
import cc.thonly.reverie_dreams.entity.ai.goal.NPCInventoryEatGoal;
import cc.thonly.reverie_dreams.entity.npc.NPCCompanionEntity;
import cc.thonly.reverie_dreams.entity.npc.NPCSimpleEntity;
import cc.thonly.reverie_dreams.gui.entity.NPCGui;
import cc.thonly.reverie_dreams.gui.entity.NPCOutfitGui;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import cc.thonly.reverie_dreams.registry.content.NPCMenuTypes;
import cc.thonly.reverie_dreams.registry.content.NPCRoleTypes;
import cc.thonly.reverie_dreams.registry.content.skin.NPCSkinSets;
import com.mojang.serialization.JsonOps;
import eu.pb4.sgui.api.ClickType;
import eu.pb4.sgui.api.SguiUtils;
import eu.pb4.sgui.api.gui.SimpleGui;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.HashSet;
import java.util.Objects;
import java.util.UUID;

public final class NPCOutfitGameTest {
    @GameTest
    public void wardrobeRegistryRoundTrips(GameTestHelper helper) {
        var variants = new HashSet<Identifier>();
        var sets = BuiltInRegistryProviders.NPC_SKIN_SET;
        for (var set : sets) {
            helper.assertTrue(NPCSkinSets.forRole(set.role()) == set, "Wrong outfit owner");
            helper.assertTrue(set.choices().getFirst().skin() == set.role().getSkinType(), "Default not first");
            for (var choice : set.choices()) {
                var skin = choice.skin();
                var encoded = SkinType.MERGED_CODEC.encodeStart(JsonOps.INSTANCE, skin).getOrThrow();
                helper.assertTrue(SkinType.MERGED_CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow() == skin,
                        "Skin ID does not round-trip " + skin.getId());
                if (skin == set.role().getSkinType()) continue;
                helper.assertTrue(variants.add(skin.getId()), "Variant is shared across roles " + skin.getId());
                helper.assertTrue(!BuiltInRegistryProviders.NPC_ROLE_TYPE.containsKey(skin.getId()),
                        "Variant registered as a role " + skin.getId());
                helper.assertTrue(skin.getConfig() != null && skin.getId().equals(skin.getConfig().getRegistryKey()),
                        "Missing skin configuration " + skin.getId());
            }
        }
        helper.assertTrue(sets.size() == 36 && variants.size() == 85, "Unexpected wardrobe inventory");
        helper.assertTrue(NPCSkinSets.forRole(NPCRoleTypes.REMILIA).choices().size() == 2,
                "Different role and default-skin IDs must resolve");
        helper.assertTrue(NPCSkinSets.forRole(NPCRoleTypes.FOURTH_FAIRY) == null, "Unexpected wardrobe");
        helper.succeed();
    }

    @GameTest
    public void companionKeepsIdentityAndOutfit(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(new BlockPos(1, 1, 1));
        var player = helper.makeMockServerPlayerInLevel();
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        var role = NPCRoleTypes.MARISA;
        var redirect = Objects.requireNonNull(role.getEntityType().value().spawn(level, pos, EntitySpawnReason.SPAWN_ITEM_USE));
        var uuid = redirect.getUUID();
        helper.startSequence().thenExecuteAfter(3, () -> {
            var npc = (NPCCompanionEntity) Objects.requireNonNull(level.getEntity(uuid));
            var wardrobe = Objects.requireNonNull(NPCSkinSets.forRole(role));
            helper.assertTrue(npc.getSkinType() == role.getSkinType() && !NPCOutfitGui.available(player, npc),
                    "Fresh companion must start in the original outfit and require ownership");
            npc.setNPCOwner(player.getStringUUID());
            npc.setCustomName(Component.literal("M"));
            var state = npc.getNPCState();
            npc.getInventory().setItem(0, new ItemStack(Items.APPLE, 3));
            var favor = npc.getFavorabilityContainer().get(player.getUUID());
            helper.assertTrue(NPCMenuTypes.get(player, npc).contains(NPCMenuTypes.CHANGE_OUTFIT), "Missing outfit button");
            var parent = new NPCGui(player, npc);
            parent.open();
            for (int slot = 0; slot < parent.getSize(); slot++) {
                var element = parent.getGuiElement(slot);
                if (element != null && element.getItemStack().is(Items.LEATHER_CHESTPLATE)) {
                    click(parent, slot);
                    break;
                }
            }
            helper.assertTrue(SguiUtils.getCurrentGui(player) instanceof NPCOutfitGui, "SGUI did not open the wardrobe");
            var menu = (NPCOutfitGui) SguiUtils.getCurrentGui(player);
            click(menu, 10);
            helper.assertTrue(npc.getSkinType() == wardrobe.choices().get(1).skin(), "First page selection");
            click(menu, 26);
            click(menu, 11);
            var chosen = wardrobe.choices().get(8).skin();
            helper.assertTrue(npc.getSkinType() == chosen, "Second page selection");
            click(menu, 18);
            helper.assertTrue(npc.getSkinType() == chosen, "Paging changed the outfit");
            helper.assertTrue(!npc.tryEquipOutfit(player, NPCRoleTypes.REIMU.getSkinType()), "Foreign skin accepted");
            helper.assertTrue(!npc.tryEquipOutfit(player, new SkinType(chosen.getId())), "Unregistered skin accepted");
            npc.setNPCOwner(UUID.randomUUID().toString());
            click(menu, 4);
            helper.assertTrue(!NPCOutfitGui.available(player, npc) && npc.getSkinType() == chosen, "Old owner could reset");
            npc.setNPCOwner(player.getStringUUID());
            var before = npc.position();
            npc.setPos(before.add(40, 0, 0));
            click(menu, 4);
            helper.assertTrue(npc.getSkinType() == chosen, "Distant click accepted");
            npc.setPos(before);
            helper.assertTrue(npc.getRoleType() == role && npc.getUUID().equals(uuid) && npc.isOwnedBy(player)
                            && npc.getName().getString().equals("M") && npc.getNPCState() == state
                            && npc.getInventory().getItem(0).getCount() == 3
                            && Objects.equals(npc.getFavorabilityContainer().get(player.getUUID()), favor),
                    "Outfit changed companion data");
            click(menu, 22);
            helper.assertTrue(SguiUtils.getCurrentGui(player) instanceof NPCGui, "Return to NPC menu");
            player.closeContainer();

            var archive = npc.toArchiveComponent();
            npc.discard();
            var restored = (NPCSimpleEntity) archive.respawn(level, pos, level.registryAccess());
            helper.assertTrue(restored.getRoleType() == role && restored.getSkinType() == chosen
                    && restored.isOwnedBy(player) && restored.getDefaultSkinType() == role.getSkinType(), "Archive lost selection");
            helper.assertTrue(restored.tryEquipOutfit(player, role.getSkinType()) && restored.getSkinType() == role.getSkinType(),
                    "Cannot restore original outfit");
            var legacy = restored.toArchiveComponent();
            legacy.nbt().remove("DefaultSkinType");
            restored.discard();
            var old = (NPCSimpleEntity) legacy.respawn(level, pos, level.registryAccess());
            helper.assertTrue(old.getRoleType() == role && old.getSkinType() == role.getSkinType()
                    && old.tryEquipOutfit(player, chosen) && old.getDefaultSkinType() == role.getSkinType(), "Legacy archive");
            old.getFoodData().setNutrition(15);
            old.setHealth(old.getMaxHealth());
            var appetite = new NPCInventoryEatGoal(old);
            helper.assertTrue(!appetite.canUse(), "Normal appetite must stay unchanged");
            old.setRoleType(NPCRoleTypes.YUYUKO);
            var yuyuko = Objects.requireNonNull(NPCSkinSets.forRole(NPCRoleTypes.YUYUKO));
            for (var choice : yuyuko.choices()) {
                helper.assertTrue(old.tryEquipOutfit(player, choice.skin()) && appetite.canUse(),
                        "Yuyuko lost her appetite with " + choice.skin().getId());
            }
            old.discard();
            helper.assertTrue(!old.tryEquipOutfit(player, role.getSkinType()), "Removed NPC accepted a change");
        }).thenSucceed();
    }

    private static void click(SimpleGui gui, int slot) {
        var button = Objects.requireNonNull(gui.getGuiElement(slot), "Missing button at " + slot);
        button.getGuiCallback().click(slot, ClickType.MOUSE_LEFT, ContainerInput.PICKUP, gui);
    }
}
