package cc.thonly.reverie_dreams.item.prop;

import cc.thonly.reverie_dreams.api.entity.type.DanmakuShooter;
import cc.thonly.reverie_dreams.registry.content.ItemColor;
import cc.thonly.reverie_dreams.registry.content.danmaku.DanmakuTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Locale;

/** The workshop tools use normal item durability. Power and repairs never edit unrelated equipment. */
public final class GenbuDevice extends Item {
    public enum Type {
        KIT(0, 3), REBREATHER(0, 5), ANGLER(0, 6), GOGGLES(1, 7), DYNAMO(1, 8),
        ARM(1, 9), CANNON(1, 10), JET(2, 12), CLOAK(2, 13), DRONE(2, 14);

        public final int tier, price;
        Type(int tier, int price) { this.tier = tier; this.price = price; }
        public String id() { return "genbu_" + name().toLowerCase(Locale.ROOT); }
        public String instructions() { return "hint.reverie_dreams." + id(); }
    }

    public final Type type;

    public GenbuDevice(Properties settings, Type type) {
        super(settings);
        this.type = type;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (type != Type.CANNON && type != Type.KIT) return super.use(level, player, hand);
        if (!(player instanceof ServerPlayer user)) return InteractionResult.SUCCESS;
        var stack = user.getItemInHand(hand);
        if (user.getCooldowns().isOnCooldown(stack)) return InteractionResult.FAIL;
        if (type == Type.KIT) {
            var target = hand == InteractionHand.MAIN_HAND ? user.getOffhandItem() : user.getMainHandItem();
            if (!charge(target, 32)) {
                user.sendSystemMessage(Component.translatable(type.instructions()), true);
                return InteractionResult.FAIL;
            }
            user.level().playSound(null, user.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, .35F, 1.35F);
        } else {
            var shot = DanmakuTypes.withColor(DanmakuTypes.WATER_DROP, ItemColor.LIGHT_BLUE).create();
            for (int i = -1; i <= 1; i++) {
                DanmakuShooter.spawn(user.level(), user, shot, user.getXRot(), user.getYRot() + i * 7, 1.45F, 0, .45F);
            }
            splash(user, user.getEyePosition().add(user.getLookAngle()));
        }
        spend(user, stack, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND, 14);
        return InteractionResult.SUCCESS_SERVER;
    }

    private static boolean charge(ItemStack target, int amount) {
        if (!(target.getItem() instanceof GenbuDevice device) || device.type == Type.KIT || !target.isDamaged()) return false;
        target.setDamageValue(Math.max(0, target.getDamageValue() - amount));
        return true;
    }

    private static void spend(ServerPlayer user, ItemStack stack, EquipmentSlot slot, int ticks) {
        user.getCooldowns().addCooldown(stack, ticks);
        stack.hurtAndBreak(1, user, slot);
    }

    private static void splash(ServerPlayer user, Vec3 point) {
        user.level().sendParticles(ParticleTypes.SPLASH, point.x, point.y, point.z, 14, .22, .2, .22, .18);
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        if (!(owner instanceof ServerPlayer p) || slot == null || p.isSpectator() || !p.isAlive()
                || p.tickCount % 5 != 0 || p.getCooldowns().isOnCooldown(stack)) return;
        switch (type) {
            case JET -> {
                if (slot != EquipmentSlot.CHEST || !p.isShiftKeyDown() || !p.isInWaterOrRain() || p.isPassenger()) return;
                Vec3 look = p.getLookAngle();
                p.push(look.x * 1.35, Math.max(.46, look.y * 1.2), look.z * 1.35);
                p.hurtMarked = true;
                splash(p, p.position());
                spend(p, stack, slot, 35);
            }
            case CLOAK -> {
                if (slot != EquipmentSlot.CHEST || !p.isShiftKeyDown() || p.isInWaterOrRain() || p.isOnFire()) return;
                p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 30, 0, true, false));
                if (p.tickCount % 80 == 0) stack.hurtAndBreak(1, p, slot);
            }
            case ARM -> {
                if (slot != EquipmentSlot.CHEST || !p.isShiftKeyDown()) return;
                for (var part : level.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(6))) {
                    if (!part.isAlive() || !p.hasLineOfSight(part) || part.hasPickUpDelay()
                            || part.distanceToSqr(p) < 2 || part.distanceToSqr(p) > 36) continue;
                    part.setDeltaMovement(p.getEyePosition().subtract(part.position()).normalize().scale(.72));
                    part.hurtMarked = true;
                    p.addEffect(new MobEffectInstance(MobEffects.HASTE, 70, 0));
                    spend(p, stack, slot, 12);
                    return;
                }
            }
            case GOGGLES -> {
                if (slot != EquipmentSlot.HEAD || !p.isShiftKeyDown()) return;
                var center = p.blockPosition();
                for (var at : BlockPos.betweenClosed(center.offset(-5,-3,-5), center.offset(5,3,5))) {
                    if (!level.hasChunkAt(at)) continue;
                    var block = level.getBlockState(at);
                    if (block.is(Blocks.LEVER) || block.is(Blocks.CRAFTER) || block.is(Blocks.WAXED_COPPER_BULB)
                            || block.is(Blocks.LECTERN) || block.is(Blocks.TARGET)) {
                        level.sendParticles(p, ParticleTypes.END_ROD, true, false, at.getX()+.5, at.getY()+1.1, at.getZ()+.5, 5, .15, .16, .15, .02);
                    }
                }
                p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 320, 0, true, false));
                spend(p, stack, slot, 80);
            }
            case REBREATHER -> {
                if (slot != EquipmentSlot.HEAD || !p.isUnderWater()) return;
                p.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 220, 0, true, false));
                spend(p, stack, slot, 200);
            }
            case DRONE -> {
                if (slot != EquipmentSlot.OFFHAND) return;
                p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 360, 0, true, false));
                spend(p, stack, slot, 140);
            }
            case DYNAMO -> {
                if (slot != EquipmentSlot.OFFHAND || !p.isInWater() || p.tickCount % 60 != 0) return;
                var tool = p.getMainHandItem();
                if (tool.getItem() instanceof GenbuDevice other && other.type != Type.DYNAMO && charge(tool, 2)) {
                    splash(p, p.position());
                    stack.hurtAndBreak(1, p, slot);
                }
            }
            case ANGLER -> {
                if (slot != EquipmentSlot.OFFHAND || p.tickCount % 40 != 0 || !p.onGround()) return;
                var shore = p.blockPosition();
                for (var pool : BlockPos.betweenClosed(shore.offset(-3,-2,-3), shore.offset(3,0,3))) {
                    if (!level.hasChunkAt(pool) || !level.getBlockState(pool.above()).isAir()
                            || !level.getFluidState(pool).is(FluidTags.WATER) || !level.getFluidState(pool.below()).is(FluidTags.WATER)
                            || !level.canSeeSky(pool.above())) continue;
                    splash(p, Vec3.atCenterOf(pool));
                    p.getInventory().placeItemBackInInventory(new ItemStack(p.getRandom().nextBoolean() ? Items.SALMON : Items.COD));
                    spend(p, stack, slot, 900);
                    return;
                }
            }
            default -> { }
        }
    }
}
