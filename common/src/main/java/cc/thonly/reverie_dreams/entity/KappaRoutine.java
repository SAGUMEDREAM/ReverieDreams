package cc.thonly.reverie_dreams.entity;

import cc.thonly.reverie_dreams.world.gensokyo.npc.SettlementLife;
import cc.thonly.reverie_dreams.world.gensokyo.npc.GenbuWorks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

/** Path requests are staggered. Searches never cross the loaded part of the shoreline. */
final class KappaRoutine {
    private final Kappa self;
    private int revealUntil, nextWork, nextMove, dryTicks;
    private boolean cloaked;

    KappaRoutine(Kappa self) { this.self = self; }

    private List<Kappa> neighbours(double range) {
        return self.level().getEntitiesOfClass(Kappa.class, self.getBoundingBox().inflate(range),
                other -> other != self && other.isAlive() && other.getTarget() == null && !other.resting());
    }

    private static boolean offering(ServerPlayer player) {
        return Kappa.gift(player.getMainHandItem()) > 0 || Kappa.gift(player.getOffhandItem()) > 0;
    }

    boolean shy(ServerPlayer player) {
        return self.job() != KappaProfession.GUARD && self.job() != KappaProfession.MERCHANT
                && !offering(player) && neighbours(9).isEmpty() && SettlementLife.standing(player, self) == 0;
    }

    void reveal() {
        revealUntil = self.tickCount + 100;
        if (cloaked) {
            cloaked = false;
            self.setInvisible(self.hasEffect(MobEffects.INVISIBILITY));
        }
    }

    void tick(ServerLevel level) {
        dryTicks = self.isInWaterOrRain() ? 0 : dryTicks + 1;
        if (cloaked) {
            if (self.isInWaterOrRain() || self.isOnFire()) reveal();
            else if (!self.isInvisible()) self.setInvisible(true);
        }
        if ((self.tickCount + self.getId()) % 20 != 0 && self.tickCount != 1) return;
        var period = self.job().period(level.getOverworldClockTime());
        var home = self.post();
        var nav = self.getNavigation();
        if (home != null && !home.closerToCenterThan(self.position(), self.caveWorker() ? 4 : 19)) {
            self.rest(false);
            reveal();
            if (level.hasChunkAt(home)) walk(home, 1.1);
            return;
        }
        if (period == KappaProfession.Period.REST) {
            reveal();
            if (home != null && !home.closerToCenterThan(self.position(), 3.4) && level.hasChunkAt(home)) {
                walk(home, 1);
                if (!nav.isDone()) return;
            }
            self.rest(true);
            nav.stop();
            self.heal(.25F);
            return;
        }
        self.rest(false);
        var player = level.players().stream().filter(p -> p.isAlive() && !p.isSpectator()
                && self.distanceToSqr(p) < 100 && self.hasLineOfSight(p))
                .min(Comparator.comparingDouble(p -> self.distanceToSqr(p) - (offering(p) ? 110 : 0))).orElse(null);
        if (player != null && offering(player)) {
            reveal();
            self.getLookControl().setLookAt(player, 25, 25);
            if (self.distanceToSqr(player) > 4) nav.moveTo(player, 1.04);
            else nav.stop();
            return;
        }
        if (self.job() == KappaProfession.OPTICAL && !self.isInWaterOrRain() && !self.isOnFire()
                && self.tickCount > revealUntil && self.tickCount % 260 < 100 && player != null) {
            self.setInvisible(true);
            cloaked = true;
            level.sendParticles(ParticleTypes.END_ROD, self.getX(), self.getY()+1, self.getZ(), 2, .3,.55,.3,0);
        } else if (cloaked) reveal();
        if (player != null && self.distanceToSqr(player) < 30 && shy(player)) {
            escape(level, player);
            return;
        }
        if (period == KappaProfession.Period.DAWN || dryTicks > 900) {
            if (self.isInWater()) { if (self.tickCount >= nextMove) water(level, false); }
            else if (!water(level, false)) dryTicks = 0;
            return;
        }
        if (period == KappaProfession.Period.LUNCH || period == KappaProfession.Period.SOCIAL) {
            var company = neighbours(10);
            if (!company.isEmpty()) {
                var friend = company.getFirst();
                self.getLookControl().setLookAt(friend, 25, 25);
                if (self.distanceToSqr(friend) > 6) nav.moveTo(friend, .86);
                else {
                    nav.stop();
                    if (self.tickCount >= nextWork) {
                        nextWork = self.tickCount + 120;
                        particles(level, ParticleTypes.NOTE);
                        if (self.job() == KappaProfession.COOK) friend.heal(2);
                    }
                }
                return;
            }
        }
        if (period == KappaProfession.Period.WORK) {
            if (GenbuWorks.transport(level, self)) return;
            if (home != null && self.job() != KappaProfession.GUARD && self.job() != KappaProfession.SALVAGER
                    && !home.closerToCenterThan(self.position(), 4) && level.hasChunkAt(home)) {
                walk(home, 1);
                return;
            }
            if (self.tickCount >= nextWork) {
                nextWork = self.tickCount + 120 + self.getRandom().nextInt(60);
                switch (self.job()) {
                    case SALVAGER -> {
                        if (self.isInWater()) particles(level, ParticleTypes.BUBBLE);
                        if (water(level, true)) return;
                    }
                    case ENGINEER -> {
                        particles(level, ParticleTypes.ELECTRIC_SPARK);
                        for (var friend : neighbours(4)) if (friend.getHealth() < friend.getMaxHealth()) {
                            friend.heal(1);
                            break;
                        }
                    }
                    case COOK -> {
                        particles(level, ParticleTypes.CAMPFIRE_COSY_SMOKE);
                        for (var friend : neighbours(5)) friend.heal(1);
                    }
                    case MERCHANT -> {
                        if (player != null) {
                            self.getLookControl().setLookAt(player, 30, 25);
                            particles(level, ParticleTypes.HAPPY_VILLAGER);
                        }
                    }
                    case OPTICAL -> {
                        if (player != null) self.getLookControl().setLookAt(player, 40, 30);
                        else particles(level, ParticleTypes.END_ROD);
                    }
                    case GUARD -> {
                        if (!self.isInWater() && water(level, false)) return;
                        if (home != null && level.hasChunkAt(home)) { walk(home, 1.05); return; }
                    }
                }
            }
        }
        if (nav.isDone() && self.tickCount >= nextMove) {
            nextMove = self.tickCount + 70 + self.getRandom().nextInt(60);
            int radius = self.caveWorker() ? 2 : self.job() == KappaProfession.GUARD ? 10 : 4;
            var pos = DefaultRandomPos.getPos(self, radius, 3);
            if (pos != null) nav.moveTo(pos.x, pos.y, pos.z, .85);
        }
    }

