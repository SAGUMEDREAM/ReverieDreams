package cc.thonly.reverie_dreams.world.gensokyo.npc;

import java.util.List;
import java.util.Set;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Passive.ABSORB;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Passive.ASSIST;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Passive.BLADE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Passive.ECHO;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Passive.ESCAPE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Passive.FURY;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Passive.INSTINCT;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Passive.MANA;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Passive.PARRY;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Passive.RESONANCE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.BUTTERFLY;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.CUT;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.DARK;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.DELAY;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.DRAIN;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.ELEMENT;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.EMBER;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.FLANK;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.GUARD;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.HUSH;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.ICE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.KNIVES;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.LANCE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.LASER;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.MARK;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.MIRAGE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.ORB;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.PIN;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.PORTAL;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.PULSE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.READ;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.RING;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.THREAD;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.TRAP;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossKit.Skill.WIND;

/** Skills rotate between complete non-spell phrases. Only the lead may use the long cooldown. */
record BossKit(List<Skill> rotation, Set<Passive> passives) {
    enum Passive {
        BLADE("剑术"), MANA("蓄能"), INSTINCT("预判"), PARRY("格挡"), FURY("狂气"),
        ESCAPE("脱身"), ASSIST("协击"), RESONANCE("共鸣"), ABSORB("吸收"), ECHO("残影");

        final String name;
        Passive(String name) { this.name = name; }
    }

    enum Skill {
        ORB("阴阳玉反弹", "避开折线", 22, 46, 17),
        LASER("魔力过载", "绕至身后", 32, 22, 32),
        CUT("半灵追斩", "躲开两次斩线", 19, 18, 25),
        KNIVES("时间刻印", "离开足迹", 30, 12, 24),
        ICE("冰晶领域", "击碎冰晶", 36, 10, 18),
        DARK("黑暗吞噬", "退出黑圈", 21, 28, 16),
        GUARD("气劲格挡", "绕后攻击", 24, 7, 26),
        ELEMENT("五曜轮转", "观察元素弹道", 20, 24, 16),
        THREAD("人偶操丝", "击破人偶或离开连线", 32, 22, 19),
        DRAIN("吸血突刺", "横移避开突刺", 22, 15, 24),
        MARK("破坏标记", "离开爆点", 26, 14, 20),
        BUTTERFLY("死蝶附身", "擦弹驱散", 21, 36, 17),
        PORTAL("隙间转送", "注意出口朝向", 22, 23, 18),
        WIND("风压走廊", "走出风道", 20, 28, 18),
        MIRAGE("波长错乱", "躲实弹，空环无伤", 24, 21, 16),
        EMBER("不灭残火", "离开火线", 21, 38, 18),
        READ("读心", "避开预判位置", 24, 15, 18),
        HUSH("无意识接近", "听脚步，离开落点", 20, 22, 22),
        LANCE("贯星", "侧移躲开直线", 18, 9, 15),
        PULSE("震地", "远离震圈", 20, 5, 19),
        PIN("落印", "离开标记", 19, 5, 16),
        FLANK("夹击", "注意侧翼", 18, 13, 15),
        DELAY("迟发追击", "等第二道提示再闪", 22, 19, 16),
        RING("环形波", "从缺口穿过", 18, 12, 16),
        TRAP("截路", "变向避开封锁", 20, 8, 16);

        final String name, hint;
        final int windup, active, recovery;
        Skill(String name, String hint, int windup, int active, int recovery) {
            this.name = name;
            this.hint = hint;
            this.windup = windup;
            this.active = active;
            this.recovery = recovery;
        }
        int duration() { return windup + active + recovery; }
        boolean heavy() { return windup >= 26 || this == ORB || this == EMBER || this == BUTTERFLY; }
    }

    BossKit {
        rotation = List.copyOf(rotation);
        passives = Set.copyOf(passives);
        if (rotation.size() != 3 || Set.copyOf(rotation).size() != 3 || passives.isEmpty()
                || passives.size() > 2 || rotation.stream().skip(1).anyMatch(Skill::heavy))
            throw new IllegalArgumentException("Invalid non-spell kit " + rotation);
    }

    private static BossKit kit(Skill lead, Skill second, Skill third, Passive... traits) {
        return new BossKit(List.of(lead, second, third), Set.of(traits));
    }

