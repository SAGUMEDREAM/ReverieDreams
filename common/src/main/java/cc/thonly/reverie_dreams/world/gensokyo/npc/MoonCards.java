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
import static java.lang.Math.sqrt;

final class MoonCards {
    private MoonCards() {}

    // A glider moves on the wrapped 5x5 vial. The revival card fires the newborn cells
    // and the afterimage of the cells lost in the preceding generation.
    private static final int[] GENERATIONS = generations();

    private static int[] generations() {
        int[] history = new int[20];
        int cells = 0b00000_00000_00111_00100_00010;
        for (int tick = 0; tick < history.length; tick++) {
            history[tick] = cells;
            int next = 0;
            for (int i = 0; i < 25; i++) {
                int neighbors = 0;
                for (int y = -1; y <= 1; y++) {
                    for (int x = -1; x <= 1; x++) {
                        if (x == 0 && y == 0) continue;
                        int slot = ((i / 5 + 5 + y) % 5) * 5 + (i % 5 + 5 + x) % 5;
                        neighbors += (cells >> slot) & 1;
                    }
                }
                if (neighbors == 3 || neighbors == 2 && (cells & (1 << i)) != 0) next |= 1 << i;
            }
            cells = next;
        }
        return history;
    }

    private static boolean alive(int lane, int beat) {
        return (GENERATIONS[beat % GENERATIONS.length] & (1 << lane)) != 0;
    }

