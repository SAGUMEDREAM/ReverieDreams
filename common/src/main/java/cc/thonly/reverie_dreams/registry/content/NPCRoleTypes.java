package cc.thonly.reverie_dreams.registry.content;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.data.npc.NPCRoleType;
import cc.thonly.reverie_dreams.registry.BuiltInRegistryProviders;
import cc.thonly.reverie_dreams.registry.content.skin.GensokyoSkinTypes;
import cc.thonly.reverie_dreams.registry.impl.RegistryProvider;
import net.minecraft.resources.Identifier;

@SuppressWarnings("SpellCheckingInspection")
public class NPCRoleTypes {
    // 官方漫画、小说登场角色
    public static final NPCRoleType WATATSUKI_YORIHIME = registerRole(new NPCRoleType(ReverieDreams.id("watatsuki_yorihime"), GensokyoSkinTypes.WATATSUKI_YORIHIME));
    public static final NPCRoleType MOTOORI_KOSUZU = registerRole(new NPCRoleType(ReverieDreams.id("motoori_kosuzu"), GensokyoSkinTypes.MOTOORI_KOSUZU));
    public static final NPCRoleType HIEDA_NO_AKYUU = registerRole(new NPCRoleType(ReverieDreams.id("hieda_no_akyuu"), GensokyoSkinTypes.HIEDA_NO_AKYUU));
    public static final NPCRoleType OKUNODA_MIYOI = registerRole(new NPCRoleType(ReverieDreams.id("okunoda_miyoi"), GensokyoSkinTypes.OKUNODA_MIYOI));
    public static final NPCRoleType MORICHIKA_RINNOSUKE = registerRole(new NPCRoleType(ReverieDreams.id("morichika_rinnosuke"), GensokyoSkinTypes.MORICHIKA_RINNOSUKE));
    // 主角组
    public static final NPCRoleType REIMU = registerRole(new NPCRoleType(ReverieDreams.id("reimu"), GensokyoSkinTypes.REIMU));
    public static final NPCRoleType CYAN_REIMU = registerRole(new NPCRoleType(ReverieDreams.id("cyan_reimu"), GensokyoSkinTypes.CYAN_REIMU));
    public static final NPCRoleType MARISA = registerRole(new NPCRoleType(ReverieDreams.id("marisa"), GensokyoSkinTypes.MARISA));

    // 红魔乡
    public static final NPCRoleType RUMIA = registerRole(new NPCRoleType(ReverieDreams.id("rumia"), GensokyoSkinTypes.RUMIA));
    public static final NPCRoleType CIRNO = registerRole(new NPCRoleType(ReverieDreams.id("cirno"), GensokyoSkinTypes.CIRNO));
    public static final NPCRoleType MEIRIN = registerRole(new NPCRoleType(ReverieDreams.id("meirin"), GensokyoSkinTypes.HOAN_MEIRIN));
    public static final NPCRoleType PATCHOULI = registerRole(new NPCRoleType(ReverieDreams.id("patchouli"), GensokyoSkinTypes.PATCHOULI));
    public static final NPCRoleType SAKUYA = registerRole(new NPCRoleType(ReverieDreams.id("sakuya"), GensokyoSkinTypes.SAKUYA));
    public static final NPCRoleType REMILIA = registerRole(new NPCRoleType(ReverieDreams.id("remilia"), GensokyoSkinTypes.REMILA));
    public static final NPCRoleType FLANDRE = registerRole(new NPCRoleType(ReverieDreams.id("flandre"), GensokyoSkinTypes.FLANDRE));

    // 妖妖梦
    public static final NPCRoleType LETTY_WHITEROCK = registerRole(new NPCRoleType(ReverieDreams.id("letty_whiterock"), GensokyoSkinTypes.LETTY_WHITEROCK));
    public static final NPCRoleType CHEN = registerRole(new NPCRoleType(ReverieDreams.id("chen"), GensokyoSkinTypes.CHEN));
    public static final NPCRoleType ALICE = registerRole(new NPCRoleType(ReverieDreams.id("alice"), GensokyoSkinTypes.ALICE));
    public static final NPCRoleType LILY_WHITE = registerRole(new NPCRoleType(ReverieDreams.id("lily_white"), GensokyoSkinTypes.LILY_WHITE));
    public static final NPCRoleType LUNASA_PRISMRIVER = registerRole(new NPCRoleType(ReverieDreams.id("lunasa_prismriver"), GensokyoSkinTypes.LUNASA_PRISMRIVER));
    public static final NPCRoleType MERLIN_PRISMRIVER = registerRole(new NPCRoleType(ReverieDreams.id("merlin_prismriver"), GensokyoSkinTypes.MERLIN_PRISMRIVER));
    public static final NPCRoleType LYRICA_PRISMRIVER = registerRole(new NPCRoleType(ReverieDreams.id("lyrica_prismriver"), GensokyoSkinTypes.LYRICA_PRISMRIVER));
    public static final NPCRoleType RAN = registerRole(new NPCRoleType(ReverieDreams.id("ran"), GensokyoSkinTypes.RAN));
    public static final NPCRoleType YOUMU = registerRole(new NPCRoleType(ReverieDreams.id("youmu"), GensokyoSkinTypes.YOUMU));
    public static final NPCRoleType YUYUKO = registerRole(new NPCRoleType(ReverieDreams.id("yuyuko"), GensokyoSkinTypes.YUYUKO));
    public static final NPCRoleType YUKARI = registerRole(new NPCRoleType(ReverieDreams.id("yakumo_yukai"), GensokyoSkinTypes.YAKUMO_YUKAI));

