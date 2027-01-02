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
import static java.lang.Math.pow;
import static java.lang.Math.sin;

final class ScarletCards {
    private ScarletCards() {}

    static void write(Book book) {
        // patchouli
        // 水符「Princess Undine」
        book.add("touhou/th06/s04_015_normal", "water_drop", 0x6e93ff, 9, List.of(10, 10, 18),
                (i, a, u, s, v, t, b) -> shot(
                        4 * u, .65 * sin(5 * u + t), cos(3 * u + t), 2 * u + sin(t), .2 * cos(a), .26 + .04 * cos(a + t),
                        bend(3, 1.2 * cos(t + a)), bend(12, -1.2 * cos(t + a)), straight(21)));

        // 土符「Lazy Trilithon」
        book.add("touhou/th06/s04_017_normal", "oval", 0xbf8ea5, 9, List.of(16, 24),
                (i, a, u, s, v, t, b) -> shot(
                        (i / 3 - 1) * 2.6, i % 3 - 1, .5 * v, (i / 3 - 1) * 1.7, .26 * (i % 3 - 1), .21,
                        hold(3, 3 * (i % 3) + 2), push(13, .012), straight(23)));

        // 土符「Lazy Trilithon上级」
        book.add("touhou/th06/s04_021_normal", "medium_orb", 0xc08e9d, 11, List.of(13, 14, 23),
                (i, a, u, s, v, t, b) -> shot(
                        i < 6 ? s * 3 : 1.4 * (i - 8), i < 6 ? i / 2 - 1 : 1.3, .4 * sin(t), -u * 2, .3 * cos(a), .23,
                        drop(4 + i % 4, -.009, 5), turn(14, s * 8)));

        // 木&火符「Forest Blaze」
        book.add("touhou/th06/s04_028_normal", "leaf", 0xe07a90, 8, List.of(8, 8, 9, 21),
                (i, a, u, s, v, t, b) -> shot(
                        3 * u, 1 - 2 * abs(u), sin(4 * a + t), 3 * sin(a + t), .25 * s, .24 + .06 * abs(u),
                        drop(2, .008, 5), drop(9, -.01, 7)));

        // 土&金符「Emerald Megalith」
        book.add("touhou/th06/s04_031_normal", "arrowhead", 0x89c3dd, 8, List.of(12, 18),
                (i, a, u, s, v, t, b) -> shot(
                        3 * cos(a + t), 1.3 * sin(a + t), abs(sin(a)), -2 * cos(a + t), -.3 * sin(a + t), .27,
                        turn(10, 15 * s), turn(17, -22 * s)));

        // 土符「Lazy Trilithon上级」
        book.add("touhou/th06/s04_021_hard", "oval", 0xc08ea1, 10, List.of(10, 16, 13),
                (i, a, u, s, v, t, b) -> shot(
                        s * (2.7 - .4 * (i / 2)), .45 * (i / 2 - 2), v * cos(t), 1.8 * s * cos(t) + .85 * u, .25 * u, .18 + .02 * (i / 2),
                        hold(6, 4 + i / 2), speed(15, .38)));

        // 水符「Bury in Lake」
        book.add("touhou/th06/s04_023_hard", "bubble", 0x6a94ff, 10, List.of(15, 17),
                (i, a, u, s, v, t, b) -> shot(
                        3.7 * cos(a), 1.25 * sin(a) - .2, 1 + cos(a + t), 3 * u, .4 * sin(3 * a), .19 + .08 * abs(u),
                        drop(1, .013, 7), drop(10, -.012, 11)));

        // 土符「Trilithon Shake」
        book.add("touhou/th06/s04_025_hard", "ball", 0xbf8ea5, 9, List.of(8, 8, 25),
                (i, a, u, s, v, t, b) -> shot(
                        1.4 * (i % 3 - 1) + v, .9 * (i / 3 - 1), .6 * (i % 3), 2 * (i % 3 - 1) - v * cos(t), 0, .29,
                        turn(5, 18 * v), turn(9, -36 * v), turn(13, 18 * v)));

        // 木&火符「Forest Blaze」
        book.add("touhou/th06/s04_028_hard", "fireball", 0xe37986, 10, List.of(11, 14, 23),
                (i, a, u, s, v, t, b) -> shot(
                        s * (1 + 2 * sin(t + abs(u))), 2 * abs(u) - 1, 1 - u * u, s * (3 - 4 * abs(u)), .35 * v, .22 + .08 * sin(a + t),
                        bend(5, s * 2.2), straight(14), push(15, .006)));

        // 土&金符「Emerald Megalith」
        book.add("touhou/th06/s04_031_hard", "highlight_orb", 0x80cdd7, 12, List.of(20, 16),
                (i, a, u, s, v, t, b) -> shot(
                        (2 + i % 3) * cos(a), sin(a) * (1 + i % 3 * .2), .5 * v, 2 * sin(2 * a + t), .4 * cos(t + a), .26,
                        hold(4, 3 + i % 3 * 3), turn(16, -10 * s)));

        // 日符「Royal Flare」
        book.add("touhou/th06/s07_052_extra", "fireball_glowy", 0xe7b686, 12, List.of(14, 13, 19),
                (i, a, u, s, v, t, b) -> shot(
                        (2 + s) * cos(a + t), (1 + s * .4) * sin(a + t), .8, 3.5 * cos(a + t + .5), .5 * sin(a + t), .17 + .05 * (s + 1),
                        push(3, .012), straight(18)));

        // 火水木金土符「贤者之石」
        book.add("touhou/th06/s07_053_extra", "star", 0x84c8da, 10, List.of(11, 11, 23),
                (i, a, u, s, v, t, b) -> shot(
                        3 * cos(a + t) * s, 1.25 * sin(a + t) * s, cos(5 * a + t), 2 * cos(a * 3 - t), .3 * sin(a * 3 - t), .24 + .015 * (i % 5),
                        bend(1, (i % 5 - 2) * 1.6), straight(10), turn(15, 8 * (2 - i % 5))));

        // sakuya
        // 幻在「Clock Corpse」
        book.add("touhou/th06/s05_034_normal", "throwing_knife", 0x8ac6ff, 12, List.of(20, 19),
                (i, a, u, s, v, t, b) -> shot(
                        3.4 * cos(a), 1.3 * sin(a), sin(t + a), 2 * sin(t + a), 0, .26,
                        hold(4, 13 - i), turn(18, 9 * v)));

        // 幻象「Luna Clock」
        book.add("touhou/th06/s05_035_normal", "kunai", 0x89c6ff, 10, List.of(14, 23),
                (i, a, u, s, v, t, b) -> shot(
                        3 * cos(a + t), .9 * sin(2 * a + t), 1 + sin(a), -2 * sin(a + t), .25 * cos(t), .25,
                        bend(1, 3 * v), hold(7, 7), straight(14), turn(15, -18 * v)));

        // 女仆秘技「操弄玩偶」
        book.add("touhou/th06/s05_036_normal", "throwing_knife", 0xba95c7, 8, List.of(9, 9, 22),
                (i, a, u, s, v, t, b) -> shot(
                        s * (3 - .7 * (i / 2)), 1.3 - .58 * (i / 2), .3 * i, 2 * u + v, .45 * s, .28,
                        hold(3 + i / 2, 8 - i / 2), turn(12, -14 * s)));

        // 奇术「幻惑Misdirection」
        book.add("touhou/th06/s05_033_hard", "throwing_knife", 0xa9d6ff, 7, List.of(9, 12, 19),
                (i, a, u, s, v, t, b) -> shot(
                        3 * v, u, .7 * sin(t), 3.4 * u + 2 * v, 0, .32,
                        turn(7, -21 * v), turn(13, 9 * v)));

        // 幻幽「Jack the Ludo Bile」
        book.add("touhou/th06/s05_037_hard", "kunai", 0xadd9ff, 9, List.of(9, 9, 18),
                (i, a, u, s, v, t, b) -> shot(
                        3.6 * u, .8 * cos(6 * u + t), u * u, 3 * sin(a - t), .2 * s, .3,
                        hold(6, 2 + abs(i - 4)), turn(13, 17 * s)));

        // 幻世「The World」
        book.add("touhou/th06/s05_038_hard", "throwing_knife", 0x8e9bf1, 12, List.of(11, 11, 34),
                (i, a, u, s, v, t, b) -> shot(
                        3.5 * cos(a + t), 1.15 * sin(a + t), 1.3 * cos(2 * a + t), 2.5 * cos(a - t), .3 * sin(a), .29,
                        hold(4, 24 - 11 * (b % 3)), speed(29 - 11 * (b % 3), .43)));

        // 女仆秘技「杀人玩偶」
        book.add("touhou/th06/s05_039_hard", "throwing_knife", 0xc091c2, 10, List.of(12, 11, 26),
                (i, a, u, s, v, t, b) -> shot(
                        s * (3.5 - .6 * (i / 2)), .9 * sin(a * 2 + t), .4 * (i / 2), -s * (1.35 + 1.35 * cos(t)), .5 * u, .22 + .025 * (i / 2),
                        turn(6, 28 * s), hold(9, 5), turn(15, -30 * s)));

        // 奇术「Eternal Meek」
        book.add("touhou/th06/s06_040_normal", "kunai", 0xa4d4ff, 5, List.of(6, 6, 7, 6, 15),
                (i, a, u, s, v, t, b) -> shot(
                        1.8 * sin(2 * t), .6 * cos(t), 0, 2.6 * u + cos(t), .25 * sin(a + t), .34 + .035 * s,
                        push(7, .007), straight(16)));

        // 奇术「Eternal Meek」
        book.add("touhou/th06/s06_040_hard", "throwing_knife", 0x87c5ff, 7, List.of(6, 8, 7, 9, 23),
                (i, a, u, s, v, t, b) -> shot(
                        3 * cos(t), u * sin(t), .4 * s, 2.5 * sin(a + 3 * t), .4 * u, .32 + .05 * cos(a + t),
                        hold(3, 1 + i % 3), turn(8, v * (i - 3) * 3)));

        // remilia
        // 天罚「Star of David」
        book.add("touhou/th06/s06_041_normal", "arrowhead", 0xec4a70, 12, List.of(17, 21),
                (i, a, u, s, v, t, b) -> shot(
                        3.6 * cos(a + t), 1.3 * sin(a + t), .7 * s, 2.6 * cos(a + t + s * 2 * PI/3), .45 * sin(a + t + s * 2 * PI/3), .3,
                        turn(12, 12 * s)));

        // 诅咒「弗拉德·特佩斯的诅咒」
        book.add("touhou/th06/s06_043_normal", "needle", 0xfa6365, 9, List.of(11, 12, 18),
                (i, a, u, s, v, t, b) -> shot(
                        3.7 * u, s * 1.15, abs(u), 2.4 * u, -s * .38, .2 + .05 * abs(u),
                        hold(2, 2 + i % 4), push(8, .021), straight(19)));

        // 红符「Scarlet Shoot」
        book.add("touhou/th06/s06_044_normal", "medium_orb", 0xf94e76, 7, List.of(9, 11, 22),
                (i, a, u, s, v, t, b) -> shot(
                        1.7 * cos(t), .65 * sin(a + t), sin(t), 3.45 * u + 1.25 * sin(t), .3 * cos(2 * a), .34 - .09 * abs(u),
                        turn(10, 12 * u)));

        // 「Red Magic」
        book.add("touhou/th06/s06_045_normal", "ball", 0xec4970, 11, List.of(12, 14, 16),
                (i, a, u, s, v, t, b) -> shot(
                        (2 + cos(3 * a)) * sin(a + t), sin(3 * a + t), .5 * cos(t), 3 * sin(a - t), .4 * cos(a - t), .25,
                        bend(2, 2 * s), straight(13), turn(17, -18 * s)));

        // 神罚「年幼的恶魔领主」
        book.add("touhou/th06/s06_046_hard", "arrowhead", 0xeb6da3, 10, List.of(9, 10, 23),
                (i, a, u, s, v, t, b) -> shot(
                        s * (1 + .65 * (i / 2)), 1.1 * cos(2 * a), .45 * (i / 2), s * (2 * sin(t) - u * u), .35 * v, .28,
                        drop(2, -.008, 6), drop(8, .009, 7), turn(12, 11 * s)));

        // 狱符「千根针的针山」
        book.add("touhou/th06/s06_047_hard", "needle", 0xfb6965, 13, List.of(18, 18),
                (i, a, u, s, v, t, b) -> shot(
                        4 * u, 1.25 - 2 * u * u, 1.5 * (1 - abs(u)), 3 * u - .6 * v, .4 * s, .31 + .04 * sin(a + t),
                        turn(6 + i % 4, -9 * u), push(14, .008)));

        // 神术「吸血鬼幻想」
        book.add("touhou/th06/s06_048_hard", "heart", 0xeb6da3, 10, List.of(12, 16),
                (i, a, u, s, v, t, b) -> shot(
                        3 * pow(sin(a), 3), cos(a) - .4 * cos(2 * a), .6 * v, -3 * sin(a + t), .35 * cos(a), .23,
                        hold(6, 4), bend(11, 2.4 * s), straight(18)));

        // 红符「Scarlet Meister」
        book.add("touhou/th06/s06_049_hard", "arrowhead", 0xf94f77, 9, List.of(8, 9, 20),
                (i, a, u, s, v, t, b) -> shot(
                        2 * cos(a + t), sin(a + t), cos(a * 2), 3 * cos(2 * a - t), .5 * sin(t - a), .21 + .13 * abs(u),
                        turn(7, 14 * v), turn(14, -25 * v)));

        // 「红色的幻想乡」
        book.add("touhou/th06/s06_050_hard", "fireball_glowy", 0xec4a70, 12, List.of(13, 14, 21),
                (i, a, u, s, v, t, b) -> shot(
                        4 * u, sin(a * 3 + t), 1 + cos(a), 2.8 * sin(2 * a + t), .3 * cos(3 * a + t), .28,
                        bend(1, 2 * cos(t + a)), straight(9), hold(11, 3 + i % 3), turn(18, -16 * cos(t + a))));

        // flandre
        // 禁忌「Cranberry Trap」
        book.add("touhou/th06/s07_054_extra", "ball", 0xff725c, 8, List.of(10, 10, 21),
                (i, a, u, s, v, t, b) -> shot(
                        s * (3.6 - u * u), sin(2 * a + t), 1.4 + cos(a), -1.6 * s + .5 * v, .35 * u, .24,
                        hold(6, 5 + i % 3), turn(14, 22 * s)));

        // 禁忌「Laevatein」
        book.add("touhou/th06/s07_055_extra", "short_laser", 0xff5045, 7, List.of(6, 6, 7, 7, 20),
                (i, a, u, s, v, t, b) -> shot(
                        3.8 * cos(t), u, .6 * sin(t), 4 * cos(t + .9) + u, .3 * u, .37,
                        turn(8, 16 * sin(t)), push(9, .01)));

        // 禁忌「Four of a Kind」
        book.add("touhou/th06/s07_056_extra", "star", 0xff7b5d, 12, List.of(17, 23),
                (i, a, u, s, v, t, b) -> shot(
                        3 * cos(i / 3 * PI/2 + t), 1.2 * sin(i / 3 * PI/2 + t), i % 3 * .4, 1.9 * (i % 3 - 1) + cos(a), .4 * sin(a), .28,
                        bend(2, (i / 3 - 1.5) * 1.7), straight(10)));

        // 禁忌「Kagome Kagome」
        book.add("touhou/th06/s07_057_extra", "rice", 0xff475d, 12, List.of(15, 24),
                (i, a, u, s, v, t, b) -> shot(
                        i < 6 ? 3.4 * u * 2 + 3.4 : 3.4 * u * 2 - 3.4, i < 6 ? 1.2 : -1.2, s * .6, 3 * cos(3 * a + t), .48 * s, .25,
                        turn(7, s * 19), turn(15, -32 * s)));

        // 禁弹「Starbow Break」
        book.add("touhou/th06/s07_059_extra", "star", 0x9cae98, 11, List.of(13, 18),
                (i, a, u, s, v, t, b) -> shot(
                        4 * u, 1.4 - 2.5 * u * u, cos(t + 2 * a), -2.1 * u + .8 * sin(t + 2 * a), .3 * sin(5 * a + t), .22 + .12 * abs(u),
                        hold(4, abs(i - 5) + 1), turn(12, 22 * u)));

        // 禁弹「Catadioptric」
        book.add("touhou/th06/s07_060_extra", "light_orb", 0xb293b2, 8, List.of(10, 12, 20),
                (i, a, u, s, v, t, b) -> shot(
                        s * (1 + abs(u)), .9 * cos(2 * a), .7 * v, s * (3.25 + 1.25 * cos(t)), .3 * u, .34,
                        turn(7, -58 * s), turn(19, 48 * s)));

        // 禁弹「刻着过去的钟表」
        book.add("touhou/th06/s07_061_extra", "throwing_knife", 0xb999c3, 12, List.of(15, 28),
                (i, a, u, s, v, t, b) -> shot(
                        3 * cos(a - t), 1.3 * sin(a - t), cos(t - a), 2 * cos(a - 2 * t), .35 * sin(a), .24,
                        hold(3, 12 - i), turn(16, -26 * v), turn(21, 26 * v)));

        // 秘弹「之后就一个人都没有了吗？」
        book.add("touhou/th06/s07_062_extra", "pellet", 0xd472b1, 9, List.of(9, 11, 26),
                (i, a, u, s, v, t, b) -> shot(
                        4 * cos(a + t), sin(a + t), 1 + sin(3 * a), 2 * sin(2 * a - t), .2 * cos(2 * a), .2,
                        hold(2, 2 + i), speed(13, .39)));

        // QED「495年的波纹」
        book.add("touhou/th06/s07_063_extra", "bubble", 0x989ac4, 13, List.of(16, 19, 24),
                (i, a, u, s, v, t, b) -> shot(
                        (2 + cos(4 * a + t)) * cos(a), (1 + .4 * cos(4 * a + t)) * sin(a), .5 * v, 3.6 * cos(a + t), .55 * sin(a + t), .23 + .06 * sin(5 * a + t),
                        bend(2, v * 1.7), bend(11, -v * 2.3), straight(20)));
    }
}
