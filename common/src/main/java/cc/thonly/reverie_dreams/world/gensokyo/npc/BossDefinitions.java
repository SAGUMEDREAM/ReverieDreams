package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.registry.content.danmaku.touhou.TouhouSpell;
import cc.thonly.reverie_dreams.world.gensokyo.npc.BossSignature.Technique;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

/** One declaration per encounter, in menu order. Each duel gets its own mutable brain. */
final class BossDefinitions {
    private final List<TouhouSpell> catalog;
    private final Map<String, BossRoster.Entry> entries = new LinkedHashMap<>();

    BossDefinitions(List<TouhouSpell> catalog) {
        this.catalog = catalog;
    }

    static Map<String, BossRoster.Entry> build(List<TouhouSpell> catalog) {
        var definitions = new BossDefinitions(catalog);
        definitions.scarlet();
        definitions.mountain();
        definitions.underground();
        definitions.rainbow();
        return Collections.unmodifiableMap(definitions.entries);
    }

    private void add(String id, String bullet, int color, int cadence, BossSignature signature,
                     Function<String, BossSite> site, Supplier<BossBrain> brain) {
        add(id, bullet, color, cadence, signature, site, brain, null);
    }

    // A catalog-only arrangement explicitly binds its card even when the catalog is reordered.
    void add(String id, String bullet, int color, int cadence, BossSignature signature,
             Function<String, BossSite> site, Supplier<BossBrain> brain, String arrangement) {
        if (entries.containsKey(id)) throw new IllegalStateException("Duplicate boss " + id);
        var location = site == null ? null : site.apply(id);
        if (location == null || !id.equals(location.role())) throw new IllegalStateException("Missing or mismatched site for " + id);
        if (signature == null || brain == null) throw new IllegalStateException("Missing combat definition for " + id);
        var deck = BossDeck.select(catalog, id, arrangement);
        var first = deck.cards().getFirst();
        var trial = new ResidentDefinition.Trial(first.id(), 600, ReverieDreams.id("boss/" + id), "normal", true);
        entries.put(id, new BossRoster.Entry(id, first.characterKey(), ReverieDreams.id(bullet), color, cadence,
                deck, trial, signature, location, brain));
    }