    void escape(ServerLevel level, LivingEntity threat) {
        if (!self.isInWater() && water(level, true)) return;
        var pos = DefaultRandomPos.getPosAway(self, 10, 5, threat.position());
        if (pos != null) self.getNavigation().moveTo(pos.x, pos.y, pos.z, 1.3);
    }

    private void walk(BlockPos p, double speed) {
        self.getNavigation().moveTo(p.getX()+.5, p.getY(), p.getZ()+.5, speed);
    }

    private boolean water(ServerLevel level, boolean dive) {
        // Behind the falls, both the curtain and the nursery tank are sealed behind glass.
        if (self.caveWorker()) return false;
        var rng = self.getRandom();
        BlockPos start = self.blockPosition();
        for (int n = 0; n < 30; n++) {
            var p = start.offset(rng.nextInt(23)-11, rng.nextInt(7)-4, rng.nextInt(23)-11);
            if (!level.hasChunkAt(p) || !level.getFluidState(p).is(FluidTags.WATER)
                    || !level.getBlockState(p).getCollisionShape(level, p).isEmpty()) continue;
            if (dive) {
                for (int depth=0; depth<4 && level.getFluidState(p.below()).is(FluidTags.WATER); depth++) p = p.below();
            } else {
                for (int height=0; height<5 && level.getFluidState(p.above()).is(FluidTags.WATER); height++) p = p.above();
            }
            if (self.getNavigation().moveTo(p.getX()+.5, p.getY(), p.getZ()+.5, 1.18)) {
                nextMove = self.tickCount + 90;
                return true;
            }
        }
        return false;
    }

    private void particles(ServerLevel level, SimpleParticleType kind) {
        Vec3 p = self.getEyePosition().add(self.getLookAngle().scale(.48));
        level.sendParticles(kind, p.x, p.y-.35, p.z, 3, .14,.15,.14,.015);
    }
}