    // 永夜抄
    public static final NPCRoleType INABA_TEWI = registerRole(new NPCRoleType(ReverieDreams.id("inaba_tewi"), GensokyoSkinTypes.INABA_TEWI));
    public static final NPCRoleType MYSTIA_LORELEI = registerRole(new NPCRoleType(ReverieDreams.id("mystia_lorelei"), GensokyoSkinTypes.MYSTIA_LORELEI));
    public static final NPCRoleType WRIGGLE_NIGHTBUG = registerRole(new NPCRoleType(ReverieDreams.id("wriggle_nightbug"), GensokyoSkinTypes.WRIGGLE_NIGHTBUG));
    public static final NPCRoleType KAMISHIRASAWA_KEINE = registerRole(new NPCRoleType(ReverieDreams.id("kamishirasawa_keine"), GensokyoSkinTypes.KAMISHIRASAWA_KEINE));
    public static final NPCRoleType REISEN = registerRole(new NPCRoleType(ReverieDreams.id("reisen"), GensokyoSkinTypes.REISEN));
    public static final NPCRoleType ERIN = registerRole(new NPCRoleType(ReverieDreams.id("erin"), GensokyoSkinTypes.ERIN));
    public static final NPCRoleType HOURAISAN_KAGUYA = registerRole(new NPCRoleType(ReverieDreams.id("houraisan_kaguya"), GensokyoSkinTypes.HOURAISAN_KAGUYA));
    public static final NPCRoleType HUZIWARA_NO_MOKOU = registerRole(new NPCRoleType(ReverieDreams.id("huziwara_no_mokou"), GensokyoSkinTypes.HUZIWARA_NO_MOKOU));

    // 花映塚
    public static final NPCRoleType SHIKIEIKI_YAMAXANADU = registerRole(new NPCRoleType(ReverieDreams.id("shikieiki_yamaxanadu"), GensokyoSkinTypes.SHIKIEIKI_YAMAXANADU));
    public static final NPCRoleType KAZAMI_YUKA = registerRole(new NPCRoleType(ReverieDreams.id("kazami_yuka"), GensokyoSkinTypes.KAZAMI_YUKA));
    public static final NPCRoleType MEDICINE_MELANCHOLY = registerRole(new NPCRoleType(ReverieDreams.id("medicine_melancholy"), GensokyoSkinTypes.MEDICINE_MELANCHOLY));
    public static final NPCRoleType ONOZUKA_KOMACHI = registerRole(new NPCRoleType(ReverieDreams.id("onozuka_komachi"), GensokyoSkinTypes.ONOZUKA_KOMACHI));

    // 风神录
    public static final NPCRoleType AKI_SHIZUHA = registerRole(new NPCRoleType(ReverieDreams.id("aki_shizuha"), GensokyoSkinTypes.AKI_SHIZUHA));
    public static final NPCRoleType AKI_MINORIKO = registerRole(new NPCRoleType(ReverieDreams.id("aki_minoriko"), GensokyoSkinTypes.AKI_MINORIKO));
    public static final NPCRoleType KAGIYAMA_HINA = registerRole(new NPCRoleType(ReverieDreams.id("kagiyama_hina"), GensokyoSkinTypes.KAGIYAMA_HINA));
    public static final NPCRoleType INUBASHIRI_MOMIZI = registerRole(new NPCRoleType(ReverieDreams.id("inubashiri_momizi"), GensokyoSkinTypes.INUBASHIRI_MOMIZI));
    public static final NPCRoleType KAWASIRO_NITORI = registerRole(new NPCRoleType(ReverieDreams.id("kawasiro_nitori"), GensokyoSkinTypes.KAWASIRO_NITORI));
    public static final NPCRoleType AYA = registerRole(new NPCRoleType(ReverieDreams.id("aya"), GensokyoSkinTypes.AYA));
    public static final NPCRoleType KOCHIYA_SANAE = registerRole(new NPCRoleType(ReverieDreams.id("kochiuya_sanae"), GensokyoSkinTypes.KOCHIYA_SANAE));
    public static final NPCRoleType YASAKA_KANAKO = registerRole(new NPCRoleType(ReverieDreams.id("yasaka_kanako"), GensokyoSkinTypes.YASAKA_KANAKO));
    public static final NPCRoleType MORIYA_SUWAKO = registerRole(new NPCRoleType(ReverieDreams.id("moriya_suwako"), GensokyoSkinTypes.MORIYA_SUWAKO));