    private void scarlet() {
        add("rumia", "medium_orb", 0x9566D9, 48,
                new BossSignature(28, Technique.ECLIPSE, 5, 21, "夜幕回环"),
                role -> new BossSite(role, "夜行兽道", "beast_path", false,
                        new BlockPos(4, 0, -8), Direction.WEST, 16800, false),
                ScarletBrains.Rumia::new);
        add("cirno", "icicle", 0x78E5FF, 46,
                new BossSignature(30, Technique.FREEZE, 7, 18, "碎冰再动"),
                role -> new BossSite(role, "冰屋前的雪地", "cirno_house", true,
                        new BlockPos(14, 1, -8), Direction.SOUTH, 2800, false),
                ScarletBrains.Cirno::new);
        add("meirin", "ball", 0x51DD88, 38,
                new BossSignature(43, Technique.PALM, 5, 16, "彩虹掌风"),
                role -> new BossSite(role, "红魔馆门前", "scarlet_devil_mansion", true,
                        new BlockPos(228, 52, 98), Direction.WEST, 2500, false),
                ScarletBrains.Meirin::new);
        add("patchouli", "light_orb", 0xCC88FF, 40,
                new BossSignature(47, Technique.ORBIT, 5, 27, "五曜轮转"),
                role -> new BossSite(role, "地下书库", "scarlet_devil_mansion", true,
                        new BlockPos(85, 1, 98), Direction.EAST, 18000, false),
                ScarletBrains.Patchouli::new);
        add("sakuya", "throwing_knife", 0xB1DBFF, 35,
                new BossSignature(52, Technique.STOP, 7, 12, "银刃时停"),
                role -> new BossSite(role, "红魔馆中庭", "scarlet_devil_mansion", true,
                        new BlockPos(101, 52, 97), Direction.SOUTH, 12900, false),
                ScarletBrains.Sakuya::new);
        add("remilia", "arrowhead", 0xEA355F, 38,
                new BossSignature(68, Technique.BAT, 6, 17, "绯蝠俯冲"),
                role -> new BossSite(role, "绯月露台", "scarlet_devil_mansion", true,
                        new BlockPos(67, 87, 151), Direction.EAST, 17500, false),
                ScarletBrains.Remilia::new);
        add("flandre", "star", 0xFF5645, 34,
                new BossSignature(78, Technique.QUAD, 3, 16, "四重分身"),
                role -> new BossSite(role, "地下回廊", "scarlet_devil_mansion", true,
                        new BlockPos(102, 39, 147), Direction.NORTH, 18500, false),
                ScarletBrains.Flandre::new);
        add("letty_whiterock", "icicle", 0xA2CEFF, 48,
                new BossSignature(35, Technique.FREEZE, 5, 26, "寒流折返"),
                role -> new BossSite(role, "寒潭", "giant_toad_pond", false,
                        new BlockPos(26, 0, -25), Direction.WEST, 23300, false),
                ScarletBrains.LettyWhiterock::new);
        add("chen", "kunai", 0xF89045, 33,
                new BossSignature(34, Technique.CROSS, 3, 18, "飞檐折线"),
                role -> new BossSite(role, "迷途之家的小径", "lost_house", false,
                        new BlockPos(-12, 0, 6), Direction.EAST, 9000, false),
                ScarletBrains.Chen::new);
        add("alice", "needle", 0x669EFF, 42,
                new BossSignature(44, Technique.DOLL, 3, 12, "人偶连线"),
                role -> new BossSite(role, "人偶宅外庭", "margatroid_residence", true,
                        new BlockPos(24, 2, 34), Direction.EAST, 10700, false),
                ScarletBrains.Alice::new, "th07/s03_001_normal");
        add("prismriver", "note", 0xFFF6A4, 40,
                new BossSignature(53, Technique.CHORD, 5, 12, "骚灵三重奏"),
                role -> new BossSite(role, "幽灵洋馆合奏场", "ghost_mansion", false,
                        new BlockPos(0, 0, 0), Direction.NORTH, 13500, false),
                ScarletBrains.Prismriver::new);
        add("lunasa_prismriver", "note", 0x9085FA, 48,
                new BossSignature(38, Technique.CHORD, 3, 20, "弦音低回"),
                role -> new BossSite(role, "西侧弦乐席", "ghost_mansion", false,
                        new BlockPos(-26, 0, -8), Direction.EAST, 14800, false),
                ScarletBrains.LunasaPrismriver::new);
        add("merlin_prismriver", "note", 0xFFE676, 34,
                new BossSignature(38, Technique.PULSE, 4, 21, "铜管突奏"),
                role -> new BossSite(role, "东侧管乐席", "ghost_mansion", false,
                        new BlockPos(24, 0, -6), Direction.WEST, 11400, false),
                ScarletBrains.MerlinPrismriver::new);
        add("lyrica_prismriver", "note", 0xFF81BA, 41,
                new BossSignature(38, Technique.CHORD, 4, 15, "键盘切分"),
                role -> new BossSite(role, "南侧键盘席", "ghost_mansion", false,
                        new BlockPos(2, 0, 22), Direction.NORTH, 18600, false),
                ScarletBrains.LyricaPrismriver::new);
        add("youmu", "throwing_knife", 0xACFFE0, 35,
                new BossSignature(54, Technique.CUT, 5, 10, "半灵二刀"),
                role -> new BossSite(role, "冥界阶前", "netherworld_barrier", true,
                        new BlockPos(92, 27, 82), Direction.WEST, 22900, false),
                ScarletBrains.Youmu::new);
        add("yuyuko", "butterfly", 0xFFA9DD, 42,
                new BossSignature(66, Technique.BLOOM, 8, 24, "冥蝶归葬"),
                role -> new BossSite(role, "结界彼侧", "netherworld_barrier", true,
                        new BlockPos(72, 27, 35), Direction.SOUTH, 12900, false),
                ScarletBrains.Yuyuko::new);
        add("ran", "amulet", 0xFFD65D, 36,
                new BossSignature(62, Technique.ORBIT, 9, 17, "九尾巡行"),
                role -> new BossSite(role, "迷途之家的后山", "lost_house", false,
                        new BlockPos(20, 0, -20), Direction.WEST, 10100, false),
                ScarletBrains.Ran::new);
        add("yakumo_yukai", "oval", 0xBE70FA, 34,
                new BossSignature(80, Technique.GAP, 4, 12, "境界移转"),
                role -> new BossSite(role, "阴阳交界", "netherworld_barrier", true,
                        new BlockPos(47, 27, 31), Direction.EAST, 17900, false),
                ScarletBrains.YakumoYukai::new);
    }

