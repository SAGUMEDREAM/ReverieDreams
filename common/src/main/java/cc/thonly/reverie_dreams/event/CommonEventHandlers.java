package cc.thonly.reverie_dreams.event;

import cc.thonly.reverie_dreams.data.BeverageProperty;
import cc.thonly.reverie_dreams.data.FoodProperty;
import cc.thonly.reverie_dreams.entity.misc.BaseDanmakuEntity;
import cc.thonly.reverie_dreams.entity.npc.NPCSimpleEntity;
import cc.thonly.reverie_dreams.item.prop.MusicalInstrumentItem;
import cc.thonly.reverie_dreams.item.prop.TenguCameraItem;
import cc.thonly.reverie_dreams.item.weapon.YukaFlowerUmbrella;
import cc.thonly.reverie_dreams.item.beverage.BeverageConsumeContext;
import cc.thonly.reverie_dreams.item.beverage.BeverageSpecialEffects;
import cc.thonly.reverie_dreams.registry.content.BeverageProperties;
import cc.thonly.reverie_dreams.registry.content.FoodProperties;
import cc.thonly.reverie_dreams.registry.content.RDEnchantments;
import cc.thonly.reverie_dreams.registry.content.component.RDDataComponentTypes;
import cc.thonly.reverie_dreams.registry.content.item.RDIngredientItems;
import cc.thonly.reverie_dreams.registry.content.item.RDItems;
import cc.thonly.reverie_dreams.registry.tag.RDDamageTypeTags;
import cc.thonly.reverie_dreams.registry.tag.RDItemTags;
import cc.thonly.reverie_dreams.registry.content.sound.RDSoundEvents;
import cc.thonly.reverie_dreams.util.nbs.NotaUtils;
import cc.thonly.reverie_dreams.util.advancements.SimpleTriggerFactory;
import cc.thonly.reverie_dreams.util.advancements.SimpleTriggerKeys;
import cc.thonly.reverie_dreams.util.entity.EntityHelper;
import cc.thonly.reverie_dreams.util.item.ItemUtils;
import cc.thonly.reverie_dreams.util.sound.SoundEventPlayUtils;
import dev.architectury.event.EventResult;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collection;
import java.util.List;

@SuppressWarnings({"resource", "SameReturnValue", "deprecation", "JavaExistingMethodCanBeUsed", "UnusedReturnValue"})
public class CommonEventHandlers {

    // 银质物品对亡灵伤害
    public static EventResult onModifyingLivingEntityDamageByUndeadSilverDamage(LivingEntity entity, DamageSource damageSource, float damageAmount) {
        Entity directEntity = damageSource.getDirectEntity();
        if (!(directEntity instanceof LivingEntity attacker)) {
            return EventResult.pass();
        }
        if (attacker.level().isClientSide()) {
            return EventResult.pass();
        }
        if (!entity.getType().builtInRegistryHolder().is(EntityTypeTags.UNDEAD)) {
            return EventResult.pass();
        }
        ItemStack itemInHand = attacker.getItemInHand(InteractionHand.MAIN_HAND);
        if (!itemInHand.has(RDDataComponentTypes.SILVER_ITEM.value())) {
            return EventResult.pass();
        }
        EntityHelper.hurt((ServerLevel) entity.level(), entity, damageSource, 2);
        return EventResult.pass();
    }

    public static float onPostHitByMoonEnchantment(
            ServerLevel serverLevel,
            ItemStack itemStack,
            Entity victim
    ) {
        long overworldClockTime = serverLevel.getOverworldClockTime();
        long timeOfDay = overworldClockTime % 24000;

        boolean isNight =
                timeOfDay >= 13000 &&
                        timeOfDay <= 23000;

        if (!isNight || itemStack.isEmpty()) {
            return 0;
        }

        RegistryAccess registryAccess = serverLevel.registryAccess();
        Registry<Enchantment> enchantments = registryAccess.lookupOrThrow(Registries.ENCHANTMENT);
        Holder.Reference<Enchantment> moonDamage = enchantments.getOrThrow(RDEnchantments.MOON_DAMAGE);

        int enchantmentLevel = EnchantmentHelper.getItemEnchantmentLevel(moonDamage, itemStack);

        if (enchantmentLevel <= 0) {
            return 0;
        }

        return enchantmentLevel;
    }