    // 地灵殿
    public static final NPCRoleType KISUME = registerRole(new NPCRoleType(ReverieDreams.id("kisume"), GensokyoSkinTypes.KISUME));
    public static final NPCRoleType KURODANI_YAMAME = registerRole(new NPCRoleType(ReverieDreams.id("kurodani_yamame"), GensokyoSkinTypes.KURODANI_YAMAME));
    public static final NPCRoleType MIZUHASHI_PARSEE = registerRole(new NPCRoleType(ReverieDreams.id("mizuhashi_parsee"), GensokyoSkinTypes.MIZUHASHI_PARSEE));
    public static final NPCRoleType HOSHIGUMA_YUGI = registerRole(new NPCRoleType(ReverieDreams.id("hoshiguma_yugi"), GensokyoSkinTypes.HOSHIGUMA_YUGI));
    public static final NPCRoleType KAENBYOU_RIN = registerRole(new NPCRoleType(ReverieDreams.id("kaenbyou_rin"), GensokyoSkinTypes.KAENBYOU_RIN));
    public static final NPCRoleType KOMEIJI_SATORI = registerRole(new NPCRoleType(ReverieDreams.id("komeiji_satori"), GensokyoSkinTypes.KOMEIJI_SATORI));
    public static final NPCRoleType REIUJI_UTSUH = registerRole(new NPCRoleType(ReverieDreams.id("reiuji_utsuh"), GensokyoSkinTypes.REIUJI_UTSUH));
    public static final NPCRoleType KOMEIJI_KOISHI = registerRole(new NPCRoleType(ReverieDreams.id("komeiji_koishi"), GensokyoSkinTypes.KOMEIJI_KOISHI));
    public static final NPCRoleType WHITE_KOMEIJI_KOISHI = registerRole(new NPCRoleType(ReverieDreams.id("white_komeiji_koishi"), GensokyoSkinTypes.WHITE_KOMEIJI_KOISHI));

    // 星莲船
    public static final NPCRoleType HIJIRI_BYAKUREN = registerRole(new NPCRoleType(ReverieDreams.id("hijiri_byakuren"), GensokyoSkinTypes.HIJIRI_BYAKUREN));
    public static final NPCRoleType ICHIRIN_UNZAN = registerRole(new NPCRoleType(ReverieDreams.id("ichirin_unzan"), GensokyoSkinTypes.ICHIRIN_UNZAN));
    public static final NPCRoleType MIZUHASHI_MURASA = registerRole(new NPCRoleType(ReverieDreams.id("mizuhashi_murasa"), GensokyoSkinTypes.MIZUHASHI_MURASA));
    public static final NPCRoleType TORAMARU_SHOU = registerRole(new NPCRoleType(ReverieDreams.id("toramaru_shou"), GensokyoSkinTypes.TORAMARU_SHOU));
    public static final NPCRoleType NAZRIN = registerRole(new NPCRoleType(ReverieDreams.id("nazrin"), GensokyoSkinTypes.NAZRIN));
    public static final NPCRoleType TATARA_KOGASA = registerRole(new NPCRoleType(ReverieDreams.id("tatara_kogasa"), GensokyoSkinTypes.TATARA_KOGASA));
    public static final NPCRoleType HOUJUU_NUE = registerRole(new NPCRoleType(ReverieDreams.id("houjuu_nue"), GensokyoSkinTypes.HOUJUU_NUE));

    // 文花帖 DS
    public static final NPCRoleType HIMEKAIDOU_HATATE = registerRole(new NPCRoleType(ReverieDreams.id("himekaidou_hatate"), GensokyoSkinTypes.HIMEKAIDOU_HATATE));

    // 神灵庙
    public static final NPCRoleType KASODANI_KYOUKO = registerRole(new NPCRoleType(ReverieDreams.id("kasodani_kyouko"), GensokyoSkinTypes.KASODANI_KYOUKO));
    public static final NPCRoleType MIYAKO_YOSHIKA = registerRole(new NPCRoleType(ReverieDreams.id("miyako_yoshika"), GensokyoSkinTypes.MIYAKO_YOSHIKA));
    public static final NPCRoleType KAKU_SEIGA = registerRole(new NPCRoleType(ReverieDreams.id("kaku_seiga"), GensokyoSkinTypes.KAKU_SEIGA));
    public static final NPCRoleType SOGA_NO_TOZIKO = registerRole(new NPCRoleType(ReverieDreams.id("soga_no_toziko"), GensokyoSkinTypes.SOGA_NO_TOZIKO));
    public static final NPCRoleType MONONOBE_NO_FUTO = registerRole(new NPCRoleType(ReverieDreams.id("mononobe_no_futo"), GensokyoSkinTypes.MONONOBE_NO_FUTO));
    public static final NPCRoleType TOYOSATOMIMI_NO_MIKO = registerRole(new NPCRoleType(ReverieDreams.id("toyosatomimi_no_miko"), GensokyoSkinTypes.TOYOSATOMIMI_NO_MIKO));
    public static final NPCRoleType HUTATSUIWA_MAMIZOU = registerRole(new NPCRoleType(ReverieDreams.id("hutatsuiwa_mamizou"), GensokyoSkinTypes.HUTATSUIWA_MAMIZOU));

