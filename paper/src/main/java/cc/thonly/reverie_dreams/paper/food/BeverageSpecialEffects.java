package cc.thonly.reverie_dreams.paper.food;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.MoonPhase;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The Mod's native drink callbacks. sync_foods checks the complete handler bodies and conditions. */
final class BeverageSpecialEffects {
    private static final int T = 20;
    private static final Map<String, Handler> HANDLERS = new LinkedHashMap<>();

    private static final List<Holder<MobEffect>> COMMON_NEGATIVES = List.of(
            MobEffects.NAUSEA,
            MobEffects.WEAKNESS,
            MobEffects.SLOWNESS,
            MobEffects.MINING_FATIGUE,
            MobEffects.HUNGER,
            MobEffects.POISON,
            MobEffects.UNLUCK
    );

    private static final List<Holder<MobEffect>> REVERSIBLE_NEGATIVES = List.of(
            MobEffects.NAUSEA,
            MobEffects.WEAKNESS,
            MobEffects.BLINDNESS,
            MobEffects.SLOWNESS,
            MobEffects.MINING_FATIGUE,
            MobEffects.HUNGER,
            MobEffects.POISON,
            MobEffects.UNLUCK
    );

    static { registerAll(); }

    private BeverageSpecialEffects() {}

    @FunctionalInterface
    private interface Handler {
        void apply(ServerLevel world, LivingEntity user, BeverageConsumeContext ctx);
    }

    private static void register(String path, Handler handler) {
        if (HANDLERS.putIfAbsent("reverie_dreams:beverage/" + path, handler) != null)
            throw new IllegalStateException("Duplicate beverage handler " + path);
    }

    static void apply(String id, ServerLevel world, LivingEntity user, BeverageConsumeContext ctx) {
        var handler = HANDLERS.get(id);
        if (handler != null) handler.apply(world, user, ctx);
    }

    private static void registerAll() {
        // === A. 无酒精茶饮 / 咖啡 / 功能日常饮品 (11) ===
        register("green_tea", (world, user, ctx) -> {
            ctx.reduceTipsy(1);
            ctx.addPositive(new MobEffectInstance(MobEffects.RESISTANCE, 15 * T, 0));
            ctx.addPostAction(() -> {
                if (user instanceof Player player) {
                    player.getFoodData().eat(1, 0.2F);
                }
            });
        });

        register("scarlet_devil_mansion_black_tea", (world, user, ctx) -> {
            ctx.suppressAlcoholNegatives();
            ctx.addPositive(new MobEffectInstance(MobEffects.SLOW_FALLING, 30 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.REGENERATION, 12 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.RESISTANCE, 20 * T, 0));
        });

        register("gyokuro_tea", (world, user, ctx) -> {
            ctx.reduceTipsy(2);
            ctx.addPositive(new MobEffectInstance(MobEffects.NIGHT_VISION, 45 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.REGENERATION, 10 * T, 0));
            ctx.addPostAction(() -> ctx.clearDisorder(user));
        });

        register("coffee", (world, user, ctx) -> {
            ctx.cancelEffect(MobEffects.MINING_FATIGUE);
            ctx.cancelEffect(MobEffects.SLOWNESS);
            ctx.addPositive(new MobEffectInstance(MobEffects.HASTE, 60 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.NIGHT_VISION, 30 * T, 0));
            ctx.addPostAction(() -> {
                user.removeEffect(MobEffects.MINING_FATIGUE);
                user.removeEffect(MobEffects.SLOWNESS);
            });
        });

        register("affgado", (world, user, ctx) -> {
            ctx.cancelEffect(MobEffects.MINING_FATIGUE);
            ctx.cancelEffect(MobEffects.HUNGER);
            ctx.addPositive(new MobEffectInstance(MobEffects.HASTE, 40 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.SPEED, 40 * T, 0));
        });

        register("satellite_iced_coffee", (world, user, ctx) -> {
            ctx.addPositive(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 35 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.HASTE, 25 * T, 1));
            ctx.addPositive(new MobEffectInstance(MobEffects.NIGHT_VISION, 40 * T, 0));
            ctx.addPostAction(() -> {
                user.clearFire();
                user.setTicksFrozen(0);
            });
        });