    private void mountain() {
        add("wriggle_nightbug", "light_orb", 0xBDFF50, 47,
                new BossSignature(29, Technique.FIREFLY, 5, 26, "萤火追迹"),
                role -> new BossSite(role, "萤火田埂", "human_village_plains", false,
                        new BlockPos(13, 0, -4), Direction.WEST, 14400, false),
                MountainBrains.WriggleNightbug::new, "th08/s01_001_normal");
        add("mystia_lorelei", "note", 0xEF72AE, 43,
                new BossSignature(33, Technique.ECLIPSE, 4, 16, "夜雀回声"),
                role -> new BossSite(role, "夜雀树屋", "mystia_treehouse", true,
                        new BlockPos(14, 1, 12), Direction.SOUTH, 15700, false),
                MountainBrains.MystiaLorelei::new);
        add("kamishirasawa_keine", "amulet", 0x74BEFF, 40,
                new BossSignature(44, Technique.ECHO, 4, 20, "历史重演"),
                role -> new BossSite(role, "寺子屋前", "human_village_terakoya", true,
                        new BlockPos(41, 1, 10), Direction.WEST, 5800, false),
                MountainBrains.KamishirasawaKeine::new);
        add("reimu", "yin_yang", 0xFF485A, 39,
                new BossSignature(64, Technique.SEAL, 5, 13, "阴阳结界"),
                role -> new BossSite(role, "博丽神社拜殿前", "hakurei_shrine", true,
                        new BlockPos(10, 1, 37), Direction.NORTH, 2700, false),
                MountainBrains.Reimu::new);
        add("marisa", "star", 0xFFDE45, 34,
                new BossSignature(60, Technique.COMET, 5, 9, "星尘贯流"),
                role -> new BossSite(role, "雾雨邸林间", "kirisame_residence", true,
                        new BlockPos(0, 1, 39), Direction.EAST, 4100, false),
                MountainBrains.Marisa::new);
        add("inaba_tewi", "rice", 0xFFADCF, 39,
                new BossSignature(33, Technique.MINE, 3, 23, "幸运陷阱"),
                role -> new BossSite(role, "永远亭兔道", "house_of_eternity", true,
                        new BlockPos(27, 1, 72), Direction.NORTH, 3400, false),
                MountainBrains.InabaTewi::new);
        add("reisen", "bullet", 0xEE528F, 37,
                new BossSignature(46, Technique.MIRAGE, 4, 13, "狂气错位"),
                role -> new BossSite(role, "永远亭月影长廊", "house_of_eternity", true,
                        new BlockPos(53, 2, 42), Direction.NORTH, 17700, false),
                MountainBrains.Reisen::new);
        add("erin", "arrow", 0x97CFFF, 37,
                new BossSignature(65, Technique.PREDICT, 3, 7, "天文测射"),
                role -> new BossSite(role, "永远亭药房外", "house_of_eternity", true,
                        new BlockPos(58, 1, 56), Direction.WEST, 20300, false),
                MountainBrains.Erin::new, "th08/s06b_001_normal");
        add("houraisan_kaguya", "medium_orb", 0xFF96C2, 36,
                new BossSignature(68, Technique.QUEST, 5, 18, "五道难题"),
                role -> new BossSite(role, "永远亭望月庭", "house_of_eternity", true,
                        new BlockPos(29, 8, 30), Direction.EAST, 18000, false),
                MountainBrains.HouraisanKaguya::new);
        add("huziwara_no_mokou", "fireball", 0xFF7044, 35,
                new BossSignature(69, Technique.PHOENIX, 7, 20, "不死鸟余烬"),
                role -> new BossSite(role, "迷途竹林", "bamboo_forest_of_the_lost", false,
                        new BlockPos(14, 0, -14), Direction.NORTH, 17200, false),
                MountainBrains.HuziwaraNoMokou::new, "th08/s07_006_extra");
        add("lunar", "star", 0xFFF2A8, 47,
                new BossSignature(32, Technique.MIRAGE, 3, 25, "静音月晕"),
                role -> new BossSite(role, "大树月夜", "three_fairies_new_house", true,
                        new BlockPos(48, 13, 112), Direction.WEST, 18300, false),
                MountainBrains.Lunar::new);
        add("medicine_melancholy", "bacillus", 0xB1E767, 43,
                new BossSignature(38, Technique.MINE, 5, 14, "铃兰毒雾"),
                role -> new BossSite(role, "铃兰花田", "lily_of_the_valley_field", false,
                        new BlockPos(4, 0, -9), Direction.WEST, 5200, false),
                MountainBrains.MedicineMelancholy::new);
        add("aya", "leaf", 0xF57B55, 31,
                new BossSignature(48, Technique.WIND, 6, 11, "天狗疾风"),
                role -> new BossSite(role, "天狗聚落风口", "tengu_settlement", false,
                        new BlockPos(-28, 0, 17), Direction.EAST, 1100, false),
                MountainBrains.Aya::new);
        add("kazami_yuka", "sakura_petal", 0xFFE25A, 36,
                new BossSignature(65, Technique.BLOOM, 9, 19, "太阳花田"),
                role -> new BossSite(role, "太阳花田", "sunflower_field", false,
                        new BlockPos(-4, 0, 6), Direction.EAST, 6100, false),
                MountainBrains.KazamiYuka::new);
        add("onozuka_komachi", "ball", 0xEDB450, 43,
                new BossSignature(47, Technique.GAP, 5, 21, "彼岸渡钱"),
                role -> new BossSite(role, "三途河渡口", "sanzu_river", false,
                        new BlockPos(5, 0, 12), Direction.WEST, 11900, false),
                MountainBrains.OnozukaKomachi::new);
        add("shikieiki_yamaxanadu", "amulet", 0x65D8D3, 37,
                new BossSignature(66, Technique.SEAL, 6, 17, "两极裁决"),
                role -> new BossSite(role, "彼岸审判场", "higan", false,
                        new BlockPos(-12, 0, 4), Direction.NORTH, 9000, false),
                MountainBrains.ShikieikiYamaxanadu::new);
        add("aki_shizuha", "leaf", 0xFA793A, 49,
                new BossSignature(27, Technique.WIND, 4, 24, "秋叶回风"),
                role -> new BossSite(role, "秋叶林边", "aki_sisters_residence", true,
                        new BlockPos(21, 1, -6), Direction.SOUTH, 10200, false),
                MountainBrains.AkiShizuha::new);
        add("aki_minoriko", "rice", 0xFFCA44, 48,
                new BossSignature(29, Technique.RAIN, 6, 19, "丰穰落穗"),
                role -> new BossSite(role, "丰收庭院", "aki_sisters_residence", true,
                        new BlockPos(48, 1, 25), Direction.WEST, 4700, false),
                MountainBrains.AkiMinoriko::new);
        add("kagiyama_hina", "amulet", 0xF05888, 38,
                new BossSignature(37, Technique.ORBIT, 6, 21, "厄运回旋"),
                role -> new BossSite(role, "九天瀑布下游", "nine_heaven_waterfall", false,
                        new BlockPos(-8, 0, 22), Direction.NORTH, 8800, true),
                MountainBrains.KagiyamaHina::new, "th10/s02_011_normal");
        add("kawasiro_nitori", "water_drop", 0x56BDFF, 39,
                new BossSignature(41, Technique.TURRET, 3, 11, "水光炮台"),
                role -> new BossSite(role, "玄武涧水道", "genbu_ravine", false,
                        new BlockPos(8, 0, 0), Direction.SOUTH, 3600, false),
                MountainBrains.KawasiroNitori::new, "th10/s03_035_normal");
        add("kochiuya_sanae", "star", 0x68E9BB, 37,
                new BossSignature(51, Technique.WIND, 5, 16, "奇迹风道"),
                role -> new BossSite(role, "守矢神社参道", "moriya_shrine", true,
                        new BlockPos(-3, 1, 15), Direction.EAST, 1500, false),
                MountainBrains.KochiuyaSanae::new, "th10/s05_070_normal");
        add("yasaka_kanako", "needle", 0xD06DFA, 36,
                new BossSignature(65, Technique.PILLAR, 4, 16, "御柱落阵"),
                role -> new BossSite(role, "御柱之前", "moriya_shrine", true,
                        new BlockPos(40, 1, 35), Direction.NORTH, 10800, true),
                MountainBrains.YasakaKanako::new);
        add("moriya_suwako", "oval", 0xCCF358, 40,
                new BossSignature(73, Technique.PULSE, 6, 26, "蛙跳涟漪"),
                role -> new BossSite(role, "诹访湖水面", "lake_suwako", false,
                        new BlockPos(16, 0, -18), Direction.EAST, 6500, false),
                MountainBrains.MoriyaSuwako::new, "th10/s07_106_extra");
    }

