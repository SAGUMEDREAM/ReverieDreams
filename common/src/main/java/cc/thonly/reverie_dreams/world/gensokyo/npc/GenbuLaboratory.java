package cc.thonly.reverie_dreams.world.gensokyo.npc;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;

import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuPlant.CLOAK;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuPlant.RANGE;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuPlant.RESEARCH;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuPlant.SCAN;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuPlant.installed;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuPlant.matches;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuPlant.powered;

/** A non-damaging ballistic demonstration. No projectiles, griefing or hits outside the lane. */
final class GenbuLaboratory {
    private GenbuLaboratory() {}

    private static boolean switched(ServerLevel level, BlockPos at) {
        return matches(level, at, Blocks.LEVER) && level.getBlockState(at).getValue(LeverBlock.POWERED)
                && matches(level, at.below(), Blocks.WAXED_CHISELED_COPPER);
    }

    static void tick(ServerLevel level) {
        if (!level.isPositionEntityTicking(RESEARCH) || !installed(level) || !powered(level)) return;
        var event = GenbuStation.occasion(level);
        boolean shooting = switched(level, RANGE) && matches(level, RANGE.east(12).north(), Blocks.TARGET)
                && matches(level, RANGE.east(12).south(), Blocks.TARGET);
        boolean scanning = switched(level, CLOAK) && matches(level, SCAN, Blocks.WAXED_CHISELED_COPPER)
                && matches(level, SCAN.above(4), Blocks.SEA_LANTERN);
        boolean night = event == GenbuIndustry.Occasion.MIDNIGHT;
        if (shooting || event == GenbuIndustry.Occasion.SALUTE && matches(level, RANGE, Blocks.LEVER)) volley(level);
        if (scanning || night) {
            double y = SCAN.getY()+1.1+Math.floorMod(level.getGameTime(), 40)/16.0;
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, SCAN.getX()+.5, y, SCAN.getZ()+.5, 12, .7, .03, .6, 0);
        }
        if (!shooting && !scanning) return;
        for (var p : level.players()) {
            if (p.isSpectator() || !p.isAlive() || p.getY() < 693 || p.getY() >= 697) continue;
            if (shooting && RANGE.closerToCenterThan(p.position(), 3.4)) record(p, GenbuIndustry.RANGE, "range");
            if (scanning) {
                if (CLOAK.closerToCenterThan(p.position(), 2.8) && level.getServer().getTickCount() % 60 == 0)
                    p.sendSystemMessage(GenbuStation.text("cloak"), true);
                if (SCAN.above().closerToCenterThan(p.position(), 1.55)) {
                    p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 60, 0, true, false));
                    record(p, GenbuIndustry.SCAN, "scanned");
                }
            }
        }
    }

    static void record(ServerPlayer p, int trial, String message) {
        var data = GenbuIndustry.get(p.level());
        var member = data.member(p.getUUID());
        if ((member.trials() & trial) != 0) return;
        data.save(p.getUUID(), member.tested(trial));
        p.sendSystemMessage(GenbuStation.text(message));
    }

    private static void volley(ServerLevel level) {
        int phase = Math.floorMod(level.getGameTime(), 40) / 5;
        if (phase == 0) level.playSound(null, RANGE, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, .24F, 1.6F);
        for (int lane : new int[]{-1,1}) {
            for (int i = 0; i < 5; i++) {
                double t = (phase*5+i) / 39.0;
                level.sendParticles(ParticleTypes.SPLASH, RANGE.getX()+.7+11.25*t,
                        RANGE.getY()+.5+4*t*(1-t), RANGE.getZ()+.5+lane*t, 2, .015, .015, .015, .005);
            }
            if (phase == 7) level.sendParticles(ParticleTypes.CRIT, RANGE.getX()+11.94, RANGE.getY()+.5,
                    RANGE.getZ()+.5+lane, 6, .08, .14, .14, .02);
        }
    }
}
