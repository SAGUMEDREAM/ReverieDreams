package cc.thonly.reverie_dreams.world.gensokyo.npc;

import net.minecraft.network.chat.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Stable duel IDs, independent of skins, difficulty and the order of the spell catalog. */
final class BossThemes {
    record Theme(String id, String key, String legacyFile) {
        String album() { return key.substring(0, key.indexOf('_')); }
        Component title() { return Component.translatable("dialog.music.boss.theme." + key); }
    }

    static final Map<String, Theme> ALL = new LinkedHashMap<>();
    static {
        add("rumia", "th06_03", "[TH][0603]ApparitionsStalktheNight.nbs");
        add("cirno", "th06_05", "[TH][0605]TomboyishGirlinLove.nbs");
        add("meirin", "th06_07", "[TH][0607]ShanghaiAliceofMeiji17.nbs");
        add("patchouli", "th06_09");
        add("sakuya", "th06_11");
        add("remilia", "th06_13");
        add("flandre", "th06_15");
        add("letty_whiterock", "th07_03");
        add("chen", "th07_05");
        add("alice", "th07_07");
        add("prismriver", "th07_09");
        add("lunasa_prismriver", "th07_09");
        add("merlin_prismriver", "th07_09");
        add("lyrica_prismriver", "th07_09");
        add("youmu", "th07_11");
        add("yuyuko", "th07_13");
        add("ran", "th07_16");
        add("yakumo_yukai", "th07_18");
        add("wriggle_nightbug", "th08_03");
        add("mystia_lorelei", "th08_05");
        add("kamishirasawa_keine", "th08_07");
        add("reimu", "th08_09", "[TOUHOU]DreamBattle(少女绮想曲).nbs");
        add("marisa", "th08_10");
        add("inaba_tewi", "th09_10");
        add("reisen", "th08_12");
        add("erin", "th08_14");
        add("houraisan_kaguya", "th08_15", "[TOUHOU]LunaticPrincess(竹取飞翔).nbs");
        add("huziwara_no_mokou", "th08_18", "[TOUHOU]ReachForMoon(飘上月球，不死之烟).nbs");
        add("lunar", "cd_02");
        add("medicine_melancholy", "th09_12");
        add("aya", "th09_11");
        add("kazami_yuka", "th09_13");
        add("onozuka_komachi", "th09_14");
        add("shikieiki_yamaxanadu", "th09_15");
        add("aki_shizuha", "th10_02");
        add("aki_minoriko", "th10_03");
        add("kagiyama_hina", "th10_05");
        add("kawasiro_nitori", "th10_07");
        add("kochiuya_sanae", "th10_11");
        add("yasaka_kanako", "th10_13");
        add("moriya_suwako", "th10_15");
        add("kisume", "th11_02");
        add("kurodani_yamame", "th11_03");
        add("mizuhashi_parsee", "th11_05");
        add("hoshiguma_yugi", "th11_07");
        add("komeiji_satori", "th11_09");
        add("kaenbyou_rin", "th11_11");
        add("reiuji_utsuh", "th11_13");
        add("komeiji_koishi", "th11_15", "[TOUHOU]Hartmann_sGirl(哈德曼的妖怪少女).nbs");
        add("nazrin", "th12_03");
        add("tatara_kogasa", "th12_05");
        add("ichirin_unzan", "th12_07");
        add("mizuhashi_murasa", "th12_09");
        add("toramaru_shou", "th12_11");
        add("hijiri_byakuren", "th12_13");
        add("houjuu_nue", "th12_15");
        add("miyako_yoshika", "th13_07");
        add("kaku_seiga", "th13_09");
        add("soga_no_toziko", "th13_10");
        add("mononobe_no_futo", "th13_11");
        add("toyosatomimi_no_miko", "th13_13");
        add("hutatsuiwa_mamizou", "th13_15");
        add("wakasagihime", "th14_03");
        add("sekibanki", "th14_05");
        add("imaizumi_kagerou", "th14_07");
        add("tsukumo_benben", "th14_09");
        add("tsukumo_yatsuhashi", "th14_09");
        add("kijin_seijia", "th14_11");
        add("horikawa_raiko", "th14_15");
        add("seiran", "th15_03");
        add("ringo", "th15_05");
        add("doremy_sweet", "th15_07");
        add("kisin_sagume", "th15_09");
        add("clownpiece", "th15_11");
        add("junko", "th15_13");
        add("hecatia_lapislazuli", "th15_15");
        add("eternity_larva", "th16_03");
        add("sakata_nemuno", "th16_05");
        add("komano_aunn", "th16_07");
        add("yatadera_narumi", "th16_09");
        add("nishida_satono", "th16_11");
        add("teireida_mai", "th16_11");
        add("matara_okina", "th16_13");
        add("ebisu_eika", "th17_03");
        add("ushizaki_urumi", "th17_05");
        add("niwatari_kutaka", "th17_07");
        add("kitcho_yachie", "th17_09");
        add("joutougu_mayumi", "th17_11");
        add("haniyasushin_keiki", "th17_13");
        add("kurokoma_saki", "th17_15");
        add("goutokuzi_mike", "th18_03");
        add("yamashiro_takane", "th18_05");
        add("komakusa_sannyo", "th18_07");
        add("tamatsukuri_misumaru", "th18_09");
        add("kudamaki_tsukasa", "th18_10");
        add("iizunamaru_megumu", "th18_11");
        add("tenkyu_chimata", "th18_13");
        add("himemushi_momoyo", "th18_15");
    }

    private static void add(String id, String key) {
        add(id, key, null);
    }

    private static void add(String id, String key, String legacyFile) {
        if (ALL.putIfAbsent(id, new Theme(id, key, legacyFile)) != null)
            throw new IllegalStateException("Duplicate battle theme " + id);
    }

    static List<Theme> tracks(String selection) {
        if (selection.startsWith("album/")) {
            String album = selection.substring(6);
            return ALL.values().stream().filter(t -> t.album().equals(album)).toList();
        }
        var single = ALL.get(selection);
        return single == null ? List.of() : List.of(single);
    }

    private BossThemes() {}
}
