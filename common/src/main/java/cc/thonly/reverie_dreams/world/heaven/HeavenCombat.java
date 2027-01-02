package cc.thonly.reverie_dreams.world.heaven;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** One bounded volley per attacker. Lock aim during the wind-up so a sidestep always works. */
final class HeavenCombat {
    private static final double STRIKE_RADIUS_SQUARED = 2.8;
    private static final int POUNCE_TICKS = 18;
    private final HeavenFauna mob;
    private final List<Shot> shots = new ArrayList<>();
    private LivingEntity target;
    private Vec3 mark;
    private int cycle;
    private int charge;
    private int cooldown;
    private int dash;
    private Vec3 rush;

    HeavenCombat(HeavenFauna mob) { this.mob = mob; }

    static boolean storm(ServerLevel level, BlockPos pos) {
        return level.getServer().overworld().isThundering()
                || level.getBiome(pos).is(HeavenBiomes.key(HeavenTerrain.Region.THUNDERHEAD));
    }

    private boolean vulnerable(ServerLevel level, LivingEntity victim) {
        if (victim == null || victim.level() != level || !victim.isAlive() || victim.isSpectator()
                || victim instanceof Player player && player.isCreative() || level.getDifficulty() == Difficulty.PEACEFUL)
            return false;
        if (!mob.species.hostile()) return victim == mob.getLastHurtByMob()
                && mob.tickCount - mob.getLastHurtByMobTimestamp() < 120;
        return victim instanceof Player && HeavenEcology.danger(level, victim.blockPosition());
    }

    boolean tick(ServerLevel level) {
        if (mob.species.hostile() && !HeavenEcology.danger(level, mob.blockPosition())) {
            shots.clear();
            reset();
            if (!mob.isPersistenceRequired()) mob.discard();
            return true;
        }
        shots.removeIf(shot -> shot.advance(level));
        if (cooldown > 0) cooldown--;
        if (!vulnerable(level, target) || mob.distanceToSqr(target) > 28 * 28) {
            reset();
            if (!mob.species.hostile()) target = mob.getLastHurtByMob();
            else if ((mob.tickCount + mob.getId()) % 8 == 0) {
                int range = mob.species == HeavenSpecies.BOULDER ? 7 : 18;
                target = level.getNearestPlayer(mob.getX(), mob.getY(), mob.getZ(), range,
                        e -> e instanceof Player p && vulnerable(level, p) && mob.hasLineOfSight(p));
            }
            if (!vulnerable(level, target) || mob.distanceToSqr(target) > 28 * 28) return false;
        }
        if (dash > 0) {
            dash--;
            mob.motion(2);
            boolean pouncing = mob.species == HeavenSpecies.RAIJU;
            if (pouncing && dash > 0) {
                mob.steer(rush.add(0, Math.sin(Math.PI * dash / POUNCE_TICKS) * 3.4, 0), 1.1);
            } else mob.steer(rush, .75);
            // A close target can be under the raiju on its way up. Only hit on the way down.
            boolean contact = pouncing
                    ? dash < POUNCE_TICKS / 2 && mob.getDeltaMovement().y <= 0
                        && mob.getBoundingBox().intersects(target.getBoundingBox())
                    : mob.getBoundingBox().inflate(.6).intersects(target.getBoundingBox());
            if (contact && mob.hasLineOfSight(target)) {
                mob.doHurtTarget(level, target);
                dash = 0;
            }
            if (dash == 0 && pouncing) volley(16, Math.PI * 2, ParticleTypes.ELECTRIC_SPARK);
            return true;
        }
        if (!mob.hasLineOfSight(target)) {
            reset();
            return false;
        }
        if (charge > 0) {
            mob.motion(2);
            mob.setDeltaMovement(Vec3.ZERO);
            if (charge % 3 == 0) {
                var particle = lightning() ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.CRIT;
                level.sendParticles(particle, mob.getX(), mob.getEyeY(), mob.getZ(), 6, .35, .35, .35, .025);
                if (lightning()) warnStrike(level);
            }
            if (--charge == 0) fire(level);
            return true;
        }
        double range = switch (mob.species) {
            case STAG, SKYFISH, BOULDER -> 7;
            case RAIJU -> 15;
            default -> 13;
        };
        if (mob.distanceToSqr(target) > range * range) {
            mob.motion(1);
            if (mob.species.hovering) mob.steer(target.position().add(0, range > 10 ? 2 : 0, 0), .26);
            else if (mob.tickCount % 10 == 0) mob.getNavigation().moveTo(target, 1.4);
        } else if (cooldown == 0) {
            mob.getNavigation().stop();
            mark = target.position();
            charge = lightning() ? 30 : 16;
            mob.playSound(lightning() ? SoundEvents.BEACON_POWER_SELECT : SoundEvents.AMETHYST_BLOCK_CHIME, .55f, 1.4f);
        } else if (mob.species == HeavenSpecies.FAIRY && cooldown > 44) {
            Vec3 side = target.position().subtract(mob.position()).horizontal().normalize().yRot(1.57f);
            mob.steer(mob.position().add(side.scale(cycle % 2 == 0 ? 3 : -3)), .4);
        } else {
            mob.motion(0);
            if (mob.species.hovering) mob.setDeltaMovement(mob.getDeltaMovement().scale(.7));
        }
        return true;
    }

