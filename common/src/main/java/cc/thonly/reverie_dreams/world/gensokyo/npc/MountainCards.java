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

final class MountainCards {
    private MountainCards() {}

    static void write(Book book) {
        // aki_minoriko
        // 丰符「大年收获者」
        book.add("touhou/th10/s01_007_normal", "rice", 0xfc9670, 10, List.of(13, 19),
                (i, a, u, s, v, t, b) -> shot(
                        3.4 * u, 1.1 - .65 * abs(u), sin(t + PI*u), 2.6 * u + sin(t), .25 * s, .24,
                        drop(2, -.007, 6), turn(9, 9 * v), drop(10, .006, 7)));

        // 丰收「谷物神的允诺」
        book.add("touhou/th10/s01_008_hard", "leaf", 0xcb9aba, 12, List.of(14, 22),
                (i, a, u, s, v, t, b) -> shot(
                        (i / 4 - 1) * 2.8 + .35 * s, .6 * (i % 4 - 1.5), .4 * cos(t), 2.6 * sin(3 * a + t), .3 * u, .22,
                        hold(3, 2 + i % 4 * 2), bend(12, 1.9 * s), straight(19)));

        // kagiyama_hina
        // 厄符「厄运」
        book.add("touhou/th10/s02_011_normal", "amulet", 0xd7588d, 9, List.of(12, 18),
                (i, a, u, s, v, t, b) -> shot(
                        3.3 * cos(a + t), sin(a + t), 1 + cos(a), 2.4 * sin(a - t), .4 * cos(a - t), .24,
                        bend(1, 3 * v), straight(12), turn(14, -22 * v)));

        // 厄符「厄神大人的生理节律」
        book.add("touhou/th10/s02_012_hard", "ball", 0x8b9fdb, 10, List.of(9, 16, 11, 22),
                (i, a, u, s, v, t, b) -> shot(
                        3.6 * u, sin(2 * PI*u + t), sin(a), 2.8 * u + sin(2 * t), .3 * cos(2 * a + t), .24 + .06 * sin(t + a),
                        speed(6, .15 + .07 * cos(a + t)), speed(13, .32)));

        // 疵符「破裂的护符」
        book.add("touhou/th10/s02_015_normal", "amulet", 0xe3779a, 8, List.of(10, 17),
                (i, a, u, s, v, t, b) -> shot(
                        s * (1.3 + abs(u)), u, cos(a + t), s * (2.8 + cos(t)), .4 * u, .26,
                        turn(6, -32 * s), turn(14, 26 * s)));

        // 疵痕「损坏的护符」
        book.add("touhou/th10/s02_016_hard", "amulet", 0x8eb0e2, 12, List.of(15, 21),
                (i, a, u, s, v, t, b) -> shot(
                        s * (.6 + .55 * (i / 2)), u + .32 * s, .3 * (i / 2), 3 * sin(a - t), .3 * cos(t), .27,
                        hold(4, 2 + i % 3 * 2), turn(11, -29 * s), turn(18, 36 * s)));

        // 恶灵「厄运之轮」
        book.add("touhou/th10/s02_019_normal", "medium_orb", 0xa994c9, 12, List.of(14, 19),
                (i, a, u, s, v, t, b) -> shot(
                        (2.5 + cos(4 * a)) * cos(a + t), 1.2 * sin(a + t), sin(4 * a), 2.8 * cos(a + 2 * t), .35 * sin(a + 2 * t), .25,
                        bend(2, 4 * v), straight(11), turn(13, -36 * v)));

        // 悲运「大钟婆之火」
        book.add("touhou/th10/s02_020_hard", "fireball", 0xe66a65, 10, List.of(10, 14, 22),
                (i, a, u, s, v, t, b) -> shot(
                        3.3 * u, 1.3 - 2.3 * u * u, cos(t + u), 2.5 * sin(PI*u + 2 * t), .35 * cos(PI*u), .24,
                        drop(1, -.009, 6), turn(7, 15 * s), drop(9, .01, 7)));

        // 创符「痛苦之流」
        book.add("touhou/th10/s02_023_normal", "rice", 0xcdb9e0, 11, List.of(11, 17),
                (i, a, u, s, v, t, b) -> shot(
                        3.6 * u, .8 * sin(9 * u + t), .45 * s, 2.5 * u + sin(PI*u - t), .34 * s, .28,
                        turn(3, 18 * v), turn(7, -32 * v), turn(11, 19 * v), speed(14, .37)));

        // 创符「流放人偶」
        book.add("touhou/th10/s02_024_hard", "amulet", 0x6d85de, 10, List.of(12, 19),
                (i, a, u, s, v, t, b) -> shot(
                        3.4 * u, -.75 + .45 * cos(a + t), 1 + sin(a + t), 2.5 * sin(a - t), .3 * u, .26,
                        bend(1, 2.3 * cos(a + t)), straight(10), drop(12, .005, 6)));

        // kawasiro_nitori
        // 光学「光学迷彩」
        book.add("touhou/th10/s03_027_normal", "water_drop", 0x5abbff, 10, List.of(12, 18),
                (i, a, u, s, v, t, b) -> shot(
                        s * (2.5 + .85 * cos(2 * a + t)), sin(2 * a + t), sin(t) * s, 2.5 * u + .75 * s, .34 * cos(a + t), .27,
                        turn(5, -19 * s), turn(11, 38 * s), turn(17, -19 * s)));

        // 光学「水迷彩」
        book.add("touhou/th10/s03_028_hard", "bubble", 0x56b3fc, 12, List.of(16, 24),
                (i, a, u, s, v, t, b) -> shot(
                        3.7 * u, sin(2 * PI*u - t), cos(2 * PI*u - t), 3.6 * cos(2 * a + t), .35 * s, .24,
                        bend(2, 2.9 * sin(a + t)), straight(11), turn(13, -26 * sin(a + t))));

        // 洪水「泥浆泛滥」
        book.add("touhou/th10/s03_031_normal", "water_drop", 0x3696ff, 11, List.of(12, 19),
                (i, a, u, s, v, t, b) -> shot(
                        3.8 * u, -.8 + .38 * cos(3 * a + t), 1 + sin(a - t), 2.7 * u - v, .32 * cos(a), .2 + .06 * abs(u),
                        drop(2, .012, 7), drop(9, -.008, 10)));

        // 洪水「冲积梦魇」
        book.add("touhou/th10/s03_032_hard", "bubble", 0x3697ff, 12, List.of(12, 14, 22),
                (i, a, u, s, v, t, b) -> shot(
                        3.5 * sin(a + t), .8 * cos(2 * a - t), 1.5 * cos(a + t), 2.7 * cos(3 * a + t), .4 * u, .23,
                        speed(5, .13), push(8, .021), straight(19), turn(20, 14 * s)));

        // 水符「河童之河口浪潮」
        book.add("touhou/th10/s03_035_normal", "water_drop", 0x56b3fc, 12, List.of(13, 20),
                (i, a, u, s, v, t, b) -> shot(
                        s * (3.7 - .5 * (i / 2)), 1.25 * sin(PI*abs(u) - t), abs(u), -2.4 * s + cos(2 * t), .4 * cos(a), .28,
                        bend(1, 2.8 * s), straight(9), turn(13, -23 * s)));

        // 水符「河童之山洪暴发」
        book.add("touhou/th10/s03_036_hard", "bubble", 0x3596ff, 10, List.of(9, 9, 20),
                (i, a, u, s, v, t, b) -> shot(
                        3.4 * u, 1.35 - .55 * abs(u), 1.4 * abs(u), 2.5 * u + 1.2 * sin(t), .3 * s, .29,
                        drop(1, -.015, 6), drop(7, .012, 9), speed(14, .39)));

        // 河童「妖怪黄瓜」
        book.add("touhou/th10/s03_039_normal", "leaf", 0xa996a5, 9, List.of(10, 13, 21),
                (i, a, u, s, v, t, b) -> shot(
                        3 * cos(t) + .6 * u, 1.15 * u, .45 * s, 3.3 * sin(2 * a - t), .35 * u, .26,
                        turn(3, 14 * s), turn(8, -29 * s), turn(13, 21 * s)));

        // 河童「延展手臂」
        book.add("touhou/th10/s03_040_hard", "oval", 0x6ea0ea, 8, List.of(9, 11, 23),
                (i, a, u, s, v, t, b) -> shot(
                        3.1 * s, .25 * u, (i / 2) * .7, -1.8 * s + 1.1 * u, .3 * cos(t), .19,
                        push(1, .018), straight(11), turn(12, 19 * s)));

        // aya
        // 岐符「天之八衢」
        book.add("touhou/th10/s04_043_normal", "leaf", 0x9be7d3, 8, List.of(8, 9, 21),
                (i, a, u, s, v, t, b) -> shot(
                        3.6 * cos(a + t), 1.2 * sin(a + t), sin(2 * a), 3.3 * cos(a + t + s * PI/4), .38 * sin(a + t), .31,
                        turn(8, 19 * s), turn(14, -23 * s)));

        // 岐符「猿田彦神之岔路」
        book.add("touhou/th10/s04_044_hard", "arrowhead", 0xb8e5e8, 10, List.of(10, 12, 17),
                (i, a, u, s, v, t, b) -> shot(
                        3.6 * u, u * v, cos(a), 3.2 * s + sin(t), .32 * u, .32,
                        turn(5, -26 * s), turn(12, 32 * s)));

        // 风神「风神木叶隐身术」
        book.add("touhou/th10/s04_047_normal", "leaf", 0xc5a9ca, 11, List.of(12, 17),
                (i, a, u, s, v, t, b) -> shot(
                        3.8 * u, sin(3 * a + t), cos(t) * u, 2.8 * u + sin(t + a), .35 * cos(3 * a), .28,
                        bend(1, 3.2 * v), straight(8), drop(10, -.006, 5), turn(13, -27 * v)));

        // 风神「天狗颪」
        book.add("touhou/th10/s04_048_hard", "leaf", 0x9de8d4, 10, List.of(9, 12, 19),
                (i, a, u, s, v, t, b) -> shot(
                        3.55 * v - .85 * u, 1.25 * u, sin(a + t), 2.3 * u - 2 * v, .32 * s, .32,
                        drop(1, -.01, 5), push(6, .014), straight(14), turn(15, 19 * v)));

        // 「幻想风靡」
        book.add("touhou/th10/s04_050_normal", "arrowhead", 0x9ae6d2, 6, List.of(6, 7, 7, 19),
                (i, a, u, s, v, t, b) -> shot(
                        3.8 * sin(2 * t), u, cos(t), -3 * sin(2 * t) + 1.5 * u, .24 * u, .42,
                        turn(6, 14 * cos(2 * t)), turn(11, -21 * cos(2 * t))));

        // 「幻想风靡」
        book.add("touhou/th10/s04_051_hard", "needle", 0x9be7d3, 8, List.of(6, 7, 8, 21),
                (i, a, u, s, v, t, b) -> shot(
                        3.6 * v, .8 * sin(a + t), .5 * (i % 4), -2.7 * v + 2.4 * u, .3 * s, .38,
                        speed(4, .49), turn(8, 19 * v), turn(12, -28 * v)));

        // 塞符「山神渡御」
        book.add("touhou/th10/s04_054_normal", "amulet", 0xcfaba4, 9, List.of(10, 14, 20),
                (i, a, u, s, v, t, b) -> shot(
                        3.6 * u, .45 * (i % 3 - 1) + .6 * sin(t), 1.5 * u * u, 2.4 * u + cos(2 * t), .28 * (i / 3 - 1), .3,
                        hold(3, 2 + i % 3 * 2), turn(11, -15 * v)));

        // 塞符「天孙降临」
        book.add("touhou/th10/s04_055_hard", "arrow", 0xd89e87, 12, List.of(13, 16, 20),
                (i, a, u, s, v, t, b) -> shot(
                        3.7 * cos(a), 1.4 - .38 * (i % 3), 1 + sin(a), 2.8 * cos(a + t), .3 * cos(2 * a), .34,
                        drop(1, -.012, 6), drop(7, .012, 6), turn(14, 13 * s)));

        // kochiuya_sanae
        // 秘术「灰色奇术」
        book.add("touhou/th10/s05_058_normal", "amulet", 0x93bdd6, 9, List.of(10, 16, 21),
                (i, a, u, s, v, t, b) -> shot(
                        3.7 * u, sin(a + t), .6 * v, 2.5 * cos(3 * a - t), .25 * u, .25,
                        hold(4, 1 + i % 3 * 3), turn(13, 19 * u)));

        // 秘术「遗忘之祭仪」
        book.add("touhou/th10/s05_059_hard", "amulet", 0xc2b097, 10, List.of(12, 19),
                (i, a, u, s, v, t, b) -> shot(
                        3.3 * cos(a + t), 1.15 * sin(a + t), sin(3 * a + t), 2.8 * cos(a - 2 * t), .35 * sin(a - 2 * t), .24,
                        bend(3, 2.3 * v), hold(10, 4), turn(15, -25 * v)));

        // 奇迹「白昼的客星」
        book.add("touhou/th10/s05_062_normal", "star", 0xc2f98b, 10, List.of(11, 19),
                (i, a, u, s, v, t, b) -> shot(
                        (2.3 + 1.3 * s) * cos(a + t), (1 + .4 * s) * sin(a + t), .4 * v, 3 * cos(a + t + 4 * PI/5), .4 * sin(a + t + 4 * PI/5), .28,
                        turn(7, 16 * s), turn(13, -22 * s)));

        // 奇迹「客星璀璨之夜」
        book.add("touhou/th10/s05_063_hard", "star", 0xc2c0e8, 15, List.of(18, 20),
                (i, a, u, s, v, t, b) -> shot(
                        (1 + i % 3) * cos(a - t), (1.3 - .24 * (i % 3)) * sin(a - t), cos(5 * a), 3.2 * cos(5 * a + t), .35 * sin(5 * a + t), .23,
                        hold(2, 2 + 3 * (i % 3)), speed(12, .36), turn(14, 16 * v)));

        // 开海「海水分开之日」
        book.add("touhou/th10/s05_066_normal", "water_drop", 0x47b8e1, 12, List.of(14, 19),
                (i, a, u, s, v, t, b) -> shot(
                        s * (.5 + .55 * (i / 2)), -.85 + .35 * (i / 2), abs(u), s * (1.2 + 2.4 * abs(u)) + 2.05 * sin(t), .25 * cos(a + t), .25,
                        turn(5, 16 * s), turn(13, -31 * s)));

        // 开海「摩西之奇迹」
        book.add("touhou/th10/s05_067_hard", "bubble", 0x67d4de, 12, List.of(12, 13, 21),
                (i, a, u, s, v, t, b) -> shot(
                        3.7 * s, .5 * (i / 2 - 2), sin(2 * a + t), s * (1.85 + .9 * cos(t)) + 2.45 * sin(t), .32 * u, .26,
                        bend(1, -2.1 * s), straight(9), turn(10, 32 * s), speed(16, .36)));

        // 准备「呼唤神风的星之仪式」
        book.add("touhou/th10/s05_070_normal", "star", 0xb48e8b, 10, List.of(10, 13, 20),
                (i, a, u, s, v, t, b) -> shot(
                        (2.2 + cos(5 * a + t)) * sin(a), cos(a), 1 + sin(t - a), 2.7 * cos(2 * a + t), .35 * s, .23,
                        bend(2, 4 * v), straight(9), turn(14, -32 * v)));

        // 准备「召请建御名方神」
        book.add("touhou/th10/s05_071_hard", "amulet", 0xa3b17c, 12, List.of(13, 20),
                (i, a, u, s, v, t, b) -> shot(
                        (i % 4 - 1.5) * 2.2, i / 4 - 1, 1 + cos(t + i % 4), 2.6 * sin(3 * a + t), .28 * (1 - i / 4), .28,
                        hold(3, 3 + i / 4 * 2), turn(12, 17 * s)));

        // 奇迹「神之风」
        book.add("touhou/th10/s05_074_normal", "leaf", 0x8eefca, 11, List.of(11, 17),
                (i, a, u, s, v, t, b) -> shot(
                        3.8 * sin(a - t), sin(3 * a + t), cos(a), 3.4 * cos(a + t), .32 * sin(a - t), .3,
                        bend(1, 3.1 * v), straight(10), turn(12, -24 * v), speed(15, .4)));

        // 大奇迹「八坂之神风」
        book.add("touhou/th10/s05_075_hard", "star", 0xcad969, 12, List.of(12, 13, 22),
                (i, a, u, s, v, t, b) -> shot(
                        3.6 * cos(2 * a + t), 1.3 * sin(2 * a + t), sin(3 * a), 3.1 * cos(3 * a - t), .4 * sin(3 * a - t), .27,
                        turn(4, 21 * s), bend(7, -3.6 * s), straight(16), speed(17, .39)));

        // yasaka_kanako
        // 神祭「扩大御柱」
        book.add("touhou/th10/s06_078_normal", "oval", 0xb38094, 12, List.of(15, 20),
                (i, a, u, s, v, t, b) -> shot(
                        (i % 4 - 1.5) * (1.6 + .6 * sin(t)), i / 4 - 1, .5 * v, (i % 4 - 1.5) * 2.1 + 1.25 * sin(2 * t), .36 * (i / 4 - 1), .21,
                        push(2, .012), straight(14), turn(15, 11 * s)));

        // 奇祭「目处梃子乱舞」
        book.add("touhou/th10/s06_079_hard", "arrow", 0x9990e1, 10, List.of(10, 12, 20),
                (i, a, u, s, v, t, b) -> shot(
                        s * (2.5 + .85 * cos(t + 2 * a)), sin(2 * a + t), sin(t) * u, 2.8 * cos(a - t), .3 * sin(a), .3,
                        turn(5, 24 * v), turn(12, -36 * v)));

        // 筒粥「神之粥」
        book.add("touhou/th10/s06_082_normal", "rice", 0xda8894, 12, List.of(13, 18),
                (i, a, u, s, v, t, b) -> shot(
                        3.4 * u, -.95 + .3 * (i % 3), .5 * (i / 4), 2.8 * u + sin(2 * t), .4 * cos(3 * a), .23,
                        drop(1, .018, 6), drop(7, -.014, 10), turn(14, 12 * s)));

        // 忘谷「遗忘之谷」
        book.add("touhou/th10/s06_083_hard", "leaf", 0xa883f3, 10, List.of(12, 21),
                (i, a, u, s, v, t, b) -> shot(
                        3.8 * u, 2.2 * abs(u) - 1, sin(3 * a), 2.4 * sin(a - 2 * t), .28 * u, .25,
                        hold(4, 2 + i / 2), bend(11, 2 * v), straight(19)));

        // 贽符「御射山御狩神事」
        book.add("touhou/th10/s06_086_normal", "arrow", 0xd2719f, 9, List.of(10, 13, 23),
                (i, a, u, s, v, t, b) -> shot(
                        3.7 * u, 1.25 * cos(PI*u), 1.4 * abs(u), 1.9 * u + cos(2 * t), .25 * s, .33,
                        turn(6, 11 * u), speed(10, .42), turn(14, -19 * u)));

        // 神秘「葛井之清水」
        book.add("touhou/th10/s06_087_hard", "water_drop", 0x78a1f6, 11, List.of(12, 18),
                (i, a, u, s, v, t, b) -> shot(
                        3.6 * cos(a + t), -.55 + .5 * sin(a + t), 1 + sin(a + t), 2.6 * cos(a - t), .35 * cos(2 * a), .22,
                        drop(1, .016, 7), drop(8, -.013, 10)));

        // 天流「天水奇迹」
        book.add("touhou/th10/s06_090_normal", "water_drop", 0x5787f9, 12, List.of(12, 14, 18),
                (i, a, u, s, v, t, b) -> shot(
                        3.7 * u, 1.35 - .2 * (i % 4), 1.45 * sin(a + t), 3 * u + cos(t), .3 * cos(4 * a), .28,
                        hold(2, 1 + i % 4), drop(7, -.011, 6), drop(13, .009, 7)));

        // 天龙「雨之源泉」
        book.add("touhou/th10/s06_091_hard", "bubble", 0x5787f9, 12, List.of(15, 22),
                (i, a, u, s, v, t, b) -> shot(
                        3.6 * sin(2 * PI*u + t), 1.25 * u, cos(2 * PI*u + t), 2.7 * cos(a - t), .3 * sin(a + t), .27,
                        bend(2, 3.3 * cos(2 * PI*u + t)), straight(11), drop(12, -.005, 6)));

        // 「信仰之山」
        book.add("touhou/th10/s06_094_normal", "medium_orb", 0xdc5ca7, 13, List.of(16, 21),
                (i, a, u, s, v, t, b) -> shot(
                        4 * u, 1.3 - 2.4 * abs(u), sin(3 * PI*u + t), 3.5 * u * cos(t), .4 * (1 - 2 * abs(u)), .24,
                        hold(3, 1 + abs(6 - i)), push(11, .013), straight(22)));

        // 「风神之神德」
        book.add("touhou/th10/s06_095_hard", "leaf", 0xa1c5e2, 14, List.of(15, 22),
                (i, a, u, s, v, t, b) -> shot(
                        (2 + s) * sin(a + t), 1.25 * cos(a + t), sin(a - t), 3.2 * sin(3 * a - t), .4 * cos(3 * a - t), .29,
                        bend(1, 3.5 * v), bend(8, -4.1 * v), straight(17), speed(18, .4)));

        // 神符「结于杉木之古缘」
        book.add("touhou/th10/s07_098_extra", "amulet", 0xcb6cbb, 10, List.of(11, 18),
                (i, a, u, s, v, t, b) -> shot(
                        s * (.5 + .8 * (i / 2)), 1.25 - .5 * (i / 2), cos(a + t), -s * (1.4 + 1.35 * sin(t)) + .8 * cos(t), .3 * cos(2 * a), .24,
                        turn(4, 16 * s), turn(9, -32 * s), turn(14, 16 * s)));

        // 神符「神所踏足之御神渡」
        book.add("touhou/th10/s07_099_extra", "icicle", 0xa2c1f9, 11, List.of(11, 13, 19),
                (i, a, u, s, v, t, b) -> shot(
                        3.8 * u, -.85 + .5 * abs(u), 1 + sin(PI*u + t), 2.9 * u + .8 * sin(3 * t), .25 * s, .28,
                        hold(2, 1 + abs(i - 5)), drop(9, .009, 5), drop(14, -.008, 7)));

        // moriya_suwako
        // 开宴「二拜二拍一拜」
        book.add("touhou/th10/s07_100_extra", "amulet", 0xf7d566, 8, List.of(10, 16, 7, 16, 24),
                (i, a, u, s, v, t, b) -> shot(
                        3.4 * u, b % 5 < 2 ? -.65 : b % 5 < 4 ? .9 : 0, cos(a), b % 5 == 4 ? u : 2.5 * u * v, .3 * s, .26,
                        turn(6, b % 5 < 2 ? 12 * s : -16 * s), speed(12, .34)));

        // 土著神「手长足长大人」
        book.add("touhou/th10/s07_101_extra", "oval", 0xc0bda1, 10, List.of(11, 19),
                (i, a, u, s, v, t, b) -> shot(
                        s * (.7 + .7 * (i / 2)), s * .95, 2 - abs(u), 2 * u - 1.7 * s, .25 * cos(a + t), .21,
                        push(2, .019), straight(11), turn(13, 18 * s)));

        // 神具「洩矢的铁轮」
        book.add("touhou/th10/s07_102_extra", "ball", 0xbcbba8, 12, List.of(13, 20),
                (i, a, u, s, v, t, b) -> shot(
                        3.6 * cos(a + t), 1.3 * sin(a + t), .5 * cos(2 * a), 2.8 * cos(a + t + PI/2), .4 * sin(a + t + PI/2), .29,
                        bend(1, 4.2 * v), straight(10), turn(13, -39 * v)));

        // 源符「厌川的翡翠」
        book.add("touhou/th10/s07_103_extra", "highlight_orb", 0x9ce593, 10, List.of(12, 19),
                (i, a, u, s, v, t, b) -> shot(
                        3.5 * u, .95 * cos(2 * PI*u - t), sin(PI*u + t), 2.4 * u + cos(PI*u - t), .38 * s, .27,
                        turn(5, 17 * sin(2 * a + t)), turn(12, -33 * sin(2 * a + t))));

        // 蛙狩「蛙以口鸣，方致蛇祸」
        book.add("touhou/th10/s07_104_extra", "rice", 0xbfdf59, 9, List.of(9, 12, 18),
                (i, a, u, s, v, t, b) -> shot(
                        3.6 * sin(a - t), -.6 + .55 * cos(a), cos(3 * a), 2.7 * sin(2 * a + t), .36 * u, .24,
                        turn(4, 22 * v), turn(9, -44 * v), turn(14, 22 * v)));

        // 土著神「七石七木」
        book.add("touhou/th10/s07_105_extra", "oval", 0xd3a45d, 14, List.of(16, 23),
                (i, a, u, s, v, t, b) -> shot(
                        (i % 7 - 3) * 1.25, i / 7 * 2 - 1, .4 * v, (i % 7 - 3) * .9 * cos(t), .35 * s, .23,
                        hold(2, 1 + i % 7), turn(10, 16 * (1 - 2 * (i / 7))), speed(14, .36)));

        // 土著神「小小青蛙不输风雨」
        book.add("touhou/th10/s07_106_extra", "water_drop", 0xfbb25b, 10, List.of(10, 13, 20),
                (i, a, u, s, v, t, b) -> shot(
                        3.6 * u, -.9 + .4 * cos(a + t), .4 * s, 2.8 * sin(a + t), .26 * u, .27,
                        drop(1, .022, 5), drop(6, -.022, 10), drop(16, .022, 5)));

        // 土著神「宝永四年的赤蛙」
        book.add("touhou/th10/s07_107_extra", "fireball_glowy", 0xfc8841, 12, List.of(12, 14, 19),
                (i, a, u, s, v, t, b) -> shot(
                        3.7 * cos(a + t), -.65 + .5 * sin(a + t), sin(a - t), 3.1 * cos(2 * a - t), .35 * s, .29,
                        drop(1, .024, 5), drop(6, -.021, 10), turn(14, 18 * s), drop(16, .019, 6)));

        // 「诹访大战 ～ 土著神话 vs 中央神话」
        book.add("touhou/th10/s07_108_extra", "amulet", 0xed7d68, 12, List.of(12, 12, 22),
                (i, a, u, s, v, t, b) -> shot(
                        s * (3 + .65 * cos(2 * a + t)), 1.15 * sin(2 * a + t), sin(2 * a - t), -s * (1.45 + 1.4 * cos(2 * a - t)) + .8 * sin(t), .35 * cos(2 * a), .28,
                        turn(5, 27 * s), hold(8, 3), turn(12, -42 * s), speed(16, .39)));

        // 祟符「御社宫司大人」
        book.add("touhou/th10/s07_109_extra", "bacillus", 0xb5e15c, 13, List.of(15, 21),
                (i, a, u, s, v, t, b) -> shot(
                        3.8 * u, sin(3 * PI*u + t), cos(3 * PI*u + t), 2.7 * cos(PI*u - t), .42 * sin(PI*u - t), .26,
                        bend(1, 3.4 * s), bend(7, -4.6 * s), straight(16), turn(18, 21 * s)));

        // aki_shizuha
        // 秋符「枫影回廊」
        book.add("boss/encore/aki_shizuha", "leaf", 0xfc8770, 10, List.of(12, 19),
                (i, a, u, s, v, t, b) -> shot(
                        s * (2.7 + .7 * sin(2 * a + t)), 1.25 - .5 * (i / 2), .45 * (i / 2), s * (1.3 + sin(2 * a - t)), .3 * u, .25,
                        turn(4, 15 * s), turn(10, -28 * s), drop(12, -.005, 7)));

        // kisume
        // 井符「落桶回声」
        book.add("boss/encore/kisume", "bubble", 0x95af9d, 9, List.of(10, 13, 23),
                (i, a, u, s, v, t, b) -> shot(
                        2.9 * cos(a + t), 1.25 - .3 * (i % 3), 1 + sin(a + t), 2.7 * cos(a - t), .25 * s, .23,
                        hold(2, 1 + i % 3 * 2), drop(8, -.025, 6), drop(14, .03, 8)));

        // nishida_satono
        // 舞符「双拍交错」
        book.add("boss/encore/nishida_satono", "butterfly", 0xe4bfaf, 10, List.of(8, 16, 8, 22),
                (i, a, u, s, v, t, b) -> shot(
                        s * (2.1 + sin(2 * a + t)), s * cos(2 * a + t), .5 * v, -s * (1.45 + 1.15 * sin(t)) + cos(2 * t), .32 * sin(2 * a), .28,
                        turn(4, 24 * s * v), turn(8, -42 * s * v), hold(11, 3), turn(15, 18 * s * v)));
    }
}