    public static boolean onPostByFrozenEnchantment(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        Level world = target.level();
        if (world.isClientSide()) {
            return true;
        }
        ServerLevel level = (ServerLevel) target.level();
        RegistryAccess registryAccess = level.registryAccess();
        if (!stack.isEmpty()) {
            Registry<Enchantment> enchantments = registryAccess.lookupOrThrow(Registries.ENCHANTMENT);
            Holder.Reference<Enchantment> frozen = enchantments.getOrThrow(RDEnchantments.FROZEN);
            int itemEnchantmentLevel = EnchantmentHelper.getItemEnchantmentLevel(frozen, stack);
            boolean iceWeapon = stack.is(RDItemTags.MAGIC_ICE_TOOL_MATERIALS);
            if (iceWeapon) {
                itemEnchantmentLevel += 1;
            }
            if (itemEnchantmentLevel != 0) {
                target.setTicksFrozen(40 * itemEnchantmentLevel);
                target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40 * itemEnchantmentLevel, 0, false, false));
            }
        }
        return true;
    }

    // 冲刺附魔
    public static boolean onPostByChargeEnchantment(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        Level world = target.level();
        if (world.isClientSide()) {
            return true;
        }
        ServerLevel level = (ServerLevel) target.level();
        RegistryAccess registryAccess = level.registryAccess();
        if (!stack.isEmpty()) {
            Registry<Enchantment> enchantments = registryAccess.lookupOrThrow(Registries.ENCHANTMENT);
            Holder.Reference<Enchantment> charge = enchantments.getOrThrow(RDEnchantments.CHARGE);
            int itemEnchantmentLevel = EnchantmentHelper.getItemEnchantmentLevel(charge, stack);
            float attackStrength = attacker instanceof Player player
                    ? player.getAttackStrengthScale(0.5f)
                    : 1.0f;
            if (attackStrength < 0.9f) {
                return true;
            }
            if (stack.is(RDItems.ROKANKEN.asItem())) {
                return true;
            }
            if (itemEnchantmentLevel != 0) {
                var look = attacker.getLookAngle();
                boolean sprinting = attacker.isSprinting();
                double forwardStrength = 0.34 + 0.2 * itemEnchantmentLevel;
                double yBoost = 0.05 + 0.015 * itemEnchantmentLevel;

                attacker.push(
                        look.x * forwardStrength,
                        yBoost,
                        look.z * forwardStrength
                );

                attacker.hurtMarked = true;
                attacker.fallDistance = 0;

                if (sprinting) {
                    attacker.setSprinting(true);
                }
                SoundEventPlayUtils.playSound(level, attacker.getX(), attacker.getY(), attacker.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.NEUTRAL);
            }
        }
        return true;
    }
    //

    // 骨粉作用于睡莲
    public static InteractionResult onItemUsingByLilyPad(Player player, Level level, InteractionHand hand, BlockHitResult hitResult) {
        if (!level.isClientSide()) {
            ItemStack stack = player.getItemInHand(hand);
            BlockPos pos = hitResult.getBlockPos();
            BlockState state = level.getBlockState(pos);
            Block block = state.getBlock();

            if (block instanceof LeavesBlock && state.getValue(LeavesBlock.WATERLOGGED)) {
                if (stack.getItem() == Items.LILY_PAD) {
                    stack.consume(1, player);

                    if (!player.hasInfiniteMaterials()) {
                        player.addItem(new ItemStack(RDIngredientItems.DEW.asItem(), 1));
                    }

                    player.swing(hand);

                    return InteractionResult.SUCCESS_SERVER;
                }
            }
        }

        return InteractionResult.PASS;
    }

    public static InteractionResult onAttackingBlockChangeCameraFov(Player player, Level world, InteractionHand hand, BlockPos pos, Direction direction) {
        ItemStack stack = ItemUtils.getHandItem(player, itemStack -> itemStack.getItem() instanceof TenguCameraItem);
        if (stack.isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        if (!world.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            int fov = stack.getOrDefault(RDDataComponentTypes.FOV.value(), 75);
            int newFov = fov - 1;
            if (newFov < 30)
                newFov = 30;
            if (newFov > 110)
                newFov = 110;

            stack.set(RDDataComponentTypes.FOV.value(), newFov);

            serverPlayer.sendSystemMessage(
                    Component.literal("§aFOV: " + newFov),
                    true
            );
            return InteractionResult.SUCCESS_SERVER;
        }
        return InteractionResult.SUCCESS;
    }

    // 改变乐器播放的曲子
    public static InteractionResult onChangingMusicalInstrumentMusic(Player player, Level world, InteractionHand hand, BlockPos blockPos, Direction direction) {
        if (!world.isClientSide() && world instanceof ServerLevel serverWorld && player instanceof ServerPlayer serverPlayer) {
            ItemStack stack = ItemUtils.getHandItem(player, itemStack -> itemStack.getItem() instanceof MusicalInstrumentItem);

            if (!stack.isEmpty() && !serverPlayer.isSpectator() && serverPlayer.isShiftKeyDown()) {
                List<String> fileNames = NotaUtils.getFileNames();
                if (fileNames.isEmpty()) {
                    serverPlayer.sendSystemMessage(Component.translatable("item.reverie_dreams.music.no_files"), false);
                    return InteractionResult.SUCCESS_SERVER;
                }

                String playingMusic = stack.get(RDDataComponentTypes.PLAYING_MUSIC.value());
                int index = playingMusic == null ? -1 : fileNames.indexOf(playingMusic);
                index = (index - 1 + fileNames.size()) % fileNames.size(); // 向上翻页

                String previous = fileNames.get(index);
                stack.set(RDDataComponentTypes.PLAYING_MUSIC.value(), previous);
                serverPlayer.sendSystemMessage(Component.translatable("item.reverie_dreams.music.switch_music", previous), false);
                if (NotaUtils.isPlaying(serverPlayer)) {
                    NoteBlockInstrument noteBlockInstrument = stack.getOrDefault(RDDataComponentTypes.NOTE_TYPE.value(), NoteBlockInstrument.PLING);
                    NotaUtils.play(serverPlayer, previous, noteBlockInstrument);
                }
                serverPlayer.swing(hand);

                return InteractionResult.SUCCESS_SERVER;
            }
        }
        return InteractionResult.PASS;
    }

    public static EventResult onChangingMusicalInstrumentMusic(Player player, Level level, Entity entity, InteractionHand hand, @Nullable EntityHitResult result) {
        onChangingMusicalInstrumentMusic(player, player.level(), InteractionHand.MAIN_HAND, BlockPos.ZERO, player.getMotionDirection());
        return EventResult.pass();
    }

    public static EventResult onChangingMusicalInstrumentMusic(Player player, Entity target) {
        onChangingMusicalInstrumentMusic(player, player.level(), InteractionHand.MAIN_HAND, BlockPos.ZERO, player.getMotionDirection());
        return EventResult.pass();
    }

//    public static EventResult onLivingEntityDeathByElixirOfLife(LivingEntity entity, DamageSource damageSource) {
//        return entity.hasEffect(RDStatusEffects.ELIXIR_OF_LIFE) ? EventResult.interruptFalse() : EventResult.pass();
//    }

    private static final int YUKA_GUARD_DEFLECT_LIMIT = 8;
    private static final double YUKA_GUARD_RADIUS = 3.0;
    private static final double YUKA_GUARD_FRONT_DOT = 0.15;

    public static EventResult onUseYukaFlowerUmbrella(Player player) {
        if (!(player.level() instanceof ServerLevel level) || !player.isUsingItem()) {
            return EventResult.pass();
        }
        ItemStack using = player.getUseItem();
        if (!(using.getItem() instanceof YukaFlowerUmbrella)) {
            return EventResult.pass();
        }

        Entity vehicle = player.getVehicle();
        //noinspection ConditionCoveredByFurtherCondition
        if (vehicle instanceof LivingEntity livingVehicle) {
            livingVehicle.addEffect(new MobEffectInstance(MobEffects.SPEED, 1, 2, false, false, true));
            livingVehicle.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 1, 1));
        }
        player.addEffect(new MobEffectInstance(MobEffects.SPEED, 1, 2, false, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 1, 1));
        deflectYukaProjectiles(level, player);
        return EventResult.pass();
    }

    /**
     * Flower Parasol guard: destroy nearby danmaku and reflect conventional
     * projectiles that are approaching the player from the front.
     */
    private static void deflectYukaProjectiles(ServerLevel level, Player player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        int deflected = 0;
        for (Projectile projectile : level.getEntitiesOfClass(Projectile.class,
                player.getBoundingBox().inflate(YUKA_GUARD_RADIUS),
                projectile -> projectile.isAlive() && projectile.getOwner() != player)) {
            if (deflected >= YUKA_GUARD_DEFLECT_LIMIT) {
                break;
            }

            Vec3 toPlayer = eye.subtract(projectile.position());
            if (toPlayer.lengthSqr() < 1.0E-4) {
                continue;
            }
            Vec3 motion = projectile.getDeltaMovement();
            if (motion.lengthSqr() < 1.0E-4 || motion.dot(toPlayer) <= 0.0) {
                continue;
            }

            Vec3 toProjectile = projectile.position().subtract(eye);
            if (toProjectile.lengthSqr() < 1.0E-4
                    || look.dot(toProjectile.normalize()) < YUKA_GUARD_FRONT_DOT) {
                continue;
            }
            if (!player.hasLineOfSight(projectile)) {
                continue;
            }

            double x = projectile.getX();
            double y = projectile.getY();
            double z = projectile.getZ();
            if (projectile instanceof BaseDanmakuEntity) {
                projectile.discard();
            } else {
                projectile.deflect(ProjectileDeflection.REVERSE, player, EntityReference.of(player), false);
            }
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, x, y, z, 4, 0.2, 0.2, 0.2, 0.01);
            level.playSound(null, BlockPos.containing(x, y, z), SoundEvents.SHIELD_BLOCK.value(),
                    SoundSource.PLAYERS, 0.5f, 1.3f);
            deflected++;
        }
    }

    public static EventResult onLivingEntityDeathByDanmaku(LivingEntity entity, DamageSource damageSource) {
        if (damageSource.is(RDDamageTypeTags.DANMAKU_HIT)) {
//            System.out.println("biu");
            SoundEventPlayUtils.playSound(entity, RDSoundEvents.BIU.value(), SoundSource.NEUTRAL, 0.25f, 1.0f);
        }
        return EventResult.pass();
    }

    // 食用物品回调
    public static EventResult onFinishUseItem(ItemStack itemStack, Level level, LivingEntity entity, CallbackInfoReturnable<ItemStack> cir) {
        onFinishAnyGoldenApple(itemStack, level, entity, cir);
        onFinishFoodItem(itemStack, level, entity, cir);
        onFinishBeverageItem(itemStack, level, entity, cir);
        return EventResult.pass();
    }

    public static void onFinishAnyGoldenApple(ItemStack itemStack, Level level, LivingEntity livingEntity, CallbackInfoReturnable<ItemStack> cir) {
        if (itemStack.is(Items.GOLDEN_APPLE)) {
            EntityHelper.removeDeathLevel(livingEntity, 1);
        } else if (itemStack.is(Items.ENCHANTED_GOLDEN_APPLE)) {
            EntityHelper.removeDeathLevel(livingEntity, 2);
        }
    }

    public static void onFinishFoodItem(ItemStack itemStack, Level level, LivingEntity livingEntity, CallbackInfoReturnable<ItemStack> cir) {
        if (itemStack.is(RDItemTags.INGREDIENT)) {
            return;
        }
        Collection<FoodProperty> foodProperties = FoodProperties.get(itemStack);
        if (!foodProperties.isEmpty() && (itemStack.has(RDDataComponentTypes.FOOD_ITEM_TYPE.value()) || itemStack.has(DataComponents.FOOD))) {
            foodProperties.forEach(property -> {
                property.use((ServerLevel) level, livingEntity, itemStack);
            });
            if (livingEntity instanceof ServerPlayer serverPlayer && itemStack.is(RDItemTags.FOOD)) {
                SimpleTriggerFactory.create(SimpleTriggerKeys.EAT_FOOD).trigger(serverPlayer);
            }
        }
    }

    public static void onFinishBeverageItem(ItemStack itemStack, Level level, LivingEntity livingEntity, CallbackInfoReturnable<ItemStack> cir) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        List<BeverageProperty> drinkProperties = BeverageProperties.get(itemStack);
        boolean isDrinkItem = itemStack.has(RDDataComponentTypes.DRINK_ITEM_TYPE.value()) || itemStack.has(DataComponents.FOOD);
        if (!isDrinkItem) {
            return;
        }
        if (livingEntity instanceof NPCSimpleEntity npc && !npc.canFeed()) {
            return;
        }
        if (drinkProperties.isEmpty() && !itemStack.has(RDDataComponentTypes.DRINK_ITEM_TYPE.value())) {
            return;
        }

        BeverageConsumeContext ctx = new BeverageConsumeContext();
        for (BeverageProperty property : drinkProperties) {
            BeverageProperties.collectTipsyFromProperty(property, ctx);
            property.collect(serverLevel, livingEntity, itemStack, ctx);
        }
        BeverageSpecialEffects.apply(serverLevel, livingEntity, itemStack, ctx);
        ctx.applyTo(serverLevel, livingEntity);

        if (livingEntity instanceof ServerPlayer serverPlayer && !drinkProperties.contains(BeverageProperties.ALCOHOL_FREE)) {
            SimpleTriggerFactory.create(SimpleTriggerKeys.HAVING_DRINK).trigger(serverPlayer);
        }
    }

}
