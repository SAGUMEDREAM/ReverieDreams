package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.registry.content.sound.RDSoundEvents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** Short arena cues. No casts, damage or shared weather changes. */
final class BossEffects {
    private BossEffects() {}

    static void ring(ServerPlayer player, Vec3 center, int color, double radius, double rotation) {
        var mote = new DustParticleOptions(color, .78f);
        for (int i = 0; i < 12; i++) {
            double angle = Math.PI * i / 6 + rotation;
            player.level().sendParticles(player, mote, false, false,
                    center.x + radius * Math.cos(angle), center.y + .16 * Math.sin(3 * angle),
                    center.z + radius * Math.sin(angle), 1, 0, 0, 0, 0);
        }
    }

    static void declare(ArenaOpponent boss) {
        boss.playSound(RDSoundEvents.SPELL_CARD.value(), .42f, 1f);
    }

    static void release(ServerPlayer player, ArenaOpponent boss, boolean cleared, boolean spell, boolean won) {
        if (cleared) {
            boss.playSound(RDSoundEvents.SPELL_CARD.value(), won ? .46f : .40f, 1f);
        } else {
            DuelSound.EXPIRE.play(boss);
        }
        player.level().sendParticles(cleared ? ParticleTypes.END_ROD : ParticleTypes.POOF,
                boss.getX(), boss.getEyeY(), boss.getZ(), spell ? 20 : 10, .45, .3, .45, .04);
    }

    static void victory(ServerPlayer player, ArenaOpponent boss, BossRoster.Entry entry) {
        player.level().sendParticles(ParticleTypes.FIREWORK, boss.getX(), boss.getEyeY(), boss.getZ(),
                26, .24, .33, .24, .12);
        player.level().sendParticles(new DustParticleOptions(entry.color(), 1.2f),
                boss.getX(), boss.getEyeY(), boss.getZ(), 24, .85, .6, .85, .06);
    }

    static void aura(ServerPlayer player, ArenaOpponent boss, BossRoster.Entry entry,
                     int age, boolean spell, int stage) {
        var dust = new DustParticleOptions(entry.color(), spell ? .76f : .56f);
        double turn = age * .056 + stage;
        int arms = spell ? 4 : 2;
        for (int i = 0; i < arms; i++) {
            double a = turn + i * Math.PI * 2 / arms;
            double x = Math.cos(a), z = Math.sin(a), height = .9;
            switch (entry.signature().technique()) {
                case BAT, QUAD, DOLL, FIREFLY, MIRAGE -> {
                    x = (i % 2 == 0 ? 1 : -1) * (1 + .35 * Math.cos(a));
                    height += .56 * Math.sin(a);
                    z *= .28;
                }
                case STOP, FREEZE, SEAL, PILLAR, TURRET -> {
                    x = Math.signum(x) * .72;
                    z = Math.signum(z) * .72;
                    height += .65 * Math.sin(turn);
                }
                case CUT, PALM, WIND, CROSS, COMET, PREDICT -> {
                    height += .8 * x;
                    z *= .42;
                }
                case SUN, BLOOM, PHOENIX, PURE, MINE, RAIN -> {
                    height = .3 + 1.38 * Math.abs(Math.sin(a));
                    x *= .65;
                    z *= .65;
                }
                case ECHO, CHORD, PULSE, BLIND, MIND, REVERSE -> {
                    double radius = .76 + .34 * Math.sin(turn * 2);
                    x *= radius;
                    z *= radius;
                }
                case ORBIT, ECLIPSE, GAP, QUEST, WORLDS -> height += .63 * Math.cos(2 * a);
            }
            player.level().sendParticles(dust, boss.getX() + x, boss.getY() + height,
                    boss.getZ() + z, 1, 0, .02, 0, 0);
        }
    }

    static void arrive(ServerPlayer player, ArenaPool.Lease lease, boolean preview) {
        var site = lease.scene().site();
        var role = BossRoster.entries().get(site.role());
        player.sendOverlayMessage(Component.literal(site.title() + "  ·  ").append(role.name())
                .append(preview ? "  预览" : "  准备战斗"));
        ring(player, Vec3.atBottomCenterOf(lease.target()).add(0, .25, 0), role.color(), 1.2, 0);
        player.level().playSound(null, lease.target(), DuelSound.ARRIVE.event,
                SoundSource.HOSTILE, DuelSound.ARRIVE.volume, 1f);
    }

    static void ambient(ServerPlayer player, ArenaPool.Lease lease, int tick) {
        if (tick % 6 != 0) return;
        if (lease.scene().site().water() && player.onGround()
                && !player.level().getFluidState(player.blockPosition().below()).isEmpty()) {
            player.level().sendParticles(player, ParticleTypes.SPLASH, false, false, player.getX(),
                    player.getY() + .04, player.getZ(), 3, .23, .01, .23, .008);
        }
        // Draw only the nearby section of the wall, at the player's current altitude.
        var bounds = lease.bounds();
        var dust = new DustParticleOptions(BossRoster.entries().get(lease.scene().site().role()).color(), .65f);
        var pos = player.position();
        for (int side = 0; side < 4; side++) {
            boolean alongZ = side < 2;
            double wall = switch (side) {
                case 0 -> bounds.minX + .15;
                case 1 -> bounds.maxX - .15;
                case 2 -> bounds.minZ + .15;
                default -> bounds.maxZ - .15;
            };
            if (Math.abs(wall - (alongZ ? pos.x : pos.z)) > 8) continue;
            for (int i = -4; i <= 4; i += 2) {
                Vec3 p = new Vec3(alongZ ? wall : pos.x + i, pos.y + .45, alongZ ? pos.z + i : wall);
                if (bounds.contains(p)) player.level().sendParticles(player, dust, false, false, p.x, p.y,
                        p.z, 1, .02, .15, .02, 0);
            }
        }
    }

    // Victory is recorded before the particle tail. Leaving or losing connection just skips the tail.
    record Farewell(ArenaPool.Lease lease, Vec3 point, int end) {
        boolean tick(ServerPlayer player, int now) {
            int left = end - now;
            if (left <= 0) return false;
            if (left % 5 == 0) {
                double u = left / 15.0;
                ring(player, point.add(0, u - .45, 0), left == 5 ? 0xFFE188 :
                        BossRoster.entries().get(lease.scene().site().role()).color(), u * 2.2, u);
            }
            return true;
        }
    }
}