    // 辉针城
    public static final NPCRoleType WAKASAGIHIME = registerRole(new NPCRoleType(ReverieDreams.id("wakasagihime"), GensokyoSkinTypes.WAKASAGIHIME));
    public static final NPCRoleType SEKIBANKI = registerRole(new NPCRoleType(ReverieDreams.id("sekibanki"), GensokyoSkinTypes.SEKIBANKI));
    public static final NPCRoleType IMAIZUMI_KAGEROU = registerRole(new NPCRoleType(ReverieDreams.id("imaizumi_kagerou"), GensokyoSkinTypes.IMAIZUMI_KAGEROU));
    public static final NPCRoleType KIJIN_SEIJIA = registerRole(new NPCRoleType(ReverieDreams.id("kijin_seijia"), GensokyoSkinTypes.KIJIN_SEIJIA));
    public static final NPCRoleType TSUKUMO_BENBEN = registerRole(new NPCRoleType(ReverieDreams.id("tsukumo_benben"), GensokyoSkinTypes.TSUKUMO_BENBEN));
    public static final NPCRoleType TSUKUMO_YATSUHASHI = registerRole(new NPCRoleType(ReverieDreams.id("tsukumo_yatsuhashi"), GensokyoSkinTypes.TSUKUMO_YATSUHASHI));
    public static final NPCRoleType SUKUNA_SHINMYOUMARU = registerRole(new NPCRoleType(ReverieDreams.id("sukuna_shinmyoumaru"), GensokyoSkinTypes.SUKUNA_SHINMYOUMARU));
    public static final NPCRoleType HORIKAWA_RAIKO = registerRole(new NPCRoleType(ReverieDreams.id("horikawa_raiko"), GensokyoSkinTypes.HORIKAWA_RAIKO));

    // 绀珠传
    public static final NPCRoleType SEIRAN = registerRole(new NPCRoleType(ReverieDreams.id("seiran"), GensokyoSkinTypes.SEIRAN));
    public static final NPCRoleType RINGO = registerRole(new NPCRoleType(ReverieDreams.id("ringo"), GensokyoSkinTypes.RINGO));
    public static final NPCRoleType DOREMY_SWEET = registerRole(new NPCRoleType(ReverieDreams.id("doremy_sweet"), GensokyoSkinTypes.DOREMY_SWEET));
    public static final NPCRoleType KISIN_SAGUME = registerRole(new NPCRoleType(ReverieDreams.id("kisin_sagume"), GensokyoSkinTypes.KISIN_SAGUME));
    public static final NPCRoleType CLOWNPIECE = registerRole(new NPCRoleType(ReverieDreams.id("clownpiece"), GensokyoSkinTypes.CLOWNPIECE));
    public static final NPCRoleType JUNKO = registerRole(new NPCRoleType(ReverieDreams.id("junko"), GensokyoSkinTypes.JUNKO));
    public static final NPCRoleType HECATIA_LAPISLAZULI = registerRole(new NPCRoleType(ReverieDreams.id("hecatia_lapislazuli"), GensokyoSkinTypes.HECATIA_LAPISLAZULI));

    // 天空璋
    public static final NPCRoleType ETERNITY_LARVA = registerRole(new NPCRoleType(ReverieDreams.id("eternity_larva"), GensokyoSkinTypes.ETERNITY_LARVA));
    public static final NPCRoleType SAKUTA_NEMUNO = registerRole(new NPCRoleType(ReverieDreams.id("sakata_nemuno"), GensokyoSkinTypes.SAKUTA_NEMUNO));
    public static final NPCRoleType KOMANO_AUNN = registerRole(new NPCRoleType(ReverieDreams.id("komano_aunn"), GensokyoSkinTypes.KOMANO_AUNN));
    public static final NPCRoleType YATADERA_NARUMI = registerRole(new NPCRoleType(ReverieDreams.id("yatadera_narumi"), GensokyoSkinTypes.YATADERA_NARUMI));
    public static final NPCRoleType NISHIDA_SATONO = registerRole(new NPCRoleType(ReverieDreams.id("nishida_satono"), GensokyoSkinTypes.NISHIDA_SATONO));
    public static final NPCRoleType TEIREIDA_MAI = registerRole(new NPCRoleType(ReverieDreams.id("teireida_mai"), GensokyoSkinTypes.TEIREIDA_MAI));
    public static final NPCRoleType MATARA_OKINA = registerRole(new NPCRoleType(ReverieDreams.id("matara_okina"), GensokyoSkinTypes.MATARA_OKINA));

