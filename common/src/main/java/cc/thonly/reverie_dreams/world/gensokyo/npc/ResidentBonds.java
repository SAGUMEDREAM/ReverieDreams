package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.data.npc.NPCRoleType;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviderKeys;
import cc.thonly.reverie_dreams.registry.content.NPCRoleTypes;
import cc.thonly.reverie_dreams.registry.content.component.RDDataComponentTypes;
import cc.thonly.reverie_dreams.registry.content.item.Keepsake;
import cc.thonly.reverie_dreams.registry.content.item.RDBeverageItems;
import cc.thonly.reverie_dreams.registry.content.item.RDCuisineItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import java.util.List;

/** Altar keepsakes and authored social profiles. Personal bonds do not change settlement/faction standing. */
public final class ResidentBonds {
    private ResidentBonds() {}
    record Profile(ResourceKey<NPCRoleType> role, List<Item> likes, Keepsake keepsake) {
        String name() { return role.identifier().getPath(); }
        Identifier giftQuest() { return role.identifier().withPrefix("relationship/gift/"); }
    }
    static List<Profile> profiles() {
        return List.of(
                new Profile(key(NPCRoleTypes.REIMU), List.of(RDBeverageItems.GREEN_TEA.asItem(), RDCuisineItems.ORDINARY_SMALL_CAKE.asItem()), Keepsake.REIMU),
                new Profile(key(NPCRoleTypes.MARISA), List.of(Items.RED_MUSHROOM, Items.BROWN_MUSHROOM), Keepsake.MARISA),
                new Profile(key(NPCRoleTypes.CIRNO), List.of(RDBeverageItems.BIG_POPSICLE.asItem(), Items.ICE), Keepsake.CIRNO),
                new Profile(key(NPCRoleTypes.SAKUYA), List.of(Items.CLOCK, Items.SUGAR), Keepsake.SAKUYA),
                new Profile(key(NPCRoleTypes.YOUMU), List.of(Items.CHERRY_SAPLING, Items.PINK_PETALS), Keepsake.YOUMU),
                new Profile(key(NPCRoleTypes.ALICE), List.of(Items.STRING, Items.WHITE_WOOL), Keepsake.ALICE),
                new Profile(key(NPCRoleTypes.KOCHIYA_SANAE), List.of(Items.LILY_PAD, Items.PAPER), Keepsake.SANAE),
                new Profile(key(NPCRoleTypes.YUKARI), List.of(Items.ENDER_PEARL, Items.PURPLE_DYE), Keepsake.YUKARI));
    }

    /** Authorize and decorate the copy before anything is consumed. Never mutate a recipe's shared stack. */
    public static boolean prepareAltarResult(ServerPlayer player, ItemStack output) {
        for (var character : profiles()) {
            if (!output.is(character.keepsake().item.asItem())) continue;
            var progress = ResidentPrototype.get(player.level().getServer()).questBook().load(player);
            var bond = progress == null ? ResidentBond.EMPTY : progress.journal().bond(character.role());
            if (bond.rank() < 3) {
                player.sendOverlayMessage(Component.translatable("keepsake.reverie_dreams.locked"));
                return false;
            }
            if (bond.rank() >= 4) {
                output.set(DataComponents.LORE, new ItemLore(List.of(Component.translatable(character.keepsake().key("inscription")))));
            }
            return true;
        }
        return true;
    }
    private static ResourceKey<NPCRoleType> key(NPCRoleType role) {
        return ResourceKey.create(BuiltInRegistryProviderKeys.NPC_ROLE_TYPE, role.getId());
    }
    static Profile profile(ResidentEntity npc) {
        if (!npc.isCharacter()) return null;
        var character = ResidentCharacters.get(npc.roleId());
        return character == null ? null : profiles().stream().filter(p -> p.role().equals(character.character())).findFirst().orElse(null);
    }
    static int giftValue(Profile profile, ItemStack stack) {
        if (stack.isEmpty()) return 0;
        if (stack.is(Items.ROTTEN_FLESH) || stack.is(Items.SPIDER_EYE)) return -3;
        if (profile.likes().contains(stack.getItem())) return 4;
        return stack.has(DataComponents.FOOD) || stack.has(RDDataComponentTypes.FOOD_ITEM_TYPE.value())
                || stack.has(RDDataComponentTypes.DRINK_ITEM_TYPE.value()) ? 1 : 0;
    }
    static Identifier preference(int value) {
        return ReverieDreams.id("relationship/" + switch (value) { case 4 -> "liked"; case -3 -> "disliked"; default -> "ordinary"; });
    }
    static ResidentQuestProfile settled(ResidentQuestProfile profile, ResidentQuestSettlement settlement) {
        var character = profiles().stream().filter(p -> p.giftQuest().equals(settlement.quest())).findFirst().orElse(null);
        if (character == null || settlement.stamp().day().isEmpty()) return profile;
        int value = settlement.stamp().branch().map(id -> id.equals(preference(4)) ? 4 : id.equals(preference(-3)) ? -3
                : id.equals(preference(1)) ? 1 : 0).orElse(0);
        var journal = profile.journal();
        return journal.bond(character.role()).gift(settlement.stamp().day().get(), value)
                .map(bond -> profile.journal(journal.bond(character.role(), bond))).orElse(profile);
    }
    static boolean isGift(Identifier id) { return profiles().stream().anyMatch(p -> p.giftQuest().equals(id)); }
    static void service(ServerPlayer player, Profile profile) {
        switch (profile.name()) {
            case "reimu" -> player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 1200, 0));
            case "marisa" -> player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 6000, 0));
            case "cirno" -> player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 1200, 0));
            case "sakuya" -> player.addEffect(new MobEffectInstance(MobEffects.HASTE, 1200));
            case "youmu" -> player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 1200));
            case "alice" -> player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 1200));
            case "kochiuya_sanae" -> player.addEffect(new MobEffectInstance(MobEffects.LUCK, 1200));
            case "yakumo_yukai" -> player.addEffect(new MobEffectInstance(MobEffects.SPEED, 1200));
            default -> throw new IllegalArgumentException("Unmapped relationship service " + profile.role());
        }
    }
}
