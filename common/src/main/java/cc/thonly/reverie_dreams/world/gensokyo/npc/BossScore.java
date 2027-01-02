package cc.thonly.reverie_dreams.world.gensokyo.npc;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossScore.Figure.AMBUSH;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossScore.Figure.BLOOM;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossScore.Figure.CHASE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossScore.Figure.CROSS;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossScore.Figure.DIVE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossScore.Figure.GATE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossScore.Figure.HALT;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossScore.Figure.LATTICE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossScore.Figure.MIRROR;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossScore.Figure.ORBIT;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossScore.Figure.PINCER;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossScore.Figure.RAIN;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossScore.Figure.REWIND;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossScore.Figure.STREAM;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossScore.Figure.SWEEP;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossScore.Figure.TWIN;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossScore.Figure.VORTEX;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossScore.Figure.WHEEL;

/** Ordered attack pairs. The second phrase answers the first from a different formation. */
record BossScore(Figure lead, Figure answer) {
    enum Figure {
        SWEEP, WHEEL, PINCER, CROSS, DIVE, RAIN, HALT, CHASE, BLOOM,
        TWIN, STREAM, LATTICE, MIRROR, ORBIT, GATE, AMBUSH, VORTEX, REWIND
    }

