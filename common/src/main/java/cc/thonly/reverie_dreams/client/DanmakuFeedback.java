package cc.thonly.reverie_dreams.client;

import cc.thonly.reverie_dreams.networking.payload.DanmakuCombatPacket.Effect;
import cc.thonly.reverie_dreams.registry.content.sound.RDSoundEvents;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** One lock's transient feedback. No global timers or references to a previous world. */
final class DanmakuFeedback {
    private static final DustParticleOptions TEAL = new DustParticleOptions(0x74d6cd, .72f);
    private static final DustParticleOptions WHITE = new DustParticleOptions(0xfff9e8, .62f);
    private static final DustParticleOptions GOLD = new DustParticleOptions(0xfff0b1, .85f);
    private static final DustParticleOptions RED = new DustParticleOptions(0xe77879, .75f);
    private final DashEchoes echoes = new DashEchoes();
    private int targetTicks = 18;
    private int targetDuration = 18;
    private int targetColor = 0x74d6cd;
    private int bombTicks;

    private int lockTicks = 8;
    private int grazeTicks;
    private int dashTicks;
    private int preciseTicks;
    private int flightTicks;
    private int wingCooldown;
    private Vec3 lastPosition;

    DanmakuFeedback(LocalPlayer player) {
        sound(player, RDSoundEvents.COMBAT_LOCK.value(), .48f, 1f);
    }

    private static void sound(LocalPlayer player, SoundEvent sound, float volume, float pitch) {
        player.level().playLocalSound(player.getX(), player.getEyeY(), player.getZ(),
                sound, SoundSource.PLAYERS, volume, pitch, false);
    }

    void graze() {
        grazeTicks = 6;
    }

    void flight(LocalPlayer player) {
        if (wingCooldown == 0) sound(player, RDSoundEvents.COMBAT_FLIGHT.value(), .32f, 1f);
        wingCooldown = 14;
        flightTicks = 4;
    }

    void play(LocalPlayer player, Effect effect) {
        switch (effect) {
            case DASH -> {
                sound(player, RDSoundEvents.COMBAT_DASH.value(), .44f, 1f);
                lastPosition = player.position();
                dashTicks = 5;
            }
            case PRECISE -> {
                sound(player, RDSoundEvents.COMBAT_PRECISE.value(), .62f, 1f);
                preciseTicks = 10;
                burst(player);
            }
            case BOMB -> {
                bombTicks = 14;
                sound(player, RDSoundEvents.COMBAT_BOMB.value(), .43f, 1f);
            }
            case PHASE_ONE, PHASE_TWO, PHASE_THREE -> {
                targetColor = effect == Effect.PHASE_ONE ? 0xbd96d2 : effect == Effect.PHASE_TWO ? 0x74d6cd : 0xe77879;
                targetDuration = targetTicks = 25;
                float pitch = effect == Effect.PHASE_ONE ? .89f : effect == Effect.PHASE_TWO ? 1f : 1.19f;
                sound(player, RDSoundEvents.COMBAT_PHASE.value(), .68f, pitch);
            }
            case CAPTURE -> {
                sound(player, RDSoundEvents.COMBAT_CAPTURE.value(), .78f, 1f);
                burst(player);
            }
        }
    }