    // 鬼形兽
    public static final NPCRoleType EBISU_EIKA = registerRole(new NPCRoleType(ReverieDreams.id("ebisu_eika"), GensokyoSkinTypes.EBISU_EIKA));
    public static final NPCRoleType USHIZAKI_URUMI = registerRole(new NPCRoleType(ReverieDreams.id("ushizaki_urumi"), GensokyoSkinTypes.USHIZAKI_URUMI));
    public static final NPCRoleType NIWATARI_KUTAKA = registerRole(new NPCRoleType(ReverieDreams.id("niwatari_kutaka"), GensokyoSkinTypes.NIWATARI_KUTAKA));
    public static final NPCRoleType KITCHO_YACHIE = registerRole(new NPCRoleType(ReverieDreams.id("kitcho_yachie"), GensokyoSkinTypes.KITCHO_YACHIE));
    public static final NPCRoleType JOUTOUGU_MAYUMI = registerRole(new NPCRoleType(ReverieDreams.id("joutougu_mayumi"), GensokyoSkinTypes.JOUTOUGU_MAYUMI));
    public static final NPCRoleType HANIYASUSHIN_KEIKI = registerRole(new NPCRoleType(ReverieDreams.id("haniyasushin_keiki"), GensokyoSkinTypes.HANIYASUSHIN_KEIKI));
    public static final NPCRoleType KUROKOMA_SAKI = registerRole(new NPCRoleType(ReverieDreams.id("kurokoma_saki"), GensokyoSkinTypes.KUROKOMA_SAKI));

    // 虹龙洞
    public static final NPCRoleType GOUTOKUZI_MIKE = registerRole(new NPCRoleType(ReverieDreams.id("goutokuzi_mike"), GensokyoSkinTypes.GOUTOKUZI_MIKE));
    public static final NPCRoleType YAMASHIRO_TAKANE = registerRole(new NPCRoleType(ReverieDreams.id("yamashiro_takane"), GensokyoSkinTypes.YAMASHIRO_TAKANE));
    public static final NPCRoleType KOMAKUSA_SANNYO = registerRole(new NPCRoleType(ReverieDreams.id("komakusa_sannyo"), GensokyoSkinTypes.KOMAKUSA_SANNYO));
    public static final NPCRoleType TAMATSUKURI_MISUMARU = registerRole(new NPCRoleType(ReverieDreams.id("tamatsukuri_misumaru"), GensokyoSkinTypes.TAMATSUKURI_MISUMARU));
    public static final NPCRoleType KUDAMAKI_TSUKASA = registerRole(new NPCRoleType(ReverieDreams.id("kudamaki_tsukasa"), GensokyoSkinTypes.KUDAMAKI_TSUKASA));
    public static final NPCRoleType IIZUNAMARU_MEGUMU = registerRole(new NPCRoleType(ReverieDreams.id("iizunamaru_megumu"), GensokyoSkinTypes.IIZUNAMARU_MEGUMU));
    public static final NPCRoleType TENKYU_CHIMATA = registerRole(new NPCRoleType(ReverieDreams.id("tenkyu_chimata"), GensokyoSkinTypes.TENKYU_CHIMATA));
    public static final NPCRoleType HIMEMUSHI_MOMOYO = registerRole(new NPCRoleType(ReverieDreams.id("himemushi_momoyo"), GensokyoSkinTypes.HIMEMUSHI_MOMOYO));

    // 兽王园
    public static final NPCRoleType SON_BITEN = registerRole(new NPCRoleType(ReverieDreams.id("son_biten"), GensokyoSkinTypes.SON_BITEN));
    public static final NPCRoleType MITSUGASHIRA_ENOKO = registerRole(new NPCRoleType(ReverieDreams.id("mitsugashira_enoko"), GensokyoSkinTypes.MITSUGASHIRA_ENOKO));
    public static final NPCRoleType TENKAJIN_CHIYARI = registerRole(new NPCRoleType(ReverieDreams.id("tenkajin_chiyari"), GensokyoSkinTypes.TENKAJIN_CHIYARI));
    public static final NPCRoleType YOMOTSU_HISAMI = registerRole(new NPCRoleType(ReverieDreams.id("yomotsu_hisami"), GensokyoSkinTypes.YOMOTSU_HISAMI));
    public static final NPCRoleType NIPPAKU_ZANMU = registerRole(new NPCRoleType(ReverieDreams.id("nippaku_zanmu"), GensokyoSkinTypes.NIPPAKU_ZANMU));

    // 锦上京
    public static final NPCRoleType CHIRIZUKA_UBAME = registerRole(new NPCRoleType(ReverieDreams.id("chirizuka_ubame"), GensokyoSkinTypes.CHIRIZUKA_UBAME));
    public static final NPCRoleType HOUJU_CHIMI = registerRole(new NPCRoleType(ReverieDreams.id("houju_chimi"), GensokyoSkinTypes.HOUJU_CHIMI));
    public static final NPCRoleType MICHIGAMI_NAREKO = registerRole(new NPCRoleType(ReverieDreams.id("michigami_nareko"), GensokyoSkinTypes.MICHIGAMI_NAREKO));
    public static final NPCRoleType YUIMAN_ASAMA = registerRole(new NPCRoleType(ReverieDreams.id("yuiman_asama"), GensokyoSkinTypes.YUIMAN_ASAMA));
    public static final NPCRoleType WATATSUKI_TOYOHIME = registerRole(new NPCRoleType(ReverieDreams.id("watatsuki_toyohime"), GensokyoSkinTypes.WATATSUKI_TOYOHIME));
    public static final NPCRoleType IWANAGA_ARIYA = registerRole(new NPCRoleType(ReverieDreams.id("iwanaga_ariya"), GensokyoSkinTypes.IWANAGA_ARIYA));
    public static final NPCRoleType WATARI_NINA = registerRole(new NPCRoleType(ReverieDreams.id("watari_nina"), GensokyoSkinTypes.WATARI_NINA));

