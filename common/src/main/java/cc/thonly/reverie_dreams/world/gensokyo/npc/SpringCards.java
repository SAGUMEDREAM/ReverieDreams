package cc.thonly.reverie_dreams.world.gensokyo.npc;

import java.util.List;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.DuelPatterns.Book;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.DuelPatterns.bend;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.DuelPatterns.drop;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.DuelPatterns.hold;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.DuelPatterns.push;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.DuelPatterns.shot;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.DuelPatterns.speed;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.DuelPatterns.straight;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.DuelPatterns.turn;
import static java.lang.Math.PI;
import static java.lang.Math.abs;
import static java.lang.Math.cos;
import static java.lang.Math.sin;

final class SpringCards {
    private SpringCards() {}

    static void write(Book book) {
        // letty_whiterock
        // 白符「波动光线」
        book.add("touhou/th07/s01_003_hard", "icicle", 0xaef3ff, 11, List.of(13, 13, 22),
                (i, a, u, s, v, t, b) -> shot(
                        4 * u, sin(7 * u + t), .7 * cos(7 * u + t), 3 * u + sin(t + 3 * u), .3 * cos(7 * u + t), .29,
                        bend(2, 2 * sin(t + 7 * u)), bend(9, -3 * sin(t + 7 * u)), straight(17)));

        // chen
        // 仙符「凤凰卵」
        book.add("touhou/th07/s02_001_normal", "oval", 0xf0979a, 9, List.of(13, 18),
                (i, a, u, s, v, t, b) -> shot(
                        (2.4 + .6 * sin(a)) * cos(a), 1.35 * sin(a), .8 * sin(t), 2 * cos(2 * a + t), .25 * s, .2 + .08 * abs(u),
                        hold(5, 2 + i % 3), push(10, .014), straight(20)));

        // 式符「飞翔晴明」
        book.add("touhou/th07/s02_002_normal", "amulet", 0xff9674, 8, List.of(8, 9, 19),
                (i, a, u, s, v, t, b) -> shot(
                        3.5 * sin(t) + .45 * u, cos(2 * t) * u, s, 3 * cos(t) + 1.4 * u, .4 * u, .32,
                        turn(6, -25 * v), turn(15, 17 * v)));

        // 天符「天仙鸣动」
        book.add("touhou/th07/s02_003_normal", "ball", 0xfe7973, 10, List.of(12, 12, 19),
                (i, a, u, s, v, t, b) -> shot(
                        2.3 * cos(a), sin(3 * a + t), 1 + sin(a), 2.8 * cos(a + t), .5 * sin(3 * a), .22 + .07 * s,
                        speed(7 + i % 5, .34), turn(14, s * 11)));

        // 仙符「凤凰展翅」
        book.add("touhou/th07/s02_001_hard", "arrowhead", 0xef95a3, 12, List.of(14, 21),
                (i, a, u, s, v, t, b) -> shot(
                        s * (.4 + .65 * (i / 2)), 1.25 * sin(.8 * (i / 2) + t), abs(u), s * (3.5 - abs(u) * 4), .35 * cos(a), .31,
                        drop(3, .009 * v, 5), turn(9, -13 * s), drop(10, -.008 * v, 6)));

        // 陰陽「道满晴明」
        book.add("touhou/th07/s02_002_hard", "yin_yang", 0xff9477, 10, List.of(13, 17),
                (i, a, u, s, v, t, b) -> shot(
                        s * (1.7 + 1.6 * cos(a + t)), s * sin(a + t), cos(2 * a), 2.3 * sin(a - t) * s, .3 * s, .25,
                        bend(1, 3.1 * s), straight(9), turn(12, -31 * s)));

        // 翔符「飞翔韦驮天」
        book.add("touhou/th07/s02_003_hard", "kunai", 0xd3cc9a, 6, List.of(7, 7, 9, 22),
                (i, a, u, s, v, t, b) -> shot(
                        3.8 * v, .4 * u, i * .26, 2.9 * u - 2 * v, .2 * s, .39,
                        turn(5, 12 * u), turn(10, 18 * v)));

        // 鬼神「飞翔毗沙门天」
        book.add("touhou/th07/s07_002_extra", "arrowhead", 0xccd1a4, 9, List.of(9, 10, 19),
                (i, a, u, s, v, t, b) -> shot(
                        3 * sin(t) + cos(a), sin(a - t), 1.5 * cos(t), -3 * sin(t) + 2 * cos(a + t), .3 * cos(t), .22 + .1 * abs(u),
                        push(2, .018), straight(9), turn(12, 16 * s)));

        // alice
        // 蒼符「博爱的法兰西人偶」
        book.add("touhou/th07/s03_001_normal", "rice", 0xba7ec4, 9, List.of(12, 12, 18),
                (i, a, u, s, v, t, b) -> shot(
                        2.8 * (i / 3 - 1), .55 * (i % 3 - 1) + .5 * cos(t), sin(t + i / 3), 2 * (i % 3 - 1) + sin(t), .3 * (i / 3 - 1), .24,
                        hold(3, 2 + 3 * (i / 3)), turn(13, 9 * (1 - i / 3))));

        // 紅符「红毛的荷兰人偶」
        book.add("touhou/th07/s03_002_normal", "arrowhead", 0x899fea, 8, List.of(10, 15),
                (i, a, u, s, v, t, b) -> shot(
                        2 * s + 1.4 * cos(2 * a + t), 1.2 * sin(2 * a + t), .5 * s, -2 * s + cos(2 * a), .4 * sin(2 * a), .27,
                        bend(3, 3 * s), straight(11), turn(14, -16 * s)));

        // 闇符「雾之伦敦人偶」
        book.add("touhou/th07/s03_003_normal", "bubble", 0x9a94fa, 10, List.of(13, 19),
                (i, a, u, s, v, t, b) -> shot(
                        3.8 * u, .95 * sin(3 * a + t), 1 + cos(3 * a + t), 2 * u + sin(2 * t), .35 * s, .15 + .04 * abs(u),
                        hold(5 + i % 3, 4), speed(13 + i % 4, .31)));

        // 咒詛「魔彩光的上海人偶」
        book.add("touhou/th07/s03_004_normal", "short_laser", 0x68c7dc, 9, List.of(10, 10, 24),
                (i, a, u, s, v, t, b) -> shot(
                        3 * cos(t + 2 * PI*(i / 3) / 3), sin(t + 2 * PI*(i / 3) / 3), .6 * (i % 3), 2.1 * (i % 3 - 1) - cos(t), .45 * (i / 3 - 1), .35,
                        turn(9, 12 * (1 - i % 3))));

        // 操符「少女文乐」
        book.add("touhou/th07/s03_001_hard", "needle", 0xb77ec7, 8, List.of(9, 10, 21),
                (i, a, u, s, v, t, b) -> shot(
                        3.4 * u, 1.2 - .6 * (i % 4), cos(t) * u, 2 * sin(2 * a + t), .4 * u, .24,
                        hold(2 + i % 4, 6), drop(12, -.009 * s, 6)));

        // 蒼符「博爱的法兰西人偶 -Hard-」
        book.add("touhou/th07/s03_002_hard", "amulet", 0xc47cbd, 12, List.of(15, 20),
                (i, a, u, s, v, t, b) -> shot(
                        (i / 4 - 1) * 2.5 + cos(3 * a + t), sin(3 * a + t), sin(t) * s, -2 * (i / 4 - 1) + 1.2 * cos(a), .4 * sin(a), .27,
                        turn(5, 13 * s), hold(9, 2 + i % 4), turn(16, -21 * s)));

        // 白符「白垩的俄罗斯人偶」
        book.add("touhou/th07/s03_003_hard", "icicle", 0x96d1ff, 11, List.of(13, 22),
                (i, a, u, s, v, t, b) -> shot(
                        (1 + i % 3) * cos(a + t), (1 - .2 * (i % 3)) * sin(a + t), .5 * (i % 3), u * (3 - i % 3), .3 * s, .21 + .03 * (i % 3),
                        speed(6 + 3 * (i % 3), .36), turn(15, 13 * u)));

        // 廻符「轮回的西藏人偶」
        book.add("touhou/th07/s03_004_hard", "ball", 0x8ca1e8, 10, List.of(11, 18),
                (i, a, u, s, v, t, b) -> shot(
                        2.8 * cos(a - t), sin(a - t), 1 + sin(a + t), 2 * sin(a + 2 * t), .3 * cos(a + 2 * t), .27,
                        bend(1, 3.5 * v), bend(10, -4 * v), straight(19)));

        // 咒詛「魔彩光的上海人偶 -Hard-」
        book.add("touhou/th07/s03_005_hard", "short_laser", 0x73beff, 12, List.of(13, 15, 23),
                (i, a, u, s, v, t, b) -> shot(
                        2.9 * s + .8 * cos(3 * a + t), 1.2 * sin(3 * a + t), .5 * (i % 3), -2 * s + 1.7 * (i % 3 - 1), .4 * sin(a), .31,
                        hold(4, 3 * (i % 3) + 1), turn(12, 18 * s)));

        // lunasa_prismriver
        // 弦奏「瓜奈里·德尔·杰苏」
        book.add("touhou/th07/s04_002_normal", "note", 0xa78aeb, 8, List.of(9, 11, 17),
                (i, a, u, s, v, t, b) -> shot(
                        3.4 * u, .35 * (i % 4 - 2) + .55 * sin(t + PI*u), 0, 2 * u + .95 * sin(2 * t), .45 * sin(PI*u + t), .27,
                        bend(3, 1.8 * sin(PI*u)), straight(12)));

        // 神弦「斯特拉迪瓦里」
        book.add("touhou/th07/s04_002_hard", "needle", 0xaa8ced, 12, List.of(16, 19),
                (i, a, u, s, v, t, b) -> shot(
                        (i % 4 - 1.5) * 1.9, (i / 4 - 1) * cos(t + i % 4), sin(PI*u), 3 * u * cos(t), .3 * s, .23 + .03 * (i % 4),
                        turn(6, s * 12), turn(10, -24 * s), turn(14, 12 * s)));

        // merlin_prismriver
        // 管霊「日野幻灵」
        book.add("touhou/th07/s04_003_normal", "note", 0xff9976, 7, List.of(7, 8, 18),
                (i, a, u, s, v, t, b) -> shot(
                        (1.4 + sin(t)) * cos(a), .75 * sin(a), .4 * cos(t), 3.6 * cos(a) + sin(t), .5 * sin(a), .2,
                        push(2, .018), straight(13)));

        // 冥管「幽灵克利福德」
        book.add("touhou/th07/s04_003_hard", "medium_orb", 0xff9976, 9, List.of(10, 9, 22),
                (i, a, u, s, v, t, b) -> shot(
                        3 * sin(t) + .65 * u, .8 * cos(2 * a + t), .8 * u * u, 3 * u + cos(2 * t), .28 * cos(a), .25 + .06 * sin(a + t),
                        bend(3, 2.6 * v), straight(10), speed(13, .38)));

        // lyrica_prismriver
        // 冥鍵「法吉奥里冥奏」
        book.add("touhou/th07/s04_004_normal", "pellet", 0xbbd188, 9, List.of(8, 9, 19),
                (i, a, u, s, v, t, b) -> shot(
                        3.6 * u, i % 2 - .5, 1 + .6 * sin(t + i), 2.8 * u + v, .3 * s, .29,
                        hold(2, (i + b) % 5 + 1), turn(9, -9 * v)));

        // 鍵霊「贝森朵夫神奏」
        book.add("touhou/th07/s04_004_hard", "note", 0xbed287, 10, List.of(10, 11, 20),
                (i, a, u, s, v, t, b) -> shot(
                        (i % 5 - 2) * 1.7, i / 5 * 1.5 - .75, .3 * (i % 5), 1.5 * ((i + b) % 5 - 2), .25 * u, .28,
                        speed(4 + i % 5, .39 - .03 * (i % 5)), turn(12, s * 12)));

        // prismriver
        // 合葬「棱镜协奏曲」
        book.add("touhou/th07/s04_005_normal", "note", 0xcbb8ff, 12, List.of(14, 20),
                (i, a, u, s, v, t, b) -> shot(
                        2.6 * (i % 3 - 1) + cos(a + t), sin(a + t), sin(3 * a), 3 * cos(a + t + 2 * PI*(i % 3) / 3), .4 * sin(3 * a), .24 + .04 * (i % 3),
                        turn(9, (i % 3 - 1) * 15)));

        // 大合葬「灵车大协奏曲」
        book.add("touhou/th07/s04_006_normal", "ball", 0xdcaba5, 12, List.of(12, 15, 23),
                (i, a, u, s, v, t, b) -> shot(
                        3.6 * u, cos(a * 3 + t), 1 - abs(u), 3 * sin(3 * a - t), .4 * cos(3 * a - t), .26,
                        hold(4, 1 + i % 3 * 4), push(14, .01), straight(21)));

        // 騒符「现场骚灵现象」
        book.add("touhou/th07/s04_001_hard", "pellet", 0xd0d1b2, 9, List.of(7, 9, 10, 21),
                (i, a, u, s, v, t, b) -> shot(
                        3 * sin(t + i * i), cos(a + t * i), sin(t + i), 2.5 * cos(a * 4 + t), .35 * s, .29 + .05 * sin(t * i),
                        turn(5, 19 * sin(i + t)), turn(11, -23 * cos(a + t))));

        // 騒葬「斯提吉斯河岸」
        book.add("touhou/th07/s04_005_hard", "water_drop", 0x5eadff, 10, List.of(12, 17),
                (i, a, u, s, v, t, b) -> shot(
                        3.7 * u, s * .6 + .45 * sin(t + 3 * u), 1.4 * sin(a), -2 * u + v, .3 * cos(4 * a + t), .25,
                        bend(2, 2.4 * cos(3 * u + t)), straight(13)));

        // 大合葬「灵车大协奏曲·改」
        book.add("touhou/th07/s04_006_hard", "note", 0xcbb8ff, 12, List.of(12, 12, 26),
                (i, a, u, s, v, t, b) -> shot(
                        (2.5 + cos(3 * a + t)) * cos(a - t), 1.3 * sin(a - t), .5 * (i % 3), 1.7 * (i % 3 - 1) + cos(4 * a + t), .35 * sin(4 * a), .25,
                        turn(4, 23 * s), hold(7, 2 + i % 3 * 2), turn(14, -26 * s), speed(16, .37)));

        // youmu
        // 狱界剑「二百由旬的一闪」
        book.add("touhou/th07/s05_002_normal", "short_laser", 0xbae9eb, 11, List.of(22, 19),
                (i, a, u, s, v, t, b) -> shot(
                        4 * u, v * u, u * u, 3.5 * u, -.35 * v * u, .42,
                        hold(1, 1 + i / 2), turn(9, 7 * v)));

        // 人界剑「悟入幻想」
        book.add("touhou/th07/s05_004_normal", "kunai", 0xa3bbe2, 8, List.of(11, 17),
                (i, a, u, s, v, t, b) -> shot(
                        s * (3 - 2 * u * u), .9 * sin(a + t), sin(t) * s, s * 1.8 * sin(t), .45 * u, .25,
                        bend(3, -2 * s), straight(11), turn(13, 19 * s)));

        // 狱炎剑「业风闪影阵」
        book.add("touhou/th07/s05_002_hard", "arrowhead", 0xd88f6c, 12, List.of(15, 23),
                (i, a, u, s, v, t, b) -> shot(
                        s * 3.6, u, 1.5 * (1 - u * u), 3 * u - 1.5 * s, .35 * s, .31,
                        turn(6, -18 * s), turn(11, 29 * s), speed(13, .41)));

        // 修罗剑「现世妄执」
        book.add("touhou/th07/s05_003_hard", "throwing_knife", 0xb6e9e8, 9, List.of(9, 11, 20),
                (i, a, u, s, v, t, b) -> shot(
                        3.5 * u, u * sin(2 * t), cos(PI*u), -3 * u + sin(t), .22 * u, .33,
                        hold(3, 1 + abs(i - 4)), turn(10, 27 * u)));

        // 人世剑「大悟显晦」
        book.add("touhou/th07/s05_004_hard", "needle", 0x7edee9, 10, List.of(12, 18),
                (i, a, u, s, v, t, b) -> shot(
                        3.5 * cos(a + t), sin(a + t), .7 * s, 3 * u * cos(t), .4 * u * sin(t), .25 + .07 * s,
                        turn(5, 17 * v), hold(8, 4), speed(13, .44)));

        // 亡乡「亡我乡 -宿罪-」
        book.add("touhou/th07/s06_002_normal", "sakura_petal", 0xa5b7e4, 10, List.of(13, 19),
                (i, a, u, s, v, t, b) -> shot(
                        3.8 * u, cos(5 * u + t), 1 + abs(u), 2.2 * sin(a - t), .28 * cos(a), .23,
                        drop(3, -.005, 7), hold(10, 4), turn(16, 16 * s)));

        // 亡乡「亡我乡 -无道之道-」
        book.add("touhou/th07/s06_002_hard", "kunai", 0x9bebd4, 8, List.of(8, 9, 22),
                (i, a, u, s, v, t, b) -> shot(
                        3 * v * (1 - u * u), 1.25 * u, sin(t + u), -2 * v + 2 * sin(a), .35 * s, .32,
                        turn(4, 30 * v), turn(8, -52 * v), turn(13, 19 * v)));

        // yuyuko
        // 幽曲「弘川之藏 -亡灵-」
        book.add("touhou/th07/s06_005_normal", "sakura_petal", 0xce9eed, 11, List.of(14, 18),
                (i, a, u, s, v, t, b) -> shot(
                        3.4 * cos(a + t), 1.35 * sin(a + t), 1 + cos(2 * a), 2 * cos(3 * a - t), .4 * sin(a), .2,
                        bend(2, 1.7 * s), straight(11), drop(12, -.005, 7)));

        // 「反魂蝶 -参分咲-」
        book.add("touhou/th07/s06_007_normal", "butterfly", 0xec94d3, 12, List.of(15, 20),
                (i, a, u, s, v, t, b) -> shot(
                        s * (1.7 + 1.55 * cos(2 * a)), 1.2 * sin(4 * a), .6 * cos(t), s * (2 + cos(3 * a + t)), .38 * sin(3 * a + t), .24,
                        bend(3, -2.5 * s), bend(11, 3 * s), straight(18)));

        // 幽曲「弘川之藏 -幻灵-」
        book.add("touhou/th07/s06_005_hard", "light_orb", 0xd19eec, 9, List.of(10, 13, 19),
                (i, a, u, s, v, t, b) -> shot(
                        (2 + sin(3 * a)) * cos(t + a), cos(3 * a + t), 1 + sin(a), 2.5 * cos(a - t), .4 * sin(2 * a), .21 + .03 * s,
                        hold(4, 2 + i % 3 * 3), turn(14, -13 * v)));

        // 「反魂蝶 -伍分咲-」
        book.add("touhou/th07/s06_007_hard", "butterfly", 0xeb93d2, 14, List.of(15, 18, 24),
                (i, a, u, s, v, t, b) -> shot(
                        (2 + 1.7 * cos(5 * a + t)) * cos(a), (1 + .4 * cos(5 * a + t)) * sin(a), .4 * s, -2.8 * cos(a + t), .5 * sin(a + t), .22 + .04 * cos(5 * a),
                        drop(1, .005 * s, 6), turn(9, s * 24), drop(10, -.006 * s, 8), turn(18, -24 * s)));

        // ran
        // 式神「十二神将的宴席」
        book.add("touhou/th07/s07_004_extra", "amulet", 0xff9e80, 12, List.of(16, 22),
                (i, a, u, s, v, t, b) -> shot(
                        3.5 * cos(a + t), 1.35 * sin(a + t), 1 + sin(3 * a), 2.5 * cos(a + t + PI/3), .35 * sin(a + t + PI/3), .26,
                        hold(2, 1 + (i + b) % 6), turn(10, 13 * v)));

        // 式輝「狐狸妖怪激光」
        book.add("touhou/th07/s07_005_extra", "short_laser", 0xaed3c0, 9, List.of(11, 21),
                (i, a, u, s, v, t, b) -> shot(
                        3.7 * u, 1.15 - 2 * u * u, sin(t + u), 3 * sin(t + PI*u), .25 * u, .35,
                        turn(7, 16 * sin(t + PI*u))));

        // 式輝「四面楚歌魅惑」
        book.add("touhou/th07/s07_006_extra", "heart", 0xf07a72, 12, List.of(13, 22),
                (i, a, u, s, v, t, b) -> shot(
                        3 * cos(i / 3 * PI/2) + .7 * (i % 3 - 1), 1.1 * sin(i / 3 * PI/2), cos(t + i), -2 * cos(i / 3 * PI/2) + sin(t + a), .38 * s, .23,
                        bend(3, 2.8 * s), straight(13)));

        // 式輝「天狐公主 -Illusion-」
        book.add("touhou/th07/s07_007_extra", "butterfly", 0xf0a6a2, 9, List.of(9, 13, 21),
                (i, a, u, s, v, t, b) -> shot(
                        3 * sin(PI*u + t), cos(2 * PI*u + t), cos(a), 2 * u * cos(t), .5 * sin(a), .24,
                        hold(5, 3 + i % 3), turn(12, 21 * u), speed(16, .34)));

        // 式弾「究极佛教徒」
        book.add("touhou/th07/s07_008_extra", "ball", 0xfe877a, 10, List.of(11, 19),
                (i, a, u, s, v, t, b) -> shot(
                        3 * cos(a), sin(a), sin(t + 2 * a), 3 * cos(a + PI), .38 * sin(a + PI), .18 + .02 * (i % 5),
                        push(2, .01), straight(14), turn(17, 24 * s)));

        // 式弾「单方面接触」
        book.add("touhou/th07/s07_009_extra", "needle", 0xcedfa9, 8, List.of(8, 8, 20),
                (i, a, u, s, v, t, b) -> shot(
                        3.7 * v, .32 * (i - 3), .3 * i, 3 * u - v, .25 * s, .32,
                        bend(2, -2.6 * v), straight(9), turn(14, 26 * v)));

        // 式神「橙」
        book.add("touhou/th07/s07_010_extra", "amulet", 0xffa57c, 8, List.of(7, 9, 20),
                (i, a, u, s, v, t, b) -> shot(
                        3.7 * sin(2 * t), sin(a + t), cos(t) + u, -1.9 * sin(2 * t) + 1.35 * cos(a), .32 * cos(t), .33,
                        turn(5, 20 * s), turn(10, -26 * s), turn(15, 12 * s)));

        // 「狐狗狸大人的契约」
        book.add("touhou/th07/s07_011_extra", "yin_yang", 0xf28371, 9, List.of(11, 13, 20),
                (i, a, u, s, v, t, b) -> shot(
                        (i % 3 - 1) * 3, i / 3 - 1, cos(t + i), 2.3 * sin(t + 2 * PI*(i % 3) / 3), .38 * (1 - i / 3), .26,
                        hold(2, 3 + i / 3 * 3), turn(13, (1 - i % 3) * 18)));

        // 幻神「饭纲权现降临」
        book.add("touhou/th07/s07_012_extra", "fireball_glowy", 0xffcc55, 9, List.of(10, 11, 23),
                (i, a, u, s, v, t, b) -> shot(
                        3.6 * u, 1.4 - 2 * abs(u), sin(PI*u + t), 2.8 * cos(3 * a + t), .35 * sin(3 * a + t), .29,
                        drop(2, -.008, 6), turn(9, -20 * u), push(11, .009), straight(20)));
    }
}
