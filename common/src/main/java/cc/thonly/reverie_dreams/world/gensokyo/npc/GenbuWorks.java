package cc.thonly.reverie_dreams.world.gensokyo.npc;

import cc.thonly.reverie_dreams.block.crop.CucumberCrop;
import cc.thonly.reverie_dreams.entity.Kappa;
import cc.thonly.reverie_dreams.entity.KappaProfession;
import cc.thonly.reverie_dreams.world.dimension.RDBuiltinLevels;
import cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuWorkplaces;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;

import java.util.List;

import static cc.thonly.reverie_dreams.entity.KappaProfession.COOK;
import static cc.thonly.reverie_dreams.entity.KappaProfession.ENGINEER;
import static cc.thonly.reverie_dreams.entity.KappaProfession.GUARD;
import static cc.thonly.reverie_dreams.entity.KappaProfession.MERCHANT;
import static cc.thonly.reverie_dreams.entity.KappaProfession.OPTICAL;
import static cc.thonly.reverie_dreams.entity.KappaProfession.SALVAGER;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuPlant.AERIAL;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuPlant.ARM;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuPlant.AXLE;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuPlant.BELT;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuPlant.FIELD;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuPlant.GUILD;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuPlant.HOOK;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuPlant.PICKUP;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuPlant.PRESS;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuPlant.STORE;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuPlant.installed;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuPlant.matches;
import static cc.thonly.reverie_dreams.world.gensokyo.gen.GenbuPlant.powered;
import static cc.thonly.reverie_dreams.world.gensokyo.npc.GenbuIndustry.Occasion;

/** Shift work is bounded by the existing roster. No area scans or chunk tickets. */
public final class GenbuWorks {
    private Occasion last = Occasion.QUIET;
    private int serviceClock;

    void shift(ServerLevel level, List<Kappa> roster) {
        if (!level.isPositionEntityTicking(AXLE) || !installed(level)) return;
        var event = GenbuStation.occasion(level);
        var data = GenbuIndustry.get(level);
        var stock = data.stock();
        if (event != last) {
            if (event != Occasion.QUIET) {
                for (var player : level.players()) if (GenbuWorkplaces.CENTER.closerToCenterThan(player.position(), 90))
                    player.sendSystemMessage(GenbuStation.report(event), true);
            }
            last = event;
        }
        boolean wet = false, mechanic = false, optics = false, patrol = false, kitchen = false;
        boolean powered = powered(level) && matches(level, BELT, Blocks.WAXED_CHISELED_COPPER)
                && matches(level, HOOK, Blocks.WAXED_CHISELED_COPPER) && matches(level, ARM, Blocks.PISTON);
        if (powered && event == Occasion.LEAK) {
            level.sendParticles(ParticleTypes.CLOUD, AXLE.getX()+.5, AXLE.getY()+1, AXLE.getZ()+2, 30, .38, .26, .12, .05);
        }
        if (powered && event == Occasion.JAM) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, ARM.getX()+.5, ARM.getY()+1, ARM.getZ()+.5, 16, .4, .4, .4, .04);
        }

        for (var k : roster) {
            if (k.resting() || k.post() == null || k.getTarget() != null || !k.isAlive()) continue;
            if (event == Occasion.GLITCH && k.job() == OPTICAL) {
                k.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 42, 0, true, false));
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, k.getX(), k.getEyeY(), k.getZ(), 6, .3,.2,.3,.02);
            }
            if (k.job().period(level.getOverworldClockTime()) != KappaProfession.Period.WORK
                    || !k.post().closerToCenterThan(k.position(), 19)) {
                k.carry(false);
                continue;
            }
            switch (k.job()) {
                case SALVAGER -> wet |= k.isInWater();
                case OPTICAL -> optics |= matches(level, AERIAL, Blocks.WAXED_CHISELED_COPPER);
                case GUARD -> patrol = true;
                case ENGINEER -> mechanic |= k.post().closerToCenterThan(PRESS.getCenter(), 19);
                case COOK -> kitchen |= k.post().closerToCenterThan(FIELD.getCenter(), 13);
                case MERCHANT -> {
                    if (event == Occasion.EXHIBITION && GUILD.closerToCenterThan(k.position(), 24)) {
                        k.getLookControl().setLookAt(GUILD.getX()+.5, GUILD.getY()+1, GUILD.getZ()+.5);
                        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, k.getX(), k.getEyeY(), k.getZ(), 3, .25,.25,.25,.01);
                    }
                }
            }
        }
        if (++serviceClock % 3 != 0) return;
        boolean meal = kitchen && stock.meals() < 12 && harvest(level);
        var next = stock.shift(wet, mechanic, optics, patrol, powered, meal, false, event);
        data.update(next);
        if (next.condition() > stock.condition()) {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, PRESS.getX()+.5, PRESS.getY()+1, PRESS.getZ()+.5, 10, .2, .2, .2, .01);
        }
    }

    // Tracked parcel is a visual reservation. Debit tested stock only when the worker reaches the warehouse.
    public static boolean transport(ServerLevel level, Kappa courier) {
        var post = courier.post();
        if (post == null || courier.job() != MERCHANT || level.dimension() != RDBuiltinLevels.GENSOKYO
                || !post.equals(PICKUP.offset(1, 0, 2))) return false;
        if (!installed(level) || !level.isPositionEntityTicking(STORE) || !level.isPositionEntityTicking(PICKUP)
                || !matches(level, BELT, Blocks.WAXED_CHISELED_COPPER) || !powered(level)) {
            courier.carry(false);
            return false;
        }
        var data = GenbuIndustry.get(level);
        var stock = data.stock();
        if (stock.checked() == 0 || stock.goods() >= GenbuIndustry.LIMIT) {
            courier.carry(false);
            return false;
        }
        var stop = courier.carrying() ? STORE : PICKUP;
        if (stop.closerToCenterThan(courier.position(), 1.6)) {
            courier.getNavigation().stop();
            if (courier.carrying()) {
                data.update(stock.shift(false,false,false,false,false,false,true,Occasion.QUIET));
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, courier.getX(), courier.getEyeY(), courier.getZ(), 6, .2, .3, .2, .01);
            }
            courier.carry(!courier.carrying());
        } else if (courier.getNavigation().isDone() || (courier.tickCount + courier.getId()) % 80 == 0) {
            courier.getNavigation().moveTo(stop.getX()+.5, stop.getY(), stop.getZ()+.5, 1.07);
        }
        return true;
    }

    private static boolean harvest(ServerLevel level) {
        if (!level.getGameRules().get(GameRules.MOB_GRIEFING)) return false;
        for (int j = 0; j < 36; j++) {
            BlockPos plot = FIELD.offset(j/18*6 + j%3, 0, j/3%6);
            if (!level.isPositionEntityTicking(plot)) continue;
            var state = level.getBlockState(plot);
            if (state.getBlock() instanceof CucumberCrop crop && crop.getAge(state) == crop.getMaxAge()
                    && level.setBlock(plot, crop.withAge(0), Block.UPDATE_CLIENTS)) {
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, plot.getX()+.5, plot.getY()+.5, plot.getZ()+.5, 4, .25, .1, .25, .02);
                return true;
            }
        }
        return false;
    }
}