    // 三月精
    public static final NPCRoleType STAR = registerRole(new NPCRoleType(ReverieDreams.id("star"), GensokyoSkinTypes.STAR));
    public static final NPCRoleType LUNAR = registerRole(new NPCRoleType(ReverieDreams.id("lunar"), GensokyoSkinTypes.LUNAR));
    public static final NPCRoleType SUNNY = registerRole(new NPCRoleType(ReverieDreams.id("sunny"), GensokyoSkinTypes.SUNNY));

    // 秘封
    public static final NPCRoleType USAMI_RENKO = registerRole(new NPCRoleType(ReverieDreams.id("usami_renko"), GensokyoSkinTypes.USAMI_RENKO));
    public static final NPCRoleType MARIBEL_HEARN = registerRole(new NPCRoleType(ReverieDreams.id("maribel_hearn"), GensokyoSkinTypes.MARIBEL_HEARN));

    // 黄昏边境
    public static final NPCRoleType SUIKA = registerRole(new NPCRoleType(ReverieDreams.id("suika"), GensokyoSkinTypes.SUIKA));
    public static final NPCRoleType TENSHI = registerRole(new NPCRoleType(ReverieDreams.id("tenshi"), GensokyoSkinTypes.TENSHI));

    // 灵异传
    public static final NPCRoleType PC98_REIMU = registerRole(new NPCRoleType(ReverieDreams.id("pc98_reimu"), GensokyoSkinTypes.PC98_REIMU));
    public static final NPCRoleType SINGYOKU = registerRole(new NPCRoleType(ReverieDreams.id("singyoku"), GensokyoSkinTypes.SINGYOKU));
    public static final NPCRoleType MIMA = registerRole(new NPCRoleType(ReverieDreams.id("mima"), GensokyoSkinTypes.MIMA));
    public static final NPCRoleType KIKURI = registerRole(new NPCRoleType(ReverieDreams.id("kikuri"), GensokyoSkinTypes.KIKURI));
    public static final NPCRoleType KONNGARA = registerRole(new NPCRoleType(ReverieDreams.id("konngara"), GensokyoSkinTypes.KONNGARA));
    public static final NPCRoleType ELIS = registerRole(new NPCRoleType(ReverieDreams.id("elis"), GensokyoSkinTypes.ELIS));
    public static final NPCRoleType SARIEL = registerRole(new NPCRoleType(ReverieDreams.id("sariel"), GensokyoSkinTypes.SARIEL));

    // 封魔录
    public static final NPCRoleType PC98_MARISA = registerRole(new NPCRoleType(ReverieDreams.id("pc98_marisa"), GensokyoSkinTypes.PC98_MARISA));
    public static final NPCRoleType RIKA = registerRole(new NPCRoleType(ReverieDreams.id("rika"), GensokyoSkinTypes.RIKA));
    public static final NPCRoleType NOROIKO = registerRole(new NPCRoleType(ReverieDreams.id("noroiko"), GensokyoSkinTypes.NOROIKO));
    public static final NPCRoleType MEIRA = registerRole(new NPCRoleType(ReverieDreams.id("meira"), GensokyoSkinTypes.MEIRA));
    public static final NPCRoleType MATENSHI = registerRole(new NPCRoleType(ReverieDreams.id("matenshi"), GensokyoSkinTypes.MATENSHI));

    // 梦时空
    public static final NPCRoleType ELLEN = registerRole(new NPCRoleType(ReverieDreams.id("ellen"), GensokyoSkinTypes.ELLEN));
    public static final NPCRoleType KOTOHIME = registerRole(new NPCRoleType(ReverieDreams.id("kotohime"), GensokyoSkinTypes.KOTOHIME));
    public static final NPCRoleType KANA_ANABERAL = registerRole(new NPCRoleType(ReverieDreams.id("kana_anaberal"), GensokyoSkinTypes.KANA_ANABERAL));
    public static final NPCRoleType ASAKURA_RIKAKO = registerRole(new NPCRoleType(ReverieDreams.id("asakura_rikako"), GensokyoSkinTypes.ASAKURA_RIKAKO));
    public static final NPCRoleType KITASHIRAKAWA_CHIYURI = registerRole(new NPCRoleType(ReverieDreams.id("kitashirakawa_chiyuri"), GensokyoSkinTypes.KITASHIRAKAWA_CHIYURI));
    public static final NPCRoleType OKAZAKI_YUMEMI = registerRole(new NPCRoleType(ReverieDreams.id("okazaki_yumemi"), GensokyoSkinTypes.OKAZAKI_YUMEMI));
    public static final NPCRoleType RUUKOTO = registerRole(new NPCRoleType(ReverieDreams.id("ruukoto"), GensokyoSkinTypes.RUUKOTO));

