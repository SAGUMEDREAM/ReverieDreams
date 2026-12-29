package cc.thonly.reverie_dreams.registry.content.skin;

import cc.thonly.reverie_dreams.data.npc.NPCRoleType;
import cc.thonly.reverie_dreams.data.npc.RoleType;
import cc.thonly.reverie_dreams.data.skin.NPCSkinSet;
import cc.thonly.reverie_dreams.data.skin.NPCSkinSet.Choice;
import cc.thonly.reverie_dreams.data.skin.SkinType;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import cc.thonly.reverie_dreams.registry.content.NPCRoleTypes;
import cc.thonly.reverie_dreams.registry.impl.RegistryProvider;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public final class NPCSkinSets {
    private NPCSkinSets() {}

    // Skin registration runs before role registration. Defer role access to avoid creating entities early.
    private record Definition(Supplier<NPCRoleType> role, List<Choice> choices) {}

    private static final List<Definition> BUILTINS = List.of(
            of(GensokyoSkinTypes.MARISA, () -> NPCRoleTypes.MARISA,
                    "th07", "th08", "th09", "th10", "th105", "th11", "th12", "th128", "th135", "th14",
                    "scarlet_mansion"),
            of(GensokyoSkinTypes.MORICHIKA_RINNOSUKE, () -> NPCRoleTypes.MORICHIKA_RINNOSUKE, "box"),
            of(GensokyoSkinTypes.MOTOORI_KOSUZU, () -> NPCRoleTypes.MOTOORI_KOSUZU, "no_apron"),
            of(GensokyoSkinTypes.USAMI_RENKO, () -> NPCRoleTypes.USAMI_RENKO,
                    "ghostly_field_club", "changeability", "retrospective_53", "magical_astronomy",
                    "unknown_flower", "trojan_green", "izanagi", "dr_latencys", "old_adam", "rainbow", "tanabata"),
            of(GensokyoSkinTypes.MARIBEL_HEARN, () -> NPCRoleTypes.MARIBEL_HEARN,
                    "ghostly_field_club", "changeability", "retrospective_53", "magical_astronomy",
                    "unknown_flower", "trojan_green", "izanagi", "dr_latencys", "old_adam", "rainbow", "tanabata"),
            of(GensokyoSkinTypes.REIMU, () -> NPCRoleTypes.REIMU, "tea_party", "reading"),
            of(GensokyoSkinTypes.ELIS, () -> NPCRoleTypes.ELIS, "no_wings"),
            of(GensokyoSkinTypes.SINGYOKU, () -> NPCRoleTypes.SINGYOKU, "third_form"),
            of(GensokyoSkinTypes.RIKA, () -> NPCRoleTypes.RIKA, "extra"),
            of(GensokyoSkinTypes.PC98_YUUKA, () -> NPCRoleTypes.PC98_YUUKA, "stage_six"),
            of(GensokyoSkinTypes.KURUMI, () -> NPCRoleTypes.KURUMI, "no_wings"),
            of(GensokyoSkinTypes.CIRNO, () -> NPCRoleTypes.CIRNO, "th09", "th16"),
            of(GensokyoSkinTypes.SAKUYA, () -> NPCRoleTypes.SAKUYA, "th07", "th08", "th075", "th14"),
            of(GensokyoSkinTypes.KOAKUMA, () -> NPCRoleTypes.KOAKUMA, "fan_design"),
            of(GensokyoSkinTypes.REMILA, () -> NPCRoleTypes.REMILIA, "fan_design"),
            of(GensokyoSkinTypes.ALICE, () -> NPCRoleTypes.ALICE, "th105"),
            of(GensokyoSkinTypes.YOUMU, () -> NPCRoleTypes.YOUMU, "alternate"),
            of(GensokyoSkinTypes.YUYUKO, () -> NPCRoleTypes.YUYUKO, "th105", "th13"),
            of(GensokyoSkinTypes.YAKUMO_YUKAI, () -> NPCRoleTypes.YUKARI, "th075", "th155"),
            of(GensokyoSkinTypes.LILY_WHITE, () -> NPCRoleTypes.LILY_WHITE, "th09"),
            of(GensokyoSkinTypes.REISEN, () -> NPCRoleTypes.REISEN,
                    "th08_short", "th09", "th09_short", "th105", "th105_short"),
            of(GensokyoSkinTypes.KAMISHIRASAWA_KEINE, () -> NPCRoleTypes.KAMISHIRASAWA_KEINE, "hakutaku"),
            of(GensokyoSkinTypes.HUZIWARA_NO_MOKOU, () -> NPCRoleTypes.HUZIWARA_NO_MOKOU, "th145"),
            of(GensokyoSkinTypes.MYSTIA_LORELEI, () -> NPCRoleTypes.MYSTIA_LORELEI, "proprietress"),
            of(GensokyoSkinTypes.WRIGGLE_NIGHTBUG, () -> NPCRoleTypes.WRIGGLE_NIGHTBUG, "no_cape"),
            of(GensokyoSkinTypes.AYA, () -> NPCRoleTypes.AYA, "th095", "th10", "th16", "forbidden_scrollery", "tengu"),
            of(GensokyoSkinTypes.INUBASHIRI_MOMIZI, () -> NPCRoleTypes.INUBASHIRI_MOMIZI, "tengu"),
            of(GensokyoSkinTypes.YASAKA_KANAKO, () -> NPCRoleTypes.YASAKA_KANAKO, "lotus_eaters"),
            of(GensokyoSkinTypes.TENSHI, () -> NPCRoleTypes.TENSHI, "th155"),
            of(GensokyoSkinTypes.HOSHIGUMA_YUGI, () -> NPCRoleTypes.HOSHIGUMA_YUGI, "mmd", "poster", "th175"),
            of(GensokyoSkinTypes.ICHIRIN_UNZAN, () -> NPCRoleTypes.ICHIRIN_UNZAN, "th145"),
            of(GensokyoSkinTypes.HIMEKAIDOU_HATATE, () -> NPCRoleTypes.HIMEKAIDOU_HATATE, "tengu"),
            of(GensokyoSkinTypes.TOYOSATOMIMI_NO_MIKO, () -> NPCRoleTypes.TOYOSATOMIMI_NO_MIKO, "no_cape"),
            of(GensokyoSkinTypes.HUTATSUIWA_MAMIZOU, () -> NPCRoleTypes.HUTATSUIWA_MAMIZOU,
                    "th145", "forbidden_scrollery"),
            of(GensokyoSkinTypes.HECATIA_LAPISLAZULI, () -> NPCRoleTypes.HECATIA_LAPISLAZULI, "earth", "moon"),
            of(GensokyoSkinTypes.WATATSUKI_TOYOHIME, () -> NPCRoleTypes.WATATSUKI_TOYOHIME, "th20")
    );

    private static Definition of(SkinType original, Supplier<NPCRoleType> role, String... styles) {
        var choices = new ArrayList<Choice>();
        choices.add(new Choice(original, "gui.npc.outfit.default"));
        for (String style : styles) {
            var skin = new SkinType(original.getId().withSuffix("_variant_" + style));
            skin.setSlim(original.isSlim());
            choices.add(new Choice(skin, "skin_variant.reverie_dreams." + style));
        }
        return new Definition(role, List.copyOf(choices));
    }

    public static void bootstrapSkins(RegistryProvider<SkinType> skins) {
        for (Definition definition : BUILTINS) {
            for (Choice choice : definition.choices().subList(1, definition.choices().size())) {
                var skin = choice.skin();
                if (skins.containsKey(skin.getId())) {
                    throw new IllegalStateException("Duplicate variant skin " + skin.getId());
                }
                SkinTypes.register(skin);
            }
        }
    }

    public static void bootstrap(RegistryProvider<NPCSkinSet> registry) {
        for (Definition definition : BUILTINS) {
            register(new NPCSkinSet(definition.role().get(), definition.choices()));
        }
    }

    /** Register after the role and its skin types. Registry IDs of roles and default skins may differ. */
    public static NPCSkinSet register(NPCSkinSet set) {
        var id = set.role().getId();
        var sets = BuiltInRegistryProviders.NPC_SKIN_SET;
        if (sets.containsKey(id) || BuiltInRegistryProviders.NPC_ROLE_TYPE.getValue(id) != set.role()) {
            throw new IllegalArgumentException("Duplicate or unregistered outfit owner " + id);
        }
        for (Choice choice : set.choices()) {
            if (BuiltInRegistryProviders.SKIN_TYPE.getValue(choice.skin().getId()) != choice.skin()) {
                throw new IllegalArgumentException("Unregistered outfit " + choice.skin().getId());
            }
        }
        return BuiltInRegistryProviders.registerForBuiltin(sets, id, set);
    }

    public static @Nullable NPCSkinSet forRole(RoleType role) {
        if (!(role instanceof NPCRoleType npcRole) || npcRole.getId() == null) return null;
        var set = BuiltInRegistryProviders.NPC_SKIN_SET.getValue(npcRole.getId());
        return set != null && set.role() == npcRole ? set : null;
    }
}