    private void underground() {
        add("kisume", "water_drop", 0x6BD1E8, 48,
                new BossSignature(29, Technique.PILLAR, 2, 19, "吊桶坠落"),
                role -> new BossSite(role, "地狱谷竖井", "hell_valley_entrance", false,
                        new BlockPos(-19, 0, -1), Direction.EAST, 16100, false),
                UndergroundBrains.Kisume::new);
        add("kurodani_yamame", "bacillus", 0xFFD064, 44,
                new BossSignature(32, Technique.SEAL, 4, 22, "蛛网封路"),
                role -> new BossSite(role, "地底蛛径", "hell_valley_entrance", false,
                        new BlockPos(27, 0, -6), Direction.WEST, 19800, false),
                UndergroundBrains.KurodaniYamame::new);
        add("mizuhashi_parsee", "heart", 0x6FF99B, 42,
                new BossSignature(39, Technique.MIRAGE, 5, 18, "嫉妒镜像"),
                role -> new BossSite(role, "旧都街口", "old_capital_house_6", true,
                        new BlockPos(32, 1, -9), Direction.EAST, 14200, false),
                UndergroundBrains.MizuhashiParsee::new);
        add("hoshiguma_yugi", "medium_orb", 0xFF8552, 38,
                new BossSignature(49, Technique.PALM, 7, 18, "怪力震波"),
                role -> new BossSite(role, "酒坊街前", "old_capital_house_6", true,
                        new BlockPos(13, 1, -5), Direction.SOUTH, 19900, false),
                UndergroundBrains.HoshigumaYugi::new);
        add("komeiji_satori", "heart", 0xFF87CF, 36,
                new BossSignature(54, Technique.MIND, 4, 11, "读心返射"),
                role -> new BossSite(role, "地灵殿读心庭", "chireiden", true,
                        new BlockPos(90, 1, 44), Direction.NORTH, 15500, false),
                UndergroundBrains.KomeijiSatori::new);
        add("kaenbyou_rin", "fireball_glowy", 0x77F8C2, 35,
                new BossSignature(51, Technique.FIREFLY, 6, 15, "怨灵火车"),
                role -> new BossSite(role, "地灵殿火车道", "chireiden", true,
                        new BlockPos(156, 1, 64), Direction.WEST, 13100, false),
                UndergroundBrains.KaenbyouRin::new);
        add("reiuji_utsuh", "fireball", 0xFFBD45, 38,
                new BossSignature(70, Technique.SUN, 7, 15, "核焰爆发"),
                role -> new BossSite(role, "核融合炉心", "nuclear_fusion_furnace", true,
                        new BlockPos(33, 25, 39), Direction.EAST, 6000, false),
                UndergroundBrains.ReiujiUtsuh::new);
        add("komeiji_koishi", "heart", 0x8DEFA5, 32,
                new BossSignature(76, Technique.BLIND, 3, 22, "无意识接近"),
                role -> new BossSite(role, "地灵殿前庭", "chireiden", true,
                        new BlockPos(36, 1, 23), Direction.SOUTH, 23100, false),
                UndergroundBrains.KomeijiKoishi::new);
        add("nazrin", "needle", 0xD8C8FA, 47,
                new BossSignature(31, Technique.PREDICT, 3, 19, "寻宝探针"),
                role -> new BossSite(role, "命莲寺外侧寻宝道", "myouren_temple", true,
                        new BlockPos(228, 1, 26), Direction.WEST, 700, false),
                UndergroundBrains.Nazrin::new);
        add("tatara_kogasa", "water_drop", 0x67D0FF, 44,
                new BossSignature(34, Technique.BLIND, 4, 25, "伞后惊吓"),
                role -> new BossSite(role, "人里锻冶铺外", "human_village_kogasa_smithy", true,
                        new BlockPos(2, 1, -6), Direction.NORTH, 10000, true),
                UndergroundBrains.TataraKogasa::new);
        add("ichirin_unzan", "ball", 0xFF96C0, 41,
                new BossSignature(45, Technique.PALM, 6, 12, "云山双拳"),
                role -> new BossSite(role, "命莲寺西庭", "myouren_temple", true,
                        new BlockPos(170, 6, 123), Direction.WEST, 6100, false),
                UndergroundBrains.IchirinUnzan::new);
        add("mizuhashi_murasa", "water_drop", 0x4EBCFC, 40,
                new BossSignature(48, Technique.PILLAR, 3, 12, "沉船锚链"),
                role -> new BossSite(role, "命莲寺东庭", "myouren_temple", true,
                        new BlockPos(201, 2, 120), Direction.WEST, 11200, true),
                UndergroundBrains.MizuhashiMurasa::new);
        add("toramaru_shou", "light_orb", 0xFFCE58, 33,
                new BossSignature(52, Technique.CROSS, 5, 13, "宝塔折光"),
                role -> new BossSite(role, "毗沙门堂前", "myouren_temple", true,
                        new BlockPos(170, 6, 103), Direction.SOUTH, 23000, false),
                UndergroundBrains.ToramaruShou::new);
        add("hijiri_byakuren", "amulet", 0xBC86FA, 32,
                new BossSignature(67, Technique.CUT, 7, 14, "超人疾步"),
                role -> new BossSite(role, "命莲寺本堂前", "myouren_temple", true,
                        new BlockPos(170, 6, 142), Direction.NORTH, 10100, false),
                UndergroundBrains.HijiriByakuren::new);
        add("houjuu_nue", "arrowhead", 0xEB5E82, 36,
                new BossSignature(75, Technique.MIRAGE, 6, 21, "不明飞行物"),
                role -> new BossSite(role, "夜色寺墙", "myouren_temple", true,
                        new BlockPos(27, 1, 30), Direction.EAST, 17800, false),
                UndergroundBrains.HoujuuNue::new);
        add("miyako_yoshika", "amulet", 0x67E6D2, 45,
                new BossSignature(40, Technique.PHOENIX, 4, 16, "尸气回生"),
                role -> new BossSite(role, "梦殿大祀庙入口", "dream_palace_mausoleum", true,
                        new BlockPos(52, 13, 4), Direction.SOUTH, 17500, false),
                UndergroundBrains.MiyakoYoshika::new);
        add("kaku_seiga", "needle", 0x62CBED, 37,
                new BossSignature(47, Technique.GAP, 3, 17, "穿墙仙术"),
                role -> new BossSite(role, "神灵庙侧院", "shinreibyou", true,
                        new BlockPos(35, 8, 50), Direction.WEST, 20000, false),
                UndergroundBrains.KakuSeiga::new);
        add("soga_no_toziko", "arrowhead", 0xBDFA5F, 34,
                new BossSignature(46, Technique.RAIN, 4, 10, "怨灵落雷"),
                role -> new BossSite(role, "神灵庙雷庭", "shinreibyou", true,
                        new BlockPos(73, 9, 80), Direction.WEST, 8200, false),
                UndergroundBrains.SogaNoToziko::new);
        add("mononobe_no_futo", "fireball", 0xFF8B4D, 41,
                new BossSignature(50, Technique.ORBIT, 4, 22, "飞盘回转"),
                role -> new BossSite(role, "神灵庙火庭", "shinreibyou", true,
                        new BlockPos(57, 9, 80), Direction.WEST, 7000, false),
                UndergroundBrains.MononobeNoFuto::new);
        add("toyosatomimi_no_miko", "arrow", 0xFFE175, 35,
                new BossSignature(67, Technique.CHORD, 6, 14, "十人之声"),
                role -> new BossSite(role, "神灵庙主殿", "shinreibyou", true,
                        new BlockPos(65, 9, 82), Direction.NORTH, 1000, false),
                UndergroundBrains.ToyosatomimiNoMiko::new);
        add("hutatsuiwa_mamizou", "leaf", 0xE7B254, 38,
                new BossSignature(70, Technique.DOLL, 4, 19, "化狸列阵"),
                role -> new BossSite(role, "妖怪狸之森", "youkai_tanuki_forest", false,
                        new BlockPos(5, 0, -9), Direction.WEST, 15100, false),
                UndergroundBrains.HutatsuiwaMamizou::new);
        add("wakasagihime", "water_drop", 0x7BDBE8, 47,
                new BossSignature(29, Technique.PULSE, 5, 25, "湖水涟漪"),
                role -> new BossSite(role, "柳之运河", "willow_canal", false,
                        new BlockPos(12, 0, 2), Direction.SOUTH, 4500, false),
                UndergroundBrains.Wakasagihime::new);
        add("sekibanki", "medium_orb", 0xF4556E, 43,
                new BossSignature(36, Technique.DOLL, 5, 13, "飞头围攻"),
                role -> new BossSite(role, "人里古玩街", "human_village_curio_shop", true,
                        new BlockPos(15, 1, -4), Direction.SOUTH, 13400, false),
                UndergroundBrains.Sekibanki::new);
        add("imaizumi_kagerou", "kunai", 0xE9A377, 36,
                new BossSignature(42, Technique.BAT, 4, 14, "满月扑袭"),
                role -> new BossSite(role, "竹林满月路", "bamboo_forest_of_the_lost", false,
                        new BlockPos(-24, 0, 16), Direction.WEST, 18000, false),
                UndergroundBrains.ImaizumiKagerou::new);
        add("tsukumo_benben", "note", 0xB592FF, 39,
                new BossSignature(45, Technique.CHORD, 4, 18, "琵琶拨弦"),
                role -> new BossSite(role, "辉针城琵琶台", "shining_needle_castle", true,
                        new BlockPos(162, 167, 188), Direction.NORTH, 15800, false),
                UndergroundBrains.TsukumoBenben::new);
        add("tsukumo_yatsuhashi", "note", 0xFA92AC, 36,
                new BossSignature(45, Technique.CHORD, 5, 16, "古筝流水"),
                role -> new BossSite(role, "辉针城琴台", "shining_needle_castle", true,
                        new BlockPos(142, 151, 246), Direction.NORTH, 10200, false),
                UndergroundBrains.TsukumoYatsuhashi::new);
        add("kijin_seijia", "arrow", 0xF45968, 35,
                new BossSignature(50, Technique.REVERSE, 5, 13, "逆转弹道"),
                role -> new BossSite(role, "辉针城逆转庭", "shining_needle_castle", true,
                        new BlockPos(79, 150, 199), Direction.EAST, 11200, false),
                UndergroundBrains.KijinSeijia::new);
        add("horikawa_raiko", "medium_orb", 0xF46868, 32,
                new BossSignature(66, Technique.PULSE, 8, 17, "和太鼓连打"),
                role -> new BossSite(role, "辉针城雷鼓台", "shining_needle_castle", true,
                        new BlockPos(229, 147, 99), Direction.SOUTH, 8600, false),
                UndergroundBrains.HorikawaRaiko::new);
    }