    // 幻想乡（旧作）
    public static final NPCRoleType ORANGE = registerRole(new NPCRoleType(ReverieDreams.id("orange"), GensokyoSkinTypes.ORANGE));
    public static final NPCRoleType KURUMI = registerRole(new NPCRoleType(ReverieDreams.id("kurumi"), GensokyoSkinTypes.KURUMI));
    public static final NPCRoleType ELLY = registerRole(new NPCRoleType(ReverieDreams.id("elly"), GensokyoSkinTypes.ELLY));
    public static final NPCRoleType PC98_YUUKA = registerRole(new NPCRoleType(ReverieDreams.id("pc98_yuuka"), GensokyoSkinTypes.PC98_YUUKA));
    public static final NPCRoleType MUGETSU = registerRole(new NPCRoleType(ReverieDreams.id("mugetsu"), GensokyoSkinTypes.MUGETSU));
    public static final NPCRoleType GENGETSU = registerRole(new NPCRoleType(ReverieDreams.id("gengetsu"), GensokyoSkinTypes.GENGETSU));

    // 怪绮谈
    public static final NPCRoleType SARA = registerRole(new NPCRoleType(ReverieDreams.id("sara"), GensokyoSkinTypes.SARA));
    public static final NPCRoleType LOUISE = registerRole(new NPCRoleType(ReverieDreams.id("louise"), GensokyoSkinTypes.LOUISE));
    public static final NPCRoleType PC98_ALICE = registerRole(new NPCRoleType(ReverieDreams.id("pc98_alice"), GensokyoSkinTypes.PC98_ALICE));
    public static final NPCRoleType YUKI = registerRole(new NPCRoleType(ReverieDreams.id("yuki"), GensokyoSkinTypes.YUKI));
    public static final NPCRoleType MAI = registerRole(new NPCRoleType(ReverieDreams.id("mai"), GensokyoSkinTypes.MAI));
    public static final NPCRoleType YUMEKO = registerRole(new NPCRoleType(ReverieDreams.id("yumeko"), GensokyoSkinTypes.YUMEKO));
    public static final NPCRoleType SHINKI = registerRole(new NPCRoleType(ReverieDreams.id("shinki"), GensokyoSkinTypes.SHINKI));
    public static final NPCRoleType WA_DEMON = registerRole(new NPCRoleType(ReverieDreams.id("wa_demon"), GensokyoSkinTypes.WA_DEMON));
    public static final NPCRoleType HIKARIKO = registerRole(new NPCRoleType(ReverieDreams.id("hikariko"), GensokyoSkinTypes.HIKARIKO));
    public static final NPCRoleType LUCIA = registerRole(new NPCRoleType(ReverieDreams.id("lucia"), GensokyoSkinTypes.LUCIA));
    public static final NPCRoleType AYANA = registerRole(new NPCRoleType(ReverieDreams.id("ayana"), GensokyoSkinTypes.AYANA));

    // 红魔乡
    public static final NPCRoleType DAIYOUSEI = registerRole(new NPCRoleType(ReverieDreams.id("daiyousei"), GensokyoSkinTypes.DAIYOUSEI));
    public static final NPCRoleType KOAKUMA = registerRole(new NPCRoleType(ReverieDreams.id("koakuma"), GensokyoSkinTypes.KOAKUMA));
    public static final NPCRoleType SATSUKI_RIN = registerRole(new NPCRoleType(ReverieDreams.id("satsuki_rin"), GensokyoSkinTypes.SATSUKI_RIN));

    // 妖妖梦
    public static final NPCRoleType LAYLA_PRISMRIVER = registerRole(new NPCRoleType(ReverieDreams.id("layla_prismriver"), GensokyoSkinTypes.LAYLA_PRISMRIVER));

    // 黄昏边境
    public static final NPCRoleType NAGAE_IKU = registerRole(new NPCRoleType(ReverieDreams.id("nagae_iku"), GensokyoSkinTypes.NAGAE_IKU));

    // 星莲船
    public static final NPCRoleType UNZAN = registerRole(new NPCRoleType(ReverieDreams.id("unzan"), GensokyoSkinTypes.UNZAN));
    public static final NPCRoleType HIJIRI_MYOUREN = registerRole(new NPCRoleType(ReverieDreams.id("hijiri_myouren"), GensokyoSkinTypes.HIJIRI_MYOUREN));

    // 黄昏边境
    public static final NPCRoleType HATA_NO_KOKORO = registerRole(new NPCRoleType(ReverieDreams.id("hata_no_kokoro"), GensokyoSkinTypes.HATA_NO_KOKORO));
    public static final NPCRoleType HATA_NO_KAWAKATSU = registerRole(new NPCRoleType(ReverieDreams.id("hata_no_kawakatsu"), GensokyoSkinTypes.HATA_NO_KAWAKATSU));
    public static final NPCRoleType USAMI_SUMIREKO = registerRole(new NPCRoleType(ReverieDreams.id("usami_sumireko"), GensokyoSkinTypes.USAMI_SUMIREKO));
    public static final NPCRoleType IBARAKI_KASEN = registerRole(new NPCRoleType(ReverieDreams.id("ibaraki_kasen"), GensokyoSkinTypes.IBARAKI_KASEN));
    public static final NPCRoleType YORIGAMI_JOON = registerRole(new NPCRoleType(ReverieDreams.id("yorigami_joon"), GensokyoSkinTypes.YORIGAMI_JOON));
    public static final NPCRoleType YORIGAMI_SHION = registerRole(new NPCRoleType(ReverieDreams.id("yorigami_shion"), GensokyoSkinTypes.YORIGAMI_SHION));
    public static final NPCRoleType TOUTETSU_YUUMA = registerRole(new NPCRoleType(ReverieDreams.id("toutetsu_yuuma"), GensokyoSkinTypes.TOUTETSU_YUUMA));

