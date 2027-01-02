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
import static java.lang.Math.max;
import static java.lang.Math.sin;

final class NightCards {
    private NightCards() {}

    static void write(Book book) {
        // wriggle_nightbug
        // 灯符「萤火虫现象」
        book.add("touhou/th08/s01_001_normal", "light_orb", 0xe3ff73, 7, List.of(10, 14),
                (i, a, u, s, v, t, b) -> shot(
                        3.3 * sin(a + t), .8 * sin(2 * a + t), cos(3 * a), 2 * sin(3 * a - t), .3 * s, .19 + .06 * abs(u),
                        hold(4, 1 + i % 4 * 2), speed(13, .31)));

        // 蠢符「小虫风暴」
        book.add("touhou/th08/s01_002_normal", "pellet", 0xa9f068, 10, List.of(10, 12, 17),
                (i, a, u, s, v, t, b) -> shot(
                        (2 + cos(t)) * cos(a), 1.2 * sin(a), sin(3 * a + t), 2.4 * cos(3 * a + t), .25 * u, .24,
                        bend(2, 3 * v), straight(12), turn(15, -28 * v)));

        // 隐虫「永夜蛰居」
        book.add("touhou/th08/s01_003_normal", "rice", 0xbcc6ba, 8, List.of(10, 12, 24),
                (i, a, u, s, v, t, b) -> shot(
                        3.5 * u, -.9 + .35 * cos(2 * a + t), sin(a + t), 2 * u - v, .4 * sin(a), .22,
                        hold(2, 4 + 2 * (i % 4)), drop(13, .008, 5)));

        // 萤符「地上的流星」
        book.add("touhou/th08/s01_001_hard", "light_orb", 0xe6ff74, 9, List.of(9, 9, 18),
                (i, a, u, s, v, t, b) -> shot(
                        3.5 * u, -.95, .5 + abs(u), 2.5 * u + cos(t), .5 * cos(a + t), .31,
                        drop(1, .014, 5), drop(6, -.009, 10)));

        // 灯符「萤火虫现象」
        book.add("touhou/th08/s01_002_hard", "highlight_orb", 0xe9ff74, 11, List.of(13, 19),
                (i, a, u, s, v, t, b) -> shot(
                        3.6 * sin(a * 4 + t), 1.1 * sin(3 * a - t), cos(t + a), 2.6 * cos(a * 2 + t), .4 * u, .23,
                        speed(4 + i % 5, .13), speed(12 + i % 4, .37), turn(17, 13 * s)));

        // 蠢符「夜虫风暴」
        book.add("touhou/th08/s01_003_hard", "bacillus", 0xa7ef67, 12, List.of(14, 19),
                (i, a, u, s, v, t, b) -> shot(
                        s * (2 + 1.5 * sin(2 * a - t)), cos(2 * a - t), 1 + sin(a), 2 * sin(3 * a + t), .3 * cos(2 * a), .26,
                        bend(2, s * 3.8), bend(9, -s * 4.5), straight(18)));

        // 隐虫「永夜蛰居」
        book.add("touhou/th08/s01_004_hard", "rice", 0xbbbfc4, 11, List.of(12, 13, 26),
                (i, a, u, s, v, t, b) -> shot(
                        3.6 * cos(a), .9 * sin(a), 1 + .6 * cos(t + a), -2.4 * cos(2 * a - t), .33 * u, .19,
                        hold(5, 2 + abs(5 - i)), turn(12, 18 * v), speed(13, .35)));

        // mystia_lorelei
        // 声符「枭的夜鸣」
        book.add("touhou/th08/s02_001_normal", "note", 0xfb8b92, 8, List.of(9, 18),
                (i, a, u, s, v, t, b) -> shot(
                        s * (1.8 + .8 * cos(2 * a)), sin(a * 2 + t), .2 * i, 2.5 * cos(a + t), .28 * s, .26,
                        bend(3, 2.5 * s), straight(11)));

        // 蛾符「天蛾的蛊道」
        book.add("touhou/th08/s02_002_normal", "butterfly", 0xed83c2, 9, List.of(11, 17),
                (i, a, u, s, v, t, b) -> shot(
                        3.5 * u, 1.15 * sin(PI*abs(u) + t), u * u, 2 * u + sin(3 * t), .3 * cos(a), .25,
                        turn(5, 17 * s), turn(12, -34 * s), turn(18, 17 * s)));

        // 鹰符「伊尔斯塔德俯冲」
        book.add("touhou/th08/s02_003_normal", "arrowhead", 0xcdb7ca, 7, List.of(7, 8, 19),
                (i, a, u, s, v, t, b) -> shot(
                        3.5 * v, 1.4 - .7 * abs(u), u + 1, 2 * u - 1.5 * v, -.25, .34,
                        drop(1, -.018, 5), drop(6, .014, 8)));

        // 夜盲「夜雀之歌」
        book.add("touhou/th08/s02_004_normal", "pellet", 0xd18bdb, 9, List.of(11, 11, 23),
                (i, a, u, s, v, t, b) -> shot(
                        3 * cos(a + t), .8 * sin(a + t), 1 + cos(2 * a - t), 2 * cos(a + 2 * t), .25 * s, .22,
                        hold(3, 6), turn(10, 23 * sin(a + t)), speed(13, .33)));

        // 夜雀「深夜的合唱主唱」
        book.add("touhou/th08/s02_005_normal", "note", 0xfc8d8f, 10, List.of(10, 10, 21),
                (i, a, u, s, v, t, b) -> shot(
                        3.2 * u, sin(4 * u + t), sin(a), 2.5 * sin(a + 2 * t), .3 * cos(a), .25 + .04 * s,
                        push(3, .009), straight(10), turn(12, 11 * u)));

        // 声符「角鸮咆哮」
        book.add("touhou/th08/s02_001_hard", "note", 0xfc6496, 12, List.of(14, 21),
                (i, a, u, s, v, t, b) -> shot(
                        3.6 * cos(a), 1.2 * sin(a), cos(t + 3 * a), 3 * cos(a + t), .4 * sin(a + t), .29,
                        speed(4, .14), speed(10, .37), turn(14, 9 * s)));

        // 毒符「毒蛾的鳞粉」
        book.add("touhou/th08/s02_002_hard", "bacillus", 0xb8c17f, 12, List.of(13, 16, 20),
                (i, a, u, s, v, t, b) -> shot(
                        3.8 * u, 1.2 - .45 * (i % 3), 1.4 * sin(2 * a + t), 2.4 * u + cos(t + a), .38 * sin(2 * a + t), .22,
                        drop(2, -.006, 7), bend(10, 2 * s), straight(17)));

        // 鹰符「伊尔斯塔德俯冲」
        book.add("touhou/th08/s02_003_hard", "arrowhead", 0xc7c0cd, 10, List.of(11, 17),
                (i, a, u, s, v, t, b) -> shot(
                        s * (3.8 - u * u), 1.3 - .12 * (i / 2), abs(u), -1.5 * s + 1.75 * sin(3 * a + t), .22 * u, .33,
                        hold(2, 1 + i / 2), drop(8, -.012, 5), drop(13, .013, 7)));

        // 夜盲「夜雀之歌」
        book.add("touhou/th08/s02_004_hard", "oval", 0xcf8cdc, 10, List.of(10, 10, 26),
                (i, a, u, s, v, t, b) -> shot(
                        3.7 * sin(a - t), cos(3 * a), s + 1, 2.3 * sin(3 * a + t), .2 * cos(t + a), .23,
                        bend(1, 2.5 * s), hold(7, 6), turn(14, -24 * s), speed(16, .37)));

        // 夜雀「深夜的合唱主唱」
        book.add("touhou/th08/s02_005_hard", "note", 0xeb9ce5, 12, List.of(12, 12, 21),
                (i, a, u, s, v, t, b) -> shot(
                        2.5 * (i % 3 - 1) + cos(3 * a + t), sin(a * 3 + t), i / 4 * .55, 3 * cos(2 * a - t), .35 * sin(a), .21 + .06 * (i % 3),
                        turn(4, (i % 3 - 1) * 16), turn(12, (1 - i % 3) * 28)));

        // kamishirasawa_keine
        // 始符「蜉蝣137」
        book.add("touhou/th08/s03_002_normal", "rice", 0x8ac69d, 9, List.of(8, 12, 22),
                (i, a, u, s, v, t, b) -> shot(
                        3 * cos(i * 2.391 + t), sin(i * 2.391 + t), .25 * i, 2 * sin(2.391 * (i + b)), .3 * s, .24 + .02 * (i % 3),
                        turn(7, 13.7 * v), turn(13, -13.7 * v)));

        // 野符「将门危机」
        book.add("touhou/th08/s03_003_normal", "arrow", 0xc6889e, 9, List.of(10, 10, 21),
                (i, a, u, s, v, t, b) -> shot(
                        3.5 * u, 1 - 2 * abs(u), sin(a), 2 * u + v, .35 * sin(a + t), .32,
                        hold(2, 1 + abs(i - 4)), push(9, .007), straight(17)));

        // 国符「三种神器　玉」
        book.add("touhou/th08/s03_005_normal", "yin_yang", 0x6bccd4, 9, List.of(11, 17),
                (i, a, u, s, v, t, b) -> shot(
                        (2 + sin(3 * a)) * cos(a + t), (1 + .4 * sin(3 * a)) * sin(a + t), cos(t), 2 * cos(a - t), .38 * sin(a - t), .26,
                        bend(2, 3.3 * v), straight(10), turn(13, -15 * v)));

        // 终符「幻想天皇」
        book.add("touhou/th08/s03_008_normal", "amulet", 0xc98eb2, 10, List.of(12, 21),
                (i, a, u, s, v, t, b) -> shot(
                        s * (3.3 - .5 * (i / 2)), .5 * (i / 2 - 2), 1 + sin(t + a), 2.3 * u, .4 * s, .25,
                        hold(5, 1 + 2 * (i / 2)), turn(15, 14 * s)));

        // 未来「高天原」
        book.add("touhou/th08/s03_009_normal", "star", 0xcdb984, 11, List.of(14, 19),
                (i, a, u, s, v, t, b) -> shot(
                        3.7 * u, -.8 + 2 * u * u, 1 + cos(t + u), 3 * cos(a + t), .45 * sin(a), .25,
                        drop(2, .009, 6), drop(8, -.01, 8), speed(17, .35)));

        // 始符「蜉蝣137」
        book.add("touhou/th08/s03_002_hard", "butterfly", 0x8ccc92, 12, List.of(13, 20),
                (i, a, u, s, v, t, b) -> shot(
                        3.4 * sin(2.391 * (i + b)), 1.15 * cos(a * 3 + t), cos(i * 2.391), -2.3 * sin(a * 2 - t), .3 * u, .23,
                        turn(3 + i % 3, 27.4 * s), turn(11, -41.1 * s), speed(14, .36)));

        // 野符「义满危机」
        book.add("touhou/th08/s03_003_hard", "arrow", 0xd08694, 12, List.of(12, 16, 22),
                (i, a, u, s, v, t, b) -> shot(
                        (i % 4 - 1.5) * 2, 1.2 - i / 4, sin(t + i % 4), -2 * (i / 4 - 1) + cos(t), .32 * s, .31,
                        turn(4, (i % 4 - 1.5) * 10), hold(8, 3), turn(13, 19 * v)));

        // 国符「三种神器　镜」
        book.add("touhou/th08/s03_006_hard", "highlight_orb", 0x75bff7, 10, List.of(10, 11, 21),
                (i, a, u, s, v, t, b) -> shot(
                        s * (.6 + .65 * (i / 2)), cos(2 * a + t), sin(2 * a + t), -s * (.6 + .65 * (i / 2)), .35 * cos(2 * a), .29,
                        turn(7, 36 * s), turn(15, -52 * s)));

        // 虚史「幻想乡传说」
        book.add("touhou/th08/s03_008_hard", "amulet", 0x9e99f2, 11, List.of(12, 15, 23),
                (i, a, u, s, v, t, b) -> shot(
                        3.8 * u, cos(a + t) * v, sin(3 * a), 2.4 * cos(PI*u - t), .34 * sin(PI*u), .24,
                        hold(2, 2 + (i + b) % 6), turn(10, -21 * u), turn(18, 27 * u)));

        // 未来「高天原」
        book.add("touhou/th08/s03_009_hard", "star", 0xd0bb80, 12, List.of(14, 19),
                (i, a, u, s, v, t, b) -> shot(
                        (2 + s) * cos(a + t), 1.25 * sin(a + t), 1.25 - abs(u), 3 * sin(3 * a - t), .45 * cos(a + t), .21 + .04 * s,
                        drop(1, .009, 7), drop(8, -.012, 9), push(18, .013), straight(24)));

        // 转世「一条归桥」
        book.add("touhou/th08/s07_002_extra", "amulet", 0x8c8eea, 10, List.of(11, 11, 23),
                (i, a, u, s, v, t, b) -> shot(
                        3.5 * u, .95 - 1.8 * u * u, v * cos(PI*u), 2.8 * u * v, .33 * s, .3,
                        turn(6, 22 * u), hold(9, 4), turn(14, -44 * u)));

        // reimu
        // 梦符「二重结界」
        book.add("touhou/th08/s04a_001_normal", "amulet", 0xff6b79, 12, List.of(16, 21),
                (i, a, u, s, v, t, b) -> shot(
                        s * (i % 3 + 1), i / 6 * 2 - 1, cos(t), (i % 3 - 1) * 2 * v, .4 * s, .26,
                        turn(7, 18 * s), turn(14, -18 * s)));

        // 灵符「梦想封印　散」
        book.add("touhou/th08/s04a_002_normal", "light_orb", 0xff725e, 9, List.of(11, 18),
                (i, a, u, s, v, t, b) -> shot(
                        1.4 * cos(a + t), .7 * sin(a + t), cos(a), 3.5 * cos(a + t), .5 * sin(a + t), .21,
                        push(3, .012), straight(13), turn(15, 14 * u)));

        // 梦符「封魔阵」
        book.add("touhou/th08/s04a_003_normal", "amulet", 0xf1466a, 10, List.of(11, 20),
                (i, a, u, s, v, t, b) -> shot(
                        3.5 * cos(a + t), sin(2 * a + t), .5 * s, 2 * cos(3 * a + t), .4 * sin(3 * a + t), .25,
                        hold(5, 4 + i % 3), turn(12, -17 * v)));

        // 灵符「梦想封印　集」
        book.add("touhou/th08/s04a_004_normal", "yin_yang", 0xfe4a70, 8, List.of(9, 17),
                (i, a, u, s, v, t, b) -> shot(
                        3.8 * cos(a), 1.25 * sin(a), 1 + cos(t + a), .9 * cos(a + t), .2 * sin(a + t), .24,
                        bend(2, 1.9 * s), straight(9), turn(11, -18 * s), speed(13, .35)));

        // 境界「二重弹幕结界」
        book.add("touhou/th08/s04a_005_normal", "amulet", 0xff455e, 12, List.of(13, 17),
                (i, a, u, s, v, t, b) -> shot(
                        s * (i / 4 + 1), (i % 4 - 1.5) * .75, v, 2 * u + .8 * s, .4 * cos(t + a), .27,
                        turn(5, 21 * v), turn(12, -42 * v), turn(19, 21 * v)));

        // 神灵「梦想封印　瞬」
        book.add("touhou/th08/s04a_006_normal", "highlight_orb", 0xc466ab, 9, List.of(9, 9, 24),
                (i, a, u, s, v, t, b) -> shot(
                        3 * cos(t + 2 * a), sin(t + a), sin(3 * a), 2 * sin(a + t), .29 * s, .18,
                        hold(3, 4 + i % 3), speed(10, .44), turn(13, v * 10)));

        // 梦境「二重大结界」
        book.add("touhou/th08/s04a_001_hard", "amulet", 0xff6f7c, 14, List.of(17, 21),
                (i, a, u, s, v, t, b) -> shot(
                        3.8 * u, s * (1.35 - .6 * u * u), .65 * v, -2.9 * u, .4 * s, .27,
                        bend(2, -2.8 * s), straight(10), turn(13, 27 * s)));

        // 散灵「梦想封印　寂」
        book.add("touhou/th08/s04a_002_hard", "light_orb", 0xd272b6, 10, List.of(12, 20),
                (i, a, u, s, v, t, b) -> shot(
                        3.3 * sin(a + t), 1.2 * cos(a + t), .8 * sin(a - t), 2.4 * cos(2 * a - t), .3 * sin(t), .21,
                        speed(6, .11), hold(10, 5), speed(16, .37)));

        // 神技「八方鬼缚阵」
        book.add("touhou/th08/s04a_003_hard", "needle", 0xff5e5e, 8, List.of(9, 9, 21),
                (i, a, u, s, v, t, b) -> shot(
                        3.7 * cos(a + t), 1.3 * sin(a + t), 1.5 * sin(2 * a), -2.3 * cos(a + t), -.45 * sin(a + t), .34,
                        turn(7, 18 * s), turn(11, -35 * s)));

        // 回灵「梦想封印　侘」
        book.add("touhou/th08/s04a_004_hard", "yin_yang", 0xa78ab5, 9, List.of(10, 14, 20),
                (i, a, u, s, v, t, b) -> shot(
                        2.7 * cos(a - t), sin(a - t), cos(2 * a), 2.6 * cos(a + t), .3 * sin(a + t), .26,
                        bend(1, 3.7 * v), bend(8, -4.3 * v), straight(18), turn(19, 11 * v)));

        // 大结界「博丽弹幕结界」
        book.add("touhou/th08/s04a_005_hard", "amulet", 0xff455e, 12, List.of(12, 13, 23),
                (i, a, u, s, v, t, b) -> shot(
                        3.6 * cos(a) / max(abs(sin(a)), abs(cos(a))), 1.2 * sin(a) / max(abs(sin(a)), abs(cos(a))), 1 + cos(t), 2.5 * sin(a + t), .4 * cos(a + t), .26,
                        hold(4, 1 + i % 4 * 2), turn(12, 19 * s), turn(17, -32 * s)));

        // 神灵「梦想封印　瞬」
        book.add("touhou/th08/s04a_006_hard", "highlight_orb", 0xbc6cb6, 12, List.of(10, 10, 29),
                (i, a, u, s, v, t, b) -> shot(
                        (1.7 + .9 * (i % 3)) * cos(a - t), 1.2 * sin(a - t), .4 * (i % 3), 2.6 * cos(2 * a + t), .3 * u, .26,
                        hold(3, 22 - 10 * (b % 3)), speed(26 - 10 * (b % 3), .46), turn(29 - 10 * (b % 3), 12 * u)));

        // marisa
        // 魔符「银河」
        book.add("touhou/th08/s04b_001_normal", "star", 0xfff66f, 10, List.of(11, 16),
                (i, a, u, s, v, t, b) -> shot(
                        (.4 + 3.3 * abs(u)) * cos(2 * a + t), u * sin(2 * a + t), .5 * s, 2.7 * cos(a + t), .3 * sin(a), .24 + .07 * abs(u),
                        bend(3, 2.7 * v), straight(12)));

        // 魔符「星尘幻想曲」
        book.add("touhou/th08/s04b_002_normal", "star", 0x9cee9f, 11, List.of(12, 18),
                (i, a, u, s, v, t, b) -> shot(
                        (2.4 + cos(5 * a)) * cos(a + t), (1 + .3 * cos(5 * a)) * sin(a + t), cos(t + a), 3 * cos(2 * a - t), .42 * sin(2 * a - t), .25,
                        turn(6, 15 * s), turn(14, -21 * s)));

        // 恋符「无方向激光」
        book.add("touhou/th08/s04b_003_normal", "short_laser", 0xb2e0ba, 8, List.of(8, 12, 18),
                (i, a, u, s, v, t, b) -> shot(
                        2.4 * cos(a + t), sin(a + t), sin(3 * a), 3.5 * cos(3 * a - t), .4 * sin(3 * a - t), .36,
                        turn(6, 19 * sin(t + 2 * a))));

        // 恋符「极限火花」
        book.add("touhou/th08/s04b_004_normal", "short_laser", 0xffda54, 7, List.of(6, 6, 6, 6, 28),
                (i, a, u, s, v, t, b) -> shot(
                        .8 * cos(a), .6 * sin(a), .15 * i, 1.7 * u + .9 * sin(t), .25 * sin(a), .41,
                        speed(5, .48), turn(9, 6 * u)));

        // 光符「地光光线」
        book.add("touhou/th08/s04b_005_normal", "short_laser", 0xfff66f, 9, List.of(9, 12, 19),
                (i, a, u, s, v, t, b) -> shot(
                        3.8 * u, -1 + .2 * cos(PI*u + t), 1 + abs(u), 2.8 * u - v, .42, .34,
                        drop(1, .012, 5), drop(6, -.009, 9)));

        // 魔炮「最终火花」
        book.add("touhou/th08/s04b_006_normal", "short_laser", 0xff934a, 11, List.of(9, 9, 10, 26),
                (i, a, u, s, v, t, b) -> shot(
                        1.6 * cos(a + t), sin(a + t), 1 - u * u, 2.4 * u + 1.3 * cos(t), .33 * cos(a), .36,
                        hold(2, 1 + i % 3), speed(6, .49), turn(10, 7 * sin(a))));

        // 魔空「小行星带」
        book.add("touhou/th08/s04b_001_hard", "star", 0xd8af64, 12, List.of(15, 21),
                (i, a, u, s, v, t, b) -> shot(
                        3.8 * cos(a + t), .55 * sin(a + t) + .4 * s, 1.4 * sin(a + t), -2.7 * cos(a + t), .3 * s, .26 + .05 * sin(a + t),
                        bend(2, 3 * v), straight(12), turn(15, -32 * v)));

        // 黑魔「事件视界」
        book.add("touhou/th08/s04b_002_hard", "medium_orb", 0xd2b9bc, 10, List.of(12, 20),
                (i, a, u, s, v, t, b) -> shot(
                        3.7 * cos(a), 1.3 * sin(a), sin(t + a), 1.35 * cos(t + a) + .5 * sin(3 * a), .16 * sin(t + a), .18,
                        push(2, .016), straight(15), turn(18, 16 * v)));

        // 恋风「星光台风」
        book.add("touhou/th08/s04b_003_hard", "star", 0xc5edb3, 12, List.of(13, 17),
                (i, a, u, s, v, t, b) -> shot(
                        (1 + i % 4) * sin(a + t), cos(a + t), cos(2 * a + t), 3 * sin(2 * a - t), .42 * cos(a - t), .24,
                        bend(1, 4 * v), straight(9), turn(14, -19 * v)));

        // 恋心「双重火花」
        book.add("touhou/th08/s04b_004_hard", "short_laser", 0xffd852, 10, List.of(8, 9, 9, 26),
                (i, a, u, s, v, t, b) -> shot(
                        2.2 * s + .5 * cos(2 * a + t), .6 * sin(2 * a + t), s * .4, -1.2 * s + 1.8 * u + cos(t), .23 * cos(2 * a), .42,
                        turn(7, 11 * s), turn(11, -15 * s)));

        // 光击「射月」
        book.add("touhou/th08/s04b_005_hard", "arrow", 0xfff56e, 7, List.of(7, 8, 22),
                (i, a, u, s, v, t, b) -> shot(
                        3 * sin(t) + u, -1 + u * u, .5 * i, 2.2 * u, .55 - .45 * abs(u), .32,
                        drop(1, .013, 5), speed(6, .45), drop(7, -.012, 7)));

        // 魔炮「最终火花」
        book.add("touhou/th08/s04b_006_hard", "short_laser", 0xff9049, 12, List.of(10, 10, 10, 28),
                (i, a, u, s, v, t, b) -> shot(
                        3.4 * u, .8 * sin(a * 3 + t), 1.4 * abs(u), 1.5 * u + 1.7 * sin(t), .35 * sin(2 * a + t), .38,
                        turn(4, -9 * u), turn(9, 21 * u), speed(11, .48)));

        // reisen
        // 懒符「生神停止(怠速波动)」
        book.add("touhou/th08/s05_003_normal", "oval", 0xb287f2, 9, List.of(11, 19),
                (i, a, u, s, v, t, b) -> shot(
                        3.6 * u, sin(PI*u + t), .5 * s, 2.5 * u + cos(t), .35 * s, .29,
                        speed(5, .08), speed(12, .34)));

        // 狂符「幻视调律(幻想调律)」
        book.add("touhou/th08/s05_004_normal", "rice", 0x93acfc, 10, List.of(11, 16),
                (i, a, u, s, v, t, b) -> shot(
                        s * (1.9 + sin(2 * a + t)), cos(2 * a + t), .65 * s, -s * (1.25 + 1.2 * cos(t)) + sin(3 * t), .32 * u, .26,
                        turn(5, 23 * s), turn(10, -46 * s), turn(15, 23 * s)));

        // 散符「真实之月(隐形满月)」
        book.add("touhou/th08/s05_005_normal", "lunatic_moon", 0xc291fa, 9, List.of(12, 18),
                (i, a, u, s, v, t, b) -> shot(
                        3.3 * cos(a + t), 1.3 * sin(a + t), sin(a - t), 2.7 * sin(a + t), .3 * cos(a + t), .21,
                        hold(5, 2 + (b + i) % 5), turn(12, 18 * v), speed(13, .34)));

        // 月眼「月兔远隔催眠术(遥距催眠)」
        book.add("touhou/th08/s05_006_normal", "oval", 0xec6dbc, 8, List.of(8, 11, 18),
                (i, a, u, s, v, t, b) -> shot(
                        3 * u, .9 * sin(6 * u - t), 1 + cos(6 * u - t), 2 * cos(a + t), .35 * sin(a - t), .27,
                        bend(2, 2.5 * cos(6 * u - t)), bend(9, -3 * cos(6 * u - t)), straight(18)));

        // 懒惰「生神停止(精神静止)」
        book.add("touhou/th08/s05_003_hard", "bullet", 0xaf87f1, 11, List.of(13, 22),
                (i, a, u, s, v, t, b) -> shot(
                        3.7 * cos(a), sin(3 * a + t), .4 * s, 2.8 * cos(a + t), .33 * s, .31,
                        hold(3 + i % 5, 5), speed(13, .12), speed(18, .38)));

        // 狂视「狂视调律(幻象追寻)」
        book.add("touhou/th08/s05_004_hard", "rice", 0x8eb0fc, 12, List.of(12, 12, 19),
                (i, a, u, s, v, t, b) -> shot(
                        s * (2.4 + 1.2 * cos(2 * a - t)), sin(4 * a + t), sin(t) * s, 2 * u + 1.3 * sin(t + 2 * a), .3 * s, .26,
                        turn(4, 17 * v), turn(8, -34 * v), turn(12, 34 * v), turn(16, -17 * v)));

        // 散符「真实之月(隐形满月)」
        book.add("touhou/th08/s05_005_hard", "lunatic_moon", 0xc092f9, 12, List.of(14, 19),
                (i, a, u, s, v, t, b) -> shot(
                        (1.8 + 1.6 * sin(t + a)) * cos(a), 1.2 * sin(a), 1 + cos(a - t), 2.8 * cos(2 * a - t), .45 * sin(2 * a - t), .24,
                        bend(2, -2.7 * s), hold(9, 5), turn(15, 31 * s)));

        // 月眼「月兔远隔催眠术(遥距催眠)」
        book.add("touhou/th08/s05_006_hard", "bullet", 0xee6bb6, 10, List.of(10, 12, 22),
                (i, a, u, s, v, t, b) -> shot(
                        3.4 * u, sin(2 * PI*u + t), cos(2 * PI*u + t), 2.3 * sin(2 * PI*u - t), .3 * u, .3,
                        speed(4, .13), turn(7, 22 * sin(a + t)), speed(11, .39), turn(14, -24 * sin(a + t))));
    }
}