    static BossKit forRole(String id) {
        return switch (id) {
            case "reimu" -> kit(ORB, RING, FLANK, ABSORB, INSTINCT);
            case "marisa" -> kit(LASER, LANCE, TRAP, MANA, FURY);
            case "youmu" -> kit(CUT, LANCE, PULSE, BLADE, ECHO);
            case "sakuya" -> kit(KNIVES, DELAY, FLANK, INSTINCT, ECHO);
            case "cirno" -> kit(ICE, PIN, RING, RESONANCE, FURY);
            case "rumia" -> kit(DARK, FLANK, DELAY, ESCAPE);
            case "meirin" -> kit(GUARD, PULSE, LANCE, PARRY, FURY);
            case "patchouli" -> kit(ELEMENT, PIN, RING, MANA, RESONANCE);
            case "alice" -> kit(THREAD, FLANK, TRAP, ASSIST, INSTINCT);
            case "remilia" -> kit(DRAIN, LANCE, FLANK, ESCAPE, FURY);
            case "flandre" -> kit(MARK, PULSE, TRAP, FURY, RESONANCE);
            case "yuyuko" -> kit(BUTTERFLY, RING, DELAY, ASSIST, ABSORB);
            case "yakumo_yukai" -> kit(PORTAL, FLANK, DELAY, INSTINCT, ABSORB);
            case "aya" -> kit(WIND, LANCE, TRAP, ECHO, INSTINCT);
            case "reisen" -> kit(MIRAGE, DELAY, LANCE, ESCAPE, INSTINCT);
            case "huziwara_no_mokou" -> kit(EMBER, PULSE, LANCE, FURY, RESONANCE);
            case "komeiji_satori" -> kit(READ, TRAP, DELAY, INSTINCT, ABSORB);
            case "komeiji_koishi" -> kit(HUSH, FLANK, PULSE, ECHO, ESCAPE);

            case "letty_whiterock", "kisume", "wakasagihime" -> kit(ICE, RING, PIN, RESONANCE);
            case "chen", "imaizumi_kagerou", "kurokoma_saki" -> kit(HUSH, LANCE, TRAP, ESCAPE, ECHO);
            case "prismriver", "horikawa_raiko" -> kit(PULSE, RING, DELAY, RESONANCE, ASSIST);
            case "lunasa_prismriver", "tsukumo_benben" -> kit(DELAY, FLANK, RING, ECHO);
            case "merlin_prismriver", "tsukumo_yatsuhashi" -> kit(LANCE, RING, PULSE, MANA);
            case "lyrica_prismriver", "mystia_lorelei" -> kit(MIRAGE, PIN, DELAY, RESONANCE);
            case "ran", "komano_aunn", "kitcho_yachie" -> kit(PORTAL, TRAP, LANCE, ASSIST, PARRY);
            case "wriggle_nightbug", "eternity_larva" -> kit(BUTTERFLY, FLANK, RING, ASSIST);
            case "kamishirasawa_keine", "shikieiki_yamaxanadu", "kisin_sagume" -> kit(READ, PIN, LANCE, INSTINCT);
            case "inaba_tewi", "tatara_kogasa", "goutokuzi_mike" -> kit(TRAP, PIN, FLANK, ESCAPE);
            case "erin", "seiran", "ringo" -> kit(LANCE, DELAY, TRAP, INSTINCT, MANA);
            case "houraisan_kaguya", "lunar", "hecatia_lapislazuli" -> kit(ORB, ELEMENT, DELAY, ABSORB, RESONANCE);
            case "medicine_melancholy", "kagiyama_hina", "komakusa_sannyo" -> kit(DARK, PIN, RING, ABSORB);
            case "kazami_yuka", "reiuji_utsuh", "toramaru_shou" -> kit(LASER, RING, PIN, MANA, RESONANCE);
            case "onozuka_komachi", "sakata_nemuno", "joutougu_mayumi" -> kit(CUT, PULSE, TRAP, BLADE, PARRY);
            case "aki_shizuha", "aki_minoriko", "niwatari_kutaka" -> kit(WIND, RING, PIN, ESCAPE);
            case "kawasiro_nitori", "yamashiro_takane", "tamatsukuri_misumaru" -> kit(ORB, TRAP, FLANK, ASSIST);
            case "kochiuya_sanae", "iizunamaru_megumu" -> kit(WIND, FLANK, RING, MANA, ECHO);
            case "yasaka_kanako", "moriya_suwako", "yatadera_narumi" -> kit(MARK, RING, PULSE, PARRY, MANA);
            case "kurodani_yamame", "kaku_seiga", "haniyasushin_keiki" -> kit(THREAD, TRAP, PIN, ASSIST);
            case "mizuhashi_parsee", "houjuu_nue", "hutatsuiwa_mamizou" -> kit(MIRAGE, FLANK, TRAP, ECHO);
            case "hoshiguma_yugi", "ichirin_unzan", "hijiri_byakuren" -> kit(GUARD, LANCE, PULSE, PARRY, FURY);
            case "kaenbyou_rin", "mononobe_no_futo", "clownpiece" -> kit(EMBER, TRAP, RING, RESONANCE);
            case "nazrin", "kudamaki_tsukasa", "sekibanki" -> kit(FLANK, TRAP, DELAY, ASSIST, ESCAPE);
            case "mizuhashi_murasa", "ushizaki_urumi", "ebisu_eika" -> kit(PIN, PULSE, TRAP, PARRY);
            case "miyako_yoshika", "himemushi_momoyo" -> kit(DRAIN, PULSE, TRAP, FURY);
            case "soga_no_toziko", "toyosatomimi_no_miko" -> kit(MARK, LANCE, DELAY, BLADE, MANA);
            case "kijin_seijia", "doremy_sweet", "matara_okina" -> kit(PORTAL, DELAY, TRAP, INSTINCT, ECHO);
            case "junko", "tenkyu_chimata" -> kit(ELEMENT, RING, PIN, ABSORB, FURY);
            case "nishida_satono", "teireida_mai" -> kit(FLANK, RING, DELAY, ASSIST, RESONANCE);
            default -> throw new IllegalArgumentException("Missing non-spell kit: " + id);
        };
    }
}
