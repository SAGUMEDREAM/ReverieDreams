package cc.thonly.reverie_dreams.world.gensokyo.npc;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;

import java.util.List;

import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Blow.DASH;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Blow.DIVE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Blow.LIFT;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Blow.PALM;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Blow.SLASH;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Blow.STOMP;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Blow.THRUST;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Formation.CHORD;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Formation.COLUMN;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Formation.CROSS;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Formation.ECHO;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Formation.GATE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Formation.MINE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Formation.ORBIT;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Formation.PETALS;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Formation.RAIN;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Formation.REVERSE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Formation.RING;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Formation.SCISSORS;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Formation.SPIRAL;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Formation.STASIS;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Formation.STREAM;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Formation.TRACE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Formation.WAVE;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Formation.WINGS;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Blow;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Formation;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Step;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Strike;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.BossCombo.Volley;

/** Non-spell sequences. The two kinds of step share timing but never share a hit check. */
final class BossCombos {
    private BossCombos() {}

    private static BossCombo chain(SimpleParticleType trail, DuelSound call, DuelSound finish, Step... steps) {
        return new BossCombo(trail, call, finish, List.of(steps));
    }

    // Frame data is in ticks. A charge takes long enough to be visible even at point blank.
    private static Strike hit(Blow blow, int windup, double reach, double width, double damage, int rest) {
        int active = switch (blow) {
            case DASH -> (int) Math.ceil(reach / 1.45);
            case DIVE -> (int) Math.ceil(reach / 1.25);
            case SLASH -> 4;
            case STOMP -> 1;
            case PALM, THRUST, LIFT -> 2;
        };
        return new Strike(blow, windup, active, reach, width, (float) damage, rest);
    }

    private static Volley fire(Formation shape, int windup, int waves, int interval, int lanes,
                               double degrees, double speed, int rest) {
        return new Volley(shape, windup, waves, interval, lanes, degrees, (float) speed, rest);
    }

