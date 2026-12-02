package cc.thonly.reverie_dreams.item.beverage;

import cc.thonly.reverie_dreams.registry.content.effect.RDStatusEffects;
import cc.thonly.reverie_dreams.registry.content.item.RDBeverageItems;
import cc.thonly.reverie_dreams.registry.delegate.ItemDelegate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.MoonPhase;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 全部 46 款饮料的单品专属 Buff 与幻想乡主题交互注册表。
 * <p>
 * 每次饮用最多触发一次，通过 {@link BeverageConsumeContext} 与通用 Tag 效果合并，
 * 确保时间可叠加延长且相互之间不会冲突或覆盖。
 */
public final class BeverageSpecialEffects {
    private static final int T = 20;
    private static final Map<Item, Handler> HANDLERS = new LinkedHashMap<>();
    private static final Map<Item, String> TOOLTIP_KEYS = new LinkedHashMap<>();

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
            MobEffects.UNLUCK,
            RDStatusEffects.MENTAL_DISORDER.builtInHolder()
    );

    private BeverageSpecialEffects() {
    }

    @FunctionalInterface
    public interface Handler {
        void apply(ServerLevel world, LivingEntity user, ItemStack stack, BeverageConsumeContext ctx);
    }

    private static void register(ItemDelegate item, Handler handler) {
        Item raw = item.asItem();
        HANDLERS.put(raw, handler);
        Identifier id = BuiltInRegistries.ITEM.getKey(raw);
        String path = id.getPath();
        String slug = path.startsWith("beverage/") ? path.substring("beverage/".length()) : path.replace('/', '.');
        TOOLTIP_KEYS.put(raw, "dyeItem.tooltip.beverage.effect." + slug);
    }

    public static void ensureInitialized() {
        if (!HANDLERS.isEmpty()) {
            return;
        }
        registerAll();
    }

    public static String getTooltipKey(Item item) {
        ensureInitialized();
        return TOOLTIP_KEYS.get(item);
    }

    public static void apply(ServerLevel world, LivingEntity user, ItemStack stack, BeverageConsumeContext ctx) {
        ensureInitialized();
        Handler handler = HANDLERS.get(stack.getItem());
        if (handler != null) {
            handler.apply(world, user, stack, ctx);
        }
    }

    private static void registerAll() {
        // === A. 无酒精茶饮 / 咖啡 / 功能日常饮品 (11) ===
        register(RDBeverageItems.GREEN_TEA, (world, user, stack, ctx) -> {
            ctx.reduceTipsy(1);
            ctx.addPositive(new MobEffectInstance(MobEffects.RESISTANCE, 15 * T, 0));
            ctx.addPostAction(() -> {
                if (user instanceof Player player) {
                    player.getFoodData().eat(1, 0.2F);
                }
            });
        });

        register(RDBeverageItems.SCARLET_DEVIL_MANSION_BLACK_TEA, (world, user, stack, ctx) -> {
            ctx.suppressAlcoholNegatives();
            ctx.addPositive(new MobEffectInstance(MobEffects.SLOW_FALLING, 30 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.REGENERATION, 12 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.RESISTANCE, 20 * T, 0));
        });

        register(RDBeverageItems.GYOKURO_TEA, (world, user, stack, ctx) -> {
            ctx.reduceTipsy(2);
            ctx.addPositive(new MobEffectInstance(MobEffects.NIGHT_VISION, 45 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.REGENERATION, 10 * T, 0));
            ctx.addPostAction(() -> user.removeEffect(RDStatusEffects.MENTAL_DISORDER.builtInHolder()));
        });

        register(RDBeverageItems.COFFEE, (world, user, stack, ctx) -> {
            ctx.cancelEffect(MobEffects.MINING_FATIGUE);
            ctx.cancelEffect(MobEffects.SLOWNESS);
            ctx.addPositive(new MobEffectInstance(MobEffects.HASTE, 60 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.NIGHT_VISION, 30 * T, 0));
            ctx.addPostAction(() -> {
                user.removeEffect(MobEffects.MINING_FATIGUE);
                user.removeEffect(MobEffects.SLOWNESS);
            });
        });

        register(RDBeverageItems.AFFGADO, (world, user, stack, ctx) -> {
            ctx.cancelEffect(MobEffects.MINING_FATIGUE);
            ctx.cancelEffect(MobEffects.HUNGER);
            ctx.addPositive(new MobEffectInstance(MobEffects.HASTE, 40 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.SPEED, 40 * T, 0));
        });

        register(RDBeverageItems.SATELLITE_ICED_COFFEE, (world, user, stack, ctx) -> {
            ctx.addPositive(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 35 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.HASTE, 25 * T, 1));
            ctx.addPositive(new MobEffectInstance(MobEffects.NIGHT_VISION, 40 * T, 0));
            ctx.addPostAction(() -> {
                user.clearFire();
                user.setTicksFrozen(0);
            });
        });

        register(RDBeverageItems.MILK, (world, user, stack, ctx) -> {
            ctx.clearAllExistingBeforeApply();
            ctx.clearTipsy();
            ctx.addPositive(new MobEffectInstance(RDStatusEffects.ANTI_ALCOHOL.builtInHolder(), 90 * T, 0, false, true));
        });

        register(RDBeverageItems.RED_GRAPEFRUIT_JUICE, (world, user, stack, ctx) -> {
            ctx.reduceTipsy(1);
            if (isHotOrBurning(world, user)) {
                ctx.addPositive(new MobEffectInstance(MobEffects.REGENERATION, 15 * T, 0));
            }
            ctx.addPostAction(() -> COMMON_NEGATIVES.forEach(user::removeEffect));
        });

        register(RDBeverageItems.SODA, (world, user, stack, ctx) -> {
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

        register(RDBeverageItems.QI_HEALTH, (world, user, stack, ctx) -> {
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

        register(RDBeverageItems.MOON_ROCKET, (world, user, stack, ctx) -> {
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
        register(RDBeverageItems.ICEBERG_MAPLE_FROZEN_LEMON, (world, user, stack, ctx) -> {
            if (isHotOrBurning(world, user)) {
                ctx.cancelEffect(MobEffects.SLOWNESS);
                ctx.addPositive(new MobEffectInstance(MobEffects.ABSORPTION, 45 * T, 0));
                ctx.addPostAction(user::clearFire);
            } else {
                ctx.addPositive(new MobEffectInstance(MobEffects.SPEED, 30 * T, 0));
                ctx.addPositive(new MobEffectInstance(MobEffects.REGENERATION, 10 * T, 0));
            }
        });

        register(RDBeverageItems.BIG_POPSICLE, (world, user, stack, ctx) -> {
            ctx.addPositive(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 30 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.SPEED, 25 * T, 0));
            ctx.addPostAction(() -> {
                user.clearFire();
                user.setTicksFrozen(0);
                user.heal(2.0F);
            });
        });

        register(RDBeverageItems.PALEO_CREAMY_SMOOTHIE, (world, user, stack, ctx) -> {
            ctx.cancelEffect(MobEffects.HUNGER);
            ctx.cancelEffect(MobEffects.SLOWNESS);
            ctx.addPositive(new MobEffectInstance(MobEffects.SATURATION, 1, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.ABSORPTION, 40 * T, 0));
        });

        register(RDBeverageItems.FAIRY_RAIN, (world, user, stack, ctx) -> {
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

        register(RDBeverageItems.KOMEIJI_ICE_CREAM, (world, user, stack, ctx) -> {
            ctx.addPositive(new MobEffectInstance(MobEffects.NIGHT_VISION, 45 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.REGENERATION, 15 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.GLOWING, 20 * T, 0));
            ctx.addPostAction(() -> user.removeEffect(RDStatusEffects.MENTAL_DISORDER.builtInHolder()));
        });

        register(RDBeverageItems.MANGO_POMELO_SAGO, (world, user, stack, ctx) -> {
            ctx.cancelEffect(MobEffects.UNLUCK);
            ctx.addPositive(new MobEffectInstance(MobEffects.LUCK, 120 * T, 1));
            ctx.addPositive(new MobEffectInstance(MobEffects.REGENERATION, 20 * T, 0));
            ctx.addPostAction(() -> user.removeEffect(MobEffects.UNLUCK));
        });

        // === C. 低度微醺酒 / 啤酒 / 鸡尾酒 (12) ===
        register(RDBeverageItems.FRUITY_HIGH_BALL, (world, user, stack, ctx) -> {
            ctx.cancelEffect(MobEffects.MINING_FATIGUE);
            ctx.addPositive(new MobEffectInstance(MobEffects.SPEED, 30 * T, 0));
        });

        register(RDBeverageItems.FRUITY_SOUR, (world, user, stack, ctx) -> {
            ctx.cancelEffect(MobEffects.SLOWNESS);
            ctx.addPositive(new MobEffectInstance(MobEffects.LUCK, 35 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.REGENERATION, 15 * T, 0));
        });

        register(RDBeverageItems.QI, (world, user, stack, ctx) -> {
            ctx.scaleNausea(0.5F);
            ctx.addPositive(new MobEffectInstance(MobEffects.JUMP_BOOST, 35 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.NIGHT_VISION, 35 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.REGENERATION, 15 * T, 0));
        });

        register(RDBeverageItems.BEER, (world, user, stack, ctx) -> {
            ctx.addPositive(new MobEffectInstance(MobEffects.STRENGTH, 30 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.REGENERATION, 15 * T, 0));
            if (world.isDarkOutside() || world.isVillage(user.blockPosition())) {
                ctx.addPositive(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 60 * T, 0));
            }
        });

        register(RDBeverageItems.QILIN, (world, user, stack, ctx) -> {
            ctx.suppressAlcoholNegatives();
            ctx.addPositive(new MobEffectInstance(MobEffects.STRENGTH, 45 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.HASTE, 45 * T, 0));
            ctx.addPositive(new MobEffectInstance(RDStatusEffects.ANTI_ALCOHOL.builtInHolder(), 20 * T, 0, false, true));
        });

        register(RDBeverageItems.SPACE_BEER, (world, user, stack, ctx) -> {
            ctx.addPositive(new MobEffectInstance(MobEffects.JUMP_BOOST, 45 * T, 1));
            ctx.addPositive(new MobEffectInstance(MobEffects.SLOW_FALLING, 45 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.RESISTANCE, 20 * T, 0));
        });

        register(RDBeverageItems.SCARLET_DEVIL, (world, user, stack, ctx) -> {
            ctx.addPositive(new MobEffectInstance(MobEffects.STRENGTH, 35 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.NIGHT_VISION, 45 * T, 0));
            float healAmount = world.isDarkOutside() ? 6.0F : 3.0F;
            ctx.addPostAction(() -> user.heal(healAmount));
        });

        register(RDBeverageItems.WINTER_BREW, (world, user, stack, ctx) -> {
            ctx.cancelEffect(MobEffects.SLOWNESS);
            if (isColdOrSnow(world, user)) {
                ctx.addPositive(new MobEffectInstance(MobEffects.RESISTANCE, 45 * T, 0));
                ctx.addPositive(new MobEffectInstance(MobEffects.REGENERATION, 25 * T, 0));
            } else {
                ctx.addPositive(new MobEffectInstance(MobEffects.REGENERATION, 15 * T, 0));
            }
            ctx.addPostAction(() -> user.setTicksFrozen(0));
        });

        register(RDBeverageItems.DRUNK_ACTOR, (world, user, stack, ctx) -> {
            ctx.addPositive(new MobEffectInstance(MobEffects.SPEED, 35 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.LUCK, 45 * T, 0));
            if (isFlowerBiome(world, user.blockPosition())) {
                ctx.addPositive(new MobEffectInstance(MobEffects.REGENERATION, 15 * T, 1));
            }
            ctx.addPostAction(() -> world.sendParticles(ParticleTypes.CHERRY_LEAVES, user.getX(), user.getY() + 1.4, user.getZ(), 10, 0.45, 0.35, 0.45, 0.02));
        });

        register(RDBeverageItems.DAUGHTER_OF_THE_SEA, (world, user, stack, ctx) -> {
            float mult = (user.isInWaterOrRain() || user.isUnderWater()) ? 1.5F : 1.0F;
            ctx.addPositive(new MobEffectInstance(MobEffects.WATER_BREATHING, Math.round(90 * T * mult), 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, Math.round(60 * T * mult), 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.CONDUIT_POWER, Math.round(45 * T * mult), 0));
        });

        register(RDBeverageItems.MOJITO_BURST_BALL, (world, user, stack, ctx) -> {
            ctx.cancelEffect(MobEffects.UNLUCK);
            ctx.addPositive(new MobEffectInstance(MobEffects.SPEED, 25 * T, 1));
            ctx.addPositive(new MobEffectInstance(MobEffects.JUMP_BOOST, 30 * T, 0));
            ctx.addPostAction(() -> user.heal(2.0F));
        });

        register(RDBeverageItems.BLESSING_WIND, (world, user, stack, ctx) -> {
            ctx.cancelEffect(MobEffects.SLOWNESS);
            ctx.addPositive(new MobEffectInstance(MobEffects.SLOW_FALLING, 40 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.SPEED, 45 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.LUCK, 45 * T, 0));
        });

        // === D. 中度名酿 / 清酒 / 西洋酒 (10) ===
        register(RDBeverageItems.SUN_MOON_STAR, (world, user, stack, ctx) -> {
            if (world.isDarkOutside()) {
                ctx.addPositive(new MobEffectInstance(MobEffects.NIGHT_VISION, 60 * T, 0));
                ctx.addPositive(new MobEffectInstance(MobEffects.REGENERATION, 25 * T, 0));
            } else {
                ctx.addPositive(new MobEffectInstance(MobEffects.HASTE, 45 * T, 0));
                ctx.addPositive(new MobEffectInstance(MobEffects.SPEED, 45 * T, 0));
            }
        });

        register(RDBeverageItems.PLUM_WINE, (world, user, stack, ctx) -> {
            ctx.addPositive(new MobEffectInstance(MobEffects.REGENERATION, 25 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.ABSORPTION, 30 * T, 0));
            // 甜口带后劲：额外叠加 1 层醉意
            ctx.addTipsy(1, 0);
        });

        register(RDBeverageItems.GODS_WHEAT, (world, user, stack, ctx) -> {
            ctx.addPositive(new MobEffectInstance(MobEffects.SATURATION, 2, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.STRENGTH, 40 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.HASTE, 40 * T, 0));
        });

        register(RDBeverageItems.OTTER_FESTIVAL, (world, user, stack, ctx) -> {
            float mult = (user.isInWaterOrRain() || user.isUnderWater()) ? 1.4F : 1.0F;
            ctx.addPositive(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, Math.round(35 * T * mult), 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.LUCK, Math.round(60 * T * mult), 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.STRENGTH, Math.round(35 * T * mult), 0));
        });

        register(RDBeverageItems.SPARROW_SAKE, (world, user, stack, ctx) -> {
            ctx.addPositive(new MobEffectInstance(MobEffects.SPEED, 30 * T, 1));
            ctx.addPositive(new MobEffectInstance(MobEffects.HASTE, 30 * T, 1));
            ctx.addPositive(new MobEffectInstance(MobEffects.JUMP_BOOST, 30 * T, 0));
            ctx.addPostAction(() -> {
                world.sendParticles(ParticleTypes.NOTE, user.getX(), user.getY() + 1.6, user.getZ(), 6, 0.4, 0.25, 0.4, 0.5);
                world.playSound(null, user.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.7F, 1.2F);
            });
        });

        register(RDBeverageItems.RED_MIST, (world, user, stack, ctx) -> {
            ctx.addPositive(new MobEffectInstance(MobEffects.INVISIBILITY, 25 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.NIGHT_VISION, 45 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.RESISTANCE, 30 * T, 0));
            ctx.addPostAction(() -> world.sendParticles(ParticleTypes.SMOKE, user.getX(), user.getY() + 1.0, user.getZ(), 14, 0.4, 0.4, 0.4, 0.02));
        });

        register(RDBeverageItems.NEGRONI, (world, user, stack, ctx) -> {
            ctx.cancelEffect(MobEffects.MINING_FATIGUE);
            ctx.addPositive(new MobEffectInstance(MobEffects.RESISTANCE, 40 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.HASTE, 40 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.LUCK, 40 * T, 0));
        });

        register(RDBeverageItems.FOURTEENTH_NIGHT, (world, user, stack, ctx) -> {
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

        register(RDBeverageItems.DAIGINJO, (world, user, stack, ctx) -> {
            boolean shadedOrNight = world.isDarkOutside() || !world.canSeeSky(user.blockPosition());
            float mult = shadedOrNight ? 1.0F : 0.5F;
            ctx.addPositive(new MobEffectInstance(MobEffects.RESISTANCE, Math.round(35 * T * mult), shadedOrNight ? 1 : 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.REGENERATION, Math.round(25 * T * mult), 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.STRENGTH, Math.round(35 * T * mult), 0));
        });

        register(RDBeverageItems.ORDINARY_FITNESS_TEA, (world, user, stack, ctx) -> {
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
        register(RDBeverageItems.TENGU_DANCE, (world, user, stack, ctx) -> {
            ctx.addPositive(new MobEffectInstance(MobEffects.SPEED, 45 * T, 1));
            ctx.addPositive(new MobEffectInstance(MobEffects.JUMP_BOOST, 45 * T, 1));
            ctx.addPositive(new MobEffectInstance(MobEffects.SLOW_FALLING, 45 * T, 0));
        });

        register(RDBeverageItems.DAWN, (world, user, stack, ctx) -> {
            ctx.suppressBlindness();
            ctx.addPositive(new MobEffectInstance(MobEffects.NIGHT_VISION, 60 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.STRENGTH, 30 * T, 1));
            if (isDawnTime(world)) {
                ctx.addPositive(new MobEffectInstance(MobEffects.ABSORPTION, 45 * T, 1));
            }
            ctx.addPostAction(() -> user.removeEffect(MobEffects.BLINDNESS));
        });

        register(RDBeverageItems.GODFATHER, (world, user, stack, ctx) -> {
            ctx.cancelEffect(MobEffects.SLOWNESS);
            ctx.cancelEffect(MobEffects.WEAKNESS);
            ctx.addPositive(new MobEffectInstance(MobEffects.RESISTANCE, 35 * T, 1));
            ctx.addPositive(new MobEffectInstance(MobEffects.ABSORPTION, 45 * T, 1));
        });

        register(RDBeverageItems.FIRE_RAT_FUR, (world, user, stack, ctx) -> {
            ctx.addPositive(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 90 * T, 0));
            ctx.addPositive(new MobEffectInstance(MobEffects.STRENGTH, 35 * T, 1));
            ctx.addPostAction(() -> {
                user.setRemainingFireTicks(2 * T);
                world.sendParticles(ParticleTypes.FLAME, user.getX(), user.getY() + 1.0, user.getZ(), 14, 0.4, 0.3, 0.4, 0.04);
            });
        });

        register(RDBeverageItems.DEMON_SLAYER, (world, user, stack, ctx) -> {
            boolean ready = user.hasEffect(RDStatusEffects.ANTI_ALCOHOL.builtInHolder())
                    || user.hasEffect(RDStatusEffects.TIPSY.builtInHolder());
            if (ready) {
                ctx.suppressBlindness();
                ctx.addPositive(new MobEffectInstance(MobEffects.STRENGTH, 60 * T, 1));
                ctx.addPositive(new MobEffectInstance(MobEffects.RESISTANCE, 45 * T, 1));
                ctx.addPositive(new MobEffectInstance(MobEffects.REGENERATION, 25 * T, 0));
            } else {
                ctx.addTipsy(1, 0);
            }
        });

        register(RDBeverageItems.HEAVEN_AND_EARTH_ARE_USELESS, (world, user, stack, ctx) -> {
            int negativeCount = 0;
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
            ctx.addPostAction(() -> REVERSIBLE_NEGATIVES.forEach(user::removeEffect));
        });

        register(RDBeverageItems.DEMONIC_COFFEE, (world, user, stack, ctx) -> {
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