    static BossScore style(String role) {
        return switch (role) {
            case "rumia" -> new BossScore(AMBUSH, GATE);
            case "cirno" -> new BossScore(HALT, WHEEL);
            case "meirin" -> new BossScore(DIVE, SWEEP);
            case "patchouli" -> new BossScore(ORBIT, VORTEX);
            case "sakuya" -> new BossScore(HALT, REWIND);
            case "remilia" -> new BossScore(LATTICE, CROSS);
            case "flandre" -> new BossScore(PINCER, TWIN);
            case "letty_whiterock" -> new BossScore(HALT, RAIN);
            case "chen" -> new BossScore(DIVE, CROSS);
            case "alice" -> new BossScore(PINCER, GATE);
            case "prismriver" -> new BossScore(TWIN, CROSS);
            case "lunasa_prismriver" -> new BossScore(REWIND, STREAM);
            case "merlin_prismriver" -> new BossScore(TWIN, BLOOM);
            case "lyrica_prismriver" -> new BossScore(LATTICE, RAIN);
            case "youmu" -> new BossScore(CROSS, DIVE);
            case "yuyuko" -> new BossScore(BLOOM, ORBIT);
            case "ran" -> new BossScore(ORBIT, CHASE);
            case "yakumo_yukai" -> new BossScore(AMBUSH, CROSS);
            case "wriggle_nightbug" -> new BossScore(CHASE, ORBIT);
            case "mystia_lorelei" -> new BossScore(REWIND, AMBUSH);
            case "kamishirasawa_keine" -> new BossScore(REWIND, MIRROR);
            case "reimu" -> new BossScore(GATE, LATTICE);
            case "marisa" -> new BossScore(STREAM, CHASE);
            case "inaba_tewi" -> new BossScore(AMBUSH, RAIN);
            case "reisen" -> new BossScore(MIRROR, HALT);
            case "erin" -> new BossScore(CHASE, STREAM);
            case "houraisan_kaguya" -> new BossScore(REWIND, VORTEX);
            case "huziwara_no_mokou" -> new BossScore(BLOOM, RAIN);
            case "lunar" -> new BossScore(MIRROR, GATE);
            case "medicine_melancholy" -> new BossScore(AMBUSH, BLOOM);
            case "aya" -> new BossScore(VORTEX, SWEEP);
            case "kazami_yuka" -> new BossScore(BLOOM, WHEEL);
            case "onozuka_komachi" -> new BossScore(GATE, PINCER);
            case "shikieiki_yamaxanadu" -> new BossScore(LATTICE, GATE);
            case "aki_shizuha" -> new BossScore(RAIN, SWEEP);
            case "aki_minoriko" -> new BossScore(RAIN, BLOOM);
            case "kagiyama_hina" -> new BossScore(VORTEX, WHEEL);
            case "kawasiro_nitori" -> new BossScore(PINCER, STREAM);
            case "kochiuya_sanae" -> new BossScore(GATE, CROSS);
            case "yasaka_kanako" -> new BossScore(LATTICE, DIVE);
            case "moriya_suwako" -> new BossScore(DIVE, GATE);
            case "kisume" -> new BossScore(RAIN, AMBUSH);
            case "kurodani_yamame" -> new BossScore(LATTICE, PINCER);
            case "mizuhashi_parsee" -> new BossScore(MIRROR, PINCER);
            case "hoshiguma_yugi" -> new BossScore(DIVE, BLOOM);
            case "komeiji_satori" -> new BossScore(MIRROR, CHASE);
            case "kaenbyou_rin" -> new BossScore(AMBUSH, ORBIT);
            case "reiuji_utsuh" -> new BossScore(WHEEL, BLOOM);
            case "komeiji_koishi" -> new BossScore(AMBUSH, REWIND);
            case "nazrin" -> new BossScore(CHASE, GATE);
            case "tatara_kogasa" -> new BossScore(AMBUSH, DIVE);
            case "ichirin_unzan" -> new BossScore(PINCER, DIVE);
            case "mizuhashi_murasa" -> new BossScore(DIVE, RAIN);
            case "toramaru_shou" -> new BossScore(CROSS, STREAM);
            case "hijiri_byakuren" -> new BossScore(DIVE, CHASE);
            case "houjuu_nue" -> new BossScore(MIRROR, AMBUSH);
            case "miyako_yoshika" -> new BossScore(DIVE, REWIND);
            case "kaku_seiga" -> new BossScore(GATE, AMBUSH);
            case "soga_no_toziko" -> new BossScore(RAIN, STREAM);
            case "mononobe_no_futo" -> new BossScore(ORBIT, WHEEL);
            case "toyosatomimi_no_miko" -> new BossScore(TWIN, LATTICE);
            case "hutatsuiwa_mamizou" -> new BossScore(PINCER, MIRROR);
            case "wakasagihime" -> new BossScore(TWIN, SWEEP);
            case "sekibanki" -> new BossScore(PINCER, ORBIT);
            case "imaizumi_kagerou" -> new BossScore(DIVE, AMBUSH);
            case "tsukumo_benben" -> new BossScore(TWIN, REWIND);
            case "tsukumo_yatsuhashi" -> new BossScore(TWIN, STREAM);
            case "kijin_seijia" -> new BossScore(MIRROR, REWIND);
            case "horikawa_raiko" -> new BossScore(TWIN, RAIN);
            case "seiran" -> new BossScore(AMBUSH, STREAM);
            case "ringo" -> new BossScore(BLOOM, TWIN);
            case "doremy_sweet" -> new BossScore(REWIND, BLOOM);
            case "kisin_sagume" -> new BossScore(REWIND, GATE);
            case "clownpiece" -> new BossScore(WHEEL, VORTEX);
            case "junko" -> new BossScore(WHEEL, STREAM);
            case "hecatia_lapislazuli" -> new BossScore(VORTEX, ORBIT);
            case "eternity_larva" -> new BossScore(BLOOM, VORTEX);
            case "sakata_nemuno" -> new BossScore(SWEEP, DIVE);
            case "komano_aunn" -> new BossScore(PINCER, CROSS);
            case "yatadera_narumi" -> new BossScore(GATE, RAIN);
            case "nishida_satono" -> new BossScore(CROSS, TWIN);
            case "teireida_mai" -> new BossScore(SWEEP, CROSS);
            case "matara_okina" -> new BossScore(GATE, MIRROR);
            case "ebisu_eika" -> new BossScore(RAIN, LATTICE);
            case "ushizaki_urumi" -> new BossScore(AMBUSH, HALT);
            case "niwatari_kutaka" -> new BossScore(CROSS, SWEEP);
            case "kitcho_yachie" -> new BossScore(CHASE, REWIND);
            case "joutougu_mayumi" -> new BossScore(LATTICE, STREAM);
            case "haniyasushin_keiki" -> new BossScore(PINCER, LATTICE);
            case "kurokoma_saki" -> new BossScore(DIVE, PINCER);
            case "goutokuzi_mike" -> new BossScore(REWIND, WHEEL);
            case "yamashiro_takane" -> new BossScore(STREAM, PINCER);
            case "komakusa_sannyo" -> new BossScore(AMBUSH, VORTEX);
            case "tamatsukuri_misumaru" -> new BossScore(ORBIT, LATTICE);
            case "kudamaki_tsukasa" -> new BossScore(AMBUSH, MIRROR);
            case "iizunamaru_megumu" -> new BossScore(STREAM, DIVE);
            case "tenkyu_chimata" -> new BossScore(VORTEX, GATE);
            case "himemushi_momoyo" -> new BossScore(RAIN, VORTEX);
            default -> throw new IllegalArgumentException("Missing duel style for " + role);
        };
    }
}
