package cc.thonly.reverie_dreams.fabric.datagen;

import cc.thonly.reverie_dreams.data.skin.SkinConfig;
import cc.thonly.reverie_dreams.fabric.datagen.generator.AbstractSkinConfigProvider;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import cc.thonly.reverie_dreams.registry.content.skin.GensokyoSkinTypes;
import cc.thonly.reverie_dreams.registry.content.skin.MobSkinTypes;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.core.HolderLookup;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 *
 * 1.21.9+
 *
 **/
public class SkinConfigProvider extends AbstractSkinConfigProvider {

    public SkinConfigProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> future) {
        super(output, future);
    }

    @Override
    public void configured(HolderLookup.Provider provider) {
        this.addConfig(GensokyoSkinTypes.WATATSUKI_YORIHIME, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.MOTOORI_KOSUZU, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.HIEDA_NO_AKYUU, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.OKUNODA_MIYOI, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.MORICHIKA_RINNOSUKE, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.REIMU, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.CYAN_REIMU, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.MARISA, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.RUMIA, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.CIRNO, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.HOAN_MEIRIN, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.PATCHOULI, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.SAKUYA, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.REMILA, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.FLANDRE, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.LETTY_WHITEROCK, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.CHEN, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.ALICE, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.LILY_WHITE, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.LUNASA_PRISMRIVER, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.MERLIN_PRISMRIVER, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.LYRICA_PRISMRIVER, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.RAN, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.YOUMU, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.YOUKI, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.YUYUKO, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.YAKUMO_YUKAI, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.USAMI_RENKO, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.MARIBEL_HEARN, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.MYSTIA_LORELEI, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.WRIGGLE_NIGHTBUG, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.KAMISHIRASAWA_KEINE, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.REISEN, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.ERIN, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.HOURAISAN_KAGUYA, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.HUZIWARA_NO_MOKOU, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.SHIKIEIKI_YAMAXANADU, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.KAZAMI_YUKA, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.AKI_SHIZUHA, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.AKI_MINORIKO, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.KAGIYAMA_HINA, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.INUBASHIRI_MOMIZI, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.KAWASIRO_NITORI, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.AYA, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.KOCHIYA_SANAE, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.YASAKA_KANAKO, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.MORIYA_SUWAKO, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.KISUME, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.KURODANI_YAMAME, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.MIZUHASHI_PARSEE, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.HOSHIGUMA_YUGI, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.KAENBYOU_RIN, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.KOMEIJI_SATORI, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.REIUJI_UTSUH, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.KOMEIJI_KOISHI, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.WHITE_KOMEIJI_KOISHI, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.NAZRIN, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.TATARA_KOGASA, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.KASODANI_KYOUKO, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.MIYAKO_YOSHIKA, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.KAKU_SEIGA, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.SOGA_NO_TOZIKO, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.MONONOBE_NO_FUTO, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.TOYOSATOMIMI_NO_MIKO, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.HOUJUU_NUE, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.HIMEKAIDOU_HATATE, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.HUTATSUIWA_MAMIZOU, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.WAKASAGIHIME, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.SEKIBANKI, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.IMAIZUMI_KAGEROU, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.KIJIN_SEIJIA, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.SUKUNA_SHINMYOUMARU, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.HORIKAWA_RAIKO, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.SEIRAN, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.RINGO, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.DOREMY_SWEET, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.KISIN_SAGUME, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.CLOWNPIECE, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.JUNKO, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.HECATIA_LAPISLAZULI, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.ETERNITY_LARVA, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.SAKUTA_NEMUNO, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.KOMANO_AUNN, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.YATADERA_NARUMI, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.NISHIDA_SATONO, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.TEIREIDA_MAI, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.MATARA_OKINA, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.EBISU_EIKA, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.USHIZAKI_URUMI, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.NIWATARI_KUTAKA, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.KITCHO_YACHIE, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.JOUTOUGU_MAYUMI, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.HANIYASUSHIN_KEIKI, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.KUROKOMA_SAKI, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.GOUTOKUZI_MIKE, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.YAMASHIRO_TAKANE, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.KOMAKUSA_SANNYO, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.TAMATSUKURI_MISUMARU, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.KUDAMAKI_TSUKASA, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.IIZUNAMARU_MEGUMU, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.TENKYU_CHIMATA, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.HIMEMUSHI_MOMOYO, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.SON_BITEN, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.MITSUGASHIRA_ENOKO, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.TENKAJIN_CHIYARI, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.YOMOTSU_HISAMI, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.NIPPAKU_ZANMU, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.CHIRIZUKA_UBAME, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.HOUJU_CHIMI, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.MICHIGAMI_NAREKO, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.YUIMAN_ASAMA, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.WATATSUKI_TOYOHIME, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.IWANAGA_ARIYA, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.WATARI_NINA, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));

        this.addConfig(GensokyoSkinTypes.SUIKA, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.TENSHI, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.STAR, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.SUNNY, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(GensokyoSkinTypes.LUNAR, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));

        this.addConfig(MobSkinTypes.UNDEFINED, new SkinConfig(SkinConfig.ModelType.WIDE, Optional.empty(), Optional.empty()));
        this.addConfig(MobSkinTypes.DEFAULT, new SkinConfig(SkinConfig.ModelType.WIDE, Optional.empty(), Optional.empty()));
        for (var skin : List.of(
                GensokyoSkinTypes.INABA_TEWI, GensokyoSkinTypes.MEDICINE_MELANCHOLY,
                GensokyoSkinTypes.ONOZUKA_KOMACHI, GensokyoSkinTypes.HIJIRI_BYAKUREN,
                GensokyoSkinTypes.ICHIRIN_UNZAN, GensokyoSkinTypes.MIZUHASHI_MURASA,
                GensokyoSkinTypes.TORAMARU_SHOU, GensokyoSkinTypes.TSUKUMO_BENBEN,
                GensokyoSkinTypes.TSUKUMO_YATSUHASHI, GensokyoSkinTypes.PC98_REIMU,
                GensokyoSkinTypes.SINGYOKU, GensokyoSkinTypes.MIMA,
                GensokyoSkinTypes.KIKURI, GensokyoSkinTypes.KONNGARA,
                GensokyoSkinTypes.ELIS, GensokyoSkinTypes.SARIEL,
                GensokyoSkinTypes.PC98_MARISA, GensokyoSkinTypes.RIKA,
                GensokyoSkinTypes.NOROIKO, GensokyoSkinTypes.MEIRA,
                GensokyoSkinTypes.MATENSHI, GensokyoSkinTypes.ELLEN,
                GensokyoSkinTypes.KOTOHIME, GensokyoSkinTypes.KANA_ANABERAL,
                GensokyoSkinTypes.ASAKURA_RIKAKO, GensokyoSkinTypes.KITASHIRAKAWA_CHIYURI,
                GensokyoSkinTypes.OKAZAKI_YUMEMI, GensokyoSkinTypes.RUUKOTO,
                GensokyoSkinTypes.ORANGE, GensokyoSkinTypes.KURUMI,
                GensokyoSkinTypes.ELLY, GensokyoSkinTypes.PC98_YUUKA,
                GensokyoSkinTypes.MUGETSU, GensokyoSkinTypes.GENGETSU,
                GensokyoSkinTypes.SARA, GensokyoSkinTypes.LOUISE,
                GensokyoSkinTypes.PC98_ALICE, GensokyoSkinTypes.YUKI,
                GensokyoSkinTypes.MAI, GensokyoSkinTypes.YUMEKO,
                GensokyoSkinTypes.SHINKI, GensokyoSkinTypes.WA_DEMON,
                GensokyoSkinTypes.HIKARIKO, GensokyoSkinTypes.LUCIA,
                GensokyoSkinTypes.AYANA, GensokyoSkinTypes.DAIYOUSEI,
                GensokyoSkinTypes.KOAKUMA, GensokyoSkinTypes.SATSUKI_RIN,
                GensokyoSkinTypes.LAYLA_PRISMRIVER, GensokyoSkinTypes.NAGAE_IKU,
                GensokyoSkinTypes.UNZAN, GensokyoSkinTypes.HIJIRI_MYOUREN,
                GensokyoSkinTypes.HATA_NO_KOKORO, GensokyoSkinTypes.HATA_NO_KAWAKATSU,
                GensokyoSkinTypes.USAMI_SUMIREKO, GensokyoSkinTypes.IBARAKI_KASEN,
                GensokyoSkinTypes.YORIGAMI_JOON, GensokyoSkinTypes.YORIGAMI_SHION,
                GensokyoSkinTypes.TOUTETSU_YUUMA, GensokyoSkinTypes.MIYADEGUCHI_MIZUCHI,
                GensokyoSkinTypes.REISEN_II, GensokyoSkinTypes.TOKIKO,
                GensokyoSkinTypes.BAIRIN_FAIRY, GensokyoSkinTypes.FORTUNE_TELLER,
                GensokyoSkinTypes.ANXIOUS_VILLAGER, GensokyoSkinTypes.JACKET_GIRL,
                GensokyoSkinTypes.LABEL_GIRL, GensokyoSkinTypes.GO_GIRL,
                GensokyoSkinTypes.HERMIT_GIRL, GensokyoSkinTypes.BEERKO,
                GensokyoSkinTypes.FUTURE_MIKO, GensokyoSkinTypes.SWEEPING_MAID,
                GensokyoSkinTypes.MOONLIGHT_REVIVAL, GensokyoSkinTypes.SHINTO_FANTASY,
                GensokyoSkinTypes.HAKUSAN_ASCETIC, GensokyoSkinTypes.FOURTH_FAIRY)) {
            this.addConfig(skin, new SkinConfig(skin.isSlim() ? SkinConfig.ModelType.SLIM : SkinConfig.ModelType.WIDE,
                    Optional.empty(), Optional.empty()));
        }
        for (var set : BuiltInRegistryProviders.NPC_SKIN_SET) {
            for (var choice : set.choices()) {
                var skin = choice.skin();
                if (skin == set.role().getSkinType()) continue;
                this.addConfig(skin, new SkinConfig(skin.isSlim() ? SkinConfig.ModelType.SLIM : SkinConfig.ModelType.WIDE,
                        Optional.empty(), Optional.empty()));
            }
        }
        for (var skin : MobSkinTypes.HUMAN_VARIANTS) {
            this.addConfig(skin, new SkinConfig(skin.isSlim() ? SkinConfig.ModelType.SLIM : SkinConfig.ModelType.WIDE,
                    Optional.empty(), Optional.empty()));
        }
        this.addConfig(MobSkinTypes.GHOST, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(MobSkinTypes.YOUSEI01, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(MobSkinTypes.YOUSEI02, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(MobSkinTypes.YOUSEI03, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(MobSkinTypes.SUNFLOWER_YOUSEI, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(MobSkinTypes.GOBLIN, new SkinConfig(SkinConfig.ModelType.WIDE, Optional.empty(), Optional.empty()));
        this.addConfig(MobSkinTypes.WATER_ELEMENTAL, new SkinConfig(SkinConfig.ModelType.WIDE, Optional.empty(), Optional.empty()));
        this.addConfig(MobSkinTypes.FIRE_ELEMENTAL, new SkinConfig(SkinConfig.ModelType.WIDE, Optional.empty(), Optional.empty()));
        this.addConfig(MobSkinTypes.ICE_ELEMENTAL, new SkinConfig(SkinConfig.ModelType.WIDE, Optional.empty(), Optional.empty()));
        this.addConfig(MobSkinTypes.RABBIT_UNIT_0, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(MobSkinTypes.RABBIT_UNIT_1, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(MobSkinTypes.RABBIT_UNIT_2, new SkinConfig(SkinConfig.ModelType.SLIM, Optional.empty(), Optional.empty()));
        this.addConfig(MobSkinTypes.ONI_GREEN, new SkinConfig(SkinConfig.ModelType.WIDE, Optional.empty(), Optional.empty()));
        this.addConfig(MobSkinTypes.ONI_ORANGE, new SkinConfig(SkinConfig.ModelType.WIDE, Optional.empty(), Optional.empty()));
        this.addConfig(MobSkinTypes.ONI_RED, new SkinConfig(SkinConfig.ModelType.WIDE, Optional.empty(), Optional.empty()));
    }
}