        register("milk", (world, user, ctx) -> {
            ctx.clearAllExistingBeforeApply();
            ctx.clearTipsy();
            ctx.protect(90 * T);
        });

        register("red_grapefruit_juice", (world, user, ctx) -> {
            ctx.reduceTipsy(1);
            if (isHotOrBurning(world, user)) {
                ctx.addPositive(new MobEffectInstance(MobEffects.REGENERATION, 15 * T, 0));
            }
            ctx.addPostAction(() -> COMMON_NEGATIVES.forEach(user::removeEffect));
        });

        register("soda", (world, user, ctx) -> {
            ctx.reduceTipsy(1);
            ctx.suppressNausea();
            ctx.addPositive(new MobEffectInstance(MobEffects.SPEED, 30 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.JUMP_BOOST, 25 * T, 0));
            ctx.addPostAction(() -> {
                user.removeEffect(MobEffects.NAUSEA);
                world.sendParticles(ParticleTypes.BUBBLE_POP, user.getX(), user.getY() + 1.2, user.getZ(), 14, 0.35, 0.35, 0.35, 0.05);
                world.playSound(null, user.blockPosition(), SoundEvents.BUBBLE_POP, SoundSource.PLAYERS, 0.9F, 1.3F);
            });
        });

        register("qi_health", (world, user, ctx) -> {
            ctx.cancelEffect(MobEffects.HUNGER);
            ctx.cancelEffect(MobEffects.WEAKNESS);
            ctx.addPositive(new MobEffectInstance(MobEffects.REGENERATION, 20 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.SPEED, 35 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.HASTE, 35 * T, 0));
            ctx.addPostAction(() -> {
                user.removeEffect(MobEffects.HUNGER);
                user.removeEffect(MobEffects.WEAKNESS);
            });
        });

        register("moon_rocket", (world, user, ctx) -> {
            ctx.addPositive(new MobEffectInstance(MobEffects.JUMP_BOOST, 20 * T, 1));
            ctx.addPositive(new MobEffectInstance(MobEffects.SLOW_FALLING, 15 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.SPEED, 15 * T, 1));
            ctx.addPostAction(() -> {
                user.push(0.0, 0.45, 0.0);
                user.hurtMarked = true;
                world.sendParticles(ParticleTypes.BUBBLE_POP, user.getX(), user.getY() + 0.5, user.getZ(), 18, 0.3, 0.2, 0.3, 0.12);
                world.playSound(null, user.blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 0.7F, 1.25F);
            });
        });

        // === B. 冰品 / 甜品 / 仙露特产 (6) ===
        register("iceberg_maple_frozen_lemon", (world, user, ctx) -> {
            if (isHotOrBurning(world, user)) {
                ctx.cancelEffect(MobEffects.SLOWNESS);
                ctx.addPositive(new MobEffectInstance(MobEffects.ABSORPTION, 45 * T, 0));
                ctx.addPostAction(user::clearFire);
            } else {
                ctx.addPositive(new MobEffectInstance(MobEffects.SPEED, 30 * T, 0));
                ctx.addPositive(new MobEffectInstance(MobEffects.REGENERATION, 10 * T, 0));
            }
        });