    private void reset() {
        target = null;
        charge = dash = 0;
    }

    private boolean lightning() {
        return mob.species == HeavenSpecies.THUNDER || mob.species == HeavenSpecies.RAIJU && cycle % 2 == 1;
    }

    private void warnStrike(ServerLevel level) {
        // Keep the strike fixed. The target also sees a cue even if the caster and ground are off screen.
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, mark.x, mark.y + .15, mark.z, 10, .65, .05, .65, .01);
        if (target instanceof ServerPlayer player && player.distanceToSqr(mark) < STRIKE_RADIUS_SQUARED) {
            Vec3 front = player.getEyePosition().add(player.getLookAngle().scale(1.6));
            level.sendParticles(player, ParticleTypes.ELECTRIC_SPARK, false, false,
                    front.x, front.y - .42, front.z, 4, .42, .08, .42, .01);
        }
    }

    private void fire(ServerLevel level) {
        cooldown = mob.species == HeavenSpecies.RAIJU ? 42 : 58;
        if (lightning()) {
            for (int i = 0; i < 17; i++)
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, mark.x, mark.y + i * .45, mark.z, 4, .1, .1, .1, .05);
            mob.playSound(SoundEvents.LIGHTNING_BOLT_IMPACT, .6f, 1);
            for (ServerPlayer player : level.players()) {
                if (player.distanceToSqr(mark) < STRIKE_RADIUS_SQUARED && vulnerable(level, player) && mob.hasLineOfSight(player))
                    player.hurtServer(level, mob.damageSources().mobAttack(mob), mob.species.damage);
            }
        } else switch (mob.species) {
            case RAIJU, STAG, BOULDER, SKYFISH -> {
                rush = mark;
                dash = mob.species == HeavenSpecies.RAIJU ? POUNCE_TICKS : 12;
            }
            case FAIRY -> volley(12, Math.PI * 2, ParticleTypes.CHERRY_LEAVES);
            case ENVOY -> volley(5, 1.1, ParticleTypes.ELECTRIC_SPARK);
            case SPIRIT -> {
                if (storm(level, mob.blockPosition())) volley(14, Math.PI * 2, ParticleTypes.ELECTRIC_SPARK);
                else if (level.getServer().overworld().isRaining()) volley(7, 1.5, ParticleTypes.SPLASH);
                else volley(3, .55, ParticleTypes.FLAME);
            }
            default -> throw new IllegalStateException("Unexpected attacker " + mob.species);
        }
        cycle++;
    }

    private void volley(int count, double arc, ParticleOptions particle) {
        Vec3 origin = mob.position().add(0, mob.getBbHeight() * .55, 0);
        Vec3 vector = mark.add(0, .85, 0).subtract(origin).normalize().scale(.38);
        boolean ring = arc >= Math.PI * 2;
        for (int i = 0; i < count; i++) {
            double fraction = ring ? (double) i / count : (double) i / (count - 1) - .5;
            shots.add(new Shot(origin, vector.yRot((float) (arc * fraction)), particle));
        }
    }

    private final class Shot {
        private Vec3 pos;
        private final Vec3 velocity;
        private final ParticleOptions particle;
        private int age;

        Shot(Vec3 origin, Vec3 velocity, ParticleOptions particle) {
            this.pos = origin;
            this.velocity = velocity;
            this.particle = particle;
        }

        boolean advance(ServerLevel level) {
            if (++age > 42) return true;
            pos = pos.add(velocity);
            var block = BlockPos.containing(pos);
            if (!level.hasChunkAt(block) || !level.getBlockState(block).getCollisionShape(level, block).isEmpty()) return true;
            level.sendParticles(particle, pos.x, pos.y, pos.z, 1, .02, .02, .02, 0);
            for (var player : level.players()) {
                if (player.getBoundingBox().inflate(.22).contains(pos) && vulnerable(level, player)) {
                    player.hurtServer(level, mob.damageSources().mobAttack(mob), mob.species.damage);
                    return true;
                }
            }
            return false;
        }
    }
}
