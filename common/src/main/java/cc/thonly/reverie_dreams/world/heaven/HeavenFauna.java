package cc.thonly.reverie_dreams.world.heaven;

import cc.thonly.reverie_dreams.registry.content.entity.RDEntityTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

/** Living cloud fauna. Ground animals use navigation, fliers steer locally within loaded terrain. */
public final class HeavenFauna extends Animal implements GeoEntity {
    private static final EntityDataAccessor<Integer> MOTION =
            SynchedEntityData.defineId(HeavenFauna.class, EntityDataSerializers.INT);
    public enum Clip {
        IDLE("animation.idle"), MOVE("animation.move"), ACTION("animation.action");

        public final String name;
        private final RawAnimation animation;

        Clip(String name) {
            this.name = name;
            this.animation = RawAnimation.begin().thenLoop(name);
        }
    }

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    public final HeavenSpecies species;
    private final HeavenCombat combat;
    private Vec3 destination;
    private int rethink;
    private int startled;
    private int feeding;

    public HeavenFauna(EntityType<? extends HeavenFauna> type, Level level, HeavenSpecies species) {
        super(type, level);
        this.species = species;
        this.combat = level instanceof ServerLevel && species.damage > 0 ? new HeavenCombat(this) : null;
        setNoGravity(species.hovering);
        // BreedGoal resolves its ServerLevel immediately, including during construction.
        if (level instanceof ServerLevel && !species.hovering) {
            goalSelector.addGoal(0, new FloatGoal(this));
            if (species == HeavenSpecies.HARE) {
                goalSelector.addGoal(1, new BreedGoal(this, 1.0));
                goalSelector.addGoal(2, new TemptGoal(this, 1.2, this::isFood, false));
            }
            goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, .85, 50));
        }
    }

    public static AttributeSupplier.Builder attributes(HeavenSpecies species) {
        return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, species.health)
                .add(Attributes.MOVEMENT_SPEED, .25).add(Attributes.ATTACK_DAMAGE, species.damage)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MOTION, 0);
    }

    @Override public boolean isFood(ItemStack stack) {
        return species == HeavenSpecies.HARE && stack.is(RDItems.CELESTIAL_PEACH.asItem());
    }

    @Override public boolean canMate(Animal other) {
        return other instanceof HeavenFauna mate && mate.species == HeavenSpecies.HARE
                && species == mate.species && super.canMate(other);
    }

    @Override public HeavenFauna getBreedOffspring(ServerLevel level, AgeableMob partner) {
        if (species != HeavenSpecies.HARE) return null;
        var child = new HeavenFauna(RDEntityTypes.HEAVEN_FAUNA.get(species).value(), level, species);
        child.setPersistenceRequired();
        return child;
    }

    @Override public boolean removeWhenFarAway(double distance) { return !isInLove() && !isBaby(); }
    @Override public boolean canBreatheUnderwater() { return species == HeavenSpecies.KOI; }

    @Override public void travel(Vec3 input) {
        if (!species.hovering) {
            super.travel(input);
            return;
        }
        move(MoverType.SELF, getDeltaMovement());
        setDeltaMovement(getDeltaMovement().scale(.82));
    }

    @Override protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (species.hostile() && level.getDifficulty() == Difficulty.PEACEFUL) {
            discard();
            return;
        }
        if (combat != null && combat.tick(level)) return;
        if (!species.hovering) {
            forage(level);
        } else if (species == HeavenSpecies.KOI && !isInWater()) {
            if (onGround() && tickCount % 15 == 0) {
                setDeltaMovement(random.nextDouble() * .3 - .15, .25, random.nextDouble() * .3 - .15);
                hurtServer(level, damageSources().dryOut(), 1);
            } else setDeltaMovement(getDeltaMovement().add(0, -.06, 0));
            motion(2);
        } else {
            roam(level);
        }
    }

    private void forage(ServerLevel level) {
        if (feeding > 0) {
            feeding--;
            motion(2);
            return;
        }
        if ((tickCount + getId()) % 15 == 0 && !isInLove() && level.getGameRules().get(GameRules.MOB_GRIEFING)) {
            var fruits = level.getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(6, 2, 6),
                    item -> item.getAge() > 60 && item.getItem().is(RDItems.CELESTIAL_PEACH.asItem()));
            if (!fruits.isEmpty()) {
                var fruit = fruits.getFirst();
                if (distanceToSqr(fruit) > 1.7) getNavigation().moveTo(fruit, 1.1);
                else {
                    getNavigation().stop();
                    var remaining = fruit.getItem().copy();
                    remaining.shrink(1);
                    if (remaining.isEmpty()) fruit.discard();
                    else fruit.setItem(remaining);
                    feeding = 35;
                    heal(3);
                    level.sendParticles(ParticleTypes.HEART, getX(), getEyeY(), getZ(), 2, .15, .1, .15, 0);
                }
            } else if (species == HeavenSpecies.HARE && onGround() && random.nextInt(4) == 0) {
                jumpFromGround();
            }
        }
        motion(getDeltaMovement().horizontalDistanceSqr() > .001 ? 1 : 0);
    }

    private void roam(ServerLevel level) {
        int phase = tickCount + getId();
        if (species == HeavenSpecies.BOULDER) {
            setDeltaMovement(Vec3.ZERO);
            motion(0);
            return;
        }
        if (species == HeavenSpecies.SPARROW && phase % 10 == 0 && startled == 0) {
            var visitor = level.getNearestPlayer(this, 3);
            if (visitor != null && !visitor.isShiftKeyDown()) {
                for (var bird : flock(level)) {
                    bird.startled = 42;
                    bird.destination = bird.position().add(bird.position().subtract(visitor.position())
                            .horizontal().normalize().scale(6)).add(0, 4, 0);
                    bird.rethink = 42;
                }
            }
        }
        if (startled > 0) startled--;
        if (destination == null || --rethink <= 0 || horizontalCollision) chooseRoute(level, phase);
        boolean resting = position().distanceToSqr(destination) < .1;
        if (species == HeavenSpecies.KOI && phase % 147 == 0 && level.isEmptyBlock(blockPosition().above())) {
            setDeltaMovement(getDeltaMovement().add(0, .46, 0));
            motion(2);
            return;
        }
        if (species == HeavenSpecies.BUTTERFLY && phase % 10 == 0 && dusk(level)) {
            level.sendParticles(ParticleTypes.FIREFLY, getX(), getY() + .1, getZ(), 2, .1, .1, .1, 0);
        }
        if (species == HeavenSpecies.ENVOY && phase % 40 == 0) {
            boolean tremor = !level.getEntitiesOfClass(HeavenFauna.class, getBoundingBox().inflate(18),
                    m -> m.species == HeavenSpecies.BOULDER && m.motion() != 0).isEmpty();
            if (tremor || HeavenCombat.storm(level, blockPosition())) {
                level.sendParticles(tremor ? ParticleTypes.CRIT : ParticleTypes.ELECTRIC_SPARK,
                        getX(), getEyeY() + .45, getZ(), 8, .25, .1, .25, .04);
                motion(2);
                return;
            }
        }
        steer(destination, startled > 0 ? .36 : switch (species) {
            case BUTTERFLY -> .064;
            case KOI -> .105;
            case SKYFISH -> .22;
            default -> .155;
        });
        motion(resting ? (phase % 90 < 32 ? 2 : 0) : 1);
    }

    private static boolean dusk(ServerLevel level) {
        long hour = Math.floorMod(level.getOverworldClockTime(), 24000);
        return hour >= 11500 && hour < 23000;
    }

    private List<HeavenFauna> flock(ServerLevel level) {
        return level.getEntitiesOfClass(HeavenFauna.class, getBoundingBox().inflate(9), m -> m.species == species);
    }

    private void chooseRoute(ServerLevel level, int phase) {
        rethink = 48 + random.nextInt(54);
        destination = position();
        if (species == HeavenSpecies.KOI || species == HeavenSpecies.CRANE || species == HeavenSpecies.SPARROW) {
            var lead = flock(level).stream().min(Comparator.comparingInt(HeavenFauna::getId)).orElse(this);
            if (lead != this && distanceToSqr(lead) > 6 && lead.destination != null) {
                var follow = lead.destination.add((getId() % 3 - 1) * 1.35, 0, 1.5);
                if (valid(level, BlockPos.containing(follow))) {
                    destination = follow;
                    return;
                }
            }
        }
        for (int i = 0; i < 7; i++) {
            int x = getBlockX() + random.nextInt(15) - 7, z = getBlockZ() + random.nextInt(15) - 7;
            if (!level.hasChunkAt(new BlockPos(x, getBlockY(), z))) continue;
            int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
            int y = switch (species) {
                case KOI -> top - 1 - random.nextInt(2);
                case SKYFISH -> HeavenTerrain.SEA + (phase % 200 < 100 ? 8 : -5);
                case CRANE -> top + (random.nextBoolean() ? 4 : 0);
                case SPARROW -> top;
                case BUTTERFLY -> top + 1;
                case RAIJU -> top;
                default -> Math.max(top, HeavenTerrain.SEA) + 3;
            };
            if (y < 80 || Math.abs(y - getY()) > 18) continue;
            var pos = new BlockPos(x, y, z);
            if (species == HeavenSpecies.SPARROW && i < 5 && !level.getBlockState(pos.below()).is(BlockTags.LEAVES)) continue;
            if (species == HeavenSpecies.BUTTERFLY && i < 5 && !level.getBlockState(pos.below()).is(BlockTags.FLOWERS)) continue;
            if (species == HeavenSpecies.CRANE && y == top && level.getFluidState(pos.below()).is(FluidTags.WATER)
                    && level.getBlockState(pos.below(2)).isSolid()) pos = pos.below();
            if (valid(level, pos)) {
                destination = Vec3.atBottomCenterOf(pos);
                return;
            }
        }
    }

    private boolean valid(ServerLevel level, BlockPos pos) {
        if (!level.hasChunkAt(pos)) return false;
        if (species == HeavenSpecies.KOI) return level.getFluidState(pos).is(FluidTags.WATER);
        if (species.hostile() && !HeavenEcology.danger(level, pos)) return false;
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    void steer(Vec3 goal, double speed) {
        Vec3 offset = goal.subtract(position());
        Vec3 movement = offset.lengthSqr() < .01 ? Vec3.ZERO : offset.normalize().scale(Math.min(offset.length(), speed));
        setDeltaMovement(getDeltaMovement().lerp(movement, .45));
        if (movement.horizontalDistanceSqr() > .0001) {
            float angle = (float) Math.toDegrees(Math.atan2(-movement.x, movement.z));
            setYRot(angle);
            setYHeadRot(angle);
            setYBodyRot(angle);
        }
    }

    int motion() { return entityData.get(MOTION); }
    void motion(int motion) { entityData.set(MOTION, motion); }

    public int pattern() {
        return Math.floorMod(getUUID().hashCode(), species.patternCount());
    }

    public Clip clip() {
        return switch (motion()) {
            case 1 -> Clip.MOVE;
            case 2 -> Clip.ACTION;
            default -> Clip.IDLE;
        };
    }

    @Override public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("heaven", 3, state -> state.setAndContinue(clip().animation)));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
