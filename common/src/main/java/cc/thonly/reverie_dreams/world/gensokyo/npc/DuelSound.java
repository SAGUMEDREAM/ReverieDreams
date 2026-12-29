package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.ReverieDreams;
import cc.thonly.reverie_dreams.data.danmaku.stg.motion.MotionSegment;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

import java.util.List;

/** Server sends only a cue identifier. The local sound manager supplies the recording. */
public enum DuelSound {
    NEEDLE("tan00", .29f, "entity.arrow.shoot"),
    FAN("tan01", .35f, "entity.snowball.throw"),
    ORB("tan02", .26f, "entity.wind_charge.throw"),
    BURST("tan03", .20f, "entity.firework_rocket.blast"),
    BEAM("lazer02", .25f, "entity.blaze.shoot"),
    SLASH("slash", .32f, "entity.player.attack.sweep"),
    DASH("boon00", .28f, "entity.breeze.jump"),
    CRACK("etbreak", .34f, "entity.player.attack.crit"),
    PULSE("msl", .28f, "entity.player.attack.strong"),
    IMPACT("msl3", .31f, "entity.generic.explode"),
    PIN("pin00", .24f, "block.amethyst_block.hit"),
    FOCUS("ch02", .23f, "block.beacon.power_select"),
    GLINT("kira01", .21f, "block.amethyst_block.chime"),
    SHIMMER("kira00", .19f, "block.amethyst_cluster.hit"),
    SURGE("lazer00", .22f, "entity.guardian.attack"),
    PLAYER_SHOT("plst00", .15f, "reverie_dreams:fire"),
    HIT("damage00", .46f, "block.amethyst_block.hit"),
    LOW("damage01", .50f, "block.amethyst_block.chime"),
    BLOCK("nodamage", .28f, "item.shield.block"),
    ARRIVE("ch03", .35f, "block.beacon.activate"),
    EXPIRE("timeout2", .36f, "block.beacon.deactivate");

    public final String filename;
    public final Identifier fallback;
    public final SoundEvent event;
    final float volume;

    DuelSound(String name, float volume, String fallback) {
        this.filename = "se_" + name + ".wav";
        this.volume = volume;
        this.fallback = Identifier.parse(fallback);
        this.event = SoundEvent.createVariableRangeEvent(ReverieDreams.id("duel/local/" + name));
    }

    void play(ArenaOpponent boss) {
        boss.playSound(event, volume, 1f);
    }

    /** Only replace weapon fire during a boss fight. A lock in the open world is independent. */
    public static boolean playPlayerShot(Player player, SoundSource source) {
        if (!(player instanceof ServerPlayer shooter) || ResidentPrototype.duelScore(shooter) == null) return false;
        shooter.level().playSound(null, shooter.getX(), shooter.getY(), shooter.getZ(),
                PLAYER_SHOT.event, source, PLAYER_SHOT.volume, 1f);
        return true;
    }

    static DuelSound projectile(String type) {
        return switch (type) {
            case "short_laser", "laser" -> BEAM;
            case "needle", "rice", "arrow", "arrowhead", "icicle", "bullet", "pellet",
                    "throwing_knife", "kunai", "bacillus" -> NEEDLE;
            case "bubble", "highlight_orb", "fireball_glowy", "yin_yang", "lunatic_moon" -> ORB;
            default -> FAN;
        };
    }

    static DuelSound volley(String type, List<MotionSegment> motion, int count, int gap) {
        var base = projectile(type);
        if (base == BEAM) return BEAM;
        // Short gaps bury successive attacks under the tail of tan02/tan03.
        if (gap <= 6) return base == ORB ? FAN : NEEDLE;
        if (count >= 10 && gap >= 20) return BURST;
        for (var part : motion) {
            if (part.is(MotionSegment.FREEZE)) return base == NEEDLE || gap < 10 ? base : ORB;
            if (part.is(MotionSegment.TURN) || part.is(MotionSegment.ACCELERATE))
                return base == ORB ? FAN : NEEDLE;
        }
        return base;
    }

    static DuelSound normal(String type, BossRoster.Style style, int count) {
        var base = projectile(type);
        if (base == BEAM) return base;
        return switch (style) {
            case SNIPE, RUSH -> NEEDLE;
            case BLOOM, WHEEL -> count >= 12 ? BURST : base;
            case RIPOSTE -> count >= 5 ? NEEDLE : base;
            case PINCER, STEP, BEAT -> base;
        };
    }

    static DuelSound signature(BossSignature.Technique move, String type) {
        return switch (move) {
            case STOP, FREEZE, CUT, PREDICT, COMET, ECLIPSE -> NEEDLE;
            case PALM, MINE, PILLAR, SUN, PHOENIX -> ORB;
            case BLOOM, REVERSE, SEAL -> BURST;
            case CROSS, WIND, ORBIT, DOLL, QUAD, FIREFLY, RAIN -> FAN;
            default -> projectile(type);
        };
    }
}