    private void rainbow() {
        add("seiran", "bullet", 0x70B7F9, 45,
                new BossSignature(32, Technique.GAP, 3, 10, "异次元射击"),
                role -> new BossSite(role, "团子铺北口", "human_village_seiran_ringo", true,
                        new BlockPos(12, 1, -6), Direction.SOUTH, 1800, false),
                RainbowBrains.Seiran::new);
        add("ringo", "ball", 0xFBD252, 44,
                new BossSignature(38, Technique.BLOOM, 5, 26, "团子增幅"),
                role -> new BossSite(role, "团子铺南口", "human_village_seiran_ringo", true,
                        new BlockPos(10, 1, 30), Direction.NORTH, 8200, false),
                RainbowBrains.Ringo::new);
        add("doremy_sweet", "bubble", 0xFF80AF, 43,
                new BossSignature(46, Technique.ECHO, 5, 14, "梦境重叠"),
                role -> new BossSite(role, "梦境草原", "phantom_meadow", false,
                        new BlockPos(0, 0, 0), Direction.EAST, 22500, false),
                RainbowBrains.DoremySweet::new);
        add("kisin_sagume", "arrowhead", 0xD6D4FA, 36,
                new BossSignature(52, Technique.REVERSE, 4, 22, "逆转命运"),
                role -> new BossSite(role, "朝凪山望月台", "sacred_asanagi_mountain", true,
                        new BlockPos(91, 27, 142), Direction.NORTH, 20000, false),
                RainbowBrains.KisinSagume::new);
        add("clownpiece", "star", 0xFF6452, 34,
                new BossSignature(59, Technique.SUN, 5, 20, "狂乱火炬"),
                role -> new BossSite(role, "旧灼热地狱炉前", "nuclear_fusion_furnace", true,
                        new BlockPos(37, 25, 45), Direction.SOUTH, 6000, false),
                RainbowBrains.Clownpiece::new);
        add("junko", "light_orb", 0xFF9048, 33,
                new BossSignature(77, Technique.PURE, 8, 9, "纯化同心环"),
                role -> new BossSite(role, "纯化之野", "phantom_meadow", false,
                        new BlockPos(-30, 0, 12), Direction.SOUTH, 17900, false),
                RainbowBrains.Junko::new);
        add("hecatia_lapislazuli", "medium_orb", 0xEA6097, 34,
                new BossSignature(84, Technique.WORLDS, 5, 13, "三界交替"),
                role -> new BossSite(role, "彼岸三界路", "higan", false,
                        new BlockPos(36, 0, -24), Direction.SOUTH, 19200, false),
                RainbowBrains.HecatiaLapislazuli::new);
        add("eternity_larva", "butterfly", 0xA3F95B, 48,
                new BossSignature(29, Technique.BLOOM, 6, 23, "蝶翼振动"),
                role -> new BossSite(role, "常夏洞口", "eternity_larva_cave", true,
                        new BlockPos(11, 18, 14), Direction.WEST, 6200, false),
                RainbowBrains.EternityLarva::new);
        add("sakata_nemuno", "kunai", 0xF06151, 41,
                new BossSignature(36, Technique.CUT, 3, 17, "山姥刀锋"),
                role -> new BossSite(role, "山姥林道", "youkai_tree_sea", false,
                        new BlockPos(10, 0, -8), Direction.WEST, 9900, false),
                RainbowBrains.SakataNemuno::new);
        add("komano_aunn", "ball", 0x82E7AA, 43,
                new BossSignature(41, Technique.DOLL, 3, 23, "狛犬对守"),
                role -> new BossSite(role, "博丽神社狛犬前", "hakurei_shrine", true,
                        new BlockPos(54, 1, 45), Direction.SOUTH, 11300, false),
                RainbowBrains.KomanoAunn::new);
        add("yatadera_narumi", "amulet", 0xFB8264, 42,
                new BossSignature(48, Technique.SEAL, 5, 19, "地藏雪阵"),
                role -> new BossSite(role, "魔法森林石径", "forest_of_magic", false,
                        new BlockPos(-16, 0, -4), Direction.EAST, 9000, false),
                RainbowBrains.YataderaNarumi::new);
        add("nishida_satono", "leaf", 0x8FF17B, 38,
                new BossSignature(50, Technique.CROSS, 4, 20, "茗荷舞步"),
                role -> new BossSite(role, "后山左舞台", "hakurei_shrine_back_mountain", false,
                        new BlockPos(-7, 0, 4), Direction.EAST, 4700, false),
                RainbowBrains.NishidaSatono::new);
        add("teireida_mai", "leaf", 0xF7949F, 37,
                new BossSignature(50, Technique.WIND, 6, 19, "竹叶舞步"),
                role -> new BossSite(role, "后山右舞台", "hakurei_shrine_back_mountain", false,
                        new BlockPos(21, 0, 8), Direction.WEST, 10700, false),
                RainbowBrains.TeireidaMai::new);
        add("matara_okina", "butterfly", 0xFFDB65, 33,
                new BossSignature(74, Technique.GAP, 6, 11, "后户开门"),
                role -> new BossSite(role, "后山秘境", "hakurei_shrine_back_mountain", false,
                        new BlockPos(12, 0, -12), Direction.SOUTH, 17000, false),
                RainbowBrains.MataraOkina::new);
        add("ebisu_eika", "pellet", 0xA2DCED, 47,
                new BossSignature(30, Technique.PILLAR, 3, 22, "石塔叠落"),
                role -> new BossSite(role, "赛之河原", "sai_no_kawara", false,
                        new BlockPos(-2, 0, 10), Direction.NORTH, 10400, false),
                RainbowBrains.EbisuEika::new);
        add("ushizaki_urumi", "water_drop", 0x70BEFA, 41,
                new BossSignature(37, Technique.MINE, 4, 19, "牛鬼沉石"),
                role -> new BossSite(role, "三途河浅滩", "sanzu_river", false,
                        new BlockPos(-30, 0, -14), Direction.SOUTH, 21800, false),
                RainbowBrains.UshizakiUrumi::new);
        add("niwatari_kutaka", "rice", 0xFFF4B0, 42,
                new BossSignature(42, Technique.CROSS, 3, 15, "关门试炼"),
                role -> new BossSite(role, "瀑布上游", "nine_heaven_waterfall", false,
                        new BlockPos(14, 0, -22), Direction.WEST, 1500, false),
                RainbowBrains.NiwatariKutaka::new);
        add("kitcho_yachie", "oval", 0x7CDAAD, 39,
                new BossSignature(48, Technique.PREDICT, 5, 11, "龙纹追击"),
                role -> new BossSite(role, "三途河洄湾", "sanzu_river", false,
                        new BlockPos(32, 0, -22), Direction.EAST, 13400, false),
                RainbowBrains.KitchoYachie::new);
        add("joutougu_mayumi", "arrow", 0xE59865, 37,
                new BossSignature(55, Technique.TURRET, 4, 15, "埴轮弓阵"),
                role -> new BossSite(role, "无缘塚守卫道", "muenzuka", false,
                        new BlockPos(7, 0, 20), Direction.NORTH, 9500, false),
                RainbowBrains.JoutouguMayumi::new);
        add("haniyasushin_keiki", "needle", 0x73E5E6, 35,
                new BossSignature(68, Technique.DOLL, 5, 20, "偶像造形"),
                role -> new BossSite(role, "无缘塚造形场", "muenzuka", false,
                        new BlockPos(-17, 0, -10), Direction.EAST, 5400, false),
                RainbowBrains.HaniyasushinKeiki::new);
        add("kurokoma_saki", "fireball", 0xF79C44, 30,
                new BossSignature(72, Technique.BAT, 5, 9, "天马疾驰"),
                role -> new BossSite(role, "中有之道", "road_of_the_middle", false,
                        new BlockPos(14, 0, 3), Direction.SOUTH, 10800, false),
                RainbowBrains.KurokomaSaki::new);
        add("goutokuzi_mike", "ball", 0xFFC86B, 46,
                new BossSignature(30, Technique.REVERSE, 3, 18, "招财引弹"),
                role -> new BossSite(role, "守矢索道站前", "moriya_cable_station", true,
                        new BlockPos(12, 1, -5), Direction.SOUTH, 2800, false),
                RainbowBrains.GoutokuziMike::new);
        add("yamashiro_takane", "leaf", 0x71DC6E, 43,
                new BossSignature(39, Technique.TURRET, 3, 20, "山童伏击"),
                role -> new BossSite(role, "山童树海", "youkai_tree_sea", false,
                        new BlockPos(-24, 0, 22), Direction.EAST, 6500, false),
                RainbowBrains.YamashiroTakane::new);
        add("komakusa_sannyo", "bubble", 0xBA8DF0, 45,
                new BossSignature(44, Technique.ECLIPSE, 6, 15, "烟幕回流"),
                role -> new BossSite(role, "秘天崖烟霞", "secret_heaven_cliff", false,
                        new BlockPos(-2, 0, 7), Direction.NORTH, 13500, false),
                RainbowBrains.KomakusaSannyo::new);
        add("tamatsukuri_misumaru", "yin_yang", 0x8AD3FF, 40,
                new BossSignature(50, Technique.ORBIT, 7, 16, "勾玉连环"),
                role -> new BossSite(role, "地虹洞玉石道", "earthly_rainbow_cave", false,
                        new BlockPos(6, 0, -3), Direction.WEST, 5000, false),
                RainbowBrains.TamatsukuriMisumaru::new);
        add("kudamaki_tsukasa", "rice", 0xFFE5A3, 36,
                new BossSignature(49, Technique.BLIND, 5, 14, "狐火诱导"),
                role -> new BossSite(role, "天狗聚落斜径", "tengu_settlement", false,
                        new BlockPos(5, 0, 17), Direction.NORTH, 12800, false),
                RainbowBrains.KudamakiTsukasa::new);
        add("iizunamaru_megumu", "star", 0x83BFFF, 32,
                new BossSignature(56, Technique.COMET, 4, 14, "星降山巅"),
                role -> new BossSite(role, "大天狗高台", "tengu_settlement", false,
                        new BlockPos(-19, 0, -28), Direction.SOUTH, 22000, false),
                RainbowBrains.IizunamaruMegumu::new);
        add("tenkyu_chimata", "star", 0xF179D2, 35,
                new BossSignature(68, Technique.QUEST, 7, 19, "无主交易"),
                role -> new BossSite(role, "天上虹市", "tenjo_roof", false,
                        new BlockPos(2, 0, 4), Direction.EAST, 1000, false),
                RainbowBrains.TenkyuChimata::new);
        add("himemushi_momoyo", "needle", 0xB28BEA, 33,
                new BossSignature(75, Technique.PILLAR, 6, 13, "矿脉崩裂"),
                role -> new BossSite(role, "虹龙洞山壁", "rainbow_dragon_cave", false,
                        new BlockPos(12, 0, -28), Direction.WEST, 4500, false),
                RainbowBrains.HimemushiMomoyo::new);
    }
}