        register("big_popsicle", (world, user, ctx) -> {
            ctx.addPositive(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 30 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.SPEED, 25 * T, 0));
            ctx.addPostAction(() -> {
                user.clearFire();
                user.setTicksFrozen(0);
                user.heal(2.0F);
            });
        });

        register("paleo_creamy_smoothie", (world, user, ctx) -> {
            ctx.cancelEffect(MobEffects.HUNGER);
            ctx.cancelEffect(MobEffects.SLOWNESS);
            ctx.addPositive(new MobEffectInstance(MobEffects.SATURATION, 1, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.ABSORPTION, 40 * T, 0));
        });

        register("fairy_rain", (world, user, ctx) -> {
            ctx.addPositive(new MobEffectInstance(MobEffects.REGENERATION, 12 * T, 1));
            float roll = user.getRandom().nextFloat();
            if (roll < 0.18F) {
                ctx.addPositive(new MobEffectInstance(MobEffects.LUCK, 45 * T, 0));
            } else if (roll < 0.35F) {
                ctx.addPositive(new MobEffectInstance(MobEffects.ABSORPTION, 30 * T, 0));
            }
            ctx.addPostAction(() -> {
                user.heal(4.0F);
                world.sendParticles(ParticleTypes.HEART, user.getX(), user.getY() + 1.3, user.getZ(), 6, 0.35, 0.35, 0.35, 0.02);
            });
        });

        register("komeiji_ice_cream", (world, user, ctx) -> {
            ctx.addPositive(new MobEffectInstance(MobEffects.NIGHT_VISION, 45 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.REGENERATION, 15 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.GLOWING, 20 * T, 0));
            ctx.addPostAction(() -> ctx.clearDisorder(user));
        });

        register("mango_pomelo_sago", (world, user, ctx) -> {
            ctx.cancelEffect(MobEffects.UNLUCK);
            ctx.addPositive(new MobEffectInstance(MobEffects.LUCK, 120 * T, 1));
            ctx.addPositive(new MobEffectInstance(MobEffects.REGENERATION, 20 * T, 0));
            ctx.addPostAction(() -> user.removeEffect(MobEffects.UNLUCK));
        });

        // === C. 低度微醺酒 / 啤酒 / 鸡尾酒 (12) ===
        register("fruity_high_ball", (world, user, ctx) -> {
            ctx.cancelEffect(MobEffects.MINING_FATIGUE);
            ctx.addPositive(new MobEffectInstance(MobEffects.SPEED, 30 * T, 0));
        });

        register("fruity_sour", (world, user, ctx) -> {
            ctx.cancelEffect(MobEffects.SLOWNESS);
            ctx.addPositive(new MobEffectInstance(MobEffects.LUCK, 35 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.REGENERATION, 15 * T, 0));
        });

        register("qi", (world, user, ctx) -> {
            ctx.scaleNausea(0.5F);
            ctx.addPositive(new MobEffectInstance(MobEffects.JUMP_BOOST, 35 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.NIGHT_VISION, 35 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.REGENERATION, 15 * T, 0));
        });

        register("beer", (world, user, ctx) -> {
            ctx.addPositive(new MobEffectInstance(MobEffects.STRENGTH, 30 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.REGENERATION, 15 * T, 0));
            if (world.isDarkOutside() || world.isVillage(user.blockPosition())) {
                ctx.addPositive(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 60 * T, 0));
            }
        });

        register("qilin", (world, user, ctx) -> {
            ctx.suppressAlcoholNegatives();
            ctx.addPositive(new MobEffectInstance(MobEffects.STRENGTH, 45 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.HASTE, 45 * T, 0));
            ctx.protect(20 * T);
        });

        register("space_beer", (world, user, ctx) -> {
            ctx.addPositive(new MobEffectInstance(MobEffects.JUMP_BOOST, 45 * T, 1));
            ctx.addPositive(new MobEffectInstance(MobEffects.SLOW_FALLING, 45 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.RESISTANCE, 20 * T, 0));
        });

        register("scarlet_devil", (world, user, ctx) -> {
            ctx.addPositive(new MobEffectInstance(MobEffects.STRENGTH, 35 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.NIGHT_VISION, 45 * T, 0));
            float healAmount = world.isDarkOutside() ? 6.0F : 3.0F;
            ctx.addPostAction(() -> user.heal(healAmount));
        });

        register("winter_brew", (world, user, ctx) -> {
            ctx.cancelEffect(MobEffects.SLOWNESS);
            if (isColdOrSnow(world, user)) {
                ctx.addPositive(new MobEffectInstance(MobEffects.RESISTANCE, 45 * T, 0));
                ctx.addPositive(new MobEffectInstance(MobEffects.REGENERATION, 25 * T, 0));
            } else {
                ctx.addPositive(new MobEffectInstance(MobEffects.REGENERATION, 15 * T, 0));
            }
            ctx.addPostAction(() -> user.setTicksFrozen(0));
        });

        register("drunk_actor", (world, user, ctx) -> {
            ctx.addPositive(new MobEffectInstance(MobEffects.SPEED, 35 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.LUCK, 45 * T, 0));
            if (isFlowerBiome(world, user.blockPosition())) {
                ctx.addPositive(new MobEffectInstance(MobEffects.REGENERATION, 15 * T, 1));
            }
            ctx.addPostAction(() -> world.sendParticles(ParticleTypes.CHERRY_LEAVES, user.getX(), user.getY() + 1.4, user.getZ(), 10, 0.45, 0.35, 0.45, 0.02));
        });

        register("daughter_of_the_sea", (world, user, ctx) -> {
            float mult = (user.isInWaterOrRain() || user.isUnderWater()) ? 1.5F : 1.0F;
            ctx.addPositive(new MobEffectInstance(MobEffects.WATER_BREATHING, Math.round(90 * T * mult), 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, Math.round(60 * T * mult), 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.CONDUIT_POWER, Math.round(45 * T * mult), 0));
        });

        register("mojito_burst_ball", (world, user, ctx) -> {
            ctx.cancelEffect(MobEffects.UNLUCK);
            ctx.addPositive(new MobEffectInstance(MobEffects.SPEED, 25 * T, 1));
            ctx.addPositive(new MobEffectInstance(MobEffects.JUMP_BOOST, 30 * T, 0));
            ctx.addPostAction(() -> user.heal(2.0F));
        });

        register("blessing_wind", (world, user, ctx) -> {
            ctx.cancelEffect(MobEffects.SLOWNESS);
            ctx.addPositive(new MobEffectInstance(MobEffects.SLOW_FALLING, 40 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.SPEED, 45 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.LUCK, 45 * T, 0));
        });

        // === D. 中度名酿 / 清酒 / 西洋酒 (10) ===
        register("sun_moon_star", (world, user, ctx) -> {
            if (world.isDarkOutside()) {
                ctx.addPositive(new MobEffectInstance(MobEffects.NIGHT_VISION, 60 * T, 0));
                ctx.addPositive(new MobEffectInstance(MobEffects.REGENERATION, 25 * T, 0));
            } else {
                ctx.addPositive(new MobEffectInstance(MobEffects.HASTE, 45 * T, 0));
                ctx.addPositive(new MobEffectInstance(MobEffects.SPEED, 45 * T, 0));
            }
        });

        register("plum_wine", (world, user, ctx) -> {
            ctx.addPositive(new MobEffectInstance(MobEffects.REGENERATION, 25 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.ABSORPTION, 30 * T, 0));
            // 甜口带后劲：额外叠加 1 层醉意
            ctx.addTipsy(1, 0);
        });

        register("gods_wheat", (world, user, ctx) -> {
            ctx.addPositive(new MobEffectInstance(MobEffects.SATURATION, 2, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.STRENGTH, 40 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.HASTE, 40 * T, 0));
        });

        register("otter_festival", (world, user, ctx) -> {
            float mult = (user.isInWaterOrRain() || user.isUnderWater()) ? 1.4F : 1.0F;
            ctx.addPositive(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, Math.round(35 * T * mult), 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.LUCK, Math.round(60 * T * mult), 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.STRENGTH, Math.round(35 * T * mult), 0));
        });

        register("sparrow_sake", (world, user, ctx) -> {
            ctx.addPositive(new MobEffectInstance(MobEffects.SPEED, 30 * T, 1));
            ctx.addPositive(new MobEffectInstance(MobEffects.HASTE, 30 * T, 1));
            ctx.addPositive(new MobEffectInstance(MobEffects.JUMP_BOOST, 30 * T, 0));
            ctx.addPostAction(() -> {
                world.sendParticles(ParticleTypes.NOTE, user.getX(), user.getY() + 1.6, user.getZ(), 6, 0.4, 0.25, 0.4, 0.5);
                world.playSound(null, user.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.7F, 1.2F);
            });
        });

        register("red_mist", (world, user, ctx) -> {
            ctx.addPositive(new MobEffectInstance(MobEffects.INVISIBILITY, 25 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.NIGHT_VISION, 45 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.RESISTANCE, 30 * T, 0));
            ctx.addPostAction(() -> world.sendParticles(ParticleTypes.SMOKE, user.getX(), user.getY() + 1.0, user.getZ(), 14, 0.4, 0.4, 0.4, 0.02));
        });

        register("negroni", (world, user, ctx) -> {
            ctx.cancelEffect(MobEffects.MINING_FATIGUE);
            ctx.addPositive(new MobEffectInstance(MobEffects.RESISTANCE, 40 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.HASTE, 40 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.LUCK, 40 * T, 0));
        });

        register("fourteenth_night", (world, user, ctx) -> {
            boolean isNight = world.isDarkOutside();
            boolean isFullMoon = isNight && world.environmentAttributes().getValue(EnvironmentAttributes.MOON_PHASE, user.blockPosition()) == MoonPhase.FULL_MOON;
            if (isFullMoon) {
                ctx.addPositive(new MobEffectInstance(MobEffects.NIGHT_VISION, 90 * T, 0));
                ctx.addPositive(new MobEffectInstance(MobEffects.LUCK, 60 * T, 1));
                ctx.addPositive(new MobEffectInstance(MobEffects.REGENERATION, 50 * T, 1));
                ctx.addPositive(new MobEffectInstance(MobEffects.ABSORPTION, 45 * T, 1));
            } else if (isNight) {
                ctx.addPositive(new MobEffectInstance(MobEffects.NIGHT_VISION, 45 * T, 0));
                ctx.addPositive(new MobEffectInstance(MobEffects.LUCK, 30 * T, 0));
                ctx.addPositive(new MobEffectInstance(MobEffects.REGENERATION, 25 * T, 0));
            } else {
                ctx.addPositive(new MobEffectInstance(MobEffects.NIGHT_VISION, 45 * T, 0));
                ctx.addPositive(new MobEffectInstance(MobEffects.LUCK, 30 * T, 0));
            }
        });

        register("daiginjo", (world, user, ctx) -> {
            boolean shadedOrNight = world.isDarkOutside() || !world.canSeeSky(user.blockPosition());
            float mult = shadedOrNight ? 1.0F : 0.5F;
            ctx.addPositive(new MobEffectInstance(MobEffects.RESISTANCE, Math.round(35 * T * mult), shadedOrNight ? 1 : 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.REGENERATION, Math.round(25 * T * mult), 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.STRENGTH, Math.round(35 * T * mult), 0));
        });

        register("ordinary_fitness_tea", (world, user, ctx) -> {
            ctx.cancelEffect(MobEffects.HUNGER);
            ctx.addPositive(new MobEffectInstance(MobEffects.SPEED, 35 * T, 1));
            ctx.addPositive(new MobEffectInstance(MobEffects.JUMP_BOOST, 35 * T, 1));
            ctx.addPositive(new MobEffectInstance(MobEffects.SLOW_FALLING, 20 * T, 0));
            ctx.addPostAction(() -> {
                user.removeEffect(MobEffects.HUNGER);
                user.removeEffect(MobEffects.SLOWNESS);
            });
        });

        // === E. 高度烈酒 / 特殊危险品 (7) ===
        register("tengu_dance", (world, user, ctx) -> {
            ctx.addPositive(new MobEffectInstance(MobEffects.SPEED, 45 * T, 1));
            ctx.addPositive(new MobEffectInstance(MobEffects.JUMP_BOOST, 45 * T, 1));
            ctx.addPositive(new MobEffectInstance(MobEffects.SLOW_FALLING, 45 * T, 0));
        });

        register("dawn", (world, user, ctx) -> {
            ctx.suppressBlindness();
            ctx.addPositive(new MobEffectInstance(MobEffects.NIGHT_VISION, 60 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.STRENGTH, 30 * T, 1));
            if (isDawnTime(world)) {
                ctx.addPositive(new MobEffectInstance(MobEffects.ABSORPTION, 45 * T, 1));
            }
            ctx.addPostAction(() -> user.removeEffect(MobEffects.BLINDNESS));
        });

        register("godfather", (world, user, ctx) -> {
            ctx.cancelEffect(MobEffects.SLOWNESS);
            ctx.cancelEffect(MobEffects.WEAKNESS);
            ctx.addPositive(new MobEffectInstance(MobEffects.RESISTANCE, 35 * T, 1));
            ctx.addPositive(new MobEffectInstance(MobEffects.ABSORPTION, 45 * T, 1));
        });

        register("fire_rat_fur", (world, user, ctx) -> {
            ctx.addPositive(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 90 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.STRENGTH, 35 * T, 1));
            ctx.addPostAction(() -> {
                user.setRemainingFireTicks(2 * T);
                world.sendParticles(ParticleTypes.FLAME, user.getX(), user.getY() + 1.0, user.getZ(), 14, 0.4, 0.3, 0.4, 0.04);
            });
        });

        register("demon_slayer", (world, user, ctx) -> {
            boolean ready = ctx.hadAlcoholStatus();
            if (ready) {
                ctx.suppressBlindness();
                ctx.addPositive(new MobEffectInstance(MobEffects.STRENGTH, 60 * T, 1));
                ctx.addPositive(new MobEffectInstance(MobEffects.RESISTANCE, 45 * T, 1));
                ctx.addPositive(new MobEffectInstance(MobEffects.REGENERATION, 25 * T, 0));
            } else {
                ctx.addTipsy(1, 0);
            }
        });

        register("heaven_and_earth_are_useless", (world, user, ctx) -> {
            int negativeCount = ctx.disordered(user) ? 1 : 0;
            for (Holder<MobEffect> neg : REVERSIBLE_NEGATIVES) {
                if (user.hasEffect(neg)) {
                    negativeCount++;
                }
            }
            int bonusSec = 15 + negativeCount * 10;
            ctx.addPositive(new MobEffectInstance(MobEffects.STRENGTH, bonusSec * T, 1));
            ctx.addPositive(new MobEffectInstance(MobEffects.REGENERATION, bonusSec * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.ABSORPTION, (20 + negativeCount * 10) * T, negativeCount >= 2 ? 1 : 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.LEVITATION, 2 * T, 0));
            ctx.addPostAction(() -> {
                REVERSIBLE_NEGATIVES.forEach(user::removeEffect);
                ctx.clearDisorder(user);
            });
        });

        register("demonic_coffee", (world, user, ctx) -> {
            ctx.cancelEffect(MobEffects.WEAKNESS);
            ctx.addPositive(new MobEffectInstance(MobEffects.STRENGTH, 50 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.HASTE, 45 * T, 1));
            ctx.addPositive(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 45 * T, 0));
            ctx.addPostAction(() -> user.setTicksFrozen(0));
        });
    }

    private static boolean isHotOrBurning(ServerLevel world, LivingEntity user) {
        if (user.isOnFire() || world.dimension() == Level.NETHER) {
            return true;
        }
        Holder<Biome> biome = world.getBiome(user.blockPosition());
        return biome.value().getBaseTemperature() >= 0.95F;
    }

    private static boolean isColdOrSnow(ServerLevel world, LivingEntity user) {
        if (user.getTicksFrozen() > 0) {
            return true;
        }
        BlockPos pos = user.blockPosition();
        float temp = world.getBiome(pos).value().getBaseTemperature();
        return temp <= 0.15F || (world.isRainingAt(pos) && temp <= 0.2F);
    }

    private static boolean isFlowerBiome(ServerLevel world, BlockPos pos) {
        Holder<Biome> biome = world.getBiome(pos);
        return biome.is(Biomes.FLOWER_FOREST) || biome.is(Biomes.CHERRY_GROVE) || biome.is(Biomes.MEADOW);
    }

    private static boolean isDawnTime(ServerLevel world) {
        long timeOfDay = world.getOverworldClockTime() % 24000L;
        return timeOfDay >= 23000L || timeOfDay <= 1500L;
    }
}