    static BossCombo forRole(String id) {
        return switch (id) {
            // Scarlet Devil Mansion and the Netherworld
            case "rumia" -> chain(ParticleTypes.SQUID_INK, DuelSound.FOCUS, DuelSound.PIN,
                    fire(WINGS, 12, 2, 8, 4, 14, .22, 5), fire(REVERSE, 9, 2, 6, 7, 16, .23, 16));
            case "cirno" -> chain(ParticleTypes.SNOWFLAKE, DuelSound.GLINT, DuelSound.SHIMMER,
                    fire(STASIS, 13, 3, 5, 6, 13, .27, 5), fire(SCISSORS, 9, 3, 5, 4, 9, .34, 15));
            case "meirin" -> chain(ParticleTypes.CRIT, DuelSound.PIN, DuelSound.PULSE,
                    hit(DASH, 13, 10, .62, 2, 4), hit(PALM, 7, 2.5, .8, 2.5, 4),
                    hit(LIFT, 9, 2.8, .72, 3, 5), fire(WAVE, 8, 2, 5, 6, 14, .26, 16));
            case "patchouli" -> chain(ParticleTypes.ENCHANT, DuelSound.SHIMMER, DuelSound.GLINT,
                    fire(ORBIT, 16, 5, 6, 3, 12, .24, 6), fire(COLUMN, 12, 3, 6, 5, 11, .3, 18));
            case "sakuya" -> chain(ParticleTypes.END_ROD, DuelSound.PIN, DuelSound.FOCUS,
                    fire(STASIS, 14, 3, 4, 5, 10, .39, 4), hit(DASH, 12, 10.5, .48, 1.8, 5),
                    hit(THRUST, 7, 2.8, .46, 3, 16));
            case "remilia" -> chain(ParticleTypes.CRIMSON_SPORE, DuelSound.SURGE, DuelSound.SHIMMER,
                    hit(DIVE, 16, 12, .78, 3, 5), hit(THRUST, 9, 3.9, .55, 3.5, 6),
                    fire(WINGS, 8, 2, 5, 5, 14, .29, 17));
            case "flandre" -> chain(ParticleTypes.FIREWORK, DuelSound.FOCUS, DuelSound.PIN,
                    fire(ORBIT, 14, 4, 5, 4, 12, .26, 5), hit(DASH, 14, 11, .74, 2.5, 5),
                    hit(STOMP, 14, 3.25, .9, 4, 21));
            case "letty_whiterock" -> chain(ParticleTypes.WHITE_ASH, DuelSound.GLINT, DuelSound.FOCUS,
                    fire(RAIN, 16, 4, 7, 4, 14, .21, 6), fire(STASIS, 11, 2, 9, 9, 12, .32, 18));
            case "chen" -> chain(ParticleTypes.POOF, DuelSound.PIN, DuelSound.GLINT,
                    hit(DASH, 11, 9.5, .54, 1.8, 4), hit(DASH, 8, 7, .52, 2, 4),
                    hit(SLASH, 7, 2.4, .44, 2.3, 15));
            case "alice" -> chain(ParticleTypes.ENCHANTED_HIT, DuelSound.GLINT, DuelSound.SHIMMER,
                    fire(GATE, 13, 3, 7, 3, 12, .29, 6), fire(CHORD, 10, 3, 7, 2, 9, .31, 15));
            case "prismriver" -> chain(ParticleTypes.NOTE, DuelSound.SHIMMER, DuelSound.PIN,
                    fire(CHORD, 14, 3, 8, 2, 10, .26, 4), fire(WAVE, 9, 3, 5, 7, 12, .24, 15));
            case "lunasa_prismriver" -> chain(ParticleTypes.NOTE, DuelSound.FOCUS, DuelSound.PULSE,
                    fire(ECHO, 15, 3, 9, 5, 10, .21, 5), fire(WINGS, 9, 2, 8, 7, 11, .29, 17));
            case "merlin_prismriver" -> chain(ParticleTypes.NOTE, DuelSound.SURGE, DuelSound.DASH,
                    fire(STREAM, 11, 4, 4, 3, 7, .43, 6), fire(CHORD, 10, 2, 9, 3, 11, .34, 16));
            case "lyrica_prismriver" -> chain(ParticleTypes.NOTE, DuelSound.PIN, DuelSound.PULSE,
                    fire(WAVE, 9, 5, 4, 4, 9, .32, 3), fire(ECHO, 8, 4, 5, 4, 12, .28, 13));
            case "youmu" -> chain(ParticleTypes.SOUL, DuelSound.GLINT, DuelSound.PIN,
                    hit(DASH, 12, 12, .54, 2.5, 4), hit(SLASH, 7, 3.2, .4, 2.5, 4),
                    hit(THRUST, 9, 4.2, .42, 3.5, 18));
            case "yuyuko" -> chain(ParticleTypes.CHERRY_LEAVES, DuelSound.SHIMMER, DuelSound.FOCUS,
                    fire(PETALS, 14, 4, 6, 5, 12, .19, 6), fire(REVERSE, 10, 3, 7, 7, 12, .24, 16));
            case "ran" -> chain(ParticleTypes.ENCHANTED_HIT, DuelSound.SURGE, DuelSound.FOCUS,
                    fire(SPIRAL, 12, 3, 6, 9, 12, .24, 6), hit(DIVE, 13, 11, .65, 2.8, 4),
                    hit(SLASH, 10, 3.3, .54, 3, 17));
            case "yakumo_yukai" -> chain(ParticleTypes.REVERSE_PORTAL, DuelSound.FOCUS, DuelSound.SURGE,
                    fire(GATE, 14, 3, 8, 5, 10, .31, 5), fire(CROSS, 12, 4, 6, 3, 12, .26, 18));

            // Bamboo forest, the moon and Youkai Mountain
            case "wriggle_nightbug" -> chain(ParticleTypes.FIREFLY, DuelSound.GLINT, DuelSound.PULSE,
                    fire(TRACE, 10, 5, 4, 3, 12, .23, 4), fire(ORBIT, 8, 4, 6, 4, 15, .29, 14));
            case "mystia_lorelei" -> chain(ParticleTypes.NOTE, DuelSound.GLINT, DuelSound.SHIMMER,
                    fire(WINGS, 13, 3, 6, 4, 11, .24, 5), fire(ECHO, 10, 3, 8, 5, 12, .27, 16));
            case "kamishirasawa_keine" -> chain(ParticleTypes.ENCHANT, DuelSound.PIN, DuelSound.FOCUS,
                    fire(TRACE, 12, 4, 6, 5, 10, .28, 4), fire(ECHO, 10, 4, 6, 5, 10, .31, 15));
            case "reimu" -> chain(ParticleTypes.ENCHANTED_HIT, DuelSound.PIN, DuelSound.SHIMMER,
                    fire(GATE, 12, 2, 6, 5, 14, .3, 4), hit(DASH, 12, 8.5, .51, 1.6, 4),
                    hit(PALM, 7, 2.1, .69, 2, 4), hit(PALM, 7, 2.45, .76, 2.4, 15));
            case "marisa" -> chain(ParticleTypes.FIREWORK, DuelSound.SURGE, DuelSound.GLINT,
                    fire(SPIRAL, 11, 4, 4, 5, 11, .33, 6), fire(STREAM, 16, 6, 3, 3, 4, .52, 18));
            case "inaba_tewi" -> chain(ParticleTypes.HAPPY_VILLAGER, DuelSound.PIN, DuelSound.PULSE,
                    fire(MINE, 11, 3, 6, 4, 15, .22, 4), fire(SCISSORS, 9, 2, 7, 5, 10, .34, 15));
            case "reisen" -> chain(ParticleTypes.PORTAL, DuelSound.SURGE, DuelSound.GLINT,
                    fire(WAVE, 11, 4, 4, 5, 9, .33, 5), fire(STASIS, 10, 3, 6, 5, 12, .36, 14));
            case "erin" -> chain(ParticleTypes.END_ROD, DuelSound.FOCUS, DuelSound.PIN,
                    fire(TRACE, 14, 4, 6, 3, 7, .43, 7), fire(CROSS, 10, 3, 7, 3, 8, .39, 17));
            case "houraisan_kaguya" -> chain(ParticleTypes.GLOW, DuelSound.SHIMMER, DuelSound.SURGE,
                    fire(PETALS, 15, 5, 5, 3, 14, .23, 5), fire(COLUMN, 10, 5, 5, 4, 9, .31, 17));
            case "huziwara_no_mokou" -> chain(ParticleTypes.FLAME, DuelSound.FOCUS, DuelSound.PULSE,
                    hit(DIVE, 14, 11, .7, 2.5, 5), hit(LIFT, 9, 2.55, .71, 3, 5),
                    fire(RING, 10, 2, 8, 12, 15, .31, 15));
            case "lunar" -> chain(ParticleTypes.GLOW, DuelSound.GLINT, DuelSound.FOCUS,
                    fire(RING, 13, 2, 9, 14, 9, .23, 5), fire(ECHO, 10, 2, 9, 6, 12, .25, 16));
            case "medicine_melancholy" -> chain(ParticleTypes.WITCH, DuelSound.SHIMMER, DuelSound.GLINT,
                    fire(MINE, 14, 4, 7, 5, 13, .19, 5), fire(PETALS, 10, 3, 6, 4, 16, .24, 17));
            case "aya" -> chain(ParticleTypes.SMALL_GUST, DuelSound.PIN, DuelSound.SURGE,
                    hit(DASH, 12, 13, .55, 2, 5), fire(WINGS, 7, 2, 5, 4, 11, .36, 4),
                    hit(DIVE, 11, 10, .59, 2.7, 17));
            case "kazami_yuka" -> chain(ParticleTypes.FALLING_NECTAR, DuelSound.SURGE, DuelSound.SHIMMER,
                    fire(PETALS, 16, 4, 8, 4, 11, .22, 7), fire(STREAM, 14, 5, 4, 5, 5, .46, 20));
            case "onozuka_komachi" -> chain(ParticleTypes.SOUL, DuelSound.PIN, DuelSound.SLASH,
                    fire(REVERSE, 12, 2, 7, 6, 14, .26, 5), hit(DASH, 12, 11, .64, 2, 5),
                    hit(SLASH, 12, 4.4, .49, 3.6, 19));
            case "shikieiki_yamaxanadu" -> chain(ParticleTypes.END_ROD, DuelSound.GLINT, DuelSound.SHIMMER,
                    fire(GATE, 14, 3, 7, 3, 14, .31, 6), fire(COLUMN, 12, 2, 9, 7, 8, .37, 18));
            case "aki_shizuha" -> chain(ParticleTypes.PALE_OAK_LEAVES, DuelSound.GLINT, DuelSound.DASH,
                    fire(SPIRAL, 12, 4, 6, 5, 14, .21, 4), fire(RAIN, 10, 3, 7, 4, 13, .27, 16));
            case "aki_minoriko" -> chain(ParticleTypes.FALLING_NECTAR, DuelSound.PIN, DuelSound.PULSE,
                    fire(RAIN, 13, 5, 6, 3, 9, .26, 5), fire(WAVE, 9, 2, 8, 8, 11, .23, 14));
            case "kagiyama_hina" -> chain(ParticleTypes.WITCH, DuelSound.FOCUS, DuelSound.PIN,
                    fire(ORBIT, 13, 5, 5, 4, 13, .24, 5), fire(SPIRAL, 11, 4, 5, 8, 10, .27, 17));
            case "kawasiro_nitori" -> chain(ParticleTypes.SPLASH, DuelSound.SURGE, DuelSound.IMPACT,
                    fire(CHORD, 11, 3, 6, 2, 7, .34, 5), fire(TRACE, 9, 5, 4, 3, 6, .4, 15));
            case "kochiuya_sanae" -> chain(ParticleTypes.SMALL_GUST, DuelSound.GLINT, DuelSound.DASH,
                    fire(WAVE, 12, 4, 6, 6, 10, .28, 4), fire(SPIRAL, 10, 3, 6, 7, 12, .26, 15));
            case "yasaka_kanako" -> chain(ParticleTypes.ELECTRIC_SPARK, DuelSound.FOCUS, DuelSound.PIN,
                    fire(COLUMN, 16, 4, 8, 5, 8, .34, 6), fire(GATE, 10, 3, 8, 4, 12, .29, 19));
            case "moriya_suwako" -> chain(ParticleTypes.SPLASH, DuelSound.PIN, DuelSound.PULSE,
                    hit(DIVE, 15, 9.5, .7, 2, 4), hit(STOMP, 10, 2.9, .8, 2.6, 6),
                    fire(RING, 9, 3, 6, 11, 13, .25, 15));

            // Underground, Myouren Temple and the mausoleum
            case "kisume" -> chain(ParticleTypes.FALLING_WATER, DuelSound.FOCUS, DuelSound.GLINT,
                    fire(COLUMN, 15, 3, 8, 5, 8, .36, 6), fire(RING, 10, 2, 7, 12, 12, .26, 19));
            case "kurodani_yamame" -> chain(ParticleTypes.ITEM_COBWEB, DuelSound.GLINT, DuelSound.SURGE,
                    fire(CROSS, 14, 4, 6, 4, 12, .22, 5), fire(MINE, 10, 3, 6, 4, 11, .28, 17));
            case "mizuhashi_parsee" -> chain(ParticleTypes.WITCH, DuelSound.PIN, DuelSound.DASH,
                    fire(WINGS, 12, 3, 7, 4, 13, .27, 5), fire(ECHO, 9, 3, 7, 4, 13, .33, 16));
            case "hoshiguma_yugi" -> chain(ParticleTypes.DUST_PLUME, DuelSound.FOCUS, DuelSound.IMPACT,
                    hit(DASH, 16, 9, .87, 2.8, 5), hit(PALM, 10, 3, 1, 3.2, 6),
                    hit(STOMP, 16, 4.1, 1.2, 4.5, 24));
            case "komeiji_satori" -> chain(ParticleTypes.ENCHANT, DuelSound.GLINT, DuelSound.SHIMMER,
                    fire(TRACE, 12, 3, 7, 4, 9, .3, 4), fire(REVERSE, 12, 2, 8, 7, 11, .28, 16));
            case "kaenbyou_rin" -> chain(ParticleTypes.SOUL_FIRE_FLAME, DuelSound.PIN, DuelSound.GLINT,
                    hit(DASH, 12, 11, .6, 2, 4), hit(SLASH, 7, 2.4, .4, 2.2, 4),
                    fire(TRACE, 9, 4, 5, 4, 10, .3, 15));
            case "reiuji_utsuh" -> chain(ParticleTypes.FLAME, DuelSound.SURGE, DuelSound.IMPACT,
                    fire(RING, 16, 3, 8, 16, 10, .26, 6), fire(STREAM, 15, 4, 5, 5, 7, .46, 21));
            case "komeiji_koishi" -> chain(ParticleTypes.HEART, DuelSound.GLINT, DuelSound.PULSE,
                    fire(ECHO, 12, 2, 8, 5, 14, .26, 6), hit(DASH, 13, 10.5, .5, 1.8, 5),
                    hit(SLASH, 8, 2.75, .45, 2.5, 17));
            case "nazrin" -> chain(ParticleTypes.END_ROD, DuelSound.PIN, DuelSound.GLINT,
                    fire(SCISSORS, 11, 3, 6, 3, 9, .33, 5), fire(TRACE, 9, 4, 5, 3, 8, .36, 16));
            case "tatara_kogasa" -> chain(ParticleTypes.SPLASH, DuelSound.GLINT, DuelSound.DASH,
                    fire(RAIN, 12, 3, 5, 4, 11, .27, 4), hit(DIVE, 13, 9, .65, 1.9, 4),
                    hit(THRUST, 8, 3, .73, 2.4, 17));
            case "ichirin_unzan" -> chain(ParticleTypes.CLOUD, DuelSound.FOCUS, DuelSound.PULSE,
                    hit(DASH, 16, 10, .9, 2.4, 5), hit(PALM, 9, 3.4, 1.15, 3, 5),
                    hit(LIFT, 11, 3.2, 1, 3.5, 21));
            case "mizuhashi_murasa" -> chain(ParticleTypes.FALLING_WATER, DuelSound.SURGE, DuelSound.PIN,
                    fire(RAIN, 14, 3, 7, 4, 10, .3, 6), hit(DIVE, 16, 11, .76, 2.5, 5),
                    hit(STOMP, 14, 3.7, 1, 3.8, 22));
            case "toramaru_shou" -> chain(ParticleTypes.WAX_ON, DuelSound.GLINT, DuelSound.FOCUS,
                    fire(CROSS, 13, 3, 6, 4, 9, .32, 6), hit(DASH, 11, 10, .6, 2.2, 4),
                    hit(THRUST, 10, 4, .53, 3.1, 17));
            case "hijiri_byakuren" -> chain(ParticleTypes.ENCHANT, DuelSound.FOCUS, DuelSound.GLINT,
                    hit(DASH, 12, 12.5, .66, 2.2, 4), hit(PALM, 7, 2.8, .8, 2.4, 4),
                    hit(DASH, 9, 6, .61, 2.2, 4), hit(LIFT, 9, 2.85, .77, 3.1, 19));
            case "houjuu_nue" -> chain(ParticleTypes.PORTAL, DuelSound.SHIMMER, DuelSound.FOCUS,
                    fire(MINE, 12, 3, 6, 4, 12, .24, 4), fire(CROSS, 9, 4, 5, 3, 13, .34, 17));
            case "miyako_yoshika" -> chain(ParticleTypes.SOUL, DuelSound.FOCUS, DuelSound.PULSE,
                    hit(DIVE, 15, 9, .77, 2.4, 6), hit(PALM, 9, 2.65, .92, 2.8, 5),
                    hit(THRUST, 10, 2.9, .65, 3, 19));
            case "kaku_seiga" -> chain(ParticleTypes.SOUL_FIRE_FLAME, DuelSound.SHIMMER, DuelSound.GLINT,
                    fire(GATE, 12, 3, 7, 4, 10, .28, 6), fire(ORBIT, 10, 4, 6, 3, 9, .33, 16));
            case "soga_no_toziko" -> chain(ParticleTypes.ELECTRIC_SPARK, DuelSound.SURGE, DuelSound.GLINT,
                    fire(COLUMN, 14, 3, 8, 3, 6, .46, 5), fire(TRACE, 10, 4, 5, 3, 8, .39, 17));
            case "mononobe_no_futo" -> chain(ParticleTypes.SMALL_FLAME, DuelSound.GLINT, DuelSound.PIN,
                    fire(ORBIT, 13, 4, 6, 5, 14, .25, 5), fire(REVERSE, 9, 2, 7, 6, 13, .29, 16));
            case "toyosatomimi_no_miko" -> chain(ParticleTypes.WAX_ON, DuelSound.SURGE, DuelSound.PIN,
                    fire(CHORD, 14, 3, 8, 3, 9, .29, 5), fire(STREAM, 10, 5, 4, 2, 6, .44, 16));
            case "hutatsuiwa_mamizou" -> chain(ParticleTypes.POOF, DuelSound.SHIMMER, DuelSound.FOCUS,
                    fire(WINGS, 11, 4, 6, 4, 11, .27, 5), fire(GATE, 12, 3, 7, 5, 12, .29, 18));

            // Shining Needle Castle, the dream world and the seasons
            case "wakasagihime" -> chain(ParticleTypes.SPLASH, DuelSound.SHIMMER, DuelSound.GLINT,
                    fire(RING, 14, 3, 8, 13, 13, .21, 5), fire(WAVE, 9, 4, 5, 5, 12, .24, 16));
            case "sekibanki" -> chain(ParticleTypes.SOUL, DuelSound.SURGE, DuelSound.GLINT,
                    fire(ORBIT, 11, 4, 7, 3, 11, .32, 4), fire(CHORD, 10, 3, 6, 3, 10, .28, 17));
            case "imaizumi_kagerou" -> chain(ParticleTypes.WHITE_SMOKE, DuelSound.FOCUS, DuelSound.DASH,
                    hit(DIVE, 13, 12, .65, 2.6, 4), hit(SLASH, 7, 2.75, .48, 2.3, 4),
                    hit(DASH, 9, 6.5, .67, 2.7, 19));
            case "tsukumo_benben" -> chain(ParticleTypes.NOTE, DuelSound.FOCUS, DuelSound.SURGE,
                    fire(CHORD, 12, 3, 8, 2, 12, .26, 4), fire(SCISSORS, 11, 3, 8, 5, 10, .28, 17));
            case "tsukumo_yatsuhashi" -> chain(ParticleTypes.NOTE, DuelSound.PIN, DuelSound.GLINT,
                    fire(WINGS, 10, 5, 4, 3, 11, .25, 4), fire(WAVE, 9, 5, 4, 5, 9, .32, 15));
            case "kijin_seijia" -> chain(ParticleTypes.REVERSE_PORTAL, DuelSound.GLINT, DuelSound.SHIMMER,
                    fire(REVERSE, 12, 3, 6, 7, 14, .27, 6), fire(WINGS, 9, 3, 6, 5, 10, .33, 15));
            case "horikawa_raiko" -> chain(ParticleTypes.NOTE, DuelSound.SURGE, DuelSound.PULSE,
                    fire(RING, 14, 3, 8, 9, 15, .23, 3), fire(CHORD, 8, 4, 4, 2, 9, .35, 16));
            case "seiran" -> chain(ParticleTypes.PORTAL, DuelSound.PIN, DuelSound.GLINT,
                    fire(GATE, 12, 3, 6, 3, 6, .39, 6), fire(TRACE, 10, 4, 5, 3, 6, .42, 17));
            case "ringo" -> chain(ParticleTypes.FALLING_NECTAR, DuelSound.GLINT, DuelSound.FOCUS,
                    fire(STREAM, 10, 3, 6, 3, 10, .26, 4), fire(PETALS, 12, 3, 7, 6, 13, .29, 15));
            case "doremy_sweet" -> chain(ParticleTypes.END_ROD, DuelSound.SHIMMER, DuelSound.FOCUS,
                    fire(ECHO, 13, 4, 6, 6, 10, .24, 6), fire(STASIS, 11, 3, 6, 5, 11, .31, 18));
            case "kisin_sagume" -> chain(ParticleTypes.WHITE_ASH, DuelSound.FOCUS, DuelSound.SURGE,
                    fire(CROSS, 15, 3, 6, 4, 13, .27, 5), fire(REVERSE, 12, 3, 5, 6, 12, .3, 18));
            case "clownpiece" -> chain(ParticleTypes.SMALL_FLAME, DuelSound.SURGE, DuelSound.IMPACT,
                    fire(WAVE, 10, 5, 4, 5, 11, .31, 5), fire(MINE, 12, 3, 6, 6, 13, .27, 17));
            case "junko" -> chain(ParticleTypes.FLAME, DuelSound.SHIMMER, DuelSound.PIN,
                    fire(RING, 15, 3, 7, 17, 10, .26, 5), fire(RING, 10, 2, 8, 15, 11, .35, 20));
            case "hecatia_lapislazuli" -> chain(ParticleTypes.REVERSE_PORTAL, DuelSound.SURGE, DuelSound.IMPACT,
                    fire(ORBIT, 14, 3, 6, 5, 13, .26, 4), fire(COLUMN, 10, 3, 6, 5, 9, .31, 4),
                    fire(RING, 11, 2, 8, 15, 12, .3, 19));
            case "eternity_larva" -> chain(ParticleTypes.FIREFLY, DuelSound.SHIMMER, DuelSound.DASH,
                    fire(WINGS, 11, 3, 6, 4, 13, .26, 4), fire(PETALS, 10, 3, 6, 4, 14, .24, 15));
            case "sakata_nemuno" -> chain(ParticleTypes.CRIT, DuelSound.FOCUS, DuelSound.SLASH,
                    hit(DASH, 15, 9, .8, 2.4, 5), hit(SLASH, 12, 3.8, .53, 3.8, 7),
                    hit(SLASH, 10, 3, .48, 3.2, 22));
            case "komano_aunn" -> chain(ParticleTypes.WAX_ON, DuelSound.PIN, DuelSound.GLINT,
                    fire(WINGS, 11, 2, 6, 4, 14, .29, 4), hit(DIVE, 12, 9, .6, 2, 4),
                    hit(PALM, 9, 2.6, .84, 2.6, 16));
            case "yatadera_narumi" -> chain(ParticleTypes.SNOWFLAKE, DuelSound.FOCUS, DuelSound.SHIMMER,
                    fire(GATE, 14, 2, 9, 5, 11, .24, 4), fire(RAIN, 11, 4, 7, 4, 11, .26, 18));
            case "nishida_satono" -> chain(ParticleTypes.CHERRY_LEAVES, DuelSound.GLINT, DuelSound.PIN,
                    fire(SCISSORS, 11, 4, 5, 3, 10, .3, 5), fire(CROSS, 9, 3, 6, 4, 12, .28, 14));
            case "teireida_mai" -> chain(ParticleTypes.PALE_OAK_LEAVES, DuelSound.PIN, DuelSound.DASH,
                    fire(SPIRAL, 11, 3, 6, 6, 11, .27, 4), fire(WINGS, 9, 4, 5, 4, 10, .31, 15));
            case "matara_okina" -> chain(ParticleTypes.PORTAL, DuelSound.FOCUS, DuelSound.PIN,
                    fire(GATE, 15, 4, 7, 4, 11, .28, 6), fire(ECHO, 11, 3, 6, 7, 12, .33, 18));

            // Animal Realm and the mountain market
            case "ebisu_eika" -> chain(ParticleTypes.DUST_PLUME, DuelSound.PIN, DuelSound.IMPACT,
                    fire(COLUMN, 13, 4, 7, 4, 9, .27, 5), fire(RING, 10, 2, 8, 12, 11, .24, 17));
            case "ushizaki_urumi" -> chain(ParticleTypes.SPLASH, DuelSound.FOCUS, DuelSound.IMPACT,
                    fire(MINE, 15, 2, 8, 5, 11, .21, 6), hit(DASH, 14, 9, .83, 2.6, 6),
                    hit(STOMP, 13, 3.5, .96, 3.5, 20));
            case "niwatari_kutaka" -> chain(ParticleTypes.WHITE_ASH, DuelSound.PIN, DuelSound.PULSE,
                    fire(GATE, 12, 3, 6, 4, 9, .33, 4), fire(SCISSORS, 10, 3, 5, 4, 11, .31, 15));
            case "kitcho_yachie" -> chain(ParticleTypes.CRIMSON_SPORE, DuelSound.GLINT, DuelSound.SURGE,
                    fire(TRACE, 13, 4, 6, 4, 9, .34, 6), fire(SPIRAL, 10, 4, 6, 6, 10, .3, 16));
            case "joutougu_mayumi" -> chain(ParticleTypes.CRIT, DuelSound.GLINT, DuelSound.PULSE,
                    fire(CHORD, 13, 3, 7, 2, 7, .39, 5), fire(RAIN, 11, 4, 6, 4, 8, .37, 17));
            case "haniyasushin_keiki" -> chain(ParticleTypes.WAX_ON, DuelSound.SHIMMER, DuelSound.FOCUS,
                    fire(ORBIT, 15, 4, 7, 5, 12, .24, 6), fire(GATE, 11, 4, 7, 4, 9, .32, 18));
            case "kurokoma_saki" -> chain(ParticleTypes.SMALL_GUST, DuelSound.SURGE, DuelSound.PULSE,
                    hit(DASH, 14, 14, .72, 2.7, 5), hit(DASH, 10, 9, .64, 2.4, 4),
                    hit(LIFT, 9, 3, .85, 3.2, 20));
            case "goutokuzi_mike" -> chain(ParticleTypes.WAX_ON, DuelSound.PIN, DuelSound.PULSE,
                    fire(REVERSE, 12, 2, 6, 5, 15, .21, 5), fire(TRACE, 9, 3, 6, 3, 11, .31, 14));
            case "yamashiro_takane" -> chain(ParticleTypes.PALE_OAK_LEAVES, DuelSound.FOCUS, DuelSound.PIN,
                    fire(MINE, 13, 3, 7, 4, 11, .23, 5), fire(CHORD, 10, 3, 6, 3, 9, .34, 16));
            case "komakusa_sannyo" -> chain(ParticleTypes.SMOKE, DuelSound.SHIMMER, DuelSound.DASH,
                    fire(WAVE, 13, 4, 6, 6, 12, .21, 5), fire(REVERSE, 11, 2, 7, 7, 12, .29, 16));
            case "tamatsukuri_misumaru" -> chain(ParticleTypes.GLOW, DuelSound.FOCUS, DuelSound.SHIMMER,
                    fire(ORBIT, 14, 5, 6, 4, 11, .25, 5), fire(RING, 11, 2, 8, 15, 10, .28, 18));
            case "kudamaki_tsukasa" -> chain(ParticleTypes.SOUL_FIRE_FLAME, DuelSound.GLINT, DuelSound.FOCUS,
                    fire(MINE, 11, 3, 6, 4, 12, .22, 5), fire(ECHO, 10, 3, 6, 5, 11, .3, 15));
            case "iizunamaru_megumu" -> chain(ParticleTypes.FIREWORK, DuelSound.GLINT, DuelSound.SURGE,
                    fire(RAIN, 12, 4, 6, 4, 11, .37, 5), fire(STREAM, 11, 4, 4, 3, 6, .46, 16));
            case "tenkyu_chimata" -> chain(ParticleTypes.ENCHANTED_HIT, DuelSound.SHIMMER, DuelSound.SURGE,
                    fire(PETALS, 14, 3, 6, 4, 12, .24, 5), fire(ORBIT, 10, 3, 6, 3, 12, .3, 4),
                    fire(SCISSORS, 10, 3, 6, 3, 10, .34, 18));
            case "himemushi_momoyo" -> chain(ParticleTypes.DUST_PLUME, DuelSound.SURGE, DuelSound.FOCUS,
                    hit(DIVE, 16, 11, .87, 2.8, 6), hit(STOMP, 14, 3.9, 1, 4, 6),
                    fire(COLUMN, 11, 3, 7, 5, 12, .31, 22));
            default -> throw new IllegalArgumentException("Missing non-spell sequence for " + id);
        };
    }
}