    // 书籍
    public static final NPCRoleType MIYADEGUCHI_MIZUCHI = registerRole(new NPCRoleType(ReverieDreams.id("miyadeguchi_mizuchi"), GensokyoSkinTypes.MIYADEGUCHI_MIZUCHI));
    public static final NPCRoleType REISEN_II = registerRole(new NPCRoleType(ReverieDreams.id("reisen_ii"), GensokyoSkinTypes.REISEN_II));
    public static final NPCRoleType TOKIKO = registerRole(new NPCRoleType(ReverieDreams.id("tokiko"), GensokyoSkinTypes.TOKIKO));
    public static final NPCRoleType BAIRIN_FAIRY = registerRole(new NPCRoleType(ReverieDreams.id("bairin_fairy"), GensokyoSkinTypes.BAIRIN_FAIRY));
    public static final NPCRoleType FORTUNE_TELLER = registerRole(new NPCRoleType(ReverieDreams.id("fortune_teller"), GensokyoSkinTypes.FORTUNE_TELLER));
    public static final NPCRoleType ANXIOUS_VILLAGER = registerRole(new NPCRoleType(ReverieDreams.id("anxious_villager"), GensokyoSkinTypes.ANXIOUS_VILLAGER));

    // 插画与其他
    public static final NPCRoleType JACKET_GIRL = registerRole(new NPCRoleType(ReverieDreams.id("jacket_girl"), GensokyoSkinTypes.JACKET_GIRL));
    public static final NPCRoleType LABEL_GIRL = registerRole(new NPCRoleType(ReverieDreams.id("label_girl"), GensokyoSkinTypes.LABEL_GIRL));
    public static final NPCRoleType GO_GIRL = registerRole(new NPCRoleType(ReverieDreams.id("go_girl"), GensokyoSkinTypes.GO_GIRL));
    public static final NPCRoleType HERMIT_GIRL = registerRole(new NPCRoleType(ReverieDreams.id("hermit_girl"), GensokyoSkinTypes.HERMIT_GIRL));
    public static final NPCRoleType BEERKO = registerRole(new NPCRoleType(ReverieDreams.id("beerko"), GensokyoSkinTypes.BEERKO));
    public static final NPCRoleType FUTURE_MIKO = registerRole(new NPCRoleType(ReverieDreams.id("future_miko"), GensokyoSkinTypes.FUTURE_MIKO));
    public static final NPCRoleType SWEEPING_MAID = registerRole(new NPCRoleType(ReverieDreams.id("sweeping_maid"), GensokyoSkinTypes.SWEEPING_MAID));
    public static final NPCRoleType MOONLIGHT_REVIVAL = registerRole(new NPCRoleType(ReverieDreams.id("moonlight_revival"), GensokyoSkinTypes.MOONLIGHT_REVIVAL));
    public static final NPCRoleType SHINTO_FANTASY = registerRole(new NPCRoleType(ReverieDreams.id("shinto_fantasy"), GensokyoSkinTypes.SHINTO_FANTASY));
    public static final NPCRoleType HAKUSAN_ASCETIC = registerRole(new NPCRoleType(ReverieDreams.id("hakusan_ascetic"), GensokyoSkinTypes.HAKUSAN_ASCETIC));
    public static final NPCRoleType FOURTH_FAIRY = registerRole(new NPCRoleType(ReverieDreams.id("fourth_fairy"), GensokyoSkinTypes.FOURTH_FAIRY));
    public static final NPCRoleType YOUKI = registerRole(new NPCRoleType(ReverieDreams.id("youki"), GensokyoSkinTypes.YOUKI));

    public static void bootstrap(RegistryProvider<NPCRoleType> registry) {
        registry.addAliaName(ReverieDreams.id("nue"), ReverieDreams.id("houjuu_nue"));
    }

    public static NPCRoleType registerRole(NPCRoleType role) {
        return registerRole(role.getId(), role);
    }

    public static NPCRoleType registerRole(String name, NPCRoleType role) {
        return registerRole(ReverieDreams.id(name), role);
    }

    public static NPCRoleType registerRole(Identifier id, NPCRoleType role) {
        if (role.isUnit()) {
            throw new IllegalArgumentException("Cannot register the empty NPC role as " + id);
        }
        NPCRoleType entry = BuiltInRegistryProviders.register(BuiltInRegistryProviders.NPC_ROLE_TYPE, id, role);
        return entry.build();
    }
}
