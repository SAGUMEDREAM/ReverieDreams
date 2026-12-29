package cc.thonly.reverie_dreams.client.renderer.entity;

import cc.thonly.reverie_dreams.data.skin.SkinType;
import cc.thonly.reverie_dreams.registry.content.skin.GensokyoSkinTypes;
import cc.thonly.reverie_dreams.registry.content.skin.MobSkinTypes;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

import java.util.HashMap;
import java.util.Map;

/** The renderer is recreated on pack reload. Never shadow a character texture with a resident PNG. */
final class NpcSkinTextures {
    private final Map<Identifier, Identifier> missing = new HashMap<>();

    NpcSkinTextures(ResourceManager resources) {
        useIfMissing(resources, MobSkinTypes.HUMAN_RESIDENT_44_WAVY_HAKAMA_WOMAN, GensokyoSkinTypes.WATATSUKI_YORIHIME);
        useIfMissing(resources, MobSkinTypes.HUMAN_RESIDENT_25_SHOULDER_BOOKSHOP, GensokyoSkinTypes.HIMEKAIDOU_HATATE);
        useIfMissing(resources, MobSkinTypes.HUMAN_RESIDENT_32_BLUNT_YELLOW_HAORI, GensokyoSkinTypes.AKI_SHIZUHA);
        useIfMissing(resources, MobSkinTypes.HUMAN_RESIDENT_31_TWINBRAID_FARMER, GensokyoSkinTypes.AKI_MINORIKO);
        useIfMissing(resources, MobSkinTypes.HUMAN_RESIDENT_44_WAVY_HAKAMA_WOMAN,
                GensokyoSkinTypes.PC98_REIMU, GensokyoSkinTypes.OKAZAKI_YUMEMI,
                GensokyoSkinTypes.YUMEKO, GensokyoSkinTypes.IBARAKI_KASEN,
                GensokyoSkinTypes.SHINTO_FANTASY, GensokyoSkinTypes.HAKUSAN_ASCETIC);
        useIfMissing(resources, MobSkinTypes.HUMAN_RESIDENT_40_DRAPED_LONGHAIR,
                GensokyoSkinTypes.SINGYOKU, GensokyoSkinTypes.SARIEL,
                GensokyoSkinTypes.NOROIKO, GensokyoSkinTypes.GENGETSU,
                GensokyoSkinTypes.MAI, GensokyoSkinTypes.SHINKI,
                GensokyoSkinTypes.HATA_NO_KOKORO, GensokyoSkinTypes.YORIGAMI_SHION,
                GensokyoSkinTypes.MIYADEGUCHI_MIZUCHI, GensokyoSkinTypes.JACKET_GIRL,
                GensokyoSkinTypes.MOONLIGHT_REVIVAL);
        useIfMissing(resources, MobSkinTypes.HUMAN_RESIDENT_34_SIDEPONY_HERBALIST,
                GensokyoSkinTypes.MIMA, GensokyoSkinTypes.PC98_YUUKA,
                GensokyoSkinTypes.LUCIA, GensokyoSkinTypes.NAGAE_IKU,
                GensokyoSkinTypes.TOUTETSU_YUUMA, GensokyoSkinTypes.BAIRIN_FAIRY,
                GensokyoSkinTypes.FOURTH_FAIRY);
        useIfMissing(resources, MobSkinTypes.HUMAN_RESIDENT_32_BLUNT_YELLOW_HAORI,
                GensokyoSkinTypes.KIKURI, GensokyoSkinTypes.PC98_MARISA,
                GensokyoSkinTypes.KANA_ANABERAL, GensokyoSkinTypes.ORANGE,
                GensokyoSkinTypes.LOUISE, GensokyoSkinTypes.YUKI,
                GensokyoSkinTypes.HIKARIKO, GensokyoSkinTypes.SATSUKI_RIN,
                GensokyoSkinTypes.HERMIT_GIRL, GensokyoSkinTypes.FUTURE_MIKO);
        useIfMissing(resources, MobSkinTypes.HUMAN_RESIDENT_27_HIGHPONY_COURIER,
                GensokyoSkinTypes.KONNGARA, GensokyoSkinTypes.MEIRA,
                GensokyoSkinTypes.KITASHIRAKAWA_CHIYURI, GensokyoSkinTypes.ELLY,
                GensokyoSkinTypes.SARA, GensokyoSkinTypes.WA_DEMON,
                GensokyoSkinTypes.REISEN_II);
        useIfMissing(resources, MobSkinTypes.HUMAN_RESIDENT_15_BRAIDED_GIRL,
                GensokyoSkinTypes.ELIS, GensokyoSkinTypes.ELLEN,
                GensokyoSkinTypes.KURUMI, GensokyoSkinTypes.PC98_ALICE,
                GensokyoSkinTypes.DAIYOUSEI, GensokyoSkinTypes.LAYLA_PRISMRIVER,
                GensokyoSkinTypes.LABEL_GIRL, GensokyoSkinTypes.GO_GIRL);
        useIfMissing(resources, MobSkinTypes.HUMAN_RESIDENT_17_HEADBAND_CARPENTER,
                GensokyoSkinTypes.RIKA);
        useIfMissing(resources, MobSkinTypes.HUMAN_RESIDENT_02_YOUNG_WOMAN,
                GensokyoSkinTypes.MATENSHI);
        useIfMissing(resources, MobSkinTypes.HUMAN_RESIDENT_43_DOUBLEBUN_APRON,
                GensokyoSkinTypes.KOTOHIME, GensokyoSkinTypes.RUUKOTO,
                GensokyoSkinTypes.SWEEPING_MAID);
        useIfMissing(resources, MobSkinTypes.HUMAN_RESIDENT_35_MIDDLEPART_SCRIBE,
                GensokyoSkinTypes.ASAKURA_RIKAKO, GensokyoSkinTypes.AYANA);
        useIfMissing(resources, MobSkinTypes.HUMAN_RESIDENT_28_COIL_TEAHOUSE,
                GensokyoSkinTypes.MUGETSU, GensokyoSkinTypes.BEERKO);
        useIfMissing(resources, MobSkinTypes.HUMAN_RESIDENT_25_SHOULDER_BOOKSHOP,
                GensokyoSkinTypes.KOAKUMA, GensokyoSkinTypes.USAMI_SUMIREKO,
                GensokyoSkinTypes.TOKIKO);
        useIfMissing(resources, MobSkinTypes.HUMAN_03,
                GensokyoSkinTypes.UNZAN);
        useIfMissing(resources, MobSkinTypes.HUMAN_RESIDENT_23_BALD_ELDER_FARMER,
                GensokyoSkinTypes.HIJIRI_MYOUREN);
        useIfMissing(resources, MobSkinTypes.HUMAN_RESIDENT_09_SCRIBE_MAN,
                GensokyoSkinTypes.HATA_NO_KAWAKATSU, GensokyoSkinTypes.FORTUNE_TELLER);
        useIfMissing(resources, MobSkinTypes.HUMAN_RESIDENT_37_WAIST_BRAID_MERCHANT,
                GensokyoSkinTypes.YORIGAMI_JOON);
        useIfMissing(resources, MobSkinTypes.HUMAN_RESIDENT_13_BEARDED_ELDER_MAN,
                GensokyoSkinTypes.ANXIOUS_VILLAGER);
    }

    private void useIfMissing(ResourceManager resources, SkinType resident, SkinType... characters) {
        for (SkinType character : characters) {
            Identifier id = character.getTexture();
            if (resources.getResource(new ClientAsset.ResourceTexture(id).texturePath()).isEmpty()) {
                missing.put(id, resident.getTexture());
            }
        }
    }

    Identifier resolve(Identifier texture) {
        return missing.getOrDefault(texture, texture);
    }
}
