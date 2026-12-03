package cc.thonly.reverie_dreams.item.medicine;

import cc.thonly.reverie_dreams.registry.content.effect.RDMedicineEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;

public final class HerbalMedicineItem extends Item {
    public enum Kind {
        SALVE, ANTIDOTE, CLARITY, WARMING, COOLING, DIVING
    }
    private final Kind kind;
    public HerbalMedicineItem(Properties properties, Kind kind) {
        super(properties); this.kind = kind;
    }
    public Kind kind() {
        return kind;
    }
    public boolean canUse(LivingEntity user) {
        return switch (kind) {
            case SALVE -> user.getHealth() < user.getMaxHealth() && !user.hasEffect(RDMedicineEffects.HERBAL_RECOVERY.builtInHolder());
            case CLARITY -> user.hasEffect(MobEffects.BLINDNESS) || user.hasEffect(MobEffects.DARKNESS) || user.hasEffect(MobEffects.NAUSEA);
            default -> true;
        };
    }
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!canUse(player)) {
            String reason = kind == Kind.CLARITY ? "clear_senses" : player.hasEffect(RDMedicineEffects.HERBAL_RECOVERY.builtInHolder()) ? "already_healing" : "full_health";
            if (!level.isClientSide()) player.sendOverlayMessage(Component.translatable("message.reverie_dreams.medicine." + reason));
            return InteractionResult.FAIL;
        }
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }
    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return 40;
    }
    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return kind == Kind.SALVE || kind == Kind.COOLING ? ItemUseAnimation.BRUSH : ItemUseAnimation.EAT;
    }
    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        if (!(level instanceof ServerLevel) || !canUse(user)) return stack;
        switch (kind) {
            case SALVE -> user.addEffect(new MobEffectInstance(RDMedicineEffects.HERBAL_RECOVERY.builtInHolder(), 160));
            case ANTIDOTE -> {
                user.removeEffect(MobEffects.POISON);
                user.addEffect(new MobEffectInstance(RDMedicineEffects.POISON_GUARD.builtInHolder(), 300));
            }
            case CLARITY -> {
                user.removeEffect(MobEffects.BLINDNESS);
                user.removeEffect(MobEffects.DARKNESS);
                user.removeEffect(MobEffects.NAUSEA);
            }
            case WARMING -> {
                user.setTicksFrozen(0);
                user.addEffect(new MobEffectInstance(RDMedicineEffects.WARMTH.builtInHolder(), 3600));
            }
            case COOLING -> {
                user.clearFire();
                user.addEffect(new MobEffectInstance(RDMedicineEffects.COOLING.builtInHolder(), 1200));
            }
            case DIVING -> user.addEffect(new MobEffectInstance(RDMedicineEffects.BREATH_RESERVE.builtInHolder(), 2400));
        }
        if (user instanceof Player player) player.awardStat(Stats.ITEM_USED.get(this));
        level.playSound(null, user.blockPosition(), SoundEvents.BUNDLE_INSERT, SoundSource.PLAYERS, 0.7F, 1.1F);
        if (user instanceof ServerPlayer player) CriteriaTriggers.CONSUME_ITEM.trigger(player, stack);
        stack.consume(1, user);
        return stack;
    }
}