    void tick(LocalPlayer player, LivingEntity target) {
        if (lockTicks > 0) lockTicks--;
        if (targetTicks > 0) targetTicks--;
        if (bombTicks > 0) bombTicks--;
        if (grazeTicks > 0) grazeTicks--;
        if (preciseTicks > 0) preciseTicks--;
        boolean moving = false;
        if (wingCooldown > 0) wingCooldown--;
        if (dashTicks > 0) {
            Vec3 here = player.position();
            Vec3 delta = here.subtract(lastPosition);
            if (delta.horizontalDistanceSqr() > .0025 && delta.lengthSqr() < 9) {
                moving = true;
                Vec3 side = new Vec3(-delta.z, 0, delta.x).normalize().scale(.29);
                for (int sign = -1; sign <= 1; sign += 2) {
                    Vec3 edge = lastPosition.add(side.scale(sign));
                    dust(player, preciseTicks > 0 ? GOLD : TEAL, edge.add(0, .22, 0));
                    dust(player, WHITE, edge.add(delta.scale(.5)).add(0, .38, 0));
                }
            }
            lastPosition = here;
            dashTicks--;
        }
        if (flightTicks > 0 && --flightTicks % 2 == 0 && !player.onGround()) {
            Vec3 back = Vec3.directionFromRotation(0, player.getYRot()).scale(-.32);
            Vec3 side = new Vec3(-back.z, 0, back.x).scale(1.2);
            Vec3 center = player.position().add(back).add(0, .85, 0);
            dust(player, RED, center.add(side));
            dust(player, WHITE, center.subtract(side));
        }
        echoes.tick(player, moving);
    }

    void submit(LocalPlayer player, LivingEntity target, Vec3 camera, PoseStack poses, SubmitNodeCollector output, float partial) {
        echoes.submit(player, camera, poses, output, partial, preciseTicks > 0);
        if (targetTicks > 0 && !target.isInvisibleTo(player) && player.hasLineOfSight(target)) {
            float size = targetDuration == 25 ? 1.75f : Math.clamp(target.getBbWidth() * .8f, .7f, 1.4f);
            DanmakuSeal.submit(poses, output, target.getPosition(partial).subtract(camera),
                    1 - (targetTicks - partial) / targetDuration, size, targetColor);
        }
        if (bombTicks > 0) {
            DanmakuSeal.submit(poses, output, player.getPosition(partial).subtract(camera),
                    1 - (bombTicks - partial) / 14, 2.9f, 0xe77879);
        }
        if (preciseTicks > 0) {
            DanmakuSeal.submit(poses, output, player.getPosition(partial).subtract(camera),
                    1 - (preciseTicks - partial) / 10, .94f, 0xffe294);
        }
    }

    private static void dust(LocalPlayer player, DustParticleOptions color, Vec3 pos) {
        player.level().addParticle(color, pos.x, pos.y, pos.z, 0, 0, 0);
    }

    private static void burst(LocalPlayer player) {
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4;
            double x = Math.cos(angle), z = Math.sin(angle);
            dust(player, GOLD, player.position().add(x * .55, .25, z * .55));
            player.level().addParticle(ParticleTypes.ELECTRIC_SPARK, player.getX() + x * .4,
                    player.getY() + .32, player.getZ() + z * .4, x * .16, .06, z * .16);
        }
    }

    int lockRadius(float partial) {
        float t = Math.max(0, lockTicks - partial) / 8;
        return 9 + Math.round(12 * t * t);
    }

    void draw(GuiGraphicsExtractor g, int cx, int cy, float partial) {
        if (grazeTicks > 0) {
            int x = 94 + Math.round((6 - grazeTicks + partial) * 2);
            star(g, x, g.guiHeight() - 82, 0xffc7f5e4);
        }
        if (preciseTicks > 0 || dashTicks > 0) {
            boolean gold = preciseTicks > 0;
            int radius = gold ? 14 + (10 - preciseTicks) * 2 : 14 + dashTicks * 2;
            int color = gold ? 0xfffff0b1 : 0xff74d6cd;
            star(g, cx - radius, cy, color);
            star(g, cx + radius, cy, color);
            if (gold) {
                star(g, cx, cy - radius, color);
                star(g, cx, cy + radius + 6, color);
            }
        }
    }

    private static void star(GuiGraphicsExtractor g, int x, int y, int color) {
        g.fill(x - 2, y, x + 3, y + 1, color);
        g.fill(x, y - 3, x + 1, y + 4, color);
        g.fill(x, y, x + 1, y + 1, 0xfffff9e8);
    }
}