    static void write(Book book) {
        // erin
        // 天丸「壶中天地」
        book.add("touhou/th08/s06a_001_normal", "bubble", 0x72d5da, 10, List.of(13, 18),
                (i, a, u, s, v, t, b) -> shot(
                        (2 + .8 * sin(a)) * cos(a + t), sin(a) + .25 * cos(2 * a), .4 * s, 2.5 * cos(a - t), .3 * u, .23,
                        bend(2, 2 * v), straight(10), turn(15, -26 * v)));

        // 觉神「神代的记忆」
        book.add("touhou/th08/s06a_002_normal", "arrow", 0xce96bc, 9, List.of(10, 12, 18),
                (i, a, u, s, v, t, b) -> shot(
                        3 * cos(t - i * .4), .9 * sin(t - i * .4), i * .2, 2.5 * u + cos(t - i * .4), .25 * s, .31,
                        hold(2, 9 - i), turn(12, 11 * v)));

        // 苏活「生命游戏　-生命游戏-」
        book.add("touhou/th08/s06a_003_normal", "bacillus", 0xfd9c67, 25, List.of(11, 11, 18),
                (i, a, u, s, v, t, b) -> alive(i, b) ? shot(
                        (i % 5 - 2) * 1.65, (i / 5 - 2) * .6, .4 * v, (i % 5 - 2) * 1.25 + sin(t), .22 * (i / 5 - 2), .24,
                        hold(3, 1 + i % 5), speed(10, .32)) : null);

        // 操神「思兼神器」
        book.add("touhou/th08/s06a_004_normal", "arrow", 0x95acea, 8, List.of(9, 10, 19),
                (i, a, u, s, v, t, b) -> shot(
                        s * (1.8 + .85 * sin(a + t)), 1.1 * cos(2 * a + t), sin(2 * a), 2.8 * sin(2 * a - t), .3 * s, .33,
                        turn(6, s * 15), turn(12, -22 * s)));

        // 天咒「阿波罗13」
        book.add("touhou/th08/s06a_005_normal", "star", 0xdac282, 13, List.of(17, 21),
                (i, a, u, s, v, t, b) -> shot(
                        3.7 * u, 1.15 * sin(PI*u), 1.5 * u * u, 3 * cos(a + t), .3 * sin(a + t), .23,
                        push(3, .018), straight(12), turn(15, 21 * u)));

        // 秘术「天文密葬法」
        book.add("touhou/th08/s06a_006_normal", "arrow", 0xa69ff9, 12, List.of(17, 20),
                (i, a, u, s, v, t, b) -> shot(
                        (1 + i % 3) * cos(a - t), (1.3 - .2 * (i % 3)) * sin(a - t), cos(t + a), -2 * cos(a - t), .32 * sin(a), .3,
                        hold(3, 3 * (i % 3) + 2), turn(13, -14 * s)));

        // 禁药「蓬莱之药」
        book.add("touhou/th08/s06a_007_normal", "bacillus", 0xd07ab6, 10, List.of(10, 12, 20),
                (i, a, u, s, v, t, b) -> shot(
                        s * (1 + sin(2 * a + t)), 1.3 * u, cos(2 * a + t) * s, 2 * s * cos(t + PI*u), .35 * u, .26,
                        speed(5, .1), speed(10, .38), turn(14, 16 * s)));

        // 天丸「壶中天地」
        book.add("touhou/th08/s06a_001_hard", "ball", 0x7cc8ff, 12, List.of(14, 18),
                (i, a, u, s, v, t, b) -> shot(
                        (2.1 + 1.4 * cos(2 * a)) * sin(a + t), 1.2 * cos(a), sin(a + t), 2.5 * cos(3 * a - t), .3 * s, .26,
                        bend(2, -2.7 * v), straight(9), turn(13, 26 * v)));

        // 神符「天人的系谱」
        book.add("touhou/th08/s06a_002_hard", "arrow", 0xcc86bd, 12, List.of(13, 17),
                (i, a, u, s, v, t, b) -> shot(
                        3.5 * u, 1.25 - .75 * (i % 3), .4 * (i % 3), 1.7 * (i / 3 - 1.5) + sin(t), .35 * cos(a + t), .31,
                        turn(4, (i % 3 - 1) * 17), turn(11, (1 - i % 3) * 27)));

        // 苏生「再起游戏」
        book.add("touhou/th08/s06a_003_hard", "bacillus", 0xfd9c67, 25, List.of(9, 9, 15),
                (i, a, u, s, v, t, b) -> alive(i, b) != alive(i, b + 1) ? shot(
                        3.5 * sin(2 * PI*(i % 5) / 5 + t), (i / 5 - 2) * .65, cos(2 * PI*(i % 5) / 5 + t), 1.8 * cos(a - t) + .55 * u, .4 * sin(a), .25,
                        turn(6, 14 * s), hold(9, 3), speed(13, .36)) : null);

        // 神脑「思兼之脑」
        book.add("touhou/th08/s06a_004_hard", "needle", 0x96ade7, 11, List.of(11, 14, 21),
                (i, a, u, s, v, t, b) -> shot(
                        3.4 * sin(a * 3 + t), 1.2 * cos(a * 4 - t), sin(a * 2), 3 * cos(a * 5 + t), .33 * sin(a * 2), .29,
                        turn(4, 23 * sin(a + t)), turn(9, -38 * sin(a + t)), turn(15, 17 * sin(a + t))));

        // 天咒「阿波罗13」
        book.add("touhou/th08/s06a_005_hard", "star", 0xdac282, 13, List.of(14, 16, 22),
                (i, a, u, s, v, t, b) -> shot(
                        3.8 * cos(a + t), 1.25 * sin(a + t), 1 + sin(2 * a), 2.8 * cos(3 * a - t), .5 * sin(3 * a - t), .29,
                        hold(3, 1 + i % 4), turn(8, 15 * v), speed(11, .4), turn(14, -23 * v)));

        // 秘术「天文密葬法」
        book.add("touhou/th08/s06a_006_hard", "arrow", 0xd78d9b, 12, List.of(12, 15, 22),
                (i, a, u, s, v, t, b) -> shot(
                        3.5 * cos(a - t), 1.2 * sin(a - t), cos(a * 3), 1.8 * cos(a + 2 * t), .4 * sin(a + 2 * t), .28,
                        bend(2, 3.4 * s), straight(9), turn(10, -32 * s), speed(14, .4)));

        // 禁药「蓬莱之药」
        book.add("touhou/th08/s06a_007_hard", "bacillus", 0xd676b0, 12, List.of(13, 18),
                (i, a, u, s, v, t, b) -> shot(
                        s * (2 + 1.5 * sin(2 * a + t)), u, cos(2 * a + t), -s * 2.6 * cos(2 * a - t), .35 * u, .24,
                        hold(3, 2 + i % 3), push(8, .014), straight(17), turn(19, 22 * s)));

        // 药符「壶中大银河」
        book.add("touhou/th08/s06b_001_normal", "bubble", 0x56a1ff, 11, List.of(13, 18),
                (i, a, u, s, v, t, b) -> shot(
                        3.6 * sqrt(abs(u)) * sin(i * 2.4 + t), 1.2 * cos(i * 2.4 + t), sin(a), 2.4 * sin(a - t), .32 * cos(a + t), .25,
                        bend(2, 2.2 * u), straight(12), turn(16, -17 * u)));

        // 药符「壶中大银河」
        book.add("touhou/th08/s06b_001_hard", "star", 0xc8adff, 13, List.of(14, 16, 22),
                (i, a, u, s, v, t, b) -> shot(
                        (1 + 3 * abs(u)) * cos(3 * a + t), u * sin(3 * a + t), sin(2 * a - t), 3 * sin(a + 2 * t), .4 * cos(a + 2 * t), .22 + .12 * abs(u),
                        turn(5, 19 * u), bend(9, -3 * u), straight(19)));

        // houraisan_kaguya
        // 难题「龙颈之玉　-五色弹丸-」
        book.add("touhou/th08/s06b_002_normal", "ball", 0xa0ccc0, 10, List.of(12, 18),
                (i, a, u, s, v, t, b) -> shot(
                        s * (1 + 2 * cos(2 * a + t)), sin(2 * a + t), .3 * (i % 5), 2.4 * cos(2 * a - t), .4 * s, .21 + .03 * (i % 5),
                        turn(6, 13 * s), turn(14, -18 * s)));

        // 难题「佛之御石钵　-不碎意志-」
        book.add("touhou/th08/s06b_003_normal", "medium_orb", 0xdd928a, 9, List.of(12, 19),
                (i, a, u, s, v, t, b) -> shot(
                        3.7 * u, 2 * u * u - 1, u * u, 2.5 * u + sin(t), .4 * abs(u), .23,
                        drop(2, .011, 6), drop(8, -.012, 7), speed(16, .32)));

        // 难题「火鼠裘衣　-不焦之心-」
        book.add("touhou/th08/s06b_004_normal", "fireball", 0xff7e70, 9, List.of(10, 10, 20),
                (i, a, u, s, v, t, b) -> shot(
                        3.6 * u, 1.2 - abs(u), sin(a + t), 2.4 * sin(a + t), .3 * cos(3 * a), .24,
                        bend(1, 2.3 * s), straight(8), turn(10, -23 * s)));

        // 难题「蓬莱弹之枝　-虹色弹幕-」
        book.add("touhou/th08/s06b_006_normal", "star", 0xeea5e9, 12, List.of(15, 20),
                (i, a, u, s, v, t, b) -> shot(
                        (i / 4 - 1) * (1 + i % 4), .68 * (i % 4 - 1.5), sin(a + t), 3 * sin(a * 3 + t), .36 * u, .26,
                        hold(2, 1 + 2 * (i % 4)), turn(11, 16 * (i / 4 - 1))));

        // 「永夜返还　-新月-」
        book.add("touhou/th08/s06b_007_normal", "lunatic_moon", 0xd696dd, 8, List.of(10, 20),
                (i, a, u, s, v, t, b) -> shot(
                        3.2 * cos(a), 1.2 * sin(a), cos(t + a), 2.2 * cos(a - t), .35 * sin(a - t), .2,
                        speed(5, .09), turn(9, -18 * v), speed(14, .32)));

        // 「永夜返还　-子之二刻-」
        book.add("touhou/th08/s06b_008_normal", "pellet", 0xc4b2e2, 8, List.of(8, 16, 22),
                (i, a, u, s, v, t, b) -> shot(
                        3.3 * u, v * .95, sin(t + u), 2.6 * u + .7 * v, -.3 * v, .28,
                        hold(4, 3 + 4 * (b % 2)), turn(13, 12 * s)));

        // 「永夜返还　-丑之二刻-」
        book.add("touhou/th08/s06b_009_normal", "rice", 0xc1b3e4, 9, List.of(10, 12, 20),
                (i, a, u, s, v, t, b) -> shot(
                        3 * cos(a + t), sin(a + t), v * cos(a), 2 * sin(2 * a - t), .35 * s, .27,
                        turn(4, 24 * v), hold(8, 4), turn(13, -38 * v)));

        // 「永夜返还　-寅之二刻-」
        book.add("touhou/th08/s06b_010_normal", "arrowhead", 0xcacbd1, 10, List.of(11, 19),
                (i, a, u, s, v, t, b) -> shot(
                        (3 - abs(u)) * s, u, sin(2 * a + t), 2.5 * cos(3 * a + t), .3 * sin(a + t), .28,
                        push(3, .014), straight(12), turn(15, -26 * s)));

        // 「永夜返还　-黎明-」
        book.add("touhou/th08/s06b_011_normal", "light_orb", 0xffb970, 12, List.of(15, 22),
                (i, a, u, s, v, t, b) -> shot(
                        3.8 * u, -1 + 2 * abs(u), cos(t), 3 * u, .45 * sin(a + t), .23,
                        drop(1, .012, 7), drop(8, -.011, 9), push(18, .009)));

        // 神宝「辉煌龙形发饰」
        book.add("touhou/th08/s06b_002_hard", "highlight_orb", 0xa0ccc0, 10, List.of(11, 12, 20),
                (i, a, u, s, v, t, b) -> shot(
                        3.5 * sin(PI*u + t), 1.25 * u, cos(PI*u + t), 2.4 * cos(2 * PI*u - t), .42 * u, .25,
                        bend(2, 3 * sin(PI*u + t)), straight(11), turn(14, -19 * sin(PI*u + t))));

        // 神宝「佛门钻石」
        book.add("touhou/th08/s06b_003_hard", "arrowhead", 0xa4c0e9, 12, List.of(14, 18),
                (i, a, u, s, v, t, b) -> shot(
                        3.6 * u, s * 1.35 * (1 - abs(u)), sin(PI*u), -2.8 * u, .38 * s, .31,
                        turn(5, 24 * s), turn(13, -37 * s)));

        // 神宝「火蜥蜴护盾」
        book.add("touhou/th08/s06b_004_hard", "fireball_glowy", 0xff756f, 10, List.of(10, 10, 23),
                (i, a, u, s, v, t, b) -> shot(
                        3.5 * cos(a), 1.3 * sin(a), .5 * v, 2 * cos(a + t), .45 * sin(a + t), .23,
                        bend(1, 3.6 * s), straight(8), turn(10, -31 * s), speed(14, .36)));

        // 神宝「蓬莱玉枝　-梦色之乡-」
        book.add("touhou/th08/s06b_006_hard", "star", 0xeda7ec, 14, List.of(16, 21),
                (i, a, u, s, v, t, b) -> shot(
                        s * (.4 + .55 * (i / 2)), .8 * sin(i / 2 * 1.4 + t) + .5 * u, cos(i / 2 + t), 3 * cos(3 * a - t), .35 * cos(a), .24,
                        hold(3, 1 + i / 2), turn(11, 18 * s), turn(17, -29 * s)));

        // 「永夜返还　-上弓之月-」
        book.add("touhou/th08/s06b_007_hard", "lunatic_moon", 0xa0b3e4, 11, List.of(13, 18),
                (i, a, u, s, v, t, b) -> shot(
                        3.7 * u, .9 * sqrt(1 - u * u) * s + .35, cos(a - t), 2.8 * u * cos(t), .4 * sin(a - t), .26,
                        bend(3, 2.8 * u), straight(11), turn(13, -28 * u)));

        // 「永夜返还　-子之三刻-」
        book.add("touhou/th08/s06b_008_hard", "pellet", 0xb9b7e9, 12, List.of(10, 10, 22),
                (i, a, u, s, v, t, b) -> shot(
                        2.6 * (i % 3 - 1), .7 * (i / 3 - 1.5), .4 * (b % 3), 3 * u + sin(t), .35 * cos(3 * a), .26,
                        hold(3, 2 + 3 * (i % 3)), turn(13, -14 * v), speed(15, .36)));

        // 「永夜返还　-丑时三刻-」
        book.add("touhou/th08/s06b_009_hard", "rice", 0xbc8cda, 12, List.of(12, 13, 21),
                (i, a, u, s, v, t, b) -> shot(
                        3.6 * sin(a + t), cos(3 * a + t), sin(a - t), 2.4 * cos(a - 2 * t), .36 * sin(a), .25,
                        turn(3, 22 * s), hold(6, 6), turn(13, -38 * s), turn(18, 16 * s)));

        // 「永夜返还　-寅之三刻-」
        book.add("touhou/th08/s06b_010_hard", "arrowhead", 0xc5cfd2, 12, List.of(13, 15, 23),
                (i, a, u, s, v, t, b) -> shot(
                        s * (3.5 - .45 * (i / 2)), 1.2 * cos(a + t), .35 * (i / 2), 2 * u - 1.6 * s, .3 * s, .27,
                        speed(4, .16), speed(8, .29), speed(12, .41), turn(15, 16 * s)));

        // 「永夜返还　-启明星-」
        book.add("touhou/th08/s06b_011_hard", "star", 0xffbd67, 15, List.of(18, 22),
                (i, a, u, s, v, t, b) -> shot(
                        (1.9 + 1.4 * cos(5 * a)) * sin(a - t), (1 + .4 * cos(5 * a)) * cos(a - t), 1 + sin(t), 3 * sin(2 * a + t), .4 * cos(2 * a + t), .25 + .04 * (i % 3),
                        hold(2, 1 + i % 3 * 3), turn(10, 24 * u), push(14, .011), straight(21)));

        // huziwara_no_mokou
        // 时效「月之岩座之咒」
        book.add("touhou/th08/s07_005_extra", "oval", 0xdb7a4d, 10, List.of(14, 19),
                (i, a, u, s, v, t, b) -> shot(
                        3.8 * u, 1.4 - .7 * (i % 3), 1 + sin(t + a), 2.7 * u - v, .32 * s, .2,
                        hold(2, 2 + abs(i - 5)), drop(10, -.008, 6), speed(17, .36)));

        // 不死「火之鸟　-凤翼天翔-」
        book.add("touhou/th08/s07_006_extra", "fireball", 0xef7994, 12, List.of(12, 17),
                (i, a, u, s, v, t, b) -> shot(
                        s * (.3 + .72 * (i / 2)), 1.25 * sin(PI*abs(u) + t), cos(2 * a), 3 * u * cos(t), .42 * sin(a + t), .28,
                        drop(1, .009, 6), drop(7, -.013, 8), turn(16, 19 * s)));

        // 藤原「灭罪寺院伤」
        book.add("touhou/th08/s07_007_extra", "amulet", 0xff6632, 11, List.of(12, 18),
                (i, a, u, s, v, t, b) -> shot(
                        3.8 * u, 1.25 - 2 * abs(u), .4 * s, 2.4 * cos(3 * a + t), .4 * s, .26,
                        turn(4, 17 * u), hold(8, 4), turn(13, -27 * u)));

        // 不死「徐福时空」
        book.add("touhou/th08/s07_008_extra", "fireball", 0xc47498, 9, List.of(9, 10, 23),
                (i, a, u, s, v, t, b) -> shot(
                        3.4 * sin(a - t), 1.2 * cos(a - t), sin(2 * a), -2.8 * sin(a + t), .32 * cos(a + t), .26,
                        hold(5, 4 + i % 4), turn(14, 25 * v), turn(19, -33 * v)));

        // 灭罪「正直者之死」
        book.add("touhou/th08/s07_009_extra", "needle", 0xff6c49, 7, List.of(7, 7, 22),
                (i, a, u, s, v, t, b) -> shot(
                        v * 3.6, .4 * (i - 3), .3 * i, 2 * u + sin(t), .23 * s, .38,
                        turn(6, -16 * v), turn(12, 26 * v)));

        // 虚人「呜」
        book.add("touhou/th08/s07_010_extra", "light_orb", 0xd27fa5, 10, List.of(11, 12, 20),
                (i, a, u, s, v, t, b) -> shot(
                        3.5 * u, sin(6 * u - t), sin(t) * s, 2.6 * sin(2 * a + t), .33 * u, .25,
                        speed(3, .14), hold(7, 5), speed(13, .38), turn(17, 13 * s)));

        // 不灭「不死鸟之尾」
        book.add("touhou/th08/s07_011_extra", "fireball_glowy", 0xff6632, 12, List.of(13, 18),
                (i, a, u, s, v, t, b) -> shot(
                        3.5 * u, 1.35 - 2 * u * u, cos(3 * a + t), 3.3 * sin(PI*u + t), .4 * cos(PI*u + t), .2 + .1 * (1 - abs(u)),
                        bend(2, 2.6 * u), straight(12), turn(15, -23 * u)));

        // 蓬莱「凯风快晴　-富士山火山-」
        book.add("touhou/th08/s07_012_extra", "fireball", 0xff5e34, 11, List.of(14, 14, 27),
                (i, a, u, s, v, t, b) -> shot(
                        3.7 * u, .9 - 1.9 * abs(u), 1 + abs(u), 3.9 * u + 1.15 * sin(2 * t), .4 * cos(a), .27,
                        drop(1, .021, 6), drop(7, -.018, 13)));

        // 「被不死鸟凭附」
        book.add("touhou/th08/s07_013_extra", "arrowhead", 0xef7994, 12, List.of(12, 15, 21),
                (i, a, u, s, v, t, b) -> shot(
                        3.8 * s * abs(sin(a)), 1.2 * cos(2 * a + t), sin(3 * a), -s * (1.8 + 1.4 * cos(t)) + .8 * sin(2 * t), .4 * u, .29,
                        turn(5, 18 * s), turn(10, -39 * s), turn(15, 24 * s)));

        // 「蓬莱人偶」
        book.add("touhou/th08/s07_014_extra", "fireball", 0xf5686d, 10, List.of(9, 10, 21),
                (i, a, u, s, v, t, b) -> shot(
                        2.7 * s + .6 * sin(2 * a + t), .5 * (i / 2 - 2), i % 3 * .45, 2.7 * cos(2 * a + t), .4 * sin(2 * a + t), .26,
                        hold(4, 5 - i / 2), drop(10, .008, 5), drop(15, -.011, 7)));

        // 「不灭弹幕」
        book.add("touhou/th08/s07_015_extra", "fireball_glowy", 0xff5e36, 14, List.of(14, 15, 22),
                (i, a, u, s, v, t, b) -> shot(
                        (1.8 + 1.7 * cos(3 * a + t)) * cos(a), 1.3 * sin(a), 1 + cos(t - a), 3.4 * cos(a - t), .4 * sin(2 * a), .27,
                        bend(1, 3.6 * v), straight(8), hold(9, 4), turn(14, -32 * v), speed(16, .4)));
    }
}
